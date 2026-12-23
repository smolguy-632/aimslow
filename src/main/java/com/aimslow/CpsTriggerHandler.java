package com.aimslow;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Mouse;

/**
 * Tracks real left-click CPS over a rolling 1-second window and, when above
 * {@link AimSlowConfig#cpsThreshold}, queues extra attack clicks using a re-entrancy
 * guard so synthetic clicks never feed back into the CPS counter.
 */
public final class CpsTriggerHandler {

    private static final long ONE_SECOND_NS = 1_000_000_000L;
    private static final Deque<Long> REAL_CLICK_TIMES_NS = new ArrayDeque<>();

    private static boolean syntheticClickInProgress = false;
    private static int pendingExtraClicks = 0;
    private static long nextExtraClickNanos = 0L;

    @SubscribeEvent
    public void onMouseInput(InputEvent.MouseInputEvent event) {
        if (syntheticClickInProgress) {
            return;
        }
        int button = Mouse.getEventButton();
        if (button != 0 || !Mouse.getEventButtonState()) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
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

        if (mc.player == null || mc.world == null || !mc.inGameHasFocus || mc.currentScreen != null) {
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
            int attackKey = mc.gameSettings.keyBindAttack.getKeyCode();
            KeyBinding.onTick(attackKey);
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
