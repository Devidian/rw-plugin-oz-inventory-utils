package de.omegazirkel.risingworld.inventoryutils.runtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import de.omegazirkel.risingworld.OZInventoryUtils;
import de.omegazirkel.risingworld.inventoryutils.PluginSettings;
import net.risingworld.api.events.player.PlayerCommandEvent;
import net.risingworld.api.events.player.PlayerSpawnEvent;
import net.risingworld.api.objects.Player;

/** Text alternatives for the Tools dialogs, using the shipped catalogs. */
final class StandaloneCommands {
    private final OZInventoryUtils plugin;
    private final PluginSettings settings;
    private final JsonObject en;
    private final JsonObject de;

    StandaloneCommands(OZInventoryUtils plugin, PluginSettings settings) {
        this.plugin = plugin;
        this.settings = settings;
        en = catalog("en");
        de = catalog("de");
    }

    private JsonObject catalog(String language) {
        try {
            Path path = Path.of(plugin.getPath(), "i18n", language + ".json");
            return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        } catch (IOException | RuntimeException ex) {
            System.err.println(plugin.getName() + " missing catalog " + language + ": " + ex);
            return new JsonObject();
        }
    }

    private static String lookup(JsonObject catalog, String key) {
        var value = catalog.get("tc");
        for (String segment : key.split("\\.")) {
            if (value == null || !value.isJsonObject()) return null;
            value = value.getAsJsonObject().get(segment);
        }
        return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
    }

    private void send(Player player, String key) {
        String language = String.valueOf(player.getSystemLanguage()).toLowerCase(Locale.ROOT);
        String text = language.startsWith("de") || language.equals("german") ? lookup(de, key) : null;
        if (text == null) text = lookup(en, key);
        player.sendTextMessage((text == null ? key : text)
                .replace("PH_PLUGIN_NAME", plugin.getName())
                .replace("PH_PLUGIN_VERSION", plugin.getDescription("version"))
                .replace("PH_PLUGIN_CMD", InventoryUtilsPluginRuntime.COMMAND)
                .replace("PH_WELCOME_MESSAGE", Boolean.toString(settings.enableWelcomeMessage)));
    }

    void open(Player player) {
        send(player, "inventoryutils.info.panel.info");
        send(player, "inventoryutils.info.panel.status");
    }

    void command(PlayerCommandEvent event) {
        String[] parts = event.getCommand().split(" ", 2);
        if (!parts[0].equals("/" + InventoryUtilsPluginRuntime.COMMAND)) return;
        switch (parts.length == 1 ? "open" : parts[1]) {
            case "info", "status", "open" -> open(event.getPlayer());
            case "help" -> send(event.getPlayer(), "cmd.help");
            default -> send(event.getPlayer(), "err.cmd.unknown");
        }
    }

    void spawn(PlayerSpawnEvent event) {
        if (settings.enableWelcomeMessage) send(event.getPlayer(), "msg.plugin.welcome");
    }
}
