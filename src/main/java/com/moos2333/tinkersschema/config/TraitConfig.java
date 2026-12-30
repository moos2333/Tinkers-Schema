package com.moos2333.tinkersschema.config;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

import java.util.Map;

public final class TraitConfig {

    private String id;
    private JsonElement name;
    private JsonElement desc;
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
    public JsonElement getName() { return name; }
    public JsonElement getDesc() { return desc; }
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
        private String scaling;

        public Condition getConditions() { return conditions; }
        public JsonElement getAdd() { return add; }
        public float getMultiply() { return Float.isFinite(multiply) ? clamp(multiply, 0f, 100f) : 1f; }
        public String getScaling() { return scaling; }
    }

    public static final class Condition {
        private float chance = 1f;
        private Float healthBelow;
        private Float healthAbove;
        private Float targetHealthBelow;
        private Float targetHealthAbove;
        private Boolean critical;
        private Boolean sprinting;
        private Boolean onGround;
        private Boolean inWater;
        private Boolean sneaking;
        private Boolean burning;
        private Boolean wet;
        private Boolean daytime;
        private Boolean raining;
        private Boolean undead;
        private Boolean immuneToFire;
        private Boolean hungry;
        private Boolean offhandEmpty;
        private Boolean targetOnGround;
        private Boolean targetWet;
        private Boolean targetUndead;
        private Boolean targetImmuneToFire;
        private Boolean targetAlive;
        private JsonElement potion;

        public float getChance() { return Float.isFinite(chance) ? clamp(chance, 0f, 1f) : 1f; }
        public Float getHealthBelow() { return ratio(healthBelow); }
        public Float getHealthAbove() { return ratio(healthAbove); }
        public Float getTargetHealthBelow() { return ratio(targetHealthBelow); }
        public Float getTargetHealthAbove() { return ratio(targetHealthAbove); }
        public Boolean getCritical() { return critical; }
        public Boolean getSprinting() { return sprinting; }
        public Boolean getOnGround() { return onGround; }
        public Boolean getInWater() { return inWater; }
        public Boolean getSneaking() { return sneaking; }
        public Boolean getBurning() { return burning; }
        public Boolean getWet() { return wet; }
        public Boolean getDaytime() { return daytime; }
        public Boolean getRaining() { return raining; }
        public Boolean getUndead() { return undead; }
        public Boolean getImmuneToFire() { return immuneToFire; }
        public Boolean getHungry() { return hungry; }
        public Boolean getOffhandEmpty() { return offhandEmpty; }
        public Boolean getTargetOnGround() { return targetOnGround; }
        public Boolean getTargetWet() { return targetWet; }
        public Boolean getTargetUndead() { return targetUndead; }
        public Boolean getTargetImmuneToFire() { return targetImmuneToFire; }
        public Boolean getTargetAlive() { return targetAlive; }
        public JsonElement getPotion() { return potion; }

        private static Float ratio(Float value) {
            return value != null && Float.isFinite(value) ? Math.max(0f, Math.min(value, 1f)) : null;
        }
    }

    public static final class AfterHit {
        @SerializedName(value = "conditions", alternate = {"condition"})
        private Condition conditions;
        private Map<String, PotionSpec> potions;
        private float fire;
        private JsonElement heal;
        @SerializedName(value = "healthPercentDelta", alternate = {"healthPercent"})
        private JsonElement healthPercentDelta;
        private JsonElement healthDelta;

        public Condition getConditions() { return conditions; }
        public Map<String, PotionSpec> getPotions() { return potions; }
        public int getFire() {
            return Float.isFinite(fire) ? (int) Math.max(0f, Math.min(fire, MAX_FIRE)) : 0;
        }
        public JsonElement getHeal() { return heal; }
        public JsonElement getHealthPercentDelta() { return healthPercentDelta; }
        public JsonElement getHealthDelta() { return healthDelta; }
    }

    public static final class PotionSpec {
        private int duration = 100;
        @SerializedName(value = "amp", alternate = {"amplifier"})
        private int amp;
        private String target;

        public int getDuration() { return Math.max(1, Math.min(duration, 32767)); }
        public int getAmp() { return Math.max(0, Math.min(amp, 255)); }
        public String getTarget() { return target; }
    }

    private static final float MAX_BONUS = 1_000_000f;
    private static final int MAX_INT_BONUS = Integer.MAX_VALUE / 4;
    private static final int MAX_FIRE = 3600;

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
