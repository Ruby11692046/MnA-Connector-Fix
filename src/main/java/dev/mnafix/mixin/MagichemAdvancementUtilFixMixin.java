package dev.mnafix.mixin;

// RECONSTRUCTED SOURCE (2026-12-22): the original .java was not found in
// sister-c's workspace or in guest3's submission. This file was reconstructed
// from the constant pool, annotations and bytecode of
// MagichemAdvancementUtilFixMixin.class in the final 0.15.0 jar
// (SHA-256 1344265c696219e7f1e3bbb0a1d9768ca9d3b788e149e07d2ccfad219160754f).
// It is not the original source; comments/formatting of the original are lost.

import com.aranaira.magichem.networking.AdvancementQueryS2CPacket;
import com.aranaira.magichem.util.AdvancementUtil;
import java.util.Map;
import java.util.Optional;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AdvancementUtil.class, remap = false)
public abstract class MagichemAdvancementUtilFixMixin {
    @Shadow(remap = false)
    @Final
    private static Map<ResourceLocation, AdvancementHolder> cachedAdvancements;

    @Shadow(remap = false)
    @Final
    private static Map<ResourceLocation, Boolean> pendingAdvancements;

    @Inject(
        method = "onReceiveFetchedAdvancement(Lcom/aranaira/magichem/networking/AdvancementQueryS2CPacket;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private static void mnafix$receiveFetchedAdvancement(
            AdvancementQueryS2CPacket packet, CallbackInfo ci) {
        DisplayInfo display = new DisplayInfo(
            ItemStack.EMPTY,
            packet.title,
            packet.description,
            Optional.empty(),
            AdvancementType.GOAL,
            false,
            false,
            false);
        Advancement advancement = new Advancement(
            Optional.empty(),
            Optional.of(display),
            AdvancementRewards.EMPTY,
            Map.of(),
            AdvancementRequirements.EMPTY,
            false);
        cachedAdvancements.put(
            packet.key, new AdvancementHolder(packet.key, advancement));
        pendingAdvancements.remove(packet.key);
        ci.cancel();
    }
}
