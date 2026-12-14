# Inventory merger acceptance

Inventory Utils owns the UI, merge and world journal. OZ Tools owns preference persistence and the separate Inspector. Roll back by disabling the plugin and keeping the database with its world. Reconcile all open operations before retiring the database.

- [x] Verify packaged standalone fallback and SQLite recovery with simulated slots.
- [x] Verify Tools UI registration and world journal creation after reload.
- [ ] Verify native confirmation and the [player checks](../../RUNTIME_TESTING.md).
- [ ] Confirm the native slot API preserves every supported property and the client refreshes correctly after merging.
