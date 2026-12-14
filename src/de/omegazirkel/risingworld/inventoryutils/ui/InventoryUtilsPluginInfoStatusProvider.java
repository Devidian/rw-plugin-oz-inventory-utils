package de.omegazirkel.risingworld.inventoryutils.ui;

import de.omegazirkel.risingworld.inventoryutils.PluginSettings;
import de.omegazirkel.risingworld.tools.I18n;
import de.omegazirkel.risingworld.tools.ui.PluginInfoStatusProvider;
import net.risingworld.api.objects.Player;

public class InventoryUtilsPluginInfoStatusProvider implements PluginInfoStatusProvider {
    private final String pluginName;
    private final String version;
    private final String command;

    public InventoryUtilsPluginInfoStatusProvider(String pluginName, String version, String command) {
        this.pluginName = pluginName;
        this.version = version;
        this.command = command;
    }

    @Override
    public String getPluginName() {
        return pluginName;
    }

    @Override
    public String getInfo(Player player) {
        return t().get("tc.inventoryutils.info.panel.info", player)
                .replace("PH_PLUGIN_NAME", pluginName)
                .replace("PH_PLUGIN_VERSION", version)
                .replace("PH_PLUGIN_CMD", command);
    }

    @Override
    public String getStatus(Player player) {
        PluginSettings settings = PluginSettings.getInstance();
        return t().get("tc.inventoryutils.info.panel.status", player)
                .replace("PH_PLUGIN_NAME", pluginName)
                .replace("PH_WELCOME_MESSAGE", String.valueOf(settings.enableWelcomeMessage));
    }

    private I18n t() {
        return I18n.getInstance(pluginName);
    }
}
