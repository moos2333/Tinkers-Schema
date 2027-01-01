package com.moos2333.tinkersschema.config;

import com.google.gson.JsonElement;

public final class PartConfig {

    private String id;
    private JsonElement name;
    private JsonElement cost;
    private int costValue;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public JsonElement getName() { return name; }
    public JsonElement getCost() { return cost; }
    public int getCostValue() { return costValue; }
    void setCostValue(int value) { this.costValue = value; }
}
