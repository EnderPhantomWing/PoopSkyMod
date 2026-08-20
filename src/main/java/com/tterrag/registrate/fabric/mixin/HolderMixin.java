package com.tterrag.registrate.fabric.mixin;

import com.tterrag.registrate.fabric.registry.extension.HolderExtension;
import net.minecraft.core.Holder;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderOwner;
import net.minecraft.resources.ResourceKey;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Holder.class)
public interface HolderMixin<T> extends HolderExtension<T> {
    @Mixin(Holder.Reference.class)
    public abstract static class ReferenceMixin<T> implements Holder<T> {
        @Shadow
        @Nullable
        private ResourceKey<T> key;

        @Shadow
        @Final
        private HolderOwner<T> owner;

        @Unique
        @Nullable
        public HolderLookup.RegistryLookup<T> port_lib$unwrapLookup() {
            return this.owner instanceof HolderLookup.RegistryLookup<T> rl ? rl : null;
        }

        @Unique
        @Nullable
        public ResourceKey<T> port_lib$getKey() {
            return this.key;
        }
    }
}
