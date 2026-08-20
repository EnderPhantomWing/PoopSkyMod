package com.tterrag.registrate.fabric;

import java.util.Optional;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/** Loader-native base class for Registrate flowing fluids on Fabric. */
public abstract class SimpleFlowableFluid extends FlowingFluid {
    private final Supplier<? extends Fluid> flowing;
    private final Supplier<? extends Fluid> still;
    @Nullable private final Supplier<? extends Item> bucket;
    @Nullable private final Supplier<? extends LiquidBlock> block;
    private final boolean infinite;
    private final int flowSpeed, levelDecreasePerBlock, tickRate;
    private final float blastResistance;

    protected SimpleFlowableFluid(Properties properties) {
        flowing = properties.flowing;
        still = properties.still;
        bucket = properties.bucket;
        block = properties.block;
        infinite = properties.infinite;
        flowSpeed = properties.flowSpeed;
        levelDecreasePerBlock = properties.levelDecreasePerBlock;
        tickRate = properties.tickRate;
        blastResistance = properties.blastResistance;
    }

    @Override public Optional<SoundEvent> getPickupSound() { return Optional.of(defaultFluidState().is(FluidTags.LAVA) ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL); }
    @Override public Fluid getFlowing() { return flowing.get(); }
    @Override public Fluid getSource() { return still.get(); }
    @Override protected boolean canConvertToSource(Level level) { return infinite; }
    @Override protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) { BlockEntity entity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null; Block.dropResources(state, level, pos, entity); }
    @Override protected int getSlopeFindDistance(LevelReader level) { return flowSpeed; }
    @Override protected int getDropOff(LevelReader level) { return levelDecreasePerBlock; }
    @Override public Item getBucket() { return bucket == null ? Items.AIR : bucket.get(); }
    @Override protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction) { return direction == Direction.DOWN && !isSame(fluid); }
    @Override public int getTickDelay(LevelReader level) { return tickRate; }
    @Override protected float getExplosionResistance() { return blastResistance; }
    @Override protected BlockState createLegacyBlock(FluidState state) { return block == null ? Blocks.AIR.defaultBlockState() : block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state)); }
    @Override public boolean isSame(Fluid fluid) { return fluid == still.get() || fluid == flowing.get(); }

    public static class Flowing extends SimpleFlowableFluid {
        public Flowing(Properties properties) { super(properties); registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7)); }
        @Override protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) { super.createFluidStateDefinition(builder); builder.add(LEVEL); }
        @Override public int getAmount(FluidState state) { return state.getValue(LEVEL); }
        @Override public boolean isSource(FluidState state) { return false; }
    }

    public static class Source extends SimpleFlowableFluid {
        public Source(Properties properties) { super(properties); }
        @Override public int getAmount(FluidState state) { return 8; }
        @Override public boolean isSource(FluidState state) { return true; }
    }

    public static class Properties {
        private final Supplier<? extends Fluid> still, flowing;
        private boolean infinite;
        @Nullable private Supplier<? extends Item> bucket;
        @Nullable private Supplier<? extends LiquidBlock> block;
        private int flowSpeed = 4, levelDecreasePerBlock = 1, tickRate = 5;
        private float blastResistance = 1.0F;
        public Properties(Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing) { this.still = still; this.flowing = flowing; }
        public Properties canMultiply() { infinite = true; return this; }
        /** Forge's former name for {@link #canMultiply()}. */
        public Properties canConvertToSource(boolean value) { infinite = value; return this; }
        public Properties bucket(Supplier<? extends Item> value) { bucket = value; return this; }
        public Properties block(Supplier<? extends LiquidBlock> value) { block = value; return this; }
        public Properties flowSpeed(int value) { flowSpeed = value; return this; }
        public Properties levelDecreasePerBlock(int value) { levelDecreasePerBlock = value; return this; }
        public Properties blastResistance(float value) { blastResistance = value; return this; }
        public Properties tickRate(int value) { tickRate = value; return this; }
    }
}
