# Everlasting

The Everlasting pathway of the Inextinguishable Ravings (Lord of the Mysteries), named after its Sequence 0: Initiator 9,
Commentator 8, Orator 7, Singer 6, Secret Transmitter 5, Philosopher 4, Messenger of God 3, Great Old One Attendant 2,
Voice of the Heart 1, Everlasting 0. It is the pathway of the voice: it wins by getting into heads.

This page has two halves: how it is built (for whoever changes it), then every rule and number. In the game, `/beyonder` shows
the same abilities as a guide.

## Where things are

Package `blasphemy_slate/beyonder_characteristics/everlasting`. Every key is a wheel (sneak + key chooses, the key alone fires the
last pick), nothing has a cooldown. The wheels, their entries and their hover texts are all in `Everlasting`.

| Key | Wheel | From | Class |
| --- | --- | --- | --- |
| 1 | Initiation (a list) | 9 | `EverlastingLadder` (Midoro's Worship; the screen is `client/everlasting/LadderScreen`), `EverlastingWords` |
| 2 | Commentary | 8 | `EverlastingCommentary` |
| 3 | Oratory | 7 | `EverlastingOratory` |
| 4 | Song (a list) | 6 | `EverlastingSongs` (singing), `EverlastingMelodies` (what each melody does), `Sung` (what a melody is written with) |
| 5 | Secrets (a list) | 5 | `EverlastingSecrets` (planting, waking), `LivingSecrets` (what each Secret does) |
| 6 | Philosophy (a list) | 4 | `EverlastingQuestion` and `Questions`, `EverlastingPhilosophy`, `EverlastingForms` (Mythical Form) |
| 7 | The Voice (a list) | 3 | `EverlastingLetters` with `GreatOldOnes`, `EverlastingVoice`, `EverlastingBodies`, `EverlastingCreeds`, `EverlastingRaving` |

- **The gates:** `Heaven` (what a gate is: one chain each), `Gates` (which stand open for whom, saved), `EverlastingInsights` (the passive
  of each gate).
- **Resonance** is the helper `status/Resonance`. `EverlastingGaze` shows it and sets the Pathway's rules for it and for the voice.
- **The Ravings:** `EverlastingRavings`. `EverlastingRaving` (without s) is the last ability of key 7.
- **Passives:** `EverlastingPassives`.
- **Strength:** `Everlasting.might(caster, target, sequence)` is the one number everything done to a mind is multiplied by.
  `Everlasting.hold(caster, target, ticks)` is how long a hold lasts, `Everlasting.resound(caster, target, amount)` gives Resonance.
- **Events** arrive in `EverlastingPart`: a class that implements it and stands in `Everlasting.PARTS` hears every moment it asks for.
- **Mobs:** `EverlastingMobs` (keys 1 to 4), `EverlastingHigherMobs` (keys 5 to 7).
- **Looks:** `EverlastingFx` and `EverlastingFxSongs` (gates, Ravings, keys 1 to 4), `EverlastingFxHigher` (keys 5 and 6 and the forms; the work is in
  `EverlastingFxSecrets`, `EverlastingFxDoctrines`, `EverlastingFxForms`), `EverlastingFxHighest` (key 7 and Sequence 0). See [Look and sound](#look-and-sound).
- **Helpers made for it**, for any pathway ([SPELL_KIT.md](../../SPELL_KIT.md)): [`Voice`](../../SPELL_KIT.md#voice-who-hears-it),
  [`SpokenWords`](../../SPELL_KIT.md#spokenwords-words-over-a-mouth), [`Song`](../../SPELL_KIT.md#song-bars-that-go-round),
  [`Resonance`](../../SPELL_KIT.md#resonance), [`Implanted`](../../SPELL_KIT.md#implanted-something-alive-inside),
  [`Intentions`](../../SPELL_KIT.md#intentions), [`Remarks`](../../SPELL_KIT.md#remarks),
  [`HalfWay`](../../SPELL_KIT.md#halfway-what-comes-never-arrives), [`PlainField`](../../SPELL_KIT.md#plainfield-ground-where-only-matter-counts),
  [`Riddle`](../../SPELL_KIT.md#riddle-a-question-that-wants-an-answer), [`Phantoms`](../../SPELL_KIT.md#phantoms-enemies-that-are-not-there),
  [`Disbelief`](../../SPELL_KIT.md#disbelief-it-was-never-there), [`Owed`](../../SPELL_KIT.md#owed-a-calm-that-has-its-price),
  [`Statue`](../../SPELL_KIT.md#statue-standing-as-it-stood), [`Lingering`](../../SPELL_KIT.md#lingering-a-death-that-takes-a-while),
  [`Creed`](../../SPELL_KIT.md#creed-what-everybody-takes-for-true)
  and the wheel's `.needs(...)` ([AbilityWheel](../../SPELL_KIT.md#abilitywheel-many-spells-on-one-key)).
- **The guide** `/beyonder` shows: `EverlastingGuide`. Hover texts, numbers and icons come from the wheels and the constants, so most of it changes by itself.
- **Tests:** `./gradlew runGameTestServer -PeverlastingTests` runs all of them, `-PonlyTests=everlasting_sounds` only those whose name fits.
  They are in `Everlasting*GameTests`. To look at an effect without casting it: `/everlastingfx`, `/everlastingfxhigher` and `/everlastingfxhighest`
  ([Look and sound](#look-and-sound)).

## Adding to it

Nearly everything here is a table, and a new thing is one more line or one more block in it. Each example below can be copied as it is.

| New | Where |
| --- | --- |
| [A gate](#a-new-gate) | One chain in `Heaven`, then its four gifts |
| [A Word](#a-new-gate) | One `WORDS.put(...)` in `EverlastingWords` |
| [A melody](#a-new-melody) | One block in `EverlastingMelodies` |
| [A Secret](#a-new-secret) | One block in `LivingSecrets` |
| [A remark](#a-new-remark) | One line, in any class |
| [A question](#a-new-question) | One line in `Questions.ALL` |
| [A Great Old One](#a-new-great-old-one) | One block in `GreatOldOnes` and a picture |
| [A creed](#a-new-creed) | One chain in `EverlastingCreeds` and a picture |
| [A speech](#a-new-speech) | One line in `EverlastingOratory.SPEECHES` |
| [A wheel entry](#a-new-wheel-entry) | Its cast in the key's class, an `.entry(...)` in `Everlasting`, an icon, its numbers in `EverlastingGuide` |

### A new gate

One chain in `Heaven`. Its place in the file is its rung on the ladder: put it before `FORMLESS`.

```java
public static final Heaven GLASS = gate("glass", "Gate of Glass", "Neptune", 0x8FE3D0)
        .insight("Shots at you do 10% less.")
        .word("Brittle Word").melody("Barcarole").secret("The Mirror")
        .vision("A sea that nobody has touched yet.", "It holds its breath as you lean over it.");
```

`.from(3)` after `gate(...)` makes it one for a later Sequence. The gate then stands on the ladder, and its Word, melody and Secret stand in
keys 1, 4 and 5 by themselves, closed until it is opened. Now give the four gifts something to do:

| Gift | Where | How |
| --- | --- | --- |
| Insight | `EverlastingInsights` | Ask `Gates.hasInsight(one, Heaven.GLASS)` where it matters: `keep` for what is there all the time, `hurt` for blows |
| Word | `EverlastingWords`, in `WORDS` | One line, see below |
| Melody | `EverlastingMelodies` | [One block](#a-new-melody) |
| Secret | `LivingSecrets` | [One block](#a-new-secret) |

```java
WORDS.put(Heaven.GLASS, new Word(WORD_COST, List.of("Crack.", "Careful, it is thin."),
        "The enemy you look at takes 3 damage and 20% more from everything for 4 seconds.", EverlastingWords::brittle));

/** Null when it went off, else why not (nothing is paid then). */
private static @Nullable String brittle(LivingEntity caster, ServerLevel sl, Heaven heaven) {
    LivingEntity target = meant(caster, sl);                        // the enemy they look at
    String why = unheard(caster, target);
    if (why != null) return why;
    aloud(Voice.nearestMouth(caster, target), heaven);              // the words over the mouth that is nearest
    Spells.strike(caster, target, damage(caster, target, 3));
    Vulnerable.add(target, 0.2f, 0.2f, 80);
    heard(caster, target, heaven, RESONANCE);                       // 10 Resonance, and it wakes its Secret
    return null;
}
```

Then the pictures `gate_glass`, `gate_glass_open` and `vision_glass` (`pictures.py`), the icons `word_glass`, `song_glass` and `secret_glass`
(`icons.py`) and the sounds `word_glass`, `song_glass_1` to `song_glass_5` and `wakes_glass` (`sounds.py`), all in `tools/model_gen/everlasting`.
Without them it works, with the look of the Formless Door and in silence. Give the ladder room for it too: how many gates can stand open at each
Sequence is `ROOM` in `Gates` (7 from Sequence 4, so an eighth gate would need an 8 there).

### A new melody

One block in `EverlastingMelodies`. A bar is two seconds, five bars are a round, the fifth is the climax. The numbers are before `might` and
the swell: `song` puts those on by itself.

```java
melody(Heaven.GLASS).describes("Every bar: 2 damage, and it is slowed. The climax: 12 damage.")
        .verse("Row, row,", "nobody rows.", "The water is thin", "and it looks at you.", "Do not lean out.")
        .resonance(6)
        .bar(song -> song.enemies(one -> {
            song.hurt(one, 2);
            Spells.keepEffect(one, MobEffects.SLOWNESS, 1, 60);
        }))
        .climax(song -> song.enemies(one -> song.hurt(one, 12)));
```

| `song.` | |
| --- | --- |
| `enemies(one -> ...)`, `friends(one -> ...)` | everybody who hears it, from the singer's mouth or a Mouthpiece's |
| `hurt(one, 2)`, `pierce(one, 2)`, `heal(one, 2)` | damage, damage past armour, healing: grown and swollen |
| `hold(one, 40)`, `root(one, 40)` | how long a hold lasts on this one; stand still for so long |
| `isMoved(one)`, `isEnthralled(one)` | 50 and 100 Resonance |
| `strength()`, `bar` | 1 to 1.45 by the swell, half as the second voice; which bar it is |

### A new Secret

One block in `LivingSecrets`. It lies still for 4 seconds, lives, and is ripe 12 seconds later.

```java
secret(Heaven.GLASS)
        .describes("Every second it cuts for 1. Ripe: 3. Woken: it breaks, 20 damage.")       // the hover text of the wheel
        .told("Hold this for me.")                                                             // whispered as it is planted
        .living("Something in there is thin.", "Do not breathe so hard.")                      // what the host hears in its head
        .ripe("There is a crack in it.")
        .acts((one, sl) -> hurt(one, by(one, 1, 3)))                                           // once a second (.often(): twice)
        .wakes((one, sl, strength) -> hurt(one, 20 * strength));                               // half strength when only a Word wakes it
```

| Part | When it runs, or what it answers |
| --- | --- |
| `.acts((one, sl) -> ...)` | once a second from living on, twice with `.often()` before it |
| `.strikes((one, sl, victim, harm) -> ...)` | the host has done harm to somebody |
| `.deed((one, sl) -> ...)` | the host has struck, shot or cast |
| `.gentle(one -> 0.5)` | what is left of its blows on whoever planted it |
| `.loses(one -> 0.35)` | how many of its casts and shots come to nothing |
| `.wakes((one, sl, strength) -> ...)` | its worst, once |

`by(one, living, ripe)` picks the number of its stage, `hurt(one, damage)` is a blow from within (`might` is in it), `past(one, damage)` the same past
all armour.

### A new remark

One line, in the static block of any class ([Remarks](../../SPELL_KIT.md#adding-your-own-remark)). Whoever makes a Remark can say it from then on.

```java
Remarks.TAUNTS.add("crowned", 105, (speaker, target, sl) -> target.getItemBySlot(EquipmentSlot.HEAD).is(Items.GOLDEN_HELMET),
        (speaker, target, sl, strength) -> Enfeebled.apply(target, "my_crown", 0.2f, 100), "Did you make that yourself?", "Your majesty.");
```

The number is its weight: the weightiest that fits is said. For its card in `/beyonder` add one line in `EverlastingGuide.remarkDoes`.

### A new question

One line in `Questions.ALL`. Three answers, one for each fate, the question under 65 letters and the answers under 25.

```java
ask("How many of you are listening?", stone("One"), mad("All of us"), loss("Who is asking?")),
```

### A new Great Old One

One block in `GreatOldOnes` and a picture `textures/gui/everlasting/sigil_ID.png` (a function under `@sigil` in `pictures.py`). It writes letters and
lends thoughts from then on.

```java
one("tides", "The One Under the Tides", 0x2E7F8C)
        .letter("Heavy as the sea", "For 6 seconds it is heavy and slow, and takes 20 damage more.", letter -> {
            letter.shows(120);
            Weight.put(letter.target(), 2, letter.holds(120));
            Spells.strike(letter.caster(), letter.target(), 20 * letter.might());
        })
        .thought("The sea lets nobody go", "Whoever strikes you is heavy for 3 seconds.")
        .suffers((thought, event) -> {
            if (event.getSource().getEntity() instanceof LivingEntity attacker) Weight.put(attacker, 1, 60);
        });
```

| Part of a thought | What it does |
| --- | --- |
| `.begins(...)`, `.everySecond(...)`, `.ends(...)` | when it starts, each second, however it ended |
| `.suffers((thought, event) -> ...)`, `.harms(...)` | blows on them, blows of theirs |
| `.evades(0.4f)` | this share of the blows on them did not happen |
| `.steady()` | no silence, stun, sleep, ice or fear |
| `.carries(2)` | their voice gives twice the Resonance |
| `.speaks((thought, player, cast) -> ...)` | they have cast something themselves |

### A new creed

One chain in the table of `EverlastingCreeds` and a picture `textures/gui/ability_menus/everlasting/creed_ID.png`. The list, the clock, the sign over
heads and the end of it come by themselves.

```java
faith("silence", "Silence", "Nobody says a word",                                 // id, name, in a few words
        "Your enemies can use no power for one second in every four.",             // in full, for the mouse
        "Hush.", EverlastingCreeds::isThinkingFoe)                                 // said aloud; over whose heads its sign shows
        .onBeat((belief, one) -> {                                                 // every second, for everyone inside
            if (belief.age() % 80 == 0 && isThinkingFoe(belief, one)) Silence.apply(one, Everlasting.hold(belief.owner(), one, 20));
        });
```

| Line | What it changes |
| --- | --- |
| `.onBlow((belief, blow) -> ...)` | a blow is about to land: `blow.stop()`, `blow.turnBack()`, `blow.passTo(another)` |
| `.weighs((belief, by, to) -> 0.5f)` | what is left of the damage one does to another |
| `.onDeath((belief, one, source) -> 0.25f)` | the share of its health it stands up again with (0: it dies) |
| `.sideless((belief, one) -> true)` | whoever this holds for has no friends |
| `.bare((belief, one) -> true)` | its armour, enchantments and blessings count for nothing |
| `.onBeat(...)`, `.onLeave(...)` | every second for each one inside; it is out again, so take back what you gave |

`onBegin`, `onEnter`, `onPulse` and `onEnd` are taken: they show the creed. The engine is `combat/Creed`, for any pathway
([SPELL_KIT.md](../../SPELL_KIT.md#creed-what-everybody-takes-for-true)).

### A new speech

One line in `EverlastingOratory.SPEECHES`: the opening and the three sentences. One is picked at random for every Address.

```java
new Speech("Sit down, if you can.", "They came a long way for this.", "So did we, and we brought better weather.", "Send them home."),
```

### A new wheel entry

The cast in the key's class, two lines in `Everlasting`, and a picture.

```java
// in EverlastingCommentary
static final int FOOTNOTE_COST = 70;

static AbilityWheel.Result footnote(ServerPlayer player, ServerLevel sl) {
    LivingEntity target = Spells.aimEnemy(player, sl, 20);
    if (target == null || !Voice.hears(target, player, 20)) return Everlasting.refuse(player, "Nobody there hears you.");
    SpokenWords.say(player, "See below.", 0xFFF1C9);
    Spells.strike(player, target, 6 * Everlasting.might(player, target, Everlasting.COMMENTATOR));
    Everlasting.resound(player, target, 10);
    return AbilityWheel.Result.DONE;
}

// in Everlasting, in the wheel it belongs to
.entry("footnote", icon("footnote"), "Footnote", COMMENTATOR, EverlastingCommentary.FOOTNOTE_COST, 0, EverlastingCommentary::footnote)
.description("A small remark on the enemy you look at: 6 damage and 10 Resonance.")
```

- The picture is `textures/gui/ability_menus/everlasting/footnote.png`: a function `footnote` under `@wheel(...)` in `icons.py`.
- `/beyonder` shows the entry by itself with its hover text. How it works and its numbers are one line in `EverlastingGuide.details`.
- `.needs(player -> "why not, or \"\"")` after it asks for something besides the Sequence, `.free(player -> ...)` makes a second press free,
  `.notCopyable()` keeps others from copying it.
- What it does later (a tick, a blow, a death) arrives in the methods of `EverlastingPart`. Whatever it keeps in a map goes in `clearState` and `leaves`.
- For a mob: one `MobAbilities.register(...)` in `EverlastingMobs`. Write the cast for a `LivingEntity` and both can use it.

## Where the build differs from the wiki and the plan

- The ladder has seven gates and the Formless Door. Everyone is offered 3 of them for each ascent, in an order of their own.
- There are 14 questions, not 12, and the same creature cannot be asked again for 8 seconds.
- A Secret needs a heart that is Listening already (25 Resonance).
- The Sweet Word does not make a player forget you. They hit you 25% weaker for 3 seconds instead.
- Persuade costs its spirituality when you choose the favour. It uses 25 Resonance and not 50 when it is defied.
- Trading places with a body of thought costs 2000.
- A letter from the Mother Goddess of Depravity takes 5% from a boss, not 20%.
- Take a Body keeps keys 2, 3 and 7, and the whole journey ends after 60 seconds, however often you move on.
- Room for the Secrets in one heart is 5 from Sequence 2 on, 8 at Sequence 0.
- Resonance, Mouthpieces and living Secrets are not kept over a restart. Gates and Ravings are saved.
- The Inextinguishable Ravings cost 78000, not 80000: a full bar is 78400.
- In Peace a blow of your own side only comes to nothing. It is not turned back on you.
- Devotion never makes a boss serve you, and the one who strikes does not step in front of its own blow.

## The idea

You open gates, you are heard, you plant something in a heart and you wake it. **The same gate is always the same key:** a Secret of the Gate of Lead
wakes when its host hears the climax of the Dirge, or a Leaden Word.

| Seq | Name | What it adds in play |
| --- | --- | --- |
| 9 | Initiator | Climb the ladder, open gates, and say the Word each one taught you |
| 8 | Commentator | Know what they are about to do, and say something about it that hurts |
| 7 | Orator | Speak to a crowd, persuade the enemy, and talk out of other mouths |
| 6 | Singer | A song that grows for as long as nobody makes you stop |
| 5 | Secret Transmitter | Living Secrets in their hearts. Your own Ravings begin |
| 4 | Philosopher | A question nobody gets out of, doctrines to live by, the first Mythical Form |
| 3 | Messenger of God | Letters of the Great Old Ones, the True Name, the Formless Door |
| 2 | Great Old One Attendant | No body to hurt. Steer others, or think with another god's mind |
| 1 | Voice of the Heart | Heard in the heart: no wall, no water, no deafness |
| 0 | Everlasting | Decide what the world believes, then let the Ravings speak |

**How it feels to play.** You fight from the middle distance, inside earshot. The first seconds are weak, and everyone who goes on listening is worse
off for it. Strong against crowds and thinkers. Weak against constructs, the deaf, walls, a heavy blow that breaks your song, and your own Ravings.

**Strength.** Every number on this page is before `might`, which multiplies damage and healing:

| Part of might | How much |
| --- | --- |
| Growth | 15% more for each Sequence past the one the ability opens at |
| Sway | up to 50% more, by your Resonance in the target |
| Raving | up to 50% more, by your own Ravings |
| Listen to Him | 25% more while it lasts |

Holds are shorter for bosses and players (`Spells.holdLength`), unless your voice has the target Enthralled.

## The systems underneath

### The seven gates

| Gate | Planet | Insight, on by itself | Word (9) | Melody (6) | Secret (5) |
| --- | --- | --- | --- | --- | --- |
| Lead | Saturn | Knocked back half as far, 2 armour toughness | Leaden Word | Dirge | The Weight |
| Tin | Venus | Healing you receive is 15% stronger. Neutral creatures stay calm unless you struck them in the last minute | Sweet Word | Serenade | The Beloved |
| Bronze | Jupiter | You and friends within 12 blocks take 8% less damage | Thunderous Word | Anthem | The Judge |
| Iron | Mercury | 10% faster on foot | Quicksilver Word | Capriccio | The Thief of Words |
| Mixed Metal | Mars | Your plain blows do 12% more | Cutting Word | War Song | The Butcher |
| Silver | Moon | Night Vision, and no power of sleep or dreams takes you | Hushed Word | Lullaby | The Dreamer |
| Gold | Sun | Nothing blinds you. Spirituality returns 20% faster under the open sky by day | Radiant Word | Aria of the Rising Sun | The Second Sun |
| The Formless Door (3) | none | No Madness. You see what hides within 24 blocks | Unspoken Word (3) | The Unsung (3) | The Door (3) |

| Sequence | 9 | 8 | 7 | 6 | 5 | 4 to 0 |
| --- | --- | --- | --- | --- | --- | --- |
| Room for gates | 2 | 3 | 4 | 5 | 6 | 7 |

- **You open them in Midoro's Worship**, as many as there is room for. The Formless Door needs no room and never closes.
- **Full?** You may close one for another.
- **They are saved** and kept through death. Whoever only borrows the powers has the first gates of an order made from their UUID, and so do mobs.

### Resonance

How deep your voice sits in a creature, 0 to 100. Look at one to see it: a counter, and rings round its head.

| From | Name | What it means |
| --- | --- | --- |
| 25 | Listening | A Secret takes root, a letter finds it anywhere in this world, and you see it through walls within 32 blocks |
| 50 | Moved | It does 15% less damage to you, can be persuaded, and can be made to doubt that it exists |
| 75 | Convinced | It fights for you, speaks for you, and finds no way out of a Question |
| 100 | Enthralled | Holds are not shortened for it, whatever it is |

- **Less for the strong:** 20% off for each Sequence it stands above you (a quarter is left at least). Bosses half, players and the undead 60%.
  Constructs have no mind and gain nothing.
- **A crowd carries a voice:** 5% more for each other listener of the same words, 50% at most.
- **It fades** by 4 a second once it has heard nothing of you for 6 seconds. Half as fast from Sequence 6, never from Sequence 1.

### Who hears you

| What is between | What it does |
| --- | --- |
| A wall | 4 blocks less range for each solid block, three are counted |
| Water over its head | half the range |
| Deafness, or the deepest sleep | it hears nothing |
| Carrying Voice (from Sequence 7) | 4 blocks more for every range of the voice. The ranges on this page are without it |
| Secrets, and everything from Sequence 1 | in the heart: only distance counts, and whether it can think |

**Mouthpieces** speak with your voice: all you say and sing sounds from their mouths too, and whoever listens is reached by the mouth it hears best.

### Ravings

The price, 0 to 100, from Sequence 5. A counter shows them, a whisper grows from 60 on, red script creeps in at the edge of the screen from 85.

| What raises them | By |
| --- | --- |
| Planting a Secret | 4 |
| The Question | 10 |
| Nihilism | 15 |
| Dangerous Knowledge | 25 |
| The True Name | 30 |
| The Unfinished Thought (Mythical Form at 4) | 1 a second |
| Anything cast while you Listen to Him | 1 for every 1500 it would cost, 2 at least |

| What lowers them | By |
| --- | --- |
| Casting nothing for 5 seconds | 1 every 2 seconds from then on |
| Stoicism | 30 |
| Materialism | 50 |
| Sleeping in a bed, dying | all of them |

**At 100 He speaks through you:**

| Sequence | What happens | Back to |
| --- | --- | --- |
| 5 and 4 | Everyone who hears within 16 blocks, friends too, takes 12 damage and 30 Resonance. You cannot act for 3 seconds, lose a quarter of your health (never the last heart) and gain 5 corruption | 40 |
| 3 | The same, but only for enemies, and it costs you nothing | 40 |
| 2 and 1 | Your next ability cannot be resisted and does half again as much | 0 |
| 0 | You are the Ravings: always at 100, and nothing bursts | |

## The seven keys

| Key | Wheel | Opens at | Entries | Shows as |
| --- | --- | --- | --- | --- |
| 1 | Initiation | Sequence 9 | 9 | list |
| 2 | Commentary | Sequence 8 | 6 | ring |
| 3 | Oratory | Sequence 7 | 6 | ring |
| 4 | Song | Sequence 6 | 8 | list |
| 5 | Secrets | Sequence 5 | 11 | list, two groups |
| 6 | Philosophy | Sequence 4 | 8 | list, three groups |
| 7 | The Voice | Sequence 3 | 9 | list, four groups |

Costs are spirituality. "R" is Resonance.

## Key 1: Initiation (Sequence 9)

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Midoro's Worship | 9 | 45 | Kneel for 3 seconds, not within 8 seconds of a fight. The ladder opens: see below |
| Leaden Word | 9 | 45 | 3 damage. For 4 seconds it is slow, cannot jump and falls out of the air |
| Sweet Word | 9 | 45 | A mob forgets you for 6 seconds and is not angry. An enemy player is 25% weaker for 3 seconds. A friend, or you with nobody aimed at, heals 4 |
| Thunderous Word | 9 | 45 | A cone of 8 blocks: 3 damage, thrown back, and what it was doing is broken off |
| Quicksilver Word | 9 | 30 | A dash of 8 blocks. Enemies you pass gain 10 R. Your next blow within 3 seconds does 3 more |
| Cutting Word | 9 | 45 | 5 damage, and it bleeds 1 a second for 4 seconds |
| Hushed Word | 9 | 45 | 2 damage, blind for 2 seconds, silenced for 1.5 seconds and 0.25 more for each Sequence. A player or a boss has 2 seconds to answer before it works on them again |
| Radiant Word | 9 | 45 | A flash 4 blocks wide where you look: 3 damage, 6 to the undead, blind for 1.5 seconds |
| Unspoken Word | 3 | 9000 | The door opens where you look, up to 32 blocks away. Everything within 6 blocks takes 40 damage that nothing softens, and 40 R |

- **Words reach** 16 blocks and 2 more for each Sequence, 32 at most. Each gives 10 R and wakes a living Secret of its gate at half strength.
- **A Word is closed** until its gate is open. The wheel says so.
- **The ladder.** Three closed gates glimmer in each ascent, all of them from Sequence 4. Point at one to see its insight, Word, melody and Secret, click it
  to open it and see what is behind. A blow throws you off, and so does walking off while you kneel. What you opened stays.
- **Nothing left to open:** Contemplation. Spirituality returns half again as fast for 3 minutes.
- **Friends** who sneak within 4 blocks come along, and each keeps one of your insights for 10 minutes.

## Key 2: Commentary (Sequence 8)

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Read the Heart | 8 | 60 | For 15 seconds everything within 24 blocks (2 more for each Sequence) shows what it is inclined to do, in red when it means you. The one you look at also gets the best answer in words |
| Remark | 8 | 40 | Say the one thing that fits the enemy you look at (20 blocks): 4 damage, 15 R and what the remark does |
| Praise | 8 | 50 | The friend you look at, or you, gets better at what they are doing for 30 seconds. Level II from Sequence 5 |
| Critique | 8 | 80 | Take the last blow apart that you or a friend within 16 took in the last 10 seconds. For 30 seconds that kind does 40% less to you and friends who hear you within 24 |
| Running Commentary | 8 | 60, then 12 a second | Enemies who hear you within 16 gain 4 R a second. You are told what is about to hit you, and it does 25% less. Pick it again to stop |
| Review | 8 | 100 | Uses up all your R in the enemy you look at: 4 damage and 1 for every 4 R. If it dies of it, every enemy who hears within 20 gains 25 R |

- **Critique** knows spells, blasts, shots, fire, falls and blows. One kind at a time, 2 from Sequence 6, 3 from Sequence 4.
- **Remarks and praise** are lists: all of them, with when they fit and what they do, are in [SPELL_KIT.md](../../SPELL_KIT.md#remarks). A caster is
  interrupted, a wounded one bleeds, a lonely one is afraid, one in a crowd is turned upon. It never hears one of the last two again.

## Key 3: Oratory (Sequence 7)

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Address | 7 | 300 | A speech of three sentences, at 2, 4 and 6 seconds, for everyone who hears within 24 |
| Let Me Finish | 7 | 250 | For 8 seconds (10 from Sequence 4) you cut off every enemy within 16 that starts to strike, shoot or cast, and it stands for half a second |
| Eyes on Me | 7 | 200 | Every enemy who hears within 20 stands for 1.5 seconds and goes for you for 6. It does 25% less to anyone else |
| Persuade | 7 | 400 | Ask something of an enemy within 20 who is Moved, or of a villager |
| Mouthpiece | 7 | 350 | A friend, a villager, a tamed creature or an enemy who is Convinced (75 R), within 20, speaks with your voice for 3 minutes (5 from Sequence 4) |
| Sow Doubt | 7 | 300 | For 8 seconds enemies who hear within 16 hold back 30% of what they do, up to 60% with R, and cannot help one another |

- **Address.** Friends gain Strength, then Resistance, then Speed for 30 seconds, and no fear takes them. Enemies gain 15 R each time. At the last word whoever is
  Moved is limp for 4 seconds, the others stand for 1. You are 30% slower meanwhile, and one blow for a quarter of your health breaks it off.
- **Let Me Finish** works twice on each enemy, 3 times from Sequence 4, once on a boss.
- **Eyes on Me** sends them to the nearest Mouthpiece instead, if there is one.
- **Mouthpieces:** 1 at Sequence 7, 2 at 6, 3 at 5, 4 from 3. Each gains 3 R a second itself. Pick one again to let it go.

| Persuade | Needs | What it does |
| --- | --- | --- |
| Go away | 50 R | It leaves and forgets you for 30 seconds. A player is afraid for 5 |
| Drop that | 50 R | It drops what it holds for good. A player or a boss can take it up again after 3 seconds |
| Lie down | 50 R | Limp for 8 seconds |
| Stand with me | 75 R | It fights for you for 25 seconds, 5 more for each Sequence. No boss, no player |
| Tell me | 50 R | Its Pathway, Sequence, health, what it wants and whom it hunts |

It uses up 50 R. Players and bosses may defy it: 30% at your own Sequence, 10% less for each Sequence you are ahead, never when Enthralled. Defied, it
uses 25.

## Key 4: Song (Sequence 6)

A melody begins for 800 and takes 150 a second (The Unsung: 15000 and 2500). It is heard within 20 blocks, 2 more for each Sequence past 6, 32 at most.
A bar is 2 seconds, and every bar gives 6 R to enemies who hear (The Unsung 12). The fifth bar is the climax.

| Melody | Seq | Every bar | Climax |
| --- | --- | --- | --- |
| Dirge | 6 | 2 damage, slow, cannot jump, falls out of the air | Pressed down for 2 seconds, 10 damage |
| Serenade | 6 | You and friends heal 2, enemies are 20% weaker | You and friends heal 8 and are cleansed. Whoever is Moved is limp for 3 seconds |
| Anthem | 6 | You and friends: Strength I and Resistance I | 6 absorption for 20 seconds. Enemies take 14 damage and are thrown back |
| Capriccio | 6 | You and friends: Speed II and Haste I. 25% of enemy blows miss | Every enemy is spun off within 6 blocks and dizzy for 3 seconds (half its blows miss). 5% of your spirituality returns |
| War Song | 6 | You and friends do 15% more. Each enemy has a 20% chance (up to 45% by R) to strike its neighbour within 6 | All of them fight each other for 5 seconds |
| Lullaby | 6 | 12% slower with every bar, down to 35% of their speed | Whoever is Moved sleeps for 5 seconds, deeply when Enthralled. The others forget what they hunted for 5 |
| Aria of the Rising Sun | 6 | 2 damage. Attacks 10% slower and casts a quarter second later with every bar | 16 damage, blind for 3 seconds, the undead burn for 5, mobs forget what they hunted for 3 |
| The Unsung | 3 | 10 damage past armour, and nobody notices who sings | Every Secret in whoever hears wakes. 60 damage |

- **The swell:** each round is 15% stronger than the last, three times.
- **Changing** the melody is free and keeps the swell. Changing to The Unsung costs the difference. From Sequence 4 your Mouthpieces go on with the
  old melody at half strength: two songs at once.
- **It ends** when you pick it again, run out of spirituality, are silenced or stunned, or take one blow for a quarter of your health. You walk 15% slower.
- A climax wakes the Secret of the same gate at full strength.

## Key 5: Secrets (Sequence 5)

A **living Secret** costs 3500 (The Door 12000), 4 Ravings, and an enemy within 24 blocks who is Listening (25 R). It gives 20 R. It is a seed for
4 seconds, then **living**, and **ripe** 12 seconds later (twice as fast when its host is Moved). It lives for 40 seconds.

| Secret | Seq | Living | Ripe | Woken |
| --- | --- | --- | --- | --- |
| The Weight | 5 | Every block it walks costs it 0.8 | 1.6, and it cannot run or jump | 20 damage, held for 2 seconds |
| The Beloved | 5 | Its blows on you do half | They do not land, and it walks to you | For 6 seconds it stands before you and takes half of what is meant for you |
| The Judge | 5 | What harm it does costs it 40% of that | 80% | 10 damage and a quarter of the harm it did in the last 30 seconds, 60 at most |
| The Thief of Words | 5 | 35% of its casts and shots come to nothing. Each gives you 2% of your spirituality | 60% | You cast its last ability. If it has none, it drops its weapon for 4 seconds |
| The Butcher | 5 | 2 damage a second | 4, and nothing heals it | 25 damage, and it bleeds 3 a second for 8 seconds |
| The Dreamer | 5 | 35% of its blows go to things that are not there | A creature turns on its neighbours, a player sees enemies that are not there | It sleeps for 4 seconds and wakes afraid of you for 4 |
| The Second Sun | 5 | 3 damage a second, and you see it through walls | Whoever stands within 3 blocks burns too | 22 damage within 5 blocks, blind for 2 seconds |
| The Door | 3 | 4 damage past all armour for each thing it does | 12 | Under half its health it is gone. A boss loses 8% of its health, or 80 if that is more. The rest take 80 |

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| Share Knowledge | 5 | 3000 | The friend you look at, or all friends within 8, for 3 minutes: all your insights, 10% more damage to whoever carries your Secrets, and they see your listeners within 64 blocks through walls |
| Dangerous Knowledge | 5 | 25 Ravings | A fifth of your spirituality back, and the next Secret you plant is ripe at once |
| Open Secret | 5 | 6000 | Every living Secret of yours within 48 blocks wakes |

- **Room in one heart:** 2 at Sequence 5, 3 at 4, 5 at 2 and 1, 8 at 0. One of each kind.
- **When the host dies**, its Secrets leap to the nearest enemy within 10 blocks.
- **The cure:** milk or any cleanse takes the youngest one out. A sleeping host's Secrets rest.
- **The big play:** three Secrets of three gates, then a song of one gate with a Mouthpiece singing another.

## Key 6: Philosophy (Sequence 4)

| Entry | Seq | Cost | What it does |
| --- | --- | --- | --- |
| The Question | 4 | 9000, +10 Ravings | An enemy within 24, and up to 3 more within 8 of it who are Listening, stand like statues for 4 seconds and up to 4 more by R |
| I Think, Therefore I Am There | 4 | 7000 | A body of thought where you look, up to 64 blocks away, for 60 seconds. It has 40 health, grown, and enemies within 24 go for it |
| You Are Only a Thought | 4 | 8000 | An enemy within 24 who is Moved doubts for 10 seconds that it exists: 60% weaker, loses 3% of its health a second, a boss 0.7% |
| Materialism | 4 | 6000, -50 Ravings | 12 blocks, 12 seconds: only matter counts, for you as well |
| Zeno's Paradox | 4 | 8000 | For 10 seconds shots and enemies slow down within 8 blocks and never arrive. Whoever you strike has arrived |
| Stoicism | 4 | 5000, -30 Ravings | You, or the friend you look at within 20, feel no blow for 12 seconds. Then half of it comes due over 6 seconds, and never kills |
| Nihilism | 4 | 9000, +15 Ravings | Enemies who hear within 16 lose every blessing, ward and shield and forget their target for 3 seconds. For 8 seconds nothing heals them and their abilities cost double |
| Mythical Form | 4 | 12000 | See [Mythical Form](#mythical-form) |

- **The Question.** Each blow takes half a second off. Whoever is Convinced (75 R) does not get out: at the end it is stone for 12 seconds (takes 25% less),
  mad for 12 seconds, or loses control: 30% of its health, dead if that leaves it under 35%, 8% for a boss. A player reads the question and three
  answers, and is free once they answer. Each answer carries a small fate: 2 seconds of stone, 3 of madness, or 10% of their health.
- **The body of thought** looks like you, is hunted like you, and speaks with your voice. Look at it and pick the entry again to trade places (2000). One at a
  time, 2 from Sequence 2, 3 at 0. **From Sequence 3 one of them dies in your place.** You keep a quarter of your health at least, and can make no new one
  for 10 seconds. It is gone when you are more than 128 blocks away.
- **Only a Thought.** Every ally within 8 blocks who believes in it halves the loss. Under 15% of its health (a boss 3%) it was never there. Milk ends it.
- **Materialism.** Abilities do 70% less there, plain blows 25% more, nobody teleports, conjured things lose a tenth of their time a second. From
  Sequence 2 it will not have you: it lasts 5 seconds and throws you out unhurt, 16 blocks where you look.
- **Stoicism** keeps fear, madness and stuns away as well.

## Key 7: The Voice (Sequence 3)

| Group | Entry | Seq | Cost | What it does |
| --- | --- | --- | --- | --- |
| Messenger of God | Sealed Letter | 3 | 20000 | You fold into a letter and fly after an enemy: the one you look at (64 blocks), or anyone in this world who is Listening. 40 damage, 25 R, and what the sender wrote |
| Messenger of God | The True Name | 3 | 22000, +30 Ravings | A name nobody should hear, said to one enemy within 32 |
| Messenger of God | Listen to Him | 3 | 1000 | For 45 seconds nothing costs spirituality. Each cast puts Ravings on you instead, and all you do to a mind is 25% stronger. At 100 it ends with the burst |
| Great Old One Attendant | Take a Body | 2 | 24000 | Slip into the creature you look at within 24, a player, or a block |
| Great Old One Attendant | Borrowed Thought | 2 | 28000 | One facet of another Great Old One's mind for 30 seconds. Never the same one twice in a row |
| Voice of the Heart | Voice of the Heart | 1 | 38000 | For 20 seconds every enemy that can think, within 128 blocks, and everyone with R of yours in this dimension: 8 R and 2% of its health a second, and 30% of its casts fail |
| Voice of the Heart | Think of Me | 1 | 30000 | Choose anyone your voice sits in, in any dimension: step out behind it, or make it a Mouthpiece |
| Everlasting | Creed | 0 | 65000 | Decide what everybody within 96 blocks believes for a minute. See [below](#sequence-0-everlasting) |
| Everlasting | The Inextinguishable Ravings | 0 | 78000 | The Formless Door opens in the sky and speaks five sentences over 64 blocks |

### Sealed Letter and Borrowed Thought

Nothing stops a letter. The price is paid when you fold.

| Great Old One | The letter | The thought |
| --- | --- | --- |
| Circle of Inevitability | What it suffers in the next 5 seconds it suffers again 5 seconds later, and once more after that | No silence, stun, sleep, ice or fear. Once, when a blow would leave you under 30% health, you are who you were 5 seconds ago |
| Mother Goddess of Depravity | 20% of its health (a boss 5%) grows out of it as two creatures that fight for you for 30 seconds | You and friends within 16 heal 4 a second |
| Mother Tree of Desire | It drops what it holds and comes to you, striking whoever is in the way, for 6 seconds | Enemies within 12 come to you and are 40% weaker |
| Uncertain Mist | For 12 seconds half of what it does goes to somebody else | 40% of what would hit you did not |
| Primordial Hunger | 12% of its health is eaten (a boss 4%), and you heal as much | You heal a quarter of the harm you do |
| Supernova Dominator | After 1.5 seconds a star goes off: 70 damage in 6 blocks, burning for 6 seconds | 10 damage a second within 6 blocks, and burning |
| Monarch of Decay | 35 Rot | Whoever strikes you gains 8 Rot |
| High-Dimensional Overseer | Folded flat for 4 seconds, and seen by all your friends for a minute | You see all within 64, fly and walk through walls |
| Goddess of Fate | Everything goes wrong for it for 15 seconds | Your fate bends right |
| Inextinguishable Ravings | Enthralled at once, and three ripe Secrets | Your voice gives twice the R. Words, Remarks and speeches at a target are said again, for nothing |

### The True Name

It takes 1.5 seconds. It comes to nothing if you are silenced meanwhile, or if the target gets out of earshot (40 blocks, less for walls).

| Who hears it | What happens |
| --- | --- |
| Ordinary creatures, and Beyonder mobs of Sequence 9 to 5 | Dies |
| Beyonder mobs of Sequence 4 and 3 | Loses 60% of its health and raves for 4 seconds |
| Players below an Angel (Sequence 9 to 3) | Loses 60% of their health, stunned for 2 seconds |
| Sequence 2 and stronger | Loses 20% |
| Bosses | Loses 10% |
| Whoever stands within 4 blocks of it | An echo: a quarter of what it lost, 60 at most |
| An Everlasting from Sequence 3 | Nothing |

### Take a Body

- **A creature** (no natural boss, nobody stronger than you): you steer it for up to 60 seconds, it hits twice as hard, and keys 2, 3 and 7 work from inside. When you
  leave, it is Enthralled.
- **A player:** 3 seconds, held, and each second they strike the nearest friend within 6 blocks. Then nobody takes them again for 10 seconds.
- **A block:** unseen and untouched for 20 seconds.
- Pick it again on something else to move on, for nothing. Hold sneak to step out. The whole journey ends after 60 seconds.

### Voice of the Heart

A boss loses 0.4% a second, a player 1%. No wall, ward, silence or deafness keeps it out. Only a mind that thinks nothing is spared: sleepers and
constructs.

## Sequence 0: Everlasting

At Sequence 0 your Ravings always stand at 100, and nothing bursts any more: everything you do to a mind is half as strong again.

**Creed.** You decide what everybody within 96 blocks of the spot believes, and so it is true there, for 60 seconds. It is paid when you choose. One creed at a
time: a new one replaces the old one, and choosing the one that is held ends it for nothing.

| Creed | What is true then |
| --- | --- |
| Peace | Whoever strikes, shoots or casts at another suffers it instead. You and your friends are held to it too, but your blows only come to nothing |
| Each for Himself | No enemy has allies. They cannot help each other, whatever serves them walks away, and they fight whoever of them is nearest within 24 blocks |
| Devotion | The nearest creature that thinks and is no friend of yours takes every blow meant for you, but not the one who strikes. Whoever is Moved (50 R) cannot hurt you and fights for you; bosses do not |
| Asceticism | The armour of your enemies, their enchantments, blessings, wards and absorption do nothing |
| Despair | Your enemies are 60% weaker and slow, and every 3 seconds they stop for one (shorter for bosses and players) |
| Martyrdom | You and each of your friends cannot die, once each. Whoever falls stands again with a quarter of their health, and all the others heal 40% of theirs |

- **Whom it means:** monsters, other players, whatever hunts you or serves one of those, and whoever your voice sits in. A cow in the same valley believes nothing.
  Constructs have no mind, so only Peace and Asceticism hold for them.
- **It stays where it was preached** and ends when you die, leave or change world. What it gave or took is undone then, except boons that Asceticism
  stripped. Only the last second of standing still and the slowness of Despair run out by themselves.
- **What comes back in Peace** is the whole blow, softened only by the armour of whoever struck. Falls, fire and hunger are nobody's blow.
- **Devotion** needs somebody else to step in front: against a single enemy it does nothing. The one who steps in may stand anywhere inside.
- **After Martyrdom** nothing touches whoever rose for 2 seconds. A Decree against resurrection forbids it. Whoever rose cannot rise again for 60 seconds, also when it is preached anew.
- **A blow is turned back or passed on once.** Two creeds, or a creed and The Judge, never send the same blow round in circles.

**The Inextinguishable Ravings.** The Formless Door stands open in the sky over the spot where you called it. It needs 2 seconds to open, then it speaks
five sentences, one every 4 seconds. No wall, no water and no deafness keeps them out.

1. Each sentence does 40 damage to every enemy within 64 blocks, gives 25 R, and plants one of your Secrets in it, of a kind its heart has room for.
   The Door itself is never given away.
2. Two seconds after the last sentence comes the last word. Whoever is Enthralled and under 40% of its health ends. A boss loses 10% of its health instead.
   All the others take 150.
3. You may walk about and fight meanwhile. Nothing breaks it off but your death, or that you leave the world.

- **Numbers grow** with Resonance and with your Ravings, which stand at 100: a first sentence does 60 to somebody who has never heard you.
- **Prepare it.** A sentence gives a boss half the Resonance and a player 60%, so five of them alone rarely Enthrall those (a crowd helps). Sing or speak to them first.
- **One door at a time.** What is planted follows the rules of every Secret: one of each kind, 8 in a heart, and milk takes the youngest out.
- **A mob's** is smaller and can be beaten: see [below](#beyonder-mobs-of-this-pathway).

## Passives

Passives are always on, cost no spirituality, and each stays as you advance.

| Seq | Passive | What it does |
| --- | --- | --- |
| 9 | Insights | Those of your open gates |
| 8 | Commentator's Ear | You see the Resonance of whoever you look at (48 blocks). A soft sound comes a second before a blow within 24 blocks lands. Your listeners within 32 show through walls |
| 7 | Carrying Voice | 4 blocks more for everything that is heard. Villagers trade cheaper |
| 6 | Perfect Pitch | Silence and deafness last half as long on you. Resonance fades half as fast |
| 5 | Shut Mind | Nobody reads your thoughts. Your Ravings begin |
| 4 | Partial Godhood | 4 more hearts, 2 more for each Sequence after that, Resistance I. Sleep, fear, charm and madness do not take, unless somebody above you who is no friend is within 48 blocks |
| 3 | Messenger | You hear prayers to the Inextinguishable Ravings at Ritual Tables within 256 blocks, and can answer. True names do not harm you |
| 2 | Pure Mind | No hunger, drowning, falls, poison, wither, nausea or bleeding. Plain blows and shots do 35% less, abilities of the Sun pathway 25% more |
| 1 | No Escape | Nothing silences you. A quarter of plain blows pass through nothing. Resonance never fades, and everything is heard in the heart |
| 0 | Everlasting | Killed, you stay as a voice as long as somebody remembers you |

**Answering a prayer** costs 1500 spirituality. Whoever prayed has one of your insights for 10 minutes and is freed from fear, sleep and madness. You get
5 of their levels, and your voice sits in them (30 R).

**Everlasting.** The spirit remains for 12 seconds: unseen, untouched, flying, through walls, with keys 2 and 3. Then you stand up at half health beside whoever
remembers you best (R). Each time within ten minutes takes twice as long, 96 seconds at most. **Without a creature in this dimension that has Resonance of yours,
you die.**

## Mythical Form

12000 spirituality, key 6. Your voice leaks out of every form: enemies who hear within 12 blocks gain 5 R a second. Pick it again to end it.

| Seq | Form | Lasts | Damage cut | Also |
| --- | --- | --- | --- | --- |
| 4 | The Unfinished Thought: a thinker of cracked marble, the voice leaking out as light | 30 s | 25% | 1 Raving a second, and 8 corruption at the end |
| 3 | The Envoy: robes of sealed letters, wings of pages | 45 s | 30% | Slow flight, and a fast glide while you sprint in the air |
| 2 | The Attendant: a black robe with only tentacles beneath | 60 s | 35% | Flies. Every 2 seconds a tentacle takes the nearest enemy within 10: 15 damage, held for 1 second |
| 1 | Voice of the Heart: no form at all | Until ended | 40% | Unseen. Mobs notice you only within 4 blocks, or for 10 seconds when you strike. Flies |
| 0 | Everlasting: an empty robe over a starry void, the Formless Door for a face | Until ended | 40% | 1.6 times as large, flies. Heard within 32 blocks, 10 R a second |

## Look and sound

- **Colours:** midnight indigo (#1A1636), ink violet (#4B3B8F), pale lilac (#CDBBFF), the gold-white of the voice (#FFF1C9), and the metal of each gate.
- **What turns up everywhere:** rings of sound, script nobody can read, doors, a ladder, mouths without faces, a black robe with tentacles, sealed letters.
- **Strange and solemn, never gory.**

| Command (game masters) | What it shows, without casting anything |
| --- | --- |
| `/everlastingfx NAME` | Resonance, Ravings, gates and keys 1 to 4 (`EverlastingFxPreview`) |
| `/everlastingfxhigher NAME` | Keys 5 and 6 and the forms (`EverlastingFxHigherPreview`) |
| `/everlastingfxhighest NAME` | Key 7 and Sequence 0 (`EverlastingFxHighestPreview`) |

`NAME` is `all`, one display (TAB lists them), or the beginning of several: `/everlastingfx song_lead`, `/everlastingfxhigher wakes`. A new effect gets a line in
`SHOWS`.

### Making them again

Everything is drawn and played by scripts in `tools/model_gen/everlasting` (Python with Pillow and numpy; the sounds also need ffmpeg). Run them from the root of the project.

```
A=src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/everlasting/generate.py $A                                  models, textures, particles, pictures, icons
python3 tools/model_gen/everlasting/generate.py $A --only icons,pictures            only some of it
python3 tools/model_gen/everlasting/sounds.py $A                                    every sound, sounds.json and the subtitles
python3 tools/model_gen/everlasting/sounds.py $A --only song_lead,gate_opens        only some of them
python3 tools/model_gen/everlasting/sound_check.py $A /tmp/sounds                   measures them and draws a sheet
python3 tools/model_gen/everlasting/look.py /tmp/models                             every model from two sides
python3 tools/model_gen/everlasting/scenes.py out.png song_lead:12,52,166           ticks of an effect, without the game
```

| Script | What it makes |
| --- | --- |
| `emblems.py` | The colours, the emblem of each gate and the script nobody can read. Everything else takes them from here |
| `models.py`, `gates.py` | The models of keys 1 to 4 and the eight gates |
| `higher.py` with `creatures.py`, `doctrines.py`, `forms.py` | The living Secrets, the philosophical world, the Mythical Forms |
| `highest.py` with `letters.py`, `doors.py`, `hearts.py`, `creeds.py` | Letters, the door in the sky, the Heart, the creeds |
| `textures*.py`, `plates.py`, `kit.py` | What the models are painted with and built from |
| `particles.py`, `particles_higher.py`, `overlay.py` | Sparks, lines of writing, the red script at the edge of the screen |
| `pictures.py`, `icons.py` | Gates, visions, the ladder, sigils; the icons of the wheels |
| `sound_kit.py`, `sounds.py`, `songs.py`, `sounds_higher.py`, `sounds_highest.py` | The workbench of voices, bells and paper; the sounds of keys 1 to 4, the eight melodies, keys 5 and 6, key 7 |

- Every script says in its first lines what it makes and how to add something. The same script gives the same result every time.
- `scenes.py` plays the real `EverlastingFx` classes against a pretend world. It needs a finished build: set `COI_CLASSES=build/classes/java/main`, and
  `COI_CLASSPATH` to a file with the class path on one line.

A new sound is a function in `sounds.py` or a file beside it, its line in `SOUNDS` and `SUBTITLES`, and its name in `ModSounds.EVERLASTING`. An effect plays it with
`play(sl, at, "name", volume, pitch)`. A name without a file is silent, and the test `everlasting_sounds` finds it.

## Balance and counterplay

- **Walk away.** Six seconds out of earshot and the voice begins to fade. A wall takes 4 blocks from its range.
- **Hit it hard.** One blow for a quarter of its health ends a song or a speech.
- **Milk** takes out the youngest Secret, and ends the doubt of You Are Only a Thought.
- **Stay beside your friends** when one of you is only a thought, and apart when a Secret or a song sets you on each other.
- **Constructs and the deaf** do not care, until Sequence 1 takes deafness away as well.
- **Let it rave.** At Sequence 5 and 4 the hundredth Raving costs it a quarter of its health and three seconds. Push it to cast.
- **Strike through** Zeno's Paradox with an ability or a blast: those need no way.
- **At Sequence 0** kill its listeners first, or it comes back beside one of them.

### Against other pathways

| Pathway | What happens when they meet |
| --- | --- |
| Visionary, and whoever works with sleep, fear or charm | From Sequence 4 it takes only from somebody above the Everlasting, within 48 blocks. The Gate of Silver keeps dreams out from Sequence 9 |
| Sun | Its abilities do 25% more from Sequence 2 on |
| Second Law | The deaf hear no voice before Sequence 1. A letter of the Monarch of Decay brings 35 Rot |
| Justiciar, Duke Of Entropy | A Decree against resurrection ends the spirit that remains |
| Paragon, and all with constructs | Constructs have no mind: no Resonance, no Secret, no Question |

## Beyonder mobs of this pathway

Each one says or shows what is coming, and each has an answer. It breathes in for 0.75 seconds before small things and warns for 1.25 or more before large ones. Silence it or kill it in
that time and nothing comes. It hangs back while it speaks or sings, and sings when it has company. Its gates are the first of an order made from its UUID.

| Seq | How the mob fights | What the player learns |
| --- | --- | --- |
| 9 | Words of its gates within 16 blocks, "..." over its head first. A shout for whoever comes within 7. Badly hurt and more than 8 blocks away, it kneels for 3 seconds and heals 20% | Step behind something. Any blow brings it up from its knees |
| 8 | Remarks. A Critique of your last blow. It reads your next blow, and that one meets nothing. From 30 R a Review | Change your weapon, and make the next blow a light one |
| 7 | Let Me Finish for 3 seconds. A speech to its friends. Persuades whoever is Moved. Makes a friend its Mouthpiece | Wait. One heavy blow ends the speech. Silence the Mouthpiece |
| 6 | Sings two rounds of a melody of its gates, or the Lullaby | Walk out of earshot, or hit it hard |
| 5 | Plants a Secret after a warning, later wakes all of them (2 seconds of warning) | Carry milk. Keep away when it opens its book |
| 4 | The Question. Zeno's Paradox for 6 seconds. A Mythical Form for 20 seconds under half health | Get out of sight, and answer when you are asked |
| 3 | The True Name: it says so for 3 seconds. The Unsung and the Unspoken Word when the Door is open to it | One blow for 5% of its health breaks it, and so does silence. Or get out of earshot |
| 3 | A Sealed Letter after 2 seconds of warning, from 5 to 48 blocks away. It comes from the Circle, the Mist or the Hunger | It stands right behind you when it opens: turn round |
| 0 | Under 70% health the Ravings, after 3 seconds of warning: 3 sentences within 32 blocks, no wall helps | Run, silence it before it begins, or hit it hard: every tenth of its health takes one sentence away. With none left the last word is never said |

Resonance and Ravings count for mobs too: whoever listens to one for long takes more from it.
