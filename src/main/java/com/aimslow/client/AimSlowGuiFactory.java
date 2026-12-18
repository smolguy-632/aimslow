package com.aimslow.client;

import com.aimslow.Tags;
import net.minecraftforge.fml.client.DefaultGuiFactory;

/** Gives the mod a "Config" button in the Mods menu, generated from {@link com.aimslow.AimSlowConfig}. */
public class AimSlowGuiFactory extends DefaultGuiFactory {

    public AimSlowGuiFactory() {
        super(Tags.MODID, Tags.MODNAME);
    }
}
