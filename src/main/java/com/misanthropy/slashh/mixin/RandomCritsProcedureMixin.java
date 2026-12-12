package com.misanthropy.slashh.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misanthropy.slashh.compat.CritHelper;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.randomcrits.procedures.RandomCritsProcedure", remap = false)
public abstract class RandomCritsProcedureMixin {

    @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/event/entity/living/LivingHurtEvent;setAmount(F)V"), require = 0)
    private static void slashh$markRandomCrit(LivingHurtEvent event, float amount, Operation<Void> original) {
        original.call(event, amount);
        Entity attacker = event.getSource().getEntity();
        if (attacker != null) {
            CritHelper.mark(attacker, event.getEntity());
        }
    }
}
