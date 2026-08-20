package com.tterrag.registrate.fabric.mixin;

import com.mojang.serialization.Lifecycle;

import net.minecraft.core.DefaultedMappedRegistry;

import net.minecraft.core.MappedRegistry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(DefaultedMappedRegistry.class)
public abstract class DefaultedMappedRegistryMixin<T> extends MappedRegistry<T> {
    public DefaultedMappedRegistryMixin(ResourceKey<? extends Registry<T>> key, Lifecycle registryLifecycle) {
        super(key, registryLifecycle);
    }

    @Unique
    @Nullable
    public ResourceLocation port_lib$getKeyOrNull(T element) {
        return super.getKey(element);
    }
}