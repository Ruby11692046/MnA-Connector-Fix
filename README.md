# MnA Connector Fix

> **Note:** This mod was developed by Muse (AI) through vibe coding, directed and verified by a human. Expect rough edges; bug reports are welcome.

MnA Connector Fix is a companion fix mod that lets Mana and Artifice 3.1.11 (Minecraft 1.20.1) run on Minecraft 1.21.1 NeoForge through Legacy Connector 0.5.8. Magichem 0.5.2 is also supported.

## Requirements

- Minecraft 1.21.1 with NeoForge
- Legacy Connector 0.5.8 — download it from GitHub (https://github.com/KyleBeep/Legacy-Connector/releases), as 0.5.8 is not available on CurseForge
- Mana and Artifice 3.1.11 (1.20.1 jar)
- Magichem 0.5.2 (1.20.1 jar)
- Curios, GeckoLib, Pehkui and TerraBlender for 1.21.1 NeoForge (as required by Mana and Artifice / Magichem)

## Installation

1. Put Legacy Connector and MnA Connector Fix in your mods folder.
2. Put the 1.20.1 jars of Mana and Artifice and Magichem in mods/1.20.1/.
3. Put the 1.21.1 NeoForge builds of Curios, GeckoLib, Pehkui and TerraBlender in mods/.

## Before you launch (important)

- Use Legacy Connector 0.5.8, downloaded from GitHub (https://github.com/KyleBeep/Legacy-Connector/releases). Version 0.5.8 is not available on CurseForge, so do not use the older CurseForge build. Older versions (0.5.6 and earlier) are not supported and may disable Mana and Artifice or crash.
- If Mana and Artifice was disabled on a previous launch, delete .legacyconnector/quarantine.tsv before launching. Leaving it in place keeps Mana and Artifice disabled, so constructs and related blocks will be missing.
- If you updated Legacy Connector or this mod, deleting the .legacyconnector/cache folder as well is recommended.
- Back up your world before updating.

## What is fixed

Verified on a real client:

- The Eldrin altar multiblock ghost display no longer crashes when opened.
- The rune scribing table no longer crashes with a StackOverflow when drawing runes; its display and crafting work.
- Items placed on the rune anvil are displayed in the correct position; its display and crafting work.
- The summoned anvil and summoned stonecutter screens are registered and open correctly.
- The construct lectern, construct held-item display, construct diagnostics UI, and the wandering wizard trade UI work.

Also included are the accumulated fixes for progression, constructs, GUI screens, particles, rendering, and Magichem routers from earlier development builds.

## Known issues

- GUI and JEI hover behavior is not exhaustively verified; some screens may still have display issues.
- Dedicated server behavior is not fully verified.

## Reporting bugs

Please include your Minecraft / NeoForge / Legacy Connector / MnA Connector Fix versions, your mod list, and latest.log (plus the crash report if the game crashed). Reports that only say "it crashed" are hard to act on.

## Download

Get `mnafix-1.21.1-0.15.0.jar` from the [Releases](https://github.com/Ruby11692046/MnA-Connector-Fix/releases) page.
