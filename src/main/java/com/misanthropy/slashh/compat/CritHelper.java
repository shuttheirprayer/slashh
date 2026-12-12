package com.misanthropy.slashh.compat;

import com.misanthropy.slashh.Slashh;
import java.lang.reflect.Method;
import javax.annotation.Nullable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Slashh.MODID)
public final class CritHelper {
    private static Boolean bcaAvailable = null;
    private static boolean criticalStrikeLooked;
    private static Method criticalStrikeIsCritical;
    private static int critAttacker = -1;
    private static int critTarget = -1;
    private static long critTick = Long.MIN_VALUE;

    private CritHelper() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCriticalHit(CriticalHitEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        Event.Result result = event.getResult();
        boolean crit = (result == Event.Result.ALLOW || result == Event.Result.DEFAULT && event.isVanillaCritical())
                && event.getDamageModifier() > 1.0F;
        if (crit) {
            mark(player, event.getTarget());
        } else if (critAttacker == player.getId()) {
            critAttacker = -1;
        }
    }

    public static void mark(Entity attacker, Entity target) {
        critAttacker = attacker.getId();
        critTarget = target.getId();
        critTick = tick(attacker);
    }

    public static boolean isCrit(Player player, LivingEntity target, @Nullable DamageSource source) {
        if (critAttacker == player.getId() && critTarget == target.getId() && critTick == tick(player)) {
            return true;
        }
        if (source != null && isCriticalStrike(source)) {
            return true;
        }
        return isBcaAvailable() && BcaBridge.isJumpCrit(player, target);
    }

    private static long tick(Entity entity) {
        return entity.getServer() != null ? entity.getServer().getTickCount() : entity.level().getGameTime();
    }

    private static boolean isCriticalStrike(DamageSource source) {
        if (!criticalStrikeLooked) {
            criticalStrikeLooked = true;
            try {
                criticalStrikeIsCritical = Class.forName("net.critical_strike.api.CriticalDamageSource", false, CritHelper.class.getClassLoader())
                        .getMethod("rng_isCritical");
            } catch (ReflectiveOperationException | LinkageError e) {
                criticalStrikeIsCritical = null;
            }
        }
        Method method = criticalStrikeIsCritical;
        if (method == null || !method.getDeclaringClass().isInstance(source)) {
            return false;
        }
        try {
            return (Boolean) method.invoke(source);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static boolean isBcaAvailable() {
        if (bcaAvailable == null) {
            try {
                Class.forName("com.misanthropy.linggango.bettercombatadditions.crit.JumpCrit", false, CritHelper.class.getClassLoader());
                bcaAvailable = true;
            } catch (ClassNotFoundException e) {
                bcaAvailable = false;
            }
        }
        return bcaAvailable;
    }

    private static class BcaBridge {
        private static boolean isJumpCrit(Player player, LivingEntity target) {
            return com.misanthropy.linggango.bettercombatadditions.crit.JumpCrit.isJumpCrit(player, target);
        }
    }
}
