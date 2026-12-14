# OZ Inventory Utils

Own the modifier preview and personal UI. Keep the admin Inspector in OZ Tools. Journal selected slots in SQLite before confirmed game-thread writes. Verify each step and quarantine ambiguous outcomes. Preserve standalone text commands and the Maven template responsibilities.

## Mandatory Workflow Rules
- Preserve the Java 25 baseline.
- Preserve Maven-based build and packaging behavior.
- Preserve GitHub tag-release compatibility.
- Keep generated plugin repositories autonomous.
- Route shared UI, i18n, settings, persistence, file-watching, and logger
  conventions through `rw-plugin-oz-tools` unless a repository-local need is
  explicitly documented.
- Follow `.codex/agents/*.toml` for local agent roles, task classes, context loading, and escalation.
- Follow `docs/policies/repository-policy.md` for reusable governance rules.
- Keep `README.md`, `HISTORY.md`, and `PLANS.md` aligned with structural changes.
- The `plugin.yml` entry class is the sole Rising World `Listener` and the only
  object passed to `registerEventListener(...)`.
- Keep the entry class thin: lifecycle wiring, listener registration, and
  delegation only. Event methods may only dispatch to focused handler/service
  classes; feature workflows, persistence, UI construction, integration code,
  and non-trivial event handling belong in thematic subpackages.
- Do not let delegated classes implement `net.risingworld.api.events.Listener`.
## Validation
- Run `mvn -B -DskipTests package` for build-impacting changes.
- Run `mvn -B test` when tests exist.
- Review `.github/workflows/*` when release behavior or artifact names change.


## CodeMap

For unfamiliar modules and cross-repository impact, start at [the local CodeMap](.codemap/README.md) and use the [CodeMap skill](.agents/skills/codemap/SKILL.md). Verify relevant source and update and validate affected entries when indexed information changes.
