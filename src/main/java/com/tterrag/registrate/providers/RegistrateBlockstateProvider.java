package com.tterrag.registrate.providers;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.fabric.ModelBuilder;

import net.fabricmc.api.EnvType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.models.BlockModelGenerators;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public class RegistrateBlockstateProvider implements RegistrateProvider {
    private final AbstractRegistrate<?> parent;
    private final Map<Block, ResourceLocation> blockstates = new LinkedHashMap<>();
    private final Map<ResourceLocation, ModelBuilder> models = new LinkedHashMap<>();

    public RegistrateBlockstateProvider(AbstractRegistrate<?> parent) {
        this.parent = parent;
    }

    @Override
    public EnvType getSide() {
        return EnvType.CLIENT;
    }

    void generate(BlockModelGenerators blockStateModelGenerator) {
        blockstates.clear();
        models.clear();
        parent.genData(ProviderType.BLOCKSTATE, this);
        models.forEach((id, model) -> blockStateModelGenerator.modelOutput.accept(blockModelId(id), model::json));
        blockstates.forEach((block, model) -> blockStateModelGenerator.blockStateOutput.accept(
                BlockModelGenerators.createSimpleBlock(block, blockModelId(model))));
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public String getName() {
        return "Registrate blockstates and block models";
    }

    public ResourceLocation modLoc(String path) {
        return ResourceLocation.fromNamespaceAndPath(parent.getModid(), path);
    }

    public ResourceLocation mcLoc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public ModelCollection models() {
        return new ModelCollection();
    }

    public void simpleBlock(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        simpleBlock(block, models().cubeAll(id.getPath(), ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "block/" + id.getPath())));
    }

    public void simpleBlock(Block block, ModelBuilder model) {
        blockstates.put(block, model.id());
    }

    private static ResourceLocation blockModelId(ResourceLocation id) {
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "block/" + id.getPath());
    }

    public final class ModelCollection {
        public ModelBuilder withExistingParent(String name, ResourceLocation modelParent) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(parent.getModid(), name.replaceFirst("^block/", ""));
            return models.computeIfAbsent(id, ModelBuilder::new).parent(modelParent);
        }
        public ModelBuilder cubeAll(String name, ResourceLocation texture) {
            return withExistingParent(name, mcLoc("block/cube_all")).texture("all", texture);
        }
    }
}
