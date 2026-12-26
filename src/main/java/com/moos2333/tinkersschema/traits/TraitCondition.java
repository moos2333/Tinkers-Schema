package com.moos2333.tinkersschema.traits;

import com.moos2333.tinkersschema.config.TraitConfig;
import net.minecraft.entity.EntityLivingBase;

import java.util.Random;

public final class TraitCondition {

    private static final byte UNSET = 0;
    private static final byte TRUE = 1;
    private static final byte FALSE = 2;

    private final float chance;
    private final float healthMin;
    private final float healthMax;
    private final float targetHealthMin;
    private final float targetHealthMax;
    private final byte critical;
    private final byte sprinting;
    private final byte onGround;
    private final byte inWater;
    private final boolean any;

    public TraitCondition(TraitConfig.Condition source) {
        if (source == null) {
            this.chance = 1f;
            this.healthMin = Float.NaN;
            this.healthMax = Float.NaN;
            this.targetHealthMin = Float.NaN;
            this.targetHealthMax = Float.NaN;
            this.critical = UNSET;
            this.sprinting = UNSET;
            this.onGround = UNSET;
            this.inWater = UNSET;
            this.any = false;
            return;
        }
        this.chance = source.getChance();
        this.healthMin = value(source.getHealthMin());
        this.healthMax = value(source.getHealthMax());
        this.targetHealthMin = value(source.getTargetHealthMin());
        this.targetHealthMax = value(source.getTargetHealthMax());
        this.critical = state(source.getCritical());
        this.sprinting = state(source.getSprinting());
        this.onGround = state(source.getOnGround());
        this.inWater = state(source.getInWater());
        this.any = !Float.isNaN(healthMin) || !Float.isNaN(healthMax)
                || !Float.isNaN(targetHealthMin) || !Float.isNaN(targetHealthMax)
                || critical != UNSET || sprinting != UNSET || onGround != UNSET || inWater != UNSET;
    }

    public boolean isEmpty() { return !any && chance >= 1f; }

    public boolean test(EntityLivingBase attacker, EntityLivingBase victim, boolean criticalHit) {
        if (!any) return true;
        boolean needHealth = !Float.isNaN(healthMin) || !Float.isNaN(healthMax);
        boolean needTargetHealth = !Float.isNaN(targetHealthMin) || !Float.isNaN(targetHealthMax);
        boolean needAttacker = needHealth || sprinting != UNSET || onGround != UNSET || inWater != UNSET;
        if (needAttacker && attacker == null) return false;
        if (needTargetHealth && victim == null) return false;

        if (attacker != null) {
            if (needHealth && !inRange(ratio(attacker), healthMin, healthMax)) return false;
            if (!matches(sprinting, attacker.isSprinting())) return false;
            if (!matches(onGround, attacker.onGround)) return false;
            if (!matches(inWater, attacker.isInWater())) return false;
        }
        if (victim != null && needTargetHealth && !inRange(ratio(victim), targetHealthMin, targetHealthMax)) {
            return false;
        }
        return matches(critical, criticalHit);
    }

    public boolean roll(Random random) {
        if (chance >= 1f) return true;
        return chance > 0f && random != null && random.nextFloat() < chance;
    }

    public boolean rollDeterministic(int seed) {
        if (chance >= 1f) return true;
        if (chance <= 0f) return false;
        int hash = seed * 0x45D9F3B;
        hash ^= hash >>> 16;
        return (hash & 0xFFFF) / 65536f < chance;
    }

    private static float ratio(EntityLivingBase entity) {
        float max = entity.getMaxHealth();
        return max > 0f ? entity.getHealth() / max : 0f;
    }

    private static float value(Float source) {
        return source != null ? source : Float.NaN;
    }

    private static byte state(Boolean source) {
        return source == null ? UNSET : (source ? TRUE : FALSE);
    }

    private static boolean matches(byte state, boolean value) {
        return state == UNSET || (state == TRUE) == value;
    }

    private static boolean inRange(float value, float min, float max) {
        if (!Float.isNaN(min) && value < min) return false;
        return Float.isNaN(max) || value <= max;
    }
}
