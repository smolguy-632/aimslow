package com.aimslow;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Aim Slow — reduces mouse sensitivity while the crosshair is on an entity.
 * <p>
 * The actual work happens in {@link AimSlowState} (target detection + smoothing) and
 * {@link com.aimslow.mixin.EntityTurnMixin} (scaling the mouse deltas); this class only owns
 * the config and the log line.
 */
@Mod(modid = Tags.MODID,
        name = Tags.MODNAME,
        version = Tags.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        clientSideOnly = true,
        guiFactory = "com.aimslow.client.AimSlowGuiFactory",
        dependencies = "required-after:mixinbooter@[8.0,);")
public class AimSlow {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MODID);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
        LOGGER.info("Aim Slow loaded (enabled: {}, reduction: {}%, range: {}, ramp: {}ms).",
                AimSlowConfig.enabled, AimSlowConfig.reductionPercent,
                AimSlowConfig.range, AimSlowConfig.rampMs);
    }

    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (Tags.MODID.equals(event.getModID())) {
            ConfigManager.sync(Tags.MODID, Config.Type.INSTANCE);
        }
    }
}
