package com.leif.mcstockmarket.block;

import com.leif.mcstockmarket.ModConfig;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.events.WorldEventListener;
import com.leif.mcstockmarket.network.ModNetwork;
import com.leif.mcstockmarket.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Stock Redstone Sensor Block (v2.0.0):
 * Outputs 0..15 redstone signal based on live stock price, daily change %, or market state (night/winter/breaker).
 * Right-click opens the crisp zero-blur RedstoneSensorScreen!
 */
public class StockRedstoneSensorBlock extends Block implements EntityBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public StockRedstoneSensorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StockRedstoneSensorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return type == ModBlockEntities.STOCK_REDSTONE_SENSOR.get()
                ? (lvl, pos, st, be) -> StockRedstoneSensorBlockEntity.serverTick(lvl, pos, st, (StockRedstoneSensorBlockEntity) be)
                : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof ServerPlayer sp && sp.getServer() != null) {
            if (level.getBlockEntity(pos) instanceof StockRedstoneSensorBlockEntity be) {
                be.recomputePowerNow();
            }
            // v2.0.0 Fintech self-linkage: placing Stock Redstone Sensor has 65% chance to boost RST (+14)!
            if (sp.getRandom().nextDouble() < 0.65) {
                StockMarketSavedData data = StockMarketSavedData.get(sp.getServer());
                double applied = data.getEngine().injectPlayerSentiment(
                        sp.getUUID(), sp.getName().getString(), StockId.RST, +14.0,
                        Math.max(1, sp.getServer().getPlayerCount()), EngineConfig.fromModConfig());
                WorldEventListener.showActionBarLink(sp, data.getEngine(), StockId.RST, applied);
                data.setDirty();
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            if (level.getBlockEntity(pos) instanceof StockRedstoneSensorBlockEntity be) {
                be.recomputePowerNow();
                ModNetwork.syncToPlayerWithRedstoneSensor(sp, pos, be.getStockCode(), be.getMode(), be.getThreshold(), be.getCurrentPower());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        try {
            if (!ModConfig.ENABLE_REDSTONE_OUTPUT.get()) return 0;
        } catch (IllegalStateException ignored) {}
        if (level.getBlockEntity(pos) instanceof StockRedstoneSensorBlockEntity be) {
            return be.getCurrentPower();
        }
        return 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }
}
