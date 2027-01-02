package com.leif.mcstockmarket.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * EXPERIMENTAL SHOWCASE BLOCK 2: Wall-mounted 2x1 Personal Profit Curve Frame.
 * Automatically binds to the player who placed it and renders their personal net worth curve live!
 * Right-click toggles Privacy Mode (hides exact CR figures, showing % curve only).
 */
public class ProfitCurveFrameBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE_N = Block.box(0, 1, 14, 16, 15, 16);
    private static final VoxelShape SHAPE_S = Block.box(0, 1, 0, 16, 15, 2);
    private static final VoxelShape SHAPE_W = Block.box(14, 1, 0, 16, 15, 16);
    private static final VoxelShape SHAPE_E = Block.box(0, 1, 0, 2, 15, 16);

    public ProfitCurveFrameBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction d = ctx.getClickedFace();
        if (d.getAxis().isHorizontal()) {
            return this.defaultBlockState().setValue(FACING, d);
        }
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SHAPE_S;
            case WEST -> SHAPE_W;
            case EAST -> SHAPE_E;
            default -> SHAPE_N;
        };
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ProfitCurveFrameBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return type == com.leif.mcstockmarket.registry.ModBlockEntities.PROFIT_CURVE_FRAME.get()
                ? (lvl, pos, st, be) -> ProfitCurveFrameBlockEntity.serverTick(lvl, pos, st, (ProfitCurveFrameBlockEntity) be)
                : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof ServerPlayer sp
                && level.getBlockEntity(pos) instanceof ProfitCurveFrameBlockEntity be) {
            be.bindOwner(sp.getUUID(), sp.getName().getString());
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp
                && level.getBlockEntity(pos) instanceof ProfitCurveFrameBlockEntity be) {
            be.refreshFromServer();
            boolean priv = be.togglePrivacy();
            sp.sendSystemMessage(Component.translatable(
                    priv ? "msg.mc_stock_market.showcase.privacy_on" : "msg.mc_stock_market.showcase.privacy_off"));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
