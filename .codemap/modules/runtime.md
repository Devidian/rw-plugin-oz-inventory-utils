# Lifecycle, player events, configuration and merger panel
<!-- codemap-id: rw-oz-inventory-utils/runtime -->

## Responsibility

Lifecycle, player events, configuration and merger panel. The descriptor entry class is the sole Rising World Listener and delegates to focused classes.

[InventoryUtilsRuntime](../../src/de/omegazirkel/risingworld/inventoryutils/runtime/InventoryUtilsRuntime.java) owns the settings timer and optional integrations. [StandaloneCommands](../../src/de/omegazirkel/risingworld/inventoryutils/runtime/StandaloneCommands.java) supplies text fallback. Run the [packaged smoke test](../../scripts/verify-optional-oz.sh) after packaging.

## Source and tests

- [`OZInventoryUtils`](../../src/de/omegazirkel/risingworld/OZInventoryUtils.java)
- [`InventoryUtilsPluginRuntime`](../../src/de/omegazirkel/risingworld/inventoryutils/runtime/InventoryUtilsPluginRuntime.java)
- [`InventoryUtilsPlayerEventHandler`](../../src/de/omegazirkel/risingworld/inventoryutils/runtime/InventoryUtilsPlayerEventHandler.java)
- [`PluginSettings`](../../src/de/omegazirkel/risingworld/inventoryutils/PluginSettings.java)
- [`PluginGUI`](../../src/de/omegazirkel/risingworld/inventoryutils/PluginGUI.java)

See the [repository index](../README.md) for lifecycle, build and cross-repository dependencies.

[MergerPanels](../../src/de/omegazirkel/risingworld/inventoryutils/ui/MergerPanels.java) registers at order 300 in the Tools InventorySidebar, owns inventory lifetime and reads the personal visibility preference from Tools (default on). [MergerPanel](../../src/de/omegazirkel/risingworld/inventoryutils/ui/MergerPanel.java) rechecks selected handles and presents three Tools ItemSlot controls with hover details and passes snapshots to [MergePreview](../../src/de/omegazirkel/risingworld/inventoryutils/merger/MergePreview.java). The native prompt names the first minimum from the left. Closing the inventory invalidates its callback. [Rule tests](../../src-test/MergePreviewTest.java).

[InventoryMerge](../../src/de/omegazirkel/risingworld/inventoryutils/merger/InventoryMerge.java) runs confirmed operations and recovery on the server thread. [SelectedSlots](../../src/de/omegazirkel/risingworld/inventoryutils/merger/SelectedSlots.java) validates native handles and writes only the selected slots. [MergeJournal](../../src/de/omegazirkel/risingworld/inventoryutils/merger/MergeJournal.java) owns the world SQLite table `inventory_merges` with a unique row per player. Ambiguous changes require review. [SQLite reopen and failure tests](../../src-test/de/omegazirkel/risingworld/inventoryutils/merger/InventoryMergeTest.java).
