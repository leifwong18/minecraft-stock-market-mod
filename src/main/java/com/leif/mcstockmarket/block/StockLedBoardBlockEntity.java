package com.leif.mcstockmarket.block;

import com.leif.mcstockmarket.ModConfig;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FxPair;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.StockState;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.function.Consumer;

/**
 * BlockEntity backing the rebuilt Wall LED Market Board (v1.6.0).
 * Supports 2D multi-block walls (up to 6x4), 3 switchable display modes
 * (0=Market Overview, 1=Single-Stock Big K-Line, 2=Central Bank FX Wall),
 * wall-wide state synchronization, redstone alert output (strength 15), and comparator analog signal (0..15).
 */
public class StockLedBoardBlockEntity extends BlockEntity {
    public static final int MODE_OVERVIEW = 0;
    public static final int MODE_KLINE = 1;
    public static final int MODE_FX = 2;

    public static final List<String> MONITOR_TARGETS = List.of(
            "DSM", "IGS", "BKC", "EEX", "VAG", "RST", "ETF", "EMR/CR", "DIA/CR", "NET/CR", "BREAKER"
    );

    // Display Mode: 0=OVERVIEW, 1=SINGLE_KLINE, 2=FX_BOARD
    private int displayMode = MODE_OVERVIEW;
    // Alert Modes: 0=OFF, 1=BELOW_THRESHOLD (-10%), 2=ABOVE_THRESHOLD (+10%), 3=LIMIT_OR_BREAKER
    private String boundTarget = "DSM";
    private int alertMode = 0;
    private double thresholdPrice = 90.0;
    private int analogSignal = 0;
    private int tickCounter = 0;

    public StockLedBoardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STOCK_LED_BOARD.get(), pos, state);
    }

    public int getDisplayMode() { return displayMode; }
    public String getBoundTarget() { return boundTarget; }
    public int getAlertMode() { return alertMode; }
    public double getThresholdPrice() { return thresholdPrice; }
    public int getAnalogSignal() { return analogSignal; }

    public void copySettingsFrom(StockLedBoardBlockEntity other) {
        if (other == null) return;
        this.displayMode = other.displayMode;
        this.boundTarget = other.boundTarget;
        this.alertMode = other.alertMode;
        this.thresholdPrice = other.thresholdPrice;
        setChanged();
        syncBlock();
    }

    public void cycleDisplayMode(ServerPlayer player) {
        int nextMode = (this.displayMode + 1) % 3;
        forEachConnectedBoard(be -> {
            be.displayMode = nextMode;
            be.setChanged();
            be.syncBlock();
        });
        playClickSound(player, 1.15f);
        Component modeLabel = Component.translatable("led.mc_stock_market.mode." + nextMode);
        player.displayClientMessage(Component.translatable("msg.mc_stock_market.led.mode",
                modeLabel, boundTarget), true);
    }

    public void cycleTarget(ServerPlayer player) {
        int idx = MONITOR_TARGETS.indexOf(boundTarget);
        String nextTarget = MONITOR_TARGETS.get((idx + 1) % MONITOR_TARGETS.size());
        this.boundTarget = nextTarget;
        recalibrateThreshold(player.getServer());
        double newThreshold = this.thresholdPrice;
        forEachConnectedBoard(be -> {
            be.boundTarget = nextTarget;
            be.thresholdPrice = newThreshold;
            be.setChanged();
            be.syncBlock();
        });
        playClickSound(player, 1.0f);
        player.displayClientMessage(Component.translatable("msg.mc_stock_market.led.bind",
                boundTarget, alertModeLabel(), String.format("%.2f", thresholdPrice)), true);
    }

    public void cycleAlertMode(ServerPlayer player) {
        int nextAlert = (this.alertMode + 1) % 4;
        this.alertMode = nextAlert;
        recalibrateThreshold(player.getServer());
        double newThreshold = this.thresholdPrice;
        forEachConnectedBoard(be -> {
            be.alertMode = nextAlert;
            be.thresholdPrice = newThreshold;
            be.setChanged();
            be.syncBlock();
        });
        playClickSound(player, 0.85f);
        player.displayClientMessage(Component.translatable("msg.mc_stock_market.led.bind",
                boundTarget, alertModeLabel(), String.format("%.2f", thresholdPrice)), true);
    }

    public void openConfigScreen(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        double curPrice = 100.0;
        if (server != null) {
            MarketEngine engine = StockMarketSavedData.get(server).getEngine();
            curPrice = resolveCurrentPrice(engine, EngineConfig.fromModConfig());
        }
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(player, false, 0);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                new com.leif.mcstockmarket.network.LedBoardOpenPayload(
                        worldPosition, displayMode, boundTarget, alertMode, thresholdPrice, curPrice));
    }

    public void applyWallConfig(ServerPlayer player, int newDisplayMode, String newTarget,
                                int newAlertMode, double newThreshold, boolean autoThreshold) {
        int clampedMode = Math.floorMod(newDisplayMode, 3);
        String validTarget = MONITOR_TARGETS.contains(newTarget) ? newTarget : this.boundTarget;
        int clampedAlert = Math.floorMod(newAlertMode, 4);

        this.displayMode = clampedMode;
        this.boundTarget = validTarget;
        this.alertMode = clampedAlert;
        if (autoThreshold || !Double.isFinite(newThreshold) || newThreshold <= 0.0) {
            recalibrateThreshold(player.getServer());
        } else {
            this.thresholdPrice = Math.max(0.01, Math.min(1_000_000.0, newThreshold));
        }

        double finalThreshold = this.thresholdPrice;
        forEachConnectedBoard(be -> {
            be.displayMode = clampedMode;
            be.boundTarget = validTarget;
            be.alertMode = clampedAlert;
            be.thresholdPrice = finalThreshold;
            be.tickCounter = 19; // Force immediate redstone/comparator refresh on next tick
            be.setChanged();
            be.syncBlock();
        });
        playClickSound(player, 1.1f);
        Component modeLabel = Component.translatable("led.mc_stock_market.mode." + clampedMode);
        player.displayClientMessage(Component.translatable("msg.mc_stock_market.led.saved",
                modeLabel, validTarget, alertModeLabel(), String.format("%.2f", finalThreshold)), true);
    }

    private void playClickSound(ServerPlayer player, float pitch) {
        player.level().playSound(null, worldPosition,
                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.45f, pitch);
    }

    /**
     * Propagates an update across all contiguous same-facing StockLedBoardBlockEntities
     * in the same wall plane (left/right/up/down, up to 36 panels).
     */
    public void forEachConnectedBoard(Consumer<StockLedBoardBlockEntity> action) {
        if (level == null || !(getBlockState().getBlock() instanceof StockLedBoardBlock)) {
            action.accept(this);
            return;
        }
        Direction facing = getBlockState().getValue(StockLedBoardBlock.FACING);
        Direction rightDir = facing.getCounterClockWise();
        Direction leftDir = facing.getClockWise();
        Direction[] planeDirs = {leftDir, rightDir, Direction.UP, Direction.DOWN};

        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        visited.add(worldPosition);
        queue.add(worldPosition);

        while (!queue.isEmpty() && visited.size() <= 36) {
            BlockPos cur = queue.poll();
            if (level.getBlockEntity(cur) instanceof StockLedBoardBlockEntity be) {
                action.accept(be);
            }
            for (Direction d : planeDirs) {
                BlockPos next = cur.relative(d);
                if (visited.contains(next)) continue;
                BlockState ns = level.getBlockState(next);
                if (ns.getBlock() instanceof StockLedBoardBlock && ns.getValue(StockLedBoardBlock.FACING) == facing) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
    }

    private void recalibrateThreshold(MinecraftServer server) {
        if (server == null) return;
        MarketEngine engine = StockMarketSavedData.get(server).getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        double cur = resolveCurrentPrice(engine, cfg);
        if (alertMode == 1) {
            thresholdPrice = cur * 0.90;
        } else if (alertMode == 2) {
            thresholdPrice = cur * 1.10;
        } else {
            thresholdPrice = cur;
        }
    }

    public String alertModeLabel() {
        return switch (alertMode) {
            case 1 -> "BELOW";
            case 2 -> "ABOVE";
            case 3 -> "LIMIT/BREAKER";
            default -> "OFF";
        };
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StockLedBoardBlockEntity be) {
        be.tickCounter++;
        if (be.tickCounter % 20 != 0) return;
        if (level.getServer() == null) return;

        boolean redstoneEnabled;
        try {
            redstoneEnabled = ModConfig.ENABLE_REDSTONE_OUTPUT.get();
        } catch (IllegalStateException e) {
            redstoneEnabled = true;
        }

        MarketEngine engine = StockMarketSavedData.get(level.getServer()).getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();

        boolean shouldPower = false;
        int newAnalog = 0;

        if (redstoneEnabled) {
            double cur = be.resolveCurrentPrice(engine, cfg);
            double base = be.resolveBasePrice(cfg);
            if (base > 0.0) {
                // Map 50%..200% of base price smoothly onto comparator 0..15
                double norm = (cur - base * 0.5) / (base * 1.5);
                newAnalog = Math.max(0, Math.min(15, (int) Math.round(norm * 15.0)));
            }

            if ("BREAKER".equals(be.boundTarget)) {
                shouldPower = engine.isCircuitBreakerActive();
                newAnalog = shouldPower ? 15 : 0;
            } else if (be.alertMode == 1) {
                shouldPower = cur <= be.thresholdPrice;
            } else if (be.alertMode == 2) {
                shouldPower = cur >= be.thresholdPrice;
            } else if (be.alertMode == 3) {
                shouldPower = engine.isCircuitBreakerActive();
                Optional<StockId> sid = StockId.fromCode(be.boundTarget);
                if (sid.isPresent()) {
                    StockState st = engine.getStock(sid.get());
                    double lim = st.isStStatus() ? cfg.stLimitPct : cfg.normalLimitPct;
                    if (Math.abs(st.getChangePercent()) >= lim * 0.90) {
                        shouldPower = true;
                    }
                }
            }
        }

        boolean wasPowered = state.getValue(StockLedBoardBlock.POWERED);
        boolean analogChanged = (newAnalog != be.analogSignal);
        be.analogSignal = newAnalog;

        if (wasPowered != shouldPower) {
            level.setBlock(pos, state.setValue(StockLedBoardBlock.POWERED, shouldPower), 3);
            level.updateNeighborsAt(pos, state.getBlock());
            BlockPos wallPos = pos.relative(state.getValue(StockLedBoardBlock.FACING).getOpposite());
            level.updateNeighborsAt(wallPos, state.getBlock());
            be.setChanged();
        } else if (analogChanged) {
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
            be.setChanged();
        }
    }

    private double resolveCurrentPrice(MarketEngine engine, EngineConfig cfg) {
        Optional<StockId> sid = StockId.fromCode(boundTarget);
        if (sid.isPresent()) {
            return engine.getStock(sid.get()).getPrice();
        }
        Optional<FxPair> fx = FxPair.fromInput(boundTarget);
        if (fx.isPresent()) {
            return engine.getFxPool(fx.get()).getCurrentSpotRate(cfg);
        }
        return 100.0;
    }

    private double resolveBasePrice(EngineConfig cfg) {
        Optional<StockId> sid = StockId.fromCode(boundTarget);
        if (sid.isPresent()) return sid.get().getBasePrice();
        Optional<FxPair> fx = FxPair.fromInput(boundTarget);
        if (fx.isPresent()) return cfg.getBaseRate(fx.get());
        return 100.0;
    }

    private void syncBlock() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("display_mode", displayMode);
        tag.putString("target", boundTarget);
        tag.putInt("mode", alertMode);
        tag.putDouble("threshold", thresholdPrice);
        tag.putInt("analog", analogSignal);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        displayMode = tag.contains("display_mode") ? Math.floorMod(tag.getInt("display_mode"), 3) : MODE_OVERVIEW;
        if (tag.contains("target")) boundTarget = tag.getString("target");
        alertMode = tag.getInt("mode");
        thresholdPrice = tag.contains("threshold") ? tag.getDouble("threshold") : 90.0;
        analogSignal = tag.getInt("analog");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
