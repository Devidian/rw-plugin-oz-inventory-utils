package de.omegazirkel.risingworld.inventoryutils.runtime;

import java.util.ArrayList;
import de.omegazirkel.risingworld.inventoryutils.ui.MergerPanels;
import java.util.List;

import de.omegazirkel.risingworld.OZInventoryUtils;
import de.omegazirkel.risingworld.inventoryutils.PluginGUI;
import de.omegazirkel.risingworld.inventoryutils.PluginSettings;
import de.omegazirkel.risingworld.inventoryutils.ui.InventoryUtilsPlayerPluginData;
import de.omegazirkel.risingworld.inventoryutils.ui.InventoryUtilsPlayerPluginSettings;
import de.omegazirkel.risingworld.inventoryutils.ui.InventoryUtilsPluginInfoStatusProvider;
import de.omegazirkel.risingworld.tools.I18n;
import de.omegazirkel.risingworld.tools.OZLogger;
import de.omegazirkel.risingworld.tools.settings.PlayerPluginAdminSettings;
import de.omegazirkel.risingworld.tools.ui.InventoryOverlayButtons;
import de.omegazirkel.risingworld.tools.ui.PlayerPluginSettingsOverlay;
import de.omegazirkel.risingworld.tools.ui.PluginInfoStatusProviders;
import de.omegazirkel.risingworld.tools.ui.PluginShortcutVisibility;
import de.omegazirkel.risingworld.tools.ui.SharedIndicatorProvider;
import de.omegazirkel.risingworld.tools.ui.SharedIndicators;
import net.risingworld.api.objects.Player;

public final class InventoryUtilsPluginRuntime {
    public static final String COMMAND = "oziu";

    private final OZInventoryUtils plugin;
    private final String pluginName;
    private final PluginSettings settings;
    private final I18n i18n;
    private final MergerPanels panels;
    private final PluginGUI gui;
    private final InventoryUtilsPlayerEventHandler events;
    private final List<Runnable> uiRegistrations = new ArrayList<>();

    public InventoryUtilsPluginRuntime(OZInventoryUtils plugin) {
        this.plugin = plugin;
        pluginName = plugin.getDescription("name");
        settings = PluginSettings.getInstance(plugin);
        i18n = I18n.getInstance(plugin);
        panels = new MergerPanels(plugin, i18n);
        gui = PluginGUI.getInstance(plugin);
        events = new InventoryUtilsPlayerEventHandler(plugin, pluginName, settings, i18n, gui);
    }

    public void enable() {
        settings.initSettings();
        uiRegistrations.add(panels::close);
        panels.start(plugin);
        uiRegistrations.add(() -> PluginShortcutVisibility.unregister(pluginName));
        PluginShortcutVisibility.register(pluginName, player -> InventoryUtilsPlayerPluginSettings.shortcutVisible(pluginName, player));
        uiRegistrations.add(() -> InventoryOverlayButtons.unregisterButtons(pluginName));
        InventoryOverlayButtons.registerButton(pluginName, pluginName, "inventory-utils",
                event -> gui.openMainMenu(event.getPlayer()));
        uiRegistrations.add(() -> SharedIndicators.unregisterProvider(pluginName));
        SharedIndicators.registerProvider(pluginName, new SharedIndicatorProvider() {
            @Override
            public boolean showIndicator(Player player) {
                return false;
            }

            @Override
            public String getIcon(Player player) {
                return "inventory-utils";
            }
        });
        String version = plugin.getDescription("version");
        uiRegistrations.add(() -> PluginInfoStatusProviders.unregisterProvider(pluginName));
        PluginInfoStatusProviders.registerProvider(new InventoryUtilsPluginInfoStatusProvider(pluginName, version, COMMAND));
        uiRegistrations.add(PlayerPluginSettingsOverlay.registerScopedPlayerPluginSettings(
                new InventoryUtilsPlayerPluginSettings(pluginName, version, panels)));
        uiRegistrations.add(PlayerPluginSettingsOverlay.registerScopedPlayerPluginData(
                new InventoryUtilsPlayerPluginData(pluginName, version)));
        uiRegistrations.add(PlayerPluginSettingsOverlay.registerScopedPlayerPluginAdminSettings(
                new PlayerPluginAdminSettings(pluginName, version, settings::adminSettingsEntries, settings::initSettings)));
        OZLogger.getInstance(pluginName).info("✅ " + plugin.getName() + " Plugin is enabled version:" + version);
    }

    public void disable() {
        for (Runnable cleanup : uiRegistrations.reversed()) {
            try {
                cleanup.run();
            } catch (RuntimeException | LinkageError ex) {
                System.err.println(pluginName + " UI cleanup failed: " + ex);
            }
        }
        uiRegistrations.clear();
    }

    public void open(Player player) {
        gui.openMainMenu(player);
    }

    public InventoryUtilsPlayerEventHandler events() {
        return events;
    }

    public void onSpawn(Player player) {
        panels.recover(player);
    }

    public void inventory(Player player, boolean visible) {
        panels.inventory(player, visible);
    }
}
