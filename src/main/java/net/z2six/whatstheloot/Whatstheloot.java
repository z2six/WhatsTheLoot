package net.z2six.whatstheloot;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.z2six.whatstheloot.client.WtlClientCommandHandler;
import net.z2six.whatstheloot.network.WtlNetworkHandler;
import net.z2six.whatstheloot.service.WtlSimulationRateLimiter;

@Mod(Whatstheloot.MODID)
public final class Whatstheloot {
    public static final String MODID = "whatstheloot";
    public static final String NETWORK_VERSION = "1";

    public Whatstheloot(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(WtlNetworkHandler::onRegisterPayloadHandlers);
        modEventBus.addListener(WtlServerConfig::onLoad);
        modEventBus.addListener(WtlServerConfig::onReload);
        modContainer.registerConfig(ModConfig.Type.SERVER, WtlServerConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(WtlSimulationRateLimiter::onServerStarted);
        NeoForge.EVENT_BUS.addListener(WtlSimulationRateLimiter::onServerStopped);
        if (FMLEnvironment.dist.isClient()) {
            NeoForge.EVENT_BUS.addListener(WtlClientCommandHandler::onRegisterClientCommands);
        }
    }
}
