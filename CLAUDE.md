# Psio Reborn

1.21.1 NeoForge port of phantamanta44's Psio (a Psi addon): Psi regen drains carried Psi cells. Mod id `psio`, package `io.github.shiroha23.psio`.

## Build and test
- JDK 21 (set JAVA_HOME). Dev NeoForge is `neo_version` in gradle.properties; mods.toml declares `[21.1.207,)`.
- Psi 1.21.1-110+ comes from maven.modrinth (BlameJared stops at 109). Check Psi APIs with `javap` on the jar, not GitHub master.
- Integrations are compileOnly + localRuntime (cursemaven/modrinth): Neo Vitae, Astral Sorcery, Embers Re-Ignited, Thaumaturge, Botania Revived, Curios, Jade, The One Probe, Mekanism (recipe only).
- `./gradlew build` — jar in build/libs.
- `./gradlew runGameTestServer` and `./gradlew runGameTestServer -PnoCompat` (Psi + Patchouli only). Both must pass.
- `./gradlew runVisualTest` — screenshots to run/screenshots/psio_*.png; look at them, including book pages.
- `bash scripts/mp-test.sh` — dedicated server + client; results in run-mp-client/psio_mp_results.txt.
- Test code lives only in `src/gametest`; the jar must contain only `src/main`.

## Code conventions
- Psi events: `PsiEvents.register(...)`, not the NeoForge bus. Spell pieces via SpellPieceType; piece groups are datapack data.
- Each generator is gated in `Psio` by ModList or class check. Botania Revived is detected by class `velrondevs.botania.api.BotaniaCapabilities` (official Botania shares the modid). New generators go through `PsiChargerBlockEntity` + `GeneratorRegistrar`.
- Balance in SERVER config `psio-server.toml`; content toggles in STARTUP config `psio-startup.toml`.
- Book entries: `assets/psi/patchouli_books/encyclopaedia_psionica`, en_us and zh_cn; generator pages use Patchouli `mod:` flags.
- zh_cn: Psi official terms (Psi能量, 启动式:xxx with ASCII colon, 施术者, 强度, 术式); no spaces between CJK and Latin.

## Releases
- Bump `mod_version`, write `docs/release-notes/v<ver>.md`, commit, push main, then `git tag -a v<ver>` and push the tag.
- release.yml checks tag == mod_version, builds, tests and publishes the GitHub Release. CI skips docs-only pushes.

## Working rules
- Ask before pushing, tagging or publishing, unless the user's current message says to.
- Before calling work done: check translations, visuals and book pages (runVisualTest), and verify CI artifacts, not just the green check.
- Don't state an unverified cause as fact.
- For compatibility issues with other mods, test with them temporarily; commit only the fix and a neutral test, no build options or docs for that mod.
- Propose a new session for each new, independent task.
- Keep README.md and README.zh-CN.md in sync.
