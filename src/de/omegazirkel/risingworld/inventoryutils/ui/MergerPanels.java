package de.omegazirkel.risingworld.inventoryutils.ui;

import java.util.HashMap;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import de.omegazirkel.risingworld.tools.ServerThreadDispatcher;
import net.risingworld.api.Plugin;
import net.risingworld.api.Server;
import de.omegazirkel.risingworld.tools.db.SQLiteConnectionFactory;
import de.omegazirkel.risingworld.inventoryutils.merger.MergeJournal;
import de.omegazirkel.risingworld.inventoryutils.merger.InventoryMerge;
import de.omegazirkel.risingworld.inventoryutils.merger.SelectedSlots;
import de.omegazirkel.risingworld.OZTools;
import de.omegazirkel.risingworld.tools.I18n;
import de.omegazirkel.risingworld.tools.PlayerSettings;
import net.risingworld.api.objects.Player;
import de.omegazirkel.risingworld.tools.ui.InventorySidebar;

/** Keep UI lifetime separate from the persistent opt-in. */
public final class MergerPanels {
    private static final String KEY = "oz.inventoryutils.showItemMerger";
    private final Map<Integer, Player> open = new HashMap<>();
    private final Map<Integer, MergerPanel> panels = new HashMap<>();

    private final I18n i18n;

    private final ServerThreadDispatcher dispatcher;
    private MergeJournal journal;
    private InventoryMerge merger;
    private final Set<Integer> blocked = new HashSet<>();

    public MergerPanels(Plugin plugin, I18n i18n) {
        dispatcher = new ServerThreadDispatcher(plugin);
        this.i18n = i18n;
    }

    public void start(Plugin plugin) {
        journal = new MergeJournal(SQLiteConnectionFactory.open(plugin));
        merger = new InventoryMerge(journal);
        for (Player player : Server.getAllPlayers()) recover(player);
    }

    public void recover(Player player) {
        dispatcher.dispatch(() -> {
            if (player == null || !player.isConnected() || player.isDead() || player.getInventory() == null) return;
            int id = player.getDbID();
            var result = merger.recover(id, sources -> SelectedSlots.reopen(player.getInventory(), sources));
            if (result == InventoryMerge.Result.UNCERTAIN) blocked.add(id);
            else blocked.remove(id);
            if (result == InventoryMerge.Result.NONE) return;
            player.getInventory().syncWithClient();
            String key = switch (result) {
                case SUCCESS -> "success";
                case RESTORED -> "restored";
                default -> "uncertain";
            };
            player.sendTextMessage(i18n.get("tc.merger." + key, player));
        });
    }

    boolean enabled(Player player) {
        return enabled(OZTools.playerSettings(), player.getDbID());
    }

    static boolean enabled(PlayerSettings settings, int playerId) {
        return settings != null && settings.getBoolean(playerId, KEY).orElse(true);
    }

    void toggle(Player player) {
        var settings = OZTools.playerSettings();
        if (settings == null) return;
        settings.setBoolean(player.getDbID(), KEY, !enabled(player));
        if (open.containsKey(player.getDbID())) inventory(player, true);
    }

    public void inventory(Player player, boolean visible) {
        int id = player.getDbID();
        open.remove(id);
        var previous = panels.remove(id);
        if (previous != null) previous.detach();
        if (!visible || !player.isConnected()) return;
        open.put(id, player);
        if (!enabled(player)) return;
        var panel = new MergerPanel(player, i18n, dispatcher, blocked, merger);
        panels.put(id, panel);
        InventorySidebar.register(player, "oz.inventoryutils.merger", 300, panel);
    }

    public void close() {
        dispatcher.close();
        open.clear();
        panels.values().forEach(MergerPanel::detach);
        panels.clear();
        if (journal != null) journal.close();
    }
}
