package net.harderwardens.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.harderwardens.HarderWardensMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SonicBoom.class)
public abstract class SonicBoomMixin {
    @WrapOperation(
            method = "lambda$tick$2",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
            require = 1
    )
    private static boolean harderWardens$scaleSonicDamage(LivingEntity target, ServerLevel level,
                                                          DamageSource source, float amount,
                                                          Operation<Boolean> original) {
        if (source.getEntity() instanceof Warden warden) {
            var attribute = warden.getAttribute(Attributes.ATTACK_DAMAGE);
            var modifier = attribute == null ? null : attribute.getModifier(HarderWardensMod.DAMAGE_MODIFIER_ID);
            if (modifier != null && modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE) {
                // Use this Warden's saved setting, not the current config or other mods' damage bonuses.
                double multiplier = 1.0 + modifier.amount();
                if (Double.isFinite(multiplier)) {
                    amount = (float) (amount * Math.clamp(multiplier, 0.1, 100.0));
                }
            }
        }
        return original.call(target, level, source, amount);
    }
}
