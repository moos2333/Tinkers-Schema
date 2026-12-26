package com.moos2333.tinkersschema.config;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

import java.util.Map;

public final class TraitConfig {

    private String id;
    private Stats stats;
    private Map<String, Integer> enchants;
    private Hook damage;
    private Hook knockback;
    private Hook mining;
    private Hook durability;
    @SerializedName(value = "afterhit", alternate = {"afterHit"})
    private AfterHit afterhit;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Stats getStats() { return stats; }
    public Map<String, Integer> getEnchants() { return enchants; }
    public Hook getDamage() { return damage; }
    public Hook getKnockback() { return knockback; }
    public Hook getMining() { return mining; }
    public Hook getDurability() { return durability; }
    public AfterHit getAfterHit() { return afterhit; }

    public static final class Stats {
        private float attackBonus;
        private float miningSpeedBonus;
        private float attackSpeedMultiplier = 1f;
        private int durabilityBonus;
        private int modifierSlots;

        public float getAttackBonus() { return finite(attackBonus) ? clamp(attackBonus, -MAX_BONUS, MAX_BONUS) : 0f; }
        public float getMiningSpeedBonus() { return finite(miningSpeedBonus) ? clamp(miningSpeedBonus, -MAX_BONUS, MAX_BONUS) : 0f; }
        public float getAttackSpeedMultiplier() {
            return attackSpeedMultiplier > 0f && Float.isFinite(attackSpeedMultiplier)
                    ? Math.min(attackSpeedMultiplier, 100f) : 1f;
        }
        public int getDurabilityBonus() { return clamp(durabilityBonus); }
        public int getModifierSlots() { return clamp(modifierSlots); }
    }

    public static final class Hook {
        @SerializedName(value = "conditions", alternate = {"condition"})
        private Condition conditions;
        private JsonElement add;
        private float multiply = 1f;

        public Condition getConditions() { return conditions; }
        public JsonElement getAdd() { return add; }
        public float getMultiply() { return Float.isFinite(multiply) ? clamp(multiply, 0f, 100f) : 1f; }
    }

    public static final class Condition {
        private float chance = 1f;
        private Float healthMin;
        private Float healthMax;
        private Float targetHealthMin;
        private Float targetHealthMax;
        private Boolean critical;
        private Boolean sprinting;
        private Boolean onGround;
        private Boolean inWater;

        public float getChance() { return Float.isFinite(chance) ? clamp(chance, 0f, 1f) : 1f; }
        public Float getHealthMin() { return ratio(healthMin); }
        public Float getHealthMax() { return ratio(healthMax); }
        public Float getTargetHealthMin() { return ratio(targetHealthMin); }
        public Float getTargetHealthMax() { return ratio(targetHealthMax); }
        public Boolean getCritical() { return critical; }
        public Boolean getSprinting() { return sprinting; }
        public Boolean getOnGround() { return onGround; }
        public Boolean getInWater() { return inWater; }

        private static Float ratio(Float value) {
            return value != null && Float.isFinite(value) ? Math.max(0f, Math.min(value, 1f)) : null;
        }
    }

    public static final class AfterHit {
        @SerializedName(value = "conditions", alternate = {"condition"})
        private Condition conditions;
        private Map<String, PotionSpec> potions;
        private JsonElement heal;
        private JsonElement healthPercent;
        private JsonElement healthDelta;

        public Condition getConditions() { return conditions; }
        public Map<String, PotionSpec> getPotions() { return potions; }
        public JsonElement getHeal() { return heal; }
        public JsonElement getHealthPercent() { return healthPercent; }
        public JsonElement getHealthDelta() { return healthDelta; }
    }

    public static final class PotionSpec {
        private int duration = 100;
        private int amplifier;
        private String target = "target";

        public int getDuration() { return Math.max(1, Math.min(duration, 32767)); }
        public int getAmplifier() { return Math.max(0, Math.min(amplifier, 255)); }
        public String getTarget() { return target; }
    }

    private static final float MAX_BONUS = 1_000_000f;
    private static final int MAX_INT_BONUS = Integer.MAX_VALUE / 4;

    private static boolean finite(float value) {
        return Float.isFinite(value);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }

    private static int clamp(int value) {
        return Math.max(-MAX_INT_BONUS, Math.min(value, MAX_INT_BONUS));
    }
}
