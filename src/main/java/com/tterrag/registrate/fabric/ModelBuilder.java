package com.tterrag.registrate.fabric;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

/** Small JSON model builder shared by the Fabric item and blockstate providers. */
public final class ModelBuilder {
    private final ResourceLocation id;
    private final JsonObject json = new JsonObject();

    public ModelBuilder(ResourceLocation id) {
        this.id = id;
    }

    public ModelBuilder parent(ResourceLocation parent) {
        json.addProperty("parent", parent.toString());
        return this;
    }

    public ModelBuilder texture(String key, ResourceLocation texture) {
        JsonObject textures = json.has("textures") ? json.getAsJsonObject("textures") : new JsonObject();
        textures.addProperty(key, texture.toString());
        json.add("textures", textures);
        return this;
    }

    /** Fabric render layers are registered at runtime; retained as a source-compatible no-op. */
    public ModelBuilder renderType(ResourceLocation ignored) {
        return this;
    }

    public ResourceLocation id() { return id; }
    public JsonObject json() { return json; }
}
