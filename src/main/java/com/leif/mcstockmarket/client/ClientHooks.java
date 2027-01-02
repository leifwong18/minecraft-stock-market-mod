package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * Client-only bridge isolated from common/server classes.
 */
public final class ClientHooks {
    private ClientHooks() {}

    public static void handleMarketSync(CompoundTag snapshot, boolean openScreen, int initialTab) {
        ClientMarketData.update(snapshot);
        Minecraft mc = Minecraft.getInstance();
        if (openScreen) {
            if (initialTab == ModNetwork.SCREEN_FX) {
                mc.setScreen(new FxScreen());
            } else if (initialTab == ModNetwork.SCREEN_LOAN) {
                mc.setScreen(new LoanScreen());
            } else if (initialTab == ModNetwork.SCREEN_POSITIONS) {
                mc.setScreen(new PositionsScreen());
            } else if (initialTab == ModNetwork.SCREEN_VENDING) {
                mc.setScreen(new VendingMachineScreen());
            } else if (initialTab == ModNetwork.SCREEN_BROKER) {
                mc.setScreen(new BrokerScreen());
            } else if (initialTab == ModNetwork.SCREEN_ONLINE_SHOP) {
                mc.setScreen(new OnlineShopScreen());
            } else if (initialTab == ModNetwork.TAB_RELIC_BAR) {
                mc.setScreen(new RelicBarScreen());
            } else if (initialTab == ModNetwork.TAB_BLACK_MARKET) {
                mc.setScreen(new BlackMarketScreen());
            } else if (initialTab == ModNetwork.TAB_NEWSPAPER) {
                mc.setScreen(new DailyNewspaperScreen());
            } else if (initialTab == ModNetwork.TAB_BOARD_MEETING) {
                mc.setScreen(new BoardMeetingScreen());
            } else if (initialTab == ModNetwork.TAB_REDSTONE_SENSOR) {
                mc.setScreen(new RedstoneSensorScreen());
            } else {
                mc.setScreen(new StockMarketScreen(initialTab));
            }
        } else if (mc.screen instanceof StockMarketScreen screen) {
            screen.onDataUpdated();
        } else if (mc.screen instanceof FxScreen fxScreen) {
            fxScreen.onDataUpdated();
        } else if (mc.screen instanceof LoanScreen loanScreen) {
            loanScreen.onDataUpdated();
        } else if (mc.screen instanceof PositionsScreen posScreen) {
            posScreen.onDataUpdated();
        } else if (mc.screen instanceof VendingMachineScreen vmScreen) {
            vmScreen.onDataUpdated();
        } else if (mc.screen instanceof BrokerScreen brokerScreen) {
            brokerScreen.onDataUpdated();
        } else if (mc.screen instanceof OnlineShopScreen onlineScreen) {
            onlineScreen.onDataUpdated();
        } else if (mc.screen instanceof RelicBarScreen relicScreen) {
            relicScreen.refreshFromSync();
        } else if (mc.screen instanceof BlackMarketScreen bmScreen) {
            bmScreen.refreshFromSync();
        } else if (mc.screen instanceof BoardMeetingScreen boardScreen) {
            boardScreen.refreshFromSync();
        }
    }

    public static void showToast(String titleKey, String bodyText, boolean warning) {
        Minecraft mc = Minecraft.getInstance();
        SystemToast.SystemToastId toastId = warning
                ? SystemToast.SystemToastId.UNSECURE_SERVER_WARNING
                : SystemToast.SystemToastId.PERIODIC_NOTIFICATION;
        Component body = (bodyText.startsWith("rank.") || bodyText.startsWith("msg.")
                || bodyText.startsWith("toast.") || bodyText.startsWith("stock."))
                ? Component.translatable(bodyText)
                : Component.literal(bodyText);
        mc.getToasts().addToast(SystemToast.multiline(
                mc,
                toastId,
                Component.translatable(titleKey),
                body
        ));
    }

    public static void showGuiFeedback(Component message, boolean success) {
        ClientMarketData.setFeedback(message, success);
    }

    public static void openGuideBook() {
        Minecraft.getInstance().setScreen(new StockGuideBookScreen());
    }

    public static void openCertificateUnseal(boolean isBond, String stockCode, int shares, double valueCr, int rarityTier) {
        Minecraft.getInstance().setScreen(new CertificateUnsealScreen(isBond, stockCode, shares, valueCr, rarityTier));
    }

    public static void openLedBoardConfig(net.minecraft.core.BlockPos pos, int displayMode, String target,
                                          int alertMode, double threshold, double currentPrice) {
        Minecraft.getInstance().setScreen(new LedBoardConfigScreen(pos, displayMode, target, alertMode, threshold, currentPrice));
    }

    public static void openParcelUnbox(int handOrdinal,
                                       java.util.List<com.leif.mcstockmarket.registry.ModDataComponents.ParcelItemEntry> items,
                                       double totalPaidCr, double shippingRefundCr) {
        Minecraft.getInstance().setScreen(new ParcelUnboxScreen(handOrdinal, items, totalPaidCr, shippingRefundCr));
    }
}
