package com.moos2333.tinkersschema.traits;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.moos2333.tinkersschema.config.TraitConfig;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.FoodStats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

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
    private final byte sneaking;
    private final byte burning;
    private final byte wet;
    private final byte daytime;
    private final byte raining;
    private final byte undead;
    private final byte immuneToFire;
    private final byte hungry;
    private final byte offhandEmpty;
    private final byte targetOnGround;
    private final byte targetWet;
    private final byte targetUndead;
    private final byte targetImmuneToFire;
    private final byte targetAlive;
    private final PotionCheck potion;
    private final boolean any;
    private final boolean requiresTargetAlive;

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
            this.sneaking = UNSET;
            this.burning = UNSET;
            this.wet = UNSET;
            this.daytime = UNSET;
            this.raining = UNSET;
            this.undead = UNSET;
            this.immuneToFire = UNSET;
            this.hungry = UNSET;
            this.offhandEmpty = UNSET;
            this.targetOnGround = UNSET;
            this.targetWet = UNSET;
            this.targetUndead = UNSET;
            this.targetImmuneToFire = UNSET;
            this.targetAlive = UNSET;
            this.potion = null;
            this.any = false;
            this.requiresTargetAlive = true;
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
        this.sneaking = state(source.getSneaking());
        this.burning = state(source.getBurning());
        this.wet = state(source.getWet());
        this.daytime = state(source.getDaytime());
        this.raining = state(source.getRaining());
        this.undead = state(source.getUndead());
        this.immuneToFire = state(source.getImmuneToFire());
        this.hungry = state(source.getHungry());
        this.offhandEmpty = state(source.getOffhandEmpty());
        this.targetOnGround = state(source.getTargetOnGround());
        this.targetWet = state(source.getTargetWet());
        this.targetUndead = state(source.getTargetUndead());
        this.targetImmuneToFire = state(source.getTargetImmuneToFire());
        this.targetAlive = state(source.getTargetAlive());
        this.potion = PotionCheck.of(source.getPotion());
        this.any = !Float.isNaN(healthMin) || !Float.isNaN(healthMax)
                || !Float.isNaN(targetHealthMin) || !Float.isNaN(targetHealthMax)
                || critical != UNSET || sprinting != UNSET || onGround != UNSET || inWater != UNSET
                || sneaking != UNSET || burning != UNSET || wet != UNSET || daytime != UNSET
                || raining != UNSET || undead != UNSET || immuneToFire != UNSET || hungry != UNSET
                || offhandEmpty != UNSET || targetOnGround != UNSET || targetWet != UNSET
                || targetUndead != UNSET || targetImmuneToFire != UNSET || targetAlive != UNSET
                || potion != null;
        this.requiresTargetAlive = this.targetAlive != FALSE;
    }

    public boolean isEmpty() { return !any && chance >= 1f; }

    public boolean requiresTargetAlive() { return requiresTargetAlive; }

    public boolean test(EntityLivingBase attacker, EntityLivingBase victim, boolean criticalHit) {
        if (!any) return true;
        boolean needHealth = !Float.isNaN(healthMin) || !Float.isNaN(healthMax);
        boolean needTargetHealth = !Float.isNaN(targetHealthMin) || !Float.isNaN(targetHealthMax);
        boolean needAttacker = needHealth || sprinting != UNSET || onGround != UNSET || inWater != UNSET
                || sneaking != UNSET || burning != UNSET || wet != UNSET || daytime != UNSET
                || raining != UNSET || undead != UNSET || immuneToFire != UNSET || hungry != UNSET
                || offhandEmpty != UNSET || (potion != null && potion.player);
        boolean needVictim = needTargetHealth || targetOnGround != UNSET || targetWet != UNSET
                || targetUndead != UNSET || targetImmuneToFire != UNSET || targetAlive != UNSET
                || (potion != null && !potion.player);
        if (needAttacker && attacker == null) return false;
        if (needVictim && victim == null) return false;

        if (attacker != null) {
            if (needHealth && !inRange(ratio(attacker), healthMin, healthMax)) return false;
            if (!matches(sprinting, attacker.isSprinting())) return false;
            if (!matches(onGround, attacker.onGround)) return false;
            if (!matches(inWater, attacker.isInWater())) return false;
            if (!matches(sneaking, attacker.isSneaking())) return false;
            if (!matches(burning, attacker.isBurning())) return false;
            if (!matches(wet, attacker.isWet())) return false;
            if (daytime != UNSET || raining != UNSET) {
                World world = attacker.getEntityWorld();
                if (world == null) return false;
                if (!matches(daytime, world.isDaytime())) return false;
                if (!matches(raining, world.isRaining())) return false;
            }
            if (!matches(undead, attacker.isEntityUndead())) return false;
            if (!matches(immuneToFire, attacker.isImmuneToFire())) return false;
            if (hungry != UNSET && !matches(hungry, isHungry(attacker))) return false;
            if (offhandEmpty != UNSET && !matches(offhandEmpty, isOffhandEmpty(attacker))) return false;
        }
        if (victim != null) {
            if (needTargetHealth && !inRange(ratio(victim), targetHealthMin, targetHealthMax)) return false;
            if (!matches(targetOnGround, victim.onGround)) return false;
            if (!matches(targetWet, victim.isWet())) return false;
            if (!matches(targetUndead, victim.isEntityUndead())) return false;
            if (!matches(targetImmuneToFire, victim.isImmuneToFire())) return false;
            if (!matches(targetAlive, victim.isEntityAlive())) return false;
        }
        if (potion != null) {
            EntityLivingBase holder = potion.player ? attacker : victim;
            PotionEffect effect = holder != null ? holder.getActivePotionEffect(potion.potion) : null;
            if (effect == null || effect.getAmplifier() < potion.min || effect.getAmplifier() > potion.max) return false;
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

    private static boolean isHungry(EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayer)) return false;
        FoodStats stats = ((EntityPlayer) entity).getFoodStats();
        return stats != null && stats.getFoodLevel() < 20;
    }

    private static boolean isOffhandEmpty(EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayer)) return false;
        ItemStack stack = ((EntityPlayer) entity).getHeldItem(EnumHand.OFF_HAND);
        return stack == null || stack.isEmpty();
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

    private static final class PotionCheck {
        final Potion potion;
        final boolean player;
        final int min;
        final int max;

        private PotionCheck(Potion potion, boolean player, int min, int max) {
            this.potion = potion;
            this.player = player;
            this.min = min;
            this.max = max;
        }

        static PotionCheck of(JsonElement element) {
            if (element == null || element.isJsonNull()) return null;
            String id = null;
            boolean player = false;
            int min = 0;
            int max = Integer.MAX_VALUE;
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                id = element.getAsString();
            } else if (element.isJsonObject()) {
                JsonObject obj = element.getAsJsonObject();
                JsonElement idElement = obj.get("id");
                if (idElement != null && idElement.isJsonPrimitive()) id = idElement.getAsString();
                JsonElement on = obj.get("on");
                if (on != null && on.isJsonPrimitive()) player = "player".equalsIgnoreCase(on.getAsString());
                min = integer(obj.get("amp"), 0);
                max = obj.has("max") ? integer(obj.get("max"), min) : Integer.MAX_VALUE;
                if (max < min) max = min;
            }
            if (id == null || id.trim().isEmpty() || ForgeRegistries.POTIONS == null) return null;
            Potion potion;
            try {
                potion = ForgeRegistries.POTIONS.getValue(new ResourceLocation(id.trim()));
            } catch (IllegalArgumentException e) {
                return null;
            }
            return potion == null ? null : new PotionCheck(potion, player, min, max);
        }

        private static int integer(JsonElement element, int fallback) {
            if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) return fallback;
            return Math.max(0, Math.min(element.getAsInt(), 255));
        }
    }
}
