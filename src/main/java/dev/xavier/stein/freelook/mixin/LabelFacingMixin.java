/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 Breno Xavier
 */

package dev.xavier.stein.freelook.mixin;

import dev.xavier.stein.freelook.FreelookCamera;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Name labels and the other things that face the camera (thrown items, experience orbs, item frame
 * names) face the freelook camera: the view angles RenderManager.cacheActiveRenderInfo takes from
 * the player get the camera's offset. In the front view the game's own turn of 180 degrees stays,
 * and the Bridge's correction of that view's pitch, made right after, applies the same way.
 */
@Mixin(RenderManager.class)
abstract class LabelFacingMixin {

    @Shadow public float playerViewY;
    @Shadow public float playerViewX;

    @Inject(method = "cacheActiveRenderInfo", at = @At("RETURN"))
    private void steinfreelook$facing(
            World world,
            FontRenderer font,
            Entity viewer,
            Entity pointed,
            GameSettings settings,
            float partialTicks,
            CallbackInfo ci) {
        if (FreelookCamera.active()) {
            playerViewY += FreelookCamera.yawOffset();
            playerViewX = FreelookCamera.pitch(playerViewX);
        }
    }
}
