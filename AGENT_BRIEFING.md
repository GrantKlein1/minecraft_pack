# Agent briefing: Minecraft Java Edition mod

**Audience:** the Cursor coding agent working on Grant Klein's Minecraft mod.
**Scope:** a **mod only**. A shader pack is out of scope for now (see the short note in §4.2). The gameplay concept is designed separately; this briefing stays concept-agnostic and uses placeholders like `<modid>`.
**Researched:** Dec 1, 2026, and revised the same day (shader pack dropped; workflow, license, and IDE updated). Every version below was checked against a live source (Mojang's version manifest, Fabric Meta, the NeoForged Maven, the Modrinth API, GitHub, or official docs) unless it's marked **[UNVERIFIED]**.
**Rule zero:** Your training data is almost certainly out of date for this ecosystem. Minecraft changed its version numbering, stopped obfuscating its code, and started adding a Vulkan renderer in 2026. When this file and your memory disagree, trust this file. When this file and the live docs disagree, trust the live docs and update this file.

**Grant is a beginner at Minecraft mod development.** Do not assume he knows Gradle, Fabric, mappings, or the launcher. See “Working with Grant (beginner)” below and §5.1 for how he runs and shares the mod.


---

## Working with Grant (beginner)

Grant has not shipped a Minecraft mod before. When you ask him to do something:

- Explain the step in plain language (what it does, why it is needed).
- Give **exact Windows PowerShell commands** he can copy and paste, from the project folder. Never write `./gradlew` for him — use `.\gradlew.bat ...`.
- Say **what he should see** when it works (for example “BUILD SUCCESSFUL” in the terminal, or the Minecraft title screen with a Mods button).
- If something fails, explain the error in simple terms and give the fix. Don’t assume he can read a Gradle stack trace.
- Do the setup work for him whenever you can (edit files, write commands, prepare folders). **Ask only one question at a time.**

A short play-and-install guide is in **§5.1**.

## 0. Agent workflow rules

Grant works in **Cursor**. He uses **Grok 4.7** to plan and **Composer 2.5 subagents** to write code and do bulk work, so the expensive planner stays off the large diffs. The goal is to save tokens without sacrificing 26.x correctness.

How he selects the model, thinking level, or a subagent is left to Cursor's current UI. This briefing does not invent menu names. In neutral terms: choose **Grok 4.7** for planning, set thinking to **low** or **high** as below, and hand each coding task to a **Composer 2.5** subagent. Exact picker labels are **[UNVERIFIED]**.

### Planning (Grok 4.7)
- **Low thinking** for small, well-bounded tasks (renames, lang keys, a single JSON/datagen fix, a docs tweak).
- **High thinking** for architecture, Mixins, rendering, networking, registry design, and anything that touches a version migration or a removed 26.x API.
- The planner reads this briefing, the relevant official docs (not the whole repo), and only the files that matter.
- It writes a **short plan** to `docs/plans/<feature>.md`. The plan must name:
  - exact file paths to create or change
  - classes, packages, and `<modid>` resource paths
  - the Fabric API / vanilla 26.3 types to use (verified, not remembered)
  - the acceptance checks and the exact Gradle command to run (`.\gradlew.bat build`, a named test, `runDatagen`, and so on)
- The planner **does not write bulk code**. A typo-sized patch is fine; a new feature's Java is not.

### Coding (Composer 2.5 subagents)
- Each subagent gets **one tightly scoped task**: a short brief, the plan path, an exact file list, and the acceptance checks.
- It works **only from that plan**. It does not re-plan, broaden the scope, or start a second feature.
- Run subagents **in parallel only when their file lists do not overlap**.
- If the plan is wrong, an API is missing, a Mixin or registry surprise shows up, a new dependency would be needed, requirements are unclear, or the change would spill past the file list, the subagent **stops and reports back** to Grok. It does not improvise a new design.

### When Composer hands back to Grok
Hand back (and update `docs/STATUS.md` with the blocker) when:
- the plan's types, events, or file paths don't match 26.3 sources
- a Mixin, access widener, or client/server split needs a design call
- `build` or game tests fail for a reason outside the task
- Grant's intent is ambiguous
- the next step would add a dependency, change `gradle.properties` versions, or touch publishing/CI in a way the plan didn't list

Grok then revises the plan (or asks Grant) before any further coding.

### Token-saving habits
- Don't re-read the whole repo. Point every agent at **specific files** and the one plan file.
- Keep plans short (aim for a couple of screens, not an essay).
- Prefer `.\gradlew.bat build` or a **targeted** test/`runDatagen` over `runClient` or a full game launch. Launch the client only when the task's acceptance checks require it.
- **Start a fresh chat per feature** so old context doesn't linger. Leave a short handoff in `docs/STATUS.md` (current branch, last finished task, next task, blockers).

### Correctness for 26.x
- Verify each API against the **26.3** Fabric docs or Fabric API source before using it. Never trust memory or old tutorials.
- Name lookups come from **Mojang names in the 26.3 sources** (`.\gradlew.bat genSources` or https://mcsrc.dev), not Yarn.
- A task is not done until `.\gradlew.bat build` passes and the relevant game tests pass. Don't claim success without that.

### Git hygiene
- One **feature branch** per task (for example `feature/<short-name>`), with small, focused commits and clear messages.
- Agents **do not push to `main`**, do not merge, and **do not force-push**. Grant reviews and merges.

### Performance
Follow the laptop rules in **§8**: 2G Gradle / 3G client to start, `.\gradlew.bat --stop` if Windows is paging, Sodium in the dev client, no heavy per-tick work, no allocations in tick/render loops.

## 0.1 Agent best practices

- **Read before writing.** Open the plan and the listed files first. Make **small, reviewable diffs** that match the plan's file list.
- After every change, run the build or the targeted tests the plan named, and **say what you changed and what you verified**.
- **Never claim success without a passing build.** If requirements are unclear, ask or stop; don't guess.
- **Don't hallucinate APIs.** Look them up in 26.3 sources or docs. Keep secrets (`MODRINTH_TOKEN`, `CURSEFORGE_TOKEN`, and anything like them) out of the repo, commits, and chat logs.
- **Don't add dependencies** without a reason written in the plan. Follow the existing style, packages, and datagen patterns. Prefer Fabric API over a new library.
- **Write a test for each bug fix** and a game test (or client game test) for each feature. Update `docs/STATUS.md` when a task finishes or blocks.
- **No scope creep.** Don't "while I'm here" extra features. Don't leave TODO stubs, empty methods, or commented-out code that pretends the work is done.
- Keep **commit messages clear** (what changed and why). Prefer the **Fabric API over Mixins**; when a Mixin is necessary, keep it minimal and targeted, with `"defaultRequire": 1`.
- **Separate client and server correctly:** client-only types stay in `src/client`, and `runServer` must still start.

## 0.2 Token optimization best practices

Tokens are the scarce resource on this project. Every extra file in context, every always-applied rule, and every repeated web lookup draws from the same usage pool as Grok Chat and the rest of the subscription. Official Cursor docs: applied rules are injected at the start of the model context ([Rules](https://cursor.com/docs/rules)); the context ring next to the prompt breaks usage down by category, including **Rules**, tools, and conversation ([Prompting agents](https://cursor.com/docs/agent/prompting.md)). **Keep always-applied rules short** — this `.mdc` is included on every request, so a long rules file is a standing tax. Put long reference material in `AGENT_BRIEFING.md`, `docs/API_NOTES.md`, or a *scoped* rule, not in `alwaysApply: true`.

### Context hygiene
- **@-mention specific files, not whole folders.** Cursor's docs say to `@` files when you know which ones matter (for example `@src/main/java/.../ModItems.java` and its test), and to skip `@` entirely if you don't — Agent can search on its own. Attaching `@src/` or `@build/` dumps a tree into the window. You can attach several files in one message. Sources: [Help: @ mentions](https://cursor.com/help/customization/context), [Prompting agents](https://cursor.com/docs/agent/prompting.md).
- Prefer `@docs/plans/<feature>.md`, `@docs/STATUS.md`, and `@docs/API_NOTES.md` over pasting their contents again.
- **`.cursorignore`** (project root, `.gitignore` syntax) blocks Agent, Tab, and `@`-mentions from those paths. Cursor also honors `.gitignore` plus a built-in default list (which already includes `.gradle/`). The terminal and MCP tools can still read ignored files, so this is context hygiene, not a security boundary. Source: [Ignore file](https://cursor.com/docs/reference/ignore-file).
- **`.cursorindexingignore`** excludes paths from *codebase indexing / search* but should leave them open if the agent is pointed at a specific file. The current ignore-file page mentions the filename; the indexing-only behavior is documented on the older Cursor ignore-files page and confirmed by Cursor staff on the forum ([thread](https://forum.cursor.com/t/cursorindexingignore-or-cursorindexignore/133325), [staff reply on indexing](https://forum.cursor.com/t/index-specific-folder/147670)). Treat the exact semantics as **partially verified** and prefer `.cursorignore` for secrets and huge generated trees the agent should never ingest.

Concrete lists for this Fabric/Gradle repo (put both files at the repo root when the template is generated):

```gitignore
# .cursorignore — agent / Tab / @ should not ingest these
build/
.gradle/
run/
run-data/
out/
bin/
logs/
crash-reports/
*.log
*.hprof
*.jar
*.jmod
# Loom / IDE junk
.idea/
*.iml
# Secrets (defense in depth; also keep them out of git)
.env
.env.*
*.pem
*.key
```

```gitignore
# .cursorindexingignore — keep out of codebase search, but a named file can still be opened
src/main/generated/
src/generated/resources/
src/gametest/generated/
# Decompiled Minecraft / Loom caches (if they ever appear outside .gradle/)
**/namedMinecraft/**
**/minecraft-sources/**
**/*-sources.jar
**/*.map
# Datagen cache, game captures
**/.cache/
**/screenshots/
```

Do **not** put `src/main/generated/` in `.cursorignore`: datagen output is source of truth for recipes and models, and a plan may need the agent to open one file. Indexing-ignore is enough to stop search from flooding context with generated JSON.

### Rules hygiene (token tradeoff)
- Only `alwaysApply: true` on essentials (the short `minecraft.mdc`). Cursor includes that file on **every** chat ([Rules](https://cursor.com/docs/rules)).
- Split the rest into scoped `.mdc` files with `alwaysApply: false` and `globs`, so they attach only when matching files are in context. Example: `.cursor/rules/mixins.mdc` with `globs: "**/mixin/**,**/mixins/**,**/*.mixins.json,**/*.classtweaker"`.
- Manual or description-gated rules (`@rule-name`, or `description` without `alwaysApply`) stay out of the prompt until needed.
- A file mention inside a rule is *not* inlined; Agent reads it with tools if needed. Anything that must always be present has to live in the rule body — so don't try to shrink `minecraft.mdc` by pointing at the whole briefing.

### Chat hygiene
- **New chat per task.** Don't carry a long thread into the next feature. Write a short handoff to `docs/STATUS.md` instead of re-pasting history. Official `@Chats` can pull a previous conversation if something is truly needed ([@ mentions](https://cursor.com/help/customization/context)); use it rarely.
- Watch the **context ring**. When it fills, Cursor compresses older turns. Start fresh rather than fighting a summarized, lossy thread ([Prompting agents](https://cursor.com/docs/agent/prompting.md)).
- **Don't paste huge logs or stack traces.** Give the first error and a few following lines. Prefer Gradle quiet mode, then grep:

```powershell
.\gradlew.bat build -q
.\gradlew.bat build --offline 2>&1 | Select-String -Pattern "FAILED|error:|What went wrong|e: " -Context 0,20
```

`-q` / `--quiet` is a standard Gradle flag. Don't run `--info` or `--debug` unless debugging the build itself, and don't `@Terminals` a full `runClient` log.

### Model and effort choice
Included Cursor models draw from one shared weekly pool; **model choice changes how fast the pool drains**. Composer 2.5 list rates are much lower than Grok 4.7 (Composer: $0.50 / $2.50 per million input/output; Grok 4.7: $2 / $6). Fast variants and Grok 4.7 long context (>256k, up to 500k) are billed at **2×** (Fast + long context: **3×**). Sources: [Models & pricing](https://cursor.com/docs/models-and-pricing), [Usage and limits](https://cursor.com/help/models-and-usage/usage-limits).

- **Grok 4.7, low thinking:** small plans, typo-sized questions, "which file do I edit?"
- **Grok 4.7, high thinking:** architecture, Mixins, rendering, networking, registry design, version migrations.
- **Composer 2.5 (not Fast):** mechanical implementation from a plan — new classes, datagen, tests, renames.
- **Avoid Fast mode** on either model unless a run is unusually slow and time matters more than usage.
- **Avoid Max Mode** for this work. Official docs: Max Mode exists only on **legacy request-based plans**, extends the context window, and is billed at the model API rate **plus 20%**. Current X Subscription plans **do not include Max Mode**. The default window is enough for most coding tasks. Sources: [Max Mode](https://cursor.com/help/ai-features/max-mode), [Usage and limits](https://cursor.com/help/models-and-usage/usage-limits).
- **[UNVERIFIED / plan-dependent]:** official pricing says the **Plus** tier locks Grok 4.7 to effort **medium**, Fast **off**, and the **256k** window; **Premium and above** can choose Fast and effort levels. Whether Grant can set low/high thinking depends on his plan. Don't assume a control is there. Also unverified: exact thinking-token costs for Grok 4.7 low vs high (not published as a separate line item).

### Plans and subagents
- Keep `docs/plans/<feature>.md` short: goal, exact file list, verified 26.3 APIs, acceptance checks, the one Gradle command. Subagents start with a **clean context** and only see what the parent puts in the prompt, so the plan has to be self-contained ([Subagents](https://cursor.com/docs/subagents)).
- **One Composer subagent per scoped task.** Parallelize only when file lists don't overlap (official docs recommend this for independent parts of the codebase).
- Don't send a "polish" or "review everything" pass after a clean build unless Grant asks. Batch related one-line edits into a single task instead of one agent per typo.
- Don't let a subagent explore the repo; if the plan is missing a path, it should hand back, not search broadly. (The built-in Explore subagent exists for search; this project prefers a named file list instead.)

### Verification, cheapest first
1. Compile / unit tests: `.\gradlew.bat compileJava compileTestJava` or `.\gradlew.bat test --tests <ClassName>`
2. `.\gradlew.bat build` (includes server game tests once those exist) or `.\gradlew.bat runDatagen` when JSON changed
3. `.\gradlew.bat runClientGameTest` or `runClient` / `runServer` **only at milestones** (feature complete, or a client-only bug). A full game launch is slow and log-heavy on the laptop (§8).

### Avoid loops
After **two failed attempts** at the same fix (same error, or a search that already came up empty), **stop and escalate to the Grok planner**. Don't repeat the same web search, docs fetch, or Gradle command with a slightly different wording. Write the failure and the last command into `docs/STATUS.md`.

### Cut lookup cost
Keep **`docs/API_NOTES.md`** as a local cheat sheet of *verified* 26.3 names (Mojang class, Fabric event, "don't use X, use Y", and the URL or source that confirmed it). Agents must check this file before researching an API they might have already looked up. Add a row whenever a lookup is confirmed. Unverified guesses don't belong there.

### Measuring usage
- In the editor, remaining included usage is shown in **settings**, and the **context ring** shows how full the current chat is ([Prompting agents](https://cursor.com/docs/agent/prompting.md), [Usage and limits](https://cursor.com/help/models-and-usage/usage-limits)).
- On **The X Subscription**, open **Usage** at [grok.com/dashboard/usage](https://grok.com/dashboard/usage) (weekly pool, reset date, prepaid credit).
- On a **legacy Cursor plan**, use the dashboard **Billing / Spending** tab (monthly pools and on-demand charges). The exact tab label has appeared as both "Spending" and "Billing" in official pages; check what's in the current dashboard rather than hunting for a stale name.
- Don't invent request counters or unofficial "token dashboards."

---

## Recommended stack (defaults; identifiers in §10)

| Piece | Default | Why |
|---|---|---|
| Minecraft | **Java Edition 26.3** (latest release, Sep 15 2026) | Newest *stable* release. 26.4 is still `26.4-pre-3` (Dec 1 2026). See §1.1. |
| Java | **JDK 25** (Temurin on Windows; JetBrains Runtime 25 optional for enhanced hot swap) | Mojang's 26.x version JSON requires `javaVersion.majorVersion = 25`. |
| Mod loader | **Fabric**: Loader `0.20.1`, Fabric API `0.168.0+26.3` | Lightest toolchain, official docs, client game tests with screenshots, and the most 26.3 mods on Modrinth. |
| Build plugin | **Fabric Loom 1.19.x**, plugin id `net.fabricmc.fabric-loom` (non-remapping), Gradle wrapper 9.8.2 as in the official example mod | This is the official 26.x setup. |
| Names | **Mojang's official names**, which are the real names in 26.x jars | No Yarn, no Intermediary, and no Parchment needed (§1.3). |
| License | **MIT** | Permissive default. Change the Fabric template's CC0 to MIT. Alternatives: LGPL-3.0, or All Rights Reserved. |
| IDE | **Cursor alone** | Gradle tasks, `runClient`, and the Java debugger are enough. IntelliJ IDEA Community is optional (§2.1). |
| Dev extras | **Sodium `mc26.3-0.9.3-fabric`** (release) as `runtimeOnly`, plus Mod Menu `21.0.2` | Players will use Sodium. Test against it in the dev client (§4, §8). |
| Repo layout | Fabric template as the Gradle project (repo root, or a `mod/` subfolder next to this briefing) | Single deliverable: a `.jar`. |
| Publishing | Modrinth via **Minotaur 2.10.0**, CurseForge via **mc-publish v3.3.2** (`Kira-NT/mc-publish`) | §6 |

**Dev machine:** HP Envy x360, Windows 11, i7-1355U, Iris Xe, 16 GB LPDDR5 (about 80% used at idle). Gradle heap **2G**, client heap **3G** to start, and investigate the idle RAM first. Details in §8.

---

## 1. Platform facts (verified)

### 1.1 Minecraft versions, and why 26.3 is still the right target
- **New version scheme:** after 1.21.11 ("Mounts of Mayhem", Dec 2025), Mojang switched to year-based numbers: **26.1** (Mar 2026), 26.1.1, 26.1.2, **26.2** (Jun 16 2026), **26.3** ("Wilderness Bound", Sep 15 2026). **26.4** is in pre-releases (`26.4-pre-3`, Dec 1 2026). *Source: https://piston-meta.mojang.com/mc/game/version_manifest_v2.json*
- **There is no "1.22."** Don't write `1.22` or `1.21.12` anywhere.
- **Java:** 1.20.5–1.21.11 need Java 21. **26.x needs Java 25** (from the version JSON `javaVersion` field). The Fabric 26.1 blog also says the Gradle JVM itself must be Java 25.
- **Rendering backend:** 26.1 was the last OpenGL-only release. **26.2 added an experimental Vulkan backend** (Video Settings → Graphics API: Default / Prefer Vulkan / Prefer OpenGL). *Source: https://fabricmc.net/2026/06/15/262.html*
  - On 26.2 and 26.3, **Default means OpenGL**.
  - In **26.4 Snapshot 9**, Mojang made **Vulkan the default**, marked it no longer experimental, and wrote: "The plan is to ship 26.4 with Vulkan graphics API being the default one unless any critical issues are discovered before the full release." *Official source: https://www.minecraft.net/en-us/article/minecraft-26-4-snapshot-9*
  - **Consequence for the mod:** never make raw OpenGL (`GL11`/`GL30`/LWJGL GL) calls. Go through Blaze3D (`RenderPipeline`, `RenderSystem`, `GpuDevice`, and so on), or the mod breaks on Vulkan and on 26.4.
- **Is 26.3 still best for a mod-only project?** **Yes.** Iris no longer drives the choice, but 26.3 remains the right default:
  - It is the **latest stable release**. 26.4 is still a pre-release.
  - Official templates, Fabric API `0.168.0+26.3` (release, Dec 1 2026), and Sodium's **release** build `mc26.3-0.9.3-fabric` (Nov 21 2026) all target it.
  - Starting on 26.3 means one less port later. Going back to 26.1.2 or 26.2 to chase a slightly larger mod list is a downgrade for a *new* mod that doesn't depend on unported libraries.
  - **Alternatives Grant could still pick:** 26.1.2 or 26.2 have more existing mods if he needs a specific dependency that hasn't reached 26.3. 1.21.1 has the largest ecosystem, but it's obfuscated, needs Java 21, and is two major version families behind. Wait for **26.4** until it's a release and Fabric API + Sodium have stable builds.

- **Ecosystem size (Modrinth mod counts, rechecked Dec 1 2026):**

  | Version | Fabric | NeoForge |
  |---|---|---|
  | 1.21.1 | 20,770 | 23,088 |
  | 26.1.2 | 14,455 | 9,185 |
  | 26.2 | 14,729 | 7,696 |
  | 26.3 | 11,237 | 6,387 |

  NeoForge's 26.1 release post guessed 26.1 would become "the next stable modding version, replacing 1.21.1". That was a personal guess in March, not official, and 26.3 is now the current release. *Source: https://neoforged.net/news/26.1release/*

### 1.2 Loaders in 2026

| Loader | Status Dec 2026 | Use it when |
|---|---|---|
| **Fabric** | Loader 0.20.1. Fabric API 0.168.0+26.3, with 26.4 betas already out. Fast updates. Official docs at docs.fabricmc.net are versioned per Minecraft version. | **Default.** Small to medium content mods, client-side or rendering work, and anything that should stay easy to port. |
| **NeoForge** | 26.3.0.118 (MDK). Four-part versions: `<mc major>.<minor>.<patch>.<build>`, with `-beta` while breaking changes are still allowed. Big content ecosystem (Create and friends). Docs at docs.neoforged.net (currently labelled 26.1). | Large content mods, or mods that depend on NeoForge-only mods, capabilities, or data maps. |
| **Forge (MinecraftForge)** | Still releasing: 66.1.9 for 26.3 (promotions_slim.json). Most of the community moved to NeoForge in 2023–24. | Avoid for new projects. |
| **Quilt** | Loader 0.31.0-beta.6, and it still loads most Fabric mods. Quilt Standard Libraries stalled: the newest build is an alpha for 1.21. | Avoid. Target Fabric, which Quilt users can run. |
| **Multiloader** | `jaredlll08/MultiLoader-Template` (branches up to `26.3`, layout `common/` + `fabric/` + `neoforge/`, using Loom + ModDevGradle). Architectury API 22.1.7 for 26.3 and Architectury Loom 1.17.494 also exist. **Stonecutter** handles multiple Minecraft versions from one source tree. | Only once the mod works on one loader. Don't start multiloader. |

### 1.3 Mappings and deobfuscation (critical)
- Mojang **removed obfuscation starting with 26.1**. The game jar now uses Mojang's official names at runtime, including **parameter and local-variable names**. 26.x version JSONs no longer list `client_mappings`/`server_mappings`. *Sources: https://fabricmc.net/2025/10/31/obfuscation.html , https://fabricmc.net/2026/03/14/261.html*
- **Yarn is discontinued** for 26.1+, and **Intermediary no longer exists** for 26.x. Fabric API itself was renamed to Mojang names, which is not backwards compatible. For example, `ItemGroupEvents` became `CreativeModeTabEvents`.
- **Parchment is optional on 26.x** (NeoForge says you can drop it, or keep it for javadocs). It's still useful on 1.21.11 and older.
- On **1.21.11 and older**, use Mojang mappings (+ Parchment) with the remapping plugin `net.fabricmc.fabric-loom-remap`, and `modImplementation`/`remapJar`.
- On **26.x**, use plugin `net.fabricmc.fabric-loom`, plain `implementation`/`compileOnly`/`runtimeOnly`, and `jar` (no `remapJar`).
- For porting old code, use Loom's `migrateMappings` task or the Ravel IntelliJ plugin: https://docs.fabricmc.net/develop/porting/mappings/
- To browse the source:
  - `.\gradlew.bat genSources` (Fabric; `./gradlew` on Linux/macOS) or the IDE decompiled view.
  - **https://mcsrc.dev** (Fabric's online Vineflower decompiler, which includes Mixin and class-tweaker helpers).
  - **https://linkie.shedaniel.dev** for name lookups on old versions.

---

## 2. Mod dev setup

### 2.1 Fabric (recommended)
**Generate the project** at https://fabricmc.net/develop/template/ (tick "Split client and common sources", "Data generation", and Kotlin only if wanted), or clone https://github.com/FabricMC/fabric-example-mod. Avoid paths with spaces, non-ASCII characters, or OneDrive. On Grant's Windows laptop prefer something like `C:\Projects\<mod-name>` (see §8.5).

The example mod's `gradle.properties` (verified Dec 1 2026), updated with the newer Fabric API build and **laptop-tuned memory** (see §8.2; do not leave the template's `-Xmx1G` as-is):
```properties
org.gradle.jvmargs=-Xmx2G -XX:MaxMetaspaceSize=512m
org.gradle.daemon=true
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
org.gradle.workers.max=4

# Fabric Properties
# check these on https://fabricmc.net/develop
minecraft_version=26.3
loader_version=0.20.1
loom_version=1.19-SNAPSHOT        # latest release on maven: 1.19.7
version=1.0.0
group=com.example          # replace with Grant's package, e.g. com.grantklein.<modid>
fabric_api_version=0.168.0+26.3   # example mod still says 0.167.0+26.3; 0.168.0+26.3 released Dec 1 2026

# Dev-only (not published)
sodium_version=mc26.3-0.9.3-fabric
modmenu_version=21.0.2
```

`build.gradle` essentials (26.x, **no remapping**):
```groovy
plugins { id 'net.fabricmc.fabric-loom' version "${loom_version}"; id 'maven-publish' }

repositories {
  maven { name = "Modrinth"; url = "https://api.modrinth.com/maven" }
}

loom {
  splitEnvironmentSourceSets()
  mods { "<modid>" { sourceSet sourceSets.main; sourceSet sourceSets.client } }
  // accessWidenerPath = file("src/main/resources/<modid>.classtweaker")
  runs {
    configureEach {
      // Megabytes for the forked game JVM. Loom options docs:
      // https://docs.fabricmc.net/develop/loom/options
      memory = 3072
      jvmArguments.addAll([
        "-XX:+UseG1GC",
        "-XX:MaxGCPauseMillis=50"
      ])
    }
  }
}

dependencies {
  minecraft "com.mojang:minecraft:${project.minecraft_version}"
  implementation "net.fabricmc:fabric-loader:${project.loader_version}"
  implementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_api_version}"
  // Dev-only runtime mods. The Modrinth Maven coordinates follow
  // maven.modrinth:<slug>:<version> (https://support.modrinth.com/en/articles/8801191-modrinth-maven).
  // The exact strings are [UNVERIFIED by build]; run .\gradlew.bat dependencies once.
  runtimeOnly "maven.modrinth:sodium:${project.sodium_version}"
  runtimeOnly "maven.modrinth:modmenu:${project.modmenu_version}"
}

tasks.withType(JavaCompile).configureEach { it.options.release = 25 }
java { withSourcesJar(); sourceCompatibility = JavaVersion.VERSION_25; targetCompatibility = JavaVersion.VERSION_25 }
```

**Layout** (split source sets):
```
src/main/java/<pkg>/ModId.java            # ModInitializer (common: both sides)
src/main/java/<pkg>/mixin/...             # common mixins
src/main/resources/fabric.mod.json
src/main/resources/modid.mixins.json
src/main/resources/assets/<modid>/...     # icon, lang, models, textures, sounds
src/main/resources/data/<modid>/...       # recipes, loot_table, tags, worldgen, villager_trade, block_transformer...
src/client/java/<pkg>/client/ModIdClient.java   # ClientModInitializer: rendering, keybinds, screens
src/client/resources/modid.client.mixins.json
src/main/generated/                        # datagen output (runDatagen)
src/gametest/{java,resources}              # if configureTests { createSourceSet = true }
```

**`fabric.mod.json` essentials:**
```json
{
  "schemaVersion": 1,
  "id": "<modid>",
  "version": "${version}",
  "license": "MIT",
  "environment": "*",
  "entrypoints": {
    "main": ["<pkg>.<ModClass>"],
    "client": ["<pkg>.client.<ModClass>Client"],
    "fabric-datagen": ["<pkg>.client.datagen.<ModClass>DataGenerator"]
  },
  "mixins": ["<modid>.mixins.json", {"config": "<modid>.client.mixins.json", "environment": "client"}],
  "depends": {"fabricloader": ">=0.20.1", "minecraft": "~26.3", "java": ">=25", "fabric-api": "*"}
}
```
- Depend on `fabric-api`, **not** `fabric`. That id was removed in 26.1.
- The mod id must be lowercase `[a-z][a-z0-9_-]{1,63}`, and asset/data folder names must match it.
- Do **not** declare a hard dependency on Sodium or Iris. Players may run either, both, or neither. Sodium and Mod Menu are `runtimeOnly` for the dev client only.

**Gradle tasks** (PowerShell on Windows uses `.\gradlew.bat`; Unix uses `./gradlew`):

| Task | What it does |
|---|---|
| `.\gradlew.bat runClient` | Launch the dev client |
| `.\gradlew.bat runServer` | Launch the dev server |
| `.\gradlew.bat runDatagen` | Run data generation (output in `src/main/generated`) |
| `.\gradlew.bat build` | Build, and run unit tests plus server game tests |
| `.\gradlew.bat runClientGameTest` | Run client game tests |
| `.\gradlew.bat genSources` | Decompile Minecraft so you can browse it |
| `.\gradlew.bat vscode` | Generate VS Code/Cursor `launch.json` |
| `.\gradlew.bat validateAccessWidener` | Check the class-tweaker file |
| `.\gradlew.bat migrateMappings` | Port old code to Mojang names |
| `.\gradlew.bat --stop` | Stop the Gradle daemon (free ~2G if the game needs RAM) |

The output jar goes to `build/libs/`.

**IDE: Cursor is sufficient.** IntelliJ is optional.
- Work in **Cursor**. After `.\gradlew.bat vscode`, use the generated launch configs to run and debug `runClient` / `runServer` (F5 in the Run and Debug view, same as VS Code).
- Install a Java extension pack so you get language support, Gradle, and a debugger. These are on Open VSX (so they can be installed in Cursor) as of Dec 1 2026:
  - **Extension Pack for Java** (`vscjava.vscode-java-pack`, which includes **Debugger for Java** `vscjava.vscode-java-debug`)
  - or **Language Support for Java by Red Hat** (`redhat.java`) plus the debugger/Gradle extensions
- Point the Java extension and the Gradle JVM at Temurin 25. Mixin syntax highlighting and accessor generation are nicer in IntelliJ, but they are not required to build or debug.
- **IntelliJ IDEA Community** is **optional**, for advanced debugging, Mixin tooling, and enhanced hot swap. The **Minecraft Development** plugin is free and lists Community as compatible (plugin page, Dec 1 2026). If you use it, **IDEA 2025.3+ is required for Mixins on 26.1+** (Fabric 26.1 blog). Don't leave IntelliJ, Cursor, a browser, and the game all open on this 16 GB laptop (§8).
- **Hot swap:**
  - In Cursor, start the generated config in **Debug** mode. Method-body changes typically hot-swap through the Java debugger. **[How complete Cursor/VS Code hot swap is vs IntelliJ, UNVERIFIED.]**
  - For structural changes (new methods or fields), IntelliJ plus **JetBrains Runtime 25** with `-XX:+AllowEnhancedClassRedefinition` is the reliable path. DCEVM is dead for modern Java, and JBR replaces it. *[JBR flag from general JBR knowledge; Fabric's debugging page covers hot swap and "Hotswapping Mixins": https://docs.fabricmc.net/develop/debugging]*
  - Press **F3+T** to reload assets and use **`/reload`** to reload data.

### 2.2 NeoForge (alternative)
- **Generator:** https://neoforged.net/mod-generator/
- **MDKs:** https://github.com/NeoForgeMDKs, for example `MDK-26.3-ModDevGradle`, updated Nov 29 2026.
- **Plugin:** `id 'net.neoforged.moddev' version '2.0.149'` (ModDevGradle). NeoGradle 7.1.39 also exists, but MDG is the default.
- **`gradle.properties`:**
  ```
  minecraft_version=26.3
  minecraft_version_range=[26.3]
  neo_version=26.3.0.118
  mod_id=...
  ```
- **`build.gradle`:**
  - `java.toolchain.languageVersion = JavaLanguageVersion.of(25)`
  - `neoForge { version = neo_version; runs { client{client()} server{server()} gameTestServer{type="gameTestServer"} data{clientData()} } }`
  - Generated resources go in `src/generated/resources`.
- **Metadata:** `src/main/templates/META-INF/neoforge.mods.toml` (template-expanded), containing `[[mods]] modId/version/displayName` and `[[dependencies.<modid>]]` entries for `neoforge` and `minecraft`.
- **Tasks:** `runClient`, `runServer`, `runGameTestServer`, `runData`.
- **Access Transformers:** `src/main/resources/META-INF/accesstransformer.cfg`, which MDG picks up automatically.
- **Sides:** use `@Mod(value="modid", dist=Dist.CLIENT)` for client-only entry classes.
- **Payloads:** `RegisterPayloadHandlersEvent` → `event.registrar("1").playToClient/playToServer/playBidirectional(TYPE, STREAM_CODEC, handler)`.
- **Docs:** https://docs.neoforged.net/docs/gettingstarted/ , MDG: https://docs.neoforged.net/toolchain/docs/plugins/mdg/
- **Porting primers** (every version change through 26.2→26.3): https://docs.neoforged.net/primer/docs/ . These are the best "what changed" reference for **both** loaders.

### 2.3 Core modding concepts (Mojang names, 26.x)
- **Registries:**
  - Register static content (blocks, items, entity types, sounds, data component types, menu types, and so on) during mod init with `Registry.register(BuiltInRegistries.X, Identifier.fromNamespaceAndPath(MOD_ID, "name"), obj)` on Fabric, or `DeferredRegister` on NeoForge.
  - **Data-driven registries** (enchantments, damage types, biomes, worldgen features, villager trades, painting variants, and so on) come from JSON in `data/`, usually via datagen.
  - 26.3 added mod-registrable **reloadable registries**, which also cover recipes and advancements: `DynamicRegistries.registerReloadable`.
  - The current Mojang name is **`Identifier`**. Older Mojmap code calls it `ResourceLocation`.
  - 26.2 separated block and item **ids** (`BlockIds`, `BlockItemIds`, `ItemIds`) for datagen. Follow vanilla and keep ids separate from instances.
- **Items and data components:**
  - Since **1.20.5**, item stack data lives in **data components** (`DataComponents.*`, custom `DataComponentType<T>` with a `Codec` + `StreamCodec`), not NBT tags.
  - Use `DataComponents.CUSTOM_DATA` only for truly free-form data.
  - Since **26.1**, `ItemStack` can't be created before a world or registries are loaded. Use **`ItemStackTemplate`** in static or data contexts.
  - 26.3 moved fuel, compost, and brewing fuel into components (`COOKING_FUEL`, `COMPOSTABLE`, `BREWING_FUEL`) and made brewing recipes and block transformers data-driven. Fabric's `FuelRegistry`, `CompostingChanceRegistry`, `FabricPotionBrewingBuilder`, and `Strippable`/`Tillable`/`FlattenableBlockRegistry` are **removed**.
- **Saving:** newer versions serialize block entities and entities through **ValueInput/ValueOutput** ("ValueIO", https://docs.neoforged.net/docs/datastorage/valueio) rather than raw `CompoundTag` overrides. Use `Codec`s (https://docs.fabricmc.net/develop/serialization/codecs). Use Fabric Data Attachments or NeoForge Attachments to put data on entities, chunks, or levels.
- **Datagen:**
  - Fabric: `fabricApi { configureDataGeneration() { client = true } }`, a `DataGeneratorEntrypoint` in client sources, and the `runDatagen` task.
  - Commit the generated files.
  - Prefer datagen over hand-written JSON for models, blockstates, loot tables, recipes, tags, and lang.
- **Mixins:**
  - Use them as a last resort, after Fabric API events or APIs.
  - Keep injections narrow (`@Inject` at HEAD/RETURN, `@ModifyReturnValue` or `@WrapOperation` from MixinExtras, which Fabric bundles).
  - Use Accessor/Invoker mixins for private members.
  - Put client-only mixins in the client config.
  - Docs: https://docs.fabricmc.net/develop/mixins/accessors , https://github.com/SpongePowered/Mixin/wiki , MixinExtras: https://github.com/LlamaLad7/MixinExtras
- **Access wideners are now "class tweakers" on Fabric:**
  - Loader 0.18+ and Loom 1.12+.
  - File `<modid>.classtweaker` with the header `classTweaker v1 official`.
  - Set `loom { accessWidenerPath = file(...) }` and `"accessWidener": "<modid>.classtweaker"` in `fabric.mod.json`.
  - They support access widening, interface injection, and enum extension.
  - They only target vanilla classes. Validate with `validateAccessWidener`.
  - NeoForge's equivalent is Access Transformers.
- **Networking (both loaders use vanilla payloads):**
  - Define a `record X(...) implements CustomPacketPayload` with `TYPE = new CustomPacketPayload.Type<>(Identifier)` and `StreamCodec<RegistryFriendlyByteBuf, X> CODEC = StreamCodec.composite(...)`.
  - Fabric: register with `PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC)` (or `serverboundPlay()`), send with `ServerPlayNetworking.send(player, payload)` or `ClientPlayNetworking.send(payload)`, and receive with `...registerGlobalReceiver`.
  - Payloads registered on the server side must also exist on the client.
  - Docs: https://docs.fabricmc.net/develop/networking
- **Sides:**
  - *Physical* side: the client jar vs the dedicated server jar.
  - *Logical* side: `level.isClientSide()`.
  - Client-only classes (`Minecraft`, `*Renderer`, `Screen`, `KeyMapping`, `GuiGraphicsExtractor`...) **must never be referenced from common code**, or the dedicated server crashes with `NoClassDefFoundError`.
  - Always test `runServer`, not just `runClient`.
- **Key Fabric API modules (26.3):**
  - `fabric-networking-api-v1`, `fabric-data-generation-api-v1`, `fabric-gametest-api-v1`, `fabric-client-gametest-api-v1`
  - `fabric-lifecycle-events-v1`, `fabric-events-interaction-v0`, `fabric-command-api-v2`, `fabric-creative-tab-api-v1`
  - `fabric-object-builder-api-v1`, `fabric-item-api-v1`, `fabric-block-api-v1`
  - `fabric-rendering-v1` (incl. `HudElementRegistry`, `BlockColorRegistry`), `fabric-renderer-api-v1`/`indigo`, `fabric-model-loading-api-v1`
  - `fabric-data-attachment-api-v1`, `fabric-transfer-api-v1`, `fabric-resource-loader-v1`, `fabric-key-mapping-api-v1`
  - `fabric-loot-api-v3`, `fabric-biome-api-v1`, `fabric-convention-tags-v2` (`c:` tags), `fabric-tag-api-v1`, `fabric-game-rule-api-v1`
  - Full list: the `fabric-api-0.168.0+26.3.pom`.
- **Recent API changes that old tutorials get wrong:**
  - `HudRenderCallback` was removed; use `HudElementRegistry`.
  - `ColorProviderRegistry` was replaced by `BlockColorRegistry` + `BlockTintSource`.
  - `BlockRenderLayerMap` is mostly unnecessary in 26.1+: the chunk layer is picked automatically from sprite transparency.
  - `GuiGraphics` became **`GuiGraphicsExtractor`** (26.1).
  - `Minecraft.getInstance().setScreen()` became `Minecraft.getInstance().gui.setScreen()` (26.2).
  - Villager trades are data-driven (`data/<ns>/villager_trade`, `trade_set`), so `TradeOfferHelper` is unnecessary.
  - Recipe serializers are now `new RecipeSerializer<>(MapCodec, StreamCodec)`.
  - New in 26.1: `DimensionEvents.MODIFY_ATTRIBUTES`, and `BlockEvents`/`ItemEvents` use hooks.
  - 26.2 added enum extension via class tweakers.

---

## 3. Gotchas for AI coding agents (read twice)
1. **Version hallucination.** You'll want to write 1.20.x/1.21.x code or Yarn names (`PlayerEntity`, `ItemGroup`, `Identifier.of`, `class_1234`). On 26.x, use **Mojang names** (`Player`, `CreativeModeTab`, `Identifier.fromNamespaceAndPath`). If you aren't sure a method exists, **look it up** before writing it: `genSources` sources, https://mcsrc.dev , or Fabric API javadocs (https://maven.fabricmc.net/docs/). Don't guess signatures.
2. **Build-script drift.** On 26.x there's no `mappings ...` line, no `modImplementation`, no `remapJar`, and no `fabric-loom-remap` plugin. Using Java 21 gives "Unsupported class file major version 69". You need JDK 25 for both Gradle and runs.
3. **NBT vs data components.** `stack.getTag()`, `getOrCreateNbt()` and similar don't exist since 1.20.5. Use `stack.get(DataComponents.X)` and `stack.set(...)`, and register custom component types with codecs. `ItemStack` can't be built statically in 26.1+, so use `ItemStackTemplate`.
4. **Raw OpenGL.** Since 26.2 the game can run on Vulkan, so GL calls crash or do nothing there. Use Blaze3D `RenderPipeline`s. This also keeps the mod compatible with Sodium and Iris (§4).
5. **Client classes in common code** crash the dedicated server. Keep them in `src/client`.
6. **Old tutorials and blog posts** (Kaupenjoe, the old Fabric wiki at fabricmc.net/wiki, Forge-era docs) are pre-26.1 and mostly Yarn. Use the version-selected pages on docs.fabricmc.net and docs.neoforged.net, plus the NeoForge primers.
7. **Removed APIs in 26.3** (fuel, compost, brewing builder, strippable/tillable/flattenable, `fabric` mod id, `fabric-convention-tags-v1`, `fabric-loot-api-v2`, `HudRenderCallback`). Check the release blog for the target version: https://fabricmc.net/blog/
8. **Registries are frozen after init.** Register everything in `onInitialize` (or with DeferredRegister). Lazily registering later throws. Datapack-registry content (enchantments and so on) isn't Java-registered; it's JSON or datagen.
9. **Resource paths:** everything is lowercase, uses the mod id as the namespace, and is singular in modern vanilla (`loot_table/`, `recipe/`, `tags/block/`, `tags/item/` since 1.21). The vanilla wiki's "Data pack" page is authoritative for the folder names of your version: https://minecraft.wiki/w/Data_pack . Windows is case-insensitive, so a wrong-case path can work on Grant's laptop and fail in CI.
10. **Mixin target names** must match the 26.x Mojang names, which differ from Yarn. Verify with mcsrc.dev. Set `"defaultRequire": 1` in mixin configs so silent misses fail loudly during development.
11. **Pinning:** keep all versions in `gradle.properties`. Don't silently bump Minecraft. Moving 26.3→26.4 is a port, not a dependency bump.
12. **Don't mixin into vanilla chunk meshing or bypass Sodium.** Custom models should be standard JSON or baked models, or use the Fabric Renderer / Model Loading API.

---

## 4. Player-side rendering mods, and a future shader pack

### 4.1 Stay compatible with Sodium and Iris
Many players run **Sodium** (a chunk-rendering rewrite) and often **Iris** (a shader-pack loader that sits on Sodium). The mod must work in vanilla, with Sodium alone, and with Sodium + Iris.

Rules:
- **No raw OpenGL or LWJGL GL calls.** Use vanilla / Blaze3D APIs: `RenderPipeline`, `RenderSystem`, `GpuDevice`, `GuiGraphicsExtractor`, baked models, particles, and Fabric Rendering / Model Loading. That keeps the mod working on the Vulkan backend (26.2+) and under Iris, which takes over the GL context when a pack is active.
- **Don't mixin into vanilla chunk rendering** (`SectionCompiler`, `ChunkSectionLayer`, terrain tessellation, and similar). Sodium replaces that path. If you need custom block models, use JSON models, the Fabric Renderer API, or the Model Loading API.
- Sodium has supported Fabric Renderer API (FRAPI) natively since 0.6, so the old Indium compatibility mod is no longer needed. *[0.6 detail from memory; verify on the Sodium Modrinth page if this comes up.]*
- **Don't ship custom core shaders or post-effect overrides as the only rendering path.** Iris **ignores mod and resource-pack core shaders while a shader pack is active** (Iris docs: `docs/development/compatibility/core-shaders.md` on https://github.com/IrisShaders/Iris). If the mod ever needs a custom `RenderPipeline`, also register it with `IrisApi` behind an `isModLoaded("iris")` guard, and always keep a vanilla fallback. This is optional until the concept actually needs it.
- **Do not declare a required dependency** on Sodium or Iris. Add Sodium (and optionally Iris) only as `runtimeOnly` in the dev environment. Iris is optional for day-to-day work; Sodium should be in the dev client so performance and meshing match what players see (§8.3).
- **Embeddium** is effectively dead (last release: 1.21.1, Jan 2025). Official Sodium runs on Fabric and NeoForge. Don't target Embeddium.
- Current versions for 26.3 (Modrinth, Dec 1 2026): Sodium **`mc26.3-0.9.3-fabric`** (release, Nov 21). A `0.9.4-beta.2` also exists; prefer the release unless a bug forces the beta. Iris **`1.11.7+26.3-fabric`** exists if you need to test with a shader pack later. Iris still **does not support Vulkan**; if you add it, set Graphics API to Prefer OpenGL.

### 4.2 Future: shader pack
Grant decided to build **only the mod** for now. Do not create a `shaderpack/` folder, shader CI, shader tests, or shader licensing work unless he reopens this.

If that changes, earlier research notes and fetched docs are in `research/` next to this briefing (including shader format notes and license caveats). The short version: target Iris, not OptiFine (the 26.3 OptiFine preview has shaders broken); Iris has no Vulkan support, which makes 26.4 awkward; start from shaderLABS Base-330 (Unlicense); **do not copy Complementary, BSL, Photon, or Bliss**.

---

## 5. Testing and quality
- **Unit tests (Fabric):** `testImplementation "net.fabricmc:fabric-loader-junit:${loader_version}"` and `test { useJUnitPlatform() }`. To use registries in tests, call `SharedConstants.tryDetectVersion(); Bootstrap.bootStrap();` in `@BeforeAll` (see the Fabric docs page).
- **Server game tests (vanilla framework):**
  - Since 1.21.5, game tests are **data-driven**: `data/<ns>/test_instance/*.json`, `test_environment/*.json`, and structure `.nbt` files, run via the `/test` command.
  - Fabric: `fabricApi { configureTests { createSourceSet = true; modId = "modid-test"; enableGameTests = true; enableClientGameTests = true; eula = true } }`.
  - Put a separate `src/gametest/resources/fabric.mod.json` with the `fabric-gametest` and `fabric-client-gametest` entrypoints there.
  - Annotate test methods with `@GameTest` (`net.fabricmc.fabric.api.gametest.v1.GameTest`) taking a `GameTestHelper`.
  - These run automatically on `.\gradlew.bat build`.
- **Client game tests (Fabric):**
  - Implement `FabricClientGameTest.runTest(ClientGameTestContext)`.
  - Create a world with `context.worldBuilder().create()`, call `waitForChunksRender()`, then `context.takeScreenshot("name")`.
  - Run with `.\gradlew.bat runClientGameTest`.
  - For CI, use `ClientProductionRunTask` with `useXVFB = true`, plus `productionRuntimeMods` for Fabric API.
  - Screenshots go to `build/run/clientGameTest/screenshots`.
  - If the network synchronizer fails on CI, add `-Dfabric.client.gametest.disableNetworkSynchronizer=true`.
  - Source: https://docs.fabricmc.net/develop/automatic-testing
- **NeoForge:** use the `gameTestServer` run (`.\gradlew.bat runGameTestServer`) and `neoforge.enabledGameTestNamespaces`. Docs: https://docs.neoforged.net/docs/misc/gametest
- **GitHub Actions** (based on the official example mod workflow):
  ```yaml
  jobs:
    build:
      runs-on: ubuntu-24.04
      steps:
        - uses: actions/checkout@v6
        - uses: gradle/actions/wrapper-validation@v6
        - uses: actions/setup-java@v5
          with: { java-version: '25', distribution: 'microsoft' }   # or temurin
        - run: chmod +x ./gradlew && ./gradlew build                # unit + server gametests
        - uses: actions/upload-artifact@v7
          with: { name: Artifacts, path: build/libs/ }
    client_game_test:
      runs-on: ubuntu-24.04
      steps:
        - uses: actions/checkout@v4
        - uses: actions/setup-java@v4
          with: { distribution: temurin, java-version: 25 }
        - run: sudo apt-get update && sudo apt-get install -y mesa-vulkan-drivers xvfb
        - run: ./gradlew runProductionClientGameTest
        - if: ${{ !cancelled() }}
          uses: actions/upload-artifact@v4
          with: { path: build/run/clientGameTest/screenshots }
  ```
  CI is Linux, so workflows use `./gradlew`, not `gradlew.bat`.
- **Lint and static checks:**
  - Run `.\gradlew.bat build`.
  - Add a `ValidateMixinNameTask` (from Loom tasks) and `validateAccessWidener`.

---

## 5.1 Testing and playing your mod (beginner)

This is a **mod** (a jar you add to Minecraft), not a modpack.

**Try it in the dev game (easiest).** In PowerShell, from the project folder, run:

```powershell
.\gradlew.bat runClient
```

The first run can take several minutes (it downloads the game and libraries). When it works, the Minecraft title screen opens. Create a new **Creative** world with **Allow Cheats: ON**. In chat (`T`), give yourself mod items or summon mod mobs (replace `<modid>` with the real id):

```
/give @s <modid>:void_sword
/summon <modid>:<mob_name>
```

**Automated tests:** `.\gradlew.bat build` runs unit tests and server game tests. Client game tests: `.\gradlew.bat runClientGameTest`. You should see `BUILD SUCCESSFUL`.

**Build a jar to install:**

```powershell
.\gradlew.bat build
```

The file lands in `build\libs\`. Use the jar that is **not** named `-sources` or `-dev` (for example `mymod-1.0.0+mc26.3.jar`).

**Play in regular Minecraft (Fabric 26.3):**

1. Install **Java 25** if you haven’t already (§8.5): `java -version` should mention `25`.
2. Install Fabric for **26.3** with the official installer: download the Windows `.exe` from https://fabricmc.net/use/installer/ , close the launcher, pick Minecraft **26.3**, leave **Create profile** checked, click Install. Then in the official launcher choose the **Fabric** profile and press Play. *Verified from https://docs.fabricmc.net/players/installing-fabric/windows*
3. Or use the **Modrinth App** (https://modrinth.com/app — site verified). Create a Fabric 26.3 instance and add the jars to that instance’s mods folder. Exact in-app clicks are **[UNVERIFIED]**.
4. Put these jars in the mods folder: your mod, **Fabric API** for 26.3 (https://modrinth.com/mod/fabric-api), **GeckoLib** only if the mod uses it, and **Sodium** optionally. Official launcher folder: `%appdata%\.minecraft\mods` (paste that into File Explorer). A Modrinth instance has its own mods folder.

You should see the game start and your items appear in a creative tab or via `/give`. If Minecraft crashes on startup, skip to the problems list below.

**Share with friends:** send them the same set of jars (mod + Fabric API + any required library such as GeckoLib) and tell them to use Fabric **26.3**. For a multiplayer server, the **server** needs the same mod jar (and required libraries). Client-only extras like Sodium are optional on the server and often are not installed there.

**Common problems:**

| What happens | Likely cause | Fix |
|---|---|---|
| Error about unsupported class file or “Java 21” | Wrong Java | Install Temurin 25 and use that JDK (`java -version` → 25). See §8.5. |
| “Fabric API is not installed” / missing `fabric-api` | Fabric API isn’t in mods | Download the **26.3** Fabric API jar into the same mods folder. |
| Game or installer version doesn’t match | Minecraft isn’t 26.3, or the jar was built for another version | Use Fabric profile **26.3** and the jar from this project’s `build\libs\`. |
| Crash as soon as you click Play | Mix-up of versions or a missing library | Open `%appdata%\.minecraft\logs\latest.log` or the `crash-reports\` folder (dev runs: the project’s `run\logs\`). Share the last error lines, not the whole file. |
| The laptop stutters or Windows shows “out of memory” | 16 GB is tight (§8) | Close the browser, run `.\gradlew.bat --stop`, use 3G for the game, not 4G. |

---

## 6. Distribution and legal
- **Modrinth:**
  - Project type is "mod".
  - Gradle: `id "com.modrinth.minotaur" version "2.10.0"` with `modrinth { token = System.getenv("MODRINTH_TOKEN"); projectId = "..."; versionNumber = version; versionType = "release"; uploadFile = jar; gameVersions = ["26.3"]; loaders = ["fabric"]; dependencies { required.project "fabric-api" } }`, then run `.\gradlew.bat modrinth`.
  - Use `syncBodyFrom` to sync README.md to the project description.
  - Docs: https://github.com/modrinth/minotaur
- **CurseForge + Modrinth from GitHub Actions:** `Kira-NT/mc-publish@v3.3.2` (renamed from `Kir-Antipov/mc-publish`). Store tokens as repository secrets (`MODRINTH_TOKEN`, `CURSEFORGE_TOKEN`, a CurseForge project id).
- **Versioning:** `MAJOR.MINOR.PATCH+mc26.3`, for example `my-mod-1.2.0+mc26.3-fabric.jar`. Keep a `CHANGELOG.md`, and tag releases `v1.2.0`.
- **Maven publish** (optional): `maven-publish` is already in the templates.
- **Legal (Mojang EULA + Usage Guidelines):**
  - Mods you create from scratch belong to you, as long as they don't contain a *substantial part of Mojang's code or content*.
  - You may distribute the **mod only, never a "modded version"** of the game. Don't redistribute Minecraft jars, decompiled sources, vanilla textures, sounds, or models.
  - **You can't sell mods** or make them pay-to-earn. Donations and Modrinth or CurseForge rewards programs are the normal route.
  - Include a disclaimer: "NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT."
  - Don't use Minecraft logos or branding as your own branding.
  - Sources: https://www.minecraft.net/en-us/eula , https://www.minecraft.net/en-us/usage-guidelines
- **License: MIT** (default).
  - When generating the Fabric template, change its default **CC0-1.0** to **MIT**: replace the root `LICENSE` file with the MIT text, and set `"license": "MIT"` in `fabric.mod.json`. If a NeoForge MDK is used later, change its "All Rights Reserved" default the same way.
  - Alternatives, if Grant wants them later: **LGPL-3.0**, or **All Rights Reserved**.
  - Credit third-party snippets in `CREDITS.md`.

---

## 7. Sources the agent should consult (in this order)
1. **Fabric docs (versioned; pick 26.3):** https://docs.fabricmc.net/develop/
   - Key pages: `getting-started/*`, `loader/fabric-mod-json`, `loom/*`, `class-tweakers/`, `networking`, `data-generation/setup`, `automatic-testing`, `debugging`, `porting/`
   - Fabric version picker: https://fabricmc.net/develop/
   - Release blogs (breaking changes per Minecraft version): https://fabricmc.net/blog/ , especially `/2026/03/14/261.html`, `/2026/06/15/262.html`, `/2026/09/15/263.html`
   - Example mod: https://github.com/FabricMC/fabric-example-mod
   - Fabric API source and testmods: https://github.com/FabricMC/fabric
2. **NeoForge:** https://docs.neoforged.net/docs/gettingstarted/
   - Porting primers: https://docs.neoforged.net/primer/docs/
   - MDG: https://docs.neoforged.net/toolchain/docs/plugins/mdg/
   - MDKs: https://github.com/NeoForgeMDKs
   - Blog: https://neoforged.net/news/26.1release/
3. **Source browsing:** `.\gradlew.bat genSources`, https://mcsrc.dev , https://linkie.shedaniel.dev (old mappings)
4. **Minecraft Wiki:** https://minecraft.wiki/w/Java_Edition_26.3 , https://minecraft.wiki/w/Data_pack , https://minecraft.wiki/w/Game_test
5. **Mixins:** https://github.com/SpongePowered/Mixin/wiki , https://github.com/LlamaLad7/MixinExtras/wiki
6. **Multiloader:** https://github.com/jaredlll08/MultiLoader-Template , https://docs.architectury.dev/ , https://github.com/stonecutter-versioning/stonecutter
7. **Publishing:** https://github.com/modrinth/minotaur , https://github.com/Kira-NT/mc-publish , https://support.modrinth.com/en/articles/8801191-modrinth-maven
8. **Sodium / Iris** (compatibility only): https://modrinth.com/mod/sodium , https://github.com/IrisShaders/Iris (API in `common/src/api/java/net/irisshaders/iris/api/v0/`)
9. **Discords (humans only; the agent can't join):**
   - Fabric: https://discord.gg/v6v4pMv
   - NeoForged: https://discord.neoforged.net
   - The Fabric and NeoForged invite links are **[UNVERIFIED this session]**.

---

## 8. Dev machine and performance

Grant's laptop is a modest, memory-tight machine. Tune Gradle and the dev client for it, and write the mod so it stays cheap on an iGPU.

### 8.1 Hardware
- **HP Envy x360**, **Windows 11**
- **Intel Core i7-1355U**: 10 cores / 12 threads (2 performance + 8 efficiency cores; the P-cores are hyper-threaded)
- **Intel Iris Xe** integrated graphics, **shared system memory** (there is no discrete GPU). The iGPU steals from the same 16 GB the OS, Gradle, the IDE, and the game use.
- **16 GB LPDDR5**, with **about 80% already used when idle**. That leaves roughly 3 GB free before Gradle or Minecraft starts, which is not enough. **The first step is to find out what is holding RAM** (Task Manager → Processes, startup apps, OneDrive, browsers, old Java/Gradle daemons). 80% idle is unusually high for a clean 16 GB Windows 11 machine.
- **NVMe SSD** (I/O is not the bottleneck; RAM and the iGPU are).

Until idle use is down, stay at the **low end** of the ranges below. After Grant has 8 GB or more free at idle, the client heap can move from 3G to 4G.

### 8.2 Gradle settings
The official Fabric example mod uses `-Xmx1G` plus parallel and configuration cache. On this laptop, use:

```properties
# gradle.properties
org.gradle.jvmargs=-Xmx2G -XX:MaxMetaspaceSize=512m
org.gradle.daemon=true
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
org.gradle.workers.max=4
```

- **Heap 2G, not 3G, to start.** Gradle and the game will often be alive at the same time (`runClient` starts the client but leaves the daemon running). 3G Gradle + 3–4G client plus Windows, Cursor, and Iris Xe shared memory will push a 16 GB machine into paging. If builds themselves run out of memory, bump Gradle to `2.5G` or `3G` *while not running the game*, then bring it back down.
- **Daemon on.** It makes incremental compiles much faster. If the game stutters or Windows starts using the page file, run `.\gradlew.bat --stop` before a long play-test.
- **Parallel + caching on.** `workers.max=4` (not 12) so Gradle doesn't spawn a worker per thread and starve RAM. The 1355U's E-cores don't help a 12-worker Java compile anyway.
- **Configuration cache is supported.** The official Fabric example mod sets `org.gradle.configuration-cache=true`, and Loom 1.18+ uses Gradle-task run configurations by default so IntelliJ doesn't break the cache (https://github.com/FabricMC/fabric-loom/issues/1349 , Loom 1.18/1.19 release notes). If a custom task or an IntelliJ-injected run config fails with a configuration-cache error, run once with `.\gradlew.bat --no-configuration-cache` to confirm, then fix the task or keep using the Gradle `runClient` task (Loom's default) instead of a raw IDEA run.
- Don't run a heavy `build` or `genSources` at the same time as the game.

### 8.3 Dev client memory and run args
Set the **game** heap in Loom, not in `org.gradle.jvmargs` (that only affects Gradle):

```groovy
loom {
  runs {
    configureEach {
      memory = 3072          // megabytes; Loom options docs
      jvmArguments.addAll([
        "-XX:+UseG1GC",
        "-XX:MaxGCPauseMillis=50"
      ])
    }
  }
}
```

- **Start at 3G** (`memory = 3072`). 4G is fine after idle RAM is cleaned up, but 4G + a 2G Gradle daemon + Cursor + shared GPU memory is tight on 16 GB.
- G1 is already the default on Java 25, so `-XX:+UseG1GC` is explicit rather than required. Don't add aggressive CMS/ZGC flags. **[ZGC / generational ZGC on 16 GB + an iGPU: untested here; don't switch collectors unless there's a measured problem.]**
- In-game, keep daily settings modest so the iGPU and shared memory have room: render distance **8–12**, graphics **Fancy** (try Fabulous only for occasional checks), VSync on if frames are tearing and the CPU is spinning. Use a small creative test world, not a 32-chunk Fancy world, for day-to-day work.

**Sodium in the dev client** is required, not optional. Add it as `runtimeOnly` (coordinates in §2.1) so meshing and frame times match what most players see. Confirm it loaded on the mods screen or F3. Leave Iris out of the default dev run unless a specific rendering issue needs it; Iris also forces OpenGL (§8.6).

### 8.4 Mod-side performance rules
The server has a **50 ms** tick budget (20 TPS). The client has a frame budget of about **16 ms** at 60 FPS, and Iris Xe will often be the limit, not the CPU.

**Don't:**
- Do expensive work every tick (world scans, pathfinding for every entity, rebuilding caches, disk I/O, networking dumps).
- Allocate in hot loops: no `new BlockPos(...)` inside tick/render loops (use `BlockPos.MutableBlockPos` or a reused instance), no boxed primitives, no `Stream`/`collect` on the tick or render thread, no string concatenation in `render(...)`.
- Tick a block entity when it has nothing to do. Return a **null ticker** when the block is idle.
- Rebuild meshes, baked models, or compiled render state every frame. Cache, and invalidate only when the block state, data, or resource reload actually changes.
- Mixin into Sodium or vanilla chunk meshing to "fix" performance. Fix the model or the update rate instead.
- Run work on the render thread that can happen on a background executor (except actual GL/Blaze3D calls, which must stay on the render thread).

**Do:**
- Early-return in tick events; subscribe narrowly; process a few entries per tick instead of the whole world.
- Use vanilla/Fabric events, scheduled ticks, and chunk tickets rather than polling.
- Cache expensive lookups (tag membership, recipe matches, path results) with a clear invalidation rule.
- Profile before "optimizing." In-game: F3, the pie profiler (`F3+1` / the debug pie — **[exact 26.3 keybind UNVERIFIED]**). For a deeper look, the Spark mod or JDK Flight Recorder. Watch allocation rate, not just FPS.
- Test with Sodium loaded, at the modest video settings above, on this laptop. If it is smooth here, it will be fine on a desktop GPU.

### 8.5 Windows notes
**Java 25:**
- Install Temurin 25 with PowerShell: `winget install EclipseAdoptium.Temurin.25.JDK` (package id from https://adoptium.net/installation ). Or download the MSI from Adoptium and tick **Set JAVA_HOME** and **Add to PATH**.
- Confirm in a **new** PowerShell window: `java -version` (should report 25) and `echo $env:JAVA_HOME`.
- Point IntelliJ / Cursor / the Gradle JVM at that JDK. Minecraft 26.x will not start on Java 21.

**Commands** are `gradlew.bat`, not `./gradlew`:
```powershell
cd C:\Projects\<mod-name>
.\gradlew.bat build
.\gradlew.bat runClient
.\gradlew.bat runServer
.\gradlew.bat runDatagen
.\gradlew.bat genSources
.\gradlew.bat vscode
.\gradlew.bat --stop
```
If execution policy blocks the wrapper: `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`. `gradlew.bat` itself doesn't need that; it's only relevant if you run `.ps1` scripts.

**Paths:**
- Keep the project short and simple, e.g. `C:\Projects\<mod-name>`. Avoid spaces, non-ASCII characters, and **OneDrive / Documents / Desktop** (cloud sync fights Gradle's file locking).
- Enable Win32 long paths (Admin PowerShell), then turn on long paths in Git:
  ```powershell
  New-ItemProperty -Path "HKLM:\SYSTEM\CurrentControlSet\Control\FileSystem" -Name "LongPathsEnabled" -Value 1 -PropertyType DWORD -Force
  git config --system core.longpaths true
  ```
  The Fabric template and Gradle caches can exceed the old 260-character limit once you nest `build\` and `.gradle\`.
- Keep `.gitattributes` with `* text=auto eol=lf` (the Fabric template already does). Windows is case-insensitive; CI is not. Always use lowercase resource paths.

**Windows Defender:**
Gradle and the game touch thousands of small files. Defender scanning the project and the Gradle cache is a common cause of multi-minute builds. Add exclusions (Admin PowerShell, adjust the project path):
```powershell
Add-MpPreference -ExclusionPath "$env:USERPROFILE\.gradle"
Add-MpPreference -ExclusionPath "C:\Projects\<mod-name>"
```
Or: Windows Security → Virus & threat protection → Manage settings → Exclusions. Don't exclude the whole user profile. These exclusions are a tradeoff; only add the Gradle cache and this repo.

### 8.6 Vulkan or OpenGL on Iris Xe?
On **26.3**, leave **Graphics API** at **Default / Prefer OpenGL** for daily work. Then occasionally set **Prefer Vulkan**, restart, and compare.

Why OpenGL day-to-day:
- It is the 26.3 default. Vulkan is still labelled experimental in 26.3.
- Sodium's 26.3 release is well used on that path.
- If Iris is added later, it **does not support Vulkan** and will ask the game to switch back to OpenGL.

Why still test Vulkan:
- 26.4 Snapshot 9 made Vulkan the default and no longer experimental, and Mojang plans to ship 26.4 that way unless something critical comes up (https://www.minecraft.net/en-us/article/minecraft-26-4-snapshot-9). The mod must keep working there, which is another reason to avoid raw GL.
- After changing the setting, **restart**, then check F3: the backend line should say `Vulkan` or `OpenGL`. If Vulkan fails to start, 26.3 falls back and the next launch returns to Default.

**Iris Xe numbers:** I did not find a benchmark for an i7-1355U / Iris Xe on 26.3. Mojang fixed serious Vulkan slowness on **Intel Arc** in 26.3 Snapshot 6 (MC-307319). A *slight* Vulkan regression vs OpenGL on an older **Intel UHD 605** iGPU was filed for 26.3 Snapshot 6 (MC-310538) and closed as Working as Intended. Treat Iris Xe performance as **unknown**: Grant should compare FPS and frametimes on this laptop at the same render distance and quickly switch back if Vulkan is unstable or slower. **[UNVERIFIED on this machine.]**

---

## 9. Bootstrap plan (step by step)
**Phase 0: the laptop.** Defaults are already chosen: Minecraft 26.3, Fabric, MIT, Cursor. On the laptop: install JDK 25, pick a short project path, add Defender exclusions, and check Task Manager for the 80% idle RAM. Grant still supplies the identifiers in §10 (`<modid>`, display name, package).

**Phase 1: repo skeleton**
```
<repo>/
  .cursor/rules/minecraft.mdc
  AGENT_BRIEFING.md          # this file; can later move to docs/
  docs/plans/                # Grok writes short feature plans here
  docs/STATUS.md             # handoff log for fresh chats
  docs/API_NOTES.md          # verified 26.3 API cheat sheet (§0.2)
  .cursorignore
  .cursorindexingignore
  .cursor/rules/minecraft.mdc   # alwaysApply, keep short
  .cursor/rules/mixins.mdc      # globs: mixin paths only
  gradle / src / build.gradle / gradle.properties / src/main/resources/fabric.mod.json
  LICENSE                    # MIT (replace the template's CC0)
  .github/workflows/build.yml
```
(If he wants the briefing to live outside the Gradle root, put the template in `mod/` and keep these docs at the repo root.)

1. Install Temurin 25 (`winget install EclipseAdoptium.Temurin.25.JDK`). In Cursor, install the Extension Pack for Java (or Red Hat Java + the debugger). IntelliJ IDEA Community 2025.3+, the Minecraft Development plugin, and JBR 25 are optional (hot swap / Mixin tooling).
2. Generate the mod at fabricmc.net/develop/template: Minecraft 26.3, split sources, datagen on. Unzip it to the path in §8.5.
3. Apply the `gradle.properties` and Loom `memory = 3072` settings from §2.1 / §8. Set `<modid>`, the display name, and the package. **Switch the license from CC0 to MIT** (`LICENSE` + `fabric.mod.json`). Add Sodium and Mod Menu as `runtimeOnly`.
4. `.\gradlew.bat build`, then `.\gradlew.bat runClient`. Confirm the main menu loads, Mod Menu lists the mod, and Sodium is present.
5. Add `docs/plans/`, a short `docs/STATUS.md`, `docs/API_NOTES.md`, and the `.cursorignore` / `.cursorindexingignore` lists from §0.2. `git init`. Keep the template `.gitignore` (`build/`, `.gradle/`, `run/`, `out/`, `*.iml`). First commit on `main`, then do feature work on branches. Push to GitHub (GrantKlein1) only when Grant asks.

**Phase 2: mod foundations** (concept-agnostic; use `<modid>` everywhere)
1. Create `<ModClass>.id(path)`, registration classes, a creative tab, lang, and a single test item and block under `assets/<modid>/` and `data/<modid>/`. Generate the models, lang, loot, and recipe with datagen.
2. Add a payload pair (C2S + S2C) only if the later concept needs networking.
3. Enable `configureTests`. Write one server game test and one client game test (screenshot).
4. Add CI (build + client game test). Set the mixin configs to `"defaultRequire": 1`.
5. `.\gradlew.bat runServer` smoke test (no client classes leaking into common code).
6. Play-test with Sodium at 8–12 render distance. Optionally repeat once with Prefer Vulkan.

**Phase 3: release**
1. Modrinth + CurseForge projects, Minotaur / mc-publish workflow on tag push, CHANGELOG, disclaimer, and the MIT license.

---

## 10. Identifiers Grant still needs to supply
The stack is already chosen (26.3, Fabric, MIT, Cursor). The gameplay concept is designed separately and is not an open item here. What is still needed before the template is generated:

1. **`<modid>`** (lowercase, `[a-z][a-z0-9_-]{1,63}`), **display name**, and **Maven `group` / package** (for example `com.grantklein.<modid>`).
2. **Modrinth and CurseForge project ids**, when it is time to publish.

Revisit version or loader only if a required dependency has not reached 26.3, or when 26.4 is a stable release with Fabric API and Sodium builds.

---

## 11. Version cheat sheet (Dec 1 2026)
| Thing | Version | Source |
|---|---|---|
| Minecraft latest release / snapshot | 26.3 / 26.4-pre-3 | Mojang version manifest |
| Java (26.x) | 25 | Mojang version JSON |
| Fabric Loader | 0.20.1 | meta.fabricmc.net |
| Fabric API (26.3) | 0.168.0+26.3 | Modrinth / Fabric Maven |
| Fabric Loom | 1.19.7 release (template: `1.19-SNAPSHOT`) | maven.fabricmc.net |
| Gradle | example mod wrapper 9.8.2. Gradle current is 9.9.3. NeoForge MDK wrapper is 9.2.1 (26.1+ needs ≥9.1) | services.gradle.org, templates |
| NeoForge (26.3) / ModDevGradle / NeoGradle | 26.3.0.118 / 2.0.149 / 7.1.39 | maven.neoforged.net |
| Forge (26.3) | 66.1.9 | files.minecraftforge.net |
| Sodium (26.3, Fabric release) | mc26.3-0.9.3-fabric (0.9.4-beta.2 also exists) | Modrinth API |
| Mod Menu (26.3) | 21.0.2 | Modrinth API |
| Architectury API (26.3) | 22.1.7 | Modrinth API |
| Iris (26.3, optional later) | 1.11.7+26.3-fabric | Modrinth API |
| Minotaur / mc-publish | 2.10.0 / v3.3.2 | Gradle plugin portal / GitHub |
| JetBrains Runtime | 25.0.5 (jbr-release-25.0.5.1b508.47, Nov 28 2026) | GitHub |
| Temurin 25 (winget) | EclipseAdoptium.Temurin.25.JDK (25.0.5.102 as of late Nov 2026) | adoptium.net/installation |
