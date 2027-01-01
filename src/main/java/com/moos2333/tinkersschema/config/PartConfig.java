package com.moos2333.tinkersschema.config;

import com.google.gson.JsonElement;

public final class PartConfig {

    private String id;
    private JsonElement name;
    private Integer cost;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public JsonElement getName() { return name; }
    public Integer getCost() { return cost; }
    public void setCost(Integer cost) { this.cost = cost; }
}
