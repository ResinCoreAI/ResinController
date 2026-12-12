// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.fabric;

import ai.resincore.resincontroller.mc.ResinControllerClient;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Legacy Fabric entry. The client starts itself on first use from the mixins; before the game starts, test runs get
 * their window watcher, so the window is hidden as soon as it is created.
 */
public final class ResinControllerFabric implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        ai.resincore.resincontroller.mc.Access.install(new MixinAccess());
        ResinControllerClient.early();
    }
}
