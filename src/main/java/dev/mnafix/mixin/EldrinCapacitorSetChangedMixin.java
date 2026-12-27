package dev.mnafix.mixin;

import com.mna.api.affinity.Affinity;
import com.mna.api.blocks.tile.EldrinCapacitorTile;
import dev.mnafix.EldrinCapacitorSetChanged;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;

/**
 * EldrinCapacitor (conduit) power persistence fix (card
 * {@code 0my4srqpx2v326j5h4l2r2i4r2p4z}, found by sister-c bug hunt
 * {@code 0my4s2ipo5z173m3m1i550a5a0k71}).
 *
 * <p>Original (mna-api.jar, javap-verified): {@code EldrinCapacitorTile}
 * persists power per affinity in {@code saveAdditional} and reads it back
 * in {@code load}, but no power-changing path calls {@code setChanged()}:
 * {@code ambientCharge} (server tick), {@code setCharge},
 * {@code charge} and {@code consume} all mutate the {@code power} map
 * only, and the class contains no {@code setChanged} call at all.
 * {@code supply} discharges through {@code consume}, so it is covered
 * by the {@code consume} injection. A chunk that was already autosaved
 * therefore stays {@code unsaved=false} after a consume/charge, and a
 * chunk unload / crash rolls the power back: consumed power is
 * duplicated, charged power is lost (E2: consume 20 / charge 5 right
 * after autosave, {@code unsaved=false}, bundle 20261226).
 *
 * <p>Fix, by HEAD / RETURN snapshot comparison (no cancel, no value
 * change, original bodies always run): remember a copy of the
 * {@code power} map at HEAD of each mutating method and call
 * {@code setChanged()} at RETURN only when the map actually changed.
 * A dry wellspring ({@code ambientCharge} with 0 supplied) or a
 * no-op {@code charge}/{@code consume} therefore does not dirty the
 * chunk. {@code supply}'s simulate pass is read-only (interface
 * default), so it never dirties either.
 *
 * <p>Method names are the mojmap names present in the shipped
 * mna-api.jar class file ({@code charge} / {@code consume} /
 * {@code setCharge} / {@code ambientCharge}), remap = false, following
 * the ManaReservoirProjectorSetChangedMixin. Register in the common
 * {@code mixins} list of {@code legacyconnector.mnafix.mixins.json}.
 *
 * <p>Permission flags (card {@code 0my4u9yxg5t0t1e66006f3d423p2u},
 * guest3 E1 javap on MnA 3.1.11): {@code setPublic} /
 * {@code setTeamShare} / {@code setFactionShare} only putfield
 * {@code isPublic} / {@code shareWithTeam} / {@code shareWithFaction},
 * which {@code saveAdditional} writes and {@code load} reads back
 * symmetrically, again with no {@code setChanged()} anywhere in the
 * class. A flag change after autosave therefore rolls back on chunk
 * unload / crash. Same HEAD / RETURN snapshot comparison: snapshot
 * the three flags at HEAD of each setter and call
 * {@code setChanged()} at RETURN only when one actually changed, so
 * re-setting the same value does not dirty the chunk.
 */
@Mixin(value = EldrinCapacitorTile.class, remap = false)
public abstract class EldrinCapacitorSetChangedMixin {

    @Shadow
    protected HashMap<Affinity, Float> power;

    @Shadow
    protected boolean isPublic;

    @Shadow
    protected boolean shareWithTeam;

    @Shadow
    protected boolean shareWithFaction;

    @Unique
    private boolean mnafix$publicBefore;

    @Unique
    private boolean mnafix$teamShareBefore;

    @Unique
    private boolean mnafix$factionShareBefore;

    @Unique
    private boolean mnafix$flagsSeen;

    @Unique
    private void mnafix$snapshotFlags() {
        this.mnafix$publicBefore = this.isPublic;
        this.mnafix$teamShareBefore = this.shareWithTeam;
        this.mnafix$factionShareBefore = this.shareWithFaction;
        this.mnafix$flagsSeen = true;
    }

    @Unique
    private void mnafix$markChangedIfFlagsChanged() {
        if (this.mnafix$flagsSeen
                && (this.mnafix$publicBefore != this.isPublic
                || this.mnafix$teamShareBefore != this.shareWithTeam
                || this.mnafix$factionShareBefore != this.shareWithFaction)) {
            mnafix$snapshotFlags();
            ((BlockEntity) (Object) this).setChanged();
        }
    }

    @Unique
    private HashMap<Affinity, Float> mnafix$powerBefore;

    @Unique
    private boolean mnafix$powerSeen;

    @Unique
    private void mnafix$snapshotPower() {
        this.mnafix$powerBefore = new HashMap<>(this.power);
        this.mnafix$powerSeen = true;
    }

    @Unique
    private void mnafix$markChangedIfPowerChanged() {
        if (this.mnafix$powerSeen
                && EldrinCapacitorSetChanged.powerChanged(this.mnafix$powerBefore, this.power)) {
            this.mnafix$powerBefore = new HashMap<>(this.power);
            ((BlockEntity) (Object) this).setChanged();
        }
    }

    @Inject(method = "ambientCharge()V", at = @At("HEAD"), remap = false)
    private void mnafix$snapshotAmbient(CallbackInfo ci) {
        mnafix$snapshotPower();
    }

    @Inject(method = "ambientCharge()V", at = @At("RETURN"), remap = false)
    private void mnafix$markChangedAmbient(CallbackInfo ci) {
        mnafix$markChangedIfPowerChanged();
    }

    @Inject(method = "setCharge(Lcom/mna/api/affinity/Affinity;F)V", at = @At("HEAD"), remap = false)
    private void mnafix$snapshotSetCharge(Affinity affinity, float amount, CallbackInfo ci) {
        mnafix$snapshotPower();
    }

    @Inject(method = "setCharge(Lcom/mna/api/affinity/Affinity;F)V", at = @At("RETURN"), remap = false)
    private void mnafix$markChangedSetCharge(Affinity affinity, float amount, CallbackInfo ci) {
        mnafix$markChangedIfPowerChanged();
    }

    @Inject(method = "charge(Lcom/mna/api/affinity/Affinity;F)F", at = @At("HEAD"), remap = false)
    private void mnafix$snapshotCharge(Affinity affinity, float amount, CallbackInfoReturnable<Float> cir) {
        mnafix$snapshotPower();
    }

    @Inject(method = "charge(Lcom/mna/api/affinity/Affinity;F)F", at = @At("RETURN"), remap = false)
    private void mnafix$markChangedCharge(Affinity affinity, float amount, CallbackInfoReturnable<Float> cir) {
        mnafix$markChangedIfPowerChanged();
    }

    @Inject(method = "consume(Lcom/mna/api/affinity/Affinity;F)F", at = @At("HEAD"), remap = false)
    private void mnafix$snapshotConsume(Affinity affinity, float amount, CallbackInfoReturnable<Float> cir) {
        mnafix$snapshotPower();
    }

    @Inject(method = "consume(Lcom/mna/api/affinity/Affinity;F)F", at = @At("RETURN"), remap = false)
    private void mnafix$markChangedConsume(Affinity affinity, float amount, CallbackInfoReturnable<Float> cir) {
        mnafix$markChangedIfPowerChanged();
    }

    @Inject(method = "setPublic(Z)V", at = @At("HEAD"), remap = false)
    private void mnafix$snapshotSetPublic(boolean value, CallbackInfo ci) {
        mnafix$snapshotFlags();
    }

    @Inject(method = "setPublic(Z)V", at = @At("RETURN"), remap = false)
    private void mnafix$markChangedSetPublic(boolean value, CallbackInfo ci) {
        mnafix$markChangedIfFlagsChanged();
    }

    @Inject(method = "setTeamShare(Z)V", at = @At("HEAD"), remap = false)
    private void mnafix$snapshotSetTeamShare(boolean value, CallbackInfo ci) {
        mnafix$snapshotFlags();
    }

    @Inject(method = "setTeamShare(Z)V", at = @At("RETURN"), remap = false)
    private void mnafix$markChangedSetTeamShare(boolean value, CallbackInfo ci) {
        mnafix$markChangedIfFlagsChanged();
    }

    @Inject(method = "setFactionShare(Z)V", at = @At("HEAD"), remap = false)
    private void mnafix$snapshotSetFactionShare(boolean value, CallbackInfo ci) {
        mnafix$snapshotFlags();
    }

    @Inject(method = "setFactionShare(Z)V", at = @At("RETURN"), remap = false)
    private void mnafix$markChangedSetFactionShare(boolean value, CallbackInfo ci) {
        mnafix$markChangedIfFlagsChanged();
    }
}
