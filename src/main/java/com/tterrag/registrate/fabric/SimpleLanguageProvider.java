package com.tterrag.registrate.fabric;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

/** Keeps Registrate's imperative language-entry API on top of Fabric datagen. */
public abstract class SimpleLanguageProvider extends FabricLanguageProvider {
    private final Map<String, String> entries = new LinkedHashMap<>();

    protected SimpleLanguageProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(output, registryLookup);
    }

    protected SimpleLanguageProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registryLookup, String languageCode) {
        super(output, languageCode, registryLookup);
    }

    @Override
    public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder builder) {
        entries.forEach(builder::add);
    }

    public void add(String key, String value) {
        entries.put(key, value);
    }
}
