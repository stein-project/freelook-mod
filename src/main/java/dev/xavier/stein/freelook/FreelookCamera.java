/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 Breno Xavier
 */

package dev.xavier.stein.freelook;

import dev.xavier.stein.loader.api.Mods;

/**
 * The freelook camera's angles, read by the mixins wherever the game builds the view from the
 * player's rotation (the camera, the camera-facing axes of particles, the angles name labels face).
 *
 * <p>The camera is kept as an offset from the player's own rotation, never as a rotation of the
 * player: the mixins only change the value the game <em>reads</em> for drawing, and nothing here
 * writes a field of the player. The offset also keeps the camera where it was relative to the
 * player when the server turns the player (a teleport), and lets the way back shrink to nothing.
 *
 * <p>Everything here runs on the game thread, which is also the render thread in 1.8.9.
 */
public final class FreelookCamera {

    /** The view follows the camera's angles (freelook on, or on its way back). */
    static boolean on;

    /** The camera's yaw minus the player's, in degrees. */
    static float yawOffset;

    /** The camera's pitch minus the player's, in degrees, before the clamp. */
    static float pitchOffset;

    private FreelookCamera() {}

    /**
     * Whether the view follows the camera now. Asked by every mixin handler, so a mod turned off by
     * the player or suspended by the server stops changing the view even if its state was left on:
     * the Loader's guard skips the handlers then, and this checks it again.
     */
    public static boolean active() {
        return on && Mods.isActive(SteinFreelook.MOD_ID);
    }

    /** The camera's yaw for a yaw of the player's (current or previous tick). */
    public static float yaw(float playerYaw) {
        return playerYaw + yawOffset;
    }

    /** The camera's pitch for a pitch of the player's, within the game's own limits. */
    public static float pitch(float playerPitch) {
        return clampPitch(playerPitch + pitchOffset);
    }

    /** The camera's yaw minus the player's, in degrees. */
    public static float yawOffset() {
        return yawOffset;
    }

    /** The limits EntityPlayerSP.setAngles keeps the player's pitch in. */
    static float clampPitch(float pitch) {
        return pitch < -90.0F ? -90.0F : pitch > 90.0F ? 90.0F : pitch;
    }

    /**
     * One frame of mouse turn, in degrees, applied to the camera the way setAngles would apply it
     * to the player: yaw added, pitch subtracted and kept within the limits.
     */
    static void turn(float playerPitch, float yawDegrees, float pitchDegrees) {
        float y = yawOffset + yawDegrees;
        // Kept in one turn either way: the view is the same, and the way back stays the short one.
        if (y > 180.0F) {
            y -= 360.0F;
        } else if (y < -180.0F) {
            y += 360.0F;
        }
        yawOffset = y;
        pitchOffset =
                clampPitch(clampPitch(playerPitch + pitchOffset) - pitchDegrees) - playerPitch;
    }

    /** Back to the player's own view. */
    static void reset() {
        on = false;
        yawOffset = 0.0F;
        pitchOffset = 0.0F;
    }
}
