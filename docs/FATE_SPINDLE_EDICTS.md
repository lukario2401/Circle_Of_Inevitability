# The Fate Spindle: the Edicts

Part 5 of The Fate Spindle, and the heart of the open eye. You write a sentence, **who + when + then**, and for a minute it is law round you.
"Whoever of my enemies jumps shall be struck by lightning." The numbers are in `SpindleTuning`, section "Part 5"; the code is in
`item/artifacts/uniqueness/fate_spindle/`.

| | |
| --- | --- |
| Reach | **48 blocks** round you, and it goes where you go |
| Lasts | **60 s** |
| At once | **3**. The same words again take the old one's place and begin a new minute |
| Between two | **20 s**. A sentence that is refused costs nothing and starts no wait |
| Costs | **8** Fate Debt (unsealed it counts twice, dormant half) |
| Needs | the spindle on you with its eye open, and nothing that keeps you from your powers |

In your hand the laws have their full strength. In your bag they go on at half. For a Beyonder of the Eternal Edict Pathway they are half again as strong.

## Who

| | Whom it binds |
| --- | --- |
| **My enemies** | monsters, whatever hunts you, players not on your side |
| **Everyone** | all of these, your friends, creatures that are nobody's enemy but can fight (a wolf, a golem), **and you**. A third stronger |
| **My friends** | your friends, your servants and theirs. Not you |
| **Me** | you alone. Only a blessing can be laid on yourself |

Cattle, villagers, armour stands, spectators and players in creative are never bound, nor is anybody who is out of the world or in a shelter from fields.

**Only who has heard it is bound.** That is whoever is within 16 blocks of you, sees you, or is hunting somebody already. Who comes later hears it
then. What was heard stays heard, wall or no wall, for as long as that law stands. A player reads its words once over the hotbar.

## When

| | What counts |
| --- | --- |
| **heals** | by food, a potion, a power, a friend. A body that mends by itself does not count |
| **uses a power** | an ability of any Pathway or Uniqueness; a creature's fireball, spell or fuse |
| **jumps** | a jump or a leap. To be thrown is none |
| **strikes** | a blow, shot or power that lands on anybody, once for each use |
| **draws a bow** | a bow, crossbow or trident, as it is raised |
| **stands still** | three seconds on one spot, and every three seconds after |
| **runs** | a sprint, or a creature's run, once as it begins |
| **eats or drinks** | once it is swallowed |
| **raises a shield** | once each time it goes up, however much it stops |

What was begun before the law was heard does not count. One creature breaks one law at most once in **2 s**, a boss once in **4 s**; each law counts for itself.
The law answers at the end of the same tick.

## Then

| | At full strength |
| --- | --- |
| **be wounded** | 6 damage and 6% of its max health (14 at most) |
| **be thrown back** | away from you. What can't be moved takes 8 damage instead |
| **fall silent** | what it had begun breaks off, and 6 s without powers. A creature without a Pathway can't attack at all |
| **be slowed** | Slowness III for 8 s |
| **be healed** | 6 health, once in 2 s however many laws say so. *A blessing* |
| **give up a thread of their fate** | you hold one more of it. If it is you, you lose one |
| **meet with ill luck** | 2 levels of Misfortune for 30 s (6 at most) and 12 Hex (100 at most) |
| **meet with good luck** | 1 Fortune (6 at most) and 8 Luck (100 at most). *A blessing* |
| **be struck by lightning** | half a second later, wherever it is then: 14 damage, and it burns for 3 s |
| **not do it again** | it can't, however it tries, for 10 s |

- Holds last half as long on a boss and 70% on a player. Harm does **half** to a boss. A boss that a law has just silenced or kept from something breaks loose: no law
  holds it again until 12 s after that one did.
- One of a stronger Sequence resists: 15% less for each Sequence between you, down to half. One of a weaker Sequence feels up to 30% more.
- A friend, a servant and a creature that is nobody's enemy are hurt by the law, not by you: nobody turns on anybody for it. Your own side takes half, never
  burns, and never dies of it.
- **Two laws never feed each other**, yours or anybody's: what a law does to someone is nobody's deed, now or later, and for half a second after it they still reel.

## The third time

Whoever breaks the same law **three times** is answered, and then the **Judge's blade** comes down on them: 60 damage past armour, and what is left below a tenth
of its health ends. A boss loses 12% of its health at most, and for one boss she comes once in 20 s, however many laws it breaks. After that the count starts over.

She does not come for a friend, a servant or a creature that is nobody's enemy. For them the law itself strikes twice as hard that time.

Blessings are kept, not broken: nobody is ever punished for one.

## The law binds its writer

An Edict for everyone holds for you too. If you break it you get its answer (half the harm) and lose **15% of your health** besides, never the last of it. The
**third time the law comes undone**. A blessing costs you nothing. To speak a law is no deed under that law, but it is a power used: another law of yours about powers
will hear of it. Who is spared the spindle's prices (creative, for one) is not bound by their own harm.

## What ends it

Its minute, your word, the same words again, your own third breach, whatever ends the fields of others (what only wears them out takes time off a law too), the closed
eye, the spindle put away, death, logout, another world. A death that something saved you from ends nothing, but while Eternal Life has you out of the world your laws answer
nothing (their minute goes on) and you can speak none. Nothing is saved with the world.

## For whoever builds on it

```java
String why = Edicts.write(player, new Edict(Edict.Who.ENEMIES, "jumps", "lightning"));    // null: it is law now
Edicts.refusal(player, edict)                    // the same answer without writing it
Edicts.whyNot(edict)   Edicts.sentence(edict)    // client too: can there be such a law, and its words
Edicts.standing(player)                          // id, slot, edict, words, ticks left, breaches; oldest first
Edicts.strikeOut(player, id)   Edicts.close(player)   Edicts.cooldownLeft(player)
Edicts.onWritten(...)   Edicts.onBroken((writer, edict, breaker, times) -> ...)   Edicts.onKept(...)   Edicts.onEnded((writer, law, why) -> ...)
```

**A new When** is one line in `EdictWhens`, or once anywhere: id, "whoever ...", "when I ...", tooltip, icon under `textures/gui/`. Its id is the deed that breaks it
(`combat/Deeds`). A deed of your own has to be told, and `DeedBans` has to know how somebody is kept from it, for "not again":

```java
Edicts.addWhen(new Edicts.When("prays", "prays", "pray", "At any altar.", "my_pathway/when_prays"));
Deeds.tell(player, "prays", null);                           // from your own event
DeedBans.add("prays", (who, ticks) -> true);                 // and ask DeedBans.forbids(player, "prays") at the altar
Edicts.broken(writer, lawId, breaker, null);                 // or without any deed: this one just broke that law
```

**A new Then** is one line in `EdictThens`: id, what follows "shall" (`{their}`: "their" or "my"; `{do}`: the When once more; `{seconds}`: how long a ban lasts), tooltip,
icon, whether it is harm, whether one can write it for oneself, and what happens:

```java
Edicts.addThen(new Edicts.Then("burn", "burn", "Fire for 5 seconds.", "my_pathway/then_burn", true, false, b -> {
    b.who.igniteForSeconds(5 * b.strength);
    return true;                                             // false: it could not take hold (a breach is one all the same)
}));
```

- `b.harm(amount)` knows friend from foe and boss; `b.length(ticks)` is the length of a hold on this one. `b.strength` has the spindle's power, everyone's third and the
  Sequence gap in it. `b.writer`, `b.who`, `b.other`, `b.side`, `b.times`.
- It runs inside `Deeds.quietly`, and so does whatever it leaves to `Later`. Check there that `b.who` and `b.writer` are still here (`Spells.casterStillHere`).
- Whom a law binds, who has heard it, what counts and how it ends: `EdictRules`. **The look** is `FateSpindleFx`: `edictSpoken`, `edictStruck`, `edictBlesses`, `edictPunishes`,
  `edictBindsWriter`, `edictEnds`.
- **Cost**: one look round for each writer twice a second, however many laws, with 12 lines of sight at most; 16 answers a tick for each writer, the rest wait for the next.
- **Tests**: `FateSpindleEdictsGameTests`, run with `-PonlyTests=fate_spindle_edict_*`, and `-PonlyTests=deeds_*` for what counts as a deed. They share one world: write a law
  in `small(...)` there, or it reaches into the tests beside it. `EdictRules.settle(player)` is the end of a tick now, `EdictRules.rest(player, ticks)` lets time go by.

| Number (`SpindleTuning`) | Default | |
| --- | --- | --- |
| `EDICT_RANGE`, `EDICT_HEARD` | 48, 16 | How far it reaches, and how near everybody hears it (blocks) |
| `EDICT_LASTS`, `EDICT_MOST`, `EDICT_WAIT` | 1200, 3, 400 | How long, how many, and how long between two (ticks) |
| `DEBT_LAW` (section "Part 10") | 8 | What it adds to Fate Debt |
| `EDICT_PAUSE`, `EDICT_PAUSE_BOSS` | 40, 80 | Ticks between two breaches of one law by one creature |
| `EDICT_REELS` | 10 | Ticks after an answer in which nothing they do is a deed |
| `EDICT_BREACHES`, `EDICT_THIRD` | 3, 2 | The time that brings the Judge, and how much harder it is for whom she does not come |
| `EDICT_OWN_PRICE`, `EDICT_OWN_SHARE` | 0.15, 0.5 | Your own breach, of max health; and what of a law's harm your side takes |
| `EDICT_EVERYONE`, `EDICT_BOSS` | 1.33, 0.5 | A law for everyone, and harm to a boss |
| `EDICT_GAP_LEAST`, `EDICT_GAP_MOST` | 0.5, 1.3 | What the Sequence gap can make of it |
| `EDICT_HURT`, `EDICT_HURT_SHARE`, `EDICT_HURT_MOST` | 6, 0.06, 14 | Damage, share of max health, and the most of that share |
| `EDICT_THROW`, `EDICT_THROW_UP`, `EDICT_THROW_INSTEAD` | 1.4, 0.45, 8 | Blocks a tick away and up, and damage instead |
| `EDICT_SILENCE_TICKS`, `EDICT_SLOW_TICKS`, `EDICT_SLOW`, `EDICT_BAN_TICKS` | 120, 160, 2, 200 | |
| `EDICT_HOLDS_BOSS_EVERY` | 240 | Ticks before a boss that a law held can be held by one again |
| `EDICT_HEAL`, `EDICT_HEAL_EVERY`, `EDICT_THREADS` | 6, 40, 1 | Health, and ticks between two healings of one creature by laws |
| `EDICT_MISFORTUNE`, `EDICT_MISFORTUNE_TICKS`, `EDICT_MISFORTUNE_MOST`, `EDICT_HEX`, `EDICT_HEX_MOST` | 2, 600, 6, 12, 100 | |
| `EDICT_FORTUNE`, `EDICT_FORTUNE_MOST`, `EDICT_LUCK`, `EDICT_LUCK_MOST` | 1, 6, 8, 100 | |
| `EDICT_BOLT`, `EDICT_BOLT_TICKS`, `EDICT_BOLT_BURNS` | 14, 10, 3 | Damage, ticks until it strikes, seconds of fire |
| `EDICT_BEAT`, `EDICT_LOOKS`, `EDICT_ANSWERS`, `EDICT_WAITING` | 10, 12, 16, 160 | What a writer's laws may cost the server (see above) |

The tooltips in `EdictThens` say lengths and hearts in words: change them with the numbers.
