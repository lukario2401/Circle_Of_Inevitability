# Circle Of Inevitability

The [Vestments of the Inevitability](docs/armor/INEVITABILITY_ARMOR.md) add four pieces of custom 3D armor,
animated crimson tentacles that strike nearby hostiles, and late-game smithing upgrades. The Sun-pathway
[Vestments of the Unshadowed](docs/armor/UNSHADOWED_ARMOR.md) add a turning sun halo and three orbiting Spears of
Light that purify undead. The Fool-pathway [Vestments of the Gray Fog](docs/armor/GRAY_FOG_ARMOR.md) give each
piece its own power (Spirit Vision, a Paper Substitute, Acrobatics, no fall damage) and let the full set
vanish into the gray fog. The Death-pathway [Vestments of Death](docs/armor/DEATH_ARMOR.md) mark everything hostile
nearby and drag it underground, summon a Spirit Guide when worn whole, and make you pay for it: endless hunger,
sudden pains, a kill owed every few minutes, and a life that ebbs away. Every piece adds to both.

A Minecraft Forge mod by Luka (Lukario2401): a soul system (stage, tier, shards, Soul Essence, corruption)
and beyonder characteristics to take on: Wanderer, Error, Justiciar, Fool,
Duke Of Entropy, Death, Red Priest, Demoness, Hanged Man, Profane Presbyter, Moon, Twilight Giant, Darkness, Chained, Hermit,
Paragon, Condenser, Door and more (the full list is in [Sequences, Pathways, digestion](docs/SEQUENCES.md)). They come
with abilities on seven keys, melee combos and their own particles, slashes and 3D effects.

- Minecraft 26.2, Forge 65.1.0 or newer, Java 25
- Mod id: `circle_of_inevitability`
- Needed on both the client and the server
- Source and issues: https://github.com/lukario2401/Circle_Of_Inevitability

## Building

```
./gradlew build
```

The jar is written to `build/libs/circle_of_inevitability-<version>.jar`. Put it in the `mods` folder of a
Forge 65 client or server.

`./gradlew runClient` and `./gradlew runServer` start a development game in `run/`.

Pathway designs, gameplay guides and asset previews are indexed in [Pathway documentation](docs/pathways/README.md).

## Riding mounts

Craft a whistle to ride an amethyst-winged wyvern or a crested raptor. Recipes, controls and an example for adding another mount are in the [mount guide](docs/MOUNTS.md).

Abandoned ritual sites, secret gathering houses, wrecked pirate ships and the Catacombs of Trier spawn in the world. Commands, and how to add a room, a trade, a rumor or a whole new place, are in the [structure guide](docs/STRUCTURES.md).

## Ritual Table

Craft the table with an amethyst shard above a book, a copper ingot on either side, and polished deepslate below. Place it and right-click to pledge to God Almighty, Lord of the Mysteries, or The Anarchy.

With glass bottles in your offhand, hunt two adult mobs such as cows or spiders. Craft their blood vials with iron, amethyst, and copper to make a Sacrificial Knife. Use the knife for blood donations and altar hunts. Bottling a credited altar kill yields a Ritual Blood Vial you can offer for friendship. You can also offer items or experience, or complete the altar’s rotating assignment. Blessings start at 10 friendship. Build up the altar to reach the three heart sacrifices and the replenishable seventh rank. Open **Altar structure** for the next pattern and missing block positions, or **Blessings** for your deity’s rewards.

The [ritual table guide](docs/RITUAL_TABLE.md) covers costs, cooldowns, the revival miracle, the operator command, and adding deities with data packs.

## Playing

Ops set a player up with the `/soul` command, for example:

```
/soul setAspect @s "Wanderer"
/soul setstage @s 7
/soul settier @s 7
/soul setshards @s 100000
```

The seven abilities are on G, H, J, K, L, N and M (category "Circle Of Inevitability" in Controls > Key Binds);
sneak while pressing a key for the second cast. Soul Essence is shown above the hotbar.
B is the signature move of a forged spirit weapon in your hand (Sequence 5 ingots and stronger, awake), else the Monocle's gaze:
see [The Spirit Forge](docs/SPIRIT_FORGE.md).

Demoness now weaves flame, silk and plague into Despair, harvests it with backstabs, prepares mirror
ambushes and spends mirror charge on chosen catastrophes. See [Demoness mechanics](docs/pathways/DEMONESS.md)
for timings, combos and the focused server tests.

Summon the animated Sequence 2 Star Dragon boss with `/stardragon summon ~ ~ ~8`, or the hard Sequence 0
Condenser with `/stardragon summon_condenser ~ ~ ~8`. Their attacks, chains, windups, cooldowns, forms and
manual controls are documented in [Star Dragon bosses](docs/pathways/condenser/CONDENSER_BOSS.md).

Custom sword swings can be tuned live with `/swinganim`: repeat or hold a preview, edit keyframe numbers,
timing, easing and global placement, then save local overrides or export Java. See
[Live sword swing tuning](docs/SWING_TUNING.md) for commands and a walkthrough.

The **Sealed Artifacts** creative tab contains the Sun Brooch: right-click for purification, but manage
the heat it builds while carried. Obtain it with `/give @s circle_of_inevitability:sun_brooch`.
Powers, drawbacks and the extension guide live in [Sealed artifacts](docs/SEALED_ARTIFACTS.md).

Any player can type `/damagefx` to turn damage numbers on or off for themself: the damage they deal is shown
in red above the target's head (`docs/DAMAGE_FX.md`).

Any player can manage personal allies with `/friend add kilangos`, `/friend add <mob-uuid>`,
`/friend remove <name-or-uuid>` and `/friend list` (or just `/friend`). Look at a mob within 32 blocks
and press Tab after `/friend add ` to fill its UUID; blocks obstruct this completion. Player names
also autocomplete. Names resolve to UUIDs, so a name change does not break friendship. Offline names
use the server's profile resolver; an explicit mob UUID also works while its chunk is unloaded.
Removal completes saved player names and UUIDs, including offline friends.

Friends are personal and one-way: your friend-aware powers spare them and can include them in support
effects; your marionettes also avoid targeting or hurting them. They must add you separately for their
powers to do the same. Friendship does not tame mobs or prevent their attacks. It extends existing team,
pet and marionette protections; removing a friend does not remove those other protections. Deliberately
targeted powers that already allow affecting allies still do so. The list survives death, reconnects and
server restarts. Run `./gradlew runGameTestServer -PfriendTests` for the friendship regressions.

Ops can use `/targethealth` to toggle Paragon's target health display for themself on any pathway,
or `/targethealth on` and `/targethealth off` to set it explicitly (permission level 2 required).
Look at an enemy within 24 blocks to see its name and current/maximum health beside the hotbar;
the display updates every five ticks and disappears when you look away or a block obstructs the view.
It uses the same targeting rules as Appraiser's Eye, excluding allies and targets concealed from abilities.
The preference survives death, reconnects and server restarts; command-granted access requires OP permission
while viewing. Turning it off leaves Paragon's natural Appraiser's Eye passive active.

This is a port of the author's 1.21 mod; `MIGRATION_NOTES.md` records how it was ported and what is
still to check.

The [White Tower asset collection](docs/pathways/white_tower/WHITE_TOWER_ASSETS.md) supplies models, textures,
icons, particles and sound cues for the White Tower pathway design. The
[complete White Tower abilities and fully studied replication](docs/pathways/white_tower/WHITE_TOWER.md) use all seven keys.

The [Sun asset collection](docs/pathways/sun/SUN_ASSETS.md) supplies icons, models, animated
Sunbird forms, particles and registered sound cues for the Sun pathway design, with generators and previews.

The [Visionary / Spectator pathway design](docs/pathways/visionary/VISIONARY.md) covers all ten sequences and 26 abilities.
Its [asset collection](docs/pathways/visionary/VISIONARY_ASSETS.md) includes icons, animated Mind Dragons, dream and authorship
models, particles, sound cues and previews. All 26 abilities are playable, with Insight, hypnosis, dream fields, Mind Dragon form and authored outcomes.
Run the dedicated server checks with `./gradlew runGameTestServer -PvisionaryTests`.

The [Mother asset collection](docs/pathways/mother/MOTHER_ASSETS.md) covers all 39 abilities in the
[Mother pathway design](docs/pathways/mother/MOTHER.md), with staged Growths, animated constructs and forms,
icons, particles and 59 original sound cues. Operators can inspect the presentation with `/motherfx`.
[All 39 Mother abilities are playable](docs/pathways/mother/MOTHER_GAMEPLAY.md), including mutations, spirits, rebirth, realms and Mother authorities. The [extension guide](docs/pathways/mother/MOTHER_EXTENSION_GUIDE.md) explains the reusable spell-kit APIs and how to add future abilities.

The [Abyss asset collection](docs/pathways/abyss/ABYSS_ASSETS.md) covers all 35 abilities in the supplied Abyss pathway design with icons, animated forms, models, particles and 59 original sound cues. All **35 abilities are playable**, with passive progression, Depravity Seeds, Offerings, summons and four combat wheels; see the [controls and gameplay guide](docs/pathways/abyss/ABYSS_GAMEPLAY.md). Operators can inspect all presentation assets with `/abyssfx`.

Abilities can open a **detached camera** for player-controlled flight, fixed-point clairvoyance, orbiting an entity, or a scripted shot. An ability can move and aim a scripted camera every tick or send it to a new pose over a chosen duration.
Operators can try `/coicamera start circle_of_inevitability:spirit_scouting` and press Backspace to return.
The [camera guide](docs/DETACHED_CAMERA.md) covers one-call ability integration, block tags and datapack presets.
