package com.moos2333.tinkersschema.tools;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.utils.ToolHelper;

import java.util.List;

public final class Sweep {

    private static final float KNOCKBACK = 0.4f;
    private static final double MAX_DISTANCE_SQ = 9.0d;
    private static final float DEG_TO_RAD = 0.017453292f;

    private final float radius;
    private final float multiplier;

    Sweep(float radius, float multiplier) {
        this.radius = radius;
        this.multiplier = multiplier;
    }

    public void apply(ItemStack stack, EntityLivingBase attacker, Entity target, float damage) {
        if (attacker == null || target == null || ToolHelper.isBroken(stack)) return;
        World world = attacker.getEntityWorld();
        if (world == null) return;
        if (attacker instanceof EntityPlayer
                && ((EntityPlayer) attacker).getCooledAttackStrength(0.5f) <= 0.9f) return;
        if (attacker.isSprinting()) return;
        if (attacker.fallDistance > 0f && !attacker.onGround && !attacker.isOnLadder()
                && !attacker.isInWater() && !attacker.isPotionActive(MobEffects.BLINDNESS)
                && !attacker.isElytraFlying()) return;
        if (!attacker.onGround) return;
        if (attacker.prevLimbSwingAmount - attacker.limbSwingAmount >= attacker.getAIMoveSpeed()) return;

        List<EntityLivingBase> victims = world.getEntitiesWithinAABB(
                EntityLivingBase.class, target.getEntityBoundingBox().grow(radius, 0.25d, radius));
        float sweepDamage = multiplier > 0f ? damage * multiplier : 1f;
        DamageSource source = attacker instanceof EntityPlayer
                ? DamageSource.causePlayerDamage((EntityPlayer) attacker)
                : DamageSource.causeMobDamage(attacker);
        double knockX = MathHelper.sin(attacker.rotationYaw * DEG_TO_RAD);
        double knockZ = -MathHelper.cos(attacker.rotationYaw * DEG_TO_RAD);

        for (EntityLivingBase victim : victims) {
            if (victim == attacker || victim == target) continue;
            if (attacker.isOnSameTeam(victim)) continue;
            if (attacker.getDistanceSq(victim) >= MAX_DISTANCE_SQ) continue;
            victim.knockBack(attacker, KNOCKBACK, knockX, knockZ);
            victim.attackEntityFrom(source, sweepDamage);
        }

        world.playSound(null, attacker.posX, attacker.posY, attacker.posZ,
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, attacker.getSoundCategory(), 1f, 1f);
        if (attacker instanceof EntityPlayer) {
            ((EntityPlayer) attacker).spawnSweepParticles();
        }
    }
}
