package dev.mnafix.mixin;

import com.mna.ManaAndArtifice;
import com.mna.entities.boss.attacks.ThrownWeapon;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.mnafix.ParticleStringHelper;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ApiCompat;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MiscCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iteration 6 (0.6.0): take over {@code ThrownWeapon.writeSpawnData},
 * whose {@code trailParticle.writeToString()} call LC replaced with a
 * soft-link throw (Iteration 2's lesson: a baked soft-link is NOT
 * re-linked by supplying the method, so the call site itself must be
 * taken over).
 *
 * <p>What the original does (verified in the 1.20.1 jar's SRG bytecode,
 * see ITERATION-LOG.md Iteration 6): write the render ItemStack, then
 * the trail particle as a UTF string, then the renderScale float --
 * the exact wire format the translated {@code readSpawnData} still
 * expects. The item is written with the same LC helper the translated
 * code calls ({@code ApiCompat.writeItemStack}, the legacy item format
 * -- 1.21.1's {@code FriendlyByteBuf} has no writeItemStack at all,
 * and the reader is LC's {@code MiscCompat.readItem}); the particle
 * string comes from {@link ParticleStringHelper} (for the MAParticleType
 * trails ThrownWeapon actually carries, that is the byte-identical
 * 1.20.1 string from the translated class's own {@code writeToString}).
 */
@Mixin(value = ThrownWeapon.class, remap = false)
public abstract class ThrownWeaponMixin {

    @Shadow(remap = false)
    private ItemStack renderStack;

    @Shadow(remap = false)
    private ParticleOptions trailParticle;

    @Shadow(remap = false)
    private float renderScale;

    @Inject(method = "writeSpawnData", at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$writeSpawnData(FriendlyByteBuf buf, CallbackInfo ci) {
        ApiCompat.writeItemStack(buf, this.renderStack, true);
        buf.writeUtf(ParticleStringHelper.toString(this.trailParticle));
        buf.writeFloat(this.renderScale);
        ci.cancel();
    }

    // --- read side (client) ---
    //
    // The translated readSpawnData is ALSO broken, in a different way: LC
    // left the 1.20.1 call ParticleArgument.readParticle(StringReader,
    // HolderLookup) in place, and 1.21.1 only has
    // readParticle(StringReader, HolderLookup.Provider). The method
    // therefore throws NoSuchMethodError the moment a thrown weapon's
    // spawn packet is handled, and NeoForge disconnects the client with
    // "Failed to handle advanced add entity from server" (observed in
    // retest1, 22:28:07 -- the server side was already fixed by then, the
    // client died on the read). LC's bridge overload
    // readSpawnData(RegistryFriendlyByteBuf) delegates to
    // readSpawnData(FriendlyByteBuf), so taking over the latter covers
    // both. The takeover is the 1.20.1 body with the parse call pointed
    // at the 1.21.1 API (level.registryAccess() is a HolderLookup.Provider):
    // a MAParticleType string still fails to parse (its type token is a
    // class@hash, not a resource location), so the catch keeps the
    // constructor-default FLAME trail and logs the same warning -- the
    // 1.20.1 behaviour, now on both ends.
    @Inject(method = "readSpawnData", at = @At("HEAD"), cancellable = true)
    private void mnafix$readSpawnData(FriendlyByteBuf buf, CallbackInfo ci) {
        ThrownWeapon self = (ThrownWeapon) (Object) this;
        this.renderStack = MiscCompat.readItem(buf);
        String particleString = buf.readUtf();
        try {
            this.trailParticle = ParticleArgument.readParticle(
                    new StringReader(particleString), self.level().registryAccess());
        } catch (CommandSyntaxException e) {
            ManaAndArtifice.LOGGER.warn("Couldn't load custom particle {}", particleString, e);
        }
        this.renderScale = buf.readFloat();
        ci.cancel();
    }
}
