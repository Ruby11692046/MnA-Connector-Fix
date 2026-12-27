package dev.mnafix.mixin;

import com.mna.network.messages.to_server.PlayerBounceMessage;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Player-bounce message server-side validation
 * (card 0my4se9dg6i6v4o706h5o6h286869).
 *
 * <p>Original (MnA 3.1.11, javap-verified): {@code Handle}
 * unconditionally applies the client-sent velocity with
 * {@code setDeltaMovement} and echoes a motion packet. The only
 * legitimate sender is {@code EnchantmentInit.onPlayerFall} on the
 * client: fall distance &gt; 2, not sneaking, no Gravity Well,
 * FEET item carrying {@code mna:bouncing} level &gt; 0, and the
 * velocity is {@code (currentX, min(4, -0.5 * currentY), currentZ)}.
 * A modified client could therefore send any velocity repeatedly
 * and fly / accelerate with no enchantment at all.
 *
 * <p>This guard accepts a bounce only when the server can see the
 * same preconditions and a velocity the normal formula could have
 * produced: bouncing boots equipped, the player grounded or
 * falling (fall distance &gt; 2 or downward velocity), finite
 * velocity with {@code 0 <= y <= 4}, and horizontal components
 * that neither exceed nor reverse the server's current horizontal
 * velocity (the normal formula keeps x/z unchanged; a small
 * tolerance covers client/server movement sync). Accepted
 * bounces are also rate-limited: a real bounce that clears the
 * fall-distance gate keeps the player airborne well over
 * {@value #MIN_INTERVAL_TICKS} ticks, so the interval cannot
 * reject a legitimate bounce but stops packet spam from
 * sustaining flight. Anything else is silently dropped, leaving
 * the player's velocity untouched.
 */
@Mixin(targets = "com.mna.network.messages.to_server.PlayerBounceMessage", remap = false)
public abstract class PlayerBounceGuardMixin {

    @Unique
    private static final int MIN_INTERVAL_TICKS = 15;

    @Unique
    private static final double HORIZONTAL_TOLERANCE = 0.1D;

    @Unique
    private static final Map<UUID, Long> LAST_ACCEPTED = new HashMap<>();

    @Inject(method = "Handle(Lnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mnafix$validateBounce(ServerLevel level, ServerPlayer player,
            CallbackInfo ci) {
        PlayerBounceMessage self = (PlayerBounceMessage) (Object) this;
        if (!mnafix$isLegitimateBounce(level, player, self.getVelocity())) {
            ci.cancel();
            return;
        }
        synchronized (LAST_ACCEPTED) {
            LAST_ACCEPTED.put(player.getUUID(), level.getGameTime());
        }
    }

    @Unique
    private static boolean mnafix$isLegitimateBounce(ServerLevel level, ServerPlayer player,
            Vec3 velocity) {
        if (velocity == null
                || !Double.isFinite(velocity.x)
                || !Double.isFinite(velocity.y)
                || !Double.isFinite(velocity.z)
                || velocity.y < 0.0D || velocity.y > 4.0D) {
            return false;
        }
        ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
        if (feet.isEmpty()) {
            return false;
        }
        Holder<Enchantment> bouncing = level.registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT)
                .getHolder(ResourceLocation.fromNamespaceAndPath("mna", "bouncing"))
                .orElse(null);
        if (bouncing == null
                || EnchantmentHelper.getItemEnchantmentLevel(bouncing, feet) <= 0) {
            return false;
        }
        Vec3 current = player.getDeltaMovement();
        if (!player.onGround() && player.fallDistance <= 2.0F && current.y >= -0.5D) {
            return false;
        }
        if (!mnafix$horizontalOk(velocity.x, current.x)
                || !mnafix$horizontalOk(velocity.z, current.z)) {
            return false;
        }
        synchronized (LAST_ACCEPTED) {
            Long last = LAST_ACCEPTED.get(player.getUUID());
            return last == null || level.getGameTime() - last >= MIN_INTERVAL_TICKS;
        }
    }

    @Unique
    private static boolean mnafix$horizontalOk(double sent, double current) {
        // The normal formula keeps the horizontal component, so the
        // sent value may at most match the current magnitude (plus
        // sync tolerance) and must not reverse its direction.
        if (Math.abs(sent) > Math.abs(current) + HORIZONTAL_TOLERANCE) {
            return false;
        }
        return Math.abs(current) <= HORIZONTAL_TOLERANCE
                || Math.signum(sent) == Math.signum(current)
                || Math.abs(sent) <= HORIZONTAL_TOLERANCE;
    }
}
