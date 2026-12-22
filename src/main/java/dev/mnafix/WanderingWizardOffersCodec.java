package dev.mnafix;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * 1.21.1 replacement for the 1.20.1 {@code MerchantOffers} stream methods
 * ({@code writeToStream(FriendlyByteBuf)} /
 * {@code createFromStream(FriendlyByteBuf)}), which no longer exist in
 * 1.21.1: offers are serialized with
 * {@link MerchantOffers#STREAM_CODEC} over a
 * {@link RegistryFriendlyByteBuf} instead.
 *
 * <p>Why mnafix has to do this itself: LegacyConnector nightly.372 rewrites
 * the two 1.20.1 calls to its own {@code PacketCompat1201.writeOffers} /
 * {@code readOffers} (rows in {@code legacyconnector/forward/1.20.1/mc-calls.tsv}),
 * so the Wandering Wizard trade screen works there. The LC 0.5.5 release jar
 * has no such rows and no {@code PacketCompat1201} class, and on the LC 0.5.6
 * release the unrewritten {@code writeToStream} call reaches the encoder and
 * kills the connection with {@code NoSuchMethodError} (snapshot 0.14.31,
 * card 0mxph6mic396e4o4r554k5d6v6w67). The decode side
 * ({@code createFromStream}) is missing the same way and would fail next on
 * the client if only encode were fixed.
 *
 * <p>This helper mirrors the nightly shim's behavior (STREAM_CODEC plus a
 * registry view of the buffer) without depending on LC internals, so the
 * message works on both release and nightly LC. The wire format is exactly
 * what the nightly shim produces, so a nightly-LC peer and a release-LC peer
 * with this fix interoperate.
 */
public final class WanderingWizardOffersCodec {

    private WanderingWizardOffersCodec() {
    }

    public static void writeOffers(FriendlyByteBuf buf, MerchantOffers offers) {
        writeOffers(buf, offers, null);
    }

    public static MerchantOffers readOffers(FriendlyByteBuf buf) {
        return readOffers(buf, null);
    }

    /** Overload with an explicit fallback registry access (used by tests). */
    public static void writeOffers(FriendlyByteBuf buf, MerchantOffers offers,
            RegistryAccess fallbackRegistries) {
        MerchantOffers.STREAM_CODEC.encode(registryView(buf, fallbackRegistries), offers);
    }

    /** Overload with an explicit fallback registry access (used by tests). */
    public static MerchantOffers readOffers(FriendlyByteBuf buf,
            RegistryAccess fallbackRegistries) {
        return MerchantOffers.STREAM_CODEC.decode(registryView(buf, fallbackRegistries));
    }

    /**
     * STREAM_CODEC needs a {@link RegistryFriendlyByteBuf}. In the 1.21.1
     * play-phase payload path the buffer normally already is one; if a plain
     * {@link FriendlyByteBuf} shows up (the 1.20.1 Forge channel signature
     * only promises that), wrap the same underlying buffer with registries
     * from, in order: the explicit fallback, the running server (encode side
     * and integrated-server decode), or the client connection/level (remote
     * client decode, via reflection so this common class never hard-links a
     * client-only class).
     */
    static RegistryFriendlyByteBuf registryView(FriendlyByteBuf buf,
            RegistryAccess fallbackRegistries) {
        if (buf instanceof RegistryFriendlyByteBuf registryBuf) {
            return registryBuf;
        }
        RegistryAccess registries = fallbackRegistries;
        if (registries == null) {
            registries = serverRegistries();
        }
        if (registries == null) {
            registries = clientRegistries();
        }
        if (registries == null) {
            throw new IllegalStateException(
                    "mnafix: cannot serialize Wandering Wizard offers: buffer is not a "
                            + "RegistryFriendlyByteBuf and no server/client registry access "
                            + "is available");
        }
        return new RegistryFriendlyByteBuf(buf, registries);
    }

    private static RegistryAccess serverRegistries() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.registryAccess();
    }

    private static RegistryAccess clientRegistries() {
        try {
            Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft");
            Object minecraft = minecraftClass.getMethod("getInstance").invoke(null);
            if (minecraft == null) {
                return null;
            }
            Method getConnection = minecraftClass.getMethod("getConnection");
            Object connection = getConnection.invoke(minecraft);
            if (connection != null) {
                Object registries = connection.getClass()
                        .getMethod("registryAccess").invoke(connection);
                if (registries instanceof RegistryAccess access) {
                    return access;
                }
            }
            Field levelField = minecraftClass.getField("level");
            Object level = levelField.get(minecraft);
            if (level != null) {
                Object registries = level.getClass()
                        .getMethod("registryAccess").invoke(level);
                if (registries instanceof RegistryAccess access) {
                    return access;
                }
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            // Not a client (dedicated server) or client not ready yet; the
            // caller turns a null into a descriptive failure. Encode on a
            // dedicated server is served by serverRegistries() before this
            // is ever reached.
            return null;
        }
        return null;
    }
}
