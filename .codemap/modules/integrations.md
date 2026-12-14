# Optional integration examples for sibling plugin APIs
<!-- codemap-id: rw-oz-inventory-utils/integrations -->

## Responsibility

Use [OzIntegration](../../src/de/omegazirkel/risingworld/inventoryutils/integration/OzIntegration.java) for optional scoped shortcuts, idempotent Wallet transfers and lazy Event handoff. See the [contract](../../docs/optional-oz.md) and [tests](../../src-test/OzIntegrationTest.java). The older bridge subclasses require Tools when loaded.

## Source and tests

- [`MailBridge`](../../src/de/omegazirkel/risingworld/inventoryutils/MailBridge.java)
- [`WalletBridge`](../../src/de/omegazirkel/risingworld/inventoryutils/WalletBridge.java)
- [`DiscordBridge`](../../src/de/omegazirkel/risingworld/inventoryutils/DiscordBridge.java)

See the [repository index](../README.md) for lifecycle, build and cross-repository dependencies.
