package com.moos2333.tinkersschema.traits;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.moos2333.tinkersschema.config.TraitConfig;
import net.minecraft.entity.EntityLivingBase;

import java.util.Locale;

public final class TraitFormula {

    private static final float MAX_ADD = 1_000_000f;

    private final float flat;
    private final float percent;
    private final float multiply;
    private final Scaling scaling;

    public TraitFormula(TraitConfig.Hook source) {
        if (source == null) {
            this.flat = 0f;
            this.percent = 0f;
            this.multiply = 1f;
            this.scaling = Scaling.NONE;
            return;
        }
        float[] add = parseAdd(source.getAdd());
        this.flat = add[0];
        this.percent = add[1];
        this.multiply = source.getMultiply();
        this.scaling = percent != 0f ? Scaling.parse(source.getScaling()) : Scaling.NONE;
    }

    public boolean isIdentity() {
        return flat == 0f && percent == 0f && multiply == 1f;
    }

    public float apply(float current, float base) {
        return apply(current, base, 1f);
    }

    public float apply(float current, float base, EntityLivingBase attacker, EntityLivingBase victim) {
        return apply(current, base, scaling == Scaling.NONE ? 1f : scaling.factor(attacker, victim));
    }

    private float apply(float current, float base, float scale) {
        float value = (current + flat + base * percent * scale) * multiply;
        return Float.isFinite(value) ? value : current;
    }

    public int applyInt(int current, int base) {
        float value = apply(current, base);
        if (!Float.isFinite(value)) return current;
        return Math.max(0, Math.min(Integer.MAX_VALUE / 4, Math.round(value)));
    }

    private static float[] parseAdd(JsonElement element) {
        if (element == null || element.isJsonNull()) return new float[]{0f, 0f};
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            return new float[]{clamp(element.getAsFloat()), 0f};
        }
        if (element.isJsonObject()) {
            JsonObject obj = element.getAsJsonObject();
            JsonElement percent = obj.get("percent");
            if (percent == null) percent = obj.get("base");
            return new float[]{number(obj.get("flat")), number(percent)};
        }
        return new float[]{0f, 0f};
    }

    private static float number(JsonElement value) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return 0f;
        return clamp(value.getAsFloat());
    }

    private static float clamp(float value) {
        if (!Float.isFinite(value)) return 0f;
        return Math.max(-MAX_ADD, Math.min(value, MAX_ADD));
    }

    private enum Scaling {
        NONE("none"),
        TARGET_HEALTH("targethealth"),
        TARGET_MISSING_HEALTH("targetmissinghealth"),
        OWN_HEALTH("ownhealth"),
        OWN_MISSING_HEALTH("ownmissinghealth");

        private final String key;

        Scaling(String key) {
            this.key = key;
        }

        static Scaling parse(String value) {
            if (value == null) return NONE;
            String key = value.trim().toLowerCase(Locale.ROOT)
                    .replace(" ", "").replace("_", "").replace("-", "");
            for (Scaling scaling : values()) {
                if (scaling.key.equals(key)) return scaling;
            }
            return NONE;
        }

        float factor(EntityLivingBase attacker, EntityLivingBase victim) {
            switch (this) {
                case TARGET_HEALTH:
                    return ratio(victim, false);
                case TARGET_MISSING_HEALTH:
                    return ratio(victim, true);
                case OWN_HEALTH:
                    return ratio(attacker, false);
                case OWN_MISSING_HEALTH:
                    return ratio(attacker, true);
                default:
                    return 1f;
            }
        }

        private static float ratio(EntityLivingBase entity, boolean missing) {
            if (entity == null) return 0f;
            float max = entity.getMaxHealth();
            if (!(max > 0f)) return 0f;
            float value = entity.getHealth() / max;
            if (missing) value = 1f - value;
            return value > 0f ? (value < 1f ? value : 1f) : 0f;
        }
    }
}
