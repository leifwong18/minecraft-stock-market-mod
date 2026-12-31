package com.leif.mcstockmarket.block;

import com.leif.mcstockmarket.network.ModNetwork;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Dual-Mode CR Self-Service Vending Machine Block (v1.7.0).
 * Right-click opens the System Daily Market (stock-priced daily sales & buybacks)
 * and the Server-Wide Player Free Market!
 */
public class CrVendingMachineBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<CrVendingMachineBlock> CODEC = simpleCodec(CrVendingMachineBlock::new);

    public CrVendingMachineBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            ModNetwork.syncToPlayer(serverPlayer, true, ModNetwork.SCREEN_VENDING);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
