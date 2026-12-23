package dev.vanta.mixin;

import dev.vanta.combat.Combat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class PlayerEntityMixin {
    @Inject(method = "getEntityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void vanta$reach(CallbackInfoReturnable<Double> cir) {
        if ((Object) this == MinecraftClient.getInstance().player && Combat.active(Combat.reach))
            cir.setReturnValue(cir.getReturnValueD() + Combat.reachExtra.value);
    }
}
