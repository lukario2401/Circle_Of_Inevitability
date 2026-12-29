# Black Emperor

Everybody keeps to the rules, and you are the only one who has read them. Code: `blasphemy_slate/beyonder_characteristics/black_emperor/`. Models: [MODELS.md](MODELS.md). It is not the [Duke Of Entropy](../DUKE_OF_ENTROPY.md), which is the old pathway of this name.

Play it: `/beyonder pathway @s "Black Emperor"`, `/beyonder sequence @s 7`. Sneak + G, H or J opens the wheel, the key alone repeats the pick. There are no cooldowns.

## Built

| What | Where |
|---|---|
| Disorder, 0 to 20, on anybody | `DisorderMeter` |
| Entropy, 0 to 100 | `EntropyMeter` |
| Misfires (17) and the loopholes they leave | `Misfires`, `Loopholes` |
| On guard: the same trick works on the same one again 10 seconds after it ended (players 15) | `OnGuard` |
| Key 1, Lawyer (9): Cross-Examine 30, Objection! 45, Precedent 45, After You 75, Reasonable Doubt 30 | `Lawyer`, `Timing`, `Turns` |
| Key 2, Barbarian (8): Head-On 50, Thrown Out 60, Break It Down 60, Contempt 70, Trial by Combat 90 | `Barbarian`, `Trial` |
| Key 3, Briber (7): Weaken 150, Charm 200, Arrogance 200, Connection 150, One Hand Washes the Other 250, Everyone Has a Price 300 | `Briber`, `Bribes`, `Wishes` |
| Passives of 9 to 7 | `BlackEmperorPassives` |

Not built yet: keys 4 to 7, the passives and Mythical Forms from Sequence 6 on, sounds of its own, hand-made mobs (Beyonder mobs get simple versions of its abilities by themselves), the `/beyonder` guide. The crown (the Black Emperor Uniqueness) lends the Duke Of Entropy until keys 4 to 7 exist: `item/artifacts/BlackEmperor.LENT`.

## The numbers

**Disorder.** A seed gives 1 every 3 seconds for 15 seconds, and a new seed only starts the time again. Whoever stands above you gets 15% less for each Sequence. It falls by 1 every 5 seconds after 10 seconds alone, a cleanse takes 5. At 20 a creature is destroyed, a player loses half of their health and a boss a quarter, and the meter stands at 10 again.

| Disorder | A misfire every | What can go wrong |
|---|---|---|
| 1 to 4 | 10 s | A blow, a shot or a cast comes to nothing or too late; a creature loses you or walks off; a player's walking keys turn, or their hotbar jumps |
| 5 to 9 | 6 s | It strikes itself or its neighbour, a shot goes wide, a weapon slips, a player casts another ability of the same wheel |
| 10 to 14 | 4 s | A creature's ability strikes its own side, healing goes to you or hurts, a teleport ends somewhere else |
| 15 to 19 | 2 s | All of it, and two can wait at once |

On top of that every single thing somebody does fails with a chance of 4% a point. Half of the timed misfires happen at once, the others wait for the next blow, shot or cast.

**Your own meter** gets 1 for every ability you use. Each point: 2% less damage taken and 2% lower costs (40% at most), 4% faster recovery (80%), and yours and theirs together add 1% damage each (40%). From 10 on sealed artifacts lose their bad side effects. You misfire as well, half as often from Sequence 6, a quarter from 4, never from 2.

**Loopholes** stay 15 seconds, 3 at most. Your next blow or ability uses one: 40% more damage, and armour counts half (from Sequence 6 not at all, and no shield helps). While sneaking it uses all of them.

**Entropy** rises by 1 a second from 10 Disorder on, by 2 from 15. From 25 gear wears five times as fast, from 50 healing does half and what they built falls apart, from 75 a quarter of their health is gone and their side catches Disorder, at 100 they are destroyed. A cleanse takes 20. Your own meter never becomes Entropy.

**Gifts** come from your other hand. Worth nothing 8 seconds, worth something (a loaf, an ingot, an emerald) 15, precious (a diamond) or exactly what they would like 30. Players a third, bosses half. Worth is `ItemWorth.perItem`: from 3 something, from 15 precious.

`blackEmperorScreenTricks = false` in the config turns off the turned keys, the jumping hotbar and the false health bar: on a server for everybody, on a client for yourself.

## Add your own

| To add | Do this |
|---|---|
| An ability | A method that returns `AbilityWheel.Result`, an `.entry(...)` with a `.description(...)` in `BlackEmperorPathway`, a drawing function in `tools/model_gen/black_emperor_icons.py` |
| A misfire | `Misfires.add("sneezes", "You sneeze.").from(5).on(On.BLOW).does(m -> ...)` |
| A stage of Entropy | `EntropyMeter.stage(60, (who, by, sl) -> ...)` |
| A bribe | One `new Kind(...)` in `Bribes.KINDS` and an icon with its id. It is in the wheel and in Everyone Has a Price by itself |
| A wish | `Wishes.add("a goat horn", stack -> stack.is(Items.GOAT_HORN), "othermod:troll")` |
| Something that gives Disorder | `DisorderMeter.seed(player, target)` or `DisorderMeter.add(player, target, 2)` |
| A trick that must not work twice in a row | `OnGuard.against(target, "my_trick")` before, `OnGuard.fooled(target, "my_trick", ticks)` after |

Tests: `./gradlew runGameTestServer -PonlyTests=black_emperor_pathway_*`.
