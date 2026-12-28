package com.leif.mcstockmarket.api;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FxPair;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import net.minecraft.server.MinecraftServer;

import java.util.Optional;
import java.util.UUID;

/**
 * Public cross-mod integration API for sharing CR accounts, debt status, stock sentiment, and FX rates.
 */
public final class StockMarketAPI {
    private StockMarketAPI() {}

    public static double getBalance(MinecraftServer server, UUID playerId) {
        if (server == null || playerId == null) return 0.0;
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = StockMarketSavedData.get(server).getEngine()
                .getOrCreateAccount(playerId, playerId.toString().substring(0, 8), cfg);
        return acc.getBalance();
    }

    public static boolean addBalance(MinecraftServer server, UUID playerId, double amount) {
        if (server == null || playerId == null || !Double.isFinite(amount)) return false;
        StockMarketSavedData data = StockMarketSavedData.get(server);
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = data.getEngine()
                .getOrCreateAccount(playerId, playerId.toString().substring(0, 8), cfg);
        if (amount < 0.0 && acc.getBalance() + amount < -1e-6) {
            return false;
        }
        acc.addBalance(amount);
        data.setDirty();
        return true;
    }

    public static double getDebt(MinecraftServer server, UUID playerId) {
        if (server == null || playerId == null) return 0.0;
        MarketEngine engine = StockMarketSavedData.get(server).getEngine();
        PlayerAccount acc = engine.getAccounts().get(playerId);
        return acc != null ? acc.getLoan().getTotalDebt() : 0.0;
    }

    public static boolean injectSentiment(MinecraftServer server, String stockCode, double delta, String source) {
        if (server == null || !Double.isFinite(delta)) return false;
        Optional<StockId> id = StockId.fromCode(stockCode);
        if (id.isEmpty() || id.get().isIndexFund()) return false;
        StockMarketSavedData data = StockMarketSavedData.get(server);
        data.getEngine().injectSystemSentiment(id.get(), delta, true);
        data.setDirty();
        MCStockMarket.LOGGER.debug("External API sentiment injection from {}: {} {}", source, stockCode, delta);
        return true;
    }

    public static double getFxRate(MinecraftServer server, String pairInput) {
        if (server == null) return 0.0;
        Optional<FxPair> pair = FxPair.fromInput(pairInput);
        if (pair.isEmpty()) return 0.0;
        EngineConfig cfg = EngineConfig.fromModConfig();
        return StockMarketSavedData.get(server).getEngine().getFxPool(pair.get()).getCurrentSpotRate(cfg);
    }

    public static double getStockPrice(MinecraftServer server, String stockCode) {
        if (server == null) return 0.0;
        Optional<StockId> id = StockId.fromCode(stockCode);
        if (id.isEmpty()) return 0.0;
        return StockMarketSavedData.get(server).getEngine().getStock(id.get()).getPrice();
    }
}
