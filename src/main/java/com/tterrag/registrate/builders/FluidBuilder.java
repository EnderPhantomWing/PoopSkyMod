package com.tterrag.registrate.builders;

import java.util.function.Supplier;

import com.google.common.annotations.Beta;
import com.google.common.base.Preconditions;
import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.fabric.util.EnvExecutor;
import com.tterrag.registrate.fabric.SimpleFlowableFluid;
import com.tterrag.registrate.fabric.registry.DeferredHolder;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.providers.RegistrateLangProvider;
import com.tterrag.registrate.util.entry.FluidEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import com.tterrag.registrate.util.nullness.NonNullBiFunction;
import com.tterrag.registrate.util.nullness.NonNullConsumer;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import com.tterrag.registrate.util.nullness.NonNullSupplier;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;

/**
 * Fabric-native fluid builder. Fabric has no FluidType registry: physical behaviour belongs to
 * {@link SimpleFlowableFluid}, while client textures are installed in the fluid render handler registry.
 */
public class FluidBuilder<T extends SimpleFlowableFluid, P> extends AbstractBuilder<Fluid, T, P, FluidBuilder<T, P>> {

    public static <P> FluidBuilder<SimpleFlowableFluid.Flowing, P> create(AbstractRegistrate<?> owner, P parent, String name,
            BuilderCallback callback, ResourceLocation stillTexture, ResourceLocation flowingTexture) {
        return create(owner, parent, name, callback, stillTexture, flowingTexture, SimpleFlowableFluid.Flowing::new);
    }

    public static <T extends SimpleFlowableFluid, P> FluidBuilder<T, P> create(AbstractRegistrate<?> owner, P parent, String name,
            BuilderCallback callback, ResourceLocation stillTexture, ResourceLocation flowingTexture,
            NonNullFunction<SimpleFlowableFluid.Properties, T> fluidFactory) {
        return new FluidBuilder<>(owner, parent, name, callback, stillTexture, flowingTexture, fluidFactory);
    }

    private final String sourceName;
    private final String bucketName;
    private final ResourceLocation stillTexture;
    private final ResourceLocation flowingTexture;
    private final NonNullFunction<SimpleFlowableFluid.Properties, T> fluidFactory;
    private Boolean defaultSource;
    private Boolean defaultBlock;
    private Boolean defaultBucket;
    private NonNullConsumer<SimpleFlowableFluid.Properties> fluidProperties = $ -> {};
    private Supplier<Supplier<RenderType>> layer;
    private NonNullSupplier<? extends SimpleFlowableFluid> source;
    private int lightLevel;

    private FluidBuilder(AbstractRegistrate<?> owner, P parent, String name, BuilderCallback callback, ResourceLocation stillTexture,
            ResourceLocation flowingTexture, NonNullFunction<SimpleFlowableFluid.Properties, T> fluidFactory) {
        super(owner, parent, "flowing_" + name, callback, Registries.FLUID);
        this.sourceName = name;
        this.bucketName = name + "_bucket";
        this.stillTexture = stillTexture;
        this.flowingTexture = flowingTexture;
        this.fluidFactory = fluidFactory;
        defaultSource();
        defaultBlock();
        defaultBucket();
        renderType(() -> () -> RenderType.translucent());
    }

    /** Configure Fabric fluid behaviour. */
    public FluidBuilder<T, P> fluidProperties(NonNullConsumer<SimpleFlowableFluid.Properties> consumer) {
        fluidProperties = fluidProperties.andThen(consumer);
        return this;
    }

    /** Alias retained for the old fluent position, now receiving Fabric fluid properties. */
    public FluidBuilder<T, P> properties(NonNullConsumer<SimpleFlowableFluid.Properties> consumer) {
        return fluidProperties(consumer);
    }

    /** Set luminance for the generated liquid block. This replaces FluidType.Properties#lightLevel. */
    public FluidBuilder<T, P> lightLevel(int value) {
        lightLevel = value;
        return this;
    }

    public FluidBuilder<T, P> defaultLang() {
        return lang(RegistrateLangProvider.toEnglishName(sourceName));
    }

    public FluidBuilder<T, P> lang(String name) {
        return setData(ProviderType.LANG, (ctx, prov) -> prov.add("fluid." + getOwner().getModid() + "." + sourceName, name));
    }

    public FluidBuilder<T, P> renderType(Supplier<Supplier<RenderType>> layer) {
        this.layer = layer;
        return this;
    }

    public FluidBuilder<T, P> defaultSource() {
        if (defaultSource == Boolean.FALSE) throw new IllegalStateException("Only one call to source/defaultSource is allowed");
        defaultSource = true;
        return this;
    }

    public FluidBuilder<T, P> source(NonNullFunction<SimpleFlowableFluid.Properties, ? extends SimpleFlowableFluid> factory) {
        if (defaultSource == Boolean.FALSE) throw new IllegalStateException("Only one call to source/defaultSource is allowed");
        defaultSource = false;
        sourceFactory = factory;
        return this;
    }

    private NonNullFunction<SimpleFlowableFluid.Properties, ? extends SimpleFlowableFluid> sourceFactory = SimpleFlowableFluid.Source::new;

    public FluidBuilder<T, P> defaultBlock() {
        if (defaultBlock == Boolean.FALSE) throw new IllegalStateException("Only one call to block/noBlock is allowed");
        defaultBlock = true;
        return this;
    }

    public BlockBuilder<LiquidBlock, FluidBuilder<T, P>> block() {
        return block(LiquidBlock::new);
    }

    public <B extends LiquidBlock> BlockBuilder<B, FluidBuilder<T, P>> block(
            NonNullBiFunction<T, BlockBehaviour.Properties, B> factory) {
        if (defaultBlock == Boolean.FALSE) throw new IllegalStateException("Only one call to block/noBlock is allowed");
        defaultBlock = false;
        return getOwner().block(this, sourceName, properties -> factory.apply(asSupplier().get(), properties))
                .properties(properties -> properties.noCollission().replaceable().strength(100.0F)
                        .lightLevel(state -> lightLevel));
    }

    @Beta
    public FluidBuilder<T, P> noBlock() {
        if (defaultBlock == Boolean.FALSE) throw new IllegalStateException("Only one call to block/noBlock is allowed");
        defaultBlock = false;
        return this;
    }

    public FluidBuilder<T, P> defaultBucket() {
        if (defaultBucket == Boolean.FALSE) throw new IllegalStateException("Only one call to bucket/noBucket is allowed");
        defaultBucket = true;
        return this;
    }

    public ItemBuilder<BucketItem, FluidBuilder<T, P>> bucket() {
        return bucket(BucketItem::new);
    }

    public <I extends BucketItem> ItemBuilder<I, FluidBuilder<T, P>> bucket(
            NonNullBiFunction<SimpleFlowableFluid, Item.Properties, I> factory) {
        if (defaultBucket == Boolean.FALSE) throw new IllegalStateException("Only one call to bucket/noBucket is allowed");
        defaultBucket = false;
        return getOwner().item(this, bucketName, properties -> factory.apply(getSource(), properties))
                .properties(properties -> properties.craftRemainder(Items.BUCKET).stacksTo(1));
    }

    @Beta
    public FluidBuilder<T, P> noBucket() {
        if (defaultBucket == Boolean.FALSE) throw new IllegalStateException("Only one call to bucket/noBucket is allowed");
        defaultBucket = false;
        return this;
    }

    @SafeVarargs
    public final FluidBuilder<T, P> tag(TagKey<Fluid>... tags) {
        return this.tag(ProviderType.FLUID_TAGS, tags);
    }

    @SafeVarargs
    public final FluidBuilder<T, P> removeTag(TagKey<Fluid>... tags) {
        return this.removeTag(ProviderType.FLUID_TAGS, tags);
    }

    private SimpleFlowableFluid getSource() {
        return Preconditions.checkNotNull(source, "Fluid has no source entry: " + sourceName).get();
    }

    private SimpleFlowableFluid.Properties makeProperties() {
        SimpleFlowableFluid.Properties properties = new SimpleFlowableFluid.Properties(this::getSource, asSupplier());
        fluidProperties.accept(properties);
        return properties;
    }

    @Override
    protected T createEntry() {
        return fluidFactory.apply(makeProperties());
    }

    @Override
    public FluidEntry<T> register() {
        if (defaultBlock == Boolean.TRUE) block().register();
        if (defaultBucket == Boolean.TRUE) bucket().register();
        if (defaultSource == null) throw new IllegalStateException("Fluid must have a source version: " + getName());

        RegistryEntry<Fluid, SimpleFlowableFluid> sourceEntry = getOwner().simple(this, sourceName, Registries.FLUID,
                () -> sourceFactory.apply(makeProperties()));
        source = sourceEntry::get;

        FluidEntry<T> result = (FluidEntry<T>) super.register();
        EnvExecutor.runWhenOn(EnvType.CLIENT, () -> () -> getOwner().addRegisterCallback(
                Registries.FLUID, () -> registerRenderHandler(result.get())));
        return result;
    }

    private void registerRenderHandler(T flowing) {
        SimpleFlowableFluid sourceFluid = getSource();
        FluidRenderHandlerRegistry.INSTANCE.register(sourceFluid, flowing, new SimpleFluidRenderHandler(stillTexture, flowingTexture));
        if (layer != null) BlockRenderLayerMap.INSTANCE.putFluids(layer.get().get(), sourceFluid, flowing);
    }

    @Override
    protected RegistryEntry<Fluid, T> createEntryWrapper(DeferredHolder<Fluid, T> delegate) {
        return new FluidEntry<>(getOwner(), delegate);
    }
}
