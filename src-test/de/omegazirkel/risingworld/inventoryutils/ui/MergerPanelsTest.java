package de.omegazirkel.risingworld.inventoryutils.ui;

import static org.junit.Assert.*;
import java.sql.DriverManager;
import org.junit.Test;
import de.omegazirkel.risingworld.tools.PlayerSettings;

public class MergerPanelsTest {
    @Test public void visibleByDefaultAndRespectsSavedChoices() throws Exception {
        try (var db = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            var settings = new PlayerSettings(db);
            assertTrue(MergerPanels.enabled(settings, 7));
            settings.setBoolean(7, "oz.inventoryutils.showItemMerger", false);
            assertFalse(MergerPanels.enabled(new PlayerSettings(db), 7));
            assertTrue(MergerPanels.enabled(settings, 8));
            settings.setBoolean(7, "oz.inventoryutils.showItemMerger", true);
            assertTrue(MergerPanels.enabled(settings, 7));
        }
    }
}
