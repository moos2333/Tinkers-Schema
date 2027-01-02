package com.moos2333.tinkersschema.config;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

import java.util.Locale;
import java.util.Map;

public final class MaterialConfig {

    private String id;
    private JsonElement name;
    private String color;
    private Map<String, JsonElement> items;
    private Map<String, Integer> values;
    private JsonElement fluid;
    private Boolean craftable;
    private Boolean smeltery;
    private Stats stats;
    private JsonElement traits;
    private Looks looks;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public JsonElement getName() { return name; }
    public String getColor() { return color; }
    public Map<String, JsonElement> getItems() { return items; }
    public Map<String, Integer> getValues() { return values; }
    public JsonElement getFluid() { return fluid; }
    public Boolean getCraftableOverride() { return craftable; }
    public Boolean getSmeltery() { return smeltery; }
    public Stats getStats() { return stats; }
    public JsonElement getTraits() { return traits; }
    public Looks getLooks() { return looks; }

    public static final class Stats {
        private Head head;
        private Handle handle;
        private Extra extra;
        private Bow bow;
        @SerializedName(value = "bowstring", alternate = {"bowString"})
        private BowString bowstring;
        private Shaft shaft;
        private Fletching fletching;
        private Armor armor;

        public Head getHead() { return head; }
        public Handle getHandle() { return handle; }
        public Extra getExtra() { return extra; }
        public Bow getBow() { return bow; }
        public BowString getBowString() { return bowstring; }
        public Shaft getShaft() { return shaft; }
        public Fletching getFletching() { return fletching; }
        public Armor getArmor() { return armor; }
    }

    public static final class Armor {
        private ArmorCore core;
        private ArmorPlates plates;
        private ArmorTrim trim;

        public ArmorCore getCore() { return core; }
        public ArmorPlates getPlates() { return plates; }
        public ArmorTrim getTrim() { return trim; }
    }

    public static final class ArmorCore {
        private Float durability;
        private Float defense;

        public Float getDurability() { return finite(durability); }
        public Float getDefense() { return finite(defense); }

        public boolean isComplete() { return getDurability() != null && getDefense() != null; }
    }

    public static final class ArmorPlates {
        private Float modifier;
        private Float durability;
        private Float toughness;

        public Float getModifier() { return finite(modifier); }
        public Float getDurability() { return finite(durability); }
        public Float getToughness() { return finite(toughness); }

        public boolean isComplete() { return getModifier() != null && getDurability() != null && getToughness() != null; }
    }

    public static final class ArmorTrim {
        private Float durability;

        public Float getDurability() { return finite(durability); }

        public boolean isComplete() { return getDurability() != null; }
    }

    public static final class Looks {
        private String type;
        private String texture;
        private String dark;
        private String mid;
        private String bright;
        @SerializedName(value = "shininess", alternate = {"shinyness"})
        private Float shininess;
        private Float brightness;
        private Float hueshift;
        @SerializedName(value = "suffix", alternate = {"variant"})
        private String suffix;

        public String getType() {
            return type == null || type.trim().isEmpty() ? "metal" : type.trim().toLowerCase(Locale.ROOT);
        }

        public String getSuffix() { return suffix == null ? "" : suffix.trim().toLowerCase(Locale.ROOT); }
        public String getTexture() { return texture; }
        public String getDark() { return dark; }
        public String getMid() { return mid; }
        public String getBright() { return bright; }
        public float getShininess() { return finiteOrZero(shininess); }
        public float getBrightness() { return finiteOrZero(brightness); }
        public float getHueshift() { return finiteOrZero(hueshift); }
    }

    public static final class Head {
        private Integer durability;
        @SerializedName(value = "miningspeed", alternate = {"miningSpeed"})
        private Float miningspeed;
        private Float attack;
        @SerializedName(value = "harvestlevel", alternate = {"harvestLevel"})
        private Integer harvestlevel;

        public Integer getDurability() { return clamp(durability); }
        public Float getMiningSpeed() { return finite(miningspeed); }
        public Float getAttack() { return finite(attack); }
        public Integer getHarvestLevel() { return clamp(harvestlevel); }

        public boolean isComplete() {
            return getDurability() != null && getMiningSpeed() != null && getAttack() != null
                    && getHarvestLevel() != null;
        }
    }

    public static final class Handle {
        private Float modifier;
        private Integer durability;

        public Float getModifier() { return finite(modifier); }
        public Integer getDurability() { return clampSigned(durability); }

        public boolean isComplete() { return getModifier() != null && getDurability() != null; }
    }

    public static final class Extra {
        private Integer durability;

        public Integer getDurability() { return clampSigned(durability); }

        public boolean isComplete() { return getDurability() != null; }
    }

    public static final class Bow {
        private Float drawspeed;
        private Float range;
        @SerializedName(value = "bonusdamage", alternate = {"bonusDamage"})
        private Float bonusdamage;

        public Float getDrawSpeed() { return finite(drawspeed); }
        public Float getRange() { return finite(range); }
        public Float getBonusDamage() { return finite(bonusdamage); }

        public boolean isComplete() { return getDrawSpeed() != null && getRange() != null && getBonusDamage() != null; }
    }

    public static final class BowString {
        private Float multiplier;

        public Float getMultiplier() { return finite(multiplier); }

        public boolean isComplete() { return getMultiplier() != null; }
    }

    public static final class Shaft {
        private Float multiplier;
        @SerializedName(value = "bonusammo", alternate = {"bonusAmmo"})
        private Integer bonusammo;

        public Float getMultiplier() { return finite(multiplier); }
        public Integer getBonusAmmo() { return clamp(bonusammo); }

        public boolean isComplete() { return getMultiplier() != null && getBonusAmmo() != null; }
    }

    public static final class Fletching {
        private Float accuracy;
        private Float multiplier;

        public Float getAccuracy() { return finite(accuracy); }
        public Float getMultiplier() { return finite(multiplier); }

        public boolean isComplete() { return getAccuracy() != null && getMultiplier() != null; }
    }

    private static final int MAX_INT = Integer.MAX_VALUE / 4;
    private static final float MAX_FLOAT = 1_000_000f;

    private static Integer clamp(Integer value) {
        return value == null ? null
                : Integer.valueOf(Math.max(0, Math.min(value.intValue(), MAX_INT)));
    }

    private static Integer clampSigned(Integer value) {
        return value == null ? null
                : Integer.valueOf(Math.max(-MAX_INT, Math.min(value.intValue(), MAX_INT)));
    }

    private static Float finite(Float value) {
        if (value == null || !Float.isFinite(value.floatValue())) return null;
        return Float.valueOf(Math.max(-MAX_FLOAT, Math.min(value.floatValue(), MAX_FLOAT)));
    }

    private static float finiteOrZero(Float value) {
        Float result = finite(value);
        return result != null ? result.floatValue() : 0.0f;
    }
}
