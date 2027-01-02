package com.leif.mcstockmarket;

import com.leif.mcstockmarket.commands.StockCommand;
import com.leif.mcstockmarket.events.BrokerVillagerHandler;
import com.leif.mcstockmarket.events.DebtEnforcementHandler;
import com.leif.mcstockmarket.events.IgsSecurityHandler;
import com.leif.mcstockmarket.events.MajorShareholderHandler;
import com.leif.mcstockmarket.events.MarketTickHandler;
import com.leif.mcstockmarket.events.RelicEventHandler;
import com.leif.mcstockmarket.events.WorldEventListener;
import com.leif.mcstockmarket.network.ModNetwork;
import com.leif.mcstockmarket.registry.ModBlockEntities;
import com.leif.mcstockmarket.registry.ModBlocks;
import com.leif.mcstockmarket.registry.ModCreativeTabs;
import com.leif.mcstockmarket.registry.ModDataComponents;
import com.leif.mcstockmarket.registry.ModItems;
import com.leif.mcstockmarket.registry.ModLootModifiers;
import com.leif.mcstockmarket.registry.ModVillagers;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

@Mod(MCStockMarket.MOD_ID)
public class MCStockMarket {
    public static final String MOD_ID = "mc_stock_market";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MCStockMarket(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Initializing MC Stock Market ({})", MOD_ID);
        modContainer.registerConfig(Type.COMMON, ModConfig.SPEC);

        // Blocks, BlockEntities, Items, DataComponents, LootModifiers, Creative Tab, Villagers, Networking
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModLootModifiers.LOOT_MODIFIERS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        ModVillagers.POI_TYPES.register(modEventBus);
        ModVillagers.VILLAGER_PROFESSIONS.register(modEventBus);
        // Isolated Experimental Showcase module (1-line mount; delete experimental.showcase package to remove cleanly)
        com.leif.mcstockmarket.experimental.showcase.ModShowcaseExperimental.register(modEventBus);
        modEventBus.addListener(ModNetwork::registerPayloads);

        // Commands & Server Tick
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(MarketTickHandler::onServerTick);

        // Phase 2 & v2.0.0: World survival events & offline login summary
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onBlockPlace);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onItemCrafted);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onItemSmelted);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onPlayerEnchant);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onExplosionDetonate);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onDimensionChange);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onItemUseFinish);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onItemFished);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onAnvilRepair);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onBabySpawn);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onVillagerTrade);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onSleepFinished);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onPlayerBrewedPotion);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onLivingUseTotem);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onShieldBlock);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onBonemeal);
        NeoForge.EVENT_BUS.addListener(WorldEventListener::onPlayerLoggedIn);

        // Phase 4 & v1.4.0: Overdue debt pickup seizure & Market-to-World survival reality shifts
        NeoForge.EVENT_BUS.addListener(DebtEnforcementHandler::onItemPickup);
        NeoForge.EVENT_BUS.addListener(MajorShareholderHandler::onBlockPlaceBuff);
        NeoForge.EVENT_BUS.addListener(MajorShareholderHandler::onDimensionChangeBuff);
        NeoForge.EVENT_BUS.addListener(MajorShareholderHandler::onEnderPearlTeleport);
        NeoForge.EVENT_BUS.addListener(MajorShareholderHandler::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(MajorShareholderHandler::onPlayerDamaged);
        NeoForge.EVENT_BUS.addListener(MajorShareholderHandler::onEnchantLevelSet);
        NeoForge.EVENT_BUS.addListener(MajorShareholderHandler::onPlayerXpChange);

        // Phase 5 & v1.7.0: Standalone Securities Broker GUI, Financial Relics, and IGS Private Security
        NeoForge.EVENT_BUS.addListener(BrokerVillagerHandler::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(RelicEventHandler::onPlayerDamaged);
        NeoForge.EVENT_BUS.addListener(IgsSecurityHandler::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(IgsSecurityHandler::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(com.leif.mcstockmarket.events.VendingWorldGenHandler::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(com.leif.mcstockmarket.events.BlackMarketHandler::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(com.leif.mcstockmarket.events.BlackMarketHandler::onInteract);

        // Reset transient static session state when starting/reloading a world
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartingEvent e) -> {
            com.leif.mcstockmarket.events.VendingRegistryCatalogBridge.ensurePopulated();
            WorldEventListener.resetSessionState();
            MarketTickHandler.resetSessionState();
            MajorShareholderHandler.resetSessionState();
            RelicEventHandler.resetSessionState();
            BrokerVillagerHandler.resetSessionState();
        });
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        StockCommand.register(event.getDispatcher());
    }
}
