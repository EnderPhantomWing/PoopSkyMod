package com.tterrag.registrate.providers;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.fabric.ModelBuilder;
import com.tterrag.registrate.util.nullness.NonNullSupplier;

import net.fabricmc.api.EnvType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.models.ItemModelGenerators;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

public class RegistrateItemModelProvider implements RegistrateProvider {
    private final AbstractRegistrate<?> parent;
    private final Map<ResourceLocation, ModelBuilder> models = new LinkedHashMap<>();

    public RegistrateItemModelProvider(AbstractRegistrate<?> parent) {
        this.parent = parent;
    }

    @Override
    public EnvType getSide() {
        return EnvType.CLIENT;
    }

    @Override
    public String getName() {
        return "Registrate item models";
    }

    void generate(ItemModelGenerators itemModelGenerator) {
        models.clear();
        parent.genData(ProviderType.ITEM_MODEL, this);
        models.forEach((id, model) -> itemModelGenerator.output.accept(id, model::json));
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.completedFuture(null);
    }

    public ResourceLocation modLoc(String path) {
        return ResourceLocation.fromNamespaceAndPath(parent.getModid(), path);
    }

    public ResourceLocation mcLoc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public String modid(NonNullSupplier<? extends ItemLike> item) {
        return BuiltInRegistries.ITEM.getKey(item.get().asItem()).getNamespace();
    }

    public String name(NonNullSupplier<? extends ItemLike> item) {
        return BuiltInRegistries.ITEM.getKey(item.get().asItem()).getPath();
    }

    public ResourceLocation itemTexture(NonNullSupplier<? extends ItemLike> item) {
        return modLoc("item/" + name(item));
    }

    public ModelBuilder getBuilder(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(parent.getModid(), name);
        return models.computeIfAbsent(id, ModelBuilder::new);
    }

    public ModelBuilder withExistingParent(String name, String parent) {
        return withExistingParent(name, ResourceLocation.parse(parent));
    }

    public ModelBuilder withExistingParent(String name, ResourceLocation modelParent) {
        return getBuilder(name).parent(modelParent);
    }

    public ModelBuilder blockItem(NonNullSupplier<? extends ItemLike> block) {
        return blockItem(block, "");
    }

    public ModelBuilder blockItem(NonNullSupplier<? extends ItemLike> block, String suffix) {
        return withExistingParent(name(block), ResourceLocation.fromNamespaceAndPath(modid(block), "block/" + name(block) + suffix));
    }

    public ModelBuilder blockWithInventoryModel(NonNullSupplier<? extends ItemLike> block) {
        return withExistingParent(name(block), ResourceLocation.fromNamespaceAndPath(modid(block), "block/" + name(block) + "_inventory"));
    }

    public ModelBuilder blockSprite(NonNullSupplier<? extends ItemLike> block) {
        return blockSprite(block, modLoc("block/" + name(block)));
    }

    public ModelBuilder blockSprite(NonNullSupplier<? extends ItemLike> block, ResourceLocation texture) {
        return generated(block, texture);
    }

    public ModelBuilder generated(NonNullSupplier<? extends ItemLike> item) {
        return generated(item, itemTexture(item));
    }

    public ModelBuilder generated(NonNullSupplier<? extends ItemLike> item, ResourceLocation... layers) {
        ModelBuilder result = withExistingParent(name(item), mcLoc("item/generated"));
        for (int i = 0; i < layers.length; i++) result.texture("layer" + i, layers[i]);
        return result;
    }

    public ModelBuilder handheld(NonNullSupplier<? extends ItemLike> item) {
        return handheld(item, itemTexture(item));
    }

    public ModelBuilder handheld(NonNullSupplier<? extends ItemLike> item, ResourceLocation texture) {
        return withExistingParent(name(item), mcLoc("item/handheld")).texture("layer0", texture);
    }
}
