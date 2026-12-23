package dev.vanta.mixin;

import dev.vanta.combat.Combat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class InteractionMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void vanta$attack(PlayerEntity player, Entity target, CallbackInfo ci) {
        Combat.beforeAttack(target);
        var self = MinecraftClient.getInstance().player;
        if (!(target instanceof LivingEntity) || !Combat.active(Combat.criticals) || !self.isOnGround()) return;
        for (double up : new double[]{0.0625, 0})
            self.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                    self.getX(), self.getY() + up, self.getZ(), false, false));
    }
}
