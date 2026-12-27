package com.moos2333.tinkersschema.tools;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.ToolHelper;
import slimeknights.tconstruct.library.utils.TinkerUtil;

import java.util.List;

final class Combat {

    private static final float DEG_TO_RAD = 0.017453292f;
    private static final float CRITICAL_MULTIPLIER = 1.5f;

    private Combat() {
    }

    static boolean strike(ItemStack stack, EntityLivingBase attacker, EntityLivingBase victim,
                          float baseDamage, float knockBase, boolean independentIFrames) {
        if (!(stack.getItem() instanceof ToolCore)) return false;
        ToolCore tool = (ToolCore) stack.getItem();
        List<ITrait> traits = TinkerUtil.getTraitsOrdered(stack);

        boolean critical = false;
        for (ITrait trait : traits) {
            if (trait.isCriticalHit(stack, attacker, victim)) critical = true;
        }

        float damage = baseDamage;
        for (ITrait trait : traits) {
            damage = trait.damage(stack, attacker, victim, baseDamage, damage, critical);
        }
        if (critical) damage *= CRITICAL_MULTIPLIER;
        damage = ToolHelper.calcCutoffDamage(damage, tool.damageCutoff());

        float knock = knockBase;
        float sprint = attacker.isSprinting() ? 1f : 0f;
        for (ITrait trait : traits) {
            knock = trait.knockBack(stack, attacker, victim, damage, sprint, knock, critical);
        }

        DamageSource source = attacker instanceof EntityPlayer
                ? DamageSource.causePlayerDamage((EntityPlayer) attacker)
                : DamageSource.causeMobDamage(attacker);

        int oldHurt = independentIFrames ? victim.hurtResistantTime : 0;
        float oldLast = independentIFrames ? victim.lastDamage : 0f;
        if (independentIFrames) {
            victim.hurtResistantTime = 0;
            victim.lastDamage = 0f;
        }

        float dealt;
        try {
            float before = victim.getHealth();
            if (!victim.attackEntityFrom(source, damage)) return false;
            dealt = before - victim.getHealth();
        } finally {
            if (independentIFrames) {
                victim.hurtResistantTime = oldHurt;
                victim.lastDamage = oldLast;
            }
        }

        float yaw = attacker.rotationYaw * DEG_TO_RAD;
        victim.knockBack(attacker, knock, Math.sin(yaw), -Math.cos(yaw));

        for (ITrait trait : traits) {
            trait.onHit(stack, attacker, victim, damage, critical);
        }
        for (ITrait trait : traits) {
            trait.afterHit(stack, attacker, victim, dealt, critical, true);
        }
        return true;
    }
}
