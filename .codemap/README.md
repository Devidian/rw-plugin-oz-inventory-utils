# rw-oz-inventory-utils
<!-- codemap-id: rw-oz-inventory-utils -->

## Purpose

Personal inventory settings and confirmed modifier merging with SQLite recovery. The [plugin descriptor](../src/resources/plugin.yml) names [OZInventoryUtils](../src/de/omegazirkel/risingworld/OZInventoryUtils.java) as its lifecycle entry.

## Modules

- [runtime](modules/runtime.md) — Lifecycle, player events, configuration and merger panel.
- [integrations](modules/integrations.md) — Optional integration examples for sibling plugin APIs.

## Build and tests

[Maven](../pom.xml) defines the Java build. Follow [repository validation](../AGENTS.md) for packaging, API checks and runtime validation.

## Dependencies

- `rw-plugin-oz-tools/shared-api` — provided at compile time, optional at runtime. [Evidence](../pom.xml)
- `rw-plugin-oz-tools/ui-settings` — the runtime retains scoped menu and provider registrations and retires them on disable. [Runtime](../src/de/omegazirkel/risingworld/inventoryutils/runtime/InventoryUtilsPluginRuntime.java)
