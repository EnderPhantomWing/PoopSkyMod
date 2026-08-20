package com.tterrag.registrate.providers;

import com.tterrag.registrate.AbstractRegistrate;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricModelProvider;
import net.minecraft.data.models.BlockModelGenerators;
import net.minecraft.data.models.ItemModelGenerators;

/** Coordinates Registrate's blockstate and item-model callbacks in one Fabric model pass. */
final class RegistrateModelProvider extends FabricModelProvider implements RegistrateProvider {
    private final RegistrateBlockstateProvider blockstates;
    private final RegistrateItemModelProvider items;

    RegistrateModelProvider(AbstractRegistrate<?> parent, FabricDataOutput output,
            RegistrateBlockstateProvider blockstates, RegistrateItemModelProvider items) {
        super(output);
        this.blockstates = blockstates;
        this.items = items;
    }

    @Override
    public EnvType getSide() {
        return EnvType.CLIENT;
    }

    @Override
    public String getName() {
        return "Registrate models";
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators blockStateModelGenerator) {
        blockstates.generate(blockStateModelGenerator);
    }

    @Override
    public void generateItemModels(ItemModelGenerators itemModelGenerator) {
        items.generate(itemModelGenerator);
    }
}
