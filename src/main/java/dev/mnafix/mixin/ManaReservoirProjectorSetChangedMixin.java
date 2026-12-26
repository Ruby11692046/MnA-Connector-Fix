package dev.mnafix.mixin;

import com.mna.blocks.tileentities.ManaResevoirTile;
import com.mna.blocks.tileentities.ManaweaveProjectorTile;
import com.mna.blocks.tileentities.pylon.ManaPylonTile;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mana reservoir / manaweave projector mana persistence fix
 * (card 0my4jk2q5002o481e346x4x6k3i5t, found by sister-c bug hunt
 * 0my4i31og0n3y2n2w73070x2m0s1f).
 *
 * <p>Original (MnA 3.1.11, javap-verified): both tiles save/load the
 * {@code mana} key (MAX 100), but no mana-changing path calls
 * setChanged(): player steal ({@code getManaFromPlayer}), pylon
 * intake ({@code getManaFromPylons}) and the projector spawning
 * decrement in {@code runLogic_server} all mutate the field only.
 * {@code updateBlockState} dirties the chunk only when the
 * fill_level blockstate property changes, so a change inside one
 * fill band leaves the chunk unsaved and a chunk unload/reload
 * rolls the mana back (E2: 10 -&gt; 15 in band 0, unsaved stayed
 * false, reload restored 10; the player's mana was already spent,
 * so the gain is lost). A clean server stop saves every chunk and
 * does not roll back.
 *
 * <p>Fix: remember the mana value across {@code runLogic_server}
 * (the single entry point for all three paths) and call
 * setChanged() at RETURN when it changed. No original body is
 * cancelled and no values are altered.
 *
 * <p>Same intake path, pylon return-value guard (eldest asked for
 * it in this card where it fits naturally):
 * {@code ManaPylonTile.consumePower} returns the amount actually
 * supplied, or -1 when there is no supply. The original code does
 * not check it: {@code mana = min(100, mana + consumePower(0.25)
 * * 40)}, so a powered-up pylon whose supply ran dry subtracts 40
 * mana, and near the cap the already-consumed excess over 100 is
 * truncated away. The redirect caps the request at the remaining
 * headroom ((100 - mana) / 40, never above the original 0.25),
 * skips the call entirely when there is no headroom, and treats a
 * non-positive return as no intake. Supply behaviour otherwise
 * matches the original.
 *
 * <p>Mojmap names, remap = false (LegacyConnector), following the
 * existing mixins. Register in the common {@code mixins} list of
 * {@code legacyconnector.mnafix.mixins.json}.
 */
@Mixin(value = {ManaResevoirTile.class, ManaweaveProjectorTile.class}, remap = false)
public abstract class ManaReservoirProjectorSetChangedMixin {

    @Shadow(remap = false)
    private float mana;

    @Unique
    private float mnafix$manaBeforeLogic;

    @Unique
    private boolean mnafix$manaSeen;

    @Inject(method = "runLogic_server()V", at = @At("HEAD"), remap = false)
    private void mnafix$rememberMana(CallbackInfo ci) {
        if (!this.mnafix$manaSeen) {
            this.mnafix$manaBeforeLogic = this.mana;
            this.mnafix$manaSeen = true;
        }
    }

    @Inject(method = "runLogic_server()V", at = @At("RETURN"), remap = false)
    private void mnafix$markChangedOnManaChange(CallbackInfo ci) {
        if (this.mana != this.mnafix$manaBeforeLogic) {
            this.mnafix$manaBeforeLogic = this.mana;
            ((BlockEntity) (Object) this).setChanged();
        }
    }

    @Redirect(method = "getManaFromPylons()V",
            at = @At(value = "INVOKE",
                    target = "Lcom/mna/blocks/tileentities/pylon/ManaPylonTile;"
                            + "consumePower(F)F"),
            remap = false)
    private float mnafix$guardPylonIntake(ManaPylonTile pylon, float amount) {
        float headroom = (100.0f - this.mana) / 40.0f;
        if (headroom <= 0.0f) {
            return 0.0f;
        }
        float supplied = pylon.consumePower(Math.min(amount, headroom));
        return supplied > 0.0f ? supplied : 0.0f;
    }
}
