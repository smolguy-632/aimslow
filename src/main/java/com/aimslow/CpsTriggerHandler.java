package com.aimslow;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Tracks real left-click presses over a rolling 1-second window and, when above
 * {@link AimSlowConfig#cpsThreshold}, queues extra attack clicks using a re-entrancy
 * guard so synthetic clicks never feed back into the CPS counter.
 * <p>
 * Real presses arrive through {@link com.aimslow.mixin.KeyBindingOnTickMixin}, which hooks
 * {@code KeyBinding.onTick(int)} — the exact method {@code Minecraft.runTick} calls for every
 * physical mouse-button press (mouse buttons map to negative key codes; the attack keybind is
 * the left mouse button by default). The previous {@code InputEvent.MouseInputEvent} approach
 * could never work: Forge 1.12.2 never posts that event ({@code FMLCommonHandler.fireMouseInputEvent}
 * has no callers anywhere in the Forge source or patches).
 * <p>
 * Synthetic clicks use the same vanilla path as real ones: {@code KeyBinding.onTick} bumps the
 * attack keybind's press counter and {@code runTick}'s attack loop turns that into a real
 * {@code clickMouse()} call.
 */
public final class CpsTriggerHandler {

    private static final long ONE_SECOND_NS = 1_000_000_000L;
    private static final Deque<Long> REAL_CLICK_TIMES_NS = new ArrayDeque<>();

    /** Set while a synthetic onTick is in flight so the mixin never counts it. */
    private static boolean syntheticClickInProgress = false;

    private static int pendingExtraClicks = 0;
    private static long nextExtraClickNanos = 0L;

    /**
     * Called from {@code KeyBinding.onTick} for every physical key/mouse press. Counts the
     * press as a real click when it is the attack key (left mouse by default) and the player
     * is in-game with focus and no screen open.
     */
    public static void onAttackKeyPress(int keyCode) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.gameSettings == null || syntheticClickInProgress) {
            return;
        }
        if (keyCode != mc.gameSettings.keyBindAttack.getKeyCode()) {
            return;
        }
        if (mc.player == null || mc.world == null || !mc.inGameHasFocus || mc.currentScreen != null) {
            return;
        }

        long now = System.nanoTime();
        pruneOldClicks(now);
        REAL_CLICK_TIMES_NS.addLast(now);

        if (!AimSlowConfig.enabled || !AimSlowConfig.cpsTriggerEnabled) {
            return;
        }

        if (REAL_CLICK_TIMES_NS.size() > AimSlowConfig.cpsThreshold) {
            pendingExtraClicks = Math.min(20, pendingExtraClicks + AimSlowConfig.extraClicksPerTrigger);
            if (nextExtraClickNanos == 0L) {
                nextExtraClickNanos = now + AimSlowConfig.extraClickIntervalMs * 1_000_000L;
            }
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        long now = System.nanoTime();
        pruneOldClicks(now);

        if (pendingExtraClicks <= 0) {
            nextExtraClickNanos = 0L;
            return;
        }

        if (mc == null || mc.player == null || mc.world == null || !mc.inGameHasFocus || mc.currentScreen != null) {
            pendingExtraClicks = 0;
            nextExtraClickNanos = 0L;
            return;
        }

        if (!AimSlowConfig.enabled || !AimSlowConfig.cpsTriggerEnabled || now < nextExtraClickNanos) {
            return;
        }

        fireSyntheticAttack(mc);
        pendingExtraClicks--;
        nextExtraClickNanos = pendingExtraClicks > 0
                ? now + AimSlowConfig.extraClickIntervalMs * 1_000_000L
                : 0L;
    }

    private static void fireSyntheticAttack(Minecraft mc) {
        syntheticClickInProgress = true;
        try {
            KeyBinding.onTick(mc.gameSettings.keyBindAttack.getKeyCode());
        } finally {
            syntheticClickInProgress = false;
        }
    }

    private static void pruneOldClicks(long now) {
        while (!REAL_CLICK_TIMES_NS.isEmpty() && now - REAL_CLICK_TIMES_NS.peekFirst() > ONE_SECOND_NS) {
            REAL_CLICK_TIMES_NS.removeFirst();
        }
    }
}