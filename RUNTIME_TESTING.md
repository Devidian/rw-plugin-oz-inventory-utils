# Runtime Testing

Standard runtime smoke-test flow for `rw-plugin-oz-*` repositories.

## Prerequisites

- Docker image: `devidian/rising-world-docker:latest`
- Server root inside the container: `/appdata/rising-world/dedicated-server`
- Plugin deployment directory: `/appdata/rising-world/dedicated-server/Plugins`
- Log directory: `/appdata/rising-world/dedicated-server/Logs`

## Local workflow

1. Build the plugin:
   - `mvn -B -DskipTests package`
2. Copy the built plugin folder from `dist/<PluginName>/` into the server plugin directory.
3. Start or restart the Rising World server.
4. Inspect the latest files in `/appdata/rising-world/dedicated-server/Logs`.

## Minimum smoke-test expectations

- The plugin loads without startup exceptions.
- The plugin folder contents are complete after deployment.
- Plugin commands or the main advertised feature can be exercised once.
- No new severe warnings or stack traces appear in startup logs.

## Helper script

Use the repository helper when the server filesystem is locally reachable:

```bash
scripts/docker-runtime-smoke.sh <PluginFolderName>
```

The script deploys `dist/<PluginFolderName>/` into the configured plugin path and prints the newest log files for inspection.

## Player checks

1. As a regular player, verify default on, disable the merger and reconnect. Verify it stays hidden, then enable it and reopen the inventory. Check tooltips and click-to-clear.
2. Select one medkit each of Ruthless, Legendary and Flawless in that order. Expect three Ruthless in one stack. Decline the native prompt and check all three originals. Open it again and confirm once. Verify three Ruthless in the first slot, two free slots, unchanged unrelated items and no unresolved row.
3. With a full inventory, repeat with three Ruthless and three Legendary medkits. Expect four and two Ruthless in the selected slots. Repeated clicks must not add anything.
4. Test a duplicate slot, mismatched properties, a changed source, closing before confirmation and a disconnect. Verify stale callbacks have no effect.
5. As admin enable the Tools Inspector too. Verify both panels are visible and their drops remain independent.
6. Reload and reconnect after a successful merge. Verify no second delivery. Use the SQLite tests for interrupted writes and recovery without risking player data.
