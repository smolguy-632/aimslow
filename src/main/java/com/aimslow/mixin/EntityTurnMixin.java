package com.aimslow.mixin;

import com.aimslow.AimSlowState;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * {@code Entity.turn(float yaw, float pitch)} is the exact point where the mouse deltas become
 * camera rotation: {@code EntityRenderer.updateCameraAndRender} calls {@code player.turn(...)}
 * once per rendered frame with the sensitivity-scaled, smoothed, invert-applied deltas.
 * Scaling the two arguments here covers every input path (including smooth camera) with a single
 * injection, and only while the crosshair rests on a living entity within range.
 */
@Mixin(Entity.class)
public abstract class EntityTurnMixin {

    @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float aimslow$scaleYaw(float yaw) {
        return yaw * AimSlowState.tick();
    }

    @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float aimslow$scalePitch(float pitch) {
        return pitch * AimSlowState.tick();
    }
}
