package com.moos2333.tinkersschema.traits;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.moos2333.tinkersschema.config.TraitConfig;

public final class TraitFormula {

    private static final float MAX_ADD = 1_000_000f;

    private final float flat;
    private final float percent;
    private final float multiply;

    public TraitFormula(TraitConfig.Hook source) {
        if (source == null) {
            this.flat = 0f;
            this.percent = 0f;
            this.multiply = 1f;
            return;
        }
        float[] add = parseAdd(source.getAdd());
        this.flat = add[0];
        this.percent = add[1];
        this.multiply = source.getMultiply();
    }

    public boolean isIdentity() {
        return flat == 0f && percent == 0f && multiply == 1f;
    }

    public float apply(float current, float base) {
        float value = (current + flat + base * percent) * multiply;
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
}
