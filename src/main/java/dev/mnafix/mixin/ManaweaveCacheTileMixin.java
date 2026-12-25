package dev.mnafix.mixin;

import com.mna.blocks.tileentities.ManaweaveCacheTile;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.UUID;

/**
 * Safety net for the Legacy Connector manaweave-pattern failure.
 *
 * <p>Under LC 0.5.6-nightly.328 all 17 {@code mna:manaweave_patterns/*}
 * recipes fail to parse, so {@code ManaweaveCacheTile.getPatternsForTier()}
 * returns an empty list for every tier and {@code generate()} crashes the
 * server thread with {@code IndexOutOfBoundsException: Index 0 out of bounds
 * for length 0} at {@code ManaweaveCacheTile.java:225}
 * ({@code patterns.get((int) (Math.random() * patterns.size()))}).
 *
 * <p>This mixin cancels generation when no patterns exist at all, marks the
 * cache generated (so {@code Tick} stops retrying every tick) and non-buff,
 * and persists that state. The cache stays inert -- it can never open, since
 * its required patterns are all null -- until the real pattern supply (1b)
 * lands. That inertness is deliberate and logged, not a silent fix:
 * "no crash" is not "manaweaving works".
 *
 * <p>{@code pickEffectForTier()} needs no guard: its bytecode already checks
 * for an empty effect list and clears {@code isBuff} (verified by javap on
 * the translated jar).
 */
@Mixin(value = ManaweaveCacheTile.class, remap = false)
public abstract class ManaweaveCacheTileMixin {

    @Shadow
    private boolean generated;

    @Shadow
    private boolean isBuff;

    // Diagnostics for the 1b pattern supply: when patterns load, log the
    // tier and the patterns generate() picks, so a successful generation is
    // positively observable instead of inferred from "no crash".
    @Shadow
    private int tier;

    @Shadow
    private ResourceLocation[] requiredPatterns;

    @Shadow
    private UUID tileId;

    // Private in the target; Mixin merges this into the target class, so a
    // widened abstract shadow is the standard way to call it.
    @Shadow
    protected abstract List<ResourceLocation> getPatternsForTier();

    // NOTE: setChanged() is deliberately NOT shadowed: it is inherited from
    // BlockEntity (not declared on ManaweaveCacheTile), and Mixin's shadow
    // lookup fails on it ("was not located in the target class"). It is a
    // public inherited method, so the handler just calls it on the cast
    // instance -- no shadow needed.

    @Inject(method = "generate", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$guardEmptyPatterns(CallbackInfo ci) {
        List<ResourceLocation> patterns = getPatternsForTier();
        if (patterns == null || patterns.isEmpty()) {
            // Safety net only: no manaweave patterns loaded, so there is
            // nothing to generate. Mark generated so Tick() does not retry
            // (and re-crash) on every tick; the cache stays closed/inert.
            // Mirror the tail of the normal generate(): it assigns
            // tileId = UUID.randomUUID() before generated = true, then
            // setChanged() + sendBlockUpdated(pos, state, state, 3).
            // Skipping the tileId assignment left generated=true with a
            // null tileId, and getCacheData() (save / getUpdateTag)
            // unconditionally calls tileId.toString() once generated,
            // so the inert cache NPEd on chunk save and on client sync.
            // Keep an existing id if one is somehow already assigned
            // (e.g. loaded data), matching parseCachedData's round-trip.
            if (this.tileId == null) {
                this.tileId = UUID.randomUUID();
            }
            this.generated = true;
            this.isBuff = false;
            ManaweaveCacheTile self = (ManaweaveCacheTile) (Object) this;
            self.setChanged();
            if (self.getLevel() != null) {
                self.getLevel().sendBlockUpdated(self.getBlockPos(),
                        self.getBlockState(), self.getBlockState(), 3);
            }
            com.mojang.logging.LogUtils.getLogger().warn(
                    "[mnafix] ManaweaveCacheTile at {} has no manaweave patterns loaded "
                            + "(all 17 mna:manaweave_patterns/* recipes failed to parse); "
                            + "marking cache generated-but-inert instead of crashing. "
                            + "Manaweaving is NOT working -- see fix-mod README.",
                    self.getBlockPos());
            ci.cancel();
        } else {
            com.mojang.logging.LogUtils.getLogger().info(
                    "[mnafix] ManaweaveCacheTile at {} has {} pattern(s) available; generating.",
                    ((ManaweaveCacheTile) (Object) this).getBlockPos(), patterns.size());
        }
    }

    @Inject(method = "generate", at = @At("TAIL"), remap = false)
    private void mnafix$logGenerated(CallbackInfo ci) {
        com.mojang.logging.LogUtils.getLogger().info(
                "[mnafix] ManaweaveCacheTile at {} generated tier {} with required patterns {}",
                ((ManaweaveCacheTile) (Object) this).getBlockPos(), this.tier,
                java.util.Arrays.toString(this.requiredPatterns));
    }
}
