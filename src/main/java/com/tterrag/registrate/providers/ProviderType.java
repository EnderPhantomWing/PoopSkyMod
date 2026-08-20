package com.tterrag.registrate.providers;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import javax.annotation.Nonnull;

import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.providers.loot.RegistrateLootTableProvider;
import com.tterrag.registrate.util.nullness.NonNullUnaryOperator;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

@FunctionalInterface
public interface ProviderType<T extends RegistrateProvider> {
    ProviderType<RegistrateDatapackProvider> DYNAMIC = registerServerData("dynamic", RegistrateDatapackProvider::new);
    ProviderType<RegistrateRecipeProvider> RECIPE = registerServerData("recipe", RegistrateRecipeProvider::new);
    ProviderType<RegistrateAdvancementProvider> ADVANCEMENT = registerServerData("advancement", RegistrateAdvancementProvider::new);
    ProviderType<RegistrateLootTableProvider> LOOT = registerServerData("loot", RegistrateLootTableProvider::new);
    ProviderType<RegistrateTagsProvider.IntrinsicImpl<Block>> BLOCK_TAGS = registerIntrinsicTag("tags/block", "blocks", Registries.BLOCK, block -> block.builtInRegistryHolder().key());
    ProviderType<RegistrateTagsProvider.Impl<Enchantment>> ENCHANTMENT_TAGS = registerDynamicTag("tags/enchantment", "enchantments", Registries.ENCHANTMENT);
    ProviderType<RegistrateItemTagsProvider> ITEM_TAGS = registerTag("tags/item", Registries.ITEM,
            c -> new RegistrateItemTagsProvider(c.parent(), c.type(), "items", c.output(), c.provider(), c.get(BLOCK_TAGS).contentsGetter()));
    ProviderType<RegistrateTagsProvider.IntrinsicImpl<Fluid>> FLUID_TAGS = registerIntrinsicTag("tags/fluid", "fluids", Registries.FLUID, fluid -> fluid.builtInRegistryHolder().key());
    ProviderType<RegistrateTagsProvider.IntrinsicImpl<EntityType<?>>> ENTITY_TAGS = registerIntrinsicTag("tags/entity", "entity_types", Registries.ENTITY_TYPE, entity -> entity.builtInRegistryHolder().key());
    ProviderType<RegistrateGenericProvider> GENERIC_SERVER = registerProvider("registrate_generic_server_provider",
            c -> new RegistrateGenericProvider(c.parent(), c.output(), c.provider(), EnvType.SERVER, c.type()));

    ProviderType<RegistrateBlockstateProvider> BLOCKSTATE = registerProvider("blockstate", c -> new RegistrateBlockstateProvider(c.parent()));
    ProviderType<RegistrateItemModelProvider> ITEM_MODEL = registerProvider("item_model", c -> new RegistrateItemModelProvider(c.parent()));
    ProviderType<RegistrateLangProvider> LANG = registerProvider("lang", c -> new RegistrateLangProvider(c.parent(), c.output()));
    ProviderType<RegistrateGenericProvider> GENERIC_CLIENT = registerProvider("registrate_generic_client_provider",
            c -> new RegistrateGenericProvider(c.parent(), c.output(), c.provider(), EnvType.CLIENT, c.type()));

    record Context<T extends RegistrateProvider>(ProviderType<T> type, AbstractRegistrate<?> parent,
            Map<ProviderType<?>, RegistrateProvider> existing, FabricDataOutput output,
            CompletableFuture<HolderLookup.Provider> provider) {
        @SuppressWarnings("unchecked")
        public <R extends RegistrateProvider> R get(ProviderType<R> other) { return (R) existing.get(other); }
    }

    T create(Context<T> context);

    interface SimpleServerDataFactory<T extends RegistrateProvider> extends ProviderType<T> {
        T create(AbstractRegistrate<?> parent, PackOutput output, CompletableFuture<HolderLookup.Provider> provider);
        @Override default T create(Context<T> context) { return create(context.parent(), context.output(), context.provider()); }
    }

    @Nonnull
    static <T extends RegistrateProvider> ProviderType<T> registerDelegate(String name, NonNullUnaryOperator<ProviderType<T>> factory) {
        final ProviderType<T>[] self = new ProviderType[1];
        self[0] = context -> factory.apply(self[0]).create(context);
        return register(name, self[0]);
    }

    @Nonnull
    static <T extends RegistrateProvider> ProviderType<T> register(String name, ProviderType<T> type) {
        RegistrateDataProvider.TYPES.put(name, type);
        return type;
    }

    @Nonnull
    static <T extends RegistrateProvider> ProviderType<T> registerServerData(String name, SimpleServerDataFactory<T> factory) {
        return register(name, factory);
    }

    @Nonnull
    static <T extends RegistrateProvider> ProviderType<T> registerProvider(String name, ProviderType<T> type) {
        return register(name, type);
    }

    @SuppressWarnings("unchecked")
    static <T, R extends RegistrateTagsProvider<T>> ProviderType<R> registerTag(String name,
            ResourceKey<? extends Registry<T>> key, ProviderType<R> type) {
        ProviderType<?> existing = RegistrateDataProvider.TAG_TYPES.get(key);
        if (existing != null) return (ProviderType<R>) existing;
        RegistrateDataProvider.TAG_TYPES.put(key, type);
        return register(name, type);
    }

    static <T> ProviderType<RegistrateTagsProvider.IntrinsicImpl<T>> registerIntrinsicTag(String providerName,
            String typeName, ResourceKey<? extends Registry<T>> registry, Function<T, ResourceKey<T>> keyExtractor) {
        return registerTag(providerName, registry, c -> new RegistrateTagsProvider.IntrinsicImpl<>(c.parent(), c.type(),
                typeName, c.output(), registry, c.provider(), keyExtractor));
    }

    static <T> ProviderType<RegistrateTagsProvider.Impl<T>> registerDynamicTag(String providerName,
            String typeName, ResourceKey<? extends Registry<T>> registry) {
        return registerTag(providerName, registry, c -> new RegistrateTagsProvider.Impl<>(c.parent(), c.type(),
                typeName, c.output(), registry, c.provider()));
    }
}
