/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 Breno Xavier
 */

package dev.xavier.stein.freelook;

import dev.xavier.stein.loader.api.Chat;
import dev.xavier.stein.loader.api.Keys;
import dev.xavier.stein.loader.api.Lang;
import dev.xavier.stein.loader.api.ModConfig;
import dev.xavier.stein.loader.api.ModContext;
import dev.xavier.stein.loader.api.Page;
import dev.xavier.stein.loader.api.Screens;
import dev.xavier.stein.loader.api.Server;
import dev.xavier.stein.loader.api.SteinMod;
import dev.xavier.stein.loader.api.event.ClientTick;
import dev.xavier.stein.loader.api.event.Events;
import dev.xavier.stein.loader.api.event.FrameStart;
import dev.xavier.stein.loader.api.event.GameStarted;
import dev.xavier.stein.loader.api.event.HandDraw;
import dev.xavier.stein.loader.api.event.HudElementDraw;
import dev.xavier.stein.loader.api.event.MouseLook;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.settings.GameSettings;

/**
 * Freelook: while the key is held (or toggled on), the mouse turns a camera around the player
 * instead of the player, and on release the view is the player's again.
 *
 * <p>Only the view changes. The mouse's turn is taken before it reaches the player ({@link
 * MouseLook} cancelled), so the player's rotation, and with it the movement, the aim, the
 * interaction and what the server receives, stays exactly where it was. The camera's angles reach
 * the drawing through mixins that change what the game reads for the view, never the player's
 * fields ({@link FreelookCamera}).
 *
 * <p>A server can turn it off ({@code freelook} in steinmod.json's features): asked every frame,
 * and freelook ends at once, with no way back, when the server says no.
 */
public final class SteinFreelook implements SteinMod {

    public static final String MOD_ID = "steinfreelook";

    /** The server feature that turns freelook off. */
    static final String FEATURE = "freelook";

    private static final String CATEGORY = "key.categories.steinfreelook";

    /** Degrees per unit of EntityPlayerSP.setAngles: the game's own sensitivity, unchanged. */
    private static final float DEGREES_PER_UNIT = 0.15F;

    /** The smooth way back's time constant, in seconds (about 95% of the way in three of these). */
    private static final float RETURN_SECONDS = 0.06F;

    /** Below this offset, in degrees, the way back is over. */
    private static final float RETURN_DONE = 0.05F;

    /** The longest frame the way back counts, in seconds (a hitch does not jump it). */
    private static final float MAX_FRAME_SECONDS = 0.1F;

    /** GameSettings.thirdPersonView: third person from behind, and from the front. */
    private static final int BEHIND = 1;

    private static final int IN_FRONT = 2;

    /** No perspective set by freelook. */
    private static final int NONE = -1;

    private final ModContext ctx = ModContext.of(this);

    private ModConfig<FreelookConfig> config;

    Keys.Binding key;

    /** Toggled on by the key ({@link FreelookConfig#ACTIVATION_TOGGLE}). */
    private boolean toggled;

    /** The mouse turns the camera (and not the player). */
    private boolean looking;

    /** The perspective freelook put the game in, or {@link #NONE}; and the one it replaced. */
    private int setPerspective = NONE;

    private int perspectiveBefore;

    /** The angles the terrain's visible chunks were last searched for. */
    private boolean searchedOn;

    private float searchedYaw;
    private float searchedPitch;

    private long lastFrame;

    /**
     * How long the key must stay up to count as released. Some mice, while a side button is held,
     * send a release and a new press about twice a second, up for 20 to 110 ms; without this,
     * freelook ended and began again at each one.
     */
    private static final long RELEASE_NANOS = 200_000_000L;

    /** When the key was last seen down; 0 while it is not held. */
    private long heldAt;

    FreelookConfig config() {
        return config.get();
    }

    /** After a change in the Panel. */
    void changed() {
        config().refresh();
        config.save();
    }

    public SteinFreelook() {
        // The rest starts with the game: the options and keys need it, and listeners registered
        // from a listener of the mod count for the mod.
        Events.on(GameStarted.class, e -> start());
    }

    private void start() {
        config = ctx.config(FreelookConfig.class);
        config().refresh();
        key = Keys.bind("key.steinfreelook.look", Keys.KEY_LMENU, CATEGORY);
        Events.on(ClientTick.End.class, e -> tick());
        Events.on(FrameStart.class, e -> frame());
        Events.on(MouseLook.class, this::look);
        Events.on(HandDraw.class, this::hand);
        Events.on(HudElementDraw.Pre.class, this::hud);
    }

    /** The key's presses: the toggle, and why nothing happens where the server said no. */
    private void tick() {
        FreelookConfig c = config();
        while (key.consumeClick()) {
            if (Screens.isOpen()) {
                continue;
            }
            if (!Server.allows(FEATURE)) {
                Chat.actionBar(Lang.tr("steinfreelook.restricted", Server.restrictedBy(FEATURE)));
                continue;
            }
            if (c.activation == FreelookConfig.ACTIVATION_TOGGLE) {
                toggled = !toggled;
            }
        }
    }

    /**
     * Before each frame: whether freelook is on, the way back, and the terrain's visible chunks.
     * Runs before the mouse turn and the drawing of the same frame. No allocation.
     */
    private void frame() {
        Minecraft mc = Minecraft.getMinecraft();
        FreelookConfig c = config();
        boolean can = allowedNow(mc);
        if (!can) {
            toggled = false;
        }
        boolean wanted =
                c.activation == FreelookConfig.ACTIVATION_TOGGLE
                        ? toggled
                        : held() && !Screens.isOpen();
        long now = System.nanoTime();
        float seconds = Math.min((now - lastFrame) / 1.0e9F, MAX_FRAME_SECONDS);
        lastFrame = now;
        if (wanted && can) {
            if (!looking) {
                begin(mc, c);
            }
        } else if (looking) {
            looking = false;
            if (!can || !c.smoothReturn) {
                finish(mc);
            }
        }
        if (!looking && FreelookCamera.on) {
            if (can) {
                returnStep(mc, seconds);
            } else {
                finish(mc);
            }
        }
        searchTerrain(mc);
    }

    /**
     * The key held right now, read from the keyboard or mouse itself: the binding's state follows
     * the game's input events, which a press can reach late or lose (a screen in between, another
     * binding on the same key).
     */
    private boolean held() {
        int code = key.key();
        long now = System.nanoTime();
        if (code != 0 && Keys.isDown(code)) {
            heldAt = now;
            return true;
        }
        if (heldAt != 0 && now - heldAt < RELEASE_NANOS) {
            return true; // a release this short is the device repeating the button, not the finger
        }
        heldAt = 0;
        return false;
    }

    /**
     * Freelook can run now: a player in a world, the view is the player's own (not a spectated
     * entity), not asleep in a bed (the game turns that view to the bed), and the server allows it.
     */
    private static boolean allowedNow(Minecraft mc) {
        EntityPlayerSP p = mc.thePlayer;
        return p != null
                && mc.theWorld != null
                && mc.getRenderViewEntity() == p
                && !p.isPlayerSleeping()
                && Server.allows(FEATURE);
    }

    private void begin(Minecraft mc, FreelookConfig c) {
        looking = true;
        if (!FreelookCamera.on) {
            // From the player's own view: the first frame looks like the chosen perspective.
            FreelookCamera.yawOffset = 0.0F;
            FreelookCamera.pitchOffset = 0.0F;
            FreelookCamera.on = true;
        }
        GameSettings s = mc.gameSettings;
        int wanted =
                switch (c.view) {
                    case FreelookConfig.VIEW_FRONT -> IN_FRONT;
                    case FreelookConfig.VIEW_KEEP -> s.thirdPersonView;
                    default -> BEHIND;
                };
        if (s.thirdPersonView != wanted) {
            if (setPerspective == NONE) {
                perspectiveBefore = s.thirdPersonView;
            }
            setPerspective = wanted;
            s.thirdPersonView = wanted;
        }
    }

    /** The camera glides back towards the player's view; done, freelook ends. */
    private void returnStep(Minecraft mc, float seconds) {
        float keep = (float) Math.exp(-seconds / RETURN_SECONDS);
        FreelookCamera.yawOffset *= keep;
        FreelookCamera.pitchOffset *= keep;
        if (Math.abs(FreelookCamera.yawOffset) < RETURN_DONE
                && Math.abs(FreelookCamera.pitchOffset) < RETURN_DONE) {
            finish(mc);
        }
    }

    /**
     * Ends freelook at once: the player's own view, and the perspective from before, unless the
     * player changed it meanwhile (F5).
     */
    private void finish(Minecraft mc) {
        looking = false;
        if (FreelookCamera.on) {
            FreelookCamera.reset();
            // also when the mod is being suspended, and no frame of it follows to ask
            RenderGlobal rg = mc.renderGlobal;
            if (rg != null) {
                rg.setDisplayListEntitiesDirty();
            }
        }
        if (setPerspective != NONE) {
            GameSettings s = mc.gameSettings;
            if (s.thirdPersonView == setPerspective) {
                s.thirdPersonView = perspectiveBefore;
            }
            setPerspective = NONE;
        }
    }

    /**
     * The game searches the visible chunks again only when the player moves or turns; the camera
     * turning alone would keep the chunks found for the player's view, and the edges of the screen
     * would lack terrain. Asked whenever the camera's angles changed, as a turn of the player does.
     */
    private void searchTerrain(Minecraft mc) {
        boolean on = FreelookCamera.on;
        float yaw = FreelookCamera.yawOffset;
        float pitch = FreelookCamera.pitchOffset;
        if (on == searchedOn && yaw == searchedYaw && pitch == searchedPitch) {
            return;
        }
        searchedOn = on;
        searchedYaw = yaw;
        searchedPitch = pitch;
        RenderGlobal rg = mc.renderGlobal;
        if (rg != null) {
            rg.setDisplayListEntitiesDirty();
        }
    }

    /**
     * The frame's mouse turn: while freelook is on it turns the camera and never reaches the player
     * (the event is cancelled, so EntityPlayerSP.setAngles is not called this frame). The turn
     * arrives with the game's sensitivity, inverted mouse and smooth camera already applied.
     */
    private void look(MouseLook e) {
        if (!looking) {
            return;
        }
        EntityPlayerSP p = Minecraft.getMinecraft().thePlayer;
        if (p == null) {
            return;
        }
        float pitch = e.pitch() * DEGREES_PER_UNIT;
        if (config().invertPitch) {
            pitch = -pitch;
        }
        FreelookCamera.turn(p.rotationPitch, e.yaw() * DEGREES_PER_UNIT, pitch);
        e.cancel();
    }

    /**
     * The first-person hand would stay glued to the screen while the eyes look elsewhere; in third
     * person the game does not draw it anyway.
     */
    private void hand(HandDraw e) {
        if (FreelookCamera.on) {
            e.cancel();
        }
    }

    /** The crosshair, which no longer marks where the player aims. */
    private void hud(HudElementDraw.Pre e) {
        if (FreelookCamera.on
                && e.element() == HudElementDraw.Element.CROSSHAIR
                && config().hideCrosshair) {
            e.cancel();
        }
    }

    /** The server turned the whole mod off: the view is the player's again, now. */
    @Override
    public void onSuspend() {
        toggled = false;
        finish(Minecraft.getMinecraft());
    }

    @Override
    public void onPage(Page page) {
        FreelookPage.build(this, page);
    }
}
