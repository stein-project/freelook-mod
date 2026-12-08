/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 Breno Xavier
 */

package dev.xavier.stein.freelook.mixin;

import dev.xavier.stein.freelook.FreelookCamera;

import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The camera-facing axes particles are drawn with follow the freelook camera: the game works them
 * out from the player's angles at the end of ActiveRenderInfo.updateRenderInfo, so they are worked
 * out again the same way from the camera's. Without it, particles would turn edge-on to a camera
 * that looks elsewhere. Only these five drawing values change.
 */
@Mixin(ActiveRenderInfo.class)
abstract class ParticleFacingMixin {

    @Shadow private static float rotationX;
    @Shadow private static float rotationXZ;
    @Shadow private static float rotationZ;
    @Shadow private static float rotationYZ;
    @Shadow private static float rotationXY;

    @Inject(method = "updateRenderInfo", at = @At("RETURN"))
    private static void steinfreelook$facing(
            EntityPlayer player, boolean frontView, CallbackInfo ci) {
        if (!FreelookCamera.active()) {
            return;
        }
        // the game's own formula, with the camera's angles in place of the player's
        float sign = frontView ? -1.0F : 1.0F;
        float radians = (float) Math.PI / 180.0F;
        float pitch = FreelookCamera.pitch(player.rotationPitch) * radians;
        float yaw = FreelookCamera.yaw(player.rotationYaw) * radians;
        rotationX = MathHelper.cos(yaw) * sign;
        rotationZ = MathHelper.sin(yaw) * sign;
        rotationYZ = -rotationZ * MathHelper.sin(pitch) * sign;
        rotationXY = rotationX * MathHelper.sin(pitch) * sign;
        rotationXZ = MathHelper.cos(pitch);
    }
}
