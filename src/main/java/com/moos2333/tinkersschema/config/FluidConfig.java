package com.moos2333.tinkersschema.config;

import com.google.gson.JsonElement;

import java.util.Locale;

public final class FluidConfig {

    private String id;
    private JsonElement name;
    private String color;
    private String type;
    private Integer temperature;
    private Integer luminosity;
    private Integer density;
    private Integer viscosity;
    private Boolean gaseous;
    private String rarity;
    private Boolean block;
    private Boolean bucket;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public JsonElement getName() { return name; }
    public String getColor() { return color; }

    public String getType() {
        return type == null || type.trim().isEmpty() ? "molten" : type.trim().toLowerCase(Locale.ROOT);
    }

    public int getTemperature() { return clamp(temperature, 1300, 0, 100000); }
    public int getLuminosity() { return clamp(luminosity, 15, 0, 15); }
    public int getDensity() { return clamp(density, 3000, -1000000, 1000000); }
    public int getViscosity() { return clamp(viscosity, 6000, 200, 1000000); }
    public boolean isGaseous() { return gaseous != null && gaseous.booleanValue(); }
    public String getRarity() { return rarity == null ? "" : rarity.trim().toLowerCase(Locale.ROOT); }
    public boolean hasBlock() { return block == null || block.booleanValue(); }
    public boolean hasBucket() { return bucket == null || bucket.booleanValue(); }

    private static int clamp(Integer value, int fallback, int min, int max) {
        if (value == null) return fallback;
        return Math.max(min, Math.min(value.intValue(), max));
    }
}
