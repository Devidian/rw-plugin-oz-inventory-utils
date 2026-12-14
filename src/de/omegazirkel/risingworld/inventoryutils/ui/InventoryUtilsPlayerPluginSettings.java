package de.omegazirkel.risingworld.inventoryutils.ui;

import de.omegazirkel.risingworld.tools.ui.BasePlayerPluginSettingsPanel;
import de.omegazirkel.risingworld.tools.ui.PlayerPluginSettings;
import net.risingworld.api.objects.Player;
import de.omegazirkel.risingworld.tools.I18n;


public class InventoryUtilsPlayerPluginSettings extends PlayerPluginSettings {

    private final MergerPanels panels;

    public InventoryUtilsPlayerPluginSettings(String pluginLabel, String pluginVersion, MergerPanels panels) {
        this.panels = panels;
        this.pluginLabel = pluginLabel;
        this.pluginVersion = pluginVersion;
    }

    @Override
    public BasePlayerPluginSettingsPanel createPlayerPluginSettingsUIElement(Player uiPlayer) {
        return new BasePlayerPluginSettingsPanel(uiPlayer, pluginLabel) {

            @Override
            protected void redrawContent() {
                flexWrapper.removeAllChilds();
                var row = defaultSettingsContainer();
                row.addChild(defaultSettingsLabel(I18n.getInstance(pluginLabel).get("tc.merger.show", uiPlayer)));
                row.addChild(switchButtons(uiPlayer, panels.enabled(uiPlayer), event -> {
                    if (!uiPlayer.equals(event.getPlayer())) return;
                    panels.toggle(uiPlayer);
                    redrawContent();
                }));
                flexWrapper.addChild(row);
            }

        };
    }

}
