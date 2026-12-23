package dev.vanta.mixin;

import dev.vanta.combat.Combat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    @ModifyVariable(method = "setVelocityClient", at = @At("HEAD"), argsOnly = true)
    private Vec3d vanta$velocity(Vec3d v) {
        if ((Object) this != MinecraftClient.getInstance().player || !Combat.active(Combat.velocity)) return v;
        double h = Combat.velocityH.value;
        return new Vec3d(v.x * h, v.y * Combat.velocityV.value, v.z * h);
    }

    @Inject(method = "getTargetingMargin", at = @At("RETURN"), cancellable = true)
    private void vanta$hitbox(CallbackInfoReturnable<Float> cir) {
        Object self = this;
        if (self instanceof LivingEntity && self != MinecraftClient.getInstance().player && Combat.active(Combat.hitboxes))
            cir.setReturnValue(cir.getReturnValueF() + (float) Combat.hitboxExpand.value);
    }
}
