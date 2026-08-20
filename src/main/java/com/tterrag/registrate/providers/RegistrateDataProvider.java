package com.tterrag.registrate.providers;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import javax.annotation.Nullable;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.tterrag.registrate.AbstractRegistrate;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;

/** Composite Registrate provider constructed from Fabric's PackOutput and registry lookup. */
public class RegistrateDataProvider implements DataProvider {
    static final BiMap<String, ProviderType<?>> TYPES = HashBiMap.create();
    static final Map<ResourceKey<? extends Registry<?>>, ProviderType<?>> TAG_TYPES = new ConcurrentHashMap<>();

    public static @Nullable String getTypeName(ProviderType<?> type) { return TYPES.inverse().get(type); }

    private final String mod;
    private final Map<ProviderType<?>, RegistrateProvider> subProviders = new LinkedHashMap<>();
    private final CompletableFuture<HolderLookup.Provider> registriesLookup;
    @Nullable
    private final RegistrateModelProvider modelProvider;

    public RegistrateDataProvider(AbstractRegistrate<?> parent, String modid, FabricDataOutput output,
            CompletableFuture<HolderLookup.Provider> registriesLookup, boolean includeClient, boolean includeServer) {
        this.mod = modid;
        this.registriesLookup = registriesLookup;
        parent.setDataProvider(this);
        EnumSet<EnvType> sides = EnumSet.noneOf(EnvType.class);
        if (includeServer) sides.add(EnvType.SERVER);
        if (includeClient) sides.add(EnvType.CLIENT);

        Map<ProviderType<?>, RegistrateProvider> known = new HashMap<>();
        for (DataProviderInitializer.Sorted sorted : parent.getDataGenInitializer().getSortedProviders()) {
            ProviderType<?> type = sorted.type();
            CompletableFuture<HolderLookup.Provider> lookup = registriesLookup;
            if (sorted.parent() != null && known.get(sorted.parent()) instanceof RegistrateLookupFillerProvider filler)
                lookup = filler.getFilledProvider();
            RegistrateProvider provider = create(type, parent, known, output, lookup);
            known.put(type, provider);
            if (sides.contains(provider.getSide())) subProviders.put(type, provider);
        }
        modelProvider = includeClient ? new RegistrateModelProvider(parent, output,
                (RegistrateBlockstateProvider) known.get(ProviderType.BLOCKSTATE),
                (RegistrateItemModelProvider) known.get(ProviderType.ITEM_MODEL)) : null;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static RegistrateProvider create(ProviderType type, AbstractRegistrate<?> parent,
            Map<ProviderType<?>, RegistrateProvider> known, FabricDataOutput output,
            CompletableFuture<HolderLookup.Provider> lookup) {
        return (RegistrateProvider) type.create(new ProviderType.Context(type, parent, known, output, lookup));
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return registriesLookup.thenCompose(ignored -> CompletableFuture.allOf(Stream.concat(
                subProviders.entrySet().stream()
                        .filter(entry -> entry.getKey() != ProviderType.BLOCKSTATE && entry.getKey() != ProviderType.ITEM_MODEL)
                        .map(entry -> entry.getValue().run(cache)),
                modelProvider == null ? Stream.empty() : Stream.of(modelProvider.run(cache)))
                .toArray(CompletableFuture[]::new)));
    }

    @Override
    public String getName() {
        return "Registrate Provider for " + mod + " [" + subProviders.values().stream()
                .map(DataProvider::getName).collect(Collectors.joining(", ")) + "]";
    }

    @SuppressWarnings("unchecked")
    public <P extends RegistrateProvider> Optional<P> getSubProvider(ProviderType<P> type) {
        return Optional.ofNullable((P) subProviders.get(type));
    }
}
