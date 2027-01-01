package com.moos2333.tinkersschema.config;

import com.google.gson.JsonElement;
import com.moos2333.tinkersschema.Tags;
import net.minecraft.util.ResourceLocation;

import java.util.List;
import java.util.Map;

public class ToolConfig {

    private static final StatsConfig DEFAULT_STATS = new StatsConfig();
    private static final float MAX_SWEEP_RADIUS = 8.0f;
    private static final int MAX_GROUND_RADIUS = 4;
    private static final int MAX_CHARGE_TIME = 72000;
    private static final float MAX_VALUE = 1000f;

    private String id;
    private JsonElement name;
    private JsonElement desc;
    private String tooltype;
    private String station = "table";
    private List<String> categories;
    private List<String> guiSlots;
    private Integer modifiers;

    private List<PartConfig> parts;
    private int[] repairParts;
    private Map<String, Float> repairModifiers;

    private List<String> traits;
    private Map<String, String> traitColors;

    private List<String> effectiveMaterials;
    private String harvestToolClass;
    private int[] aoeRange;

    private List<String> ammo;
    private String crosshair;

    private String projectile;
    private float throwSpeed = 2.1f;
    private int cooldown = 4;
    private int durabilityPerAmmo = 10;

    private StatsConfig stats = new StatsConfig();
    private AbilitiesConfig abilities;

    private transient ResourceLocation cachedLocation;
    private transient volatile LocalizedText localizedName;
    private transient volatile LocalizedText localizedDesc;

    public String getId() { return id; }
    public LocalizedText getLocalizedName() {
        if (name == null) return null;
        LocalizedText text = localizedName;
        if (text == null) {
            text = LocalizedText.of(name);
            localizedName = text;
        }
        return text;
    }
    public LocalizedText getLocalizedDesc() {
        if (desc == null) return null;
        LocalizedText text = localizedDesc;
        if (text == null) {
            text = LocalizedText.of(desc);
            localizedDesc = text;
        }
        return text;
    }
    public String getTooltype() { return tooltype; }
    public String getStation() { return station != null ? station.trim() : "table"; }
    public List<String> getCategories() { return categories; }
    public List<String> getGuiSlots() { return guiSlots; }
    public Integer getModifiers() { return modifiers; }

    public List<PartConfig> getParts() { return parts; }
    public int[] getRepairParts() { return repairParts; }
    public Map<String, Float> getRepairModifiers() { return repairModifiers; }

    public List<String> getTraits() { return traits; }
    public Map<String, String> getTraitColors() { return traitColors; }

    public List<String> getEffectiveMaterials() { return effectiveMaterials; }
    public String getHarvestToolClass() { return harvestToolClass; }
    public int[] getAoeRange() { return aoeRange; }

    public List<String> getAmmo() { return ammo; }
    public String getCrosshair() { return crosshair; }

    public String getProjectile() { return projectile; }
    public float getThrowSpeed() { return finite(throwSpeed, 0.1f, 10f, 2.1f); }
    public int getCooldown() { return cooldown; }
    public int getDurabilityPerAmmo() { return durabilityPerAmmo; }

    public StatsConfig getStats() { return stats != null ? stats : DEFAULT_STATS; }
    public AbilitiesConfig getAbilities() { return abilities; }

    public ResourceLocation getResourceLocation() {
        if (cachedLocation == null) {
            String name = id != null ? id.trim() : "";
            int colon = name.indexOf(':');
            if (colon > 0) {
                cachedLocation = new ResourceLocation(name.substring(0, colon), name.substring(colon + 1));
            } else {
                cachedLocation = new ResourceLocation(Tags.MOD_ID, name);
            }
        }
        return cachedLocation;
    }

    public String getTranslationKey() {
        ResourceLocation location = getResourceLocation();
        return location.getNamespace() + "." + location.getPath();
    }

    public static class PartConfig {
        private String type;
        private String item;
        public String getType() { return type; }
        public String getItem() { return item; }
    }

    public static class AbilitiesConfig {
        private SweepConfig sweep;
        private GroundConfig ground;
        private ChargeConfig charge;
        private OffhandConfig offhand;
        private ShearConfig shear;
        private DisableShieldConfig disableShield;
        private HarvestConfig harvest;

        private GroundConfig till;
        private GroundConfig path;
        private ChargeConfig rightClick;

        public SweepConfig getSweep() { return sweep; }
        public GroundConfig getGround() { return ground; }
        public ChargeConfig getCharge() { return charge; }
        public OffhandConfig getOffhand() { return offhand; }
        public ShearConfig getShear() { return shear; }
        public DisableShieldConfig getDisableShield() { return disableShield; }
        public HarvestConfig getHarvest() { return harvest; }

        public GroundConfig getLegacyTill() { return till; }
        public GroundConfig getLegacyPath() { return path; }
        public ChargeConfig getLegacyRightClick() { return rightClick; }
    }

    public static class OffhandConfig {
        private float damageMultiplier = 1.0f;
        private float cooldownMultiplier = 1.0f;

        public float getDamageMultiplier() { return finite(damageMultiplier, 0f, 10f, 1f); }
        public float getCooldownMultiplier() { return finite(cooldownMultiplier, 0.25f, 4f, 1f); }
    }

    public static class ShearConfig {
    }

    public static class DisableShieldConfig {
    }

    public static class HarvestConfig {
        private int radius = 0;

        public int getRadius() { return Math.max(0, Math.min(radius, MAX_GROUND_RADIUS)); }
    }

    public static class ChargeConfig {
        private String effect;
        private String type;
        private int chargeTime = 30;
        private int minCharge = 5;
        private float power = 1.0f;
        private int cooldown = 20;
        private float range = 3.2f;
        private Map<String, TraitConfig.PotionSpec> potions;

        public Map<String, TraitConfig.PotionSpec> getPotions() { return potions; }
        public String getEffect() { return effect != null ? effect : type; }
        public boolean usedLegacyKey() { return effect == null && type != null; }
        public int getChargeTime() { return Math.max(1, Math.min(chargeTime, MAX_CHARGE_TIME)); }
        public int getMinCharge() { return Math.max(1, Math.min(minCharge, getChargeTime())); }
        public float getPower() { return finite(power, 0f, 10f, 1f); }
        public int getCooldown() { return Math.max(0, Math.min(cooldown, 600)); }
        public float getRange() { return finite(range, 0.5f, 16f, 3.2f); }
    }

    public static class GroundConfig {
        private String mode;
        private int radius = 1;

        public String getMode() { return mode; }
        public int getRadius() { return Math.max(0, Math.min(radius, MAX_GROUND_RADIUS)); }
    }

    public static class SweepConfig {
        private float radius = 1.0f;
        private float damageMultiplier;

        public float getRadius() { return finite(radius, 0f, MAX_SWEEP_RADIUS, 1f); }
        public float getDamageMultiplier() { return finite(damageMultiplier, 0f, 1f, 0f); }
    }

    public static class StatsConfig {
        private float damagePotential = 1.0f;
        private double attackSpeed = 1.6d;
        private float knockback = 1.0f;
        private float bonusAttack = 0.0f;
        private float attackMultiplier = 1.0f;
        private float durabilityMultiplier = 1.0f;
        private float repairModifier = 1.0f;
        private float miningSpeedModifier = 1.0f;
        private float damageCutoff = 15.0f;

        private float drawSpeedMultiplier = 1.0f;
        private float rangeMultiplier = 1.0f;
        private float bonusDamageMultiplier = 1.0f;
        private float baseProjectileDamage = 0.0f;
        private float projectileDamageModifier = 1.0f;
        private float baseInaccuracy = 0.0f;
        private float projectileSpeedMultiplier = 1.0f;
        private Float drawMoveSpeed;

        public float getDamagePotential() { return finite(damagePotential, 0f, MAX_VALUE, 1f); }
        public double getAttackSpeed() { return finite(attackSpeed, 0.01d, 100d, 1.6d); }
        public float getKnockback() { return finite(knockback, 0f, 100f, 1f); }
        public float getBonusAttack() { return finite(bonusAttack, -MAX_VALUE, MAX_VALUE, 0f); }
        public float getAttackMultiplier() { return finite(attackMultiplier, 0f, 100f, 1f); }
        public float getDurabilityMultiplier() { return finite(durabilityMultiplier, 0f, 100f, 1f); }
        public float getRepairModifier() { return finite(repairModifier, 0f, 100f, 1f); }
        public float getMiningSpeedModifier() { return finite(miningSpeedModifier, 0f, 100f, 1f); }
        public float getDamageCutoff() { return finite(damageCutoff, 0f, MAX_VALUE, 15f); }

        public float getDrawSpeedMultiplier() { return finite(drawSpeedMultiplier, 0.001f, 100f, 1f); }
        public float getRangeMultiplier() { return finite(rangeMultiplier, 0.001f, 100f, 1f); }
        public float getBonusDamageMultiplier() { return finite(bonusDamageMultiplier, 0f, 100f, 1f); }
        public float getBaseProjectileDamage() { return finite(baseProjectileDamage, 0f, MAX_VALUE, 0f); }
        public float getProjectileDamageModifier() { return finite(projectileDamageModifier, 0f, 100f, 1f); }
        public float getBaseInaccuracy() { return finite(baseInaccuracy, 0f, 10f, 0f); }
        public float getProjectileSpeedMultiplier() { return finite(projectileSpeedMultiplier, 0f, 100f, 1f); }
        public Float getDrawMoveSpeed() {
            return drawMoveSpeed != null && Float.isFinite(drawMoveSpeed)
                    ? Math.max(0f, Math.min(drawMoveSpeed, 1f)) : null;
        }
    }

    private static float finite(float value, float min, float max, float fallback) {
        return Float.isFinite(value) ? Math.max(min, Math.min(value, max)) : fallback;
    }

    private static double finite(double value, double min, double max, double fallback) {
        return Double.isFinite(value) ? Math.max(min, Math.min(value, max)) : fallback;
    }
}