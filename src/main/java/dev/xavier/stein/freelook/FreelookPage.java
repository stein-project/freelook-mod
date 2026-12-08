/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 Breno Xavier
 */

package dev.xavier.stein.freelook;

import dev.xavier.stein.loader.api.Keys;
import dev.xavier.stein.loader.api.Lang;
import dev.xavier.stein.loader.api.Option;
import dev.xavier.stein.loader.api.Page;
import dev.xavier.stein.loader.api.Server;

/**
 * Freelook's page in the Panel: the key and how it works, the perspective, the mouse, and what
 * hides. When the current server turned freelook off, the first option says so.
 */
final class FreelookPage {

    private FreelookPage() {}

    /** Builds the page; the Panel calls it every time it opens. */
    static void build(SteinFreelook mod, Page page) {
        FreelookConfig c = mod.config();
        page.icon("loop");

        page.section(Lang.tr("steinfreelook.section.look"));
        Option activation =
                Option.cycle(
                                Lang.tr("steinfreelook.activation"),
                                names("steinfreelook.activation.", ACTIVATIONS),
                                () -> c.activation,
                                v -> {
                                    c.activation = v;
                                    mod.changed();
                                })
                        .withKey(mod.key::key, mod.key::setKey);
        if (!Server.allows(SteinFreelook.FEATURE)) {
            activation.describe(
                    Lang.tr(
                            "steinfreelook.restricted",
                            Server.restrictedBy(SteinFreelook.FEATURE)));
        }
        page.option(activation);
        page.option(
                Option.cycle(
                        Lang.tr("steinfreelook.view"),
                        names("steinfreelook.view.", VIEWS),
                        () -> c.view,
                        v -> {
                            c.view = v;
                            mod.changed();
                        }));
        page.option(
                Option.toggle(
                        Lang.tr("steinfreelook.invertPitch"),
                        () -> c.invertPitch,
                        v -> {
                            c.invertPitch = v;
                            mod.changed();
                        }));
        page.option(
                Option.toggle(
                        Lang.tr("steinfreelook.hideCrosshair"),
                        () -> c.hideCrosshair,
                        v -> {
                            c.hideCrosshair = v;
                            mod.changed();
                        }));
        page.option(
                Option.toggle(
                        Lang.tr("steinfreelook.smoothReturn"),
                        () -> c.smoothReturn,
                        v -> {
                            c.smoothReturn = v;
                            mod.changed();
                        }));
        page.option(
                Option.restore(
                        () -> {
                            FreelookConfig d = new FreelookConfig();
                            c.activation = d.activation;
                            c.view = d.view;
                            c.invertPitch = d.invertPitch;
                            c.hideCrosshair = d.hideCrosshair;
                            c.smoothReturn = d.smoothReturn;
                            mod.changed();
                            mod.key.setKey(Keys.KEY_LMENU);
                        }));
    }

    private static final String[] ACTIVATIONS = {"hold", "toggle"};

    private static final String[] VIEWS = {"back", "front", "keep"};

    private static String[] names(String prefix, String[] keys) {
        String[] out = new String[keys.length];
        for (int i = 0; i < keys.length; i++) {
            out[i] = Lang.tr(prefix + keys[i]);
        }
        return out;
    }
}
