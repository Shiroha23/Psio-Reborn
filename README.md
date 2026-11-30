# Psio Reborn

A Minecraft **1.21.1 NeoForge** port of [Psio](https://www.curseforge.com/minecraft/mc-mods/psio) by phantamanta44, an add-on for Vazkii's [Psi](https://github.com/VazkiiMods/Psi).

**Requires:** NeoForge 21.1.207+ and Psi **1.21.1-110** or newer (Psi 1.21.1-110 changed its APIs; older Psi versions are not supported).

> "Nerfs Vazkii's Psi into the ground."

PSI no longer regenerates by itself. Every point of PSI regeneration, including recharging a CAD's battery, is paid for with charge drawn from **PSI cells** carried in your inventory (or in Curios charm slots). Rechargeable cells are used before single-use stimulators.

## Features

| Content | Description |
|---|---|
| PSI Cell (4 tiers) | Rechargeable cells: 80k / 240k / 720k / 2.56M PSI. Upgrading a cell keeps its stored charge. |
| PSI Stimulator | Single-use cell (25k PSI). Destroyed when empty. |
| Star of PSI | Creative-only infinite cell. |
| Psi Glass | Crafting material, with connected textures. |
| Flux Resonator | Turns Forge Energy into PSI (32 FE = 1 PSI) and charges the cell in its slot. Its GUI shows the spinning spell circle of the original. |
| Trick: Draw Energy | Spell piece. Pulls PSI out of a PSI-storing block and sends it to the caster as a homing flare. |
| XP conversion | 75% of XP from picked-up orbs is turned into PSI while your PSI bar is not full (other XP sources are left alone). |
| Unlock on join | All Psi spell piece groups are unlocked when a player joins (configurable). |

Silver recipes fall back to iron when no mod provides silver ingots. If Mekanism is installed, the Flux Resonator uses a Mekanism recipe.

### Integrations

- **Curios** (optional): cells can go in the `charm` slot and still power regeneration.
- **Jade** / **The One Probe** (optional): show the PSI buffer of Psio machines.
- **Patchouli**: a "Psio" category is added to Psi's Encyclopaedia Psionica (English and Simplified Chinese).
- **JEI**: recipes show up automatically.

### Magic-mod generators

Each one appears only when its mod is installed:

| Generator | Mod | Source | Default rate | How it is fed |
|---|---|---|---|---|
| Sanguine Psiogenesis Device | [Neo Vitae](https://www.curseforge.com/minecraft/mc-mods/neovitae) | Essentia Vitae | 1 EV = 10 PSI | Pipes/buckets, or a bound Orb of Vitae in its orb slot |
| Cold Light Projector | [Astral Sorcery](https://www.curseforge.com/minecraft/mc-mods/astral-sorcery) | Liquid starlight | 1 mB = 5 PSI | Pipes/buckets, or nearby chalices (crafted on the starlight altar) |
| Psionic Induction Cage | [Embers Re-Ignited](https://www.curseforge.com/minecraft/mc-mods/embers-re-ignited) | Ember | 16 ember = 25 PSI | Ember Emitter |
| Potentia Inverter | [Thaumaturge](https://www.curseforge.com/minecraft/mc-mods/thaumaturge) | Potentia essentia | 1 essentia = 200 PSI | Essentia tubes, or a jar directly beneath it (crafted on the arcane workbench) |
| Psionic Lensing Pedestal | [Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived) | Mana | 3 mana = 5 PSI | Mana bursts from a Mana Spreader |

Pipes and hoppers can insert cells into any generator, but only take out cells that are full. The Cold Light Projector, the Psionic Induction Cage and the Psionic Lensing Pedestal hold their cell on top and show it floating above a spinning spell circle; the other two use a GUI. Psio only talks to these mods through their APIs at runtime and ships none of their code.

All six generators of the original mod are ported. The Psionic Lensing Pedestal needs Botania Revived, the community 1.21.1 port of Botania, which itself requires NeoForge 21.1.240+. Official Botania builds share the mod id `botania` but not the code, so with them the pedestal stays disabled. `PsiChargerBlockEntity` and `GeneratorRegistrar` make a new generator a single small class.

## Configuration

- `saves/<world>/serverconfig/psio-server.toml` (synced to clients, no restart needed): cell capacities, stimulator capacity, XP conversion, Draw Energy cost/potency factors, each generator's conversion ratio/buffer/rate, whether CAD batteries cost cells to recharge, whether creative players regenerate freely, and unlock-on-join (no effect with Psi 1.21.1-109, which already unlocks every piece).
- `config/psio-startup.toml` (restart needed, must match between server and clients): turn Trick: Draw Energy or any generator off entirely.

## Building

Requires JDK 21.

```
./gradlew build                          # jar in build/libs
./gradlew runClient                      # dev client with every integration loaded
./gradlew runGameTestServer              # headless automated tests (src/gametest)
./gradlew runGameTestServer -PnoCompat   # same, with only Psi + Patchouli (no integration mods)
bash scripts/mp-test.sh                  # multiplayer test: dedicated server + a client that joins it
./gradlew runVisualTest                  # screenshots every machine, GUI and book page to run/screenshots/psio_*.png
                                         # (needs a world at run/saves/psio_visual_test; it is modified)
```

The multiplayer test checks, over a real connection, that PSI regeneration, cell charge, the server config, an in-world charger and a Draw Energy flare all reach the client correctly; results go to `run-mp-client/psio_mp_results.txt`. Its script writes `eula.txt` for the test server, which means accepting the [Minecraft EULA](https://aka.ms/MinecraftEULA).

Tests live in their own source set, `src/gametest` (GameTests, their structures and the visual-test harness). Dev runs load it; the released jar only contains `src/main`.

## CI and releases

- `.github/workflows/ci.yml` runs on every push to `main` and on pull requests. It builds the mod, runs the GameTests with and without the integration mods, and checks that no test code ended up in the jar. A second job runs the multiplayer test and the visual test under a virtual display, then uploads the results and screenshots as artifacts.
- `.github/workflows/release.yml` runs when a tag `vX.Y.Z` is pushed. The tag must match `mod_version` in `gradle.properties`. It builds and tests the mod, then publishes a GitHub release with the jar, using `docs/release-notes/<tag>.md` as the notes when that file exists.

To release: bump `mod_version`, write `docs/release-notes/vX.Y.Z.md`, commit, then `git tag -a vX.Y.Z -m "Psio Reborn X.Y.Z"` and `git push origin vX.Y.Z`.

## License

The original Psio is © 2019 E. Geng under an MIT-style license with the extra clause "The Software shall be used for Good, not Evil" (see `LICENSE.md`). Textures, the sound and the block models are taken from the original mod under that license. This port is distributed under the same terms.
