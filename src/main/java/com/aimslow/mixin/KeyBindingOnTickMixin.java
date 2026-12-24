package com.aimslow.mixin;

import com.aimslow.CpsTriggerHandler;
import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code KeyBinding.onTick(int)} is called by {@code Minecraft.runTick} for every physical
 * mouse-button press and every key press, which makes it an exact, event-accurate click
 * counter — no polling, no missed sub-tick clicks. Forge 1.12.2's
 * {@code InputEvent.MouseInputEvent} is never posted (the FML method that would post it has
 * no callers), so hooking this method is the only reliable way to observe real clicks.
 */
@Mixin(KeyBinding.class)
public abstract class KeyBindingOnTickMixin {

    @Inject(method = "onTick", at = @At("HEAD"))
    private static void aimslow$countAttackPress(int keyCode, CallbackInfo ci) {
        CpsTriggerHandler.onAttackKeyPress(keyCode);
    }
}