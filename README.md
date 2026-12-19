# OZ - Inventory Utils

With a sidebar-capable OZ Tools build, the merger is visible by default. The separate inventory shortcut is off by default. Turn **Show Item Merger** off in personal plugin settings to hide it. Your choice persists across reconnects. Open the player inventory and drop two or three different stacks onto the panel. Drop again to replace a selection or click the item to clear it. Hover over each icon to see its quantity and modifier. Closing the inventory discards the selection. The Tools Item Inspector remains independent.

Choose **Merge** and review the native confirmation. Yes permanently replaces all other modifiers with the displayed one. No leaves your inventory untouched. Only stacks with differing modifiers are eligible. Native sorting and ordinary compaction stay in the game.

Use `/oziu` for the radial menu, `/oziu info` for plugin information. Without Tools the text commands and world settings remain available. No other OZ plugin is required.

## Compatibility and safety

Only plain stackable items without custom tooltips in distinct inventory or quick slots are considered. Type, variant, value, status, durability and stack limit must agree. Each interaction rechecks native handles and snapshots. The display can become stale between interactions.

The game's `definitions.db` table `modifiers` supplies tier, damage and defense. The preview orders named groups by those values. When several names share the lowest effects, the first such slot from the left decides the result shown in the confirmation. Recheck this mapping after game updates.

## Recovery

OZ Tools opens a per-world SQLite database. The plugin saves the original slots, item properties and planned outputs in `inventory_merges` before removal. A unique player database ID prevents overlapping operations within the world. The server verifies each removal and each placement, then checks the entire result before marking it complete and deleting the record.

SQLite and the game's own save are separate. After a reload or spawn, a complete original inventory needs no replay. A verified partial removal can restore the missing originals. Confirmed consumption can deliver the result. A partially delivered result must match the recorded prefix before continuing. Missing or conflicting evidence blocks further merges with `RECOVERY_REQUIRED`.

For manual review, preserve the world and plugin database together. Inspect the transaction ID, player, step and JSON payload against the actual inventory and server log. Never issue the payload blindly. Keep unresolved rows during updates or rollback. The plugin does not retain completed item history.

## Installation

Install OZ Tools 0.39.0 or later for the shared inventory UI. Older providers retain standalone commands. Extract the release ZIP into the Rising World Plugins folder. Keep the OZInventoryUtils directory and its existing world databases together during updates.

## Development

Use Java 25 and Maven with the matching OZ Tools build installed. Run `mvn -B clean package` and `scripts/verify-optional-oz.sh`. Install the contents of the resulting ZIP under Plugins. See [runtime checks](RUNTIME_TESTING.md) and [future features](docs/roadmaps/README.md).
