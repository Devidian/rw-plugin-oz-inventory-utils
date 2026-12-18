package de.omegazirkel.risingworld.inventoryutils.ui;

import de.omegazirkel.risingworld.tools.ui.BasePlayerPluginSettingsPanel;
import de.omegazirkel.risingworld.tools.ui.PlayerPluginSettings;
import de.omegazirkel.risingworld.tools.ui.InventoryOverlayPanel;
import de.omegazirkel.risingworld.tools.ui.PluginShortcutVisibility;
import net.risingworld.api.objects.Player;
import de.omegazirkel.risingworld.OZTools;
import de.omegazirkel.risingworld.tools.I18n;


public class InventoryUtilsPlayerPluginSettings extends PlayerPluginSettings {

    private final MergerPanels panels;

    public InventoryUtilsPlayerPluginSettings(String pluginLabel, String pluginVersion, MergerPanels panels) {
        this.panels = panels;
        this.pluginLabel = pluginLabel;
        this.pluginVersion = pluginVersion;
    }

    public static boolean shortcutVisible(String pluginName, Player player) {
        var settings = OZTools.playerSettings();
        return player != null && settings != null && settings.getBoolean(
                player.getDbID(), PluginShortcutVisibility.playerSettingKey(pluginName)).orElse(false);
    }

    @Override
    public BasePlayerPluginSettingsPanel createPlayerPluginSettingsUIElement(Player uiPlayer) {
        return new BasePlayerPluginSettingsPanel(uiPlayer, pluginLabel) {

            @Override
            protected void redrawContent() {
                flexWrapper.removeAllChilds();
                var shortcut = defaultSettingsContainer();
                shortcut.addChild(defaultSettingsLabel(I18n.getInstance(pluginLabel).get("tc.shortcut.visible", uiPlayer)));
                shortcut.addChild(switchButtons(uiPlayer, shortcutVisible(pluginLabel, uiPlayer), event -> {
                    var preferences = OZTools.playerSettings();
                    if (!uiPlayer.equals(event.getPlayer()) || preferences == null) return;
                    preferences.setBoolean(uiPlayer.getDbID(), PluginShortcutVisibility.playerSettingKey(pluginLabel),
                            !shortcutVisible(pluginLabel, uiPlayer));
                    InventoryOverlayPanel.refreshAllVisible();
                    redrawContent();
                }));
                flexWrapper.addChild(shortcut);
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
