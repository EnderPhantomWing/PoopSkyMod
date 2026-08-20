package com.tterrag.registrate.providers;

import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.tterrag.registrate.AbstractRegistrate;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;

/** Generates Registrate dynamic registry entries with Fabric's native codec provider. */
public class RegistrateDatapackProvider extends FabricDynamicRegistryProvider implements RegistrateLookupFillerProvider {
    private final AbstractRegistrate<?> parent;
    private final FabricDataOutput output;
    private final CompletableFuture<HolderLookup.Provider> registries;

    public RegistrateDatapackProvider(AbstractRegistrate<?> parent, PackOutput output,
            CompletableFuture<HolderLookup.Provider> registries) {
        super(requireFabricOutput(output), registries);
        this.parent = parent;
        this.output = (FabricDataOutput) output;
        this.registries = registries;
    }

    private static FabricDataOutput requireFabricOutput(PackOutput output) {
        if (output instanceof FabricDataOutput fabricOutput) return fabricOutput;
        throw new IllegalArgumentException("Dynamic registry generation requires FabricDataOutput");
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        for (ResourceKey<? extends Registry<?>> key : parent.getDataGenInitializer().getDatapackRegistryKeys()) {
            if (key.equals(Registries.LEVEL_STEM)) continue;
            addAll(entries, registries, key);
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        CompletableFuture<?> standard = super.run(cache);
        if (!parent.getDataGenInitializer().getDatapackRegistryKeys().contains(Registries.LEVEL_STEM)) {
            return standard;
        }
        CompletableFuture<?> dimensions = registries.thenCompose(provider -> {
            DynamicOps<JsonElement> ops = provider.createSerializationContext(JsonOps.INSTANCE);
            PackOutput.PathProvider paths = output.createRegistryElementsPathProvider(Registries.LEVEL_STEM);
            return CompletableFuture.allOf(provider.lookupOrThrow(Registries.LEVEL_STEM).listElements()
                    .filter(holder -> holder.key().location().getNamespace().equals(output.getModId()))
                    .map(holder -> LevelStem.CODEC.encodeStart(ops, holder.value()).mapOrElse(
                            json -> DataProvider.saveStable(cache, json, paths.json(holder.key().location())),
                            error -> CompletableFuture.failedFuture(new IllegalStateException(
                                    "Couldn't generate dimension '" + holder.key().location() + "': " + error.message()))))
                    .toArray(CompletableFuture[]::new));
        });
        return CompletableFuture.allOf(standard, dimensions);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void addAll(Entries entries, HolderLookup.Provider registries,
            ResourceKey<? extends Registry<?>> key) {
        entries.addAll(registries.lookupOrThrow((ResourceKey) key));
    }

    @Override public CompletableFuture<HolderLookup.Provider> getFilledProvider() { return registries; }
    @Override public EnvType getSide() { return EnvType.SERVER; }
    @Override public String getName() { return "Registrate dynamic registries"; }
}
