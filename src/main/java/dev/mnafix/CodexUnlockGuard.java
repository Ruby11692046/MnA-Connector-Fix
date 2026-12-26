package dev.mnafix;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Codex unlock/read server-side validation (hub card
 * 0my48eyxr0c4k5e732g363m4r2x6o, found by card
 * 0my46olso5w1y0h4l1s6l4r61626f).
 *
 * <p>MnA's {@code UpdateCodexUnlocksMessage} and
 * {@code SendCodexEntryReadMessage} handlers accept client-sent entry
 * hashes (entry title {@code String.hashCode()} widened to long) with
 * no server-side check that the entry exists or that its
 * {@code required_advancement} has been earned. A modified client can
 * therefore unlock/read every entry (including advancement-gated
 * Magichem entries) and accumulate arbitrary hashes in the persisted
 * {@code codex_unlocks} NBT.
 *
 * <p>The entry table cannot come from {@code GuideBookEntries}: it is
 * built client-side from the client resource manager, and the class
 * does not even load on a dedicated server (verified in E2: loading
 * it throws "Attempted to load class ... ClientLevel for invalid dist
 * DEDICATED_SERVER"). Instead the table is built once, lazily, by
 * scanning every loaded mod file for
 * {@code assets/<namespace>/guide/*.json} (and {@code pack_adds/}),
 * which covers MnA and guidebook addons such as Magichem. All
 * language files are unioned, mirroring the client loading en_us plus
 * the current language. When definitions of the same hash disagree
 * (e.g. MnA's ja/ko/zh guide files keep the English title "Mana and
 * Regeneration" but omit its {@code required_advancement}), the
 * gated definition wins: the server cannot know the client's
 * language, and accepting the ungated variant would let any client
 * bypass the gate. Affected players simply unlock the entry when
 * the advancement is earned, exactly like en_us players.
 *
 * <p>Entries that exist only in a client resource pack are not
 * visible to the server and will be rejected; that is the same trust
 * boundary the fix is meant to establish. If no guide entries can be
 * found at all (unknown packaging), validation falls back to the
 * int-range check a real title hash must satisfy, with a warning, so
 * the codex does not break entirely.
 */
public final class CodexUnlockGuard {
    private static final Logger LOG = LoggerFactory.getLogger("mnafix/CodexUnlockGuard");
    private static final Pattern GUIDE_JSON =
            Pattern.compile("assets/[^/]+/guide/(pack_adds/)?[^/]+\\.json");
    private static final String UNGATED = "";

    /** hash -> set of required advancement ids ("" = ungated). */
    private static volatile Map<Long, Set<String>> table;

    private CodexUnlockGuard() {
    }

    public static long[] filterUnlocks(ServerPlayer player, long[] hashes) {
        if (hashes == null) {
            return new long[0];
        }
        List<Long> kept = new ArrayList<>(hashes.length);
        for (long hash : hashes) {
            if (isAllowed(player, hash)) {
                kept.add(hash);
            }
        }
        if (kept.size() == hashes.length) {
            return hashes;
        }
        long[] out = new long[kept.size()];
        for (int i = 0; i < kept.size(); i++) {
            out[i] = kept.get(i);
        }
        return out;
    }

    public static boolean isAllowed(ServerPlayer player, long hash) {
        // A real entry hash is a String.hashCode() widened to long.
        if (hash < Integer.MIN_VALUE || hash > Integer.MAX_VALUE) {
            return false;
        }
        Map<Long, Set<String>> t = table();
        if (t.isEmpty()) {
            return true; // fallback already warned in table()
        }
        Set<String> required = t.get(hash);
        if (required == null) {
            return false;
        }
        boolean gated = false;
        for (String adv : required) {
            if (!UNGATED.equals(adv)) {
                gated = true;
                if (hasAdvancement(player, adv)) {
                    return true;
                }
            }
        }
        return !gated;
    }

    private static boolean hasAdvancement(ServerPlayer player, String id) {
        try {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl == null) {
                return false;
            }
            AdvancementHolder holder = player.server.getAdvancements().get(rl);
            if (holder == null) {
                return false;
            }
            return player.getAdvancements().getOrStartProgress(holder).isDone();
        } catch (Throwable t) {
            LOG.warn("codex unlock guard: advancement check failed for {}", id, t);
            return false;
        }
    }

    private static Map<Long, Set<String>> table() {
        Map<Long, Set<String>> t = table;
        if (t != null) {
            return t;
        }
        synchronized (CodexUnlockGuard.class) {
            if (table == null) {
                table = buildTable();
            }
            return table;
        }
    }

    private static Map<Long, Set<String>> buildTable() {
        Map<Long, Set<String>> map = new HashMap<>();
        int files = 0;
        try {
            Set<Path> seen = new HashSet<>();
            for (IModInfo mod : ModList.get().getMods()) {
                Path file;
                try {
                    file = mod.getOwningFile().getFile().getFilePath();
                } catch (Throwable t) {
                    continue;
                }
                if (file == null || !seen.add(file)) {
                    continue;
                }
                files += scanModFile(file, map);
            }
        } catch (Throwable t) {
            LOG.warn("codex unlock guard: guide table build failed", t);
        }
        if (map.isEmpty()) {
            LOG.warn("codex unlock guard: no guide entries found in mod files; "
                    + "falling back to hash range check only");
        } else {
            LOG.info("codex unlock guard: {} guide entry hashes from {} guide files",
                    map.size(), files);
        }
        return map;
    }

    private static int scanModFile(Path file, Map<Long, Set<String>> map) {
        int files = 0;
        try {
            if (Files.isDirectory(file)) {
                try (var stream = Files.walk(file)) {
                    for (Path p : stream.filter(Files::isRegularFile).toList()) {
                        String rel = file.relativize(p).toString().replace('\\', '/');
                        if (GUIDE_JSON.matcher(rel).matches()) {
                            try (InputStream in = Files.newInputStream(p)) {
                                parseGuide(in, map);
                                files++;
                            } catch (Throwable t) {
                                LOG.warn("codex unlock guard: cannot parse {}", p, t);
                            }
                        }
                    }
                }
            } else if (Files.isRegularFile(file)) {
                try (ZipFile zip = new ZipFile(file.toFile())) {
                    var entries = zip.entries();
                    while (entries.hasMoreElements()) {
                        ZipEntry entry = entries.nextElement();
                        if (!entry.isDirectory() && GUIDE_JSON.matcher(entry.getName()).matches()) {
                            try (InputStream in = zip.getInputStream(entry)) {
                                parseGuide(in, map);
                                files++;
                            } catch (Throwable t) {
                                LOG.warn("codex unlock guard: cannot parse {} in {}",
                                        entry.getName(), file, t);
                            }
                        }
                    }
                }
            }
        } catch (Throwable t) {
            LOG.warn("codex unlock guard: cannot scan mod file {}", file, t);
        }
        return files;
    }

    private static void parseGuide(InputStream in, Map<Long, Set<String>> map) {
        JsonElement root = JsonParser.parseReader(
                new InputStreamReader(in, StandardCharsets.UTF_8));
        if (root == null || !root.isJsonObject()) {
            return;
        }
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject().entrySet()) {
            if (!e.getValue().isJsonObject()) {
                continue;
            }
            JsonObject entry = e.getValue().getAsJsonObject();
            String required = UNGATED;
            if (entry.has("required_advancement")
                    && entry.get("required_advancement").isJsonPrimitive()) {
                required = entry.get("required_advancement").getAsString();
            }
            map.computeIfAbsent((long) e.getKey().hashCode(), k -> new HashSet<>())
                    .add(required);
        }
    }
}
