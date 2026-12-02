# minecraft_pack

Fabric mod for **Minecraft Java Edition 26.3**. A dedicated shader pack and the gameplay concept live elsewhere—only the mod is in scope here unless Grant says otherwise. Mod id **voidarsenal** (Void Arsenal); package `com.voidarsenal`.

**License:** [MIT](LICENSE) (see briefing for distribution notes once the Gradle project exists).

## Where to start

| Doc | Purpose |
|-----|---------|
| [AGENT_BRIEFING.md](AGENT_BRIEFING.md) | Full agent manual: workflow, stack versions, setup, gotchas, bootstrap |
| [docs/API_NOTES.md](docs/API_NOTES.md) | Verified 26.3 API names—check before re-researching |

Cursor loads a short summary from [.cursor/rules/minecraft.mdc](.cursor/rules/minecraft.mdc); mixin edits also use [.cursor/rules/mixins.mdc](.cursor/rules/mixins.mdc).

Humans and agents: read the briefing for planning (Grok 4.7) and implementation (Composer 2.5 subagents). Do not push directly to `main`.