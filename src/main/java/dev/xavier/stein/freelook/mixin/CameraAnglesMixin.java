/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 Breno Xavier
 */

package dev.xavier.stein.freelook.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import dev.xavier.stein.freelook.FreelookCamera;

import net.minecraft.client.renderer.EntityRenderer;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The camera of freelook: inside EntityRenderer.orientCamera, every read of the view entity's
 * rotation answers the camera's angles instead. The game's own code then does the rest exactly as
 * for a player turned that way: in third person the camera orbits the player at the game's distance
 * and is pulled in by the same wall test, and the view turns with it.
 *
 * <p>Only the value read changes: no field of the entity is written, so the player's rotation, its
 * movement, its aim and what the server receives are untouched. orientCamera only places the view
 * (the Loader's CameraSetup event wraps the same call); nothing else reads these values.
 */
@Mixin(EntityRenderer.class)
abstract class CameraAnglesMixin {

    @ModifyExpressionValue(
            method = "orientCamera",
            at =
                    @At(
                            value = "FIELD",
                            target = "Lnet/minecraft/entity/Entity;rotationYaw:F",
                            opcode = Opcodes.GETFIELD))
    private float steinfreelook$yaw(float yaw) {
        return FreelookCamera.active() ? FreelookCamera.yaw(yaw) : yaw;
    }

    @ModifyExpressionValue(
            method = "orientCamera",
            at =
                    @At(
                            value = "FIELD",
                            target = "Lnet/minecraft/entity/Entity;prevRotationYaw:F",
                            opcode = Opcodes.GETFIELD))
    private float steinfreelook$prevYaw(float yaw) {
        return FreelookCamera.active() ? FreelookCamera.yaw(yaw) : yaw;
    }

    @ModifyExpressionValue(
            method = "orientCamera",
            at =
                    @At(
                            value = "FIELD",
                            target = "Lnet/minecraft/entity/Entity;rotationPitch:F",
                            opcode = Opcodes.GETFIELD))
    private float steinfreelook$pitch(float pitch) {
        return FreelookCamera.active() ? FreelookCamera.pitch(pitch) : pitch;
    }

    @ModifyExpressionValue(
            method = "orientCamera",
            at =
                    @At(
                            value = "FIELD",
                            target = "Lnet/minecraft/entity/Entity;prevRotationPitch:F",
                            opcode = Opcodes.GETFIELD))
    private float steinfreelook$prevPitch(float pitch) {
        return FreelookCamera.active() ? FreelookCamera.pitch(pitch) : pitch;
    }
}
