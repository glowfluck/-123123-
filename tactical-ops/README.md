# Tactical Ops

Original Fabric mod for Minecraft 1.20.1 with team rounds, an economy, projectile weapons and armor. It is inspired by tactical shooters but does not use Counter-Strike code, assets, names or branding.

## Install

1. Install Minecraft 1.20.1 with Fabric Loader 0.15+ and Fabric API 0.92+ for 1.20.1.
2. Download `dist/tactical-ops-1.0.0.jar` from this repository.
3. Put both the Fabric API JAR and `tactical-ops-1.0.0.jar` into the `.minecraft/mods` folder of your launcher.
4. Start the Fabric 1.20.1 profile. Both client and server need the mod if you play online.

## Play

- `/tactical join alpha` or `/tactical join bravo` — choose a team.
- `/tactical buy rifle|smg|pistol|vest|helmet` — buy equipment with in-game money.
- `/tactical start` — start a round. Requires operator permission on a server; works without ops in singleplayer.
- `/tactical stop` — stop the current round.
- `/tactical practice` — solo test loadout with every weapon, armor and 10000 $; available between rounds.
- `/tactical status` — check team, money, score and round state.
- `/tactical leave` — leave tactical mode.
- `/tactical help` — show in-game help.

Each player starts with 800 $, a knife and a pistol. A round has a 5 second buying freeze and a 3 minute limit. Eliminating the other team or having more players alive at time-out wins the round. The next round starts automatically after 5 seconds. Kills award 300 $, winners receive 3000 $ and losers receive 1900 $.

Friendly fire is disabled during rounds. Guns use right-click and have separate damage, speed and cooldown values. Armor uses the vanilla iron armor appearance.

## Build

Requirements: JDK 17 and network access for Gradle dependencies.

```bash
cd tactical-ops
./gradlew build
```

The mod JAR is written to `tactical-ops/build/libs/`. A ready-to-install copy is included at `dist/tactical-ops-1.0.0.jar`.
