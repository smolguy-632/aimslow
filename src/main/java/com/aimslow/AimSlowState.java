package com.aimslow;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;

/**
 * Decides every frame whether the crosshair is on a living entity within {@link AimSlowConfig#range}
 * (with line of sight — a wall in between disqualifies it) and produces the smoothing factor that
 * {@link com.aimslow.mixin.EntityTurnMixin} multiplies the mouse deltas with.
 * <p>
 * {@link #tick()} is called once per rendered frame (guarded by a short time gate), ramps the
 * factor linearly towards its target over {@link AimSlowConfig#rampMs} milliseconds and returns
 * the current factor: {@code 1.0} = full vanilla sensitivity, {@code 0.35} = 65% slower.
 */
public final class AimSlowState {

    /** Current sensitivity multiplier applied to mouse deltas. */
    private static float factor = 1.0F;
    private static long lastNanos = 0L;

    private AimSlowState() {}

    /**
     * Called from the mouse-delta mixin. Runs the target detection and advances the smooth ramp
     * at most once every 4ms, so the second argument handler in the same frame reuses the result.
     */
    public static float tick() {
        long now = System.nanoTime();
        if (now - lastNanos < 4_000_000L) {
            return factor;
        }

        float dt = lastNanos == 0L ? 0.016F : (now - lastNanos) / 1_000_000_000.0F;
        if (dt > 0.1F) {
            dt = 0.1F;
        }
        lastNanos = now;

        Minecraft mc = Minecraft.getMinecraft();
        float target = 1.0F;
        if (AimSlowConfig.enabled && AimSlowConfig.reductionPercent > 0
                && mc.player != null && mc.world != null
                && mc.inGameHasFocus && mc.currentScreen == null
                && mc.getRenderViewEntity() == mc.player
                && isAimingAtLiving(mc.player)) {
            int pct = AimSlowConfig.reductionPercent;
            if (pct > 100) {
                pct = 100;
            }
            target = (100 - pct) / 100.0F;
        }

        float rampSec = AimSlowConfig.rampMs;
        if (rampSec < 1.0F) {
            rampSec = 1.0F; // rampMs = 0 behaves as an instant switch
        }
        rampSec /= 1000.0F;

        float step = dt / rampSec;
        float diff = target - factor;
        if (diff > step) {
            diff = step;
        } else if (diff < -step) {
            diff = -step;
        }
        factor += diff;
        return factor;
    }

    /**
     * True when a living entity sits on the look ray within the configured range and nothing solid
     * is between the eyes and it. Follows the same picking rules as vanilla's crosshair raytrace,
     * but at the configurable range instead of vanilla's fixed reach. Players who share a
     * scoreboard team with the local player are ignored, so teammates never trigger the
     * slow-down.
     */
    private static boolean isAimingAtLiving(EntityPlayerSP player) {
        double range = AimSlowConfig.range;
        Vec3d start = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        Vec3d end = start.add(look.x * range, look.y * range, look.z * range);

        // Cheap AABB sweep first; the block raytrace only runs when a candidate exists.
        AxisAlignedBB area = player.getEntityBoundingBox()
                .expand(look.x * range, look.y * range, look.z * range)
                .grow(1.0D, 1.0D, 1.0D);
        List<Entity> list = player.world.getEntitiesWithinAABBExcludingEntity(player, area);

        double best = Double.MAX_VALUE;
        Entity bestEntity = null;
        for (Entity e : list) {
            if (!(e instanceof EntityLivingBase) || !e.isEntityAlive()) {
                continue;
            }
            AxisAlignedBB bb = e.getEntityBoundingBox().grow(e.getCollisionBorderSize());
            if (bb.contains(start)) {
                return !isSameTeamAsMe(e); // entity literally at the eyes — trivially visible
            }
            RayTraceResult hit = bb.calculateIntercept(start, end);
            if (hit == null) {
                continue;
            }
            double d = start.distanceTo(hit.hitVec);
            if (d < best) {
                best = d;
                bestEntity = e;
            }
        }
        if (bestEntity == null || isSameTeamAsMe(bestEntity)) {
            return false; // nothing on the ray, or the target is a teammate
        }

        // Line of sight: anything solid closer than the entity means no slow-down.
        RayTraceResult block = player.world.rayTraceBlocks(start, end, false, false, true);
        return block == null || block.typeOfHit == RayTraceResult.Type.MISS
                || start.distanceTo(block.hitVec) >= best;
    }

    /**
     * True when the candidate is a player on the same scoreboard team as the local player.
     * Players without a team (and servers without scoreboard team data) are never "same
     * team", so the slow-down keeps its previous behaviour for them.
     */
    private static boolean isSameTeamAsMe(Entity candidate) {
        if (!(candidate instanceof EntityPlayer)) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer me = mc.player;
        if (me == null || mc.world == null) {
            return false;
        }
        Scoreboard scoreboard = mc.world.getScoreboard();
        if (scoreboard == null) {
            return false;
        }
        ScorePlayerTeam mine = scoreboard.getPlayersTeam(me.getName());
        ScorePlayerTeam theirs = scoreboard.getPlayersTeam(candidate.getName());
        return mine != null && mine == theirs;
    }
}