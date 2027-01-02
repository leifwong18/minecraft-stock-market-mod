package com.leif.mcstockmarket.experimental.showcase;

import com.leif.mcstockmarket.core.MacroSeason;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * EXPERIMENTAL SHOWCASE BLOCK 1: Wall Street Charging Bull Statue / Bear Monument.
 * - Shift + Right-Click toggles between Golden Bull Statue & Obsidian Bear Monument!
 * - Right-Click displays the live server Bull/Bear Sentiment Index, Macro Season, Hot & Cold stocks.
 * - Emits subtle golden particles in Bull/Recovery and frosty sparks in Bear/Winter.
 */
public class WallStreetBullStatueBlock extends Block {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty BEAR_VARIANT = BooleanProperty.create("bear_variant");
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

    public WallStreetBullStatueBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(BEAR_VARIANT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BEAR_VARIANT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(BEAR_VARIANT, false);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && sp.getServer() != null) {
            if (sp.isShiftKeyDown()) {
                boolean nextBear = !state.getValue(BEAR_VARIANT);
                level.setBlock(pos, state.setValue(BEAR_VARIANT, nextBear), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.5f, nextBear ? 0.7f : 1.3f);
                sp.sendSystemMessage(Component.translatable(
                        nextBear ? "msg.mc_stock_market.showcase.switched_bear" : "msg.mc_stock_market.showcase.switched_bull"));
            } else {
                MarketEngine engine = StockMarketSavedData.get(sp.getServer()).getEngine();
                MacroSeason s = engine.getMacroSeason();
                double etfPrice = engine.getStock(StockId.ETF).getPrice();
                double etfChg = engine.getStock(StockId.ETF).getChangePercent() * 100.0;
                sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.showcase.bull_brief",
                        Component.translatable(s.getNameTranslationKey()),
                        String.format("%.2f", etfPrice),
                        String.format("%+.2f%%", etfChg),
                        engine.getHotStock().getCode(),
                        engine.getColdStock().getCode()));
                level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.5f, 1.15f);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) != 0) return;
        boolean bear = state.getValue(BEAR_VARIANT);
        double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
        double y = pos.getY() + 0.85 + random.nextDouble() * 0.4;
        double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
        level.addParticle(bear ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD, x, y, z, 0.0, 0.02, 0.0);
    }
}
