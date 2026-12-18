package com.aimslow;

import net.minecraftforge.common.config.Config;

/**
 * Stored in {@code config/aimslow.cfg} and editable in-game from the Mods menu.
 * Forge fills the static fields automatically and {@link AimSlow} re-syncs them when the
 * config screen is saved, so changes apply immediately without a restart.
 */
@Config(modid = Tags.MODID, name = Tags.MODID)
public class AimSlowConfig {

    @Config.Name("enabled")
    @Config.Comment("Master switch. When false the mouse always behaves exactly like vanilla.")
    public static boolean enabled = true;

    @Config.Name("reductionPercent")
    @Config.Comment({
            "How much sensitivity is reduced while the crosshair is on an entity.",
            "65 = the mouse moves at 35% of its normal speed while aiming at an entity.",
            "0 = no reduction at all, 100 = the view freezes completely on an entity."
    })
    @Config.RangeInt(min = 0, max = 100)
    public static int reductionPercent = 65;

    @Config.Name("range")
    @Config.Comment({
            "How far away (in blocks) an entity can be and still trigger the slow-down.",
            "The entity must be under the crosshair AND actually visible (no through walls)."
    })
    @Config.RangeDouble(min = 1.0D, max = 64.0D)
    public static double range = 16.0D;

    @Config.Name("rampMs")
    @Config.Comment({
            "How long (in milliseconds) the sensitivity takes to ease in and out,",
            "so the change never snaps jarringly. 0 = instant switch."
    })
    @Config.RangeInt(min = 0, max = 1000)
    public static int rampMs = 100;
}
