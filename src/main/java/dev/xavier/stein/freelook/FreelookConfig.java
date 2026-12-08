/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 Breno Xavier
 */

package dev.xavier.stein.freelook;

/**
 * Freelook's settings, {@code config/steinfreelook.json}. The field names are the file's keys: they
 * never change (a new option is a new field).
 */
final class FreelookConfig {

    /** Freelook lasts while the key is held. */
    static final int ACTIVATION_HOLD = 0;

    /** The key turns freelook on and off. */
    static final int ACTIVATION_TOGGLE = 1;

    static final int ACTIVATION_COUNT = 2;

    /** Third person from behind while freelook is on. */
    static final int VIEW_BACK = 0;

    /** Third person from the front while freelook is on. */
    static final int VIEW_FRONT = 1;

    /** The perspective the player is in stays (first person looks around from the eyes). */
    static final int VIEW_KEEP = 2;

    static final int VIEW_COUNT = 3;

    /** One of the ACTIVATION_ constants. */
    int activation = ACTIVATION_HOLD;

    /** One of the VIEW_ constants. */
    int view = VIEW_BACK;

    /** Moving the mouse up turns the camera down, and the other way round. */
    boolean invertPitch = false;

    /** The crosshair hides while freelook is on: it no longer shows where the player aims. */
    boolean hideCrosshair = true;

    /** On release the camera glides back behind the player instead of jumping. */
    boolean smoothReturn = false;

    /** Repairs what a hand-edited file may leave. */
    void refresh() {
        if (activation < 0 || activation >= ACTIVATION_COUNT) {
            activation = ACTIVATION_HOLD;
        }
        if (view < 0 || view >= VIEW_COUNT) {
            view = VIEW_BACK;
        }
    }
}
