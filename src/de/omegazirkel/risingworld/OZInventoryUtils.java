package de.omegazirkel.risingworld;

import de.omegazirkel.risingworld.inventoryutils.runtime.InventoryUtilsRuntime;

import net.risingworld.api.Plugin;
import net.risingworld.api.events.EventMethod;
import net.risingworld.api.events.Listener;
import net.risingworld.api.events.player.PlayerCommandEvent;
import net.risingworld.api.events.player.PlayerSpawnEvent;

/**
 * Rising World entry point. This is intentionally the plugin's only event
 * listener; all runtime and feature logic is delegated below {@code inventoryutils}.
 */
public class OZInventoryUtils extends Plugin implements Listener {
    private InventoryUtilsRuntime runtime;

    @Override
    public void onEnable() {
        runtime = new InventoryUtilsRuntime(this);
        runtime.enable();
        registerEventListener(this);
    }

    @Override
    public void onDisable() {
        if (runtime != null) {
            runtime.disable();
            runtime = null;
        }
    }

    @EventMethod
    public void onPlayerCommand(PlayerCommandEvent event) {
        runtime.onPlayerCommand(event);
    }

    @EventMethod
    public void onPlayerSpawnEvent(PlayerSpawnEvent event) {
        runtime.onPlayerSpawn(event);
    }

    @EventMethod
    public void onInventory(net.risingworld.api.events.player.ui.PlayerToggleInventoryEvent event) {
        if (!event.isCancelled()) runtime.inventory(event.getPlayer(), event.isVisible() && event.getStorage() == null);
    }

    @EventMethod
    public void onDisconnect(net.risingworld.api.events.player.PlayerDisconnectEvent event) {
        runtime.inventory(event.getPlayer(), false);
    }
}
