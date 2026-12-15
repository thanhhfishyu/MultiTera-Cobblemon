<p align="center">
  <img src="docs/icon.png" width="160" alt="MultiTera icon">
</p>

<h1 align="center">MultiTera</h1>

<p align="center">
  Terastallize more than one Pokémon per battle in Cobblemon.<br>
  Fabric · Minecraft 1.21.1 · Cobblemon 1.7+ · made for the Cobbleverse modpack
</p>

---

## What it does

Normally a trainer can Terastallize **one** Pokémon per battle. Once it's used, the Tera button is gone for the rest of the fight, no matter how many Tera Shards you farmed.

MultiTera lifts that limit:

- **Every Pokémon on your team can Terastallize**, each one once per battle (a Pokémon that is already Terastallized stays that way, as in the main games).
- **Double battles:** both of your active Pokémon can Terastallize in the same turn.
- **Configurable limit:** allow up to 6 (default), any other number, or no limit at all.
- **Tera Orb friendly:** with Mega Showdown, the first Terastallization of a battle drains the orb as usual; the extra ones are free by default, so the orb doesn't empty after a single fight.
- **Fair for NPCs:** by default only players get the extra Terastallizations. NPC trainers (Radical Cobblemon Trainers etc.) keep the one-per-battle rule.

Everything else is untouched: you still need a Tera Orb, Tera types still come from your Pokémon, Ogerpon and Terapagos still work the way Mega Showdown handles them, and a Pokémon holding a Mega Stone still can't Terastallize.

## Server-side

The battle rules live in the Showdown simulator that Cobblemon runs on the server, so **MultiTera only has to be installed on the server**. Players can join without it.

| Where it's installed | What you get |
|---|---|
| Server only | Multiple Terastallizations per battle, singles and doubles (in doubles, one per turn) |
| Server + client | Same as above, plus two Terastallizations in the **same turn** of a double battle |
| Singleplayer | Everything (the built-in server is on your PC) |
| Client only, server without the mod | Nothing changes; the client part stays off |

## Installation

1. Download the jar from the [Releases](../../releases) page, or build it (see below).
2. Drop it in the `mods` folder of the server (and optionally of each client).
3. Start the game once to create `config/multitera.json`.

Requires Fabric API and Cobblemon. Mega Showdown is optional, but it's what adds the Tera Orb and Tera Shards in Cobbleverse.

## Config

`config/multitera.json`

```json
{
  "enabled": true,
  "maxTerastallizationsPerBattle": 6,
  "allowSameTurn": true,
  "playersOnly": true,
  "extraTeraOrbCost": 0
}
```

| Option | Default | Description |
|---|---|---|
| `enabled` | `true` | Turn the mod off without removing it. |
| `maxTerastallizationsPerBattle` | `6` | How many times one side can Terastallize in a battle. `0` = no limit, `1` = vanilla behaviour. |
| `allowSameTurn` | `true` | Let both active Pokémon Terastallize in the same turn of a double battle. Needs the mod on the client to show the button. |
| `playersOnly` | `true` | When `true`, NPC trainers and wild Pokémon keep the normal one-per-battle limit. |
| `extraTeraOrbCost` | `0` | Tera Orb charge used by each Terastallization after the first one in a battle. Mega Showdown uses 10 out of 100 per Terastallization. Set it to `10` for full cost. |

If a player picks Terastallization when the limit is already reached, the move still goes through, just without Terastallizing, instead of the turn being rejected.

## Commands

Requires permission level 2 (operators).

- `/multitera` shows the current settings.
- `/multitera reload` reloads `config/multitera.json` and applies it to the next choices made in battle, without a restart.

## Compatibility

Built and tested on the versions used by Cobbleverse 1.8.1:

- **Cobblemon 1.8.4**
- **Mega Showdown 1.3.3**: its Tera Orb, Tera hat/crystal effects and end-of-battle revert already handle each Pokémon separately, so they work with several Terastallized Pokémon.
- **NPC trainers** (Radical Cobblemon Trainers and others) keep one Terastallization per battle unless `playersOnly` is `false`.

MultiTera doesn't replace or rewrite any Showdown file. When the server starts it wraps two functions of the battle simulator in memory, so it keeps working when Mega Showdown updates its own Showdown patch.

## Building

You need JDK 21.

```bash
./gradlew build
```

The jar ends up in `build/libs/`. Every push to GitHub also builds the jar through GitHub Actions; download it from the **Actions** tab → latest run → **Artifacts**.

## License

MIT © FishyuMC
