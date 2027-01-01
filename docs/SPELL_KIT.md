# Spell kit: ready-made parts for abilities

The Fool abilities are built from small tools that any Pathway can use: something that flies and hits, a countdown on the screen, a line between two moving things, damage that goes somewhere else, taking over a mob, vanishing, cheating death.

For interruptible channels, conditional wards/links, health costs, armor wear, attack tempo and barrier erosion, see [reusable lifecycle helpers](SPELL_KIT_LIFECYCLES.md).

Nothing needs registering. Call them from your ability method. The 3D models themselves are covered in [MODEL_FX.md](MODEL_FX.md).

| I want | Use | Lives in |
|---|---|---|
| A worn item that changes how its wearer looks to everyone (hide skin, armour and held items, draw a cape or hood, mist round them) | [`WornLook`, `WornMist`, `Cloth`, `QuadMesh`](SEALED_ARTIFACTS.md#a-look-of-its-own-while-worn-the-fools-mask) | `client/uniqueness/` |
| An interruptible channel with owned movement restrictions | [`Channel`](SPELL_KIT_LIFECYCLES.md#channels) | `combat/` |
| A blood price, armor durability wear or final boss damage cap | [`Spells`, `DamageLimit`](SPELL_KIT_LIFECYCLES.md#health-durability-and-damage) | `combat/` |
| A ward or damage link valid only while its anchor lives | [`DeathWard.armWhen`, `DamageLink.redirectWhen`](SPELL_KIT_LIFECYCLES.md#conditional-wards-and-links) | `status/` |
| A beam that weakens and breaks hostile barriers | [`BarrierErosion`](SPELL_KIT_LIFECYCLES.md#barriers) | `combat/` |
| A named reduction in attack speed for players and mobs | [`AttackTempo`](SPELL_KIT_LIFECYCLES.md#attack-tempo-and-healing) | `status/` |
| Wear someone down for good: a number from 0 to 100 that time never lowers, with worse and worse effects (decay, age, entropy) | [`Rot`](#rot) | `status/` |
| Rot that no rest, purifying or death takes away until you let it go (a price, a debt of years) | [`Rot.hold`](#rot) | `status/` |
| Where does this heal come from, asked inside `LivingHealEvent`: the body itself (food, peaceful), one certain effect, a spell | [`Healing.isNatural`, `isFrom`, `isSpellHealing`](#where-a-heal-comes-from) | `combat/` |
| A player slept the night through (not just lay down): lift a curse, give something back | [`NightSlept`](#nightslept-a-full-nights-sleep) | `combat/` |
| Wither as a price: it hurts like the game's own but never takes the last half heart, and no totem or save is spent on it | [`SparingWither`](#sparingwither-a-wither-that-never-kills) | `status/` |
| Is it alive, dead, made or a spirit? (who can fall ill, rot, bleed, drown) | [`BodyKind`](#bodykind) | `status/` |
| Take someone's hearing (mobs too): a player hears no sound at all, a mob notices only what is near | [`Deafened`](#deafened) | `status/` |
| Give someone a disease of the Second Law without being of that Pathway, or change, strengthen and widen the one they have while something lasts | [`Strain.Rule`](#strainrule-a-disease-from-outside-the-pathway) | `second_law/` |
| Who belongs together: a village, a pack, a raid, a master's court, a player's team | [`Organisations`](#organisations-who-belongs-together) | `combat/` |
| Hold every blow of one attacker, or the blows anyone lands on one victim (only the big ones, say), back whole and let them land later, unless something denies them by then | [`FiledDamage`](#fileddamage-a-blow-that-comes-due-later) | `combat/` |
| Move health from some to others so that no ban on healing stops it | [`Healing.transfer`](SPELL_KIT_LIFECYCLES.md#attack-tempo-and-healing), [`SecondLawEnd.evenOut`](#secondlawendevenout-health-evens-out-one-way) | `combat/`, `second_law/` |
| Slip out of a domain, a Decree or an abolished rule at the moment it catches you | [`Zone.addEscape`](#slipping-out-of-what-binds) | `combat/` |
| A mob that everyone sees as a player, with their skin, armor, hands and name (a double, an avatar, a clone, a stolen face) | [`Likeness`](#likeness-a-mob-with-a-players-face) | `combat/` |
| Somebody (a player or a mob) looks like anybody else: another player, any creature, a block, a person who does not exist | [`Guise`](#guise-somebody-looks-like-anybody-or-anything) | `combat/` |
| Real blocks that age for a while and then are what they were (wood sags, stone crumbles, iron rusts, crops wither), a few at a time however wide the field is | [`BlockAging`](#blockaging-blocks-that-age-and-grow-back) | `combat/` |
| Real blocks that turn into others of your choice for a while (ground to ash, a plant to nothing) and always come back | [`BlockAging.turn`](#turning-blocks-into-something-of-your-own) | `combat/` |
| Wear down whatever an enemy holds up by power (fields, walls, domes, enclosures, conjured weapons and armor) by a share of its time | [`Weathering.wear`](#weatheringwear-powers-wear-away) | `combat/` |
| A field of decay of your own: enemies' summons, constructs, absorption hearts and fields crumble in it, and flames go out | [`Declining`](#declining-what-enemies-made-crumbles) | `second_law/` |
| Make time run slower or faster for one body: walking, flying, striking, jumping and falling together | [`Tempo`](#tempo) | `status/` |
| Let the next things someone does begin, happen, and lead to nothing | [`InVain`](#invain) | `status/` |
| Know which ability, weapon or shot a hit really came from, and which ONE use of it ("once per cast", "the third time you use that on me") | [`WhatHit`](#whathit-what-a-blow-really-was) | `combat/` |
| Let one use of an ability or weapon come to nothing, or to less, on ONE creature, and work on everybody else as ever | [`UseWard`](#useward-it-does-nothing-to-this-one) | `combat/` |
| Take away ONE ability of someone for a while, not a key and not all of them | [`SpellSeal`](#spellseal) | `status/` |
| A death nobody dealt: no ward, stand-in or totem helps, only a power that starts a life over | [`NaturalDeath`](#naturaldeath) | `combat/` |
| Somewhere, or for someone, nothing can be undone: no healing, cleansing, purifying, renewed absorption, rewinding or return from death, whoever tries | [`OneWay`](#oneway-nothing-is-undone) | `combat/` |
| Store study/favorites/selection for key variants and individual wheel spells | [`AbilityCatalog`, `AbilityStudy`](#study-prediction-and-borrowed-powers) | `combat/` |
| Predict moving targets, inspect an entity or lend a concrete spell | [`Prediction`, `Dossier`, `AbilityGrants`](#study-prediction-and-borrowed-powers) | `combat/` |
| Modify the next successful cast's cost and damage, with the current spell ID available | [`NextCast`, `CastContext`](#study-prediction-and-borrowed-powers) | `combat/` |
| Decaying mental strain, source-based damage immunity or shorter effects | [`Madness`, `DamageWard`, `EffectDuration`](#study-prediction-and-borrowed-powers) | `status/` |
| The enemy under the crosshair, everyone in a circle, the ground I aim at | [`Spells`](#1-spells-aiming-and-enemies) | `combat/` |
| A model that flies and hits things (dagger, bolt, shell) | [`Shot`](#2-shot-a-model-that-flies-and-hits) | `combat/` |
| A model with an animation of my own that hits what it reaches | [`AnimatedShot`](#animatedshot-a-model-that-hits-along-its-own-animation) | `combat/` |
| 5, 4, 3, 2, 1 on the screen and then something happens | [`Countdown`](#3-countdown) | `combat/` |
| A small clock next to the hotbar ("Revive 27s") | [`HudTimer`](#hudtimer-a-small-clock-next-to-the-hotbar) | `combat/` |
| Fog over one player's view (the distance and the sky lost in a colour) | [`FogVeil`](#fogveil-fog-over-one-players-view) | `combat/` |
| A player sees no further than so many blocks, whoever lives beyond only an outline (a price paid in sight, eyes taken, a dark that milk does not wash off) | [`SightLimit`](#sightlimit-they-see-no-further-than-this) | `combat/` |
| A small counter next to the hotbar ("[sigil] Order 4/9") | [`HudCounter`](#hudcounter-a-small-counter-next-to-the-hotbar) | `combat/` |
| A row of small pictures over the hearts (seven stars, charges as signs) | [`HudRow`](#hudrow-a-row-of-small-pictures-over-the-hearts) | `combat/` |
| A Pathway that grows in steps: write each step down once, and the hover text, the guide and a message on advancing all say it; numbers for each Sequence beside it | [`GrowthList`](#growthlist-what-changes-at-which-sequence) | `menu/` |
| Without cooldowns: nobody falls for the same hold, blindness or trick twice in a row | [`OnceBitten`](#oncebitten-not-twice-in-a-row) | `status/` |
| Locks in a victim that different abilities open for a while, and how many are open decides what you can do | [`Locks`](#locks-opened-one-by-one) | `status/` |
| Doorways that stand for a while and lead into each other, for people, creatures and shots, into other worlds too | [`Passages`](#passages-doorways-that-lead-into-each-other) | `combat/` |
| Nobody near a holder does something unless they let them: teleport, summon, hide, open doors | [`Permissions`](#permissions-not-unless-you-let-them) | `combat/` |
| Lights that go out for a while and burn again by themselves (torches, lamps, glowstone, the torch in a hand), and how light it is where somebody stands | [`LightsOut`](#lightsout-lamps-that-go-out-for-a-while) | `combat/` |
| A creature that only some players see and can touch: wandering spirits, a ghost for its murderer | [`SeenBySome`](#seenbysome-there-for-some-and-for-nobody-else) | `status/` |
| A line drawn with the eyes, and what it has crossed: a pencil, a cut as long as a glance | [`Stroke`](#stroke-a-line-drawn-with-the-eyes) | `combat/` |
| The next ability somebody uses comes to nothing, or everything they have used lately | [`Unspoken`](#unspoken-the-next-ability-comes-to-nothing) | `combat/` |
| Blocks that only some see: a hidden chest, a door that is not there, a whole house | [`HiddenBlocks`](#hiddenblocks-blocks-only-some-can-see) | `combat/` |
| One effect that nobody has or gets round somebody for a while | [`EffectBan`](#effectban-an-effect-that-does-not-exist-here) | `status/` |
| What people did in a place, for whoever can look back | [`WhatHappened`](#whathappened-the-ground-remembers) | `combat/` |
| Water that rises on somebody and takes a sense with every step; Calm and Horror, for any Pathway | [`Tide`, `Moods`](#tide-and-moods-the-water-that-rises) | `darkness_pathway/` |
| A soul leaves the body and flies through walls; the first blow on the body brings it back | [`Elsewhere.roams`](#elsewhere-eyes-in-another-place) | `combat/` |
| A player looks and casts from another place or world while their body stays behind | [`Elsewhere`](#elsewhere-eyes-in-another-place) | `combat/` |
| Find the nearest of whatever somebody typed: a player, creature, thing, block, biome or structure | [`Whereabouts`](#whereabouts-find-it-by-its-name) | `combat/` |
| A display that only some players see | [`Eyes`](MODEL_FX.md#eyes-who-sees-it) | `particles/fx/` |
| Chests, hands, spots beside somebody, and how large a model has to be for a body | [`FxPlaces`](MODEL_FX.md#fxplaces-where-to-hang-it) | `particles/fx/` |
| Somebody wears the shape of a beast that gallops when they run and breathes when they stand | [`Gait`](MODEL_FX.md#gait-a-form-that-stands-walks-and-strikes) | `particles/fx/` |
| A thrown model that cannot miss | [`Eyes.homing`](MODEL_FX.md#eyes-who-sees-it) | `particles/fx/` |
| A mask, a smile or smooth skin that sits exactly on somebody's face, whoever they are, and nods with it | [`Eyes.onFace`](MODEL_FX.md#eyes-who-sees-it) | `particles/fx/` |
| All sounds of a Pathway registered in one line, without a list of names in Java | [`ModSounds.allOf`](#pathwaysounds-what-was-forgotten) | `sounds/` |
| A command that shows every look of a Pathway | [`FxGallery`](MODEL_FX.md#a-whole-pathway-of-models-modelshelf-fxgallery-shelfcheck) | `particles/fx/` |
| Ground that keeps doing something to whoever stands on it, worse the longer they stay (cursed land, a healing circle, an aura) | [`Zone`](#zone-ground-that-keeps-doing-something) | `combat/` |
| A hidden spot that springs once when an enemy steps on it (a snare, a mine, a rune) | [`Trap`](#trap-a-hidden-spot-that-springs-once) | `combat/` |
| A shell round a spot that enemies and their projectiles cannot cross, and that shelters allies inside (a dome of light, a barrier, a cage) | [`Dome`](#dome-a-shell-that-holds-a-line) | `combat/` |
| Whatever comes at someone never arrives: shots hang in the air before them, enemies crawl, blows do not land, until they strike back (a paradox, infinite distance) | [`HalfWay`](#halfway-what-comes-never-arrives) | `combat/` |
| A flat wall in the air that enemies and their projectiles cannot cross, either way (a gate slammed shut, a curtain of fire) | [`Wall`](#wall-a-flat-barrier-in-the-air) | `combat/` |
| Is this spot inside my zone? Keep some entities out of other players' zones | [`Zone.covers`, `Zone.addShelter`](#zone-ground-that-keeps-doing-something) | `combat/` |
| Anyone's domes at a spot or on a line, and turning one inside out against its owner | [`Dome.raisedAt`, `crossedBy`, `flip`](#dome-a-shell-that-holds-a-line) | `combat/` |
| Something one enemy carries for a while and then passes on to the nearest ones, stronger each time (a plague, a spreading curse) | [`Contagion`](#contagion-it-passes-from-one-enemy-to-the-next) | `combat/` |
| Something alive planted in a creature: it grows, acts on its host by itself, can be woken to do its worst, and leaps to somebody else when the host dies (secrets, parasites, seeds, living curses) | [`Implanted`](#implanted-something-alive-inside) | `status/` |
| A potion effect kept up for as long as something lasts | [`Spells.keepEffect`](#1-spells-aiming-and-enemies) | `combat/` |
| A line that keeps joining two moving things (thread, chain, beam) | [`SpellFx.tether`](#4-spellfx-looks-that-many-abilities-share) | `combat/` |
| Rings, warning circles, a burst of fire or of any color | [`SpellFx`](#4-spellfx-looks-that-many-abilities-share) | `combat/` |
| A wave that spreads and hits each enemy as it gets there | [`Spells.wave`](#1-spells-aiming-and-enemies) + `SpellFx.steadyRing` | `combat/` |
| Everyone the caster can see, or everyone in a cone | [`Spells.enemiesInSight`, `enemiesInCone`](#1-spells-aiming-and-enemies) | `combat/` |
| Teleport to where the caster looks | [`Spells.blinkSpot`](#1-spells-aiming-and-enemies) | `combat/` |
| Draw someone along a line to a point, fast and straight (a grappling line, a whip that yanks, a web pulling everyone in) | [`Reel`](#reel-drawn-along-a-line) | `combat/` |
| Travel inside something you throw and step out where it lands (merge with a flame, ride a bolt), straight or steered with your look | [`Transit`](#transit-travel-inside-a-shot) | `combat/` |
| A model that flies into an enemy and cannot miss | [`SpellFx.homing`](#models-on-an-entity) | `combat/` |
| Count hits, stacks or charges on an entity, and show them | [`Marks`](#marks) + [`SpellFx.overHead`](#models-on-an-entity) | `status/` |
| How deep one speaker's voice (or charm, or gaze) sits in a creature, 0 to 100, counted for each speaker, with stages, fading and "who has ever heard me" | [`Resonance`](#resonance) | `status/` |
| Mark who wronged you: guilt in stacks per accuser (3 at most, one wears off every 20 s), the most guilty in reach, and hear every change (accusations, a backfire, blame moved) | [`Guilt`](#guilt) | `item/artifacts/uniqueness/chaos_mist/` |
| Mark a mind (or power) as in disorder for a while, with who sowed it and what kind; hear every disorder laid (chaos that turns foes on each other, scrambles powers, bursts when they die) | [`Disordered`](#disordered) | `status/` |
| What an item is worth to someone who takes payment (rarity, money, Beyonder ingredients, enchantments, food, wear, prized things, rules of your own), and how many of a stack make a price | [`ItemWorth`](#itemworth) | `item/artifacts/uniqueness/chaos_mist/` |
| A deal with a mob paid in items: a truce, a hire or a bribe for a term, kept on both sides, broken by a hit; hear deals made, kept, broken and swindles | [`Contracts`](#contracts) | `item/artifacts/uniqueness/chaos_mist/` |
| "When a hit takes them below 40%": a blow that carries someone from at or above a share of their health to below it, alive (a cry for help, a last stand, a form that saves them) | [`HealthDrop`](#healthdrop-a-blow-that-takes-someone-below-a-share) | `combat/` |
| How far apart two beings stand in Sequence (a plain mob or a player with no Pathway counts as 10), and a strength that grows with the gap and falls when the other is stronger | [`SequenceGap`](#sequencegap-how-far-apart-in-sequence) | `combat/` |
| Would this melee swing be a vanilla critical hit (asked before it lands), and the crit multiplier, to make crits fizzle, heal or count | [`Crits`](#crits-was-that-swing-a-critical-hit) | `combat/` |
| A shot about to hit someone takes a new path instead (at another foe, or anywhere but back), out past their body at its old speed, never hitting them after | [`ShotTurn`](#shotturn-a-shot-that-takes-a-new-path) | `combat/` |
| A spoken order its target obeys, strains against (weaker, shorter) or defies, by the Sequence gap between speaker and hearer (Halt!, Silence!, an Edict that binds only those who heed it) | [`Command`](#command-a-spoken-order-obeyed-or-defied-by-sequence) | `combat/` |
| A question that fills a player's screen, with two to six answers and something for each (a sphinx, a bargain, a trial) | [`Riddle`](#riddle-a-question-that-wants-an-answer) | `combat/` |
| A mob comes to a player's side for a while and then walks off as itself, unharmed, and leaves them alone for a bit (a favour repaid, a hand for one fight) | [`HelpingHand`](#helpinghand-a-mob-at-your-side-for-a-while) | `combat/` |
| Act on every mob cast as it goes off (before and after the ability runs) | [`MobCasting.addWatcher`](BEYONDER_MOBS.md#for-code) | `blasphemy_slate/beyonder_mobs/` |
| A mark under someone that follows them (cursed, warded), changing as it grows | [`SpellFx.circleUnder`](#models-on-an-entity) | `combat/` |
| Put a ring or a field of things on uneven ground | [`Spells.groundNear`](#1-spells-aiming-and-enemies) | `combat/` |
| Make what already waits in a creature happen now (an old wound opens, ill luck strikes, its mind slips, sickness spreads), with new fates in one line | [`LatentFates`](#latentfates-what-already-waits-in-a-creature) | `combat/` |
| Two creatures change potion effects, all of them or a share, with nothing lost and nothing made longer (a swap of fates, a curse handed back) | [`EffectSwap`](#effectswap-two-creatures-change-effects) | `combat/` |
| Something played, danced or written in stages up to a finale, that a heavy blow or a silence breaks off | [`Performance`](#performance-played-in-stages-up-to-a-finale) | `combat/` |
| Who hears what someone says or sings: walls, water and deafness take from it, and it can sound from other mouths too (speeches, songs, orders, roars) | [`Voice`](#voice-who-hears-it) | `combat/` |
| Words over a speaker's mouth in the world, letter by letter, that everyone near reads | [`SpokenWords`](#spokenwords-words-over-a-mouth) | `combat/` |
| Something sung for as long as the singer likes: bars, a climax every round, stronger each time, two melodies at once | [`Song`](#song-bars-that-go-round) | `combat/` |
| "The longer I work on you, the worse it gets": threads one creature gathers of another's fate, that fray with time and can be used up | [`FateThreads`](#fatethreads-threads-of-a-creatures-fate) | `status/` |
| A condition laid on someone: "when it strikes me, the sky falls on it", with new halves in one line | [`FateWeave`](#fateweave-when-this-happens-then-that) | `combat/` |
| A dead body of the player left lying there, in their skin and armour, that mobs hunt instead of them and that can be destroyed | [`FalseBody`](#falsebody-a-dead-body-of-a-player) | `combat/` |
| "The world takes you for dead": no healing, no help, no blessings, its servants stand down, wild mobs lose it, weaker blows | [`DeclaredDead`](#declareddead-dead-to-the-world) | `status/` |
| Blind something (mobs too) | [`Blind`](#blind) | `status/` |
| An enemy that one player sees and that is not there (dreams, delirium, a mind being played with) | [`Phantoms`](#phantoms-enemies-that-are-not-there) | `combat/` |
| Make something take more damage for a while (a curse) | [`Vulnerable`](#vulnerable) | `status/` |
| Make a mob go after one chosen entity ("come at me"), or set mobs on each other | [`Taunt`](#taunt) | `status/` |
| Set two mobs on each other for a while and hear how it ended (one died, time ran out, they drifted apart); mobs that cannot fight walk over and hit | [`Feud`](#feud) | `status/` |
| Drag something under the ground and give it back | [`Burial`](#burial) | `status/` |
| Arms of the dead seize someone, drag them under, crush them there and fling out whoever lives (a finisher for marks) | [`DragUnder`](#dragunder) | `combat/` |
| Take max health away bit by bit and give it back the same way (a curse that eats someone's life, armor that feeds on its wearer), or for good, through death too, with a floor of your own | [`MaxHealthDrain`](#maxhealthdrain) | `status/` |
| Something that must be fed a kill every so often or it punishes its bearer, with warnings and a clock on screen | [`KillToll`](#killtoll) | `status/` |
| Let a player fly for a while | [`Flight`](#flight) | `status/` |
| Walls do not stop a player: they fly through solid blocks without becoming a spectator, and are put out safely when it ends (a shadow form, a ghost) | [`WallWalk`](#wallwalk) | `status/` |
| Carry a player fast along their look for a while, and know which enemies they passed (wings, a dive, a leap on the wind) | [`Glide`](#glide) | `status/` |
| Spread someone over many small bodies: blows kill those instead, and only the last one falling lets damage through (a bat swarm, a flock of paper birds) | [`Swarm`](#swarm) | `status/` |
| Something that sways, flows, trails or is written by hand and is there for as long as it lasts (cloth, hair, water, threads, figures behind a player), at the frame rate and with next to no packets | [`LiveLooks`, `LiveMesh`](#livelooks-shapes-the-client-builds-every-frame) | `particles/fx/` |
| Wings (or anything worn) that turn with the player | `ParticleShapes.modelOnTurning`, `FerryManFx.wings(sl, player, ticks, tag)` ([MODEL_FX.md](MODEL_FX.md)) | `particles/fx/` |
| A crown (or anything on the head) that looks where the head looks | `ParticleShapes.modelOnHead`, `FerryManFx.crown(sl, player, ticks, tag)` ([MODEL_FX.md](MODEL_FX.md)) | `particles/fx/` |
| Damage that lands on someone else, or is shared by a group (one fraction for all, or a rule of your own) | [`DamageLink`](#damagelink) | `status/` |
| "Is this harm a blow of its own, or only the echo of another?", so that two rules that answer harm with harm never feed each other | [`PassedOn`](#passedon-harm-that-is-an-echo) | `combat/` |
| Was it struck from behind? (a weak spot in the back, a guard that covers only the front) | [`Flank`](#flank-from-behind) | `combat/` |
| "Whoever jumps, strikes, heals, runs, eats...": what players and mobs do, told in one place, once for each time, and never what was only done to them (a law, a jinx, a witness) | [`Deeds`](#deeds-what-a-creature-does) | `combat/` |
| "It shall not jump again for ten seconds": somebody is kept from one deed, player or mob (a ban, a broken habit, a price) | [`DeedBans`](#deedbans-it-shall-not-do-that) | `combat/` |
| One hit on any of a group cut up evenly over all of them, made bigger on the way (a web of pain, a vortex) | [`DamageWeb`](#damageweb) | `status/` |
| "The next hit does not land, this happens instead" | [`Substitute`](#substitute) | `status/` |
| "My next normal hit is special" (a backstab, a charged blow) | [`EmpoweredHit`](#empoweredhit) | `status/` |
| Write down everything someone takes for a while, then hit them with all of it at once (a curse that comes due) | [`StoredDamage`](#storeddamage) | `status/` |
| No blow is felt for a while, a part of it comes due afterwards and never kills (a calm with a price, a borrowed minute) | [`Owed`](#owed-a-calm-that-has-its-price) | `status/` |
| Nothing heals them for a while (frostbite, a festering wound) | [`NoHeal`](#noheal) | `status/` |
| An open wound: damage once a second for a while, counted as the caster's (a chain of blood, claws, thorns) | [`Bleeding`](#bleeding) | `status/` |
| A rot that eats deeper every second until it is cleansed, and stops all healing after a while (corrosion, a curse that festers) | [`Corrosion`](#corrosion) | `status/` |
| A status of your own that every cleanse (and a milk bucket) takes off | [`Cleansing`](#cleansing) | `status/` |
| Part of someone's attacks go wide for a while (arrogance, a scrambled mind, smoke in the eyes) | [`Falter`](#falter) | `status/` |
| Who died near a spot lately, and raising them again as what they were (risen dead, a sentence carried out) | [`Fallen`](#fallen-the-dead-that-can-rise) | `combat/` |
| Who a player has touched lately (hit, cursed, chained), to reach them again anywhere in the world (a curse through a connection, a scrying) | [`Connection`](#connection) | `status/` |
| Lift loose things (dropped items, arrows, armor stands, boats) and throw them at enemies (a poltergeist, a puppeteer) | [`Hurled`, `Spells.looseThingsAround`](#hurled-loose-things-thrown) | `combat/` |
| Take over a mob | [`Marionette`](#marionette) | `status/` |
| Call up creatures that fight for you for a while, then vanish without drops (a door of summoning, risen dead) | [`Marionette.spawnSummon`](#marionette) | `status/` |
| Everyone in a circle, enemies and allies alike, or only the caster's side | [`Spells.livingAround`, `alliesAround`](#1-spells-aiming-and-enemies) | `combat/` |
| Make plants grow in a circle, as bone meal does | [`Spells.growPlants`](#1-spells-aiming-and-enemies) | `combat/` |
| Vanish: unseen, untargeted, unhurt | [`Concealment`](#concealment) | `status/` |
| Throw someone (or yourself) out of the world for a while: unseen, unhurt, unable to act, back where they left or where you say | [`Exile`](#exile) | `status/` |
| Leave your body and live inside a mob or a player, which carries you | [`Parasite`](#parasite) | `status/` |
| Cheat death once | [`DeathWard`](#deathward) | `status/` |
| Someone is killed and stays as a spirit for a while, then stands up again beside whoever, or wherever, I say; longer each time (a ghost, a soul kept in a lamp, a name still spoken) | [`Lingering`](#lingering-a-death-that-takes-a-while) | `status/` |
| Throw someone into the air without fall damage | [`FallGuard`](#fallguard) | `status/` |
| Hold in place, freeze | `Root`, `Freeze` (already there) | `root/` |
| Nothing roots or freezes someone while something is true (a body too dense to hold, a mind no word binds) | [`Root.addImmunity`, `Freeze.addImmunity`](#root-and-freeze-immunities) | `root/` |
| Less supernatural damage for a while, and blindness, nausea, roots, freezing and taunts shaken off | [`SupernaturalResistance`](#supernaturalresistance) | `status/` |
| A Beyonder's body: taller, more hearts, longer reach, faster swings, on while something is true | [`Physique`](#physique-a-beyonders-body) | `blasphemy_slate/beyonder/` |
| Rot: no healing, wither, weakness, armor and weapons wearing out, less maximum health (Twilight, a curse of age) | [`Decay`](#decay) | `status/` |
| Put something to sleep (wakes when hit, or deeply, or for good), or leave it limp and unwilling to fight | [`Slumber`](#slumber) | `status/` |
| Someone stands exactly as they stood, like a figure of stone, for as long as you say; a blow can shorten it (petrified, lost in thought) | [`Statue`](#statue-standing-as-it-stood) | `status/` |
| Make something afraid of one entity: a mob runs from it, a player is slowed and cannot sprint at it | [`Fear`](#fear) | `status/` |
| Hush an entity's power: no abilities for a player, no attacks at all for a mob | [`Silence`](#silence) | `status/` |
| Take an entity's luck: levels of Misfortune, and every second a mishap may befall it (a stumble, a fumble, a shot gone wide, a falling stone, a calamity) | [`Misfortune`](#misfortune) | `status/` |
| Luck, Hex (ill luck), Fortune and Misfortune bars on any creature: fill, spend, give away, react when one reaches a level, shown to the player | [`FortuneBars`](#fortunebars-luck-hex-fortune-and-misfortune) | `fate/` |
| A disaster on a creature (its Misfortune bar filled, or dropped on it by someone), built on the curse's mishaps; a mishap at a set level on anyone | [`FortuneDisasters`](#misfortune-disasters-wheel-of-fortune), `Misfortune.befall(victim, mishap, level, source)` | `item/artifacts/uniqueness/wheel_of_fortune/`, `status/` |
| A stroke of good fortune on a creature (its Fortune bar filled, or cashed in): a treasure chest, golden lightning on a foe, a blessing, a Beyonder ingredient, a helper, an experience shower, a lucky find, mending, a lucky streak; add your own to the pool | [`FortuneEncounters`](#fortuitous-encounters-wheel-of-fortune) | `item/artifacts/uniqueness/wheel_of_fortune/` |
| How dark is it for this entity (0..1), and night forced on a place or a body | [`Nocturnality`](#nocturnality) | `status/` |
| Nobody (or nobody outside) can pick these as an ability's target: a veil, a sealed world | [`Spells.addUnchoosableCheck`](#1-spells-aiming-and-enemies) | `combat/` |
| Keys that fall silent by a rule of your own (a place without gods, a Sequence too high) | [`Silence.addStop`](#silence) | `status/` |
| Let a player wear the Mythical Form of another Pathway for a while | [`LentForm`](#lentform-a-form-that-is-not-theirs) | `status/` |
| A power that works though the caster is silenced (a poem in the mind) | [`Silence.addCastsThrough`](#silence) | `status/` |
| "My next few hits are special" (a poison, holy oil, a concoction on the blade) | [`WeaponCoat`](#weaponcoat) | `status/` |
| Minds slide off you: mobs forget you and abilities cannot choose you, though you are seen and can be hurt | [`Unnoticed`](#unnoticed) | `status/` |
| A bigger body for a while, with more reach and step, and a madness that can break it (a giant, a titan) | [`GiantForm`](#giantform) | `status/` |
| A player takes another shape for a while: attributes and effects kept up while it lasts, flying, less damage taken, a beat of its own, a weakness after, a clean end on death, logout or a lost Pathway | [`Form`](#form) | `status/` |
| Armor that is not an item: less damage, a layer of absorption, no knockback (plates of light, a coat of silver) | [`ConjuredArmor`](#conjuredarmor) | `status/` |
| A weapon that is not an item: while it is drawn, the player's normal hits are its hits (a sword of light, claws of flame) | [`ConjuredWeapon`](#conjuredweapon) | `status/` |
| The light sources near a spot or near the crosshair, and whether a spot is in daylight | [`Spells.lightNear`, `lightAimed`, `inDaylight`](#1-spells-aiming-and-enemies) | `combat/` |
| The reflections (still water, ice, glass, polished metal) near a spot or near the crosshair | [`Spells.reflectionNear`, `reflectionAimed`, `isReflective`](#1-spells-aiming-and-enemies) | `combat/` |
| Is it a full-moon night? | [`Spells.isFullMoonNight`](#1-spells-aiming-and-enemies) | `combat/` |
| A hit that no shield, substitute or death ward stops | [`Spells.strikeThrough`](#1-spells-aiming-and-enemies) | `combat/` |
| A hit that nothing softens at all: no raised shield, armor, Protection or Resistance (a decree, an execution) | [`Spells.strikeTrue`](#1-spells-aiming-and-enemies) | `combat/` |
| The same against a player, where a totem or a ward may still answer | [`Spells.strikeWhole`](#1-spells-aiming-and-enemies) | `combat/` |
| "What is below a tenth of its health ends", a named death, a judge's stroke: with one set of rules for bosses, players, friends and the strong | [`Executions`](#executions-who-may-be-ended-outright) | `combat/` |
| Name the end of a creature that comes 30 seconds later (the Eternal Edict), with a price and a strength of your own | [`EternalEdictVoice`](#eternaledictvoice-an-end-named-by-something-else) | `eternal_edict/` |
| "Burns evil and undead" in one call | [`Spells.isEvil`](#1-spells-aiming-and-enemies) | `combat/` |
| Particles only one player sees (a trail for the hunter) | `ParticleShapes.spawnFor(viewer, particle, at, velocity)` | `particles/fx/` |
| A model only one player sees (an eye over what they watch) | `ParticleShapes.modelFor(viewer, model, at, yaw, pitch, roll)`, `modelOnFor(viewer, model, entity, offset, yaw, pitch, roll)` | `particles/fx/` |
| An outline round an entity that only one player sees (true sight, a hunter's quarry) | `SpellFx.markFor(viewer, entity, color, ticks)` | `combat/` |
| A sound only one player hears, one that goes with whoever it comes from (music played while walking), or one that is cut off before its end | [`SpellFx.soundFor`, `soundFrom`, `stopSoundFor`](#sounds-for-one-player) | `combat/` |
| A look that is drawn again and again until it ends, is broken off or its creature is gone; and small looks that come at most so often, or so many in a tick | [`Showing`](#showing-looks-that-go-on-and-looks-that-come-too-often) | `combat/` |
| See and count what a class of looks does without starting the game | [`tools/fx_stage`](#the-stage-looks-without-the-game) | `tools/` |
| A false death, a weave, three fates, the river, one of the three women...: a look of the Eternal Edict Pathway for something that is not the Pathway | `EternalEdictLooks` (its class lists them; none of them makes a sound) | `eternal_edict/` |
| Who is looking at a point or an entity, and a stare that has to be held (pictures that take whoever looks, "do not look at it") | `Gaze.looking`, `Gaze.lookingAt`, `Gaze.watchers`, `Gaze.stare` (see its class comment) | `combat/` |
| How far somebody has walked since you last asked (what hears every step, an eye that only sees what moves) | [`Paces`](#paces-every-step) | `combat/` |
| What has killed a player most often | [`Nemesis`](#nemesis-what-has-killed-them) | `combat/` |
| "I have studied you": levels one watcher builds on one enemy by keeping it in sight (it cannot hide, hits lead it and do more, it cannot teleport) | `Observation.watch`, `raise`, `level`, `spend`, `addListener` (see its class comment) | `status/` |
| A picture hung in the world that takes hold of the enemy who keeps it in view, fading over its life; or a field that works from the moment it hangs | `Painting.of(kind)...hang(owner, sl, spot, facing, max)`, `Painting.near`, `Painting.addStareRule` (see its class comment) | `combat/` |
| Take a hung picture down whole and hang it again later with the life it had left (folded, carried, rolled up) | `hung.age()`, `hung.takeDown()`, `Painting...aged(ticks)` (see `Painting`'s class comment), with a [`Scrolls` pouch](#scrolls) to carry it | `combat/` |
| One home ground per owner with a bonus inside it (cheaper casts, faster spirituality, an intruder alarm) | `Territory.at(ground, r)...open(owner, sl)`, `Territory.inside`, `Territory.addCostScale`, `Territory.addRegen` (see its class comment) | `combat/` |
| Between the Spirit World and reality: hidden, untouchable and flying until you act (any attack, item use or cast brings you back); an ally can go along; powers that can see it | `Phase.enter(entity, ticks, source)`, `Phase.bring`, `Phase.leave`, `Phase.addSeer`, `Phase.seenBy`, `Phase.addCastException` (see its class comment) | `status/` |
| Creatures carried in a place of one's own (a Dimension in the body, a menagerie): lodged by type, health and name, let out as summons that go back in if they live | `Hostel.lodge(player, mob, max)`, `Hostel.release(player, sl, feet, ticks)`, `Hostel.places`, `Hostel.count` (see its class comment) | `status/` |
| A revival nothing can dispel and no Decree against resurrection stops (a higher arrangement) | `DeathWard.armSealed(entity, ability, ticks, health, grace, onRevive)`, `DeathWard.isSealed` | `status/` |
| Do something a few ticks from now | `Later.run(sl, ticks, () -> ...)` (already there) | `combat/` |
| One key, many spells: a round menu where each has its own Sequence, cost and cooldown, and a sneak press casts the last pick again | [`AbilityWheel`](#abilitywheel-many-spells-on-one-key) | `menu/` |
| A Uniqueness's power that lasts as long as its key (R) is held, or grows with it | [`KeyHold`](#keyhold-the-uniqueness-key-held-down) | `item/artifacts/uniqueness/` |
| Every ability of every Pathway as a list, to pick one or cast one by its place | [`PathwayAbilities`](#another-pathways-abilities-listing-casting-and-stealing-them) | `blasphemy_slate/beyonder_characteristics/` |
| Cast an ability without its Sequence and without its cost | [`Beyonder.castUnbound`](#another-pathways-abilities-listing-casting-and-stealing-them) | `blasphemy_slate/beyonder/` |
| Let a player hold an ability that is not theirs, and take it from its owner meanwhile | [`StolenAbilities`](#another-pathways-abilities-listing-casting-and-stealing-them) | `blasphemy_slate/beyonder_characteristics/` |
| Something a Pathway always has from a Sequence on, with no key press (a potion effect, or code of your own once a second) | `SequencePassives` ([SEQUENCES.md](SEQUENCES.md#passives)) | `blasphemy_slate/beyonder/` |
| Damage that names no attacker (`damageSources().magic()`, an explosion or lightning with no owner) showing as the caster's damage number | `DamageFx.credit(player, target)` right before it ([DAMAGE_FX.md](DAMAGE_FX.md)) | `combat/` |
| Know an enemy better and better (0 to 100%, one gauge per caster): every hit on it grows stronger the more you know, and it fades when left alone | [`Study`](#study) | `status/` |
| Keep spells on paper: a pouch of scrolls, each one a stored cast that goes off for free when read; any spell can be one | [`Scrolls`](#scrolls) | `status/` |
| A drone, spirit, eye or robot that follows the caster and damages nearby enemies | [`FollowerSummon`](#followers-that-guard-the-caster) | `combat/` |
| A follower that is there for as long as something lasts (worn armor, a form), only goes after monsters, or marks what it hits | [`FollowerSummon.isActive` / `targets` / `onHit`](#followers-that-guard-the-caster) | `combat/` |
| A few bodies circling a player (stars, blades, motes) that each stop a projectile and come back, and strike enemies that come close | [`Orbit`](#orbit-bodies-that-circle-and-guard) | `combat/` |
| Launch one of those bodies yourself (a cluster flung, an asteroid thrown on a blow) and have it back later | [`Orbit.release`](#orbit-bodies-that-circle-and-guard) | `combat/` |
| The projectiles of the other side near a spot, to slow, stop, hang or bend them | [`Spells.hostileShotsAround`](#1-spells-aiming-and-enemies) | `combat/` |
| "Less each time": how often a player used something lately, as a multiplier (a story told too often, a trick that wears thin) | [`Tellings`](#tellings-less-each-time) | `combat/` |
| Ground (or an aura) where gravity is wrong: it pulls things in, presses them down, lifts and holds them, slows them | [`GravityField`](#gravityfield-gravity-gone-wrong) | `combat/` |
| More damage for a hit in the head, with sparks and a ding | [`Headshot`](#headshot-hits-in-the-head) | `combat/` |
| An instant beam at light speed that shows its line first and cannot be dodged once it fires, through one or everyone on it | [`Ray`](#ray-a-beam-at-light-speed) | `combat/` |
| Take every blessing and every ward off someone at once, or unmake a summon (a deletion, a word of unmaking) | [`Dispel`](#dispel) | `status/` |
| Nothing can hurt, choose or hold someone for a while, though they are seen, and what would have hurt them is added up | [`Invulnerable`](#invulnerable) | `status/` |
| "I have studied you": one caster's mark on an enemy for a while, its weakness, and every ability hit of theirs on it stronger (more again with the kind it is weak to) | [`Appraisal`](#appraisal) | `status/` |
| What something is weak to, as data: rules read from the top, the first that fits wins | [`WeaknessTable`](#appraisal) | `status/` |
| Someone cannot hide for a while: concealment, unnoticed and invisibility end and cannot take hold | [`Exposed`](#exposed) | `status/` |
| Someone deals less damage for a while, with everything (the other half of `Vulnerable`) | [`Enfeebled`](#enfeebled) | `status/` |
| A creature doubts that it exists: see-through, weaker, fading, and in the end it was never there. Friends who believe in it slow that down | [`Disbelief`](#disbelief-it-was-never-there) | `status/` |
| Someone is heavier or lighter for a while: pressed down, floating, lifted off the ground | [`Gravity`](#gravity) | `status/` |
| Someone is Heavy for a while: slowed, no jumping or flying, falling like a stone and hurt more by falls, its shots slowed | [`Weight`](#weight) | `status/` |
| Someone cannot be picked out from further than a few blocks: far mobs forget them, far abilities cannot choose them | [`Unreadable`](#unreadable) | `status/` |
| Build a creature that fights for you: a vanilla body of your choice, hidden under your model, with its own health, blow, size, timer, leash and a limit per owner (dolls, golems) | [`Construct.of(...).build(...)`](#construct) | `status/` |
| Is this made rather than born (golems, constructs, an ability's own creations)? | [`Construct`](#construct) | `status/` |
| No abilities for a while, but still melee: a player's keys refused, a mob's projectiles and special hits stopped | [`AbilityLock`](#abilitylock) | `status/` |
| Where abilities were cast lately (who, Pathway, Sequence, where) | [`Residue`](#residue-where-abilities-were-cast) | `combat/` |
| Every ability of every Pathway costs a player more or less while something lasts (an eroded mind, a blessing, a kingdom) | [`Spells.addCostScale`](#1-spells-aiming-and-enemies) | `combat/` |
| Every cooldown a player starts is longer or shorter while something lasts | [`Cooldowns.addScale`](#cooldowns-for-single-keys) | `combat/` |
| A Pathway's keys (or any keys) have no cooldown at all | [`Cooldowns.addFree`](#cooldowns-for-single-keys) | `combat/` |
| Where a player stood, and how hurt they were, a few seconds ago (a step back in time) | [`History`](#history-where-a-player-was) | `combat/` |
| A cooldown on a single ability key, with the "ready again in" message | [`Cooldowns`](#cooldowns-for-single-keys) | `combat/` |
| A cast's "can it be cast" checks in one chain (form, hidden, rested, free to move), the first refusal said once and kept on screen | [`CastCheck`](#castcheck-why-a-cast-is-refused) | `combat/` |
| The ally under the crosshair (a ward pinned on a friend) | [`Spells.aimAlly`](#1-spells-aiming-and-enemies) | `combat/` |
| Whoever is under the crosshair, friend or foe, or else the creature nearest to it in a narrow cone (giving something to whoever you look at) | [`AimCreature.pick`](#1-spells-aiming-and-enemies) | `combat/` |
| Make one mob forget one entity for a while: it drops it as its target and cannot pick it again (a word that makes a hunter lose you) | [`Forgotten`](#forgotten) | `status/` |
| Remember ONE target a player picked, under a name, for a while (a Convict, a quarry, the one memorized), and do something when it ends | [`Chosen`](#chosen) | `status/` |
| Seal one ability key of a player for a while, and know which keys they used last (a power stripped away) | [`KeySeal`](#keyseal) | `status/` |
| How much an entity is bending the order of things right now, as a score (hiding, wards, links, roots, puppets, recent casts) | [`Disorder`](#disorder-how-much-order-is-bent) | `combat/` |
| A rule of the world (gravity, knockback, fire, healing, projectiles, effects) stops holding round you, for your side or against your enemies | [`Abolish`](#abolish-a-rule-of-the-world-stops-holding) | `combat/` |
| Ground where Rules are in force for your enemies (no teleporting, hiding, stand-ins, revival, puppets, healing, shots, abilities, or a Reality that weakens magic), each broken Rule a counted Violation you punish | [`Decree`](#decree-ground-where-rules-are-in-force) | `status/` |
| Ground where only matter counts, for everyone: abilities are weak, steel is strong, no teleports, conjured things wither (an anti-magic field) | [`PlainField`](#plainfield-ground-where-only-matter-counts) | `combat/` |
| What everybody in a wide area takes for true for a while: whoever strikes is struck, nobody has allies, armour counts for nothing, nobody dies twice (a creed, an edict of peace, a blessed field) | [`Creed`](#creed-what-everybody-takes-for-true) | `combat/` |
| Hold an entity as a root would, without a root's timer or ring, while something says so (every `Root.has` check obeys) | [`Root.addHold`](#root-and-freeze) | `root/` |
| Tell an ability's hit (`Spells.strike...`) from a plain swing in a hurt event | [`Spells.isSpellHit`](#1-spells-aiming-and-enemies) | `combat/` |
| Make a zone last longer, or end every enemy zone near a spot (a Quell) | [`Zone.extend`, `Zone.closeNear`](#zone-ground-that-keeps-doing-something) | `combat/` |
| Move someone from here to there at once, asking whether they may (Teleport roots, Decrees), with the fall taken off; the wall in front and the far side of it | [`Teleport`](#teleport-from-here-to-there) | `combat/` |
| Every lock on someone springs open: roots, harmful effects, fire, control, and nothing of that kind takes for a moment (a lock picked, a mind shaken free) | [`Unbound`](#unbound) | `status/` |
| A few creatures "caught" by one player at once (at most 3), seen by them and their allies, needed by what comes next | [`Starlit`](#starlit) | `status/` |
| Places a player saved, to go back to (waypoints, recall points), kept through death | [`Anchors`](#anchors) | `status/` |
| Roots on someone last longer or shorter while something is true (feet no hold keeps for long) | [`Root.addDurationScale`](#root-and-freeze-immunities) | `root/` |
| Know when an ability's aiming was turned away from an Unreadable entity (turn the search back) | [`Unreadable.addTurnedAwayListener`](#unreadable) | `status/` |
| Teleport someone into another dimension; find a dimension's level from its name | [`Teleport.goTo`, `Teleport.levelNamed`](#teleport-from-here-to-there) | `combat/` |
| Decide whether a save from a killing blow may happen (never /kill, the void unless asked, a piercing strike, a uniqueness's own price, a Decree against it), put the player back at the health they had before the blow, and a short grace after | [`DeathSaves`](#deathsaves-the-rules-every-save-from-death-shares) | `combat/` |
| A recharging pool of uses kept in a uniqueness's saved state (3 figurines, one back every 45 s; 4 resurrections, all back after a day) | [`Charges`](#charges-a-recharging-pool-of-uses) | `item/artifacts/uniqueness/` |
| A boon that opens at a Sequence, without naming its uniqueness | [`SequenceGate`](#sequencegate-a-boon-gated-by-sequence) | `item/artifacts/uniqueness/` |
| Stand a player back up after a save from death: health to a share, harmful effects and fire off, the fall forgotten, a short grace, mobs drop them; a safe spot to come back at (not lava, not the void) | [`StandBack`](#standback-standing-back-up-after-a-save) | `combat/` |
| Let what was broken, blown up or burned down in the last day stand again | [`Unbroken`](#unbroken-it-had-never-been-broken) | `combat/` |
| How much somebody has suffered lately, or since the fight began, and what kinds of wounds these were (burnt, poisoned, a fall), whoever did it | [`Wounds`](#wounds-what-they-have-suffered) | `combat/` |
| Record a place under a name and let it stand somewhere else later, with everything in it, also when the real one is gone | [`KeptPlaces`](#keptplaces-a-place-recorded) | `combat/` |
| Put someone back as they were some seconds ago, or at a moment you marked: health, absorption, effects, fire, air, hunger (never their place or their items) | [`Rewind`](#rewind-a-moment-to-go-back-to) | `combat/` |
| Send an attack back at whoever made it: a shot turned round onto its shooter, a blow landing on the one who struck (no loops between two who both do it) | [`Graft`](#graft-an-attack-sent-back-at-its-sender) | `combat/` |
| What is about to hit someone, before it lands: shots on a collision course, bows drawn at them, burning creepers, unseen foes closing in; which side it comes from | [`Threats`](#threats-what-is-about-to-hit-someone) | `combat/` |
| What is this creature about to do? (strike, shoot, cast, burst, flee, heal, hide, guard), at whom, how soon, and what is the best answer to it | [`Intentions`](#intentions) | `combat/` |
| Whatever it has begun must come to nothing: a drawn bow, a spell half cast, a performance, a burning fuse | [`Intentions.breakOff`](#breaking-it-off) | `combat/` |
| How hard is the hit that is coming, how soon, and what share of the health left would it take? | [`HitForecast`](#hitforecast-how-hard-is-what-is-coming) | `combat/` |
| Is this foe getting away from me: running, driven off by fear, or suddenly elsewhere? | [`Escapes`](#escapes-is-it-getting-away-from-me) | `combat/` |
| Let one creature or one shot glow for one player alone | `EntitySight.show`, `extend`, `left` | `combat/` |
| Say the one thing that fits a creature best right now, and have it hit home (a taunt that does something); the same for praising a friend | [`Remarks`](#remarks) | `combat/` |
| Did it strike, shoot, miss or dig in the last few seconds? | [`Remarks.lately`](#what-it-did-lately) | `combat/` |
| Leap clear of a blow or a shot to a landing spot they fit in (never off a cliff or into a wall); a shot dodged once is not rolled again | [`Dodge`](#dodge-leap-clear-of-a-blow) | `combat/` |
| Is this a big hit (a floor and a share of max health); dust from the block underfoot ("the blow passes into the ground") | [`BigHits`](#bighits-is-this-a-big-hit) | `combat/` |
| Make a mob that chases someone give up and forget them, and not pick them again for a while (unless it recognizes them up close or they hit it); count how long each chasing mob has not seen them | [`LoseTrack`](#losetrack-a-mob-loses-track-of-its-target) | `combat/` |
| "It will not attack you unless you strike first": who struck a creature and when (per striker, saved with it), its kind nearby provoked too, forgiven by a truce | [`Provoked`](#provoked-who-struck-first) | `combat/` |
| Show one player (only) a mob's health over its head, without changing the mob's real name | [`HealthTags`](#healthtags-health-over-a-mobs-head-for-one-player) | `combat/` |
| Would a push of N blocks this way carry someone off an edge, or stop at a wall first? | [`EdgeGuard`](#edgeguard-would-this-push-carry-them-off-an-edge) | `combat/` |
| A hold built hit by hit that takes effect once nobody else hurts the target for a while (threads, a curse that sets, a mark that ripens); it loosens when others interfere and slips past a leash | [`Binding`](#binding-a-hold-built-hit-by-hit) | `combat/` |
| Marionettes in a named group with a cap of their own ("3 at most"), nearest first, released together | [`MarionetteGroup`](#marionettegroup-capped-marionettes) | `status/` |
| Is a player running from a fight right now (moving away from what hunts them, after a fight); who hunts them; which way they ran | [`Fleeing`](#fleeing-running-from-a-fight) | `combat/` |
| The mobs a player killed lately (kind, baby, held items), kept through death and restarts; a random one worth calling back | [`KillMemory`](#killmemory-the-mobs-a-player-killed) | `combat/` |
| A faint, see-through copy of a mob kind (or of a remembered kill) that fights for its master for a while and fades away | [`Projection`](#projection-a-see-through-copy-of-a-mob-that-fights-for-you) | `combat/` |
| Flames near a spot (fire, soul fire, a lit campfire), nearest first, and where to stand in one (a leap through fire, a fire that feeds you) | [`FireSpots`](#firespots-flames-near-a-spot) | `combat/` |
| A decoy that mobs go after instead of you: an invisible body under your model that taunts the mobs hunting you, and lets them go when it ends | [`Lure`](#lure-a-decoy-mobs-go-after) | `combat/` |
| The one mob a player is fighting right now (the one they hit, the one that hit them, or one hunting them), seen from their eyes | [`CurrentFoe`](#currentfoe-who-a-player-is-fighting) | `combat/` |
| An ability that uses up items from the inventory (paper, arrows, gold), creative players keep theirs | [`Supplies`](#supplies-items-an-ability-uses-up) | `combat/` |
| A price paid in hunger now (saturation first, then food), and what was missing on an empty stomach | [`HungerDrain`](#hungerdrain-hunger-taken-at-once) | `combat/` |
| A body that neither pushes nor is pushed: through crowds, nobody shoved aside (a ghost, a mist, a Spirit World walker) | [`NoPush`](#nopush-through-every-body) | `status/` |
| The safe landing within a radius that is furthest from every threat (reform away from your foes, a retreat) | [`SafeSpots.safest`](#safespotssafest-the-landing-furthest-from-danger) | `combat/` |
| A player turned to white mist for a while: untouchable, through every body, reforming where they look or wherever is safest; or only the look of it | [`MistForm`](#mistform-a-body-turned-to-white-mist) | `item/artifacts/uniqueness/chaos_mist/` |
| What anyone cast, where and when (any Pathway, keys and wheels); cast it again as a copy (Record, a mimic, a replay) | [`Casts`](#casts-who-cast-what) | `combat/` |
| Repeat a cast from other spots, weaker (afterimages, a projection, a mirror self); make a copy's hits land weaker | [`Echo`](#echo-a-cast-repeated-elsewhere) | `combat/` |
| A round place enemies cannot walk out of: stepping out of its edge brings them back in at the other side (a maze, a pocket world) | [`Enclosure`](#enclosure-no-way-out) | `combat/` |
| A lock that mends itself: no abilities and no teleports, and nothing that cleanses or frees opens it; seal an ally's connections so no enemy can pick them | [`Seal`](#seal) | `status/` |
| Turn a creature into a small wind-up toy for a while: a quarter of its size, slow, a fifth of its damage | [`Toy`](#toy) | `status/` |
| Nothing can Starlit these | [`Starlit.addImmunity`](#starlit) | `status/` |
| A wheel entry that Record, Replication and the echoes never copy | `AbilityWheel.notCopyable()` ([Casts](#casts-who-cast-what)) | `menu/` |
| Take one ability out of somebody and give it to a player for good or for a while: a Beyonder mob loses it for good, a player gets it back | [`Devoured`](#devoured-abilities-eaten-from-others) | `combat/` |
| Take away the one trick of an ordinary creature (a creeper cannot burst, an enderman cannot teleport), and let a player use it | [`MobTricks`](#mobtricks-what-an-ordinary-creature-can-do) | `combat/` |
| Entries on a wheel that only one player has | [`AbilityWheel.guests`](#guests-entries-for-one-player) | `menu/` |
| Real blocks gone for a while and then back, thousands at once without a stutter, and never lost, not even in a crash (a place that is eaten, a crater, a door that is not there) | [`EatenBlocks`](#eatenblocks-blocks-that-are-gone-for-a-while) | `combat/` |
| The blocks of another place, or of another world, stand here for a while (or for good), and then everything is as it was | [`BorrowedBlocks`](#borrowedblocks-another-place-is-here) | `combat/` |
| Take what somebody holds or wears; a creature loses it, a player has it back in a moment, whatever happens | [`Confiscated`](#confiscated-out-of-their-hands) | `combat/` |
| Nothing of somebody's can be stolen, swapped, shared or possessed; or somebody is cut off from master, servants and pack | [`Ties`](#ties-what-binds-somebody) | `status/` |
| Somebody whom chance favours: every roll between them and an enemy is made twice and the better one counts | [`Leaning`](#leaning-chance-is-on-their-side) | `combat/` |
| Take everything that flies at somebody (arrows, fireballs, blasts, lightning, breath, beams, abilities of any Pathway) for a while, and know what it was, how strong, and whose | [`Maw`](#maw-an-open-mouth) | `combat/` |
| Ask whether a blow was something thrown from afar or a sword, and which ability it came from | [`Maw.recognise`, `Maw.castOf`](#maw-an-open-mouth) | `combat/` |
| Find out which sounds of a Pathway were forgotten: a name the code plays that does not exist, a missing file or subtitle, one that is not sent as far as it could be heard | [`PathwaySounds`](#pathwaysounds-what-was-forgotten) | `sounds/` |
| Keep what somebody swallowed as morsels, each of a kind, with room for so many: spit them out, digest them, or let too many go off inside (a Pathway that eats, an artifact that drinks fire, a bag of storms) | [`Stomach`](#stomach-swallow-spit-digest) | `combat/` |
| The way to the nearest village, fortress, stronghold... for a memory, a compass, a prophecy, without the server standing still | [`StructureFinder`](#structurefinder-the-way-to-a-structure) | `combat/` |
| An item in the air that nobody holds: a sword that fights by itself, a tool that works alone, what a thief holds up | [`LooseItem`](#looseitem-an-item-nobody-holds) | `combat/` |
| Somebody grows younger step by step: smaller, weaker, a Beyonder loses a Sequence each time, and all of it comes back exactly | [`Unborn`](#unborn-younger-step-by-step) | `status/` |
| An attack comes to life and changes sides: an arrow turns round and hunts its archer, a flame becomes a small creature that fights for you, a sword bites the hand that holds it | [`BornAttack`](#bornattack-an-attack-comes-to-life) | `combat/` |
| A vehicle with seats: whoever calls it drives, friends get in, it climbs and runs over enemies (a carriage, a sled, a beast with a howdah) | [`Coach`](#coach-a-vehicle-with-seats) | `mount/` |
| A place that looks different to everybody in it: other ground, trees, plants, sky and water, and no block is touched | [`Scenery`](#scenery-a-place-that-looks-different) | `combat/` |
| Can this block be shown in place of that one without anybody falling through or getting stuck | `Scenery.sameToTheTouch(real, seen)` | `combat/` |
| A place that is a world of its own: who is inside and who is outside do not see, find, strike or hunt each other | [`Seclusion`](#seclusion-a-world-of-its-own) | `combat/` |
| Small places outside of the world that stay for good: a room behind a door, the inside of a bottle | [`Pocket`](#pocket-and-transplant-places-outside-of-the-world) | `combat/` |
| Two pieces of the world change places, chests and creatures too: a place into a bottle and out again | [`Transplant`](#pocket-and-transplant-places-outside-of-the-world) | `combat/` |
| What a world remembers about somebody while they are away | `OwnerNotes.of(server, "my_rooms", owner)`, `put(...)` | `combat/` |
| Change what is written, in the chat, on signs, in books | [`Written`](#rules-of-one-line) | `combat/` |
| A question a player answers when they have time, without a screen in the way | [`Asked`](#asked-a-question-that-waits) | `menu/` |
| Nights without a moon, whatever asks for a full one | `Moonless.forNights(server, 8)` | `combat/` |
| An egg somebody lays somewhere and comes back out of when they are killed: a phoenix nest, a spare body, a phylactery. It has health, and enemies can break it | [`Hatchery`](#hatchery-an-egg-to-come-back-from) | `combat/` |
| Whoever should be dead stays on their feet for a few more seconds, and lives if somebody heals them in that time (a last stand, a surgeon's work, a rage that does not notice) | [`StandsOn`](#standson-dead-but-still-on-their-feet) | `status/` |
| A second pool next to spirituality for a Pathway (life, blood, faith, heat): a cap by Sequence, a counter by the hotbar, what fills it, how it leaks, what pays when it is empty | [`Reserve`](#reserve-a-second-pool) | `combat/` |
| A creature that takes after another one, serves its parent and grows up: a child, a homunculus, a brood. Of a player it has the face, of a Beyonder the Pathway. Some can be kept for good | [`Offspring`](#offspring-it-takes-after-another-and-grows-up) | `combat/` |
| Step into a block of some kind (a tree, a rock, a mirror, a bookshelf), unseen and out of reach, and go from there into another one | [`HidesIn`](#hidesin-inside-a-block-of-a-kind) | `status/` |
| Hold somebody before you by the collar: what comes from the front hits them instead of you. Then let go, throw them, or they tear free | [`HeldShield`](#heldshield-a-body-held-before-you) | `combat/` |
| A marked circle that creatures can step into and not out of, for as long as half an hour: a pen, a magic circle, a trap that waits | [`Captives`](#captives-in-but-not-out) | `combat/` |
| Small lasting changes to a body, good or bad, lent for a while or given for good: climbs walls, burns in the sun, is knocked back twice as far (a dish, a mutation, a curse, a blessing) | [`Traits`](#traits-small-changes-to-a-body) | `status/` |
| A rule of the world is missing in a place, or for one being: fire does not burn, wounds do not close, shots never arrive | [`Absence`](#absence-a-rule-is-missing) | `combat/` |
| It is night (or neither day nor night) for someone or in a place, for everything in the mod that asks | [`Nocturnality.addSkyRule`, `Nocturnality.isNight`](#small-additions-around-absence) | `status/` |
| Nobody of a kind can teleport, not even what ignores roots | [`Teleport.addStop`](#small-additions-around-absence) | `combat/` |
| Someone's shots cannot miss for a while | [`Shot.addSure`](#small-additions-around-absence) | `combat/` |
| End every Abolish or plain field that someone keeps up | [`Abolish.closeAll`, `PlainField.closeAll`](#small-additions-around-absence) | `combat/` |

All of it runs on the server. `sl` is the `ServerLevel` your ability method gets.

---

## The shape of an ability

Every key press calls the ability method of **every** Pathway class, so each one starts by checking that the player follows its Pathway. After that: check the Sequence, check that the cast makes sense, take the cost, do it.

```java
private static final String PATHWAY = "My Pathway";             // the exact name the player's Pathway is set to

public static void myPathwayIceLance(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
    if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return;
    if (!Beyonder.hasSequence(player, 7)) return;               // needs Sequence 7 or a stronger one (a lower number)

    LivingEntity target = Spells.aimEnemy(player, sl, 24);      // who am I looking at?
    if (target == null) {
        player.sendSystemMessage(Component.literal("No one stands before you."));
        return;                                                 // nothing spent
    }
    if (!Spells.paySpirituality(player, 800)) return;           // says "Not enough spirituality." by itself

    if (player.isShiftKeyDown()) {
        // sneak cast
    } else {
        Spells.strike(player, target, 20f);
    }
}
```

`SoulCore` and `Beyonder` are in `blasphemy_slate/beyonder/`. Sequences, what each one can pay for and the Sequence every existing ability needs are in [SEQUENCES.md](SEQUENCES.md); add a new ability to its table.

Then add it to the handler for its key (`network/SKeyPressAbilityOneUsed` through `SevenUsed`) with a static import and one call next to the other Pathways.

```java
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.MyPathway.myPathwayIceLance;

myPathwayIceLance(player, level, serverLevel, false);
```

Give it a line in `PathwayAbilities.ALL` too (the same name and Sequence), so that it can be listed and stolen.

A new Pathway also goes into `SequenceCommands.PATHWAYS`, so that `/beyonder pathway` offers its name. `RedPriestPathway.java` is the smallest Pathway class to copy: one ability, and a list at its top of every place the next one touches.

Two habits worth keeping:

- **Check first, pay after.** A cast that cannot work (no target, no room) should cost nothing.
- **Use chat for feedback the player may need to read later** (`player.sendSystemMessage`).

### Hold-to-charge abilities

To charge an existing or new key ability, add two durations in ticks after its cast callback in `PathwayAbilities.ALL`. The first duration is for the normal form and the second is for the sneak form. A duration of zero casts on press. For example, Cull uses `40, 0` so Cull builds charge for two seconds and Fireball casts on press.

Pass the key handler's `AbilityCharge charge` parameter to your ability method. Use `charge.ticks()` for effects at specific hold durations or `charge.progress()` for scaling from zero to one. Keep direct casts such as borrowed powers callable with `AbilityCharge.NONE`.

```java
// In the key handler
myPathwayIceLance(player, level, serverLevel, false, charge);

// In the ability, after the usual target and cost checks
float damage = 20f + 20f * charge.progress();
Spells.strike(player, target, damage);
```

The server measures the hold and keeps the form selected on press. The ability runs once on release, aims and pays at that point, and can build charge up to its configured duration.

For a hold with recurring payments and automatic release, pass an `AbilityCharge.Rule` for each form. Flesh Bomb uses `new AbilityCharge.Rule(120, 40, 1500)` for normal and `AbilityCharge.Rule.INSTANT` for sneak. The server takes one installment on press and another at each 40-tick boundary, including tick 120. It fires once on manual release, at the cap, or at the last paid tier if the next payment fails. Cancelling the input discards the hold and keeps installments already spent.

In the metered ability, use `charge.payBase(player, baseCost)` at the normal payment point. This records a funded key cast and charges the usual base cost for a direct or borrowed cast. Use `charge.ticks() / rule.intervalTicks()` for whole paid upgrades and `charge.progress()` for continuous effects.

### Read-only pathway ability guides

The bare `/beyonder` command looks up the current pathway in `AbilityGuide.PATHWAYS`. To add a guide, register the pathway name and a supplier of an `AbilityGuide`. The server sends the pathway and current Sequence. The client builds the sections from the cards in declaration order and resolves the viewer’s key bindings. See `DemonessGuide` for a complete kit.

Give each card a short gameplay summary and a detailed hover description. Use the existing GUI texture path relative to `textures/gui/`, without the extension. A plain `Card` describes a single key, sneak variant or passive. Use the factories for combos and wheel entries so cost, cooldown, Sequence, slots and charge rules follow the cast definition.

```java
Card.combo("Combos", frostCombo, "ability_menus/my_pathway/frost",
        "Catch two enemies in a ribbon of ice.", "Roots both enemies for 2s.");
Card.wheel("Silk", 4, silkWheel.entry("snare"),
        "Lay a web that catches passing enemies.", "Roots each enemy for 2s.");
```

### Ability key combos

Define each combo alongside its pathway's abilities and include it in `AbilityCombos.ALL`. A definition specifies the pathway, stable key, name, required Sequence, input style, two ability slots, spirituality, cooldown in ticks, and a prepare callback. See [RedPriestPathwayCombos.java](../src/main/java/net/lukario/circleofinevitability/blasphemy_slate/beyonder_characteristics/red_priest/RedPriestPathwayCombos.java) for working examples.

```java
new Combo(PATHWAY, "my_pathway_frost_trap", "Frost Trap", 7,
        Input.CHORD, 1, 3, 600, 80, MyPathway::prepareFrostTrap)
```

Use `Input.CHORD` for two overlapping presses in either order and `Input.SEQUENCE` for a released first tap followed by the second press. Slots follow the player's ability key bindings. Combos use the normal forms and work when the player meets the configured Sequence.

The prepare callback checks the target and returns a `Runnable` that performs the effect, or returns `null` to refuse the cast. It should leave the world untouched until the effect runs. The key handler checks both slots, pays once, and applies the combo cooldown on success. Unmatched inputs fall back to the original ability, including its charge duration.

For a charged chord, use the `Combo` constructor that takes a metered `AbilityCharge.Rule`, a charge-feedback callback, and a three-argument prepare callback. The combo cost is the initial payment. The rule sets the cap, interval and subsequent installment cost. The server starts timing when the second key completes the chord. It pays once per interval, shows feedback on each payment, and fires once when either key is released, the cap is reached, or another installment is unaffordable. The prepare callback receives the paid charge and the caster’s aim at release. The shared handler records the cast and starts its cooldown on success. See `DemonessCombos` for Obsidian Lance.

Profane Presbyter uses both input styles. At Sequence 7, press slots 1 and 3 together for Hangman's Snare. It reveals and roots the strongest enemy within 24 blocks for 3 seconds, costs 900 Spirituality, and has a 6-second cooldown. At Sequence 6, tap and release slot 2, then press slot 4 within the 8-tick combo window for Choir of Flesh. After a 1-second warning, the target and enemies within 6 blocks receive Weakness II for 5 seconds. It costs 1,500 Spirituality and has an 8-second cooldown.

Five more Profane Presbyter combos use the same slot bindings. All times below assume 20 server ticks per second.

| Technique | Unlock | Input (slots) | Effect | Base cost / cooldown |
| --- | --- | --- | --- | --- |
| Carrion Bell | Sequence 7 | 2 + 3 together | Set a bell on the ground within 20 blocks. The first enemy within 1.5 blocks rings it. Enemies within 6 blocks glow for 3 seconds and are pulled once. One bell can wait up to 20 seconds. | 800 / 8s |
| Crimson Tithe | Sequence 6 | Tap 1, then press 4 | Mark an aimed enemy for 5 seconds. The next Flesh Bomb blast that damages it heals you for a quarter of the health and absorption it actually lost, up to 6 hearts. Another caster's blast cannot collect your mark. | 900 / 10s |
| Shepherd's Passage | Sequence 5 | 3 + 5 together | Aim at an enemy within 16 blocks. A whisper sounds behind it four ticks before you step through. If the landing closes during the whisper, the cost and cooldown are returned. The cast checks the footing, room for your body, world border and teleport restrictions before payment. | 1,800 / 10s |
| Black Procession | Sequence 4 | 4 + 6 together | Black ribs erupt on the ground 3, 6 and 9 blocks ahead, a quarter-second apart. Each lifts nearby enemies. An enemy in overlapping eruptions takes the 32 damage once. | 3,600 / 12s |
| Trinity Refrain | Sequence 3 | Tap 5, then press 7 | For 5 seconds, your next normal Whispers, Shadow Binding or Flesh Bomb leaves an afterimage. Eight ticks later it repeats the original cast with half damage and shorter control or Wither duration. A bomb uses its original aim, radius and paid charge. | 7,500 / 18s |

A bomb counts as a cast when it fires. To echo a six-second bomb, start holding slot 4 and activate Refrain during the charge. To collect a Tithe on a fully charged bomb, you can mark the target after the projectile sticks and before its fuse runs out.

| Flesh Bomb hold (slot 4) | Total base Spirituality spent | Center damage | Blast radius |
| --- | ---: | ---: | ---: |
| Tap | 1,500 | 36 | 4 blocks |
| 2 seconds | 3,000 | 72 | 5 blocks |
| 4 seconds | 4,500 | 108 | 6 blocks |
| 6 seconds (automatic release) | 6,000 | 144 | 7 blocks |

Damage increases at each payment. Radius grows smoothly while holding. Shift + slot 4 casts Flesh Cloak on press.

---

## 1. Spells: aiming and enemies

`Spells` answers the questions every ability asks.

Who can be **picked** as a target (by `aimEnemy`, `enemiesInSight` and the aiming of `aimFrom` / `aimGround`) is `Spells.canBeChosen(chooser, target)`: not someone `Unnoticed`, and not someone an `addUnchoosableCheck` rule hides. What hits an area still catches them.

```java
Spells.addUnchoosableCheck((chooser, target) -> MyVeil.covers(target) && !MyVeil.covers(chooser));   // once, in a static block
```

(`chooser` is null when the caller does not say.) Servant Of Concealment uses it for Secret Concealment, the Concealed World and the Servant of Concealment's presence.

```java
LivingEntity target = Spells.aimEnemy(player, sl, 24);            // the enemy under the crosshair, or null
Vec3 spot = Spells.aimGround(player, sl, 24);                     // the ground being aimed at
for (LivingEntity enemy : Spells.enemiesAround(player, sl, spot, 4)) {
    Spells.strike(player, enemy, 12f);
    Spells.push(enemy, spot, 0.9, 0.4);
}
```

| Call | What you get |
|---|---|
| `aimEnemy(player, sl, range)` | The enemy the player is looking at (not through walls), or `null`. It passes over one whose mind is concealed (`Unnoticed`), as do `aimFrom`, `aimGround` and `enemiesInSight` |
| `aimAlly(player, sl, range)` | The ally the player is looking at (not through walls), or `null`: the caster's side (`isFriend`: team mates, pets, marionettes, summons), never the caster. For a ward pinned on a friend, a blessing, a step back sent to someone else |
| `AimCreature.pick(player, sl, range, halfAngle)` | Any creature, either side: the one under the crosshair, else the one nearest the crosshair within `halfAngle` degrees and `range` blocks (in sight). Never the caster, an armor stand, a spectator or one `canBeChosen` hides. `AimCreature.inCone` is the cone part alone. The Wheel of Fortune's Give away aims with it (16 blocks, 20 degrees) |
| `aimPoint(player, sl, range)` | Where the crosshair ends: on the first block in the way, else `range` blocks out |
| `aimGround(player, sl, range)` | The ground being aimed at. Under the first enemy in the way, if there is one. Aimed at the open sky, with no ground within 24 blocks below, it is a point in the air |
| `aimFrom(player, sl, from, range)` | The direction from `from` to what the crosshair is on. For things thrown from a hand or by a summon standing beside the player: thrown along the plain look direction they land a step to the side |
| `groundAt(player, sl, point)` | Top of the blocks under a point |
| `enemiesAround(player, sl, center, radius)` | Every enemy whose body is within `radius` of a point |
| `livingAround(player, sl, center, radius)` | Everything alive there, enemies and allies alike (not the caster, spectators or armor stands): a sight that sees all, a splash that hurts some and heals others |
| `alliesAround(player, sl, center, radius)` | Only the caster's side there: team mates, pets, marionettes and summons. The caster is not in it |
| `growPlants(player, sl, ground, radius, spots)` | `spots` random places in the circle grow as if bone-mealed (crops ripen, saplings grow, grass flowers). Call it every second for a garden. Returns how many grew |
| `enemiesOnLine(player, sl, from, to, grow)` | Every enemy the line passes through, nearest first. `grow` makes the line fatter |
| `enemiesInSight(player, sl, range, halfAngle)` | Every enemy the caster can see: within `range`, at most `halfAngle` degrees from the crosshair (45 is about the whole screen), not behind blocks. Nearest first |
| `enemiesInCone(player, sl, from, direction, range, halfAngle)` | Every enemy in a cone from any point along any direction (a breath, a roar out of a summon's mouth). Walls do not matter. Nearest first |
| `wave(player, sl, ground, radius, ticks, height, enemy -> ...)` | A wave spreading from a spot: runs your code once for each enemy, at the moment the wave gets to it. Draw it with `SpellFx.steadyRing` and the same radius and ticks |
| `blinkSpot(player, sl, range)` | Where the player's feet go to be at what the crosshair is on: on the ground they aim at, in front of a wall, or out in the open air. Never inside a block. `null` if there is no room |
| `groundUnder(player, sl, entity)` | The ground an entity stands on or hangs just above: where spikes or hands for it should appear |
| `groundNear(player, sl, spot, reach)` | The ground at a spot whose height you only roughly know: the top of the blocks within `reach` above or below it, or `null` (a cliff, a pit, open air). For a ring or a field of things on uneven land |
| `spotAround(center, yaw, distance)` | The spot `distance` blocks from a point the way `yaw` looks. For rings: `spotAround(center, yaw + i * 360f / count, radius)` |
| `firstEnemyOnLine(...)` | The nearest of those, or `null` |
| `isEnemy(player, other)` | The rule itself (see below) |
| `isFriend(player, other)` | The caster's side (the caster too), judged as if nobody were concealed: for a wall that must keep hidden enemies out as well (`!isFriend`) |
| `isEvil(entity)` | Undead, every monster (`Enemy`), and what an `addEvilCheck(entity -> ...)` rule names. For "burns evil and undead" |
| `canBeChosen(entity)` | `false` for one an ability may not pick as its target (an `Unnoticed` mind) though it is there. The aiming above already asks it; ask it yourself when you pick a target another way |
| `strikeThrough(player, target, damage)` | Like `strike`, but no `Dome` shield softens it, no `Substitute` takes it and no `DeathWard` saves from it (none of them is used up). `isPiercing(entity)` is `true` while one lands: a shield or ward of your own should let it through too |
| `pierce(target, true)` ... `pierce(target, false)` | The same for a blow that is already on its way (an ordinary swing): call it as the blow comes, and take it back when it has landed |
| `strikeTrue(player, target, damage)` | Like `strikeThrough`, and nothing softens it either: a raised shield is dropped first, and the target loses what the hit comes to after the damage events (bonuses such as `Vulnerable` or a Pathway's might, the target's own Pathway defenses) with nothing taken off by armor, Protection, Resistance or absorption hearts. Something that cancels the hit outright (`Concealment`, `Exile`, a `Falter` miss) still stops it. Decree (`DukeOfEntropySovereign`) |
| `strikeWhole(player, target, damage)` | A `strikeTrue` that whatever saves from death may still answer: nothing softens it, but a `Substitute`, a `DeathWard` or a totem has its say. For harm past armor to a player, who can always still be saved ([`Executions`](#executions-who-may-be-ended-outright)) |
| `strikeStill(player, target, damage)` | A `strike` that does not push. For what hurts every second in a place (cold, fire, a battlefield): with ordinary strikes a few beats of it carry everybody out of there |
| `isSpellHit(entity)` | `true` while any of the three strikes above is landing on it. Such a hit looks like a player's attack to the game; this tells it from a swing in a hurt event (an Imperative: Reality halves only abilities) |
| `cleanse(entity)` | Every harmful potion effect off, the fire out, and every status that listens to [`Cleansing`](#cleansing) (Corrosion, and any of your own) |
| `lightNear(sl, center, radius, minLight)` | The blocks giving off at least `minLight` light (torch 14, lantern and glowstone 15) within `radius` (8 at most: every block is looked at), nearest first |
| `lightAimed(player, sl, range, around, minLight)` | The light source nearest to what the crosshair is on, within `around` of it, or `null` |
| `inDaylight(sl, pos)` | `true` by day for a spot under the open sky: sunlight as a light source |
| `isReflective(sl, pos)` | `true` for a block that shows a reflection: still water at the surface (a source block with no water on top), ice of every kind, glass and glass panes (stained and tinted too), and blocks of polished metal (iron, gold, unweathered copper, netherite, diamond) |
| `reflectionNear(sl, center, radius)` | The reflective blocks within `radius` (8 at most, as for `lightNear`), nearest first |
| `reflectionAimed(player, sl, range, around)` | The reflection nearest to what the crosshair is on, within `around` of it, or `null`. The crosshair stops on still water here, so looking at a lake finds the lake |
| `looseThingsAround(player, sl, center, radius)`, `isLoose(player, entity)` | The things within `radius` a power could lift and throw (combat/Hurled), nearest first: dropped items, projectiles (flying or stuck in a wall), armor stands, and boats, minecarts and the like that nobody rides. Never anything alive or a block; things already being thrown are left out |
| `isFullMoonNight(sl)` | `true` at night when the moon is full: the world's first night and every eighth after it (`MOON_DAYS`). Counted from the world's age, so sleeping through a night or `/time set` does not move it |
| `clearStart(player, sl, wanted)` | `wanted`, or just in front of the wall if a wall is between it and the player's eyes. For things that appear beside the player |
| `clearLine(player, sl, from, to)` | `true` when nothing solid is between two points |
| `freeSpotNear(player, sl, from, direction, distance)` | A spot to blink to: about `distance` blocks from `from`, in or near `direction`, where the player fits. `null` if walled in |
| `fits(player, sl, feet)` | `true` if the player's body fits with their feet there. Check it before a teleport |
| `strike(player, target, damage)` | Damage from the player that always counts, even right after another hit. The target becomes "what the player last hit", which marionettes and tamed wolves go after |
| `push(target, from, strength, lift)` | Throws the target away from a point |
| `pull(target, to, maxSpeed, lift)` | Drags it toward a point, slowing as it gets there. Call it every couple of ticks for a steady pull |
| `keepEffect(entity, MobEffects.X, amplifier, ticks)` | A potion effect you put on again and again while something lasts (a zone, an aura, a beam). It leaves the effect alone while more than half of `ticks` is left, so wither and poison keep hurting (started afresh every few ticks they never would), and it never replaces a stronger effect by a weaker one |
| `cleanse(entity)` | Removes every harmful potion effect and puts out fire |
| `harmfulEffects(entity)` | The harmful effects on it right now |
| `paySpirituality(player, cost)` | Takes the spirituality (after every `addCostScale` rule) and returns `true`. If there is too little it takes nothing, tells the player and returns `false` |
| `addCostScale(player -> 1.5f)`, `costFor(player, cost)` | A rule, once in a static block, for what every ability of every Pathway costs a player now (1.5 = half again, 0.8 = 20% less); rules multiply. `paySpirituality` and the wheels (their check, their price and the cost under each icon) ask it; a stolen cast is never scaled. The Paragon's Eroded, Enlightenment, Enlightenment Aura and Mechanical Heaven |
| `addMoveImmunity(entity -> ...)`, `cannotBeMoved(entity)` | A rule, once in a static block: while it says true, `push` and `pull` leave that entity where it is (and every field, wave and shove built on them, `GravityField`'s lifting too). The Condenser's Dense Body, Heavybringing and Neutron Star |
| `hostileShotsAround(player, sl, center, radius)` | The projectiles in flight within `radius` of a point that are not the caster's side's (one with no owner counts; one lying still or stuck in a wall does not). For a field that slows them, stops them, makes them hang or bends them in: the Condenser's Time Dilation, storm, Gravity Authority and Singularity |
| `isBoss(entity)`, `holdLength(target, ticks)` | A boss: the dragon, the wither, the warden, an elder guardian, or anything with more than `BOSS_HEALTH` (150) maximum health. `holdLength` is the shared rule for how long a hold lasts: `BOSS_HOLD` (half) on a boss, `PLAYER_HOLD` (70%) on a player, all of it on anything else. For lifts, cages, voids, freezes in time |
| `sound(sl, at, SoundEvents.X, volume, pitch)` | A sound at a spot |
| `casterStillHere(player, sl)` | `false` once the player died, left or changed dimension. Check it in the later steps of a spell |
| `yawOf(direction)`, `flatLook(player)`, `rightOf(player)`, `turned(direction, degrees)`, `UP` | Directions. `turned` is how you make a fan of projectiles |
| `turnToward(from, to, maxDegrees)` | `from` turned toward `to` by at most that many degrees, up and down too. Call it every tick to steer something that cannot turn on the spot: `heading = Spells.turnToward(heading, player.getLookAngle(), 12)` |

**Who is an enemy.** Anything alive except: the caster, what the caster rides or owns (pets, tamed horses), the caster's marionettes, team mates, personal friends added with `/friend add <player-name|mob-uuid>`, armor stands, spectators and whoever is concealed. Personal friendship is one-way and saved by UUID across death and reloads; `Spells.isFriend`, enemy targeting and support helpers respect it. Marionettes also spare their master's friends. Adding a mob does not change its own AI or allegiance.

If a new Pathway has summons of its own, teach the rule about them once (for example in a `static { }` block of its class), and every spell built on `Spells` leaves them alone:

```java
Spells.addAllyCheck((caster, other) -> MySummons.belongsTo(other, caster));
```

---

## 2. Shot: a model that flies and hits

For thrown daggers, bolts, shells, cards. You describe it once, like a `ModelFx`, and fire it from an ability.

**The model's top (up in Blockbench) must be its front.** A dagger is modelled standing on its handle, tip up.

```java
private static final ModelFx KNIFE_MODEL = ModelFx.of("my_pathway/knife")
        .pivot(8, 8, 8).glow().spin(30f);                // spins around its own length as it flies

private static final SlashFx KNIFE_STREAK = SlashFx.line("slash/smooth")
        .color(0xA0C0E0FF).core(0xE0FFFFFF)
        .width(0.12f).taper(SlashFx.Taper.COMET);

private static final Shot KNIFE = Shot.of(KNIFE_MODEL)
        .speed(3.0)              // blocks per tick
        .range(32)               // how far it flies if nothing is in the way
        .width(0.4)              // how close its path must pass to an enemy's body to hit it
        .tip(0.5)                // blocks from the model's pivot to its tip (see below)
        .trail(KNIFE_STREAK)     // a streak along its path
        .stick(40);              // stays stuck in a block it hits for 2 seconds
```

In the ability:

```java
Vec3 hand = Spells.clearStart(player, sl, player.getEyePosition().add(Spells.rightOf(player).scale(0.35)).add(0, -0.25, 0));
KNIFE
        .onHit((target, at) -> Spells.strike(player, target, 12f))
        .onEnd((at, hitBlock) -> {
            if (hitBlock) Spells.sound(sl, at, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.4f, 1.8f);
        })
        .fire(player, sl, hand, Spells.aimFrom(player, sl, hand, 32));
```

| Option | What it does |
|---|---|
| `Shot.of(model)` | A shot that looks like this `ModelFx`. Give it a model without keys of its own (`.spin(...)` is fine) |
| `.model(other)` | Another look for the same shot (bigger, tinted...) |
| `.speed(blocksPerTick)` | 1 = 20 blocks a second |
| `.range(blocks)` | How far it flies when nothing stops it |
| `.width(blocks)` | How fat its path is. `0.3` to `0.5` for small things, more for big shells |
| `.tip(blocks)` | Distance from the model's pivot to its front end, at the scale you play it. With it, the tip stops at the target. Without it, the pivot does, and the model ends up half inside the wall |
| `.pierce()` | Flies through every enemy on its path (each is hit once) instead of stopping at the first |
| `.windup(ticks)` | Appears and hangs in the air this long before it leaves |
| `.stick(ticks)` | Stays stuck in the block it hits. A model with `.spin(...)` stops turning there |
| `.trail(line)` | A `SlashFx.line` drawn along its path as it flies |
| `.onHit((target, at) -> ...)` | Runs for each enemy it reaches, when it gets there |
| `.onEnd((at, hitBlock) -> ...)` | Runs where its flight ends. `hitBlock` is `true` on a block, `false` on an enemy or at the end of its range. This is where an explosion goes |
| `.fire(player, sl, from, direction)` | Fires it. Returns how many ticks from now its flight ends |

Every method returns a new copy, like `ModelFx`. `KNIFE.range(12)` on its own line does nothing; fire the result.

**A fan of them:**

```java
Vec3 look = Spells.aimFrom(player, sl, hand, 32);
for (int i = 0; i < 5; i++) {
    double turn = (i / 4.0 - 0.5) * 40;                  // 5 knives spread over 40 degrees
    KNIFE.onHit((target, at) -> Spells.strike(player, target, 12f))
            .fire(player, sl, hand, Spells.turned(look, turn));
}
```

**An exploding shell:** hit in `onHit`, splash in `onEnd` (see `airCannon` in `MiracleInvoker.java`).

**How it works.** The whole flight is worked out the moment it is fired: where the first block is and which enemies are on the path. The model is told to fly exactly that far and the hits are delivered with `Later.run` when it gets there. An enemy that moved more than about 2 blocks off the path by then is missed. A mob that walks *into* the path after the shot was fired is not hit, so keep shots fast (2 blocks per tick or more).

### AnimatedShot: a model that hits along its own animation

A `Shot` flies in a straight line at one speed. When the model should do more than that (hover and turn before it leaves, swell up, start slowly, fly in a curve) you animate the `ModelFx` with keys as always, and an `AnimatedShot` plays it and hits whatever the model reaches.

**The model's front (north in Blockbench) faces the target.** In its keys, `forward(...)` is "toward what was aimed at"; `up(...)` and `right(...)` are across it.

```java
// 1. the animation, like any other ModelFx
private static final ModelFx SPEAR_MODEL = ModelFx.of("my_pathway/spear")
        .pivot(8, 8, 8).glow().lifetime(80).fade(0, 4)
        .during(8, 50, ModelFx.pose().spin(360), ModelFx.Ease.IN_OUT)        // turns once, standing on its end
        .during(50, 60, ModelFx.pose().pitch(90), ModelFx.Ease.IN_OUT)       // tips over: the point looks forward
        .during(64, 76, ModelFx.pose().forward(26f), ModelFx.Ease.IN);       // and flies

// 2. what kind of shot it is
private static final AnimatedShot SPEAR = AnimatedShot.of(SPEAR_MODEL)
        .width(0.6)              // how close its path must pass to an enemy's body to hit it
        .tip(1.8)                // blocks from the model's pivot to its front end
        .pierce();               // goes through enemies instead of stopping at the first
```

In the ability:

```java
Vec3 from = Spells.clearStart(player, sl, player.position().add(0, 2.2, 0));     // above the caster's head
SPEAR
        .onHit((target, at) -> Spells.strike(player, target, 40f))
        .fire(player, sl, from);                                                 // at what the crosshair is on
```

Something that bursts on the first thing it meets is the same without `.pierce()`, with the blast in `onStop`:

```java
SKULL.onStop((at, hitBlock) -> {
            for (LivingEntity enemy : Spells.enemiesAround(player, sl, at, 4.5)) Spells.strike(player, enemy, 30f);
            SpellFx.fireBurst(sl, at, 4.5);
        })
        .fire(player, sl, from);
```

| Option | What it does |
|---|---|
| `AnimatedShot.of(model)` | A shot that looks and moves like this `ModelFx` |
| `.model(other)` | Another model for the same shot |
| `.width(blocks)` | How fat its path is |
| `.tip(blocks)` | Distance from the model's pivot to its front end, at the scale you play it. With it the point reaches the enemy and the wall; without it the pivot does |
| `.pierce()` | Goes through enemies (each is hit once) instead of stopping at the first |
| `.throughBlocks()` | Blocks do not stop it |
| `.anyDirection()` | Also hits while it moves sideways or backward (a blade that swings round, something that comes back) |
| `.onHit((target, at) -> ...)` | Runs for each enemy it reaches, at that moment |
| `.onStop((at, hitBlock) -> ...)` | Runs where it is stopped: by a block, or by the first enemy when it does not pierce. The model is already gone |
| `.onExpire(at -> ...)` | Runs when the animation ends and nothing stopped it |
| `.onMove(at -> ...)` | Runs every tick it flies, with where it is: a trail of particles, a hum. Not while it hovers, turns on the spot or draws back. The first time it runs is the moment it is let fly, so that is where a "whoosh" goes |
| `.fire(player, sl, from)` | Plays it aimed at what the crosshair is on, up and down too. Returns how many ticks the animation lasts |
| `.fire(player, sl, from, direction)` | The same along a direction of your own |
| `.ticks()`, `.reach()` | How long the animation lasts, and how far forward its front end gets |

Every method returns a new copy, like `Shot`.

Good to know:

- **Nothing names a tick.** It asks the model where it is (`ModelFx.poseAt`) every tick from the first to the last. Change the keys, the timing or the lifetime of the model and the hits follow by themselves.
- **It only hits while it moves forward.** Hovering, turning on the spot and drawing back before a throw hurt no one. `.anyDirection()` switches that off.
- **It is stopped by blocks and by the first enemy**, and its model is taken away at that moment. It does not need a tag from you for that: every shot gets its own.
- **It is aimed once, when it is fired.** A model cannot be turned after it appeared, so one that hovers for 3 seconds still flies at what the crosshair was on when the key was pressed.
- It sees enemies that walk into its way while it flies, which a `Shot` does not.
- The model's own turning (`pitch`, `spin`...) is only for the look. What counts for the hits is where its pivot goes.

---

## 3. Countdown

Big numbers in the middle of the player's screen, then something happens.

```java
Countdown.seconds(5)
        .colors(0xE8C872, 0xD83A4A)                      // the numbers, and the last one (the "1"). 0xRRGGBB
        .onSecond(left -> Spells.sound(sl, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.6f - left * 0.2f))
        .keepWhile(() -> target.isAlive() && player.distanceToSqr(target) < 32 * 32)
        .onFinish(() -> Spells.strike(player, target, 60f))
        .onCancel(() -> player.sendSystemMessage(Component.literal("It slipped away.")))
        .start(player);
```

| Part | What it does |
|---|---|
| `Countdown.seconds(n)` | A countdown from `n`. Nothing happens until `.start(player)` |
| `.color(rgb)` / `.colors(rgb, lastRgb)` | Color of the numbers; the second form gives the final "1" its own |
| `.silent()` | Counts without showing numbers (when the ability shows a picture instead) |
| `.onSecond(left -> ...)` | Runs each time a number shows: `n`, ..., 2, 1 |
| `.onTick(ticksLeft -> ...)` | Runs every tick while it counts |
| `.keepWhile(() -> ...)` | Checked every tick. The moment it is `false`, the countdown is cancelled |
| `.onFinish(() -> ...)` | It reached 0 |
| `.onCancel(() -> ...)` | It stopped early: `keepWhile` failed, the player died or left, or `Countdown.cancel(player)` |
| `.start(player)` | Starts it |

`Countdown.isRunning(player)`, `Countdown.ticksLeft(player)` and `Countdown.cancel(player)` work from anywhere.

Good to know:

- A player has **one countdown at a time**. Starting another cancels the one that is running. If your ability should not interrupt itself, begin with `if (Countdown.isRunning(player)) return;`.
- Build a new one for every cast. Do not keep one in a constant: it holds its own count.
- It is not saved. A server restart in the middle of one simply drops it.

### HudTimer: a small clock next to the hotbar

A word and the time that is left, to the right of the hotbar: `Revive` over `27s`. For anything that runs for a while and that the player should be able to keep an eye on: a ward, a buff, a transformation, a cooldown.

```java
HudTimer.show(player, "my_pathway_ward", "Ward", 600, 0x9CFFD2);     // 30 seconds, in this color (0xRRGGBB)
HudTimer.hide(player, "my_pathway_ward");                            // it ended early
```

- The first text is its **name**. Showing a timer whose name is on screen already starts it again (new time, new word), so call `show` again to make it longer. Timers with different names stand above one another. Start the name with your Pathway.
- It only **shows** time. It counts down on the player's screen by itself and goes away at 0, and nothing happens when it does. What the time is for is yours to do (`DeathWard`, `Flight`, `Zone`, `Later.run`...). Remember to `hide` it when the thing ends early.
- Its last five seconds are red. Under a minute it reads `27s`, from a minute on `1:05`.
- Only that player sees it. It is gone when they log out.

`Countdown` or `HudTimer`? `Countdown` is loud, sits in the middle of the screen and runs your code at the end. `HudTimer` is quiet, sits by the hotbar and only shows.

### FogVeil: fog over one player's view

The game's own distance fog, brought nearer and given a colour, sky and all. Only that player sees it, and it costs nothing to draw, so it carries a thick fog that particles alone cannot.

```java
FogVeil.show(player, 0xC4C5CC, 5, 52, 30);      // clear for 5 blocks, nothing left to see at 52, for 30 ticks
FogVeil.lift(player);                           // before its time
```

- It rolls in and lifts over a second and a half. For a fog that lies somewhere, show it once a second, for a little longer than that, to whoever stands in it (`ChaosMistPathwayFxHighest.fogBeat`: its owner sees farther than the enemies).
- It is dark at night, never thins a thicker fog (Blindness, Darkness), and is not seen under water. One veil at a time: the newest.
- `FogVeil.show(player, "my_dark", rgb, near, far, ticks)` and `FogVeil.lift(player, "my_dark")` give yours a name. Veils of different names lie side by side: the one that ends nearest is seen, and the next one shows again when it lifts. Use a name when yours must not be wiped away by somebody else's weather.

### SightLimit: they see no further than this

A rule about sight for one player: past so many blocks the world is dark (or any colour), and if you like, whoever lives beyond shows through it as an outline and nothing more.

```java
SightLimit.set(player, "my_blindness", 3, 0x000000, 80);          // nothing past 3 blocks, black, for 4 seconds
SightLimit.set(player, "my_eyeless", 16, 0x0A0C14, 40, 48);       // past 16 only outlines, up to 48. Again each second to keep it
SightLimit.lift(player, "my_eyeless");                            // before its time
if (SightLimit.of(player) < 8) return;                            // how far they see now (Double.MAX_VALUE: no limit)
```

- Every limit has a name. The nearest one holds, with its outlines or without, and when it ends the next shows again: a short darkness inside a long half-blindness undoes nothing.
- It is no potion effect. Milk and cleansing do not end it, and a Pathway that nothing can blind is not spared it. For blindness that can be cured, and for mobs, use [`Blind`](#blind).
- Outlines give nothing away that open eyes would not have seen: not the invisible, not the concealed, not who is behind a wall. They are `combat/EntitySight`'s, looked for twice a second.
- Only the viewer sees it. Their aim, and the mobs, do not care. It rolls in and lifts softly (`FogVeil`), is not seen under water and is not saved.

Used by The Fate Spindle: Blind Musician and Eyeless.

### HudCounter: a small counter next to the hotbar

A picture, a word and a number out of a cap, to the left of the hotbar: `[sigil] Order 4/9`. For anything a Pathway counts and the player should keep an eye on, when a number reads better than a row of pictures (the Duke Of Entropy's standing orders, charges, stacks).

```java
HudCounter.show(player, "my_pathway_charges", "my_pathway/charge", "Charges", 3, 5, 0xE0B04A);   // picture under textures/gui/, "" = none
HudCounter.hide(player, "my_pathway_charges");
```

- The first text is its **name**: showing it again with the same name updates it, so call `show` whenever the number changes. Counters with different names stand above one another. Start the name with your Pathway.
- `max` 0 or less shows the number alone (`Charges 3`). The color is the number's (0xRRGGBB); the word is grey.
- It stays until you `hide` it or the player logs out. It only **shows**: what the number does is yours.
- `HudTimer` is on the right of the hotbar and counts down by itself; `HudCounter` is on the left and changes only when you send it.

### HudRow: a row of small pictures over the hearts

For whatever reads better as a row of signs than as a number: seven stars for seven authorities, three broken chains out of five, the last four powers somebody used.

```java
HudRow.show(player, "my_pathway_chains", 11, "my_pathway/chain_broken", "my_pathway/chain_broken", "my_pathway/chain");   // pictures under textures/gui/, "" = a gap
HudRow.hide(player, "my_pathway_chains");
```

- The first text is its **name**: showing it again replaces it, so call `show` whenever one of the pictures changes. Several rows stand above one another, the oldest lowest.
- The number is how large each picture is drawn, in screen pixels (the hearts are 9). 32 pictures at most.
- One picture can be larger or smaller than the others: `"my_pathway/moon_7@16"` is drawn 16 pixels wide, the row is as high as its largest and the others stand in its middle.
- It stays until you `hide` it or the player logs out. The seven stars of the Door pathway (`DoorHud.stars`) and the moon with its five points of the new Darkness (`DarknessHud.emblem`) are of these.

---

## Works: whatever somebody has set up

Fields, laws, creeds, abolished rules, domes, walls and cages in one list, for a power that does not care which of them it meets.

```java
for (Works.Work one : Works.near(sl, at, 24, owner -> Spells.isEnemy(player, owner))) one.endWork();
Works.Work aimed = Works.aimed(player, sl, 48);   // the one you look at or stand in; null: none
aimed.reading().favour(player);                   // it stays, but harms its maker's side and spares yours
aimed.reading().except(player);                   // it stays as it is, only this one it does not know
Works.closeOf(enemy);                             // everything this one has set up is over
Works.add(sl -> MyThing.standing(sl));            // a new kind of work: implement Work, act inside reading.during(owner, ...)
```

Used by the Black Emperor's Let It Fall Apart, Twist the Rule, Strike It Out and Out of All Order.

## LateImage: seen where they were

`LateImage.show(player, 40, 900)`: for 45 seconds everybody sees and hears the player where they were 2 seconds ago, and blows go for the picture. `isShown`, `end`.

## OwnTime: time goes on for them

`OwnTime.add(one -> ...)` once, in a static block. Whatever stops, turns back or loops the time of others asks `OwnTime.has(one)` and leaves them out.

## GrowthList: what changes at which Sequence

How the abilities of a Pathway grow, written down once: one line for each step. The hover text of a wheel entry, the field guide and the chat message on advancing all read it from here, and the numbers that change with the Sequence stand beside the words.

```java
static final GrowthList GROWTH = GrowthList.of("Door");                       // the Pathway's exact name
static { GROWTH.grow("blink", "Blink").at(4, "Your next cast costs a quarter less.").at(2, "You stay and fight in both places."); }
```

```java
.description(player -> GROWTH.describe("blink", "You are somewhere else.", sequence))     // adds what it has and the next step
GROWTH.hasForm("blink", sequence)           // has it taken at least one step
GROWTH.stepsAt(4)                           // everything that changes at Sequence 4
```

On advancing the player reads the list of what has just changed by itself: a list made with of(...) needs nothing else. A number for each Sequence:

```java
static final GrowthList.Numbers DAMAGE = GrowthList.from(9, 4, 6, 8, 11, 15);   // at 9, 8, 7, 6 and 5; stronger ones keep the last
DAMAGE.at(sequence)
```

## OnceBitten: not twice in a row

OnceBitten: nobody falls for the same thing twice in a row. For a Pathway without cooldowns: whatever holds, blinds or fools somebody does nothing to the same one for a while after it has ended. Works on players and mobs:

```java
if (OnceBitten.safeFrom(target, "door/freezing")) return;            // it is still on its guard
OnceBitten.bitten(target, "door/freezing", hold, 120);               // held for 'hold' ticks now, and safe for 6 seconds after that
OnceBitten.ticksLeft(target, "door/freezing")                        // how long still, the hold itself included (0: not at all)
OnceBitten.forget(target)                                            // milk
```

The name says which trick it is: two tricks with two names never know of each other. While a hold is still running the same one does not take either. Not saved.

## Locks: opened one by one

Locks: every living thing is shut with a handful of locks, and an ability opens one of them for a while. Different deeds open different locks, and how many stand open at once decides what can be done to it: "three are control, seven leave it helpless". Which locks there are is an enum of yours, so any Pathway can have its own set:

```java
static final Locks<Authority> LOCKS = Locks.of(Authority.class);
boolean sprang = LOCKS.open(player, target, Authority.DOOR, 300);       // for 15 seconds; true if it was shut until now
LOCKS.isOpen(player, target, Authority.DOOR)                            // opened by this player
LOCKS.isOpen(target, Authority.SPACE)                                   // opened by anybody
LOCKS.openedBy(player, target)      LOCKS.open(target)                  // the set of those that are open
LOCKS.shut(player, target, MyLock.DOOR)                                    // only this one
LOCKS.shut(player, target)          LOCKS.shut(target)                  // all of them, of one opener or of everybody
for (Locks.Pair<Authority> one : LOCKS.pairs(server)) ...               // who has what open in whom, for looks and effects
```

Every opener has locks of their own in a victim. What an open lock does is yours: ask from your events. The Door Pathway's seven (door_pathway/DoorLocks) are the example to copy. Not saved. Call sweep now and then (pairs does it by itself).

## Permissions: not unless you let them

Permissions: what nobody near you does unless you let them. For an authority, a rain that belongs to somebody, a king's peace.

```java
static final Permission RAIN = Permissions.of("Tyrant", "rain", "Rain")     // Pathway, id for the command, title
        .heldFrom(1)                              // the Sequence it begins at (default 2)
        .says("Nobody near you ...")              // the hover text
        .reach(sequence -> 48)                    // default 32 at 2, 64 at 1, 128 at 0
        .allowed(() -> Config.rainPermission)     // the server's switch (default: always)
        .shows(holder -> ...)                     // a look when they open their list
        .creatures();                             // creatures of that Pathway hold it too (default: only players)

LivingEntity holder = RAIN.over(enemy);           // whose permission this one would need here; null: nobody's. over(enemy, there): there as well
RAIN.holds(player)      RAIN.binds(holder, one)   // reach does not count in these two
RAIN.underOf(friend)    RAIN.shelters(friend)     // the holder they stand under: themselves, or a friend of Sequence 0 in reach
RAIN.keepsOff(one, by)                            // they are sheltered, and 'by' is bound
RAIN.bound(player, sl)                            // everybody it binds now
```

WHO IS BOUND: hostile creatures, whatever hunts the holder, other Beyonders and players who are no friends; nobody of a stronger Sequence, nobody in creative, and not somebody who holds the same one at the same Sequence. A Permission does nothing by itself: ask it where the thing happens. `/beyonder permission` lists and switches it at once; its icon is `textures/gui/ability_menus/<pathway>_pathway/permission_<id>.png`. Used by the Door Pathway (`DoorPermissions`).

TAKEN AWAY. `Permissions.takeAway(who, ticks)`: none of their Permissions works for so long, whatever they switch on (`isTakenAway`). `isSwitchedOn(who, permission)` is their own switch, taken away or not; `isOn` asks both. Used by the Fool's Lend a Concept.

## Passages: doorways that lead into each other

Passages: doorways that stand somewhere for a while and lead into each other. Whoever walks into one comes out of another, and shots, potions and thrown items fly through as well. For doors of light, mirrors, burrows, a row of standing stones.

```java
private static final Passages.Kind DOORS = Passages.kind("my_doors")
        .lasts(400)                                  // ticks each stands (default 400)
        .most(owner -> 3)                            // so many at once for an owner; one more, and the oldest goes
        .health(owner -> 20)                         // damage until it breaks (default 0: nothing breaks it)
        .carries((door, one) -> ...)                 // on top of its rules: false, and this one cannot use it (default: everybody)
        .turnsEnemyShots(owner -> true)              // an enemy's shot comes out facing whoever shot it, and is the owner's now
        .onPass((door, who, exit) -> ...)            // somebody has come through (exit is null when it leads somewhere fixed)
        .look(new Passages.Look() { ... });          // what is seen: each part is optional
Passages.Passage door = DOORS.open(player, sl, feet, yaw);
DOORS.open(player, sl, feet, yaw).leadsTo(otherLevel, there)     // always out there instead, in another world too
Passages.of(player, "my_doors")          // theirs that stand now, the oldest first
door.close()    Passages.closeAll(player, "my_doors")    door.damage(8, attacker)
```

WHERE ONE COMES OUT. The owner and their friends: the one nearest to where they look, the newest if none is in view. It glows for them before they go (Look.glows, every 10 ticks). An enemy: the one farthest from the owner. A friend's shot: as its shooter would. With a single passage and nowhere it leads, nothing happens. Whoever has just come out, or stood there when it opened, has to step away first. Somebody a Teleport root or a Decree holds does not come through.

It stands upright: a frame 1.2 wide and 2.2 high at 'feet', facing 'yaw'. Hit it with a blow at thin air (combat/AirSwings) or a shot to break it. It ends when its owner dies, leaves or changes world (.staysWithoutOwner() to keep it). Not saved. The Door Pathway's standing Doors (door_pathway/StandingDoors) are the example.

## Elsewhere: eyes in another place

Elsewhere: a player's eyes are in another place for a while, in another world too, and their body stays behind. They look round there and cast from there as if they stood there; nobody there sees them and nothing there can touch them. For a veil that shows a far place, a crystal that looks through somebody's window, a dreamer who walks. (The detached camera is for views near the body: it only sees what is loaded around it, and nothing is cast through it unless its ability says so.)

```java
Elsewhere.look(player, otherLevel, there)            // feet; a free spot near it is found
        .lasts(600)                                  // 30 seconds (default)
        .endsOn(player -> player.getLastClientInput().jump())      // default: the jump key
        .onBack(() -> ...)                           // once, however it ends
        .go();                                       // false: they cannot go now
Elsewhere.isAway(player)      Elsewhere.ticksLeft(player)      Elsewhere.home(player)       // where the body stands
Elsewhere.back(player);
```

WHAT STAYS BEHIND is a likeness of them that stands there (combat/FalseBody): creatures that hunted them go for it, and whoever strikes it strikes them. What it has lost they have lost when they are back, and when it falls they are back at once. While away they cannot walk, strike or use things. A death, a logout or a stopped server brings them home (the place is saved with them). Used by the Door Pathway's Dimension Sight and Peephole.

A SOUL THAT WALKS: with `.roams(blocks)` they are not held at the spot. They fly from there, through walls too, at most so far.

```java
Elsewhere.look(player, level, player.position()).roams(96).lies().wakesWhenStruck().go();     // the first blow on the body ends it
        .body(kit -> kit.onBeat(body -> ...))        // more for the body: anything a FalseBody can
        .survives(player -> true)                    // the body fell: true = they live on, with a fifth of their health
Elsewhere.wakeHere(player);                          // they come to where their eyes are, and the body is gone
Elsewhere.body(player)                               // what stands or lies for them, or null
```

Used by the Darkness Pathway's Walk in Dreams.

## SeenBySome: there for some and for nobody else

SeenBySome: a creature that is there for some players and for nobody else. A wandering spirit, a ghost only its murderer sees, a guide only the lost one follows. For everybody else it has no body, no name and no sound, no ability picks it, and their blows and shots go through it.

```java
SeenBySome.kind("my_pathway_ghost", 40, player -> isMedium(player), (eyes, ghost) -> MyFx.ghost(eyes, ghost, 44));       // once, in a static block
        // 40: how often its look is drawn again (ticks); let the look last a little longer. eyes: exactly those who see it now
SeenBySome.make(mob, "my_pathway_ghost");           // a mob you have just spawned: its own body is hidden, the look is yours
SeenBySome.sees(player, mob)        // true for whatever is no such creature
SeenBySome.is(mob)      SeenBySome.seers(mob, 48)
```

Creatures do not care who sees it: keep them away with a target rule of your own if they should. Saved with the mob.

Used by the Darkness Pathway's wandering spirits.

## Stroke: a line drawn with the eyes

Stroke: a line somebody draws with their eyes. Wherever they look for a moment after the cast, the line goes, and at the end you ask what it has crossed. For a pencil that crosses things out, a cut as long as a glance, a sign written in the air. For players and mobs:

```java
Stroke.draws(player, sl, 20, 24)                            // for one second, 24 blocks far
        .each((last, now) -> MyFx.pencil(last, now))        // every tick: from where to where the end of the line has just gone
        .done(line -> {                                     // once, unless they have died or left
            for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), 24)) if (line.crosses(one)) ...;
        });
line.crosses(entity)     line.crosses(box)     line.crossesPart(entity, .8, 1)      // only that part of its height
line.blocks()            // the first block behind each point of it
line.rays()              // where it ran: from the eyes to the end, one for every degree or so
Stroke.still(entity, look, range)                           // a short level line across that point, without drawing: for a mob
```

Eyes that do not move draw nothing: a line shorter than SHORT degrees becomes a level one that long.

Used by the Darkness Pathway's Cross Out.

## Unspoken: the next ability comes to nothing

Unspoken: the next ability somebody uses comes to nothing. It is paid for, and nothing happens. For a finger laid on a sentence before it is said, a law struck out before it is read, a spell that fizzles. For players (every entry of every ability wheel that costs something) and Beyonder mobs:

```java
Unspoken.next(target, 1, 200)                                    // the next one within 10 seconds
Unspoken.next(target, 2, 200, 2, (who, ability) -> ...)          // the next two, each costs double, and this runs each time
Unspoken.known(target, 600)                                      // for 30 seconds nothing works that they have used within the last minute
Unspoken.left(target)      Unspoken.end(target)
```

A new one takes the place of the old one. What one gets for free (ending something that is on) is never lost. Not saved.

Used by the Darkness Pathway's Unwritten.

## HiddenBlocks: blocks only some can see

HiddenBlocks: these blocks are there only for some. A chest nobody else can find, a door that is not in the wall any more, a whole house. Everybody else sees nothing there, and cannot open, use or break it. No block is touched, so nothing can be lost:

```java
HiddenBlocks.hide(player, sl, blocks, one -> one == player || Spells.isFriend(player, one))      // who still sees them
HiddenBlocks.of(player)                             // every block they have hidden in this world
HiddenBlocks.isHidden(sl, pos)      HiddenBlocks.isHiddenFrom(viewer, pos)
HiddenBlocks.show(player)                           // all of theirs are back
HiddenBlocks.showNear(sl, at, 48, owner -> true)    // whoever hid them: how many came back (a power that reveals)
```

A block still stops whoever walks into it: they feel it and see nothing. For a whole area that looks different: combat/Scenery. They are back when the owner leaves the game or the server stops.

Used by the Darkness Pathway's Erase a Part.

## EffectBan: an effect that does not exist here

EffectBan: one effect does not exist round somebody for a while. Whoever has it loses it, and nobody gets it there: "Regeneration" is crossed out.

```java
EffectBan.round(player, 24, MobEffects.REGENERATION, 1200)      // 24 blocks round them, wherever they go, for a minute
EffectBan.isBanned(entity, effect)      EffectBan.end(owner)
```

It holds for everybody, its owner too. It ends with its owner. Not saved.

Used by the Darkness Pathway's Erase a Part at Sequence 0.

## Paces: every step

How far somebody has walked since you last asked, for players and mobs. One for each ability; ask at a steady beat:

```java
private final Paces paces = new Paces();

if (paces.walked(one) > .15) touches(one);      // every 5 ticks for example; blocks, sideways only
paces.forget(one.getUUID());
```

0 the first time, after a pause of 3 seconds, and for whoever does not walk by themselves: a rider, somebody thrown (`Deeds.thrown`), somebody teleported. Used by Something in the Dark and The Night Looks Back (Darkness). Running, striking, casting and jumping: `Deeds`.

## Nemesis: what has killed them

The kind of creature that has killed a player most often in this world, from the game's own statistics, so it holds for old worlds too:

```java
EntityType<?> kind = Nemesis.of(player);        // null: nothing has ever killed them
int deaths = Nemesis.deaths(player, kind);
```

Used by Your Deepest Fear (Darkness). Good for a ritual that asks them to face it.

## WhatHappened: the ground remembers

WhatHappened: what people did in a place, for whoever can look back: a medium at a grave, a detective, a scene that stands up out of the ground.

```java
for (WhatHappened.Deed deed : WhatHappened.near(sl, spot, 16, 12000)) deed.says();       // the last ten minutes, the oldest first
        // "Klein struck a Zombie (3 times)", "A Creeper died", "Audrey opened a Chest", "Fors used Blink"
deed.who()   deed.at()   deed.time()   deed.ago(sl)      // "4 minutes ago"
```

Kept: abilities, blows by or against players, deaths, blocks players broke or placed, and chests, doors and the like they opened. The same deed again in the same place within ten seconds only counts up. A day long, MOST of them, and not saved. Ask Information.blocked(reader, who) before you name somebody. What was cast only: combat/Casts.

Used by the Darkness Pathway's Reveal.

## LightsOut: lamps that go out for a while

LightsOut: lights that go out and burn again by themselves. For darkness of any kind, a cold wind, a spirit in the house.

```java
for (BlockPos lamp : LightsOut.near(sl, spot, 8, 64)) LightsOut.out(caster, sl, lamp, 1200);    // a minute; false: it stays
LightsOut.isOut(sl, pos)     LightsOut.relight(sl, pos)
LightsOut.keepOut(entity, 100)          // the torch in their hands gives no light for 5 seconds
LightsOut.holdsLight(entity)            // is there one in their hands that burns
LightsOut.light(entity)                 // 0 to 15: lamps and the day where they stand, the torch in their hand not counted
LightsOut.addListener(pos -> ...)       // one burns again: its look
```

Everything that shines counts, blocks of other mods too. What can be lit (a campfire, a candle, a furnace) is only put out, a whole block (glowstone, a sea lantern) turns dark, anything else (a torch, a lantern) is gone meanwhile and comes back. Fire stays out; lava, portals and beacons always stay. A lamp that should never go out, once, in a static block: `LightsOut.never(block)`, or a rule: `LightsOut.addWard((sl, pos, cause) -> ...)`. A whole block that should turn into another one: `LightsOut.darkens(block, dark)`. Who may put them out is asked as for every changed block (mobGriefing, spawn protection).

## Tide and Moods: the water that rises

They belong to the [Darkness Pathway](pathways/darkness_pathway/DARKNESS.md), but any Pathway or sealed artifact can use them. The water stands from 0 to 10 and takes the feet, the knees, the hands, the voice and at 10 the eyes; its look and its gauge come with it.

```java
Tide.raise(you, target, 2);     Tide.lower(target, 5);     Tide.of(target)     Tide.goesUnder(you, target);
Tide.addFlow(one -> isMyDesertHeat(one) ? -1 : 0);         // once: points a second, up or down
Tide.addFloor(one -> isMyMachine(one));                    // once: sinks to the mouth and no deeper
Moods.calm(you, target, 60);    Moods.horror(you, target, 60);    Moods.both(you, target, 60);     // ticks, half on players and bosses
Night.deepAt(level, spot, 3, 200, you);                    // for you and yours it is deepest night in there
```

## Whereabouts: find it by its name

Whereabouts: the nearest of whatever somebody has typed the name of. A player, a creature by its own name or its kind, a thing that lies about, a block, a biome, a structure. For a crystal ball, a dowsing rod, a compass that finds anything:

```java
Whereabouts.find(player, "diamond ore", 2000, false, Whereabouts.EVERYTHING, found -> {
    if (found == null) return;                   // nowhere
    found.level(), found.at(), found.entity(), found.name(), found.distance()
});
```

"Diamond Ore", "diamond_ore" and "minecraft:diamond_ore" are the same, and part of a name will do ("village", "warden"). They are tried in the order of Kind, and the first kind that has one answers. 'worlds': the other worlds too, after the one the asker is in.

The answer comes at once, or a moment later on the server thread when it is a structure. Creatures, things and blocks are only known where the world is loaded; for blocks that is SEEN chunks around.

## Small additions made with the Door Pathway

- `FalseBody.leave(player).stands()`: the likeness stands where it is left instead of running or lying.
- `Teleport.addPass(who -> ...)`: once, in a static block. Whoever it says yes for is not stopped by bans on teleporting (the other side of `addStop`).
- `Zone.moveTo(place)`: a field that is open goes on somewhere else, with the time it has left.
- `CameraInteractions.during(player, action)`: what runs inside is done as if the player's hand were at their detached view (use, take, place).
- `DetachedCamera.atHandle(...).letsCast()`: the ability keys go on working while the view is open. `Handle.moves()`: do they press a walking key.
- `Eyes.allBut(level, player)`: everybody else sees an effect, for what would fill that player's own view.
- `Teleport.throughWall(player, level, thickness, reach)`: the wall may be up to `reach` blocks ahead (1.6 without it).
- `Teleport.addTurn((who, level, feet) -> feet)`: every teleport of the mod asks where it ends. Another place turns it there, null forbids it, `feet` leaves it.
- `Works.addPass((owner, who) -> ...)`: this one goes through that owner's domes, walls, cages and fields as if they were a friend.
- `Passages.now()`: the doorway somebody is stepping through at this moment.
- `Marks`, `Transformed`, `Tempo`, `Rewind`, `Slumber` and others: `addImmunity(one -> ...)`, once. `Root.addDurationScale` now counts for `Freeze` and `Slumber` as well.
- `Casts.isSecretive(entity)`: may nobody copy or steal what this one does? Ask it before you do.
- `Suppression.addOutbreak(player -> 2)`: the other way round from suppressing. Nothing holds the downsides of their sealed artifacts back, and what grows or costs does it twice as fast.
- `Spells.areSeparated(one, other)`: some check says that the two cannot reach each other.
- `AbilityWheel.Entry.costFor(player, times)`: what an entry costs this player now.

## Small additions for whoever stands above

| Call | What it does |
|---|---|
| `Spells.aimedNow(player)` | The enemy the ability cast in this very tick was aimed at |
| `Spells.aimingAt(caster, target, action)` | Runs an ability once more, on somebody else, wherever the caster looks |
| `Casts.addSecretive(entity -> ...)` | Nobody else finds their casts in the records, so nobody copies them |
| `DeathSaves.addForfeit(entity -> ...)` | While it says true no save and no Totem keeps this one alive |

## AirSwings: a left click at nothing

`AirSwings.on(player -> ...)`, once in an init: runs on the server for every swing that hits neither a block nor somebody (only the client sees such a click, and it tells the server). Used by the Black Emperor's Magnify.

## Zone: ground that keeps doing something

`Zone.lengthenNear(level, spot, radius, owner -> ..., 3)` makes every open zone near a spot last that many times as long as it still would.

A round piece of ground that acts, again and again, on whoever stands in it, and knows how long each of them has been there. Cursed land, a healing circle, a storm, a slowing field, an aura around a player.

```java
Zone.at(ground, 8)                                       // its middle on the ground, and how far it reaches
        .height(5)                                       // how far above the ground it still catches someone
        .lasts(300)                                      // 15 seconds
        .every(10)                                       // it acts twice a second
        .onInside((enemy, ticksInside) -> {
            int depth = Math.min(5, 1 + ticksInside / 40);               // deeper every 2 seconds they stay
            Spells.keepEffect(enemy, MobEffects.SLOWNESS, depth - 1, 60);
        })
        .onPulse(ticksLeft -> ParticleShapes.ring(sl, MIST, ground.add(0, 0.2, 0), 8, 28, 0))
        .open(player, sl, "my_pathway_land");
```

| Part | What it does |
|---|---|
| `Zone.at(ground, radius)` | A zone lying on the ground. Nothing happens until `.open(...)` |
| `Zone.around(entity, radius)` | A zone that goes with an entity (an aura). Its middle is always at that entity's feet. It ends when the entity dies |
| `.height(blocks)` | How far above its ground it still catches someone (default 4) |
| `.depth(blocks)` | How far below its ground it still catches someone (default 1.5, for slopes). A wide aura that goes over hills wants more (the Fate Spindle's small river) |
| `.lasts(ticks)` | How long it stays (default 200) |
| `.every(ticks)` | How often it acts (default 10) |
| `.affects(entity -> ...)` | Who it acts on, instead of the owner's enemies. The owner is never one of them |
| `.countsTo(ticks)` | The time inside is not counted past this |
| `.onEnter(entity -> ...)` | Someone stepped in (also those in it when it opens) |
| `.onInside((entity, ticksInside) -> ...)` | Every beat, for each one in it. `ticksInside` is 0 when they have just come in |
| `.onLeave(entity -> ...)` | Someone stepped out, or the zone ended with them in it |
| `.onPulse(ticksLeft -> ...)` | Every beat, once: the look and the sound of the zone. The first time at once |
| `.onEnd(() -> ...)` | It is over, however it ended |
| `.open(player, sl, name)` | Opens it |

`Zone.isOpen(player, name)`, `Zone.ticksLeft(player, name)`, `Zone.ticksInside(player, name, entity)` and `Zone.close(player, name)` work from anywhere. So do these, for questions asked outside the zone's own beat (a hurt event, a wheel entry's cost):

| Call | What you get |
|---|---|
| `Zone.covers(player, name, spot)` | `true` if the spot is in that zone right now: within its radius across, and between its depth (1.5 blocks) under its ground and its height above. "Is the attacker standing in my field?" (Entropy's swing, `DukeOfEntropySovereign.entropySwing`) |
| `Zone.centerOf(player, name)`, `radiusOf`, `ticksOpen` | Where its middle is now (an aura moves), how far it reaches, how long it has been open (a field that grows stronger the longer it stands) |
| `Zone.addShelter((zoneOwner, entity) -> ...)` | Once, in a static block: while it says `true`, no zone of `zoneOwner` acts on `entity` (it is skipped as if it stood outside). A pocket out of the world, a sanctuary no field reaches (the Black Emperor's Abolition) |
| `Zone.isSheltered(owner, entity)` | For whatever else holds a piece of ground without being a Zone of that size: does a shelter keep this one out of it (`Zone.escapes` is asked after it, last of all) |
| `Zone.extend(player, name, ticks)` | It lasts that much longer (a second layer of a Prohibition). `false` if there is none |
| `Zone.near(sl, spot, radius, owner -> ...)` | The zones `closeNear` would end with the same question. Ends nothing: `zone.owner()` says whose, `zone.close()` ends that one |
| `Zone.closeNear(sl, spot, radius, owner -> ...)` | Ends every zone whose middle is within `radius` of `spot` and whose owner the test names; returns how many. `Decree`s are zones, so they end too (Quell Disorder: `owner -> !Spells.isFriend(player, owner)`) |

Good to know:

- **Worse the longer they stay.** `ticksInside` grows while someone stays, so `1 + ticksInside / 40` is a depth that goes up every 2 seconds. Stepping out does not wipe it: it falls back as fast as it grew, so hopping out and in again does not help. `.countsTo(200)` stops the count at 200, so it starts falling from there the moment they leave.
- **Who it acts on.** The owner's enemies, as every other spell. A zone for allies: `.affects(entity -> !Spells.isEnemy(player, entity))`. The owner themself is never in it; do the owner's part in `onPulse`.
- **The name** tells one player's zones apart. Opening one with a name that player already has open closes the old one first (its `onEnd` runs), so casting again moves the zone. Start the name with your Pathway.
- Build a new one for every cast. Do not keep one in a constant: it holds its own count.
- It ends by itself when its owner dies, logs out or changes dimension. It is not saved: a server restart drops it.
- A zone has no look of its own. Draw it in `onPulse`, or play models when you open it. If it can end early, give those models a tag of their own and clear them in `onEnd` (see [tags](#6-several-models-on-one-entity-tags)).
- Put potion effects on with `Spells.keepEffect`, not `addEffect`: a wither that is started afresh every half second never gets to hurt.

---

## Trap: a hidden spot that springs once

A spot on the ground that waits and goes off under the first enemy to step on it. A snare, a mine, a tripwire, a rune.

```java
Trap.at(ground, 1.5)                                     // its middle on the ground, and how far it reaches
        .armsAfter(20)                                   // it cannot spring during its first second
        .lasts(1200)                                     // gone after a minute if nobody stepped on it
        .onSpring(victim -> {
            Spells.strike(player, victim, 40f);
            Root.apply(victim, 60, RootRestriction.MOVEMENT);
        })
        .onWait(ticksLeft -> ParticleShapes.ring(sl, GLINT, ground.add(0, 0.1, 0), 0.9, 6, 0))
        .set(player, sl, "my_pathway_trap", 3);          // this player may have 3 of these at once
```

| Part | What it does |
|---|---|
| `Trap.at(ground, radius)` | A trap lying on the ground. Nothing happens until `.set(...)` |
| `.height(blocks)` | How far above its ground it still catches someone (default 2) |
| `.armsAfter(ticks)` | How long after it was set it can spring (default 20). 0 = at once, also under someone standing there |
| `.lasts(ticks)` | How long it waits before it is gone (default 1200) |
| `.catches(entity -> ...)` | Who springs it, instead of the owner's enemies. The owner never does |
| `.onSpring(victim -> ...)` | Runs once, with the one who stepped on it. The trap is gone by then |
| `.onWait(ticksLeft -> ...)` | Runs every `showEvery` ticks while it lies armed: a glint, a hum |
| `.showEvery(ticks)` | How often `onWait` runs (default 20) |
| `.onExpire(() -> ...)` | It ended without springing: its time is up, a newer trap took its place, or its owner died or left |
| `.set(player, sl, name, max)` | Sets it. `max` is how many traps with this name the player may have at once |

`Trap.count(player, name, max)` and `Trap.clear(player, name, max)` work from anywhere. `Trap.hiddenNear(sl, center, radius)` gives where every trap (anyone's, of any kind) lies near a spot, for a sight that sees what is hidden (Darkness's Spirit Vision).

Good to know:

- **One more than `max` replaces the oldest** (its `onExpire` runs). Always give the same `max` for the same name. Start the name with your Pathway.
- **Only the one who stepped on it is handed to `onSpring`.** To catch everything standing on the trap, ask `Spells.enemiesAround(player, sl, ground.add(0, 0.5, 0), radius)` there (`springTrap` in `RedPriestPathway.java`).
- **It has no look of its own**, so that it can stay hidden. Draw the setting of it when you set it (`SpellFx.warningCircle` for as long as it takes to arm) and what gives it away in `onWait`.
- Animals are enemies like everything else that is not on the caster's side, so a cow springs it too. `.catches(...)` narrows that.
- Build a new one for every cast. Do not keep one in a constant: it remembers whether it sprang.
- It is a `Zone` underneath (`set` returns that zone's name): it ends when its owner dies, logs out or changes dimension, and a server restart drops it.

Something that goes off after a time instead of under a foot needs no trap: `Later.run(sl, ticks, () -> ...)` with a `SpellFx.warningCircle` of the same length (`plantCharge` in `RedPriestPathway.java`).

---

## Dome: a shell that holds a line

A shell round a spot that things cannot cross the wrong way: enemies are kept out (or in), their projectiles end at it, and allies inside take less harm. A dome of light, a barrier, a cage, the walls of a kingdom. Used by Twilight Giant's Protection and Cage (`protection`, `cage` in `TwilightGiant.java`).

```java
Dome.at(ground, 6)                                       // a half sphere on the ground (Dome.sphere(middle, r): a whole one)
        .lasts(300)
        .keepsEnemiesOut()                               // enemies cannot come in; those inside when it rises are put out
        .stopsProjectiles()                              // projectiles of enemies (or of nobody) end at the shell
        .shields(0.6f)                                   // allies inside take 60% less damage (not the owner)
        .wardsEffects()                                  // no harmful potion effect can be put on an ally inside
        .holdsOwner()                                    // the owner cannot leave it
        .onBlock(at -> TwilightGiantFx.domeHit(sl, at))      // something was stopped, at this spot on the shell
        .onEnd(() -> TwilightGiantFx.protectionEnd(sl, ground, tag))
        .raise(player, sl, "my_pathway_dome");
```

| Part | What it does |
|---|---|
| `Dome.at(ground, radius)` / `Dome.sphere(middle, radius)` | Half a sphere on the ground, or a whole one (it may reach into the ground). Nothing happens until `.raise(...)` |
| `.lasts(ticks)` | How long it stands (default 200) |
| `.keepsEnemiesOut()` | Outsiders inside are put out at the shell, those outside cannot come in |
| `.keepsEnemiesIn()` | Outsiders cannot cross either way: those inside stay in, those outside stay out (a cage) |
| `.stopsProjectiles()` | A projectile of an outsider, or of nobody, that would cross the shell ends there (with `keepsEnemiesIn` also on its way out). Allies' projectiles go through |
| `.shields(fraction)` | Allies inside take that much less damage. The owner is not shielded |
| `.wardsEffects()` | No harmful potion effect can be put on an ally (or the owner) inside |
| `.holdsOwner()` | The owner cannot leave it |
| `.outsiders(entity -> ...)` | Who is kept out or in, instead of the owner's enemies. `entity -> !Spells.isFriend(player, entity)` also keeps out concealed enemies |
| `.keepWhile(() -> ...)` | Checked every tick: it falls the moment this is false (the owner walked away) |
| `.onBlock(at -> ...)` | Runs with the spot on the shell where a projectile was stopped or someone was put back |
| `.follows(entity)` | It goes where that one goes (the owner, or anybody). Gone or in another world: it stays where it was |
| `.onStopped((thing, at) -> ...)` | Like `onBlock`, and says what was stopped: the projectile or the creature. For a dome that wears out or answers |
| `.onEnd(() -> ...)` | It fell, however it ended |
| `.raise(player, sl, name)` | Raises it. One of the same name and player falls first |

`Dome.isRaised(player, name)`, `ticksLeft`, `center` (the ground under it, or the middle of a sphere), `isInside(player, name, entity)`, `close`, `weaken(player, name, ticks)` (projectiles go through and the shield is halved), `isWeakened`, and `renew(player, name)` (its whole time again) work from anywhere.

Anyone's domes, for powers that act on other people's shells:

| Call | What it does |
|---|---|
| `Dome.raisedAt(sl, spot)` | Every dome whose inside holds that spot, as `Dome.Raised(owner, name, center, radius, whole)` |
| `Dome.crossedBy(sl, from, to)` | Every dome whose shell the line passes through, nearest first: what a player aims at when they aim at a shell. `Dome.crossedBy(sl, player.getEyePosition(), Spells.aimPoint(player, sl, 24))` |
| `Dome.flip(owner, name)` | Turns it inside out: from now on it is a cage for its own owner and the owner's side (neither they nor their projectiles cross it), it no longer shields or wards anyone, and everyone else crosses freely. It keeps its time and its look. `false` if there is none or it was flipped already; `Dome.isFlipped(owner, name)` asks. Duke of Entropy's Distort (`DukeOfEntropy`) |

Good to know:

- **Crossing is checked every tick** from where each one is, so walking, being knocked back, an ender pearl or any other teleport all count. Someone put back stands just on their own side of the shell and is pushed off it. Creative players and riders (their mount is moved instead) are left alone.
- **Who is who:** outsiders are the owner's enemies unless `.outsiders(...)` says otherwise. Everyone else is an ally and crosses freely both ways.
- A shot that gets through between two ticks still does not land on someone sheltered when its shooter stands outside (`LivingAttackEvent`).
- **It has no look of its own.** Draw it when you raise it (`TwilightGiantFx.dome` and `TwilightGiantFx.sphere` draw a shell of light tiles in any color) and clear the look in `onEnd`.
- It falls when its owner dies, logs out or changes dimension. Build a new one for every cast. Not saved: a server restart drops it.

---

## Wall: a flat barrier in the air

The flat cousin of `Dome`: a wall standing in the air that enemies cannot cross, either way, and whose plane their projectiles end at. A gate slammed shut, a curtain of fire, a line of shields, a ward across a corridor. Used by the Duke Of Entropy's Seal from Earl of the Fallen (`gate` in `DukeOfEntropy.java`).

```java
Wall.at(middle, player.getYRot(), 10, 5)                 // the middle of its bottom edge, the way its face looks, width, height
        .lasts(200)
        .stopsProjectiles()                              // projectiles of enemies (or of nobody) end at it
        .onBlock(at -> MyFx.ripple(sl, at))              // something was stopped, at this spot on the wall
        .onEnd(() -> MyFx.wallEnd(sl, middle, tag))
        .raise(player, sl, "my_pathway_wall");
```

| Part | What it does |
|---|---|
| `Wall.at(middle, yaw, width, height)` | A wall whose bottom edge's middle is `middle`. `yaw` is a direction like a player's: `player.getYRot()` stands it across the player's view, face toward them. Nothing happens until `.raise(...)` |
| `.lasts(ticks)` | How long it stands (default 200) |
| `.stopsProjectiles()` | A projectile of an outsider (or of nobody) whose next step goes through the wall ends there, both ways |
| `.outsiders(entity -> ...)` | Who cannot cross, instead of the owner's enemies. The owner always can |
| `.onBlock(at -> ...)` | Runs with the spot on the wall where someone was put back or a projectile stopped |
| `.onEnd(() -> ...)` | It fell, however it ended |
| `.raise(player, sl, name)` | Raises it. One of the same name and player falls first |

`Wall.isRaised(player, name)`, `ticksLeft`, `close` and `renew` (its whole time again) work from anywhere.

Good to know:

- **Crossing its plane is what counts**, checked every tick, so walking, being knocked through or a teleport across all count; someone put back stands just on their own side and is pushed off it. Its ends and its top are open: going round or over is allowed.
- It has no thickness and no look of its own. Draw it when you raise it (`DukeOfEntropyFx.gate` draws a lattice 10 wide and 5 tall) and clear the look in `onEnd`.
- It falls when its owner dies, logs out or changes dimension. Build a new one for every cast. Not saved.

---

## Followers that guard the caster

Define the follower once with a `ModelFx`. This eye deals 6 damage to the nearest visible enemy within 3 blocks of the eye, at most once every 20 ticks. It lasts 30 seconds.

```java
private static final FollowerSummon GUARD_EYE =
        FollowerSummon.drone(ModelFx.of("star_dragon/star_eye").pivot(8, 8, 8).scale(0.4f))
                .strikes(3.0, 20, 6f)
                .lasts(600);

// Inside the server-side ability method
GUARD_EYE.summon(player, "star_dragon_guard_eye");
```

The drone holds its pivot 0.65 blocks beside the caster and 1.55 blocks above their feet. Its position follows the caster even through a teleport in the same dimension. Turning in place keeps it in the same spot. For a spirit, robot or other companion with its own hover point, use `FollowerSummon.hover(model, new Vec3(x, y, z))`. The offset uses world axes. Both factories default to 4 damage, 3 blocks of range, a 20-tick cooldown and a 200-tick lifetime.

Attacks count as the caster's spell damage and obey the spell kit's ally and targeting rules. Each caster can keep one follower per name. Recasting replaces that follower. Use `FollowerSummon.dismiss(player, "star_dragon_guard_eye")` to end it early. It also ends on expiry, death, logout or leaving the dimension.

A follower that stays for as long as something lasts, goes only after monsters and does more than damage (the Vestments of Death's Spirit Guide, `item/armor/DeathArmor.java`):

```java
static final FollowerSummon GUIDE = FollowerSummon.hover(FerryManFx.WRAITH.noKeys().scale(.4f), new Vec3(1.1, .75, .3))
        .strikes(4.5, 30, 4f).lasts(20 * 60 * 60)
        .targets(TentacleCombat::hostile)                       // a player's "enemies" include cows and villagers
        .onStrike((owner, target, from) -> ...)                 // what each strike looks like, from the hover point
        .onHit((owner, target) -> Marks.add(target, owner, "my_marks", 2, 12, 60));

// every tick while it should be there
boolean out = FollowerSummon.isActive(player, "my_guide");
if (wanted && !out) GUIDE.summon(player, "my_guide");
else if (!wanted && out) FollowerSummon.dismiss(player, "my_guide");
```

---

## Orbit: bodies that circle and guard

A few small bodies circling a player for a while. Each can stop one hostile projectile (and is back some time later), and one of them strikes an enemy that comes too close every so often. Guarding stars, orbiting blades, motes of light, a ring of shields. Hermit's Star Guard (`HermitStars.starGuard`).

```java
String tag = "my_pathway_guard_" + player.getId() + "_" + sl.getGameTime();
MyFx.guard(sl, player, 600, tag);                                   // the models, put down once
Orbit.around(player, 4)                                             // four bodies
        .radius(1.2).height(1.1).speed(6f)                          // how far out, how high above the feet, degrees a tick
        .lasts(600)
        .catchesProjectiles(100)                                    // each stops one, and is back 5 seconds later
        .strikes(3.0, 40, (enemy, index) -> Spells.strike(player, enemy, 15f))   // within 3 blocks, every 2 seconds
        .onTick(age -> MyFx.guardTick(sl, player, tag, age))        // every tick: move the models (ParticleShapes.moveModel)
        .onCatch((index, projectile, at) -> MyFx.blocked(sl, tag, index, at))   // take that body's model away
        .onBack((index, ticksLeft, age) -> MyFx.back(sl, tag, index, ticksLeft, age))   // put it back
        .onEnd(() -> MyFx.guardEnd(sl, player, tag))
        .open(player, sl, "my_pathway_guard");
```

| Part | What it does |
|---|---|
| `Orbit.around(player, count)` | `count` bodies round a player. Nothing happens until `.open(...)` |
| `.radius(blocks)`, `.height(blocks)`, `.speed(degrees)` | Where the ring is: body `i` sits at `age * speed + i * 360 / count` degrees round the feet, `radius` out and `height` up (`spot(i, age)`). Use the same three numbers in the look and it lines up |
| `.lasts(ticks)` | How long (default 200) |
| `.catchesProjectiles(returnTicks)` | A projectile of anyone not on the owner's side (or of nobody) within `radius + 1` of the owner is stopped by the ready body nearest to it, which is away for `returnTicks`. A hit by a projectile too fast to be seen first is cancelled the same way |
| `.strikes(range, everyTicks, (enemy, index) -> ...)` | Every `everyTicks`, the nearest enemy within `range` of the owner's body is struck by the ready body nearest to it (your code does the damage) |
| `.onTick(age -> ...)`, `.onCatch(...)`, `.onBack(...)`, `.onEnd(...)` | The look. It draws nothing itself |
| `.open(player, sl, name)` | Opens it; one with the same name is closed first |

`Orbit.isOpen(player, name)`, `ticksLeft`, `ready` (bodies there now), `age` (what `onTick` was last given), `firstReady` (a body that is there, or -1), `close`. It ends when its time is up or its owner dies, logs out or changes dimension. Not saved.

**Sending one away yourself.** `Orbit.release(player, name, index, awayTicks)` launches body `index`: it returns where the body was (fire a `Shot` from there), or `null` if it is away already, and the body is back `awayTicks` later through `onBack`, or never in this orbit with `0`. The orbit draws nothing, so take its model away yourself. The Condenser's asteroid (`CondenserForms`, thrown on a blow, back 3 seconds later) and Fusion Cluster (`CondenserSky`, all of them launched after a second of circling):

```java
int i = Orbit.firstReady(player, "my_pathway_rock");
Vec3 from = i < 0 ? null : Orbit.release(player, "my_pathway_rock", i, 60);     // back in 3 seconds
if (from != null) ROCK_SHOT.onHit((target, at) -> Spells.strike(player, target, 40f)).fire(player, sl, from, way);
```

---

## GravityField: gravity gone wrong

A round piece of ground, or an aura round someone, where gravity is not what it should be. It is a `Zone` underneath (its beat, time, owner and name, `Zone.ticksLeft`, `Zone.covers`...), with the pulling, pressing and lifting done for you. Condenser's Gravity Abnormality, Heavybringing, Time Dilation, the Neutron Star and the Singularity (`CondenserGravity`).

```java
GravityField.at(ground, 8)                        // on the ground; GravityField.around(player, 16) goes with them
        .lasts(100).every(4)                      // 5 seconds, five times a second
        .presses(2)                               // Heavy, level 2 (status/Weight), while they stay
        .bossesOnlySlowed(Spells::isBoss)         // these are only slowed, never lifted or pulled
        .onInside((enemy, ticksInside) -> ...)    // anything more, every beat
        .onPulse(ticksLeft -> MyFx.tick(sl, ground))
        .onEnd(() -> MyFx.end(sl, ground))
        .raise(player, sl, "my_pathway_gravity");
```

| Part | What it does |
|---|---|
| `GravityField.at(ground, radius)` / `around(entity, radius)` | On the ground, or round an entity's feet wherever it goes |
| `.height(blocks)`, `.lasts(ticks)`, `.every(ticks)`, `.affects(entity -> ...)` | As for `Zone` (default beat 5) |
| `.presses(level)` | Heavy at that level (`Weight`) while inside and a moment after |
| `.lifts(blocks)` | Lifted that high off the ground under them and held there (no gravity) while inside |
| `.liftsFor(entity -> ticks)` | How long each one is held up, counted in ticks inside: `one -> Spells.holdLength(one, 100)` |
| `.slamsDown(speed)` | A lifted one is thrown down at that speed when it leaves or the field ends, instead of being set down gently (its fall hurts) |
| `.pulls(speed)` | Drawn toward the middle, at most that many blocks a tick (through `Spells.pull`) |
| `.slows(amplifier)` | Slowness while inside |
| `.bossesOnlySlowed(entity -> ...)` | Those are only slowed (Slowness II at least): never pressed, lifted or pulled |
| `.onEnter`, `.onInside`, `.onLeave`, `.onPulse`, `.onEnd` | As for `Zone` (`onLeave` runs after a lifted one was put down or slammed) |
| `.raise(player, sl, name)` | Raises it. One of the same name closes first |

`GravityField.isRaised(player, name)` and `GravityField.close(player, name)`. Allies and the owner are never pressed, pulled or lifted. Whatever `Spells.addMoveImmunity` holds is neither pulled nor lifted. A lifted one put down gently takes no damage from the drop. Build a new one for every cast.

## Ray: a beam at light speed

An instant beam from a point along a direction. It cannot be dodged once it fires, so it shows where it will go first and fires a few ticks later along that same line. `Shot` is for things that fly and can be seen coming; a `Ray` is there at once. Condenser's Weakening, Piercing, Sunlight and Series of Rays (`CondenserRays`).

```java
Ray.from(player.getEyePosition(), player.getLookAngle())
        .range(30).width(0.3)                    // how far, how fat its line is for hitting
        .warning(8)                              // the line shows 8 ticks first (0: at once)
        .onWarn((from, to) -> MyFx.aim(sl, from, to))
        .onFire((from, to) -> MyFx.beam(sl, from, to))
        .onHit((target, at) -> Spells.strike(player, target, 40f))
        .fire(player, sl);                       // returns the ticks until it fires
```

| Part | What it does |
|---|---|
| `Ray.from(from, direction)` | A ray starting there, along that direction |
| `.range(blocks)`, `.width(blocks)` | How far it reaches, how close to its line a body must be to be hit |
| `.warning(ticks)` | How long its line shows before it fires |
| `.pierces()` | Through every enemy on its line (each hit once); otherwise it stops at the first |
| `.throughBlocks()` | Walls do not stop it |
| `.along(from, direction)` | The same ray from another start or direction (a fan: `Spells.turned`) |
| `.onWarn((from, to) -> ...)`, `.onFire((from, to) -> ...)` | Its looks: the aim line, and the beam the moment it fires (`to` is where it stopped) |
| `.onHit((target, at) -> ...)`, `.onEnd(end -> ...)` | Each one it hits; where it ended |
| `end(player, sl)` | Where its line ends now (the first block, or its range) |
| `.fire(player, sl)` | Fires it |

The line is fixed at the cast; who is on it is worked out when it fires, so stepping off the line in time saves you. Every method returns a new copy, like `Shot`, so a `Ray` in a constant is safe. Nothing happens if the caster died, left or changed dimension before it fired.

## Headshot: hits in the head

Tells a head hit from a body hit for anything that lands at a point, on any creature of any size. One line gives the extra damage, the sparks and a ding only the shooter hears:

```java
Shot.of(DAGGER).onHit((target, at) -> Spells.strike(player, target, Headshot.damage(player, target, at, 12f, 1.5f)))
```

| Call | What it does |
| --- | --- |
| `Headshot.damage(shooter, target, at, damage, multiplier)` | The damage to deal: multiplied and shown if `at` is on the head |
| `Headshot.isHead(target, at)` | Only the answer, when you know the point it was hit at |
| `Headshot.isHead(target, from, direction)` | The same when you only know the line. Use this with a `Ray`: the point it gives is the middle of the body |
| `Headshot.show(shooter, sl, at)` | Only the sparks and the ding |
| `Headshot.addNoHead(who -> ...)` | Once, at setup: while it says true a hit in the head is a hit like any other |

The head is everything from an eighth of the body's height below the eyes upward (`BELOW_EYES`). The revolver uses it.

## Tellings: less each time

A player's use history of something, kept for a while and turned into a multiplier. The Hermit's Obscurity (`HermitRetellings.tell`): a story told often loses its power.

```java
float strength = Tellings.strength(player, "my_pathway_tale", 6000, 0.2f, 0.4f);   // 1, less 0.2 for each telling in the
                                                                                 // last 5 minutes, never under 0.4
Tellings.tell(player, "my_pathway_tale");                                        // one more, now
int told = Tellings.count(player, "my_pathway_tale", 6000);
```

Ask `strength` before you `tell`, so the first is at full power. `sinceLast(player, key)` (ticks, `Integer.MAX_VALUE` for never) and `forget(player, key)`. Kept in the player's persistent data, so it survives a relog. A key may hold anything but commas.

---

## History: where a player was

Where every player stood, which way they looked and how much health they had, over the last 10 seconds (`KEEP_TICKS`), written every 2 ticks (`EVERY`). For anything that goes back in time: a step back, a wound undone, an echo that walks your path again. The Paragon's Recall (`Paragon.recall`).

```java
History.Moment then = History.asFarAs(player, 60);      // 3 seconds ago, or as far back as it goes (null: nothing yet)
if (then != null && Spells.fits(player, sl, then.position())) {
    float lost = Math.max(0f, then.health() - player.getHealth());
    player.teleportTo(then.position().x, then.position().y, then.position().z);
    player.heal(lost * 0.5f);
    History.forget(player);                              // a step back cannot be stepped back again
}
```

`ago(player, ticks)` (exactly that far back, or `null`), `asFarAs(player, ticks)`, `healthLost(player, ticks)`, `forget(player)`. A `Moment` is `position`, `yRot`, `xRot`, `health`, `tick`, `dimension`. Only players are followed; dying, logging out or changing dimension starts the record afresh. Not saved.

## Disorder: how much order is bent

`Disorder.of(entity)` is a score from 0 up, worked out each time it is asked: +1 for each of Concealment, a Substitute or DeathWard armed, a DamageLink, any root, being a marionette or summon; for a player +1 for each marionette they hold and each ability they cast in the last 10 seconds (`Residue`, at most 3). The Justiciar's Sword of Judgment (it strikes the most disorderly hardest), Disorder Sense and Recognition.

```java
int disorder = Disorder.of(target);
Disorder.addSource(entity -> MyStatus.isOn(entity) ? 1 : 0);      // once, in a static block: one more thing that counts
```

Each Violation of a `Decree` it stands in counts +1 too (at most `Disorder.VIOLATIONS_MAX`, 3).

## Decree: ground where Rules are in force

A round piece of ground where Rules hold the owner's enemies (never the owner or their allies). What a Rule forbids is refused there, and every try is a **Violation**: counted one by one per Decree, so the owner can punish each one harder than the last. The Justiciar's Prohibitions, Imperative: Reality, Law: No Return and Court of Judgment.

```java
Decree.at(ground, 14)                                    // its middle on the ground, and how far it reaches
        .forbid(Decree.Rule.PASSAGE, Decree.Rule.CONCEALMENT)
        .lasts(240)                                      // ticks (default 300)
        .height(8)                                       // how far up it still holds (default 6)
        .binds(enemy -> !isStronger(enemy))              // of the owner's enemies, only these (default: all)
        .onViolation((who, rule, count, sl) -> {         // count = its 1st, 2nd, 3rd... Violation in this Decree
            if (count >= 2) Spells.strikeTrue(player, who, 30f * count);
        })
        .onEnter(enemy -> ...)                           // one it binds stepped in
        .onPulse(40, ticksLeft -> MyFx.decreeTick(...))  // every 40 ticks, once: its look
        .onEnd(() -> MyFx.decreeEnd(...))
        .write(player, sl, "my_pathway_decree");
```

| Rule | What it stops for those it binds, while they stand in it |
|---|---|
| `PASSAGE` | Teleports (ender pearls, chorus fruit, every ability that asks `Root.has(.., TELEPORT)`: Flaming Jump, the Sword of Judgment...), flying, `Flight`, `Glide`, elytra, levitation |
| `CONCEALMENT` | `Concealment.hide` is refused; anyone hidden inside is pulled out (`Exposed`) |
| `STAND_INS` | `Substitute.arm` is refused, and one armed before does not take the hit inside |
| `RESURRECTION` | `DeathWard.arm` is refused, an armed ward does not save them, a totem of undying does not work |
| `MARIONETTES` | Their marionettes stand frozen inside; `Marionette.control` is refused |
| `HEALING` | No healing at all |
| `PROJECTILES` | Their projectiles end at the edge, or as they are shot |
| `ABILITIES` | A player's ability keys refuse (`Decree.blocksKey` in the key packets); a mob's special attacks are locked (`AbilityLock`) |
| `RUNNING` | Sprinting: a player stops sprinting; a mob that rushes (faster than `Decree.RUSHING` blocks a tick on the ground) is slowed to a walk |
| `FLEEING` | Leaving: one it bound who steps out (up to 24 blocks past the edge) is dragged back to just inside |
| `DEFIANCE` | A blow at the owner or anyone on their side does not land |
| `REALITY` | Not a ban but a weight, on **everyone** inside, allies too: ability damage `Decree.REALITY_ABILITY` (0.5), plain weapon, arrow and fall damage `REALITY_PLAIN` (1.25), abilities cost `REALITY_COST` (1.5). The owner's own casts are spared |

While it is written: `Decree.isWritten`, `ticksLeft`, `close`, `extend(player, name, ticks)`, `forbid(player, name, rule)` (one more Rule, now: a Court writing its clauses), `rules`, `centerOf`, `radiusOf`, `violationsIn(player, name, entity)`. From anywhere:

```java
if (Decree.violate(entity, Decree.Rule.STAND_INS)) return;   // a status of your own: refused here, and the Violation counted
Decree.forbids(entity, Decree.Rule.PASSAGE)                  // only asks; nothing is counted
Decree.violations(entity)   Decree.inReality(entity)
Decree.addImmunity((owner, entity, rule) -> ...)            // once, in a static block: some cannot be bound
```

- The same Rule broken again by the same one within `Decree.VIOLATION_GAP` (20 ticks) is one Violation, so a heal every tick or a held key does not climb the ladder at once.
- `onViolation` runs inside whatever caught the try (a heal, a teleport, an attack). Put damage a tick later (`Later.run(sl, 1, ...)`), as `JusticiarPathwayDecrees.punish` does.
- `PASSAGE` holds through `Root.addHold`: no root ring, nothing counted toward `Disorder` as a root.
- It is a `Zone` underneath: writing one with a name the owner has closes the old one first, it ends with its owner, and `Zone.closeNear` ends it. Not saved.
- Every Rule has `title()` ("No Running") and `text()` (one line on what it stops), for a list to pick laws from (the Black Emperor's Write the Law).

## HalfWay: what comes never arrives

Whatever comes at someone must first cover half the way, then half of the rest, and so on. It works for a player and for a mob.

```java
HalfWay.around(player, 8)                            // blocks: here it begins to slow down
        .lasts(200)                                  // ticks (default 200)
        .except(entity -> entity == duelPartner)     // these come as they please
        .onHeld(thing -> MyFx.ghostImage(sl, thing)) // a shot or a body is caught, and again every second for a body that still is
        .onArrived(enemy -> MyFx.steps(sl, enemy))   // the owner struck it: it is there now
        .onEnd(() -> HudTimer.hide(player, "my_class_far"))      // once, however it ended
        .start();                                    // a new one takes the place of the owner's old one. False: dead

HalfWay.of(player);   HalfWay.stop(player);   HalfWay.isHeld(entity);   field.ticksLeft();
field.arrive(enemy);   field.hasArrived(enemy);      // nothing here holds it any more
```

| What comes | What happens to it |
|---|---|
| A shot on its way to the owner | It loses speed with every block, hangs in the air an arm's length away and falls down when it is over. One that flies past or away is left alone |
| An enemy on foot or in the air | It lives slower the closer it is (`Tempo`: at 2 of 8 blocks a quarter as fast) and never gets closer than about a block |
| Its blow by hand or weapon | Does not land |
| Whoever the owner hurts | HAS arrived: nothing holds that one any more. So the owner chooses whom to fight |
| An ability (`Spells.strike`), a blast, fire, a fall, magic | Lands: it needs no way |

**A whole ability.** Six seconds in which nobody reaches you, and whoever you let in is frightened of what they find:

```java
static AbilityWheel.Result keepYourDistance(ServerPlayer player, ServerLevel sl) {
    if (HalfWay.of(player) != null) {
        Spells.tell(player, Component.literal("They are far enough away already."));
        return AbilityWheel.Result.REFUSED;
    }
    HalfWay.around(player, 6).lasts(120)
            .onArrived(enemy -> Fear.apply(enemy, player, 40))
            .onEnd(() -> HudTimer.hide(player, "my_class_far"))
            .start();
    HudTimer.show(player, "my_class_far", "Out of reach", 120, 0xCDBBFF);
    return AbilityWheel.Result.DONE;
}
```

- It protects its owner alone, not who stands beside them. For a wall round everyone see `Dome`.
- The owner's friends and their shots are never held.
- It ends when its owner dies, leaves or changes world. Not saved.

Used by Zeno's Paradox of the Everlasting Pathway (`EverlastingPhilosophy.halfWay`).

## Maw: an open mouth

Whatever flies at its owner goes in and does nothing to them. The caller decides what becomes of it: keep it (`Stomach`), count it, throw it back.

```java
static AbilityWheel.Result drinkFire(ServerPlayer player, ServerLevel sl) {
    Maw.of(player).ticks(50)                                   // how long
            .allSides()                                        // default: only from the front (75 degrees to each side of the look)
            .takes(taken -> taken.element().equals("fire"))    // optional: the rest hits as ever
            .onTaken(taken -> player.heal(taken.power() / 4))  // once for each attack
            .onMore(taken -> {})                               // the same attack goes on (a beam): taken.power() has grown
            .onClose(() -> Spells.sound(sl, player.position(), SoundEvents.FIRE_EXTINGUISH, 1f, 1f))
            .open();
    return AbilityWheel.Result.DONE;
}
```

| `Taken` | What it says |
|---|---|
| `kind()` | `SHOT` (a projectile that is a thing: arrow, trident, potion, snowball), `ENERGY` (fire, lightning, a blast, breath, a beam, magic nobody can name) or `ABILITY` (from an ability that can be cast again) |
| `element()` | `fire lightning light blast breath cold wind water dark`, or `""`. Read from the names (`Maw.elementOf`); `Maw.rgbOf(element, otherwise)` is its colour |
| `power()` | What it would have done to anyone, before armour. A mob's ability counts whole, not the share that players take. For a projectile it is a guess |
| `by()` | Who sent it, or null |
| `cast()` | For an `ABILITY`: the `Casts.Cast`. `Casts.recast(player, taken.cast())` casts it again |
| `shot()` | For a projectile: itself, already out of the world. `Graft.copy(sl, taken.shot())` makes a new one of it |
| `from()`, `name()` | Where it came from, and what to call it |

**How it knows.** Every Pathway strikes through `combat/Spells`, and a hit of `Spells.strike` is known as one, so `Shot`, `AnimatedShot`, `Ray`, `SkyStrike` and a strike with no look at all are the same to it. Whose ability it was is what is being cast at that moment, else what they cast last within 10 seconds.

**What it never takes:** a hand or a weapon, an ability from closer than 4 blocks (`NEAR`: that is a blow), falls, standing in fire, poison, thorns, a sonic boom, and abilities that are curses or voices. Those are told by a word in their name (`curse`, `song`, `decree`...) and by their Pathway (Everlasting). One of yours crosses no space between either? Say so once: `Maw.addUnseen(cast -> cast.name().equals("Judgement"))`.

An ability without damage (a hold, a mark, a charm) is not seen. But harmful effects and pushes that come within the same moment as a swallowed hit go down with it.

**Without a mouth**, for anything that splits, weakens or counts what is thrown:

```java
Maw.Taken what = Maw.recognise(event.getEntity(), event.getSource(), event.getAmount());   // in LivingAttackEvent; null: a sword, a fall...
Maw.Taken what = Maw.recognise(projectile);                                                 // one in the air
Casts.Cast cast = Maw.castOf(attacker, sl);                                                 // what they are casting now or cast last
Maw.takeOut(projectile);                                                                    // out of the world; a thrown trident falls down here for its owner
```

Use `Maw.takeOut(shot)` and not `shot.discard()` whenever you make somebody's shot vanish: a trident is an item, and discarding it takes it from its owner for good.

Players and mobs. One at a time for each owner: a new one takes the place of the old. It ends when its owner dies or changes world. Not saved. Used by Swallow (`TailDevourerDepriver`) and Crumbs (`TailDevourerPassives`).

## PlainField: ground where only matter counts

A piece of the world in which powers fail. It holds for **everyone** inside, whoever made it as well. (A `Decree` of Reality is a judge's version: it spares its writer and makes abilities dear.)

```java
PlainField.at(ground, 12)                        // its middle on the ground, and how far it reaches (blocks)
        .lasts(240).height(8)                    // ticks (default 200), blocks up (default 8)
        .abilities(0.3f)                         // what is left of an ability's damage and healing (default 0.3)
        .blows(1.25f)                            // plain blows, shots and falls, times this (default 1.25)
        .noTeleports()                           // nobody inside goes anywhere but on foot
        .withers(0.1f)                           // every second conjured things lose a tenth of their time
        .spares(entity -> isMadeOfSteel(entity)) // whose abilities and conjured things it leaves alone
        .onFizzle(at -> MyFx.dust(sl, at))       // an ability came to little here (3 times a second at most)
        .onPulse(ticksLeft -> MyFx.ring(sl, ground, 12))         // every second, at once for the first time
        .onEnd(() -> MyFx.over(sl, ground))      // once
        .open(player, sl, "my_class_field");     // one with this name that the owner has already ends first

PlainField.isIn(entity);   PlainField.covers(sl, spot);   PlainField.isOpen(player, "my_class_field");
PlainField.ticksLeft(player, "my_class_field");   PlainField.close(player, "my_class_field");
```

**A whole ability.** A duelling ring: hardly any ability, and much heavier blows.

```java
static AbilityWheel.Result duellingRing(ServerPlayer player, ServerLevel sl) {
    Vec3 ground = Spells.groundUnder(player, sl, player);
    PlainField.at(ground, 8).lasts(300).abilities(0.1f).blows(1.5f).noTeleports()
            .onPulse(left -> MyFx.ring(sl, ground, 8))
            .open(player, sl, "my_class_duel");
    return AbilityWheel.Result.DONE;
}
```

- A blow counts as in the field when **either** of the two stands in it, the one who strikes or the one who is struck. Where fields overlap the strongest holds.
- What `.withers` wears down: every `Zone`, `Dome`, `Wall` and `Enclosure` whose middle is near, conjured weapons and armour (`Weathering`), and creatures that were summoned or built.
- It is no `Zone` itself: nothing that ends Zones ends it, and it goes on when its owner walks away. It ends when its owner dies, leaves or changes world. Not saved.
- Blink away **before** you open it if your ability does both: `.noTeleports()` holds you too.

Used by Materialism of the Everlasting Pathway (`EverlastingPhilosophy.onlyMatter`).

## Creed: what everybody takes for true

For a while one belief holds for everyone in a wide area, and so it is true there. It does no harm by itself (that is a `Zone`) and nobody breaks it and is punished (that is a `Decree`): it changes how blows, sides, armour and deaths work. For players and mobs.

Say once what is believed, in a constant. Every line is optional, and each gets the running `belief` as its first argument:

```java
private static final Creed MERCY = Creed.create("my_class_mercy")
        .weighs((belief, by, to) -> belief.isFoe(by) ? 0.5f : 1)                 // foes do half the damage
        .onDeath((belief, one, source) -> belief.isFriend(one) && belief.first(one) ? 0.25f : 0)    // each friend is saved once
        .onBegin(belief -> MyFx.banner(belief.sl(), belief.centre(), belief.radius()))
        .onEnd((belief, why) -> MyFx.over(belief.sl(), belief.centre()));

Creed.Belief now = MERCY.proclaim(player, sl, player.position(), 48, 600);       // 48 blocks round here, 30 seconds
now.ticksLeft();   now.inside();   now.holds(entity);   now.end();
Creed.of(player);                      // the belief they preach now, or null
Creed.holding(entity);                 // every belief that holds where it stands, the oldest first
```

| Line | What it changes |
|---|---|
| `.weighs((belief, by, to) -> 0.5f)` | All damage `by` does to `to` is multiplied by this |
| `.onBlow((belief, blow) -> ...)` | A blow is about to land. `blow.by()`, `blow.to()`, `blow.amount()`; then `blow.stop()`, `blow.turnBack()` (whoever strikes takes it) or `blow.passTo(another)` |
| `.onDeath((belief, one, source) -> 0.25f)` | Somebody would die. The share of its health it stands up again with; 0: it dies |
| `.sideless((belief, one) -> ...)` | Two for whom this holds are never friends: they can hurt each other and cannot heal or strengthen each other |
| `.bare((belief, one) -> ...)` | Armour, toughness and enchantments do nothing. Beneficial effects, absorption and wards are taken for good |
| `.onEnter(...)`, `.onLeave(...)` | It is inside, or no longer. `onLeave` comes once for each `onEnter`, however it ends: take back there what you gave |
| `.onBeat((belief, one) -> ...)` | Every second, for each one inside |
| `.onBegin(...)`, `.onPulse(40, ...)`, `.onEnd((belief, why) -> ...)` | Its look. `why` is `OVER`, `ENDED`, `REPLACED` or `OWNER_GONE` |

**Whom it means is up to you.** Everyone inside is asked about, the owner and the cows too. `belief.isFoe(one)` is an enemy worth the name (monsters, players of another side, whatever hunts the owner or a friend, and what serves one of those), `belief.isFriend(one)` is the owner's side with the owner in it, and `belief.first(one)` is true only the first time you ask about that one.

**A whole ability.** For 20 seconds nobody strikes the wounded: a blow at anyone under a third of their health comes back.

```java
private static final Creed SPARE_THE_WOUNDED = Creed.create("my_class_spare_the_wounded")
        .onBlow((belief, blow) -> {
            if (blow.to().getHealth() < blow.to().getMaxHealth() / 3) blow.turnBack();
        })
        .onEnter((belief, one) -> {
            if (one instanceof ServerPlayer player) Spells.tell(player, Component.literal("Nobody here strikes the wounded."));
        })
        .onEnd((belief, why) -> {
            if (belief.owner() instanceof ServerPlayer player) HudTimer.hide(player, "my_class_creed");
        });

static AbilityWheel.Result spareTheWounded(ServerPlayer player, ServerLevel sl) {
    if (Creed.of(player) != null) {
        Spells.tell(player, Component.literal("They believe something already."));
        return AbilityWheel.Result.REFUSED;
    }
    SPARE_THE_WOUNDED.proclaim(player, sl, player.position(), 32, 400);
    HudTimer.show(player, "my_class_creed", "Spare the wounded", 400, 0xFFF1C9);
    return AbilityWheel.Result.DONE;
}
```

**Something given for as long as it holds.** Friends are light on their feet, and the moment they step out they are not:

```java
.onEnter((belief, one) -> Physique.keep(one, Attributes.MOVEMENT_SPEED, SWIFT, 0.2, ADD_MULTIPLIED_BASE, belief.isFriend(one)))
.onLeave((belief, one) -> Physique.keep(one, Attributes.MOVEMENT_SPEED, SWIFT, 0.2, ADD_MULTIPLIED_BASE, false))
```

- **One at a time** for each owner: a new one ends the old one (`REPLACED`). Creeds of different owners hold side by side, the oldest is asked first.
- **A blow** is one living creature about to hurt another by hand, shot or ability, with at least one of the two inside. What misses or is dodged is no blow, and falls, fire and hunger are nobody's. `blow.amount()` is the raw blow: whoever takes it in the end has their own armour.
- **No loops:** what was turned back or passed on is never turned or passed again, by no creed.
- **Left alone everywhere:** `/kill`, the void and `CertainDamage`. A `Decree` against resurrection also keeps `onDeath` from saving anybody. Whoever is saved is safe for `Creed.SAVED_GRACE` (2 seconds).
- **It stays where it was proclaimed.** Who is inside is counted once a second (`Creed.BEAT`), so somebody who comes running may be under it up to a second late. Blows, damage and deaths ask where they stand at that moment.
- **Keep `onBeat` cheap** in a wide area: it runs for everything alive in there. `sideless` must not ask `Spells.isFriend` about anyone but the owner and `one`.
- **It ends** when its time is up, when you end it, and when its owner dies, leaves or changes world. A creed whose code fails is written to the log and ends. Not saved.
- `Creed.isSideless(entity)` and `Creed.isBare(entity)` ask from anywhere.

Used by Creed of the Everlasting Pathway: six of them in one table (`EverlastingCreeds`). Tests: `-PonlyTests=everlasting_creed*`.

## Abolish: a rule of the world stops holding

For a while, round its owner (or a spot), one rule of the world stops holding for one side: the owner and their side are freed of it (`Side.OURS`), or the owner's enemies lose it (`Side.THEIRS`). The Black Emperor's Abolish a Rule.

```java
Abolish.around(player, 12)                     // follows them; Abolish.at(spot, 12) stays put
        .rule(Abolish.Rule.FIRE).side(Abolish.Side.THEIRS)
        .lasts(600)                            // ticks (default 600)
        .onEnter(entity -> ...)                // one it now holds came in
        .onPulse(ticksLeft -> ...)             // every second: its look
        .onEnd(() -> ...)
        .open(player, sl, "my_class_abolish");
```

| Rule | `OURS` (freed of it) | `THEIRS` (turned on them) |
|---|---|---|
| `GRAVITY` | No fall damage | Weightless: they float up to `WEIGHTLESS_HEIGHT` (5) blocks and hang there |
| `KNOCKBACK` | Nothing knocks them back | Knocked back `FOOTLESS_KNOCKBACK` (3) times as far |
| `FIRE` | Fire and lava do not hurt them | They burn and nothing puts it out |
| `HEALING` | A heart every 2 s by itself | No healing |
| `PROJECTILES` | Shots pass through them | Their shots end as they are fired |
| `EFFECTS` | Harmful effects fall away, none take | Helpful effects fall away, none take |

`Abolish.holds(entity, rule, side)`, `isOpen(owner, name)`, `close(owner, name)`. Each Rule has `title()` and `meaning(side)` for a list. One per name and owner; it ends with its owner. Not saved.

### Absence: a rule is missing

For a mouth that eats laws, a grey field, a curse that makes one man forget how to fall. The rule is gone for everyone but whoever took it and their side. The caster may be a player or a mob.

First say what it means that the rule is missing, once, in a constant. Then take it away:

```java
private static final Absence.Law EDGES = Absence.law("my_class_edges")           // the id starts with your class
        .weighs((gone, blow) -> gone.holds(blow.by()) && blow.melee() ? 0.25f : 1)
        .onPulse(gone -> MyFx.dull(gone.sl(), gone.centre(), gone.radius()));    // it has no look of its own

Absence gone = Absence.at(EDGES, caster, sl, spot, 48, 1200);     // within 48 blocks of a spot, for a minute
Absence gone = Absence.of(EDGES, caster, target, 2400);           // for this one alone, wherever it goes
```

**What a Law can say.** Every line is optional, and every line gets the running Absence first.

| Line | What it does |
|---|---|
| `.weighs((gone, blow) -> 0.25f)` | multiplies the damage of every blow that has to do with it. 0: it does not land at all, and uses up no ward |
| `.bares((gone, blow) -> true)` | armour, shields, wards and stand-ins do nothing against this blow |
| `.forEverybody()` | it holds for all who are there, the taker and their friends too, and for shots that nobody owns. Only creative and spectating players are spared |
| `.noHealing()` | nothing heals whoever is held, not even an ability that sets their health |
| `.denies((gone, one, effect) -> true)` | this potion effect does not take. Asked for the taker's friends too |
| `.forgets((gone, mob, target) -> true)` | this mob may not pick this target |
| `.binds(RootRestriction.TELEPORT)` | works like a root for as long as it lasts |
| `.onShot((gone, shot) -> ...)` | every tick, for each flying shot of somebody held |
| `.stopsBlast((gone, explosion) -> true)` | an explosion that begins inside does not happen |
| `.onBlock((gone, pos, state) -> ...)` | a block was placed inside |
| `.onEnter`, `.onLeave` | somebody is held from now on, or no longer: once each. Give back in `onLeave` what you took |
| `.onTick`, `.onBeat` | every tick, every second, for each one held. The first beat runs at once |
| `.onOurs((gone, one) -> ...)` | every second, for the taker and their friends inside |
| `.onPulse(gone -> ...)` | every second, once. The place for its look |
| `.onEnd((gone, why) -> ...)` | once. `OVER`, `ENDED`, `REPLACED` or `OWNER_GONE` |

A `Blow` is `by` (null for a fire nobody owns), `to`, `source`, `amount`, `melee` (by hand, claw or weapon) and `spell` (the strike of an ability).

**While it runs, and asking from anywhere:**

```java
gone.holds(entity)   gone.isOurs(entity)   gone.isFoe(entity)     // held; the taker's side; an enemy, not just a cow
gone.held()   gone.centre()   gone.ticksLeft()   gone.lengthen(1200)   gone.end()   gone.isOver()
gone.memo("seen", HashSet::new)                                   // something this one Absence remembers

Absence.isMissing(EDGES, entity)                                  // for this one, where it stands
Absence.isMissing(EDGES, sl, spot)                                // at a place, for anyone not on the taker's side
Absence.find(EDGES, caster)   Absence.takenBy(caster)             // what this one has taken away
```

**A whole ability.** Nobody hostile near the spot you look at can heal or teleport for 20 seconds:

```java
private static final Absence.Law MERCY = Absence.law("my_class_mercy").noHealing().binds(RootRestriction.TELEPORT)
        .onEnter((gone, one) -> Spells.tell(one, Component.literal("Your wounds have forgotten how to close.")))
        .onEnd((gone, why) -> MyFx.mercyReturns(gone.sl(), gone.centre()));

static AbilityWheel.Result noMercy(ServerPlayer player, ServerLevel sl) {
    Absence.at(MERCY, player, sl, Spells.aimGround(player, sl, 32), 16, 400);
    return AbilityWheel.Result.DONE;
}
```

- **Who is held.** In a place: everyone not on the taker's side, animals too. Ask `gone.isFoe(one)` for what should not fall on a cow. Creative players and spectators never.
- **One of each Law for each taker.** Taking it again ends the first (`REPLACED`).
- It ends when its time is up, when its taker dies or leaves, and when the one being that lost it dies. A player who logs out finds it still missing if they are back in time.
- `/kill` and the void are never touched.
- An error in a line of yours is written to the log and ends that Absence, not the server.
- Not saved.

**Which one do I want?** `Abolish` turns six fixed rules against one side or frees a side of them. `Creed` changes what is true for everybody in an area. `Decree` forbids something and punishes whoever does it. `Absence` is for a rule that is not there any more, and you say what that means.

Used by the Tail Devourer's Eat a Rule and Eat a Concept (`tail_devourer/EatenRules`, `EatenConcepts`: sixteen Laws to copy from).

### Small additions around Absence

**The sky for one being or one place.** Everything in the mod that asks for day, night, sunlight or darkness through `Nocturnality`, `Darkness` or `Spells.inDaylight` follows it.

```java
Nocturnality.addSkyRule((level, spot, entity) -> ...);   // once. Sky.DARK: night. Sky.NEITHER: no day and no night. null: as it is
Nocturnality.isNight(entity);                            // use this, not level.isDarkOutside(), when something feeds on the night
Nocturnality.showNight(player);                          // what this player sees, nothing else: a night sky. Again now and then, the server sends the true time
Nocturnality.showTrueSky(player);                        // and back
```

`entity` is null when somebody asks about a place.

```java
Teleport.addStop(one -> isNailedToTheWorld(one));        // once: no combat/Teleport and no kit Gate, not even .ignoringTeleportRoots()
Shot.addSure(shooter -> shooterCannotMiss(shooter));     // once: their Shots seek whom they look at, and nobody dodges them
Contagion.addImmunity(one -> isClean(one));              // once: catches nothing
SpellSeal.unseal(target, cast);                          // this one ability works again (unsealAll: all of them)
Abolish.closeAll(owner);   PlainField.closeAll(owner);   // whatever this one keeps up ends now
```

## Residue: where abilities were cast

Every time a player spends spirituality on an ability (`SoulCore.setSpirituality` going down: `SoulCore` writes it itself), a cast is written where they stand: who, their Pathway and Sequence, where, when. At most one a second for each player, kept a minute (`KEEP_TICKS`), not saved.

```java
for (Residue.Cast cast : Residue.near(sl, center, 64, 1200)) {   // newest first
    MyFx.trace(viewer, cast.at(), ProfanePresbyter.pathwayColor(cast.pathway()));
}
```

`Cast` is `caster`, `pathway`, `sequence`, `at`, `dimension`, `tick`, and `age(sl)`. The Paragon's Survey from Arcane Scholar.

## Cooldowns: for single keys

The wheels keep their own cooldowns; a single ability key can have one too, with the wheels' message.

```java
if (!Cooldowns.ready(player, "my_pathway_flask", "Compound Flask")) return;   // "Compound Flask is ready again in 1.5s."
if (!Spells.paySpirituality(player, 250)) return;
Cooldowns.start(player, "my_pathway_flask", 40);
```

`left(player, key)` (ticks, 0 = ready), `reset(player, key)`, `seconds(ticks)` ("1.5s"). `Cooldowns.addScale(player -> 1.5f)` (once, in a static block) makes every cooldown a player starts longer or shorter while it says so, single keys and every wheel alike (`AbilityWheel.cooldownFor` asks `Cooldowns.scaled`): the enemies in a Mechanical Heaven. Check it with the other "can it be cast" checks and start it after the cast went off. Saved on the player in game time.

A key with no cooldown at all (a Pathway that wants spirituality as the only limit on its keys):

```java
Cooldowns.addFree(Cooldowns.keysStartingWith("my_pathway_"));                    // once, in a static block
Cooldowns.addFree(Cooldowns.keysStartingWith("my_pathway_", "my_pathway_beam"));  // every key but that one
Cooldowns.addFree((player, key) -> ...);                                          // any rule
```

A free key is always `ready`, `start` does nothing for it and `left` is 0; the wheels keep their own cooldowns. Paragon, Door, Condenser and Justiciar do this behind a `KEY_COOLDOWNS` switch in their main class, and give every wheel `.quickCastCooldown(false).quickCastCost(QUICK_CAST_COST)` with `QUICK_CAST_COST = 3f`: a pick from the wheel waits for its cooldown, a sneak recast does not and costs 3 times as much.

## CastCheck: why a cast is refused

`combat/CastCheck` asks the usual "can it be cast" questions in order and says the first one that fails on the action
bar. A sealed artifact's power (`UniquePower`) that refuses through it keeps its own line on screen: the item does not
add its generic "found nothing to act on" after it.

```java
if (CastCheck.check(player).style(ChatFormatting.GRAY).fx(MyFx::refused)     // colour of the line, a look for any refusal
        .form(inKeyForm(player), "It needs the key in your hand.")
        .notHidden(hidden(player), "In the spirit world you touch nothing.")
        .unless(full(player), "It holds all it can.")                         // or .require(ok, why)
        .rested(restLeft(player), "It rests for %s s more.")                  // ticks left; %s = whole seconds, rounded up
        .quietly(!busy(player))                                               // stop without a word (something else shows why)
        .canMove("Something holds you where you are.")                       // Teleport.canGo
        .refused()) return false;
```

Every argument is worked out before the chain runs, so keep them cheap and free of side effects (`require(() -> ...,
() -> ...)` waits until the earlier checks passed). Each takes a `String` or a `Component`; `rested` also takes
`left -> Component` for a translated line. `ok()` / `refused()` say the refusal once; `why()` reads it without saying it
(tests, tooltips). A refusal anywhere else in the cast is `return CastCheck.refuse(player, "Why.")` (false, so it can be
returned; `refuse(player, why, ChatFormatting...)` styles it, `refuseQuietly(player)` says nothing).

## Contagion: it passes from one enemy to the next

Something one enemy carries for a while and then passes on to the enemies nearest to it, which carry it and pass it on in their turn, stronger each time. A plague, a curse that spreads, a fire that leaps from body to body.

```java
Contagion.spread()
        .lasts(100)                                       // each one carries it for 5 seconds
        .every(20, (victim, stage) -> Spells.strike(player, victim, 5f * (float) Math.pow(1.5, stage - 1)))
        .passesTo(2, 3)                                   // then it jumps to 2 or 3 of the nearest
        .reach(8)
        .generations(4)                                   // the 4th one to carry it passes it on no more
        .maxVictims(24)
        .travel(10)                                       // a jump takes half a second
        .onCatch((victim, stage) -> DemonessFx.plagueMark(sl, victim, 100, stage, "my_pathway_plague"))
        .onRunOut((victim, stage) -> DemonessFx.plagueBloom(sl, victim))
        .onPass((from, to, stage) -> DemonessFx.plagueJump(sl, from, to))
        .start(player, sl, target);
```

| Part | What it does |
|---|---|
| `Contagion.spread()` | A new one. Nothing happens until `.start(...)` |
| `.lasts(ticks)` | How long one carries it before it passes on (default 100) |
| `.every(ticks, (victim, stage) -> ...)` | What it does to whoever carries it, every `ticks` ticks (the first time `ticks` after they caught it) |
| `.passesTo(count)`, `.passesTo(min, max)` | To how many new ones it passes each time, nearest first (default 1) |
| `.reach(blocks)` | How far it can jump (default 6) |
| `.generations(stages)` | The first one carries stage 1, every jump adds one; the one who carries the last stage keeps it (default 3) |
| `.maxVictims(count)` | How many can catch this outbreak in all (default 12) |
| `.travel(ticks)` | How long a jump takes; the new one catches it then (default 10) |
| `.notOnDeath()` | One who dies while carrying it takes it with them. Without this it jumps on from where the body fell |
| `.onCatch`, `.onRunOut`, `.onPass` | Someone caught it (the first one too) / someone's time with it is up, right before it jumps on / it jumps |

Good to know:

- **`stage` is how it gets stronger**: 1 on the first one, 2 on the ones it jumped to, and so on. Scale your damage, the size of the mark, its color with it.
- **Nobody catches the same outbreak twice**, so it always moves outward. Two casts are two outbreaks: both can be on the same enemy.
- It stops when its owner dies, logs out or leaves the dimension. Build a new one for every cast; it is not saved.

Used in `plague` in `Demoness.java`.

---

## Fallen: the dead that can rise

Every mob that dies is written down for a while: what it was, where it fell, which way it faced, when. Players, bosses (`Fallen.MAX_HEALTH`, 150, or more) and summons that vanish are left out.

```java
for (Fallen.Body body : Fallen.near(sl, spot, 10, 200)) {        // fell within 10 blocks in the last 10 seconds, nearest first
    if (!Fallen.take(body)) continue;                             // taken: no other cast raises it
    showItRising(body.where());
    Later.run(sl, 14, () -> Fallen.rise(body, player, sl, 600));  // up again as what it was, fighting for the player
}
```

| Part | What it does |
|---|---|
| `Fallen.near(sl, center, radius, maxAgeTicks)` | The bodies that fell there lately, nearest first |
| `Fallen.take(body)` | Takes it off the list so nothing finds it again. `false` if something took it first |
| `Fallen.rise(body, master, sl, ticks)` | Spawns what it was where it fell (a skeleton as a skeleton, a baby as a baby) as a `Marionette.summon` of `master` for `ticks`: it fights for them and vanishes after, with no drops. `null` if it cannot (not a mob, no room, it never really died) |
| `body.type()`, `where()`, `yaw()`, `tick()`, `age(sl)`, `baby()`, `id()` | What was written down |

- Bodies are forgotten after `Fallen.KEEP_TICKS` (400). Nothing is saved: a restart forgets them all.
- Take a body when you start showing it rise and `rise` it when the look is done; `rise` takes it too if nobody did.
- A death that a `DeathWard` cheats is written down all the same, but `rise` sees that it is still up and does nothing.
- Used by Raise the Dead and Death Sentence (`raiseTheDead`, `sentenceFalls` in `ChainedZombie.java`).

**Sharing the dead.** Several powers want the same corpse, so two rules keep them apart:

```java
Fallen.addBodiless(entity -> MyThings.isMine(entity));   // once: this kind leaves nothing when it dies. Not written down here, not in
                                                         // KillMemory, and no soul for The Hanged Man or The Death Lantern
Fallen.leavesNoBody(entity);                             // ask it before you take something from a dead one yourself
Fallen.claim(dead);                                      // you took its soul: the body stays on the list for those that raise bodies
Fallen.isClaimed(dead);                                  // ... but a power that wants only the untouched dead leaves it
```

A power that should come last (The Last Hourglass's Sand Husks) waits a second or so after the death and then looks whether the
body is still on the list: whoever raised it meanwhile has taken it.

---

## Hurled: loose things thrown

A loose thing in the world (a dropped item, an arrow, an armor stand, a boat) lifted and thrown at an enemy by a power: a poltergeist, a puppeteer's strings. Find them with `Spells.looseThingsAround`, then throw each one.

```java
List<Entity> things = Spells.looseThingsAround(player, sl, player.position(), 16);   // nearest first
for (int i = 0; i < things.size(); i++) {
    Hurled.at(things.get(i), player, enemy)
            .risesFor(12 + i * 2)                       // floats up first, one after another (default 0)
            .speed(1.4)                                 // blocks a tick (default 1.2)
            .damage(10f)                                // to the first enemy it touches (default 6)
            .lasts(60)                                  // ticks of flight before it gives up and falls (default 60)
            .onLaunch(thing -> MyFx.whoosh(sl, thing))
            .onTrail(thing -> MyFx.trail(sl, thing))    // every tick it flies
            .onHit((thing, victim) -> MyFx.thud(sl, thing.position()))
            .launch(sl);                                // false if it cannot be thrown (gone, already flying)
}
```

| Part | What it does |
|---|---|
| `Hurled.at(thing, owner, target)` | A new throw. Nothing happens until `.launch(sl)` |
| `.risesFor(ticks)` | It floats straight up this long before it flies |
| `.speed(blocks)`, `.damage(amount)`, `.lasts(ticks)` | How fast, how hard, and how long it may fly |
| `.onLaunch`, `.onTrail`, `.onHit` | It starts flying / every tick of the flight / it hit someone (after the damage) |
| `Hurled.isFlying(entity)` | Being thrown right now |

- **What it carries itself** flies straight at the target's middle every tick with no gravity, hits the first of the owner's enemies it touches (`Spells.strike`, so the hit is the owner's), bounces off and drops. It falls when it bumps into a wall, when its time is up, or when the target is gone. A dropped item cannot be picked up while it flies.
- **A projectile is different**: its owner becomes the thrower and it is shot at the target, then flies and hits as it always would (an arrow does an arrow's damage). `damage` and `onHit` are not used for it. An arrow stuck in a wall is pulled out first.
- Nothing here touches blocks. Not saved: if the server stops mid-flight, the thing falls where it was.
- Used by Animate Objects (`animateObjects` in `ChainedChains.java`).

---

## Reel: drawn along a line

An entity is drawn straight to a point, fast, the way a grappling line pulls: a player swinging to a ledge, a mob yanked in, everyone tangled dragged to the middle.

```java
FallGuard.protect(player, 200);                         // no fall damage when they land
Reel.in(player, () -> anchor)                           // the point, asked again every tick (null = let go)
        .speed(1.6)                                     // blocks per tick at most (default 1.4)
        .stopAt(1.2)                                    // close enough: arrived (default 1.2)
        .lasts(30)                                      // lets go after this long anyway (default 40)
        .onArrive(() -> Spells.sound(sl, anchor, SoundEvents.SPIDER_STEP, 1f, 1f))
        .start(sl);

Reel.in(mob, () -> Spells.casterStillHere(player, sl) ? player.position() : null).speed(1.2).start(sl);   // to a moving point
```

- It goes straight at the point, up and down too, slowing a little as it gets close. Every tick its fall counter is reset.
- It does not go through walls: it lets go once it has not moved for `Reel.STUCK_TICKS` ticks (6).
- It stops when the entity dies or leaves the level. `.onEnd(() -> ...)` runs however it ended.
- `Spells.pull` is the soft version: sideways only, call it again and again for a steady drag (a tornado drawing things in).

Used in `webSwing` and `drawInFate` in `Demoness.java`.

---

## Teleport: from here to there

The one place to move someone at once. It asks whether they may go (a Teleport root, or a hold such as a Decree against
passage), puts them there, takes the fall off and, if asked, ends the control on them. Every Door door, hop and blink.

```java
Teleport.of(player).go(sl, there);                          // false (nothing happens) when rooted
Teleport.of(player).fallGuard(40).unbinding().go(sl, there);   // no fall damage for 2 s; mind control lets go (Unbound)
Teleport.of(player).ignoringTeleportRoots().go(sl, there);  // an Apprentice's Door Opening
Teleport.canGo(entity)                                      // ask first, so a refusal costs nothing
Teleport.fits(entity, sl, feet)                             // its body fits there (any entity, not only players)
Teleport.standNear(entity, sl, wanted, 3)                   // the nearest spot within 3 blocks where it fits, or null
Teleport.WallPass pass = Teleport.throughWall(player, sl, 6);   // the wall right ahead (no thicker than 6): face() and exit()
Teleport.addListener((entity, from, to) -> ...)             // once: told after every teleport made through here
Teleport.of(player).fallGuard(40).goTo(otherLevel, there);  // into another dimension too (the game's TeleportTransition)
ServerLevel there = Teleport.levelNamed(server, anchor.dimension());   // a dimension kept as text (Level.dimension().toString())
```

`Spells.blinkSpot` (toward the crosshair) and `Spells.freeSpotNear` (to the side) find where to go.

### StructureFinder: the way to a structure

The game's own search (`/locate`, explorer maps) loads chunks on the server thread and can hold everyone up for seconds. This one works the answer out from the world's seed on a worker thread and loads nothing. Use it wherever a power knows where something is.

```java
StructureFinder.nearest(sl, player.position(), List.of("fortress"), found -> {      // on the server thread, some ticks later
    if (found == null) return;                                                      // none within RANGE
    found.at();  found.distance();  found.id();                                     // "minecraft:fortress"
});
StructureFinder.exists(sl, List.of("#village"));                                    // can one stand in this dimension at all
StructureFinder.direction(from, to);                                                // "north-east"
```

Names are structure ids, or tags with a `#`; `minecraft:` may be left out. Several names: the nearest of any of them.

**A whole ability.** A homesick creature tells the way:

```java
static AbilityWheel.Result askTheWay(ServerPlayer player, ServerLevel sl) {
    List<String> places = List.of("#village");
    if (!StructureFinder.exists(sl, places)) {
        Spells.tell(player, Component.literal("There are no villages in this world."));
        return AbilityWheel.Result.REFUSED;
    }
    StructureFinder.nearest(sl, player.position(), places, found -> {
        if (player.isRemoved() || player.level() != sl) return;                     // whoever asked may be gone by now
        Spells.tell(player, Component.literal(found == null ? "None that I know of."
                : "A village: " + StructureFinder.direction(player.position(), found.center()) + ", " + Math.round(found.distance()) + " blocks."));
    });
    return AbilityWheel.Result.DONE;
}
```

Good to know:
- The answer never comes in the middle of a cast that found something to look for, so check in it that the player is still there. When nothing can stand in the dimension it is told `null` at once.
- It knows where a structure is planned, not whether it still stands. One placed by command, or grown under an older version of the game, it does not see.
- `at()` is the middle of its chunk at height 0: only x and z mean something.
- It looks `RANGE` (12000) blocks far and gives up after 6 seconds with the best it has.
- First user: Taste of Memory of the Tail Devourer Pathway (`Memories`), which also has a list of which creature knows which place.

## DeathSaves: the rules every save from death shares

For anything that keeps a killing blow from killing (a `UniquenessBoon.savesFromDeath`, a `LivingDeathEvent` listener):
a paper figurine, a marionette taking your place, a miracle, a resurrection, a door opening under you. Every save refuses
the same things and undoes the blow the same way. What it does after saving is `StandBack` (or its own).

```java
DeathSaves.Check save = DeathSaves.check(player, source)   // what killed them
        .price(w.uniqueness())                             // a uniqueness's own price is never waived
        .voidToo()                                         // this save may catch a fall out of the world
        .rules(Decree.Rule.STAND_INS);                     // a Decree against stand-ins forbids it
if (!save.ok()) return false;                              // asks only: nothing counted, nothing spent
// ... find where they go, what it costs ...
if (!save.claim()) return false;                           // asks again and counts a Decree Violation where one forbids it
DeathSaves.undoBlow(player);                               // back to the health before the blow (fallback: 20% of max)
DeathSaves.grace(player, 20);                              // no attack lands for 20 ticks (the rest of a volley)

DeathSaves.allowed(player, source, allowVoid) && DeathSaves.spend(player)   // short form for a resurrection (Rule.RESURRECTION)
DeathSaves.healthBefore(player)   DeathSaves.lethalAmount(player)          // the blow, noted at LivingDamageEvent LOWEST
DeathSaves.inGrace(player)   DeathSaves.endGrace(player)
```

Never caught: no one, spectators, `/kill`, damage that ignores every protection (the void only with `voidToo`), a strike made
to pierce wards (`Spells.isPiercing`), a uniqueness's own damage type (`price`). The blow is noted for players only, and only
for the tick it landed and the next one; a death with no damage event (a `kill()` from code) has none: `healthBefore` gives
the fallback, `lethalAmount` 0. Absorption is not given back. Not the same as `History.ago` (health some seconds back).

Used by the Fool's Paper Figurine Substitute and Marionette Interchange (and its Miracle and Resurrection).

## Charges: a recharging pool of uses

A few uses that come back with time, kept in a uniqueness's per-player state (or any tag): saved with the player.

```java
Charges figurines = Charges.of(w, "fool_figurine", 3, 20 * 45);   // 3 uses; one back 45 s after the last use
figurines.left()   figurines.full()   figurines.ticksToNext()
if (figurines.take()) ...                                          // spends one (false when none was left)
int back = figurines.catchUp();                                    // in second(): how many just came back (for a note)
figurines.give(1)   figurines.refill()   figurines.empty()
Charges.of(w, "fool_resurrection", 4, 24000).allAtOnce()          // all back together when the wait runs out (a day)
Charges.of(tag, gameTime, "key", max, recharge)                     // in any tag, read at a given time (tests)
```

A new player starts full. Every use waits its own `rechargeTicks`, counted from the last use (or from the last one that came
back), so three spent in a row come back one after another.

## SequenceGate: a boon gated by Sequence

A boon written for one uniqueness but in its own class can read its Sequence without naming the uniqueness (its class may
not exist yet, or the boon may be shared):

```java
public static final int SEQUENCE = 7;
@Override public int minLevel() { return SequenceGate.level(this, SEQUENCE); }   // owner's requiredLevel(7); 0 if no owner
SequenceGate.owner(boon)                                                         // the uniqueness that holds it (or null)
```

It finds the uniqueness whose `boons()` holds the boon (or an `onlyInMode` wrapper of it) and remembers it.

## StandBack: standing back up after a save

What a save from death does once it has decided to save (a `UniquenessBoon.savesFromDeath`, a ward, a resurrection).
The save decides WHETHER (its price, its charges, the shared rules in `DeathSaves.allowed`); `StandBack` does the HOW, so
every save looks after the player the same way. It never moves them unless asked.

```java
StandBack.up(player, .5f, StandBack.GRACE);       // half health (at least 1, never lowered), harmful effects and fire off,
                                                  // fall reset, full air, Resistance V for 2 s, mobs within 24 blocks forget them
StandBack.lose(level, player, 16);                // only: every mob within 16 blocks that hunted them stops (how many)
Vec3 back = StandBack.spotNear(player, diedAt);   // a safe place there or within 8 blocks (no lava, fire or void); below the
                                                  // world it looks above where they fell. Null: none (save in place, or not at all)
if (back != null) StandBack.place(player, back);  // through Teleport (a root or Decree still holds them: false), fall guarded
StandBack.safeHere(player)                        // they stand somewhere safe right now
Vec3 there = StandBack.spotNear(player, nether, anchor);   // the same in any other level (its chunk is loaded); then Teleport.goTo
```

`safeHere` and `spotNear` look 64 blocks down: high over the End's void they still say yes. Where somebody has to stand for a
while, ask `SafeSpots.overGround(level, spot)` as well: there is something to land on straight under it, however far down.

Used by the Fool's Miracle and Resurrection, and by The Fate Spindle's Eternal Life in every dimension.

## Unbroken: it had never been broken

The world remembers what others broke, blew up or burned down, for a Minecraft day (20 000 blocks for each world, not saved).

```java
Unbroken.mend(sl, at, 32, 24000, by -> by != null && by.equals(thief), (pos, state) -> look(pos));   // how many blocks stand again
Unbroken.broke(sl, pos, state, who);     // your power has taken a block away for good, and it is no BreakEvent, blast, fire or destroyBlock
```

`by` is the player who did it, or null for a blast, a fire or a creature. Leave out whoever would get the blocks they dug a second time. Only empty places are filled, and chests come back empty.

## Wounds: what they have suffered

```java
Wounds.suffered(target, 400);        // health lost in the last 20 seconds (at most a minute back)
Wounds.sinceFightBegan(target);      // a fight is over when nothing has hurt them for 20 seconds
Wounds.kinds(target, 400);           // Set of BURN, POISON, FALL, FROST, OTHER
Wounds.forget(target);
```

For everybody, creatures and players, after armour and shields. Healing changes nothing here: compare with the missing health if only open wounds count. Not saved. One more kind: a value in `Kind` and a line in `kindOf`. Used by the Fool's Old Wounds.

## KeptPlaces: a place, recorded

```java
KeptPlaces.keep(sl, player.position(), 16, "my_pathway/" + player.getUUID());     // the same name again replaces it
KeptPlaces.has(server, name);     KeptPlaces.forget(server, name);
KeptPlaces.stands(caster, sl, here, name, 800);      // 40 seconds, through BorrowedBlocks. How many blocks change
```

Saved with the world. At most 24 blocks each way and 12 creatures, which are only looks (`Guise`). Chests, signs and bosses are left out. To end it early: `BorrowedBlocks.giveBack(sl, here)`. Used by the Fool's own Scene from the Past.

## LentForm: a form that is not theirs

```java
LentForm.lend(player, "Door", 600);      // 30 seconds at their own Sequence; false: they wear one already, or nobody can lend that one
LentForm.pathways();   LentForm.is(player);   LentForm.of(player);   LentForm.end(player);
```

It ends with its time, on death and on logout. One more Pathway: a `lendsForm(player, sl)` that puts its form on without asking for the Pathway, and one line in `LentForm`. A form that ends itself when its wearer is of another Pathway has to let `LentForm.is(player)` pass.

## Rewind: a moment to go back to

What someone was some seconds ago, or at one moment you keep yourself: health, absorption, effects, fire, air and hunger. Never their
place (`History`, `Teleport`), their items, experience or any block.

```java
Rewind.remember(player, 10);              // once a second: keeps the last 10 seconds
Rewind.restore(player, 5)                 // as they were 5 s ago; false when nothing is remembered, or OneWay holds them
Rewind.moment(player, 5)   Rewind.forget(player)

Rewind.Moment then = Rewind.now(player);  // one moment, yours to keep: a mark, a save point
Rewind.put(player, then);                 // back to it, the dying too (at least 1 health). Asks nobody: ask OneWay.stops(player, null) first
```

A `Moment` is a plain record: to leave something out (The Fork never feeds anybody), put a new one with that part as it is now.
Absorption hearts come back as they were, not filled up by the effect that returns, and a `SparingWither` comes back as one that never
kills. Kept in memory only.

Used by the Black Emperor's Annulment, Eternal Aeon's Return to the Past and The Fate Spindle's Fork.

## Graft: an attack sent back at its sender

A shot turned round onto its shooter, or a blow landing on the one who struck instead. The caller rolls its own chance and
checks friends; `Graft` only sends. A shot sent back is marked and a blow sent back is a thorns hit, so two wielders who
both reflect never bounce one attack between them.

```java
// a UniquenessBoon.deflects (a shot is about to hit the wielder): true = skip the hit
if (shot.getOwner() instanceof LivingEntity shooter && !Graft.grafted(shot)) return Graft.projectileBack(shot, shooter, player);
// an exact copy (damage, potion, pierce) comes out 1.6 blocks in front of the shooter aimed at their body; the original is
// gone; the kill is the player's (a trident or ender pearl keeps its owner). False: nothing changed

// a UniquenessBoon.taken (a blow lands on the wielder)
LivingEntity attacker = Graft.attackerOf(source);       // the living attacker, null for falls, fire, explosions, hits sent back
if (attacker != null && Graft.blowBack(player, attacker, amount)) return 0;   // a thorns hit from the player; they take none

Graft.copy(sl, shot)                                     // an exact copy of any shot, not yet in the world (null if it will not copy)
Graft.isSentBack(source)                                 // a hit that was itself sent back: never send it again
```

Used by the Fool's Grafting.

## Threats: what is about to hit someone

Danger found before it lands, for any "sense danger" power (the Fool's Danger Intuition, a warning drawback, a mob that
flinches away). It only looks; it changes nothing. Friends (`Spells.isFriend`) never count.

```java
List<Threats.Threat> all = Threats.incoming(player, sl, 24, 20); // within 24 blocks, landing within 20 ticks, soonest first
Threats.Threat worst = Threats.first(player, sl, 24, 20);       // the soonest one, or null
worst.kind()     // SHOT     a shot whose straight path passes within HIT_RADIUS of their body (gravity left out)
                 // AIMED    a bow drawn or a crossbow loaded at them (a mob targeting them, or anyone whose look meets them)
                 // FUSE     a creeper within FUSE_RANGE whose fuse burns
                 // CLOSING  a mob targeting them within CLOSING_RANGE, outside their view (BLIND_ANGLE degrees off their look)
worst.source()   worst.from()   worst.ticks()                   // what, from where, about how soon (0 = now)
Component where = Threats.side(player, worst.from());           // "behind you", "to your left", "above you"...
Threats.inView(player, point)   Threats.aimsAt(looker, body)   Threats.drawing(entity)
```

## HitForecast: how hard is what is coming

`Threats` knows that something comes, `Intentions` what one creature is up to. `HitForecast` puts the two together and a number on it: for a
warning that speaks only of big hits, a ward that raises itself in time, a mob that saves its dodge for the blow that matters.

```java
for (HitForecast.Blow blow : HitForecast.coming(player, sl, 24, 20)) {     // within 24 blocks and 20 ticks, the soonest first
    blow.kind();              // SHOT, AIMED (a bow drawn at them), BURST (a creeper), CAST (a power being prepared), STRIKE (hands)
    blow.source();            // the shot, or whoever is about to do it          blow.by(): who is behind it, or null
    blow.damage();            // the health it would take, armour, Resistance and difficulty counted
    if (blow.share(player) >= .25f) warn(player, blow.from());             // a quarter of what they have left; 1 or more kills
}
HitForecast.Blow worst = HitForecast.worst(player, sl, 24, 20);            // the hardest of them, or null

HitForecast.add((kind, source, victim, sl) -> source instanceof MyMeteor ? 40 : -1);   // once, in a static block; -1: not mine to say
```

It is a guess from what can be seen (an arrow's speed, a mob's attack damage, what a mob ability of that Sequence does, the game's own sum for a
blast). Enchantments, wards and boons are left out. A player's own swing is never foretold, and friends never count.

Also new for whoever looks at many creatures often: `Intentions.begunBy(creature, sl)` (only what is under way already, cheap) and
`Intentions.untilItStrikes(mob, target)` (ticks until its hands reach them). Used by The Fate Spindle (Fate Sensation, Danger Premonition).

`HitForecast.addUnwarned(who -> ...)`, once in a static block: while it says true, nothing warns this one (the Fool: three eyes closed).

## Intentions

What a creature is inclined to do next, read from whom it hunts, what it holds, what it winds up and how it is doing. For whatever reads minds: a sight that shows it, a warning, a mob that answers it. Works on mobs and players, for any class.

```java
Intentions.Intent now = Intentions.of(creature, sl);      // never null: WANDER when it wants nothing
now.kind();                  // what (the table below)
now.at();                    // whom it means, or null
now.means(player);           // is it them?
now.soon();                  // ticks until it happens, as far as one can tell; -1: no telling
now.what();                  // a word for it: "Fire Charge", "bow", "fuse", or ""
now.underWay();              // it has begun already: a drawn bow, a spell half cast, a burning fuse
now.threatens(player, 20);   // would hurt them within a second
now.kind().isHarm();         // STRIKE, SHOOT, CAST and BURST

Intentions.preparing(creature, sl);           // only a power or a fuse on its way out right now (CAST or BURST), or null
Intentions.advice(viewer, creature, sl);      // the best answer in one short sentence: "It prepares Fire Charge. Interrupt it."
```

| Kind | When |
|---|---|
| `STRIKE` | It hunts somebody and has nothing better than its hands. `soon` comes from the distance and how fast it walks |
| `SHOOT` | It draws a bow, a crossbow or a trident, a ghast opens its mouth (`soon` is set). Or it hunts somebody with such a weapon in hand (`soon` is -1) |
| `CAST` | It is casting, playing a `Performance`, or a guardian's beam charges (`soon` is set). Or it is a Beyonder mob and that power is what it would most likely use next (`soon` is -1) |
| `BURST` | A creeper whose fuse burns |
| `FLEE` | It is afraid, panics or avoids somebody |
| `HEAL` | It eats or drinks |
| `HIDE` | It looks for shade, or is hidden or invisible |
| `GUARD` | It holds up a shield |
| `WANDER` | Nothing. `what()` is "asleep" when it sleeps |

A player's intention is a guess: from what they hold, whom they look at, whether they run from a fight, and what they cast in the last 5 seconds.

**Example: a sight that marks everyone who is after you.** Call it every half second.

```java
static void readMinds(ServerPlayer player, ServerLevel sl) {
    for (LivingEntity one : Spells.livingAround(player, sl, player.position(), 24)) {
        if (Information.blocked(player, one)) continue;              // some minds cannot be read: this is yours to ask
        if (Intentions.of(one, sl).means(player)) EntitySight.show(player, one, 15);
    }
}
```

**Example: a mob that answers what its enemy does.**

```java
switch (Intentions.of(enemy, sl).kind()) {
    case SHOOT      -> takeCover(mob);
    case HEAL       -> chargeAt(mob, enemy);
    case CAST       -> silence(mob, enemy);
    default         -> strike(mob, enemy);
}
```

**An intention of your own.** One line, once, in a static block. Return `null` when it is not your case. The newest rule is asked first, and all of them before the built-in ones.

```java
static {
    Intentions.add((creature, sl) -> isAboutToFlood(creature)
            ? new Intentions.Intent(Intentions.Kind.CAST, null, 40, "Flood") : null);      // kind, at whom, ticks, a word for it

    Intentions.addAdvice((viewer, creature, intent, sl) ->
            intent.what().equals("Flood") ? "Get to high ground." : null);
}
```

You need no rule for a `Performance` or for an ability of a `DirectedCaster`: those are read by themselves.

### Breaking it off

```java
Intentions.breakOff(creature, sl, 40);      // whatever it had begun comes to nothing, and it cannot cast for 2 seconds
Intentions.breakOff(creature, sl, 0);       // only that: it may start again at once
```

Stops what it does with its hands, its performance, its running goals, a creeper's fuse, and through `Silence` whatever it channels or winds up. The ticks are taken as they are: use `Spells.holdLength(creature, 40)` to make them shorter for bosses and players.

Different from its neighbours: `Threats` answers "what will hit *me* within the next moments" and knows projectiles. `Intentions` answers "what does *this one* want", also when it is no danger at all. Used by the Everlasting Pathway for Read the Heart, Running Commentary and Oratory.

## Remarks

A list of things somebody can say about a creature. Each knows when it fits and what it does. The list picks the one that matters most right now, says it aloud over the speaker's head (`SpokenWords`) and does it. The same creature never hears one of the last two things again while something else fits.

```java
Remarks.Remark said = Remarks.TAUNTS.make(speaker, target, sl, 1f);   // picks, says and does it. 1: as strong as it is meant
said.id();                                                            // "burns", for your own look. 'said' is null when nothing fits
Remarks.TAUNTS.best(speaker, target, sl);                             // only which one it would be
Remarks.PRAISE.make(speaker, friend, sl, 2f);                         // 2: level II
```

### Adding your own remark

Copy this into a static block of your class. From then on everybody who makes a Remark can say it.

```java
static {
    Remarks.TAUNTS.add("soaked",                                                   // its name
            (speaker, target, sl) -> target.isInWaterOrRain(),                       // when it fits
            (speaker, target, sl, strength) -> Weight.put(target, 1, 100),           // what it does
            "You are dripping.", "Did it rain?");                                    // what is said: one of these
}
```

If several fit, the weightiest is said. Yours weighs 100 unless you say otherwise, and of two that weigh the same the older one wins:

```java
Remarks.TAUNTS.add("crowned", 125, (speaker, target, sl) -> isKing(target), (speaker, target, sl, strength) -> dethrone(target), "Nice hat.");
Remarks.TAUNTS.addFirst("traitor", ...);         // before everything that is there so far
```

Use `strength` for whatever grows with the speaker (`Spells.strike(speaker, target, 2 * strength)`). Keep the words short, dry and human.

| `TAUNTS` | Weight | When | What it does |
|---|---|---|---|
| `casts` | 140 | It casts something, or its fuse burns | Broken off, no powers for 2 s |
| `runs` | 130 | It flees | Rooted for 1.5 s |
| `burns` | 120 | It is on fire | Burns 5 s longer, 1 more damage a second |
| `wounded` | 110 | Under 40% health | 2 damage, bleeds for 5 s |
| `airborne` | 100 | 2 blocks of air under it | Dragged down, 3 damage when it lands |
| `wades` | 90 | In water | Heavy for 5 s |
| `missed` | 80 | Missed or was blocked in the last 5 s | Misses 40% of its blows for 5 s |
| `armed` | 70 | Holds something | Lets go of it for 2 s. A mob takes it back by itself |
| `great` | 60 | A boss | 15% less damage for 6 s |
| `alone` | 50 | None of its own within 12 blocks | Afraid for 4 s |
| `crowd` | 40 | 3 or more of its own within 8 blocks | The nearest attacks it for 5 s |
| `hunts` | 30 | It hunts the speaker | Forgets them for 3 s |
| `still` | 20 | It stands still | Takes 15% more damage for 6 s |
| `dull` | 0 | Always | Weakness for 4 s |

| `PRAISE` (30 s) | Weight | When | What it gives |
|---|---|---|---|
| `shoots` | 140 | Draws a bow, or shot in the last 4 s | Shots do 20% more for each level |
| `hurt` | 130 | Under 60% health | Regeneration |
| `strikes` | 120 | Struck something in the last 4 s | Strength |
| `digs` | 110 | Dug in the last 4 s | Haste |
| `runs` | 100 | Sprints | Speed |
| `idles` | 0 | Always | Luck |

### A list of your own

For a prophet's warnings, a jester's jokes, a judge's verdicts:

```java
static final Remarks VERDICTS = Remarks.create()
        .add("thief", 120, (judge, one, sl) -> stole(one), (judge, one, sl, strength) -> Disarm.apply(one, 60), "Put it back.")
        .add("innocent", 0, (judge, one, sl) -> true, (judge, one, sl, strength) -> {}, "Go home.");      // one that always fits

VERDICTS.make(judge, accused, sl, 1f);
```

`.repeats()` after `create()` lets the same thing be said again at once (`PRAISE` does that).

### How long a remark holds

`Remarks.hold(speaker, target, 40)` is 40 ticks, shorter for bosses and players (`Spells.holdLength`). Use it inside a remark that roots, silences or frightens. A Pathway whose voice holds some of them longer says so once, and the longest answer counts:

```java
Remarks.addHold((speaker, target, ticks) -> isMyListener(speaker, target) ? ticks : 0);      // 0: nothing to say about this one
```

### What it did lately

```java
Remarks.lately(entity, Remarks.Deed.MISSED, 100);      // in the last 5 seconds? STRUCK (by hand), SHOT, MISSED, DUG
Remarks.note(entity, Remarks.Deed.MISSED);             // tell it of a miss of your own making (a dodge, an illusion)
```

Noted by itself: blows, shots, shots that hit a block, blows a shield took, blows that fail through `Falter`, digging. Remembered for 30 seconds.

Good to know:
- `make` does not ask whether the target can hear. Ask first: `Voice.hears(target, speaker, 20)`.
- `make` costs nothing and adds no damage of its own. The Everlasting Pathway's Remark puts 4 damage and 15 `Resonance` on top.
- Speakers may be mobs. A mob made to praise its friends needs nothing but `Remarks.PRAISE.make(mob, friend, sl, 1f)`.

## Dodge: leap clear of a blow

A hop out of the way to a spot they fit in and can see (`Spells.freeSpotNear`): never off a cliff (more than 3.5 blocks
down) or into a wall; the fall is guarded (`FallGuard`). It does not look for lava. The caller rolls its own chance and cancels the hit; `Dodge` only moves.

```java
if (Dodge.catchable(source)) ...                     // a blow or shot with someone behind it; never /kill, the void, or a hit
                                                     // that ignores every protection
Dodge.free(player)                                   // may leap now: no mount, not asleep, not rooted or held
boolean leapt = Dodge.leap(player, sl, Dodge.awayFrom(player, attacker.position()), 3, .45);
                                                     // about 3 blocks that way with .45 lift; false (nothing moved) when
                                                     // they cannot move or every way is blocked: let the hit land
Dodge.acrossShot(shot, left)                         // a direction across a shot's path (sidestep), a little away from it

// a UniquenessBoon.deflects is asked every tick the shot touches them: roll once
if (Dodge.dodged(player, shot)) return true;         // already dodged: let it pass again, no new roll
if (roll && Dodge.leap(...)) { Dodge.remember(player, shot); return true; }
```

Used by the Fool's Danger Intuition.

## BigHits: is this a big hit

```java
if (BigHits.is(player, amount, 5, .25f)) ...         // at least 5 and at least a quarter of their max health
BigHits.intoGround(sl, player, 30);                  // 30 bits of the block underfoot burst around their feet (none in the air)
BigHits.ground(player)   BigHits.groundState(sl, player)   // the block they stand on
```

Used by the Fool's Damage Transfer ("half the blow passes into the ground").
## LoseTrack: a mob loses track of its target

A mob that was chasing someone gives up: its target, its brain's attack target and anger at them are dropped and it stops
walking. `ignore` then keeps it from picking them again for a while; the window ends early when they come within
'recognizeWithin' blocks in its sight, or when they hurt it. The unseen counters are for "lose sight of me for N seconds"
powers: call `countUnseen` once a second per mob.

```java
for (Mob mob : LoseTrack.chasing(player, 48)) {          // mobs whose target is the player, nearest first
    if (LoseTrack.countUnseen(player, mob) < 3) continue; // +1 while it cannot see them, back to 0 when it can
    LoseTrack.forget(mob, player);                        // drops target, attack memory and anger; stops its path
    LoseTrack.ignore(mob, player, 200, 3);                // 10 s it will not pick them, unless within 3 blocks in sight
}
LoseTrack.keepUnseen(player, chasing)                     // drop counters of mobs no longer chasing
LoseTrack.resetUnseen(player)                             // the power stopped: start every count over
LoseTrack.ignoring(mob, player) / stopIgnoring(mob, player)
LoseTrack.isTargeting(mob, player)                        // its target, or its brain's attack target
```

Counters clear on logout, death and changing dimension; ignore windows on death. Used by the Fool's Faceless; any
"gray fog", stealth or forgetfulness power can use it.

## Provoked: who struck first

For powers where creatures leave you alone until you strike first (a pacifying aura, subjects that kneel, a truce).
Record the strike in a boon's `struck` (or any hurt hook), and ask with your own window when the creature is about to
pick you (`UniquenessBoon.refusesTarget`). Each striker has their own time, saved with the creature: one player's
strike never provokes it against another. It remembers the last 8 strikers.

```java
Provoked.by(victim, player);                       // the player struck it now
int kin = Provoked.spread(victim, player, 8);      // its own kind (same entity type) within 8 blocks saw it: provoked too
if (!Provoked.within(mob, player, 20 * 60)) ...    // not struck by them in the last minute: it stays calm
Provoked.since(mob, player)                        // ticks since their last strike (Long.MAX_VALUE: never)
Provoked.forgive(mob, player)   Provoked.forgiveAll(mob)   // a truce: as if never struck
```

Pair it with `LoseTrack.forget(mob, player)` to calm a mob that was already chasing. Used by the Chaos Mist's Pacifying
Aura (`ChaosMistAura`).

## HealthTags: health over a mob's head for one player

The viewer alone sees "Name ❤ 7 / 20" floating over the mob (a name packet sent only to them); the mob's real name and
everyone else's view are untouched, and the real name is sent back when the tag goes.

```java
HealthTags.show(viewer, mob);                            // also call it again to refresh the numbers
HealthTags.keepOnly(viewer, mobsNearby);                 // show these, put the real name back on every other
HealthTags.hide(viewer, mob);  HealthTags.clear(viewer);
HealthTags.shownTo(viewer)                                // entity ids with a tag now
HealthTags.text(mob)                                      // the tag's text
```

Cleared on logout and changing dimension. Used by the Fool's Spirit Vision.

## EdgeGuard: would this push carry them off an edge?

Walks the push in 0.4-block steps from the feet: a wall at the feet or head stops it (false); a spot with no ground within
'maxDrop' blocks below means a fall (true). A one-block step down with maxDrop 1 or more is not a fall.

```java
EdgeGuard.wouldFallOff(player, awayFromAttacker, 3, 2)   // a knockback of 3 blocks: off an edge deeper than 2?
EdgeGuard.wouldFallOff(level, feet, direction, 3, 2)     // the same from any spot
EdgeGuard.groundWithin(level, feetBlock, 2)              // ground at most 2 blocks under this block
```

Used by the Fool's Clown Body (no knockback off ledges).

## Binding: a hold built hit by hit

One entity (the holder) builds a hold on another (the target) one hit at a time. Each `tighten` adds a stack, up to
`maxStacks`. Once nobody else hurts the target for `quietTicks`, the hold takes effect (`onComplete`). A hit from anyone
else (by default anyone not on the holder's side, see `Spells.isFriend`) resets that clock and loosens it by `loosenBy`
stacks; at 0 it slips. It also slips when the target dies, the holder is gone or in another world, `keepWhile` turns
false, or they are further apart than `leash`. A target is held by one holder at a time. Holds live in memory only
(a restart lets them go). Make each binding once, in a static field.

```java
static final Binding THREADS = Binding.of("my_threads")
        .maxStacks(5).quietTicks(200).leash(32)                       // 10 s of quiet, slips past 32 blocks
        .canBind((holder, target) -> target instanceof Mob && !Spells.isGreat(target))
        .keepWhile(holder -> stillHasThePower(holder))                // false: every hold of theirs slips (LET_GO)
        .completeWhen((holder, target) -> roomForMore(holder))        // false: it waits, still held
        .onTighten((sl, holder, target, stacks) -> slow(target, stacks))
        .onHeld((sl, holder, target, stacks) -> slow(target, stacks)) // once a second while held
        .onLoosen((sl, holder, target, stacks) -> {})                 // someone else hurt it
        .onSlip((sl, holder, target, why) -> {})                      // INTERRUPTED, TARGET_GONE, HOLDER_GONE, LET_GO, LEASH
        .onComplete((sl, holder, target) -> takeIt(holder, target));

THREADS.tighten(player, mob)      // stacks now; 0 = refused (canBind, or someone else holds it). The holder's own hits never reset the clock
THREADS.stacks(mob), THREADS.holderOf(mob), THREADS.holds(player, mob)
THREADS.quietLeft(mob)            // ticks still to wait (0 due now, -1 not held)
THREADS.heldBy(player)            // what they hold in their world, nearest first
THREADS.interrupt(mob)            // as if someone else hurt it
THREADS.letGo(mob), THREADS.letGoAll(player)
```

Used by the Fool's Spirit Body Threads.

### Marionettes that wait and take orders

For a group of `Marionette.controlInGroup` whose ability thinks for them (the Fool's `Puppets` and `Orders`). Once, at setup:

```java
Marionette.noStrings("my_group");         // no control bar over them
Marionette.waitsForMaster("my_group");    // they stay when their master is in another world, dead or logged out
Marionette.ownOrders("my_group");         // they do nothing by themselves, and what they cast is on their master's side
```

Then, every half second, `Marionette.send(mob, target)` (also for a cow: it is walked there and made to hit) or `Marionette.send(mob, null)`. `Marionette.sideOf(mob)` is the master, wherever they are online.

## MarionetteGroup: capped marionettes

A named group on top of `Marionette.controlInGroup`, for a power with its own cap ("3 marionettes at most"). Taking one
more when the group is full lets the oldest go, as `controlInGroup` does, so check `full` first if that is not wanted.
The marionettes themselves behave like every other marionette (fight what the master fights, count as their friends).

```java
static final MarionetteGroup MINE = MarionetteGroup.of("my_marionettes", 3);

MINE.take(mob, player, 20 * 60 * 20)   // it is theirs for 20 minutes (again: the time is topped up)
MINE.of(player)                         // alive, loaded, in their world, nearest first
MINE.nearest(player, 16)                // or null
MINE.count(player), MINE.room(player), MINE.full(player)
MINE.isMember(entity), MINE.isOf(entity, player)
MINE.releaseAll(player)
```

A group whose members are held by something other than threads shows no control bar and makes no chain sounds:
`MarionetteGroup.of("my_hollowed", 1).withoutStrings()` (The Last Hourglass's Hollow Leader). When a member's time runs out it drops dead like
any marionette; to let it live, give the strings some slack and `Marionette.release` it before they end.

Used by the Fool's Spirit Body Threads (`FoolMarionettes.of(player)` reads it).

## Escapes: is it getting away from me

The other side of `Fleeing`: a foe that was close in a fight and now runs, flees in fear, or is suddenly elsewhere. For whatever answers that: a foe
that is brought back, a chain that pulls tight, a last shot in the back. Any watcher, any creature.

```java
private static final Escapes WATCH = new Escapes(12, 16, 64);      // it was within 12, is gone from 16 on, and counts up to 64 blocks

switch (WATCH.see(player, foe, inFight)) {       // about once a second, for each one you keep an eye on
    case NO -> {}                                 // close, coming back, never been close, thrown by your blow or a push (Deeds.thrown), or out of reach
    case RUNS -> pull(foe);                       // walking away by itself, and no longer after you
    case AFRAID -> pull(foe);                     // fear or panic drives it off (from 8 blocks on)
    case VANISHED -> pull(foe);                   // it was close and is far: a blink, a pearl. Said until it comes back
}
WATCH.keepOnly(player, foes);                     // only these are still watched
WATCH.forget(player, foe);                        // you moved it yourself
```

Being close is only remembered while the third argument is true (and for 15 s), so a cow that wanders by never "flees". One that still hunts the
watcher, or fights from afar by nature (a bow in its hand, a witch, a ghast), does not count as running. Used by The Fate Spindle (Fated Meeting).

## Fleeing: running from a fight

Is a player running away from a fight right now? For anything that answers a retreat (fog that covers you, a burst of
speed, a parting shot, a downside that punishes cowards). Every player's position is written down every 5 ticks; a run
is measured over the last 1.5 s with their own steps, so a zombie that keeps up with them does not hide it.

```java
if (Fleeing.fleeing(player)) releaseFog(player);   // in a fight lately, something still hunts them within 24 blocks, they put
                                                   // 3+ blocks between them over 1.5 s heading away, and struck nothing for 1 s
List<Mob> after = Fleeing.hunters(player, 24);     // mobs whose target (or brain attack target) is them, nearest first; never their marionettes
Fleeing.inFight(player, 100)                       // hurt by a mob or hurt something in the last 5 s, or hunted within 8 blocks
Vec3 way = Fleeing.runDirection(player);           // which way they went (flat, length 1), ZERO if they stood
Fleeing.forget(player);                            // after a teleport, so the jump does not read as a run
Fleeing.away(from, to, threat)                     // the maths: blocks gained away from a threat (sideways 0, toward it negative)
```

Used by the Fool's Gray Fog.

## KillMemory: the mobs a player killed

The mobs a player killed lately: kind, a baby or not, what it held. Kept in the player's persisted data, so it lasts
through death, relog and restart (Fallen is the other one: where bodies lie, for 20 s, for anyone). Their own blows and
shots count; players, bosses (150 max health or more), vanishing summons and projections are never written down. The same
kind killed again moves to the front; 12 are kept.

```java
KillMemory.Kill kill = KillMemory.pick(player, random, KillMemory::fights);   // a random monster they killed (newer likelier), or null
// fights: a monster kind that stays one body when it dies (no slimes, magma cubes or bosses)
List<KillMemory.Kill> all = KillMemory.recent(player);                         // newest first
kill.type(); kill.baby(); kill.mainHand(); kill.offHand(); kill.tick();
KillMemory.remember(player, victim);                                           // write one down yourself
KillMemory.forget(player);
```

## Projection: a see-through copy of a mob that fights for you

A faint copy of a mob kind that fights for its master for a while, then fades back into the fog: a phantom of a slain foe,
an echo from the past, a shade called up. A Marionette summon underneath (fights the master's foes, never turns on them,
not counted toward the marionette cap, gone with no body when time is up), plus: every player near it draws it
see-through (client/ClientProjection, the way a spectator sees an invisible mob), it is silent, never burns, picks
nothing up, drops nothing and no experience, and gray wisps come off it.

```java
Mob shade = Projection.summon(sl, player, EntityTypes.ZOMBIE, feet, yaw, 400);   // a plain one for 20 s (skeletons get a bow, etc.)
Mob shade = Projection.summon(sl, player, kill, feet, yaw, 400);                 // from a KillMemory.Kill: kind, baby, held items
// null: the kind is no mob, or the master cannot have summons here
Projection.is(entity)            // a projection (anyone's)
Projection.of(master)            // the master's, nearest first
Projection.ticksLeft(entity)
Projection.fade(mob)             // ends it now, with a puff of fog
Projection.MIST                  // its gray fog particle, for looks that should match
```

Used by the Fool's Historical Projection (and its mist by Historical Borrowing).
## FireSpots: flames near a spot

Flames within reach of a spot: fire, soul fire and lit campfires (an unlit one does not count). Unloaded chunks are
skipped and at most `MAX_SPOTS` (256) are returned, nearest first. For a leap through flames, a fire that heals or feeds
someone, or a Pathway that walks out of fire.

```java
List<Vec3> flames = FireSpots.around(sl, player.position(), 30, 12);   // round reach 30, 12 blocks up and down; where to stand in each
Vec3 one = FireSpots.nearest(sl, player.position(), 30, 12);           // the nearest, or null
FireSpots.isFlame(state)                                               // fire, soul fire or a lit campfire
FireSpots.standSpot(pos, state)                                        // the feet spot in that block (a campfire: on top of it)
```

Check `Teleport.fits(entity, sl, spot)` before you send anyone there. Used by the Fool's Flaming Jump.

## Lure: a decoy mobs go after

A body that the mobs hunting its owner turn on instead. It is a `Construct` (invisible, silent, with its own health, timer,
leash and limit per owner), so show your own model on it. Every `DRAW_EVERY` ticks it taunts (`Taunt`) each mob within its
radius whose target is the owner. When it ends, for any reason, those taunts are taken off and the mobs that were on it
forget it. It stands still unless it `walks()`.

```java
Mob lure = Lure.of(EntityTypes.HUSK)
        .health(30).damage(0)                 // a blow it can take; it hits back with damage (0: never)
        .lasts(160).radius(16).leash(32)       // how long, how far it draws mobs, how far it may stray from the owner
        .group("fool_illusion", 1)             // at most this many per owner in that group (the oldest ends)
        .alsoDraw(mob -> mob instanceof Monster)   // also draw these, hunting the owner or not
        .onEnd((made, why) -> ...)             // a burst when it breaks or fades (Construct.Ended)
        .spawn(player, sl, feet, player.getYRot());

Lure.isLure(entity)   Lure.ownerOf(entity)   Lure.drawn(lure)   // what is drawn to it now
Construct.end(lure)                                             // end it early; the mobs go back to what they were doing
```

`Taunt` refuses marionettes and concealed targets, so they are not drawn. Used by the Fool's Illusion.

## CurrentFoe: who a player is fighting

The one mob a player is fighting right now, for a power that fires at it by itself. In order: the last one they hit, the
last one that hit them (each within `recentTicks`), then the nearest mob whose target is them. Each must be alive, in
the same level, within range, a foe (`Spells.isFoe`) and in clear sight from the player's eyes.

```java
LivingEntity foe = CurrentFoe.of(player, 24, 200);   // within 24 blocks, a hit within the last 10 s counts; null: none
CurrentFoe.inFight(player, 200)                       // fighting anyone at all
```

Used by the Fool's Air Bullet.

## Supplies: items an ability uses up

An ability that spends items from the inventory (paper for daggers, arrows, gold). Every slot is counted, armour and
offhand too. A creative player keeps their items but still needs at least one.

```java
Supplies.count(player, Items.PAPER)          // how many they carry
Supplies.has(player, Items.PAPER, 3)         // at least 3 (creative: at least 1)
int took = Supplies.take(player, Items.PAPER, 3);   // takes up to 3, returns how many it took (creative: all 3, nothing lost)
```

Used by the Fool's Paper Daggers.

## HungerDrain: hunger taken at once

A price paid in hunger right now, in food points (a drumstick on the bar is 2), instead of vanilla exhaustion that
only lands over the next ticks. Saturation goes first, then whole points of food; a last fraction is left to vanilla
as exhaustion. On an empty stomach `take` returns what it could not take, so the caller decides what an empty stomach
costs (the Chaos Mist takes health for it). Peaceful never starves anyone (only saturation is taken there); creative
and spectator players keep their hunger.

```java
double missing = HungerDrain.take(player, 2.5);   // 2.5 points now; returns what was missing (0 if all taken)
HungerDrain.starving(player)                      // nothing left on the food bar
HungerDrain.reserve(player)                       // food + saturation: what take() can take before anything is missing
```

Used by the Chaos Mist's downside 4 (`ChaosMistHunger`: mist form and the Vortex eat your hunger fast).

## Where a heal comes from

Forge's `LivingHealEvent` says who is healed and how much, not by what. Inside the event `Healing` can tell:

```java
@SubscribeEvent public static boolean onHeal(LivingHealEvent event) {
    return isCursed(event.getEntity()) && Healing.isNatural(event.getEntity());   // no healing by food; potions still work
}
Healing.isNatural(healed)                       // the food bar, peaceful, a creature's own regrowth
Healing.isFrom(MobEffects.REGENERATION)         // that effect, whoever gave it
Healing.isSpellHealing()                        // a Healing.apply call is running
```

`isNatural` and `isFrom` look at who called `heal(...)`, so they answer only from inside the event. Ask your own cheap
conditions first. Used by Sleeplessness (Second Law) and The Last Hourglass's downsides.

## NightSlept: a full night's sleep

Told once for every player in a bed at the moment the world skips to the morning. Lying down and getting up again, or
being woken in the night, is not it.

```java
NightSlept.onSlept(player -> Rot.release(player, "my_price"));   // once, in a setUp or a static block
NightSlept.slept(player);                                        // gives a whole night's rest at once (a power, a test)
```

It rides on Forge's `SleepFinishedTimeEvent`, so where the game rule that advances time is off, no night is ever slept
through. Used by The Last Hourglass (`HourglassPrices.rested`).

## SparingWither: a Wither that never kills

The game's own Wither, for what a power costs its user: it looks and hurts the same, but the tick that would take the last
half heart never lands, so nothing that waits for a killing blow (a totem, a ward, a save) is spent on it.

```java
SparingWither.apply(player, 80, 0);     // Wither I for 4 seconds. False: it didn't take (immune, or someone else's Wither is on them)
SparingWither.isOn(player)              // the Wither on them now is a sparing one
```

Someone else's Wither stays as deadly as it is: with one on them already this adds nothing, and one that comes later takes
over. Works on mobs too, and is saved with the effect. For health taken straight away use `Spells.payBlood`; it never kills
either. Used by The Fate Spindle (`Backlash`, `FateDebt`).

## NoPush: through every body

Bodies that neither push nor are pushed: they walk straight through crowds and nobody is shoved aside by them. Only
pushing between bodies changes (`LivingEntity.isPushable` and `pushEntities`, in `client/mixin/DoorHiddenPushMixin`,
which runs on both sides): blocks, water and knockback from hits work as usual. A rule must answer on the client too
(a player moves their own body there), so read state the client was told of by a packet.

```java
NoPush.addRule(MistForm::isMist);    // once, in a static block: while true, no pushing either way
NoPush.applies(entity)               // asked by the mixin; ask it yourself to skip a push of your own
```

Used by the Chaos Mist's white mist (`MistForm`); the Door's Spirit World is the first rule, kept in the mixin itself.

## SafeSpots: where someone may be put down

```java
SafeSpots.load(level, at, 8);                                      // every chunk within 8 blocks: a place far away, another level
Vec3 near = SafeSpots.closest(who, level, at, 8, true);            // the closest block spot to stand on, up and down as near as sideways
Vec3 ring = SafeSpots.nearest(who, level, at, 4, true);            // ring by ring, each column 3 up and down first: cheap, for every tick
Vec3 land = SafeSpots.landing(who, level, at, 5, true);            // rings again, dropped to the ground: looser (slabs, water)
SafeSpots.standSafe(who, level, feet, at, true)                    // room, firm ground, nothing harmful at, under or beside it
SafeSpots.landingSafe(level, at)                                   // nothing that hurts there; takes 64 blocks of air for a long fall
SafeSpots.overGround(level, at)                                    // something to land on straight under it, however far: no void
```

All of them answer null (or false) when there is nothing, and see nothing in chunks that aren't loaded.

## SafeSpots.safest: the landing furthest from danger

Of the safe landings round a centre (it fits there, nothing at the feet, head or underfoot hurts, not over the void:
`SafeSpots.landingSafe`, and no more than `SAFEST_HEIGHT` (6) up or down), the one whose nearest threat is furthest away.
It tries 24 directions, the furthest safe distance in each. With no threats it is the safe landing nearest the centre
(`SafeSpots.landing`). Null when there is none.

```java
Vec3 spot = SafeSpots.safest(player, sl, center, 12, Spells.foesAround(player, sl, center, 24));
if (spot != null) StandBack.place(player, spot);       // through Teleport: a root or a Decree still holds them
```

Used by the Chaos Mist's white mist reforming (`MistForm.reformSpot`: where they look if that is safe, else this).

## MistForm: a body turned to white mist

A player comes apart into pale fog for a while (`item/artifacts/uniqueness/chaos_mist/MistForm`, any power may use it).
While sheltering mist lasts: nothing hurts them (only the void and /kill), no knockback moves them, shots pass through,
no mob can target them and no ability can choose them (mobs hunting them lose them as they turn), they pass through
bodies (`NoPush`, both sides), drift at Speed II and take no fall; their swings do nothing unless the form allows it.
When it ends they reform within the form's radius: where they look if that is a safe landing, else `SafeSpots.safest`.
A look-only form (`lookOnly`) is mist to every eye and passes through bodies but shelters nothing (the Vortex, whose web
decides what passes). A sheltering form started during a look-only one goes on top and the look-only one waits under it,
and carries on when the top one ends (and the other way round).

```java
MistForm.enter(player, 60, MistForm.Options.of("my_mist").reformWithin(12));   // 3 s, then reform within 12 blocks
MistForm.enter(player, 400, MistForm.Options.of("my_look").lookOnly());        // the look only
MistForm.Options.of("my_mist").striking().speed(0)                             // swings land; Speed I
MistForm.isMist(entity)       // both sides (MistFormPacket tells the clients): looks like mist
MistForm.untouchable(entity)  // server: sheltering mist
MistForm.has(player, "my_look")   MistForm.source(player)   ticksLeft   origin   options
MistForm.blink(player, spot)  // move a mist body at once (Teleport rules), the mist trailing behind
MistForm.leave(player)        // ends it now (reforms if the form says so); MistForm.end(player, "my_look"): that form only
MistForm.addListener(new MistForm.Listener() { ... entered / second / left ... })
MistForm.SERVER_PARTICLES = false;   // when a client look of your own draws the mist
```

Not saved; it ends on death, logout and a change of dimension. Used by the Chaos Mist's White Mist form (`WhiteMist`) and,
look only, its Vortex. The player guide is [CHAOS_MIST_MIST.md](CHAOS_MIST_MIST.md).

## HealthDrop: a blow that takes someone below a share

"When a hit takes them below 40%" in one line: the moment a blow carries a living thing from at or above a share of its
max health to below it without killing it. Heard at `LivingDamageEvent` LOWEST (after armour, wards and boons, as
`DeathSaves` notes a blow) and called one tick later, once the damage is in, only if it still lives and is still below
the share (a heal or a save in between calls nothing). A blow that already finds it below the share calls nothing.

```java
HealthDrop.below(.4, (victim, source, attacker) -> {                 // attacker: the source's entity (the shooter), or null
    if (victim instanceof ServerPlayer p) ...
});
HealthDrop.crosses(victim, .4, 12f)        // would 12 damage carry it below 40% now, and leave it alive?
```

Used by the Chaos Mist's favours (`Favours`: below 40%, mobs that owe you come to help). Tests: `chaos_mist_ledger_health_drop`,
`chaos_mist_ledger_call_below_40`.

## SequenceGap: how far apart in Sequence

For powers that bite harder on the weak and are resisted by the strong. Sequences run 9 (weakest) to 0 (strongest);
anyone with no Sequence (a plain mob, a player with no Pathway) counts as `NO_PATHWAY` (10).

```java
int gap = SequenceGap.of(player, mob);    // their Sequence - yours: > 0 when the player is the stronger
double x = SequenceGap.scale(gap);        // 1 + PER_SEQUENCE (0.15) x gap, kept within MIN_SCALE (0.4)..MAX_SCALE (2)
SequenceGap.sequenceOf(entity)            // 9..0, or 10 with no Sequence
SequenceGap.stronger(them, you)           // true when 'them' is the higher Sequence
SequenceGap.longer(200, gap)              // a duration or count scaled by the gap
SequenceGap.cheaper(price, gap)           // a price or cost that falls as you stand higher (base / scale)
SequenceGap.odds(.2, gap)                 // THEIR chance (resist, refuse, swindle): base / scale, 0..1
SequenceGap.resists(random, .2, gap)      // roll it
SequenceGap.chance(.25, gap)              // YOUR chance (land, bind): base x scale, 0..1
SequenceGap.level(entity, 5, 300)         // for 300 ticks it counts as no stronger than Sequence 5
SequenceGap.lower(entity, 2, 300)         // ... as two Sequences weaker than it is (never adds up with itself)
SequenceGap.weighted(4, 5)                // +3: steps ahead, the great ones (5 to 4, 1 to 0) counting BIG_STEP (3)
SequenceGap.label(gap)                    // "3 Sequences above" / "level" / "2 Sequences below"
```

A Sequence 5 player against a plain zombie: +5 (scale 1.75); against a Sequence 3 Beyonder: -2 (scale 0.7). Used by
the Mist Sphere's Words of Order (with `Command`) and its deals. Tests: `chaos_mist_words_gap_resists`.

## Command: a spoken order, obeyed or defied by Sequence

A word of command and how its target hears it: **OBEYS** (it lands in full), **STRAINS** (it lands weaker and
shorter, `Command.STRAIN_SHARE` = half) or **DEFIES** (it does not land). Who defies goes by the Sequence gap: a
stronger Beyonder (a lower number than the speaker) shrugs a word off more often, a weaker one hardly ever does.

```java
Command.Odds odds = Command.Odds.of(.25, .15, 0, .9);   // 25% defiance at an even gap, 15% less per Sequence ahead
int gap = SequenceGap.of(player, target);                // > 0: the speaker is the stronger Sequence
Command.Heard heard = Command.give(gap, SequenceGap.scale(gap), odds, player.getRandom());
if (heard.defied()) return;                              // it did not land
Root.apply(target, heard.ticks(60), RootRestriction.EVERYTHING);   // 60 ticks obeyed, 30 strained
double push = heard.amount(2.4);                         // any amount, at the word's strength
heard.words()                                            // "obeys", "strains against it", "defies it"
Command.give(gap, strength, odds, .99)                   // a fixed roll in [0, 1), for game tests
```

The chances at gap g: defiance d = clamp(base - perSequence x g, min, max); strain min(d, 1 - d); obey the rest. So at
d = 0 every word is obeyed, at d = .5 half defy and half strain, past that nobody obeys in full (`odds.defy(gap)`,
`odds.strain(gap)`, `odds.obey(gap)`). Judge a word once per hearing and keep the `Heard` (an Edict that asks each
beat must not reroll each beat). Used by the Mist Sphere's Words of Order (`chaos_mist/WordsOfOrder`, `Word*`), whose
Silence! is also an example of `MobCasting.addBlocker` stopping a mob's cast before it goes off. Tests:
`chaos_mist_words_command_odds`, `chaos_mist_words_gap_resists`.

## Crits: was that swing a critical hit

The game decides a melee crit inside `Player.attack` and tells no one. Ask its rule at `AttackEntityEvent`, note the
target for that tick, and match the hurt (same tick, same target, `source.getDirectEntity() == player`):

```java
if (Crits.wouldCrit(player)) noted.put(player.getUUID(), new Swing(target.getUUID(), gameTime));
float plain = amount / Crits.MULTIPLIER;   // the hit without its crit (vanilla 1.5)
```

The rule: a charged swing (strength over 0.9) while falling, off the ground, not on a ladder or vine, not in water,
blind, riding or sprinting. Forge's `CriticalHitEvent` changes are not seen. Used by the Mist Sphere's crit fizzle
(`CritFizzle`) and the Wheel of Fortune's Luck (`WheelOfFortuneLuck`).

## ShotTurn: a shot that takes a new path

A shot about to hit someone comes out just past their body along a new direction, at its old speed (at least 0.6), and
never hits them afterwards. Unlike `Graft` (back at its sender), it goes anywhere but back.

```java
// in ProjectileImpactEvent, when 'shot' meets 'who':
if (ShotTurn.turnedFrom(shot, who)) { event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY); return; }
Vec3 way = foe != null ? ShotTurn.toward(who, foe) : ShotTurn.randomAway(who, shot, random);
if (ShotTurn.send(shot, who, way)) event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
```

`send` marks the shot but listens to nothing: your own impact listener skips the one it turned from, as above. Used by
the Mist Sphere's uncertain arrows (`Uncertainty`). Test: `chaos_mist_mist_arrow_turn`.

## HelpingHand: a mob at your side for a while

A mob comes to a player's side for a while and then goes back to being itself. Unlike `MobFriends` (for good) or
`Marionette` (strings, and it dies when they are cut), nothing is taken from the mob: when the time is up it walks off
unharmed, and for a calm spell after it cannot pick that player as a target (`Forgotten`), so a hostile helper does not
turn on them the moment it is done.

```java
HelpingHand.send(mob, player, attacker, 400, 300);   // 20 s at their side (attacker first, may be null), then 15 s of calm
HelpingHand.isHelping(mob) / isHelping(mob, player) / ownerOf(mob) / ticksLeft(mob)
HelpingHand.of(player)                               // the mobs helping them now (within 64 blocks)
HelpingHand.end(mob)                                 // it stops now (the calm still follows)
```

- While it helps it is the player's `MobFriends` friend in Guard order (never targets or hurts them or their side,
  fights what attacks them, follows them), with Speed I so it reaches them. When its foe is gone it takes the next:
  whatever last hit the player, else the nearest mob hunting them within `SEEK_RADIUS` (16).
- A mob that already was the player's friend is helped the same way and stays their friend afterwards. When the player
  already has `MobFriends.MAX_FRIENDS` around, it is only taunted onto the foe (`Taunt`); with no foe it cannot be sent.
- Another player's friend, a marionette, a dead mob or one in another world cannot be sent (`false`).
- It ends when the time is up, or its player leaves its world, logs out or dies. Saved on the mob (persistent data).

Used by the Chaos Mist's favours. Tests: `chaos_mist_ledger_helper_ends`, `chaos_mist_ledger_call_for_help`.

## Casts: who cast what

What every Beyonder cast, where and when: every ability key press that went off and every wheel pick that went off, of
any Pathway, is told here without that Pathway knowing. For powers that watch, copy or answer other powers (the Door
Pathway's Record, Replication and Quick Study, the "last power" a Divination reads).

```java
Casts.Cast last = Casts.last(entity);                       // what it cast last (null: nothing in KEPT ticks)
Casts.Cast near = Casts.latestNear(sl, spot, 32, 100, cast -> !cast.caster().equals(me.getUUID()));
Casts.addListener((caster, sl, cast) -> ...);               // once, in a static block: every cast as it goes off
boolean wentOff = Casts.recast(player, cast);               // cast it again for this player: free, no Sequence gate,
                                                            // no cooldown, in the form it was cast in (sneak or not)
Casts.copying(player, () -> ...);                           // what runs inside is a copy: not told, not copied again
cast.name()   cast.sequence()   cast.copyable()   cast.pathway()   cast.key()   cast.entry()   cast.at()   cast.age(sl)
```

A key press counts when it took spirituality (every ability checks first and pays after); a wheel pick when its entry went
off (DONE or FREE). The keys (`keyPressed`/`keyDone`), `SoulCore` (`spent`) and `AbilityWheel` (`wheelCast`) tell it; nothing
else has to. `copyable()` is false for an ability `PathwayAbilities` marks `OWN_PATHWAY_ONLY` and for a wheel entry marked
`.notCopyable()` (it needs its own Pathway's tick or state). While a copy runs, `Cooldowns` neither stops it nor starts.
Mobs do not use the keys. A Beyonder mob that casts in a fight (`beyonder_mobs/MobCasting`) is remembered with `Casts.mobCast(mob, sl, cast)`, so `last` and `latestNear` find it, and `Casts.addAnyCasterListener` listeners hear it (the Record does); the `addListener` ones take a player and hear only players. `Casts.madeUpFor(mob, sl, ability, sneak)` (or `BeyonderMobs.castOf(mob, sl, random)`, which picks one it really has) makes a cast of one of its powers for an ability that copies from a mob directly, as Record does. Replication builds study from witnessed casts. Not saved.

A mob version of an ability uses `beyonder_mobs/MobSpells` where a player one uses `Spells`: `fightTarget`, `isEnemy`, `enemiesAround`, `enemiesOnLine`, `face`, `toward`, `lineEnd`, `strike`, `hasSequence`, `casterStillHere` (docs/BEYONDER_MOBS.md, "Mobs casting").

## BorrowedBlocks: another place is here

```java
BorrowedBlocks.lend(player, sl, here, 16, otherLevel, there, 600);      // 16 blocks round 'here' look like 'there' for 30 seconds. Returns how many blocks
BorrowedBlocks.lend(player, sl, here, 16, otherLevel, there, BorrowedBlocks.FOR_GOOD);
BorrowedBlocks.turn(player, sl, here, 48, 1200, (pos, was) -> was.is(Blocks.STONE) ? Blocks.WATER.defaultBlockState() : null);   // the same place, but other blocks: null leaves one as it is
BorrowedBlocks.isLent(sl, pos);     BorrowedBlocks.giveBack(sl, here);     BorrowedBlocks.giveBackAll(sl);
```

Real blocks, so water drowns, lava burns and an edge is an edge. They go and come some thousands a tick. A lent block drops nothing, fits in no bucket and is moved by no piston. Chests and whatever else holds something stay as they are. What stood here is saved with the world before the first block changes, so a crash loses nothing. What a player builds in the scene falls as an item when it ends. Who may: as for `EatenBlocks`, which only takes away. Used by the Door Pathway's Replicate a Scene.

## Confiscated: out of their hands

```java
Confiscated.take(target, Confiscated.HANDS, 100, player.position());      // how many things. A player has them back after 5 seconds
Confiscated.take(target, Confiscated.EVERYTHING, 200, feet);              // armour too
Confiscated.giveBack(player);     Confiscated.isMissing(player);
```

A creature's things lie at the place you name. A player's are never out in the world: they are kept with the player and come back into the same slots when the time is up, when they die (before anything drops), when they leave, and when they join after a crash. `status/Disarm` drops things and forbids picking them up; this one takes them away. Somebody whose hands are safe: `Confiscated.addImmunity(one -> ...)` and `Disarm.addImmunity(one -> ...)`, once each; `isImmune(one)` asks. Used by the Door Pathway's Invisible Hand, Exile and Make Them Wander.

## Ties: what binds somebody

```java
Ties.keep(friend, 2400);          // nothing of theirs can be stolen, taken out of their hands, swapped, shared or possessed
Ties.cut(caster, enemy, 600);     // no master, no servants, no pack: nobody helps it, and nobody fights because of it
Ties.isKept(one);   Ties.isCut(one);   Ties.keepTicksLeft(one);   Ties.cutTicksLeft(one);
Ties.mend(one);                   // the cut alone is over        Ties.release(one): both are
if (Ties.refuses(target, thief)) return refuse(thief, "Nothing of theirs can be taken.");   // in an ability that takes something
```

`refuses` is never true for a friend of theirs. `StolenAbilities`, `Disarm`, `Confiscated`, `EffectSwap`, `DamageLink`, `Parasite` and the thefts and exchanges of the Error and Door Pathways ask already. Milk mends a cut. Both are saved with the entity. Used by the Door Pathway's Seal Away.

## Echo: a cast repeated elsewhere

A cast repeated from other spots, weaker: afterimages that cast what their Beyonder casts (the Door's Omnipresence and
the Planeswalker's Blink), a projection, a mirror self.

```java
Casts.addListener((caster, sl, cast) -> {
    if (hasAfterimages(caster)) Echo.repeat(caster, cast, spots, 0.6f, i -> showEcho(caster, i));   // from each spot, 60%
});
Echo.weaker(player, 0.8f, () -> Casts.recast(player, cast));   // a copy whose hits land at 80%
Echo.standing(player, spot, look, () -> ...)                    // what runs inside is done as if they stood there and looked that way
Echo.strength(entity)                                           // what its hits land at right now (1 = whole)
Echo.addSkip(cast -> ...)                                       // once: never repeated elsewhere (a door that moves you)
```

For a one-use echo of selected spells, call `Echo.armNext(caster, key, windowTicks)`. After an eligible spell has paid and captured its target, direction or charge, call `Echo.repeatNext(caster, level, key, delayTicks, strength, replayEffect)`. It consumes the armed repeat once, scales damage through scheduled hits, and returns true when an afterimage should be shown. Replay the effect directly with the captured inputs. Supply shorter durations explicitly for control effects. See Profane Presbyter's `bindAt` and `throwBomb` for examples.

`repeat` stands the caster on each spot for the moment of the cast (server only: nobody sees them move), casts it as a copy
and puts them back; a copy that moved them itself puts them back properly. "Weaker" is every hit the caster makes while it
runs, and the hits of what it set off: a `Later` task carries the strength with it and a projectile it fired is marked.
What is not a hit (a root, a heal) is whole.

## Enclosure: no way out

A round place the ones it keeps cannot walk out of: whoever steps out of its edge comes back in at the opposite side. The Door
Pathway's Space-Time Labyrinth and Alternate World. Not a wall (that is `Dome`): they walk on, and are somewhere else.

```java
Enclosure.at(ground, 14)
        .height(8)                                  // how far above the ground it holds (default 6)
        .lasts(300)                                 // ticks (default 200)
        .keeps(entity -> Spells.isEnemy(player, entity))   // who it holds (default: the owner's enemies)
        .every(20)                                  // how often onInside and onPulse run (default 20)
        .onInside(enemy -> Root.apply(enemy, 30, RootRestriction.TELEPORT))
        .onLoop((enemy, from, to) -> MyFx.loop(sl, from, to))
        .onPulse(ticksLeft -> ...)
        .onEnd(() -> ...)
        .open(player, sl, "my_pathway_maze");
Enclosure.isOpen(player, name)   Enclosure.ticksLeft(player, name)   Enclosure.close(player, name)
Enclosure.holds(entity)          Enclosure.ownersAround(sl, spot, name)   // name null: any
```

Only someone who was inside is turned back (one outside can walk in, and is then held). Flying over its height or a teleport
out is out. The turning back is not their own teleport, so a Teleport root does not stop it. It ends with its owner (death,
logout, another dimension). No look of its own. Not saved.

## Transit: travel inside a shot

The caster becomes part of a `Shot` they throw, travels with it and steps out where it lands. A flame they merge with, a bolt they ride, a card they fold into.

```java
Transit.by(LANCE.onHit((target, at) -> Spells.strike(player, target, 30f)))   // any Shot; it still hurts what it hits
        .onDepart(from -> SpellFx.fireBurst(sl, from, 2.5))                  // the caster's feet where they left
        .onArrive((at, hitBlock) -> SpellFx.fireBurst(sl, at, 2.5))          // their feet where they came out
        .go(player, sl, hand, Spells.aimFrom(player, sl, hand, 20));
```

| Part | What it does |
|---|---|
| `Transit.by(shot)` | Travel inside this shot. Nothing happens until `.go(...)` |
| `.visible()` | The caster stays seen and can be hurt on the way (default: concealed) |
| `.steered(degreesPerTick)` / `.steered()` | They ride it: body and camera fly with the shot, and it turns toward where they look, at most that many degrees a tick (`.steered()` = `Transit.STEER_DEGREES`, 12; 180 = at once). See "Steered" below |
| `.letGoOnSneak()` | Steered: sneaking during the flight ends it where they are |
| `.onDepart(from -> ...)` | Runs right before they leave |
| `.onArrive((at, hitBlock) -> ...)` | Runs right after they came out. `hitBlock` is `true` when the shot ended on a block |
| `.go(player, sl, from, direction)` | Fires the shot and sends the caster with it. `false` (nothing fired) when they may not travel |
| `Transit.canGo(player)` | `false` while they are rooted with `TELEPORT`. Check it before paying, so a refused cast costs nothing |

Good to know:

- **On the way** the caster is concealed (unseen, unhurt, mobs forget them). Concealment ends when they come out.
- **Straight** (the default): the shot flies on its own, the caster is held where they stood, and they appear where it lands.
- **Where they come out** (straight) is never inside a block: a step back from where the shot stopped, else on the ground under it, else the nearest free spot. With no room at all they stay where they were (`onArrive` still runs). No fall damage for `Transit.LANDING_TICKS` (100) afterwards, since they may come out in the air at a wall.
- The shot keeps its `onHit`. Its `onEnd` is taken over: put the end into `onArrive`.
- A caster who dies or leaves on the way does not come out; `onArrive` does not run.

**Steered.** With `.steered(...)` nothing is fired ahead: the caster's body is the shot. Each tick it turns toward their look (`Spells.turnToward`), looks ahead for a block or an enemy, and gives the body the speed to get there, the way `Spells.push` does, so their own game moves them smoothly and the camera goes along. The shot's model is held in front of their eyes (`ParticleShapes.modelInFront`, `Transit.RIDE_AHEAD` 1.6 blocks ahead and `RIDE_BELOW` 0.45 under the line of sight) and turns with their look; they see it in first person, and while they are concealed the others see only it.

```java
Transit.by(LANCE.speed(1.2).range(30).onHit((target, at) -> Spells.strike(player, target, 30f)))
        .steered(10)                       // 10 degrees a tick: a full turn round in under a second
        .letGoOnSneak()                    // sneak to step out early
        .onArrive((at, hitBlock) -> SpellFx.fireBurst(sl, at, 2.5))
        .go(player, sl, hand, player.getLookAngle());   // 'hand' is not used when steered
```

- It flies at the shot's `speed` for as far as its `range`, measured along the way it really went. `Shot.range(Transit.UNLIMITED)` = until something stops it (at most `Transit.MAX_RIDE_TICKS`, an hour). Slower is easier to steer: 1 to 1.5 blocks a tick is a good start.
- It ends at a block, at the first enemy (`onHit` first; `.pierce()` goes on through), at the end of its range, when they are rooted (`MOVE` or `TELEPORT`), when they sneak with `.letGoOnSneak()`, and when they have been stuck for a few ticks (a step the look-ahead missed). They stop there: no landing spot is searched, they are where the flight brought them.
- The shot's `trail` is drawn along the way they flew, piece by piece. `windup` and `stick` are not used.

---

## FireRing: a ring of fire risen from the ground

`combat/FireRing`: flames burst up out of the ground round a spot and stand there; anyone in them is burned and thrown
back the way they came. Wall of Fire uses it.

```java
FireRing.at(center, 4.5).ticks(160).damage(6f).from(player.position()).open(player, sl, "my_fire_ring");
```

Options: `.rim`, `.height`, `.burn`, `.tint`, `.embers`, `.push`, `.rise`, `.onBurn(enemy -> ...)`. A second ring with
the same name puts out the first (it is a Zone underneath).

## SkyStrike: called down from the sky

`combat/SkyStrike`: a warning circle, then a burning stone falls and bursts. Remote Bombardment and Meteor Shower use it.

```java
int lands = SkyStrike.at(ground).radius(6).damage(120).warning(60).call(player, sl);
```

Options: `.height`, `.speed`, `.slant(dir)`, `.size`, `.model`, `.trail`, `.tint`, `.burn`, `.blast((caster, sl, at) -> ...)`
(replaces the burst), `.onLand(...)` (after it). `SkyStrike.burst(...)` is the burst on its own.

## FlameRings: rings of fire spreading out

`combat/FlameRings`: ripples of fire from a spot, each enemy hit once by the first ring that reaches them. Flame Sword
in the Ground uses it.

```java
FlameRings.at(feet).radii(3, 6, 9, 12).delay(10).every(8).damage(40f).spread(player, sl);
```

Options: `.tint`, `.flameTint`, `.flame(particle)`, `.burn`, `.push`, `.onRing((sl, radius) -> ...)`, `.onHit(enemy -> ...)`.

## ChainLightning: branches to every enemy around

`combat/ChainLightning`: a bolt from a fork over a spot to each enemy around it, nearest first. Lightning Tree's branches.

```java
List<LivingEntity> hit = ChainLightning.around(root, 14).most(12).damage(45f).strike(player, sl);
```

Options: `.skipWithin`, `.fork(low, high)`, `.from(point)`, `.stagger`, `.stun`, `.tint`, `.onHit((enemy, at) -> ...)`.

## TidalWave: a wall of water rolling out

`combat/TidalWave`: a wave model rolls over the ground; everyone in front of it is struck once and carried. Tidal
Hurricane uses it.

```java
TidalWave.from(start, Spells.flatLook(player)).length(28).halfWidth(6).damage(40f).roll(player, sl);
```

Options: `.speed`, `.slow`, `.height`, `.second`, `.tint`, `.foam`, `.douses`, `.onHit(enemy -> ...)`.

## Parry: a guard that catches the next blow

`combat/Parry`: while a guard is up, the next blow or shot with someone behind it is cancelled and your answer runs.
Flame Parry uses it.

```java
Parry.arm(player, "my_parry", 30, (defender, source, sl) -> { /* counter */ });
boolean up = Parry.armed(player, "my_parry");
```

## Offering: paying with experience, and a wait of its own

`combat/Offering`: `Offering.levels(player, 10, "refusal text")` takes levels (free in creative);
`Offering.waitLeft(player, key, longest)` / `Offering.startWait(player, key, ticks)` keep a wait that survives a relog.
Sacrifice to War and Self-Sacrifice use it.

## Shot splitting

`shot.splitOnEnd(count, reach, shard)` bursts a Shot into `count` smaller ones where it ends (at the enemies near first,
the rest scattered); `Shot.scatter(owner, sl, at, shard, count, reach)` does the burst from anywhere. Splitting
Fireball uses it.

## WeatherFx: weather drawn with models

`combat/WeatherFx` is only the look (nothing is hurt): `cloud`, `boltDown`, `boltBetween`, `whirlwind`, `gale`,
`hailstone`, `risenFlame` and `wave`, plus the models (`CLOUD`, `BOLT`, `TORNADO`, `WAVE`, `METEOR`, `FLAME`). The class
comment has a line for each.

## 4. SpellFx: looks that many abilities share

Visual only. Nothing here hurts anyone. Colors are ARGB (`0xAARRGGBB`); the alpha is how strong it is.

| Call | Looks like |
|---|---|
| `SpellFx.warningCircle(sl, ground, radius, color, ticks)` | A turning rune circle: "something lands here" |
| `SpellFx.runeCircle(sl, ground, radius, color, ticks, spin)` | The same with your own turning speed (degrees per tick, negative = the other way) |
| `SpellFx.shockRing(sl, ground, radius, color, ticks, delay)` | A ring racing outward along the ground |
| `SpellFx.closingRing(sl, ground, radius, color, ticks, delay)` | A ring closing in on a point: something is drawn in |
| `SpellFx.steadyRing(sl, ground, radius, color, ticks, delay)` | A ring growing at one speed all the way. `Spells.wave` with the same radius and ticks hurts each enemy exactly when it touches them |
| `SpellFx.fireBurst(sl, center, radius)` | An explosion of fire: flash, ring, embers, smoke |
| `SpellFx.bolt(sl, at)` | A bolt of lightning for the eye and the ear only: no fire, no harm, no charged creepers |
| `SpellFx.blast(sl, center, radius, color, spark)` | The same in a color of your own, throwing your own particles (`null` = none) |
| `SpellFx.risingRings(sl, ground, radius, height, count, color)` | Rings one above the other, each a little later and narrower: something rises, is lifted, comes back |
| `SpellFx.homing(sl, model, from, target, ticks)` | A model that flies into an entity and cannot miss (see below) |
| `SpellFx.circleUnder(sl, entity, radius, color, ticks, tag)` | A rune circle that stays under an entity and goes where it goes (see below) |
| `SpellFx.overHead(sl, entity, model, count, tag)` | A ring of small models over a head, one for each mark (see below) |
| `SpellFx.tether(sl, line, entityA, entityB, ticks)` | A line that keeps joining two entities |
| `SpellFx.tether(sl, line, () -> pointA, () -> pointB, ticks)` | The same between any two moving points |
| `SpellFx.markFor(viewer, entity, color, ticks)` | An outline of the entity's box that only `viewer` sees, through walls, redrawn every 5 ticks until it ends, the entity dies or leaves |

Ready-made parts to build your own from: `SpellFx.RUNE_CIRCLE`, `SHOCK_RING`, `FIRE_BLAST`, `FLAMES` (models) and `FIRE_EMBER`, `FIRE_SMOKE` (particles).

### Models on an entity

**`homing`: something that cannot miss.** The model is stuck to the *target* and only its keys bring it in from where it started, so if the target runs, the model's whole way moves with it. It arrives after `ticks` ticks, slowly at first and then faster. The hit is yours to do:

```java
ModelFx ghost = GHOST.lifetime(18).fade(3, 6)
        .during(12, 18, ModelFx.pose().forward(1f));           // goes on through the target as it fades
SpellFx.homing(sl, ghost, from, target, 12);
Later.run(sl, 12, () -> {
    if (target.isAlive()) Spells.strike(player, target, 12f);
});
```

Give it a model whose own keys do not move it (frames, turning and fading are fine) and a lifetime a little longer than `ticks`. Its front faces the target and its pivot ends at the target's feet. Good for spirits and curses; for something that should be dodgeable use a `Shot` or an `AnimatedShot`.

**`overHead`: show a count.** One small model for each mark, in a ring over the entity's head. Call it again with the same tag and the ring is replaced; count 0 removes it. Give the model the lifetime of the marks and it vanishes with them:

```java
int hits = Marks.add(target, "my_pathway_hits", 10, 300);
SpellFx.overHead(sl, target, hits >= 3 ? FEATHER.color(0xFFFFC83C) : FEATHER, hits, "my_pathway_hits");
```

**`circleUnder`: a mark that follows.** A turning rune circle under an entity, for as long as you say: someone is cursed, warded, chosen. Call it again with the same tag and it is replaced, so a mark can grow and change color as what it stands for gets worse. `ParticleShapes.clearModels(sl, entity, tag)` takes it away early:

```java
SpellFx.circleUnder(sl, enemy, 0.8 + depth * 0.12, COLORS[depth - 1], ticksLeft, "my_pathway_curse");
```

Everyone sees it, also under a player's own feet. It is not drawn under someone who is concealed.

### Tethers

A tether is a `SlashFx.line` that is drawn again every 2 ticks between two points you describe. Both ends are asked for each time, so the line follows whatever they are attached to.

```java
private static final SlashFx CHAIN = SlashFx.line("slash/smooth")
        .color(0xC0FF4A5A).core(0xE0FFE0E0)              // outside and middle
        .width(0.06f).taper(SlashFx.Taper.UNIFORM);

SpellFx.tether(sl, CHAIN, player, target, 100);          // middle to middle, 5 seconds
```

**When an end returns `null`, the line is gone for good.** That is how you tie a tether to a condition:

```java
// from the caster's hand to the top of the target's head, for as long as the countdown runs
SpellFx.tether(sl, CHAIN,
        () -> Countdown.isRunning(player) ? SpellFx.handOf(player, sl) : null,
        () -> SpellFx.topOf(target, sl), 100);
```

`SpellFx.middleOf(entity, sl)`, `topOf(entity, sl)` and `handOf(player, sl)` give the usual ends. Each returns `null` once the entity is dead, gone or in another dimension, so a tether between two entities ends by itself.

Tips: `.translucent()` on the line makes dark colors possible (the default adds light, so black is invisible). A dark line with a pale `core` shows against the sky as well as in a cave. `"slash/dashed"` gives a stitched look.

---

### Sounds for one player

| Call | What it does |
|---|---|
| `SpellFx.soundFor(player, at, sound, volume, pitch)` | Only this player hears it, from that place |
| `SpellFx.soundFrom(player, from, sound, volume, pitch)` | The same, but it goes with the entity `from` for as long as it lasts: music someone plays while they walk, a loop round them |
| `SpellFx.stopSoundFor(player, sound)` | They hear it no longer, whoever played it: a held note that is let go, a loop whose cause is gone |

Everyone near has to be told one by one (`sl.players()`), also of the stop. `music` and `hush` in `FateSpindleFx` do both, for a long piece that is broken off.

### Showing: looks that go on, and looks that come too often

One `Showing` for each class of looks. It holds what is going on (a web's threads, a river, a countdown) and how lately the small things were shown.

```java
private static final Showing SHOWN = new Showing();

SHOWN.going(sl, "web" + one.getUUID(), one, 4, ticks, t -> strands(sl, one), () -> webGone(one));   // every 4 ticks until the time is up
if (SHOWN.stop("web" + one.getUUID())) snap(sl, one);              // broken off: true if it was going. The end above does not run
if (!SHOWN.rarely(sl, "hit" + foe.getUUID(), 4)) return;           // this one at most once in 4 ticks
if (!SHOWN.few(sl, "hits", 6)) return;                             // at most 6 in one tick, whoever they are on
```

It ends by itself when `one` dies, is removed or is in another world. Put the id of whom it is about at the **end** of the key: `SHOWN.forget(id)` (logout) and `isGoingOn(entity)` find it by that. `SHOWN.clear()` when the server stops. Models that were sent with a long life are yours to take off (`ParticleShapes.clearModels`).

### The stage: looks without the game

`tools/fx_stage/stage.py` compiles a class of looks with the few bits of Minecraft it touches made of nothing, and plays every moment of its preview command tick by tick. It needs only a JDK, Python, numpy and Pillow.

```
python3 tools/fx_stage/stage.py                                       what every moment sends: models, lines, particles, keys, sounds; what throws, what is never taken away, what fills the bearer's sight
python3 tools/fx_stage/stage.py --draw out.png web@34 unsealed@18:own the picture of a moment so many ticks after it began: side, front, back, high, foe, foe_far, or own (the bearer's eyes, with what is on their screen)
python3 tools/fx_stage/stage.py --tests                               the looks' own game tests
```

It is set up for `FateSpindleFx`. Another class whose preview is a list of `Show(name, ticks, play)` needs an entry in `PLAYS`, and in `stand_ins.txt` whatever it touches that is not there yet. It does not replace a real build: whether a call exists in the game, and how a client blends and sorts, it cannot know.

### PathwaySounds: what was forgotten

One line in `ModSounds` registers whatever `sounds.json` has under a Pathway's name, each with the reach that is written there. A new sound then needs no line in Java:

```java
public static final Map<String, RegistryObject<SoundEvent>> FOOL_PATHWAY = allOf("fool_pathway");       // fool_pathway.coin_lands is FOOL_PATHWAY.get("coin_lands")
```

A Pathway plays its sounds by name (`TailDevourerFx.play(sl, at, "bite", 1f, 1f)`), and a name that does not exist is simply not heard. Nobody notices that while playing. One game test for each Pathway finds it:

```java
List<String> wrong = PathwaySounds.files("tail_devourer", ModSounds.TAIL_DEVOURER);                    // everything registered is really there
wrong.addAll(PathwaySounds.unheard(ModSounds.TAIL_DEVOURER.keySet(), TailDevourerFx.class));           // everything played is registered
h.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
```

| Call | What it finds |
|---|---|
| `files(prefix, group)` | Each registered sound: its entry in `sounds.json`, its subtitle, every `.ogg`, and that it is sent (its range in `ModSounds`) at least as far as `attenuation_distance` lets it be heard. Also entries nobody registered |
| `unheard(names, player, more...)` | Every name the code hands to `play` or `playFor` of the class `player` and that is not among `names`, with the method that plays it. It reads the compiled classes: `player`, `more`, and every class of that package they lead to |
| `played(player, more...)` | Those names themselves (a piece known only at run time is `.+`). Assert that there are many, or a mistake in the reading would look like success |

**What it does not see.** A name that is put into a variable first, or handed on by another method. A name put together at run time (`"season_" + spice`) counts as found when any registered one fits, so list all it can be in your test (see `TailDevourerSoundGameTests.putTogether`). And it does not listen: loudness, clipping and whether a hit comes at its tick are measured by `tools/model_gen/tail_devourer_sounds/sound_check.py`.

**Its own instruments.** The sounds are synthesised by `tools/model_gen/tail_devourer_sounds/sounds.py`. Need a stomach, teeth, a kitchen, the sea under the floor or an old gong for another Pathway? `belly.py` beside it has them as functions (`growl`, `swallow`, `snap`, `sizzle`, `china`, `sea`, `bronze` ...), on top of `everlasting/sound_kit.py` (voices, strings, bells, rooms).

## 5. Statuses

Each of these is one class in `status/` that looks after itself: it counts its own time, reacts to the right events and cleans up when the entity dies or leaves. You only call it.

### DamageLink

Makes damage go somewhere else. Two kinds.

**Redirect:** part of what one entity takes is dealt to another instead.

```java
DamageLink.redirect(player, target, 0.5f, 100);    // 5 seconds: half of every hit on the player lands on the target
DamageLink.redirectTarget(player);                 // who it goes to right now, or null
DamageLink.redirectTicksLeft(player);
DamageLink.clearRedirect(player);
```

**Share:** a group feels each other's pain. When one is hurt, each of the others takes part of it too.

```java
DamageLink.share(enemies, 0.5f, 200, player);      // 10 seconds; 'player' gets the kills (may be null)
DamageLink.isShared(entity);
DamageLink.sharedBy(entity);                       // the UUID of whoever tied them together, or null
DamageLink.sharedWith(entity);                     // the others in its group that are still alive
DamageLink.unshare(entity);                        // takes one out; the rest stay linked
DamageLink.addShareListener((from, to, amount, credit) -> ...);   // each time pain passes on: its look (Grave Shackles)
DamageLink.isPassing();                            // in a hurt event: this harm came through a link
```

**Share by a rule of your own:** who takes how much of which hit. One object for each group.

```java
final class Web implements DamageLink.ShareRule {
    public float part(LivingEntity from, LivingEntity to, DamageSource source, float amount) {
        if (PassedOn.now()) return 0;                                                // nothing of an echo
        return Math.min(amount, from.getHealth()) * (Spells.isBoss(to) ? .2f : .4f);        // an execution's thousands are not shared
    }
    public void shared(LivingEntity from, List<LivingEntity> to) { ... }             // optional: once for each hit, all who took a part
}
DamageLink.share(enemies, player, 200, web);
DamageLink.shareRule(entity) == web                // is it still in THIS group? (null: in none)
```

- The amounts are what the entity really lost, after its armor.
- Passed-on damage is never passed on again, so links cannot bounce damage around forever.
- A link ends when its time is up or when either end dies. Not saved.
- A small puff of sparks shows on whoever receives passed-on damage. `DamageLink.SHOW_PARTICLES = false` turns it off.
- A share needs at least 2 in the group. An entity that joins a new group leaves its old one.
- The rule is asked for each of the others before anything is dealt to them, so in it `PassedOn.now()` tells whether the hit itself was an echo. With a plain fraction everything is shared, echoes too. Used by The Fate Spindle (`WebOfFate`).

### PassedOn: harm that is an echo

A rule that answers a blow with more harm ("what one does the other suffers", "each of my blows also...") has to leave out harm that is itself such an answer, or two of them go round and round. What a `DamageLink` or a `DamageWeb` hands on and what a `FateWeave` does when it comes true is marked already. Mark your own:

```java
PassedOn.run(() -> Spells.strike(player, other, amount));       // this harm is an echo
if (PassedOn.now()) return;                                     // in a damage event, and in "each of my blows does X"
```

- It holds for everything that harm sets off at once: thorns, a death. What waits and lands later (`Later`, `FiledDamage`) has to be run in it again when it lands.
- A strike gives its target the short safety after a blow, an echo too: put `invulnerableTime` back if it should not swallow the next real blow (`SpindleWeaves.echo`).
- A drip of `Bleeding` is no echo, but no blow either: `Bleeding.isDripping()`.

### Flank: from behind

```java
if (Flank.struckFromBehind(victim, event.getSource())) event.setAmount(event.getAmount() * 1.5f);
Flank.behind(victim, point);                       // more than 110 degrees off the way its body faces, seen from above
Vec3 from = Flank.from(victim, source);            // where a blow or shot came from; null: from nowhere (poison, a fall)
```

It goes by the body, not the head: a mob can look over its shoulder and still have its back open. A shot counts by the way it flies, an ability by where its caster stands. Leave out what is only passed on (`PassedOn.now()`): it came from nowhere in particular. Used by The Fate Spindle (`ScarThePast`).

### Deeds: what a creature does

Every deed of players and mobs alike, heard in one place. For whatever answers what others do: a law, a jinx, a contract, a witness.

```java
Deeds.addListener(() -> !MY_LAWS.isEmpty(), (who, deed, other, sl) -> {       // once, in a static block. Not even looked for while this says false
    if (deed.equals(Deeds.JUMPS) && isBound(who)) broken(who);                 // remember it, and punish it at the end of the tick
});
Deeds.quietly(() -> Spells.strike(player, who, 10));                          // nothing that happens in here is anybody's deed
Deeds.excuse(who, 10);                                                        // and for the next 10 ticks it still reels from it
```

| Deed | Told when | 'other' |
| --- | --- | --- |
| `HEALS` | a heal raises its health, whatever heals it (`Healing.isNatural(who)` in the listener: only its own body) | |
| `ABILITY` | an ability of any Pathway or Uniqueness goes off; an ordinary mob throws, casts, lights its fuse, blinks away | whom a mob means |
| `JUMPS` | a jump, a mob's leap | |
| `STRIKES` | a blow, shot or power lands on somebody, once for each use of it (`WhatHit`) | whom it struck |
| `DRAWS` | it begins to draw a bow, load a crossbow, raise a trident | whom a mob means |
| `STILL` | 3 seconds on one spot, and every 3 seconds after | |
| `RUNS` | a run begins: a sprint that gets somewhere, a mob at 2.5 blocks a second or more | |
| `CONSUMES` | it has eaten or drunk something | |
| `BLOCKS` | a shield goes up, and again for each blow it stops | who struck it |

**What is no deed.** To be knocked back, thrown, pulled, carried or teleported is no jump, no run and no standing still, and who is held fast does not "stand". `Spells.push` and `pull` say so themselves; anything else of yours that moves somebody: `Deeds.thrown(who, 15)`. Whoever **punishes** a deed punishes inside `Deeds.quietly`: it is a `PassedOn.run` too, and it holds for what is left behind for later (`Later` tasks, a blow that `FiledDamage` holds back). So two such rules can never feed each other, whosever they are.

**What has to be watched.** Most of it comes from events. `STILL`, `RUNS`, and a mob's leaps, fuses and potions have none, so they are only looked for on whom somebody watches, for as long as they keep saying so:

```java
if (Deeds.needsWatching(deed)) Deeds.watch(one, 20);        // for the next second; say it again and again
Deeds.isDoing(one, Deeds.RUNS)                              // is it in the middle of it now
Deeds.began(one, Deeds.DRAWS)                               // since when (game time); now, if it takes no time
Deeds.useOf(stack)                                          // DRAWS, CONSUMES, BLOCKS, or null
Deeds.tell(player, "my_pathway_prays", null);               // a deed of your own, under any name nobody else uses
```

- The same deed of the same one in one tick is told once. The dead and spectators do nothing.
- You are told **inside** the heal or blow that did it. Never hurt or kill anybody there: keep it, and answer at the end of the tick (`EdictRules` does).
- With nobody listening no event is looked at, and on whom nobody watches nothing is measured. Nothing is saved.
- `FateWeave` is the other way to answer a deed: a condition laid on one creature, that comes true once.
- Tests: `-PonlyTests=deeds_*`. In a test, `Deeds.forget(who)` lets it do in one tick what takes a creature minutes. Made for The Fate Spindle's Edicts ([FATE_SPINDLE_EDICTS.md](FATE_SPINDLE_EDICTS.md)).

### DeedBans: it shall not do that

```java
DeedBans.forbid(target, Deeds.JUMPS, Spells.holdLength(target, 200));     // 10 seconds; false: this one can't be kept from it
DeedBans.forbids(entity, Deeds.JUMPS)    DeedBans.ticksLeft(entity, Deeds.JUMPS)    DeedBans.lift(target, Deeds.JUMPS)
```

| Deed | What it can't do |
| --- | --- |
| `HEALS` | nothing heals it (`NoHeal`) |
| `ABILITY` | no ability keys, no power of a Uniqueness, no casts (`AbilityLock`); an ordinary mob's trick fails too (`MobTricks`) |
| `JUMPS`, `STRIKES` | a root on the jump or the attack alone |
| `DRAWS`, `CONSUMES`, `BLOCKS` | what it had raised sinks, and it can't be raised again; no cake either, and the potion is gone from a witch's hand |
| `RUNS` | a sprint ends as it begins; a fast mob is slowed until it walks |
| `STILL` | whenever it stands, something pushes it along |

- Again only ever makes it longer. Each runs out by itself, and ends with a death and a logout. What frees from the hold underneath (a cleansed root, a lifted lock) ends it too.
- A deed tried in vain is not told by `Deeds`. A player who tries reads "Something keeps you from it."
- A deed of your own takes one line, and `forbids` where it would be done: `DeedBans.add("my_pathway_prays", (who, ticks) -> true);` A `Ban` can also act every tick, say when something else freed them, and clean up when it is lifted.
- The length is yours to choose: bosses half, players 70% with `Spells.holdLength`.

### DamageWeb

A web of pain: a hit on any one of a group is **cut up** evenly over everyone still in it, and grows on the way. The
other half of `DamageLink.share`, where each of the others takes a part on top of the hit: here the hit itself is split,
so a blow on the weakest is felt by the strongest too. The Chaos Mist's Weave the Vortex.

```java
DamageWeb.Web web = DamageWeb.weave(enemies, 1.2f, 400, player);   // 20 s; a hit of 10 on one of 4: each of the 4 takes 3
DamageWeb.of(entity);                    // the web it is in now, or null
DamageWeb.isWoven(entity);
web.members(sl);                         // everyone still in it, alive, in this dimension
web.remove(entity);                      // one out; the rest stay woven (the last one out ends it)
web.end();                               // the whole web gone at once
web.onEnd(() -> ...);                    // runs once when it ends, however it ends (time, end(), all dead)
web.ticksLeft(sl); web.scale();
DamageWeb.addSpreadListener((victim, web, hit, share, receivers) -> ...);   // each split: a look, a counter
DamageWeb.shareOf(10, 1.2f, 4);          // 3: what each would take, for tooltips and tests
DamageWeb.isPassing();                   // in a hurt event: this damage is a share the web passed on
```

- The amount split is what the struck one would really lose, after its armour (LOW priority, so other changes to the
  hit come first). total = hit x scale; each of the N live members takes total / N: the struck one through the hit
  itself, the others as magic damage from `credit` (they get the kills), or from nobody.
- A web of one still scales the hit.
- Passed-on shares are never split again, so a web cannot bounce damage round forever. `CertainDamage` is never split.
- A member that dies leaves (a death a ward cancels does not). Ends when its time is up, on `end()`, or when none of
  it is alive. An entity woven into a new web leaves its old one. Not saved.

### Substitute

The next hit does not land, and you decide what happens instead.

```java
Substitute.arm(player, 200, 1, (saved, source, amount, level) -> {
    // the hit was cancelled. source.getEntity() is the attacker (may be null), 'amount' is what it would have done
    Vec3 away = Spells.freeSpotNear(player, level, saved.position(), Spells.flatLook(player).scale(-1), 5);
    if (away != null) saved.teleportTo(away.x, away.y, away.z);
});
```

`200` is how long it stays ready, `1` is how many hits it takes before it is used up.

`Substitute.isArmed(entity)`, `charges(entity)`, `ticksLeft(entity)`, `disarm(entity)`.

- **What counts as a hit:** damage from an attacker (melee, arrows, abilities), projectiles and explosions.
- **What goes through without using it up:** fire, falling, drowning, poison and the like; anything in creative mode; the void and `/kill`.
- Arming again replaces the old one. Gone on death, on logout and after a restart.

### EmpoweredHit

The next time this player hits something with a normal attack (fist or weapon, not an ability), that hit is changed. A backstab, a charged blow, a poisoned blade.

```java
EmpoweredHit.arm(player, "my_pathway_backstab", 40, (attacker, target, amount, level) -> {
    // the hit is landing right now; 'amount' is what it would do
    ParticleShapes.burst(level, SPARK, target.getBoundingBox().getCenter(), 12, 0.05, 0.2);
    return amount * 1.5f + 16f;                      // what it does instead
});
```

`40` is how long it waits for the hit. `EmpoweredHit.isArmed(player, name)`, `ticksLeft(player, name)`, `disarm(player, name)`.

- Only real swings count. `Spells.strike` also looks like a player attack to the game, so abilities never use it up.
- A swing the game cancels (a rooted player, a concealed target) does not use it up either.
- Several names can be armed at once; one swing uses all of them. Arming a name again replaces it. Gone on death, logout and after a restart.

### StoredDamage

For a while, everything an entity takes is written down; when the time is up, the whole sum comes due at once.

```java
StoredDamage.start(target, player, 200,
        (victim, amount, total, level) -> { /* a hit was written down: a throb of its mark */ },
        (victim, total, level) -> StoredDamage.deal(victim, player, total));      // time is up: all of it again
```

`StoredDamage.isStoring(entity)`, `total(entity)`, `ticksLeft(entity)`, `release(entity)` (comes due now), `cancel(entity)` (nothing comes due).

- What is written down is what the entity really lost, after armor and everything else.
- `StoredDamage.deal(victim, owner, amount)` hits as magic from the owner: armor does not take its share a second time, and damage dealt this way is never written down, so a curse does not feed on its own payment.
- The part that comes due can wait for a look of its own: `Later.run(level, 4, () -> StoredDamage.deal(...))` (`curse` in `Demoness.java`).
- One per entity: starting another replaces it. It ends with nothing due when the entity dies. Not saved.

### Owed: a calm that has its price

For a while no blow is felt, only noted down. Afterwards a part of it comes due bit by bit, and that never kills.

```java
Owed.keep(target, "my_class_calm", 240)              // 12 seconds in which nothing hurts
        .share(0.5f)                                 // this much of it comes due (default a half)
        .over(120)                                   // in how many ticks, a part each second (default 6 seconds; 0: all at once)
        .unshaken()                                  // blows do not throw it back either
        .onNoted(amount -> MyFx.tally(sl, target))   // a blow was noted: what it would have done, after armour
        .onDue(sum -> MyFx.bill(sl, target))         // the time is up: this is to be paid now (0 is told too)
        .onPaid(() -> MyFx.relief(sl, target))       // all of it is paid, or forgiven
        .start();                                    // false: it has something to pay already, or is kept by somebody else

Owed.isKept(entity);   Owed.isKept(entity, "my_class_calm");   Owed.isPaying(entity);   Owed.of(entity);      // what is noted, or still to pay
Owed.callIn(entity);      // the calm ends now, and the payment begins
Owed.forgive(entity);      // nothing is owed any more
```

**A whole ability.** Drunken courage: 6 seconds without pain, all of it later, but half of what was noted heals a friend at once.

```java
static AbilityWheel.Result drunkenCourage(ServerPlayer player, ServerLevel sl) {
    LivingEntity friend = Spells.aimAlly(player, sl, 16);
    boolean calm = Owed.keep(player, "my_class_drunk", 120).share(1).over(200)
            .onDue(sum -> { if (friend != null && friend.isAlive()) Healing.apply(player, friend, sum / 2); })
            .start();
    if (!calm) Spells.tell(player, Component.literal("You still have the last one to pay for."));
    return calm ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
}
```

- What is noted is what a blow comes to after armour and wards, so those keep their worth. The void and `/kill` go through.
- It is a loan, not a wall: while someone pays they are hurt as usual, and no new calm can begin.
- The payment stops at the last half heart. Leaving the game pays all at once, and whatever takes wards off (`Dispel`) calls it in. Not saved; a death ends it.
- Fear, madness and stuns are not blows. Keep them off with a rule of your own, once, in a static block: `Fear.addImmunity(one -> Owed.isKept(one, "my_class_calm"))`, the same for `Madness` and `Root`.
- Its neighbours: `FiledDamage` (the blows of one attacker land later), `StoredDamage` (a sum of what was really taken).

Used by Stoicism of the Everlasting Pathway (`EverlastingPhilosophy.bear`).

### NoHeal

Nothing heals the entity for a while: food, regeneration, potions, a mob's own healing.

```java
NoHeal.apply(target, 100);         // 5 seconds; applying it again only ever makes it last longer
NoHeal.isApplied(entity);   NoHeal.ticksLeft(entity);   NoHeal.remove(target);
```

Health set straight away (`setHealth`, a `DeathWard` bringing someone back) is not healing and still works. Saved with the entity. Used by the Hopeless Ice Age (`iceAge` in `Demoness.java`).

### Bleeding

An open wound: the entity loses health once a second for a while, and the damage counts as the one who opened it (`DamageFx.credit`).

```java
Bleeding.apply(target, player, 80, 2f);          // 4 seconds, 2 a second; false if it cannot bleed
Bleeding.isBleeding(entity);   Bleeding.ticksLeft(entity);   Bleeding.perSecond(entity);   Bleeding.remove(target);
Bleeding.addImmunity(entity -> ...);             // some cannot bleed (a body that feels no pain)
Bleeding.addListener((victim, amount, source) -> ...);   // the look and sound of each drip
Bleeding.isDripping()                            // in a damage event: this is a drip (plain magic from nobody, it has no other mark)
```

- Applying again makes it last longer if the new time is longer and keeps the bigger of the two numbers, so a scratch never softens a deep wound. The newest source gets the credit.
- Magic damage: armor does not soften it. It ends when the target dies, or at once when it becomes immune. Creative players do not bleed.
- The look is a listener's: Chained shows `ChainedFx.bleed` for the wounds its own players open. Saved with the entity. Used by Blood Chain, Rending Pounce and Werewolf Form's claws (`Chained.java`).

### Corrosion

A rot that eats deeper the longer it is left. The entity loses health once a second, a little more every second, until it is cleansed or dies; after a while (`Corrosion.NO_HEAL_AFTER`, 5 seconds) it cannot heal at all. The damage counts as the caster's.

```java
Corrosion.apply(target, player, 2f, 1f);           // 2 a second, 1 more every second, until cleansed
Corrosion.apply(target, player, 2f, 1f, 200);      // the same, but it also wears off after 10 seconds
Corrosion.isCorroding(entity)   Corrosion.perSecond(entity)   Corrosion.ticksCorroding(entity)   Corrosion.blocksHealing(entity)
Corrosion.remove(target)
Corrosion.addImmunity(entity -> ...)
Corrosion.addListener(new Corrosion.Listener() {   // every method optional: its look
    @Override public void started(LivingEntity victim, Player source) { ... }
    @Override public void bit(LivingEntity victim, float amount, Player source) { ... }
    @Override public void ended(LivingEntity victim, Corrosion.End why) { ... }   // CLEANSED, TIME, DIED, REMOVED
});
```

- **What ends it:** anything that calls `Spells.cleanse` (every cleanse ability), a milk bucket (both through [`Cleansing`](#cleansing)), death, or the time limit when you gave one.
- Applying again keeps the bigger bite and the faster growth and never restarts its clock, so the no-healing time counts from the first touch. To make a second hit bite deeper: `Corrosion.apply(target, player, Corrosion.perSecond(target) + 5f, 1.5f)` (Ruin).
- `Corrosion.MAX_PER_SECOND` (40) caps a single bite; `Corrosion.EVERY` is the beat (20 ticks).
- Magic damage: armor does not soften it. Creative players do not rot. Saved with the entity. Used by Corrosion and Ruin (`DukeOfEntropyFallen`, `DukeOfEntropySovereign`); their look is a listener in `DukeOfEntropy`.

### Cleansing

The one place that says what "cleansed" means, so a status of your own can be washed off by every cleanse in the mod without any of them knowing about it.

```java
static { Cleansing.addListener(MyStatus::remove); }   // once: every cleanse now takes MyStatus off too
Spells.cleanse(entity);                               // what cleanse abilities call: harmful effects, fire, and the listeners
Cleansing.cleanseStatuses(entity);                    // only the listening statuses
```

Drinking a milk bucket runs the listeners too (`Cleansing.MILK_CLEANSES`). Corrosion listens. Bleeding, Decay and the rest do not on purpose (a wound is not a curse); give them a listener if a Pathway should wash them off.

### Falter

For a while part of an entity's attacks go wide: melee, arrows and abilities, everything that has an attacker. Every reason has a name, so two abilities never cut each other short: the chance is the biggest of the reasons still running.

```java
Falter.apply(target, "my_pathway_smoke", 0.4f, 120);   // 6 seconds: 40% of its attacks miss
Falter.chance(entity)    Falter.ticksLeft(entity, "my_pathway_smoke")
Falter.remove(target, "my_pathway_smoke")              // this reason ends; the others go on
Falter.clear(target)
Falter.addListener((attacker, victim, name) -> ...)    // the look of a miss
```

Damage that bypasses invulnerability is never missed. Saved with the entity. The Duke Of Entropy's Arrogance, Disorder, Corrosion's greed and Anxious use it (`DukeOfEntropyMarks`: a kind with a `miss` share).

### SupernaturalResistance

For a while the supernatural has less hold on an entity: supernatural damage is cut, and blindness and nausea cannot be put on it. A grant that shakes off also ends roots, freezing, `Blind`, taunts and darkness on it every tick.

```java
SupernaturalResistance.grant(player, "my_pathway_resist", 160, 0.4f, true,        // 8 seconds, 40% less, shakes off
        shaken -> TwilightGiantFx.resistanceShrug(sl, player));                        // something was shaken off (may be null)
SupernaturalResistance.grant(player, "my_pathway_innate", 40, 0.25f, false, null);  // a passive: renewed every second
```

`SupernaturalResistance.has(entity)`, `cut(entity)`, `ticksLeft(entity, name)`, `end(entity, name)` and `isSupernatural(source)`.

- Supernatural damage: magic (also what an ability deals when it names no attacker), wither, explosions, lightning, freezing, sonic booms, thorns and dragon's breath. Melee, arrows, falls, fire and drowning are not.
- Several grants can be on one entity under different names: the biggest cut counts, and any grant that shakes off does.
- Works on mobs too. Not saved; gone on death and logout.

### Decay

The entity rots for a while: it cannot heal (`NoHeal`), it has wither and weakness, its armor and what it holds lose durability every second (items, never blocks), and its maximum health is lower by a part of itself.

```java
Decay.apply(target, 200, 0.2f);                 // 10 seconds, 20% of its health gone meanwhile; false if it cannot rot
Decay.apply(enemy, 40, 0.1f + ticksInside / 400f);   // every second in a Zone: the longer they stay, the deeper
Decay.isDecaying(entity);   Decay.depth(entity);   Decay.ticksLeft(entity);   Decay.cure(target);
Decay.addImmunity(entity -> ...);               // some cannot rot (a Pathway with authority over Decay)
```

- Applying it again never makes it shorter or shallower. `Decay.MAX_DEPTH` (0.6) is the most health it can take; the health comes back when it ends.
- `WEAR_EVERY` and `WEAR` say how fast the gear wears out.
- Saved with the entity. Used by Twilight Giant's Decay, Twilight Sword, Divine Right Hand, the Glory Hurricane and Alchemy's Decay coating; Glory and up are immune (`TwilightGiantEvents` in `TwilightGiant.java`).

### WeaponCoat

Something on a player's weapon (or fists) that changes their next few hits: `EmpoweredHit`, but for several hits.

```java
WeaponCoat.arm(player, "my_class_poison", 10, 400, (attacker, target, amount, sl) -> {   // 10 hits, or 20 seconds
    target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
    return amount + 4f;                                                                    // what the hit does instead
});
WeaponCoat.isArmed(player, name);   WeaponCoat.charges(player, name);   WeaponCoat.ticksLeft(player, name);   WeaponCoat.disarm(player, name);
```

- Only real swings use a charge, as for `EmpoweredHit`. Several coats under different names are all used by each hit.
- Inside the coat's part, add to `amount` rather than calling `Spells.strike` on the same target; hurt others a tick later (`Later.run`).
- The look is yours: Twilight Giant's Alchemy shows a glow on the hand every few ticks while `isArmed` (`TwilightGiantDemonHunting.tick`). Not saved.

### Unnoticed

Minds slide off the entity, but eyes do not: the opposite half of `Concealment`.

```java
Unnoticed.hide(player, 300);         // 15 seconds
Unnoticed.isUnnoticed(entity);   Unnoticed.ticksLeft(entity);   Unnoticed.end(player);
```

- Mobs forget it and cannot target it, and abilities cannot choose it: `Spells.aimEnemy`, `enemiesInSight` and the aiming of `aimFrom` and `aimGround` pass over it (`Spells.canBeChosen`). What only catches whoever is there (`enemiesAround`, a blast, a shot that flies into it) still does.
- It is drawn and can be hurt as usual. It ends the moment it hurts anything, with a swing or an ability.
- Saved with the entity. Used by Twilight Giant's Mind Concealment.

### Slumber

Sleep that works on players and mobs alike: a lullaby, a soul put to rest, a body that will not get up.

```java
Slumber.put(target, 160, Slumber.Kind.SLEEP);       // 8 seconds; the first blow wakes it
Slumber.put(target, 160, Slumber.Kind.DEEP);        // the first DEEP_HITS (2) blows do not wake it
Slumber.put(target, 160, Slumber.Kind.LIMP);        // awake, but it cannot attack, use abilities or jump, and crawls
Slumber.put(target, 160, Slumber.Kind.ETERNAL);     // only the time or Slumber.wake ends it
Slumber.isAsleep(entity);   Slumber.isLimp(entity);   Slumber.kind(entity);   Slumber.ticksLeft(entity);   Slumber.wake(target);
Slumber.addImmunity(entity -> ...);                 // some cannot be put to sleep
Slumber.addWakeListener((entity, kind) -> ...);     // it woke (hurt, time up or wake): clear the look of its sleep
```

- Asleep (SLEEP, DEEP, ETERNAL) it is held completely (`Root` EVERYTHING); a player's screen goes dark (`Blind`), a mob forgets what it hunted and picks no one. `put` returns `false` for a creative player, the dead and the immune.
- Putting it to sleep again never makes it shorter; a new kind replaces the old one. `wake` removes only Slumber's owned root lease; unrelated restrictions remain. Only positive damage after defenses counts as a waking blow. `putOwned(..., owner)` and `owner(entity)` let a pathway identify its own sleep.
- The look is yours (`ServantOfConcealmentFx.slumber` and `wake`). Saved with the entity. Used by Servant Of Concealment's poems, Dream Invasion, Requiem and Command Spirits.

### Statue: standing as it stood

A creature stands exactly as it stood, does nothing at all and is not pushed. A mob keeps its pose; a player can still look around.

```java
Statue.hold(target, "my_class_stone", 240, 0.25f);   // 12 seconds, and stone takes a quarter less damage (0: like flesh). False: it cannot be held
Statue.isHeld(target);   Statue.isHeld(target, "my_class_stone");   Statue.ticksLeft(target, "my_class_stone");
Statue.shorten(target, "my_class_stone", 10);        // half a second less: a blow shakes it
Statue.release(target, "my_class_stone");            // this reason ends, the others go on
Statue.addListener((one, name) -> { if (name.equals("my_class_stone")) MyFx.crumbles(one); });      // once, in a static block: a reason ended
```

**A whole ability.** A gaze that petrifies, shorter for bosses and players:

```java
static AbilityWheel.Result petrify(ServerPlayer player, ServerLevel sl) {
    LivingEntity target = Spells.aimEnemy(player, sl, 16);
    if (target == null) return AbilityWheel.Result.REFUSED;
    int ticks = Spells.holdLength(target, 120);              // 6 seconds; half of it on a boss, 70% on a player
    if (!Statue.hold(target, "my_class_stone", ticks, 0.5f)) return AbilityWheel.Result.REFUSED;
    MyFx.stone(sl, target, ticks);
    return AbilityWheel.Result.DONE;
}
```

- Every name is a reason of its own, so two abilities never cut each other short. The hardest stone counts. Holding it again under the same name only makes it last longer.
- The listener is told of every end: time, `release`, a cleanse, death. To know whether the time ran out, keep the end time yourself (`EverlastingQuestion` does).
- It is a root on everything: what cannot be rooted cannot be held. A creeper's fuse stops, a bow is lowered, and someone in the air falls.
- Milk and every cleanse end it, so do death, a logout and another world. No look of its own. Not saved. `Freeze` is the neighbour made of ice.

Used by The Question of the Everlasting Pathway (lost in thought, and turned to stone).

### Fear

The other half of `Taunt`: something is afraid of one entity for a while.

```java
Fear.apply(victim, caster, 120);    // 6 seconds; false if it cannot be frightened
Fear.isAfraid(entity);   Fear.sourceOf(entity);   Fear.ticksLeft(entity);   Fear.end(victim);   Fear.addImmunity(entity -> ...);
```

- A mob runs `FLEE_DISTANCE` away from what it fears (at `FLEE_SPEED`), drops it as a target and cannot pick it again; past `SAFE_DISTANCE` it stops running but still will not go after it.
- A player gets Slowness I and Darkness and cannot sprint toward what they fear.
- Afraid again never makes it shorter; a new source replaces the old one. It ends when the source dies or leaves. Saved with the entity. Used by the Fear poem, the Terror Banshee and Terror dreams.

### Silence

An entity's power is hushed for a while: a player cannot use abilities (every ability key refuses) but can still fight with weapons; a mob cannot attack at all, in melee or with what it shoots.

```java
Silence.apply(target, 100);   Silence.isSilenced(entity);   Silence.ticksLeft(entity);   Silence.lift(target);
```

It is `root/Root` underneath (ABILITIES, and ATTACK for a mob): saved with the entity, Root's ring shows, and the player is told "You are bound by Order." when they press a key. Used by Requiem, the Lullaby a player shakes off and the Despair edict.

Some power needs no voice. Let one through a silence (or any root with ABILITIES) on its key, and let its wheel's picks through:

```java
Silence.addCastsThrough((player, key) -> key == 2 && MyPathway.resonates(player));   // once, in a static block
AbilityWheel.create(...)....castsWhileSilenced(player -> MyPathway.resonates(player));  // its wheel (AbilityMenu has it too)
```

The other way round, `Silence.addStop((player, key) -> godless(player) && key > 5)` stops keys by a rule of your own, without a silence on anybody (the Fool's "There were no gods here").

The ability keys ask `Silence.blocksKey(player, key)` first. Darkness's poems use it from Sequence 7.

### Misfortune

An entity's luck is taken. Since 2026-12-19 the curse **is** the `MISFORTUNE` fate bar: its level is the bar rounded down, 0 to 100 (`Misfortune.TOP`). 10 (`MAX_LEVEL`, what `add` caps at by default) is the old worst; past it mishaps come more often and harder (fate/`DisasterBalance`) and new ones join. There is no timer: each mishap uses up its `Misfortune.cost(mishap)` (1 to 25), not all of it. The `ticks` argument of `add` is kept for older callers and ignored; `ticksLeft` is always 0.

```java
Misfortune.add(target, player, 3, 3, 400);          // 3 levels at once, at most 3, for 20 seconds from now
Misfortune.add(target, player, 1, 5, 400);          // one more, up to 5 (a field that worsens it each beat)
Misfortune.add(target, player, 2, 5, 400, true);    // Catastrophe: its worst mishap is a disaster
Misfortune.level(entity);   Misfortune.ticksLeft(entity);   Misfortune.clear(target);   Misfortune.befall(victim, Misfortune.Mishap.STUMBLE);
Misfortune.sourceId(entity);                        // who laid it (the last to add to it), or null
Misfortune.befall(victim, Misfortune.Mishap.LIGHTNING, 8, player);  // that mishap now, as if cursed at level 8 by 'player'
                                                    // (null = nobody), whether or not it carries a curse; leaves its own be
Misfortune.addImmunity(entity -> ...);              // some cannot be cursed
Misfortune.addHalfLevels(entity -> ...);            // some carry only half (bosses)
Misfortune.addListener((victim, mishap, source) -> ...);   // the look and sound of each mishap
Misfortune.addSpared(entity -> ...);                // carries it but it never goes off on them (the Wheel of Fortune's holder)
Misfortune.amount(entity);                          // exact, 0..100
Misfortune.happensNow(target, 1);                   // its next mishap, now, one step worse; what it was, or null (it has none, or nothing befalls it)
Misfortune.takeAll(target);                         // all of it is taken from it; returns how much it was (Darkness's Catastrophe adds it up)
Misfortune.addCertain(target, you, 5, 100);         // no stand-in, no immunity, no half share turns it away, and it strikes even whoever is spared
Misfortune.isBeingUsed();                           // for a FortuneBars rule: true while a mishap or takeAll takes some
```

`addCertain` asks nobody: decide yourself for whom it is (`Curse.gives` of the Darkness Pathway uses it for the three fate Pathways). Bosses still carry half.

Fortune mirrors it (`status/GoodFortune`): the `FORTUNE` bar is a level of good fortune that brings good events by itself (glimmer, mend, keen edge, steady, encounter; past 10 golden streak, guardian, miracle, bounty), each using up its `Boon.cost`. `GoodFortune.addSpared` and `GoodFortune.Hooks.encounter` (the Wheel of Fortune's encounters) plug into it.

| Mishap | From level | What happens |
|---|---|---|
| `STUMBLE` | 1 | Slowness IV for a second and a little trip |
| `FUMBLE` | 2 | What it holds and wears loses 6 durability; its next blow is 30% weaker |
| `BACKFIRE` | 3 | The next thing it shoots flies wide (up to 30 degrees) |
| `FALLING_STONE` | 4 | Magic damage, 5% of its maximum health, counted as the curser's (`DamageFx.credit`) |
| `CALAMITY` | 5 | 15% of its maximum health; with Catastrophe 30%, and it is thrown up for a fall it did not see coming |
| `HEXFIRE` | 15 | Cursed fire; players only meet mishaps past `CALAMITY` once over 10 |
| `RUIN` | 25 | Worn and held gear badly damaged and a heavy hit |
| `STARFALL` | 40 | Stones fall from the sky around it |
| `ABYSS` | 60 | Pulled down, blinded and hurt |
| `CATACLYSM` | 80 | A blast and a heavy fall |
| `ANNIHILATION` | 100 | The worst: everything at once |

The damage is the status's own; the look is a listener's (Darkness's shows the mishaps it caused). Adding never lowers the level and makes all of it last again. Saved with the entity. Every number is a `public static` at the top of the class. Used by the Curse of Misfortune, the Night Domain, Misfortune, Catastrophe and Ill Omen, and by every Chained curse (through `Chained.curse`, which never shortens a longer curse and makes the cursed one a `Connection`).


A level is 1 on the `MISFORTUNE` fate bar (`FortuneBars.MISFORTUNE_PER_LEVEL`), see [FortuneBars](#fortunebars-luck-hex-fortune-and-misfortune). Old saves are divided by 10 once when loaded.

### FortuneBars: Luck, Hex, Fortune and Misfortune

Four bars that every living thing carries, players and mobs alike, shared by every ability (`fate/FortuneBars`). The Wheel of Fortune die fills and spends them, and every power that blesses or curses luck goes through them.

| Bar | Range | What it is |
|---|---|---|
| `LUCK` | 0..300 | Good luck. Fate rolls spend it; blessings, kills, crits and the die fill it |
| `HEX` | 0..300 | Ill luck (what used to be negative luck). Curses, big hits taken and the die's bad rolls fill it |
| `FORTUNE` | 0..100 | Levels of good fortune (status/GoodFortune): good events come by themselves, each using a little up. 10 = the old full bar |
| `MISFORTUNE` | 0..100 | The Misfortune curse itself, in levels (status/Misfortune). 10 = the old worst curse; no timer, each mishap uses a little up |

Luck and Hex are separate bars: both can be high at once and they do not cancel.

```java
FortuneBars.get(e, Bar.LUCK);                 FortuneBars.fraction(e, Bar.HEX);   // 0..1 of its max
FortuneBars.has(e, Bar.FORTUNE, 50);          FortuneBars.net(e);                // LUCK - HEX, -300..300
FortuneBars.add(e, Bar.LUCK, 5);              // fills it (fill modifiers apply); negative takes away; returns the real change
FortuneBars.addExact(e, Bar.HEX, 5);          // the same with no fill modifiers
FortuneBars.spend(e, Bar.LUCK, 10);           // takes up to 10, returns what it took
FortuneBars.trySpend(e, Bar.FORTUNE, 30);     // all 30 or nothing
FortuneBars.set(e, Bar.MISFORTUNE, 0);        FortuneBars.clear(e);
FortuneBars.transfer(from, to, Bar.LUCK, 30); // moves it; Luck.resistance(to) cuts what arrives, never overfills; returns what arrived
FortuneBars.transferable(from, to, Bar.HEX, 30);   // what transfer would move, moving nothing
FortuneBars.Snapshot s = FortuneBars.snapshot(e);  FortuneBars.restore(e, s);   // all four at once (a rewind)

FortuneBars.addListener((e, bar, before, after) -> {             // every change on the server
    if (bar == Bar.FORTUNE && FortuneBars.crossed(before, after, 100)) ...;
});
FortuneBars.onReach(Bar.MISFORTUNE, 100, e -> ...);              // shorthand: rose to 100 or more
FortuneBars.addFillModifier((e, bar, amount) -> bar == Bar.MISFORTUNE && FortuneBars.get(e, Bar.LUCK) >= 150 ? 2 : 1);
```

One rule can have the last word on every change of a bar, whoever makes it: `after` lets it happen, `before` forbids it.

```java
FortuneBars.addRule((e, bar, before, after) -> bar == Bar.MISFORTUNE && after < before && hasStar(e) && !Misfortune.isBeingUsed() ? before : after);
```

It counts for fill, spend, `set`, `transfer` (what is held back on one side does not move) and `Misfortune.clear`. The dead are not asked about.

- Server owned, saved in the entity's persistent data and kept through death (`PlayerEvent.Clone` copies them, so a `LivingDeathEvent` listener can still change them on the dying body first). On the client the calls read the saved value and change nothing.
- Fill modifiers multiply only additions through `add` (with a positive amount). Spending, `set`, `addExact` and transfers ignore them.
- In a listener that empties a bar and then lays Misfortune levels, empty it first: `Misfortune.add` fills `MISFORTUNE` again.
- A player's own bars reach their client at most once a tick (`network/CFortuneBarsPacket`), and on login, respawn and dimension change. Read them there with `client/ClientFortuneBars`:

```java
ClientFortuneBars.get(Bar.LUCK);       ClientFortuneBars.fraction(Bar.HEX);
ClientFortuneBars.previous(Bar.FORTUNE);       ClientFortuneBars.changedAt(Bar.MISFORTUNE);   // millis, for a flash
ClientFortuneBars.addListener((bar, before, after) -> ...);
```

**The old signed luck (`status/Luck`)** still works as a view on the bars, so older powers did not need rewriting:

```java
Luck.balance(e);          // LUCK - HEX, -300..300 (fate/LuckBalance.LIMIT is now 300)
Luck.add(e, 10);          // fills LUCK         Luck.add(e, -10);    fills HEX (a curse)
Luck.spend(e, 10);        // uses up LUCK       Luck.spend(e, -10);  uses up HEX (not a curse)
Luck.set(e, -20);         // moves the net, spending the opposite bar first (Luck 30, Hex 0 becomes Luck 0, Hex 20)
Luck.transfer(a, b, 30);  // moves LUCK (negative: HEX); returns what arrived, signed
Luck.spendRoll(e, tier);  // a Wheel roll: tier 4..6 spends LUCK by tier - 3, tier 0..2 spends HEX by 3 - tier
```

Paying luck for an effect is `Luck.spend`, not `Luck.add` with a minus: the minus now curses. The old saved number (`snake_luck_balance`) moves into the bars the first time it is read: positive to `LUCK`, negative to `HEX`. Tests: `wheel_of_fortune_bars_*`.

### LuckUse: what an ability means when it touches luck

`fate/LuckUse` says plainly what a power does to the four bars, so a curse never spends luck by mistake and a price never
cancels Hex. Pure numbers for it are in `fate/LuckMath` (no game code; `tools/tests/WheelOfFortuneOddsTest.java`).

```java
LuckUse.bless(target, 30);     LuckUse.curse(target, 30);       // +30 Luck / +30 Hex
LuckUse.spend(player, 1);       // takes up to 1 Luck, returns what it took
LuckUse.spendSmall(player, 1);  // the same, but free at Luck 100+ (a small fortune never drains a full bar)
LuckUse.cleanse(target, 10);    // washes up to 10 Hex off
LuckUse.pay(player, 10);        // a price in luck: from Luck first, the rest becomes Hex
LuckUse.spendRoll(player, tier);// a lucky Wheel result spends Luck, an unlucky one Hex
LuckUse.addFortune(e, 20);      LuckUse.addMisfortune(e, 20);
LuckUse.atLeast(e, Bar.HEX, 100);   // raises a bar to at least 100, never lowers it
LuckUse.mishapOdds(e);          // x0.5 (Luck 300) .. x2 (Hex 300) on a Misfortune mishap's chance
LuckUse.goodOdds(e);            // x0.5 (Hex 300) .. x1.5 (Luck 300) on its own lucky roll (a dodge, a crit)
LuckUse.clearMisfortune(e);     // the Misfortune curse and its bar
LuckUse.purify(e);              // a full cleanse: Misfortune, its bar and all Hex (Luck and Fortune stay)
LuckUse.describe(e);            // "Luck 40 · Hex 12 · Fortune 3 · Misfortune 0"

LuckMath.ramp(luck, .002, .2, .3);  // the old number up to 100 (0.2% a point, 20%), then on to 30% at 300
LuckMath.skew(roll, net, true);     // past 100 net luck, a material roll leans to the best (or worst) end
```

**How the older powers use the bars now (Wheel of Fortune part 3):**

| Power | Fills / spends | Reads |
|---|---|---|
| Wheel Of Fortune's wheel (Fate, FateOdds) | lucky result spends Luck, unlucky spends Hex (1-3) | Luck - Hex: 1% a point to leave Gold up to 100 (unchanged); past 100 always leaves Gold and leans toward Netherite / Wood (at 200 the material roll is squared toward that end) |
| Wheel Of Fortune passives (dodge, crit, bonus drop) | spendSmall 1 Luck (free at 100+) | the Luck bar, 0.2% a point to 20% at 100, 30% at 200; crits also x goodOdds |
| Wheel Of Fortune Hex trip | uses 1 Hex up | the Hex bar, same ramp |
| Calamity Attraction / Serpent fray | pay 10 / 1 (Luck first, rest Hex) | |
| Winner's Gambit jackpot, Cycle revival, Opportunity, Body of Mercury, Fate Fragments boon | bless | |
| Wheel Of Fortune HUD and vision | | shows Luck, Hex and the bias |
| Misfortune (every Pathway) | Misfortune.add fills the Misfortune bar (part 2) | mishap chance x mishapOdds; Hex / Luck pick the worse / milder of two draws (up to 50% at 200) |
| Servant Of Concealment's curse | +4 Hex per level laid (`ServantOfConcealment.CURSE_HEX_PER_LEVEL`) | Ill Omen chance x the attacker's mishapOdds |
| Magnified Fate | leaves 5 Hex (`MagnifiedFates.HEX_LEFT`) | shrugged off by Luck (10% at 100, 20% at 200); a second fitting fate on Hex (25% at 100, 50% at 200) |
| Eternal Aeon Fate Fragments | Fortune fragment carries Luck (up to 40) and the Fortune bar (up to 50); Misfortune fragment carries Hex (up to 40), the curse and its bar | a creature can offer both at once |
| Misfortune Gift | carries Hex and the curse with its bar; the taker gets Hex | the Hex bar |
| Fate Ritual, Broken Oath, Misfortune Gift (mob), Ruin | bless / curse; Ruin empties Luck and sets Hex to at least 100 | |
| Fortune halo, Fate of a name | | Luck - Hex; a Misfortune bar of 80+ reads as a coming disaster, a Fortune bar of 80+ as a coming fortune |
| Unbroken Circle (Fate reset) | restores all four bars | |
| Sun / Mother cleanse | purify | |

Tests: `wheel_of_fortune_luck_verbs`, `_old_luck_api`, `_fate_wheel_bars`, `_mishap_odds`, `_magnified_fate`, `_purify`, and the pure `tools/tests/WheelOfFortuneOddsTest.java` and `FateOddsTest.java`.

### Leaning: chance is on their side

For whoever everything comes to: a god of luck, a hungry god at the end of all roads. A roll between two creatures (a dodge, a crit, a spell that goes astray, a doubt) asks Leaning instead of the random source. If one of the two is favoured, the dice fall twice and the one that is better for them counts. If both are, or neither, they fall once, as ever.

```java
Leaning.addRule(one -> MyPathway.isMyPathway(one, 0));                    // once, in a setUp: who is favoured

if (Leaning.comes(victim.getRandom(), 0.25, victim, attacker)) dodge();   // 25%, good for the victim and bad for the attacker
double roll = Leaning.roll(random, caster, target);                       // 0 to 1, the higher the better for the caster
```

| Call | What it does |
| --- | --- |
| `addRule(one -> ...)` | Whoever this holds for is favoured. Asked at every roll: keep it cheap |
| `comes(random, chance, good, bad)` | True with this chance. `good` is who profits from a yes, `bad` who suffers from it; either may be null |
| `roll(random, good, bad)` | The number itself, 0 to 1 |
| `odds(chance, good, bad)` | What the chance comes to: 50% is 75% for a favoured `good`, 25% for a favoured `bad` |
| `leansTo(one)` | Is this one favoured |

**What it does not do.** It changes no roll that does not ask it: vanilla's own rolls, loot and random targets fall once. A sure thing (chance 0 or 1) stays sure. New ability with a chance in it? Ask Leaning, and it works against these gods too.

Already asked by: Falter, BentFate, MagnifiedFates, the dodges and crits of the Wheel of Fortune, and the chances of the Everlasting, Door, Eternal Aeon, Chaos Mist, Eternal Edict and Darkness Pathways.

### Misfortune disasters (Wheel of Fortune)

What happens when a creature's `MISFORTUNE` bar fills (`item/artifacts/uniqueness/wheel_of_fortune/FortuneDisasters`). It works for every living thing with bars, not only whoever holds the die.

```java
FortuneDisasters.trigger(target, strength, source);   // a disaster now; strength 0..1 (1 = a full bar), source may be null
FortuneDisasters.trigger(target, Disaster.DOOM, 1, player);  // that one disaster
FortuneDisasters.strike(entity);                      // the full-bar one: empties MISFORTUNE, then strikes (half for a dormant die)
FortuneDisasters.addListener((victim, disaster, strength, source) -> ...);
FortuneDisasters.levelFor(strength);  hexFill(hex);  envy(luck);  allowed(level);   // the numbers, no game needed
```

- **Full bar:** `MISFORTUNE` reaching 100 strikes a disaster a tick later, then the bar is 0. A player who only carries the die (dormant) gets a half-strength one.
- **Hex fills Misfortune:** above Hex 100 it fills Misfortune each second, in a straight line up to 0.5 a second at Hex 200 (a quarter of that with a dormant die).
- **Luck draws envy (downside 2):** at Luck 150 or more every Misfortune fill counts twice (a `FortuneBars` fill modifier, so curses, the die and Hex all count; transfers do not).
- **Which disaster:** one of the curse's own mishaps struck at a set level, 4 for a sliver of Misfortune up to 10 for a full bar, so the big ones need a big bar: Rockfall (1 to 3 falling stones), Calamity, Crushing weight, Withering, Thunderstruck, Meteor storm, Chain of mishaps (2 or 3 in a row), Doom, and Turn of the wheel (a quarter of its Luck turns to Hex and its Fortune is lost).
- **Players are never killed by one:** each hit takes at most 35% of max health times the strength and leaves at least 1 heart, wither is cut to Wither I for 3 seconds, and a meteor storm is three capped stones. Mobs take the curse's full numbers.
- **Cash in** (the die's R wheel) drops Misfortune on someone else: `trigger(target, misfortune / 100, holder)`; the caller empties the holder's bar.

Every number is in `WheelOfFortuneTuning` (Misfortune, part 6). Tests: `-PonlyTests=wheel_of_fortune_disaster`.

### Fortuitous encounters (Wheel of Fortune)

What happens when a creature's `FORTUNE` bar fills (`item/artifacts/uniqueness/wheel_of_fortune/FortuneEncounters`, looks in `FortuneEncounterFx`). It works for every living thing with bars, not only whoever holds the die: a mob given Fortune gets the encounters a mob can use.

```java
FortuneEncounters.trigger(who, strength);          // one now, picked by weight among those that fit; strength 0.1..2 (1 = full)
FortuneEncounters.run(who, "treasure", 1);         // that one encounter, if it fits (true when it happened)
FortuneEncounters.checkFull(who);                  // Fortune >= 100: back to 0, then a full one (half for a dormant die)
FortuneEncounters.pick(who, sl, strength, roll01); // which one a roll would bring, without bringing it
FortuneEncounters.fitting(who, sl, strength);      // every one that fits now
FortuneEncounters.add(new Encounter("id", "Name", argb, weight, scalesWithStrength, (who, sl) -> fits, (who, sl, s) -> ...));
FortuneEncounters.addListener((who, encounter, strength) -> ...);
```

- **Full bar:** `FORTUNE` reaching `WheelOfFortuneTuning.ENCOUNTER_AT` (100) on anyone fires one a tick later through `FortuneBars.onReach` (`hookIntoBars`, from the wiring), and every player is also checked twice a second; the bar empties first, so one full bar never brings two.
- **Strength:** 1 for a full bar, 0.5 when the die only sleeps in the inventory (`strengthFor`); Cash in passes its own. Every number below scales with it.
- **The look:** a golden wheel of fate turns over the head, gold rings climb from the ground, coins and stars burst out, a bell and chimes ring, and a player reads "Fortune smiles: <name>" over the hotbar. Each encounter adds its own touch.
- **The pool** (weight, who it fits):
  - **A treasure chest** (16, players): a chest springs up on solid ground two blocks in front, with 3 + 5 x strength stacks (gold, iron, emeralds, diamonds, pearls, golden food, arrows, bottles of experience, very rarely an enchanted golden apple). No room: the loot bursts out at their feet.
  - **Heaven's favour** (14, players with a foe within 24 blocks): golden lightning on the nearest foe, branching to 1 + 2 x strength foes near it, 40 x strength damage each.
  - **A blessing** (16, anyone): healed (all the missing health at strength 1), harmful effects cleansed at full strength, Regeneration II, Absorption, Resistance and Luck.
  - **A rare Beyonder ingredient** (6 x strength, players): a characteristic of a random Pathway, Sequence 9, or Sequence 8 one time in 4 at full strength.
  - **A friendly stranger** (10, players): an iron golem summoned for 30 + 30 x strength seconds; two wolves under strength 0.75.
  - **A shower of experience** (14, players): 30 + 70 x strength experience over 2 seconds.
  - **A lucky find** (12, players): 2 + 3 x strength handfuls of gems and gold burst out of the ground.
  - **Fortune mends** (8, anyone with something worn out): everything worn or held is mended (fully at strength 1).
  - **A lucky streak** (10, anyone): +40 x strength Luck, Speed and Haste for 30 seconds.
  - **A loaded roll** (8, players carrying the die): the die rolls at once on 4, 5 or 6 (`Hooks.freeCast`; the R wheel may replace it).

Every number is a `public static` at the top of `FortuneEncounters`. Tests: `-PonlyTests=wheel_of_fortune_encounter`.

### Study

How well one caster knows one entity, from 0 to 100%. Every caster has a gauge of their own on everything; two casters never share theirs. Everything a caster does to what they know hits harder: every full 10% is 5% more damage, 50% at most (`BONUS_PER_TEN`, `MOST_BONUS`). The bonus is put on in a `LivingHurtEvent` for every hit whose attacker (or the owner of the projectile) has a gauge on the one hurt, melee and abilities alike, so nothing has to multiply anything by hand. Left alone for 10 seconds (`IDLE_TICKS`), a gauge falls 5 a second (`DECAY_PER_SECOND`). Hermit is built on it.

```java
Study.add(player, target, 25);               // 25% more (100 at most); returns the new value
Study.strike(player, target, 20f, 10);       // Spells.strike (with the bonus), then 10% more
if (Study.knowsWeakness(player, target)) ... // 50% or more (Study.WEAKNESS)
if (Study.isUnderstood(player, target)) ...  // 100% (Study.FULL)
Study.hold(player, target, 100, 160);        // at least 100% for 8 seconds, whatever it was; it does not fall meanwhile
Study.set(player, target, 100);              // straight to a value
int had = Study.take(player, target);        // all of it gathered up, and forgotten
List<Study.Known> taken = Study.takeAround(player, sl, center, 32);
for (Study.Known known : Study.knownBy(player)) { known.target(); known.percent(); }   // most known first
```

`get(caster, target)`, `bonus(caster, target)`, `forget(caster, target)`, `forgetAll(caster)`, `isImmune(target)`. Rules, once in a static block:

```java
Study.addImmunity(entity -> ...);                     // nobody can build Study on it (a mind that cannot be read)
Study.addDecayScale(caster -> 0.5);                   // this caster's gauges fall at half the speed
Study.addListener(new Study.Listener() {              // the look: Study shows nothing itself
    public void changed(Player caster, LivingEntity target, int before, int after) { ... }
    public void forgotten(Player caster, LivingEntity target) { ... }
});
```

Not saved: a restart forgets everything; a caster who logs out or dies forgets what they knew, and a gauge on something that dies is gone. `hold` works on the immune too (it is a power over that one entity, not study). Hermit's listener draws an eye over each enemy that only the caster sees (`Hermit.showStudy`).

### Scrolls

Spells kept on paper. A player carries a pouch of scrolls, oldest first; reading one casts its spell at once, for free. Any spell can be a scroll: register it once with a key, written as a function of who reads it and how strong it is, with no payment inside. The same code then runs when it is cast by hand, read from a scroll, repeated by an echo or empowered by a passive (see "Write a spell as a function" under "Tricks worth copying").

```java
// once, in a static block: key (no commas), name, what it costs by hand, the spell
Scrolls.register("my_pathway_hex", "Hex", 1250, (reader, sl, power) -> hex(reader, sl, power));

// cast by hand: pay, cast, and remember it as the last Scrollable spell (what an Inscribe writes)
if (Spells.paySpirituality(player, 1250) && hex(player, sl, 1f)) Scrolls.cast(player, "my_pathway_hex");

String dropped = Scrolls.add(player, "my_pathway_hex", 3);   // into the pouch, 3 at most: the one that fell out, or null
String key = Scrolls.takeOldest(player);                      // null when empty
Scrolls.Kind kind = Scrolls.kind(key);                        // kind.name(), kind.cost(), kind.spell()
if (!kind.spell().cast(reader, sl, 1f)) Scrolls.putBack(player, key);   // it found nothing to do: back in front, unspent
Scrolls.addListener((player, pouch) -> MyFx.showPouch(player, pouch));  // the pouch changed: its pictures
```

`pouch(player)` (a copy), `size`, `isFull(player, capacity)`, `lastCast(player)` (a `Kind` or null), `clear`, `show(player)` (tell the listeners again, after a relog). A spell returns `true` when it went off and `false` when it found nothing to do. The pouch and the last cast are kept in the player's persistent data, so they survive a relog; dying burns them. Keys that are no longer registered are left out when the pouch is read, so register every kind before any pouch is read (Hermit does it in its events' static block).

**Pouches of their own.** The calls above all use the one pouch every player carries (`Scrolls.DEFAULT`, Hermit's). Anything else that keeps spells on paper gets its own pouch by name, saved apart and shown by its own listeners, so two Pathways (or an artifact) never mix their scrolls. Each scroll in it can carry a short note (how strong it was written, how much life a folded Painting had left), without commas or `|`:

```java
static final Scrolls.Pouch FOLDER = Scrolls.pouch("my_pathway_folder");   // the same pouch for the same name

Scrolls.Entry dropped = FOLDER.add(player, "my_pathway_hex", "250", 3);  // with a note; a full pouch drops its oldest
Scrolls.Entry one = FOLDER.take(player, "my_pathway_hex");   // the oldest of that kind, or null
one.key();  one.note();  one.kind();
FOLDER.putBack(player, one);                                 // unused: back in front
FOLDER.addListener((player, keys) -> MyFx.showFolder(player, keys));
```

Also `takeOldest`, `entries`, `keys`, `count(player, key)`, `size`, `isFull`, `clear`, `show`. Every pouch is kept through relogging, burnt on death, and shown to its listeners again on login and respawn. The Sublunary Eye Pathway's Gallery is one (`SublunaryEyeGallery`: folded Paintings with their age as the note).

### Stomach: swallow, spit, digest

First say what kinds there are and who has room, once:

```java
static final Stomach.Kind FLAME = Stomach.kind("my_flame", "Flame", 0xFFFF8030)
        .spit((owner, sl, morsel, target, at, strength) -> {             // target may be null: then toward 'at'
            if (target == null) return false;                             // false: it stays inside
            Spells.strike(owner, target, morsel.power * strength);
            return true;
        })
        .digest((owner, sl, morsel) -> owner.heal(2))
        .lasts(1200);                                                     // digests by itself after a minute (0: never)

Stomach.rooms(one -> wearsMyArtifact(one) ? 3 : 0);                       // the largest answer of all rules counts
```

Then use it:

```java
Stomach.swallow(owner, Stomach.morsel(FLAME).named("Fireball").power(12));     // false: no Stomach, or only stubborn morsels in it
Stomach.spit(owner, sl, Stomach.newest(owner), Spells.aimEnemy(owner, sl, 24), Spells.aimPoint(owner, sl, 24), 1.5f);
Stomach.digest(owner, sl, morsel);     Stomach.digestAll(owner, sl);           // all but the stubborn ones; how many
Stomach.remove(owner, morsel);                                                  // used up in some other way (cooked)
Stomach.of(owner)   Stomach.newest(owner)   Stomach.room(owner)   Stomach.empty(owner)
```

A morsel carries `name`, `rgb`, `power`, a `tag` and a `thing` (anything that cannot be written down, such as a creature or a cast), `age` and `ticksLeft()`.

| Say of a kind | What it does |
|---|---|
| `inside((owner, sl, morsel, strength) -> ...)` | what happens when it goes off inside. Without it, it is spat at its own owner (`target == owner`) at half strength |
| `stubborn()` | `digestAll` leaves it alone and it never goes off inside. It does take room |
| `second(...)` | runs every second that it is in there (a living creature that is being digested) |
| `released(...)` | its owner died, left the game or was emptied. Let out here what must not be lost |

**Full?** The oldest morsel that is not stubborn goes off inside first (`OVEREATEN`, 0.5), so an enemy can overfeed somebody on purpose.

**Rules of your own**, once: `Stomach.paces(one -> isResting(one) ? 2 : 1)` makes morsels digest faster by themselves; `Stomach.addListener((owner, sl, morsel, what) -> ...)` hears every change (`SWALLOWED, SPAT, DIGESTED, OVEREATEN, USED, RELEASED`), for a counter on the screen or a look.

What it does not do: it catches nothing (find the shots with `Spells.hostileShotsAround`), it shows nothing, and it is not saved: a player who leaves the game comes back with an empty Stomach.

### Dispel

Everything that keeps someone safe, off at once. Hermit's Erase (`HermitKnowledge.erase`).

```java
if (Dispel.isConjured(target)) {                 // a summon, or what a rule names (a decoy, a projection)
    Dispel.unmake(target);                       // gone, no drops
} else {
    int boons = Dispel.boons(target);            // every beneficial potion effect off
    int wards = Dispel.statuses(target);         // Substitute, DeathWard, DamageLink (both kinds), Concealment,
}                                                // Unnoticed, Invulnerable, a marionette's strings
```

A Pathway with a ward of its own adds it once, in a static block: `Dispel.addRule(entity -> MyWard.isUp(entity) && MyWard.breakIt(entity))` (true when something was taken off), and `Dispel.addConjuredCheck(entity -> ...)` for its decoys. Nothing is saved; it only acts when called.

### Invulnerable

For a while nothing can hurt, choose or hold an entity, and what would have hurt it is added up. Unlike `Concealment` it is still seen and its models drawn. Hermit's Informatization.

```java
Invulnerable.grant(player, 120);                 // 6 seconds (granting again keeps the longer)
float taken = Invulnerable.end(player);          // ends now; everything it absorbed
```

`isGranted(entity)`, `ticksLeft`, `absorbed` (so far). Every hit is cancelled (not the void or `/kill`) and its amount added; mobs that had it as their target forget it and cannot pick it again; `Spells` aiming passes over it; every `Root` on it is lifted. When its time runs out it simply ends: call `end` yourself to read what it took. Not saved.

### Appraisal

One caster has read an entity for a while: they know what it is weak to, and their **ability** hits on it land harder, by the mark's own bonus and by `MATCH_BONUS` (50%) more when the hit is of the kind it is weak to. Every caster has marks of their own. The Paragon is built on it (`Paragon.appraise`); it fits any "I have studied you, now I know where to strike".

```java
Appraisal.mark(player, target, "corrosion", 240, 0.15f);   // 12 s: weak to corrosion, +15% from my abilities
Appraisal.strike(player, target, 36f, "corrosion");         // Spells.strike as an ability hit of that kind: +15% and +50%
Appraisal.strikeTrue(player, target, 90f, null);            // Spells.strikeTrue, an ability hit of no kind: +15% only
Appraisal.as("pierce", () -> Spells.strikeThrough(player, target, 30f));   // any damage code, counted the same way
Appraisal.weakness(player, target);   Appraisal.isMarked(player, target);   Appraisal.markedBy(player);
Appraisal.spend(player, target);      // a finisher used it up (false: there was none)
Appraisal.wipe(target);               // every caster's mark off it
Appraisal.addListener(new Appraisal.Listener() { ... });    // marked / ended(caster id, target, End): the look
Appraisal.addImmunity(entity -> ...);                       // nobody can mark it (mark returns false)
```

- Only hits made inside `strike`, `strikeTrue` or `as` get the bonus: a melee swing does not, nor damage that comes later on its own (bleeding, corrosion). `isAbilityHit()` and `hitKind()` say what is landing right now, for a status of your own that cares.
- The kind is any word your Pathway uses. What a target is weak to comes from a **`WeaknessTable`** of your own:

```java
private static final WeaknessTable WEAKNESS = WeaknessTable.otherwise("pierce")
        .rule("pierce", one -> one instanceof Player)
        .rule("starlight", one -> one.is(EntityTypeTags.UNDEAD) || Marionette.isSummoned(one))
        .rule("corrosion", one -> Construct.isConstruct(one) || one.getArmorValue() >= 8);
String weak = WEAKNESS.of(target);    // the first rule that fits, from the top; else "pierce"
```

- A mark ends when its time is up, when it is spent or wiped, when the target dies and when the caster logs out (`End`: `TIME`, `SPENT`, `WIPED`, `DIED`, `CASTER_GONE`). Not saved.

### Exposed

Someone cannot hide for a while: a `Concealment` on it ends, an `Unnoticed` ends, invisibility comes off and cannot be put on, every tick while it lasts. A survey that drags the hidden out, a mark that will not let go. The Paragon's Survey and Appraise.

```java
Exposed.apply(target, 60);                 // 3 seconds; longer is kept
Exposed.isExposed(entity)   Exposed.ticksLeft(entity)   Exposed.end(target)
Exposed.addListener(one -> ...)            // it just pulled someone out of hiding: the look
Exposed.addException(one -> ...)           // hiding that must be left alone (Exile already is)
```

An ability of your own that hides something on purpose while it may be Exposed (a body written into a book, a soul inside a host) needs an `addException`. Saved with the entity.

### Enfeebled

The other half of `Vulnerable`: something **deals** less damage for a while, with everything that names it as the attacker (melee, its arrows, its abilities).

```java
Enfeebled.apply(target, "my_pathway_sapped", 0.3f, 200);   // 10 s: 30% less
Enfeebled.cut(entity)   Enfeebled.ticksLeft(entity, name)   Enfeebled.remove(target, name)   Enfeebled.clear(target)
```

Every reason has a name; the biggest running cut counts, and applying a name again never makes it shorter or smaller. Made before the target's armor. Saved with the entity. The Paragon's Mutation (`ParagonAstronomy`); the planned Eroded uses it too.

### Disbelief: it was never there

A creature doubts that it exists. It is seen through, hits weaker, and its health drains away without a blow. Whoever of its own side stands by and believes in it slows that down. When little is left of it, it was never there.

```java
Disbelief.of(target, player)                     // who, and whose doing it is
        .lasts(200)                              // ticks (default 200)
        .weaker(0.6f)                            // it does 60% less meanwhile (default 0.5)
        .drain(0.03f)                            // this share of its max health every second (default 0.03)
        .vanishes(0.15f)                         // under this share of its health it is gone (default 0.15; 0: never)
        .believers(8, 0.5f)                      // each friend of it within 8 blocks halves the drain (the default)
        .onBeat(believers -> MyFx.lines(sl, target, believers))      // every second
        .onVanish(() -> MyFx.rubbedOut(sl, target))      // right before it is gone
        .onEnd(() -> MyFx.solid(sl, target))     // once, however it ended
        .start();                                // false: dead, or it doubts already

Disbelief.isDoubting(entity);   Disbelief.ticksLeft(entity);   Disbelief.end(entity);   Disbelief.believersIn(entity, 8);
```

**A whole ability.** It only works on the lonely, and it does not kill:

```java
static AbilityWheel.Result nobodyKnowsYou(ServerPlayer player, ServerLevel sl) {
    LivingEntity target = Spells.aimEnemy(player, sl, 20);
    if (target == null || !Disbelief.believersIn(target, 12).isEmpty()) {
        Spells.tell(player, Component.literal("Somebody still knows it."));
        return AbilityWheel.Result.REFUSED;
    }
    boolean boss = Spells.isBoss(target);
    boolean fades = Disbelief.of(target, player).lasts(160).drain(boss ? 0.005f : 0.04f).vanishes(0).start();
    return fades ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
}
```

- **Choose the numbers for bosses yourself**, as above. `vanishes` is a death like any other, with drops.
- Who believes: whoever is on its side (for a monster every monster that does not fight it), is awake, can think and is not in doubt itself.
- The drain is no blow: no armour, no knockback, it wakes nobody and never kills by itself. What is hidden or out of reach loses nothing.
- Milk and every cleanse end it. Not saved.

Used by You Are Only a Thought of the Everlasting Pathway (`EverlastingPhilosophy.doubt`).

### Gravity

Something is heavier or lighter for a while, through the game's own gravity attribute (no potion swirls, and a player's own screen agrees).

```java
Gravity.set(enemy, "my_pathway_crush", 3.0, 40);   // three times as heavy: it drops like a stone
Gravity.set(ally, "my_pathway_float", 0.3, 40);    // long, slow jumps and falls
Gravity.set(enemy, "my_pathway_lift", -0.15, 40);  // below 0: it falls upward, slowly (lifted off the ground)
Gravity.factor(entity)   Gravity.ticksLeft(entity, name)   Gravity.clear(entity, name)   Gravity.clearAll(entity)
```

Reasons multiply together. It does not stop fall damage: lift someone with `FallGuard` as well. Saved with the entity. Blessing of Stars presses enemies down with it; Rewrite Principles and Mechanical Heaven are planned on it.

### Weight

Heaviness: something is made Heavy for a while, at a level from 1 to `MAX_LEVEL` (3). Condenser's Pressed, Tidal Surge, Scaled Form's blows, Heavybringing and the Neutron Star; Gravity Authority is an `addImmunity` rule.

```java
Weight.put(enemy, 1, 60);          // Heavy for 3 seconds
Weight.put(enemy, 3, 100);         // very heavy
Weight.isHeavy(entity)   Weight.level(entity)   Weight.ticksLeft(entity)   Weight.end(target)
Weight.addImmunity(entity -> ...)  // some cannot be made heavy (and what they had ends)
```

While Heavy: slowed (`SLOW_PER_LEVEL`, 20% a level, `SLOW_MOST` 70%, through the movement speed attribute), no jumping, no flying (creative-style flight and elytra stop), falling like a stone (`status/Gravity`, `GRAVITY_PER_LEVEL`) with falls hurting `FALL_PER_LEVEL` (30%) more a level, and what it shoots flies at `SHOT_SPEED` (60%). Putting it on again keeps the higher level and the later end. Saved with the entity; all the numbers are `public static` at the top of the class.

### Unreadable

Someone cannot be picked out from further than a few blocks: mobs further away cannot target it (and those hunting it from further lose it), and abilities cannot **choose** it from further (`Spells.canBeChosen`; with no chooser named, not at all). It is seen and can be hurt; what hits an area still catches it.

```java
Unreadable.apply(ally, 20, 6.0);       // 1 s, 6 blocks: put it on again every half second from a zone
Unreadable.isUnreadable(entity)   Unreadable.range(entity)   Unreadable.ticksLeft(entity)   Unreadable.end(entity)
```

Saved with the entity. The Paragon's False Constellations, the Door's Interference.

Something that should know when an ability's aiming passed over an Unreadable entity because the chooser was too far
(the Door turns the first search back on its caster):

```java
Unreadable.addTurnedAwayListener((chooser, target) -> { ... });   // once, in a static block; aiming asks often, so act once
```

### Unbound

Every lock on an entity springs open at once, and for a moment nothing of that kind takes on it again. The Door's Slip Free.

```java
Unbound.free(target, 30, false);     // roots (not a Teleport one), harmful effects, fire, Cleansing statuses and control end;
                                     // for 1.5 s no root and no harmful effect takes on it
Unbound.free(target, 30, true);      // Teleport roots too
Unbound.breakControl(target);        // only the control (mind control, strings): see addBreaker
Unbound.isUnbound(entity)   Unbound.ticksLeft(entity)
Unbound.addBreaker(entity -> MyCharm.isCharmed(entity) && MyCharm.end(entity));   // once: a kind of control it ends
```

A hold that is not a root (a Decree's Rule) is not its to open. Nobody registers a breaker yet: give one to every control a
Pathway adds (a charm, a puppet's string on a player), and `free` and `breakControl` end it.

### Starlit

One player's mark on a few creatures (at most `Starlit.MAX_PER_CASTER`, 3; a new one past that replaces the oldest). It says
"caught": what comes next can need it (the Door's Exile and Starlight Seal), and the Pathway draws it for the caster and
their allies.

```java
Starlit.mark(target, player, 240);           Starlit.has(target, player)     Starlit.hasAny(target)
Starlit.ticksLeft(target, player)            Starlit.consume(target, player)  // used up: true if it was there
Starlit.marked(player)                       Starlit.markers(target)
Starlit.addListener((caster, target) -> ...) // once: a mark ended (time up, replaced, consumed, died, logged out)
Starlit.addImmunity(entity -> ...)           // once: nothing can mark these (mark returns false); a Seal's guard
```

Nothing shows by itself (`Planeswalker.starlit` marks and shows it). Not saved.

### Anchors

Places a player saved, each name its own list (start it with your class). Kept through death.

```java
Anchors.Anchor dropped = Anchors.add(player, "my_class_marks", sl, spot, 12000, 3);   // 10 minutes, at most 3 (the oldest goes)
Anchors.list(player, "my_class_marks")                         // the live ones, oldest first
Anchors.removeNear(player, "my_class_marks", sl, spot, 1.5)    // picked up (or null)
Anchors.aimed(player, "my_class_marks", 10)                    // the one in this dimension nearest the crosshair, 10 degrees at most
anchor.at()   anchor.isIn(level)   anchor.until()
```

Going to one in another dimension: `Teleport.of(player).goTo(Teleport.levelNamed(server, anchor.dimension()), anchor.at())`.
The Door's Star Anchors (the Wanderer's Traveler's Door goes to one in another dimension).

### Seal

A lock that keeps closing itself. The Door's Starlight Seal.

```java
Seal.apply(target, 160);       // Sealed 8 s: no abilities, no teleports (a hold: Root.has says so)
Seal.isSealed(entity)   Seal.ticksLeft(entity)   Seal.lift(target)     // lift is the one way to open it
Seal.guard(ally, 240);         // their connections sealed: no enemy ability can pick them, nothing can Starlit them
Seal.isGuarded(entity)   Seal.guardTicksLeft(entity)
Seal.addListener((target, sl) -> ...)   // once: something tried to open it and it closed again (its look)
```

It is not a root, so nothing that takes roots off opens it: not `Unbound` (Slip Free), not `Spells.cleanse` (the listeners
are told), not milk. A sealed mob's powers are `AbilityLock`ed; taken off, the lock is back within a second. Saved.

### Toy

A creature becomes a little wind-up toy for a while. The Door's Toy Box.

```java
Toy.make(target, 160);         // a quarter of its size (GiantForm), Slowness IV, its hits at a fifth
Toy.isToy(entity)   Toy.ticksLeft(entity)   Toy.release(target)
Toy.addListener(target -> ...) // once: a toy is itself again
```

`SIZE`, `SLOW_LEVEL` and `DAMAGE` are `public static`. One `GiantForm` at a time: growing it again ends the toy. Which
creatures may become toys is the caller's choice (Toy Box spares players and big creatures). Not saved.

### Construct

What is made rather than born: iron and snow golems, anything built or `mark`ed, anything an `addCheck` rule names. Abilities that take things apart ask `isConstruct` (the Paragon's Exploit Flaw and Dissociation).

```java
Construct.isConstruct(target)   Construct.mark(mob)   Construct.addCheck(entity -> ...)
```

It also **builds** them: a vanilla mob called up for its owner (`Marionette`'s summon: it fights for them and vanishes without drops), with the body you say, invisible and silent so only your model shows.

```java
Mob golem = Construct.of(EntityTypes.IRON_GOLEM)
        .health(200).damage(20).steady()            // its health, its blow, no knockback
        .speed(1.2f).scale(0.75f)                   // times its own (optional)
        .lasts(1800).leash(40)                      // 0 = no timer; gone when the owner is further than 40 (or gone)
        .limit("my_pathway_golem", 1)               // one at a time: a new one ends the oldest (REPLACED)
        .onEnd((made, why) -> MyFx.golemEnd(sl, made, tag))   // DIED, TIME, REPLACED, LEASH, OWNER_GONE, ENDED
        .build(player, sl, feet, yaw);              // null if it could not be made there
MyFx.golemBody(sl, golem, 1800, tag);               // the look is yours
```

`.shown()` keeps the vanilla body visible (a decoy that looks like a person). `ofOwner(player, group)` (oldest first; `null` = all), `ownerOf(entity)`, `isBuilt(entity)`, `ticksLeft(mob)`, `extend(mob, ticks)` (a kingdom where made things do not run out), `end(mob)`, `endAll(player, group)`. After a restart a built one is a plain summon that runs out (`lasts` plus two seconds, or an hour). The Paragon's Living Doll and Golem (`ParagonAlchemy`).

### AbilityLock

No abilities for a while, but the hands still work: a player's ability keys are refused (`Root`'s ABILITIES), a mob's projectiles vanish as they are fired and every hit it makes that is not its own body striking is stopped, so it fights only in melee. Unlike `Silence`, a mob keeps its melee.

```java
AbilityLock.apply(target, 160);        // false: immune or dead
AbilityLock.isLocked(entity)   AbilityLock.ticksLeft(entity)   AbilityLock.lift(target)
AbilityLock.addImmunity(entity -> ...)
```

Saved with the entity. The Paragon's Mathematical Maze and Reality Knowledge (`ParagonCivilization`).

### Connection

Who a player is connected to: someone they hit, cursed, chained or sentenced lately. For a curse that reaches across the world, a scrying, a mark that finds its bearer anywhere.

```java
Connection.touch(player, target);                   // connected now (every hit a player lands does this by itself)
Connection.has(player, target, 12000);              // touched in the last 10 minutes?
Connection.ticksSince(player, target);              // how long ago (-1 = never, or forgotten)
Connection.latest(player, 12000);                   // the newest one still alive anywhere on the server, or null
Connection.all(player, 12000);                      // all of them alive anywhere, newest first
Connection.find(server, id);                        // a living entity by id, in any dimension
Connection.clear(player, target);   Connection.clearAll(player);
Connection.addListener((owner, target, fresh) -> ...);   // fresh = new, or it had run out: a look only the owner sees
```

- The ability says how long ago still counts, so one connection serves them all (10 minutes for one, 30 for a stronger one). Nothing older than `KEEP_TICKS` (30 minutes) is kept, and each player keeps their `MAX_PER_OWNER` (64) newest.
- Hits connect by themselves: any damage whose source is a player (melee, arrows, spells), once it really lands. `Connection.HITS_CONNECT = false` leaves it to `touch` alone.
- A mob that dies is forgotten by everyone; a player is not (they come back). Time is the server's, so it counts the same in every dimension. Not saved.
- Used by Curse by Connection and Cursed Artifact (`ChainedCurses.java`), and every Chained curse (`Chained.curse`) and Death Sentence make one.

### Nocturnality

How dark it is for an entity, as one number, and night forced on a place or a body.

```java
float dark = Nocturnality.darkness(entity);          // 0 = full light ... 1 = pitch black (block light, and sky light at a quarter by night)
Nocturnality.isDark(entity);                          // at least DARK (0.75): full dark
Nocturnality.forceNight(sl, center, 20, 800);         // 40 s of night 20 blocks round a spot: darkness() is 1 there
Nocturnality.forceNight(entity, 200);                 // night that goes with the entity (saved with it)
Nocturnality.isForcedNight(entity);   Nocturnality.inDaySun(entity);   // the bright sun of day under the open sky
```

It only changes what `darkness()` says: the sky the players see is not touched. Forced night on a place is not saved. Used by Servant Of Concealment's Nocturnality, Deep Night, Night Domain and Nightmare World.

### GiantForm

The entity swells to a bigger body for a while, with longer reach and step, and a madness that can rise until it breaks the form.

```java
GiantForm.of(1.5)                       // 1.5 times the size it has now (of(0.5): half, a doll's body)
        .reach(1.5).stepHeight(1.0)     // more reach and step (optional)
        .lasts(800)                     // 0 = until GiantForm.end(...)
        .madness(1f / 30f)              // madness each second (0..1); 0 = none
        .everySecond((giant, madness) -> ...)
        .onMad(giant -> ...)            // madness is full: the form ends right after
        .onEnd((giant, why) -> ...)     // TIME, MAD, ENDED, REPLACED, DIED, LEFT
        .grow(player);
GiantForm.isGiant(entity);   GiantForm.madness(entity);   GiantForm.scale(entity);   GiantForm.ticksLeft(entity);   GiantForm.end(entity);
```

- The body is attribute modifiers with fixed ids, so one form at a time; it is on top of what the entity already has (a Pathway's own `Physique` stays).
- It ends, and shrinks back, on death, logout and a change of dimension. Nothing is saved: after a restart nobody is left giant.
- The look is yours (`TwilightGiantFx.giantForm` shows the one-eyed Giant round the caster; show it before `grow`, so it grows from the old size). Used by Twilight Giant's Giant Form, the Chained Pathway's Werewolf Form, and Abomination Form, which shrinks to half.

### Root and Freeze immunities

Some bodies cannot be held. A rule, once in a static block, for as long as it says true:

```java
Root.addImmunity((entity, restriction) -> restriction == RootRestriction.MOVE && isAnchored(entity));   // per restriction
Freeze.addImmunity(entity -> isAnchored(entity));                                                     // no ice takes
Root.isImmune(entity, restriction)   Freeze.isImmune(entity)
```

Roots that last longer or shorter on some bodies (the Door's Footprints of Freedom, a quarter shorter, and Astral
Footing, Teleport roots half as long):

```java
Root.addDurationScale((entity, restriction) -> isSlippery(entity) ? 0.75f : 1f);   // once; every rule that applies is multiplied in
Root.scaledTicks(entity, restriction, ticks)                                       // what a root of 'ticks' really lasts on it
```

A restriction it is immune to is left out when a root is applied, and one it already had ends at its next tick; ice it already had breaks. A frozen player is rooted through `Root` too, so give both rules. A hold you put on yourself must get past your own rule (the Condenser's Singularity holds a Condenser while it gathers: its rule says false while `CondenserGravity.isGathering`). The Condenser's Weight and Density and Neutron Star (MOVE, JUMP and TELEPORT, and no freezing), in `Condenser`'s events.

### Form

A player takes another shape for a while: the body of that shape (attribute changes and potion effects, kept up while it lasts), a weakness afterwards if you want, and a clean end whatever ends it. One manager for every transformation, so each is a few lines. Condenser's Scaled Form and Heavy Body (`CondenserTides`), Radiant Angel Form and Star Dragon Form (`CondenserForms`).

```java
Form.of("my_pathway_scales")
        .lasts(600)                                                      // 0 = until Form.end(player)
        .attribute(Attributes.ENTITY_INTERACTION_RANGE, 1.0, AttributeModifier.Operation.ADD_VALUE)
        .effect(MobEffects.STRENGTH, 1)                                  // Strength II while it lasts
        .aftermath(200)                                                  // Weakness I and Slowness I for 10 s after it
        .flies()                                                         // it can fly while it lasts (status/Flight)
        .cutsDamage(0.4f)                                                // 40% less damage taken (a ConjuredArmor under its name)
        .keepWhile(player -> SoulCore.getPathway(player).equals(PATHWAY))
        .everySecond(player -> MyFx.aura(...))
        .every(10, player -> MyFx.glow(...))                             // its own beat: a burn every half second, a wingbeat
        .onEnd((player, why) -> MyFx.formEnd(...))                       // why: TIME, ENDED, REPLACED, LOST, DIED, LEFT
        .take(player);
```

`Form.isIn(player, name)`, `current(player)` (its name or `null`), `ticksLeft(player)` (-1 = until ended), `end(player)`, `inAftermath(player)`. One form at a time: taking another ends the first (`REPLACED`). The aftermath follows `TIME` and `ENDED` only. The flight, the damage cut and the beat end with the form, whatever ends it. A form cast again to turn back: end it and return `FREE` from a wheel entry that has `.free(player -> Form.isIn(player, name))`, so the cooldown does not stand in the way (the Radiant Angel and the Condenser). Its model is yours to wear (`ParticleShapes.modelOnTurning`) and take off in `onEnd`. Not saved: after a restart nobody is left transformed.

### ConjuredArmor

Armor that is not an item: it weighs nothing and cannot be taken off or dropped.

```java
ConjuredArmor.of("my_class_bone_shell")
        .lasts(900)                     // 0 = until ConjuredArmor.takeOff(...)
        .cut(0.4f)                      // 40% less damage from everything
        .projectileCut(0.6f)            // projectiles 60% less (the bigger of the two counts for them)
        .absorption(8f).regrow(40)      // a layer of absorption, one point back every 2 s without a hit
        .steady()                       // no knockback, slowness does not take
        .onHit((wearer, amount) -> ...)
        .onEnd(wearer -> ...)           // clear its look here
        .wear(entity);
ConjuredArmor.isWorn(entity, name);   ConjuredArmor.ticksLeft(entity, name);   ConjuredArmor.takeOff(entity, name);
```

- Several under different names: the biggest cut counts and the layers add up. Works on mobs too. Not saved.
- Used by Twilight Giant's Dawn Armor and Silver Armor (`dawnArmor` in `TwilightGiantDawn.java`), by Mercury Liquefaction on an ally, by Chained's Undying Flesh (`undyingFlesh` in `ChainedZombie.java`, with `projectileCut`), by the Condenser's Neutron Star (`steady`), and by every `Form` with `.cutsDamage(...)` (the Star Dragon Form).

### ConjuredWeapon

A weapon that is not an item: nothing is put in the hand, so nothing can be dropped, stolen or duplicated. While it is drawn, the player's normal hits are its hits.

```java
ConjuredWeapon.of("my_class_flame_blade")
        .lasts(800)                     // 0 = until put away
        .damage(6f).reach(1.0)          // more on every hit, more reach
        .upkeep(20, 25)                 // 25 spirituality a second; it fades when that cannot be paid (optional)
        .onHit((attacker, target, amount, charge, sl) -> amount)   // charge: how full the attack bar was (1 = full swing)
        .onEnd((wielder, why) -> ...)   // TIME, PUT_AWAY, NO_SPIRITUALITY, REPLACED, DIED, LEFT
        .draw(player);
ConjuredWeapon.isDrawn(player, name);   ConjuredWeapon.ticksLeft(player, name);   ConjuredWeapon.putAway(player, name);
```

- `damage` is scaled by the attack bar, so a spam click adds little. As for `WeaponCoat`, add to `amount` in `onHit` and hurt others a tick later.
- The look is yours (a model held beside the body with `ParticleShapes.modelOnTurning`, cleared in `onEnd`). Not saved.
- Used by Twilight Giant's Sword of Dawn (`drawSword`, `purifyingHit` in `TwilightGiantDawn.java`).

### Marionette

A mob whose strings a player holds. It stops hunting its master and fights for them.

```java
if (Marionette.control(mob, player, 600)) { ... }  // 30 seconds. false if it could not be taken
Marionette.isMarionette(entity);
Marionette.isMarionetteOf(entity, player);
Marionette.of(player);                             // the marionettes that player holds right now
Marionette.ticksLeft(entity);
Marionette.release(mob);                           // lets go: it is its old self again
Marionette.collapse(mob);                          // cuts the strings the way running out of time does
Marionette.summon(mob, player, 600);               // a creature an ability just spawned: fights the same way, does not
                                                   // count toward MAX_PER_MASTER, no control bar, vanishes (no drops) when it ends
Mob hound = Marionette.spawnSummon(EntityTypes.WOLF, player, sl, feet, yaw, 600);   // spawns one there and summons it (null if it could not)
Marionette.isSummoned(entity);
Marionette.diedSummoned(entity);                   // of a body: it was a summon when it was killed (a death takes the strings off first,
                                                   // so a later death handler gets false from isSummoned)
```

What a marionette does:

- It attacks, in this order: what its master last hit, what last hit its master, the fight it is already in, what last hit the marionette, the nearest monster within 16 blocks. It never picks a target of its own.
- With nothing to fight it walks back to its master.
- It cannot target or hurt its master or the master's other marionettes, and spells built on `Spells` leave the caster's marionettes alone.
- Mobs that cannot fight (a cow, a villager) are walked up to the enemy and made to hit it.

**Guard mode.** `Marionette.guard(mob, 4.0)` keeps it within 4 blocks of its master and has it fight only what threatens
them: whatever last hit the master, the fight it is already in, whatever hit it, or a mob that is targeting the master,
each no more than 4 blocks past the guard ring. It drops a chase that strays further and walks back. `guard(mob, 0)` sets
it free again; `isGuarding(entity)` and `guardRadius(entity)` read it. Used by the Hanged Man's servants (Guard mode).

When it ends: the time is up, the puppet dies, or its master dies, logs out or leaves the dimension. When the time runs out the puppet drops dead and its master gets the kill. In the other cases it is just let go.

Settings (change them once, for everyone):

| Setting | Default | Meaning |
|---|---|---|
| `Marionette.DIES_WHEN_TIME_RUNS_OUT` | `true` | `false` = it simply becomes itself again |
| `Marionette.MAX_PER_MASTER` | `3` | Taking one more lets go of the one with the least time left |

The look (a wooden control bar turning above it, strings down to its body) comes with it and is sized to the mob. The status is saved with the mob, so a marionette is still one after a reload; the control bar is not shown again, though.

Limits: a marionette creeper still breaks blocks when it goes off. A few bosses choose their target in their own way (the warden) and can slip the strings, so put a health limit on what may be taken, as `takeHold` does.

### Concealment

An entity steps out of the world for a while.

```java
Concealment.hide(player, 80);      // 4 seconds
Concealment.isHidden(entity);
Concealment.ticksLeft(entity);
Concealment.reveal(player);        // steps back out now
```

While hidden:

- Nobody sees it: body, armor, held items, name and the 3D models stuck to it are not drawn at all, on anyone's screen.
- Nothing can hurt it (except the void and `/kill`).
- Mobs forget it and cannot pick it as a target. Spells built on `Spells` pass over it.
- It can still move. A hidden player who hits something with a normal attack steps back out.

Your abilities decide whether casting ends it. If it should, call `Concealment.reveal(player)` at the start of the cast (it does nothing when the player is not hidden).

Settings: `Concealment.SHOW_PARTICLES` (the puff of fog), `Concealment.BREAKS_ON_ATTACK`.

It works on mobs too, and it is saved with the entity.

### Exile

Someone is put out of the real world for a while and comes back where they left, or where you say. A banishment, a step into a parallel world, a pocket of nowhere.

```java
Exile.banish(target, 120);                                    // 6 seconds; back where it stood
Exile.banish(player, 80, there, (who, sl) -> MyFx.back(sl, who));   // back at 'there', and this runs when it is back
Exile.isExiled(entity)    Exile.ticksLeft(entity)    Exile.bringBack(target)
Exile.addListener(new Exile.Listener() { ... })               // banished / returned: the look of every exile
```

- While out it is hidden, unhurt and untargeted (`Concealment`) and can do nothing at all (`Root`, `EVERYTHING`); it hangs where it was. Coming back takes off the hiding and every hold.
- Banishing what is out already only keeps it out longer. Saved with the entity (the end and the spot); the code given to `banish` does not survive a restart.
- Used by Exile and Last Rebirth (`DukeOfEntropySovereign`, `DukeOfEntropyMausoleums`).

### DeathWard

The next time this entity would die, it doesn't.

```java
DeathWard.arm(player, 1200, 0.5f, (saved, source, level) -> {
    // runs at the moment death was cheated: a blast, a teleport, a message...
    SpellFx.shockRing(level, saved.position(), 6, 0xF0FFE9A8, 12, 0);
});
```

`1200` is how long the ward waits, `0.5f` is the health they come back with (half), and the last part may be `null`.

`DeathWard.isArmed(entity)`, `ticksLeft(entity)`, `disarm(entity)`.

- Saves from everything except the void and `/kill`. A totem of undying in the hand is used first.
- For 2 seconds afterwards nothing can hurt the saved entity, so what killed it does not simply do it again (`DeathWard.GRACE_TICKS`).
- Arming again replaces the old ward. Gone on logout and after a restart.
- To let the player see how long it still waits: `HudTimer.show(player, "my_pathway_ward", "Ward", 1200, 0x9CFFD2)` when you arm it, and `HudTimer.hide(...)` in the part that runs when it saves them.

### Lingering: a death that takes a while

Whoever is killed does not go. For some seconds they are a spirit, unseen and untouched, then they stand up again where your rule says. Dying again soon makes it take longer, so it is no free life. For players and mobs.

```java
private static final Lingering GHOST = Lingering.of("my_pathway_ghost")    // once, in a static field. The name is saved, so do not change it
        .lasts(200)                                                        // 10 seconds
        .register();

@SubscribeEvent
public static boolean onMyDeath(LivingDeathEvent event) {
    return isMine(event.getEntity()) && GHOST.begin(event.getEntity(), event.getSource());      // true cancels the death
}
```

`begin` answers whether they stay. `false` means that nothing happened and they really die.

**A whole ability.** A soul kept in a lamp: its owner comes back at the lamp they placed, and twice as slowly if they die again within ten minutes.

```java
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SoulLamp {

    private static final Lingering KEPT = Lingering.of("soul_lamp")
            .lasts(240)                                          // 12 seconds
            .longer(2, 12000, 1920)                              // twice as long each time within 10 minutes, 96 seconds at most
            .returnsWith(0.5f)                                   // half their health
            .only(dead -> lampOf(dead) != null)                  // no lamp in this world: they die
            .at(spirit -> lampOf(spirit))                        // where they stand up
            .keys(2)                                             // key 2 still works meanwhile
            .shows("The lamp burns", 0xFFC36B)
            .onBegin((spirit, ticks) -> MyFx.soulRises(spirit))
            .everySecond(spirit -> MyFx.soulFlickers(spirit))
            .onReturn((back, beside) -> MyFx.stepsOut(back))
            .register();

    private static @Nullable Vec3 lampOf(LivingEntity owner) { ... }      // the middle of the lamp's block, or null

    @SubscribeEvent(priority = Priority.LOW)                     // after the wards that save at once
    public static boolean onSoulLampDeath(LivingDeathEvent event) {
        return KEPT.begin(event.getEntity(), event.getSource());          // true cancels the death
    }
}
```

| Option | What it does | If left out |
|---|---|---|
| `lasts(ticks)` | how long they are a spirit | 10 seconds |
| `longer(times, within, most)` | each time within `within` ticks of the last return it takes `times` as long as before, `most` ticks at most | always the same |
| `returnsWith(share)` | share of maximum health on return | half |
| `only(who -> ...)` | asked at the moment of death. `false`: they really die | always |
| `beside(spirit -> entity)` | they come back beside this one, in another world as well. Asked when the time is over. `null`: `at` decides | |
| `at(spirit -> spot)` | they come back here, in the world they are in. `null`: where they fell | where they fell |
| `keys(2, 3)` | ability keys a player keeps as a spirit | none |
| `throughWalls()` | a player flies through blocks too | only through air |
| `shows(words, rgb)` | a clock by the hotbar | none |
| `onBegin`, `everySecond`, `onReturn` | your looks. `beside` in `onReturn` may be `null` | |

```java
Lingering.isLingering(entity);   Lingering.ticksLeft(entity);
GHOST.holds(entity);             // a spirit of this kind
Lingering.comeBack(entity);      // now and not later: a friend's rite, a lamp that is broken open
GHOST.nextLasts(entity);         // how long it would take if they died now
GHOST.times(entity);   GHOST.forgive(entity);      // how often it happened lately; forget it
```

**What a spirit can do.** Blows, falls, fire and poison do not reach it, mobs forget it and spells pass over it. A player flies, but cannot strike, use items or blocks, pick anything up or leave the world they are in. What they cast with the keys you leave them works and does not give them away. A mob only walks about. Whoever stands up again is free of harmful effects, and nothing hurts them for 2 seconds.

- **It is not a shield against everything.** `/kill`, the void, `Spells.strikeThrough` and a Decree against `RESURRECTION` kill all the same. `/kill` and the void also end someone who is a spirit already.
- A spot that is not safe is moved to the nearest safe one within 6 blocks.
- Flight is lent and taken back. Someone who could fly for longer anyway keeps their own.
- A look or a power of yours that must not go on through death (a form, a song) is ended by you, in `onBegin`.
- It is saved with the entity: whoever logs out as a spirit comes back as one. How often a player died is kept through a real death too.
- It draws nothing but the fog of `Concealment`.
- In game tests, where players do not tick, call `Lingering.tick(player)` or `Lingering.comeBack(player)` yourself.
- For a save that happens at once use [`DeathWard`](#deathward), for somebody taken out of the world who can do nothing [`Exile`](#exile).

Used by the Everlasting Pathway at Sequence 0 (`EverlastingPassives.GHOST`: a voice that remains as long as somebody remembers it).

### FallGuard

The next landing does no fall damage. For abilities that throw their own caster, or a friend, into the air.

```java
player.setDeltaMovement(0, 2.0, 0);
player.hurtMarked = true;              // makes the player's game accept the push
FallGuard.protect(player, 400);        // safe until they land, for at most 20 seconds
```

`FallGuard.isProtected(entity)`, `FallGuard.remove(entity)`. It ends at the first landing or when the time runs out. Saved with the entity.

### Marks

A number an entity carries for a while: how often your spikes hit it, how many charges a player built up.

```java
int hits = Marks.add(target, "my_pathway_hits", 10, 300);    // one more, 10 at most. All of them last 15 seconds again
float damage = 10f + 5f * (hits - 1);                      // the more it carries, the more this hurts

int paid = Marks.take(target, "my_pathway_hits");            // a finisher: how many it carried, and they are gone
Spells.strike(player, target, 15f * paid);
```

`Marks.count(entity, name)`, `ticksLeft(entity, name)`, `clear(entity, name)`, and `add(entity, name, amount, max, ticks)` for several at once.

- Every name is its own counter. Start the name with your Pathway.
- Each `add` makes all the marks of that name last their full time again. When the time runs out without a new one, they are forgotten together.

#### One player's marks, dropping one at a time

Give the owner (the player who marks) and how many ticks it takes for one mark to wear off. Each player has his own count on the same mob; other players' marks never count for you. Nothing marks by itself: your ability calls `add` when it hits.

```java
Marks.add(target, player, "conqueror_cull", 5, 60);        // one more of yours, 5 at most; one wears off every 3 seconds
int marks = Marks.count(target, player, "conqueror_cull");

switch (Marks.take(target, player, "conqueror_cull")) {    // a finisher that does more the more marks there are
    case 0 -> { /* not marked */ }
    case 1, 2 -> { /* ... */ }
    default -> { /* 3 or more */ }
}
```

Also `add(target, player, name, amount, max, dropEvery)`, `clear(target, player, name)`, `ticksLeft(target, player, name)` (until all are gone) and `ticksToNextDrop(target, player, name)`. Every `add` starts the wear-off clock again, so marks only drop while you stop marking it. They are not shown: use `SpellFx.overHead` with `count(...)` if you want them seen.
- Saved with the entity. To show them, see `SpellFx.overHead` above.

### Resonance

How deep one speaker's voice sits in a creature, from 0 to 100. Two speakers have two numbers in the same head. For whatever wins by being heard: the longer someone listens to you, the more they are yours.

```java
float now = Resonance.add(speaker, listener, 15);      // less for the strong, bosses, players and the undead. What it is after it
Resonance.addAll(speaker, listeners, 15);              // the same words to all of them: 5% more for each other mind, 50% at most
Resonance.set(speaker, listener, 100);                 // exactly this much
float used = Resonance.spend(speaker, listener, 50);   // uses up to 50, returns how much it took
Resonance.of(speaker, listener);   Resonance.stage(speaker, listener);
Resonance.atLeast(speaker, listener, Resonance.Stage.MOVED);
Resonance.forget(speaker, listener);   Resonance.forgetAll(speaker);
```

| From | Stage | What it does by itself |
|---|---|---|
| 0 | `SILENT` | |
| 25 | `LISTENING` | |
| 50 | `MOVED` | 15% less damage to that speaker |
| 75 | `CONVINCED` | (keeps it) |
| 100 | `ENTHRALLED` | (keeps it) |

Everything else a stage means is up to your ability. A pull that only works on those who listen, and uses it up:

```java
LivingEntity target = Spells.aimEnemy(player, sl, 24);
if (target == null || !Resonance.atLeast(player, target, Resonance.Stage.LISTENING)) return refuse("It does not listen to you yet.");
float used = Resonance.spend(player, target, 40);
Spells.pull(target, player.position(), 0.5 + used / 40, 0.2);
```

- **Who gains how much** (`Resonance.scale(speaker, listener)` tells you beforehand). 20% off for each Sequence the listener stands above the speaker, down to a quarter. Bosses half, players and the undead 60%. What has no mind gains nothing: constructs (`BodyKind`) and whatever `addMindless` names. `hasMind` asks.
- **It fades** by 4 a second once the listener has heard nothing of that speaker for 6 seconds. Every `add` that gets through counts as hearing them.
- **Who has heard me.** `listeners(speaker, sl)` are the creatures of this world who are there now, deepest first. `heard(speaker)` is everyone in every world, also in chunks that are not loaded: id, name, world, where it was last seen, and the value. For a list to choose from:

```java
for (Resonance.Heard one : Resonance.heard(player)) menu.entry(one.name() + ", " + (int) one.value());
LivingEntity body = Resonance.find(sl, picked.id());           // null while its chunk is not loaded: use picked.level(), picked.lastSeen()
```

- **Rules of your own**, once, in a static block:

```java
Resonance.addFade((speakerId, listener) -> isUnforgettable(speakerId) ? 0 : 1);         // multiplied. 0: never fades. By id: they may not be there
Resonance.addGain((speaker, listener) -> isDrunk(listener) ? 1.5 : 1);
Resonance.addMindless((speaker, listener) -> isADream(listener));
Resonance.addListener((speaker, listener, before, now) -> ...);                          // another stage, up or down: its look
```

- The listener's death ends it, at the end of that tick, so a death handler still reads how deep it was. The speaker's death does not. A speaker keeps the 256 deepest; one who has left the game fades slowly even with a fade of 0. Kept in memory only.

Used by the Everlasting Pathway: `Everlasting.might` makes everything it does up to 50% stronger by it, and `EverlastingGaze` shows it for whoever you look at.

### Implanted: something alive inside

One creature plants something in another. It lies still as a seed, then lives, then is ripe; it acts on its host by itself, can be woken to do its worst, and leaps to somebody else when the host dies.

**A new living curse**, whole. Copy it, give it an id of its own and change what it does:

```java
/** A leech: drinks 2 a second for its owner, 4 when ripe. Woken it bursts. */
private static final Implanted.Kind LEECH = Implanted.kind("my_class_leech")
        .grows(80, 240)                                    // living after 4 seconds, ripe 12 seconds after that (the default)
        .lasts(800)                                        // 40 seconds in all, then it withers (the default)
        .every(20, (one, sl) -> {                          // every second from living on
            float drink = one.isRipe() ? 4 : 2;
            Spells.strike(one.owner(), one.host(), drink);
            one.owner().heal(drink / 2);
        })
        .onStage((one, sl) -> MyFx.leechGrows(sl, one.host(), one.isRipe()))           // it has become living, or ripe
        .onWake((one, sl, strength) -> Spells.strike(one.owner(), one.host(), 25 * strength))
        .onEnd((one, end) -> MyFx.leechGone(one.host(), end))                          // once, however it ended
        .leaps(10, (one, from, sl) -> MyFx.leechLeaps(sl, from, one.host()))           // optional: without it, it dies with its host
        .register();

static AbilityWheel.Result plantLeech(ServerPlayer player, ServerLevel sl) {
    LivingEntity target = Spells.aimEnemy(player, sl, 24);
    if (target == null || !Implanted.canPlant(player, target, LEECH)) {                // immune, full, or it has yours already
        Spells.tell(player, Component.literal(target == null ? "No enemy there." : "It does not take root in it."));
        return AbilityWheel.Result.REFUSED;
    }
    Implanted.plant(player, target, LEECH);
    return AbilityWheel.Result.DONE;
}

/** The other half: every leech of theirs within 48 blocks bursts now. */
static AbilityWheel.Result burst(ServerPlayer player, ServerLevel sl) {
    for (Implanted one : Implanted.of(player))
        if (one.kind() == LEECH && one.isLiving() && one.host().distanceTo(player) <= 48) one.wake(1f);
    return AbilityWheel.Result.DONE;
}
```

Keep the kind in a static field and touch the class once at the start (its key does), and nothing else needs registering.

```java
Implanted.in(host);   Implanted.of(owner);   Implanted.find(host, owner, LEECH);       // owner null: anyone's
one.stage();   one.isLiving();   one.isRipe();   one.age();   one.ticksLeft();   one.isOver();
one.ripen();                                 // ripe from now on
one.wake(0.5f);                              // its worst, at half strength, and it is gone. A seed can be woken too: ask isLiving() first
one.remove();
```

**Passive ones.** Not everything acts by the clock. For "its blows hurt itself", ask in your own damage event:

```java
@SubscribeEvent
public static void onMyClassHurt(LivingHurtEvent event) {
    if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
    Implanted judge = Implanted.find(attacker, null, JUDGE);
    if (judge != null && judge.isLiving()) Spells.strike(judge.owner(), attacker, event.getAmount() * 0.4f);
}
```

**Rules**, once, in a static block:

```java
Implanted.room(owner -> isMaster(owner) ? 3 : 1);                                      // how many one owner can have in one heart. The highest rule counts, 1 without any
Implanted.pace(one -> Resonance.atLeast(one.owner(), one.host(), Resonance.Stage.MOVED) ? 2 : 1);       // how fast it grows, multiplied
Implanted.addImmunity((owner, host) -> isPure(host));
```

| It ends with | when |
|---|---|
| `WITHERED` | its time is up |
| `WOKEN` | `wake(...)`, right after `onWake` |
| `CLEANSED` | `Spells.cleanse`, `Cleansing` or a milk bucket: each takes the youngest one out |
| `HOST_DIED` | the host died and nobody near could take it (or it does not leap) |
| `LEFT` | `remove()`, its owner has left the game or is gone, or its host was taken out of the world |

- **One of each kind** and owner in a heart. Two owners do not take room from each other.
- **A leap** goes into the nearest enemy of its owner that can take it. It is still the same one: `onEnd` does not run, `one.host()` is the new host, it is living at once, has what was left of its time (10 seconds at least) and ripens again.
- **A wake is final.** Whoever dies of it passes that one on to nobody; their others may leap.
- It rests while its owner is dead and goes on when they are back. Its host may change world or be unloaded meanwhile. Creative players and spectators cannot be hosts.
- An error in one of your actions is written to the log and does not stop the others. Kept in memory only.

Used by the Everlasting Pathway's living Secrets (`EverlastingSecrets`), which a song or a Word of the same gate wakes.

### Guilt

An accusation one entity (the accuser, usually a player) lays on another, in stacks: the Chaos Mist marks whatever
hits its holder. Each accuser has their own count on the same mob. Every mark makes that accuser's stacks fresh; without
a new one, one stack wears off every `ChaosMistTuning.GUILT_DROP_SECONDS` (20 s). The top is `GUILT_MAX_STACKS` (3).

```java
int now = Guilt.mark(attacker, player);            // one more stack toward 'player' (3 at most); 0 if it cannot be marked
Guilt.mark(attacker, player, 2);                   // two at once (negative takes some off)
int s = Guilt.stacks(target, player);              // toward this accuser (0 = innocent)
int any = Guilt.stacks(target);                    // the highest any accuser holds
Guilt.isGuilty(target, player);  Guilt.spend(target, player, 1);  Guilt.clear(target, player);  Guilt.clear(target);
List<LivingEntity> g = Guilt.guiltyAround(player, sl, player.position(), 12);   // most guilty first, then nearest
LivingEntity worst = Guilt.mostGuilty(g, player, player);                       // ties: nearest to the last argument
UUID chief = Guilt.chiefAccuser(target);           // who it is most guilty toward; chiefAccuserPlayer(target) online
Guilt.ticksToNextDrop(target, player);  Guilt.ticksLeft(target, player);        // for a ledger or a HUD
Guilt.age(target, ticks);                          // as if time had passed (time powers, tests)
Guilt.onChange((target, accuser, before, after) -> ...);   // every gain or loss by the calls above (not wearing off)
```

- Saved with the entity (its persistent data). Nothing ticks: the time of the last mark is written down.
- The Chaos Mist reads it for the bonus damage on the guilty, a guilty Beyonder's backfire, Shifting Blame, free
  brokering of two guilty mobs, the Ledger and the mark over heads (`chaos_mist/Accusation`, `GuiltBackfire`,
  `ShiftingBlame`).

### Disordered

A mark that an entity's mind or power is in disorder for a while. The mark does nothing by itself: the power that lays
it decides what disorder means, and any other power can ask. The Mist Sphere's Disorder aura (`chaos_mist/DisorderAura`) lays it (kinds "turned",
"falter", "stumble"); its Scrambled Powers scramble a disordered Beyonder twice as easily and its Chaotic Collapse
bursts one that dies.

```java
Disordered.apply(target, by, 80, "turned");        // 4 s, sown by 'by' (may be null), of a kind; true if laid
Disordered.isDisordered(e);  Disordered.ticksLeft(e);  Disordered.kind(e);   // "" when none
UUID who = Disordered.sower(e);  Disordered.sownBy(e, player);
Disordered.clear(e);
Disordered.onApply((target, by, ticks, kind) -> ...);   // every disorder laid (looks, other powers); offApply for tests
Disordered.addImmunity(e -> ...);                        // a mind no chaos reaches
```

- Laying it again keeps the longer time and takes the newest kind and sower. Saved with the entity. Nothing ticks.
- A disordered mind counts +1 toward `combat/Disorder` (the Justiciar's Sword of Judgment, Disorder Sense), added by the Mist Sphere's wiring.

### Weighing a power by the Sequence gap (the Mist Sphere's MistOdds)

The Mist Sphere's round 2 powers go through one small class, `chaos_mist/MistOdds`, so every chance and time is
weighed by the Sequence gap (`SequenceGap`) the same way, and tests fix the gap, the holder and the dice in one place.
Copy the pattern for a power of your own that should be stronger on lower Sequences and weaker on higher ones:

```java
double c = MistOdds.chance(.2, player, target);   // 20% x SequenceGap.scale(gap) x the item's power, capped
int t = MistOdds.ticks(4, player, target);        // 4 s x the scale, held between a floor and a ceiling; 0 if it resists
boolean no = MistOdds.resists(player, target);    // the scale is 0: it never touches them
if (MistOdds.roll(c)) ...                         // MistOdds.Hooks.roll / gap / scale / holds / power are test seams
```

### ItemWorth

What one item is worth to someone who takes payment: the Chaos Mist's Under the Table prices every offer with it. Its
parts add up, never below 0: rarity (common 0.5, uncommon 3, rare 10, epic 25), money (`Valuables`, 6 per coin: an
emerald 6, a diamond 18), Beyonder ingredients worth most (a characteristic 10 x (10 - Sequence)^2: Sequence 9 is 10,
Sequence 0 is 1000; a vial of mob blood 15), enchantments on the item or in a book (4 per level, a curse takes 4 off),
food (0.5 per nutrition), durability left (1 per 100), and a short `PRIZED` list (a nether star 120, an elytra 100, a
totem 60 ...). Sealed artifacts are never tradeable. The numbers are in `ChaosMistTuning` (part 2).

```java
double one = ItemWorth.perItem(stack);           double all = ItemWorth.worth(stack);
int n = ItemWorth.countFor(stack, 40);            // items of the stack that make 40 (1 at least, the stack at most)
ItemWorth.tradeable(stack);                       // false: empty, or a sealed artifact
ItemWorth.addRule(s -> s.is(MY_RELIC) ? 50 : 0);  // worth of your own on top
```

### Contracts

A deal with a mob, paid in items, for a term: the Chaos Mist's Under the Table (`chaos_mist/Contracts`). Kept on both
sides: the player's list in their kept data (outlives death), and on the mob (its party, kind and term), so a truce
holds through a reload.

```java
Contracts.Offer o = Contracts.offer(player, mob, stack);        // decides, takes what it wants, binds the mob
Contracts.offer(player, mob, stack, new Contracts.Rolls(accept, swindle, swindleKind));   // chosen rolls (tests)
Contracts.Terms t = Contracts.decide(perItem, count, price, boss, canFight, hireRoom, rolls);   // pure
double price = Contracts.price(mob, player);                    // health, hostility, anger, Sequence, boss, refusals, trust
Contracts.isBound(player, mob);  Contracts.with(player, mob);  Contracts.partyOf(mob);  Contracts.kindOf(mob);
Contracts.spares(mob, who);                                     // a truce or bribe: it may not target or hurt them
Contracts.open(player);  Contracts.history(player);  Contracts.hired(player);
Contracts.cancel(player, id);                                   // a fair end (the Ledger): no breach, no Gray
Contracts.breach(player, mob);                                  // what a hit on a bound mob does (ContractEvents calls it)
Contracts.onMade / onKept / onBroken / onEnded((player, contract) -> ...);  Contracts.onSwindled((player, mob, all) -> ...);
```

- Kinds: `TRUCE` (it will not target or hurt you), `HIRE` (a `Marionette` in the `chaos_mist_hire` group, its own cap of
  3), `BRIBE` (it walks away, `Fear`, then leaves you alone). What was paid against the price picks the kind and the
  term; paying a mob you have a deal with renews it. `Contract.surplus()` is what a Favour is made of (part 7).
- A breach (a hit, by anything of yours that names you as the attacker) closes it as BROKEN and punishes the player
  (`ContractBreach`, damage type `chaos_mist_breach`, through armour). A hired mob that dies in your service counts as
  kept; any other death of the mob makes the deal VOID.

### Forgotten

A mob forgets ONE entity for a while: it drops it as its target at once and cannot pick it again until the time is up. Everyone else it may still hunt. Unlike `Unnoticed` (every mind slides off the hidden one) and `Unreadable` (nobody far away can pick it out), this is one mob and one target. The Justiciar's Halt and Maintain Secrecy.

```java
for (Mob hunter : Forgotten.huntersOf(sl, player, 32)) Forgotten.apply(hunter, player, 100);   // 5 s: they lose you
Forgotten.isForgotten(mob, player)   Forgotten.ticksLeft(mob, player)   Forgotten.remember(mob, player)
```

Applying again keeps the longer time. Not saved.

### Chosen

ONE target a player has picked under a name, for a while: "the enemy I looked at", kept for later. A player has at most one under each name; choosing another lets the first go. The Justiciar's Convict (Punishment), the one memorized by Recognition, the Contract's signer and the one weighed by Balance.

```java
Chosen.choose(player, "my_pathway_quarry", target, 600);       // 30 s; an old quarry is let go
LivingEntity quarry = Chosen.of(player, "my_pathway_quarry");    // null: none, dead, or in another world
Chosen.is(target, player, name)   Chosen.ticksLeft(player, name)   Chosen.release(player, name)   Chosen.choosers(target, name)
Chosen.addListener("my_pathway_quarry", (chooser, target) -> MyFx.quarryEnd(...));   // once, in a static block
```

The listener runs whenever a choice ends: its time is up, the target died (then `target` is null), another was chosen, it was released, the chooser died or logged out. Clean up looks and modifiers there, in one place. `Marks` counts how much an entity carries; `Chosen` remembers which entity one player meant. Not saved.

### KeySeal

ONE ability key of a player is dead for a while; the others still work (`Silence` and `AbilityLock` shut every key). The Justiciar's Deprivation strips the power used last.

```java
List<Integer> keys = KeySeal.lastUsed(target, 3);   // up to three different keys it pressed lately, the latest first
for (int key : keys) KeySeal.seal(target, key, 600);
KeySeal.lastUsed(target)   KeySeal.isSealed(player, 3)   KeySeal.ticksLeft(player, 3)   KeySeal.unseal(player, 3)   KeySeal.unsealAll(player)
```

The ability keys ask `Decree.blocksKey(player, key)` first (a Decree that prohibits abilities), then `KeySeal.blocksKey(player, key)`, and then call `KeySeal.pressed(player, key)` (`network/SKeyPressAbility...Used`), so every press is remembered and a sealed key is refused with a message. Only players have keys: for a mob's special attacks use `AbilityLock`. Saved with the player.

### Blind

Blindness that works on mobs too.

```java
Blind.apply(target, 80);           // 4 seconds
Blind.apply(target, 80, 5.0);      // ...and a mob still sees what is within 5 blocks
```

A player's screen goes dark (the normal effect). A mob does not care about that effect, so it also loses what it was hunting, and until it can see again it only goes after what is right next to it (`Blind.MOB_SEES`, 3 blocks). `Blind.isBlind(entity)`, `ticksLeft(entity)`, `remove(target)`. Saved with the entity.

### Vulnerable

An entity takes more damage from everything for a while: a curse, broken armor, a mark of weakness.

```java
Vulnerable.add(target, 0.10f, 0.60f, 200);     // 10% more, on top of what is there, 60% at most. Lasts 10 seconds from now
Vulnerable.add(target, 0.25f, 0.25f, 100);     // a fixed 25% that does not stack: the same number twice
```

`Vulnerable.extra(entity)` (0.3 = it takes 30% more right now), `ticksLeft(entity)`, `remove(target)`. The damage is raised before armor is counted. Saved with the entity.

An `add` never lowers or shortens what is already on the target, so two abilities can use it on the same enemy: a fixed 20% from one does not undo a stacked 60% from another.

### Taunt

A mob is made to go after one entity you choose, and nothing else, for a while: a provocation, a decoy, or mobs set on each other.

```java
Taunt.apply(mob, player, 200);                 // 10 seconds: it comes for the caster
Taunt.apply(mob, otherMob, 200);               // it goes after another mob instead
Taunt.brawl(mobs, 200, player.getRandom());    // each mob in the list goes after a random other one of them
```

`Taunt.isTaunted(entity)`, `targetOf(entity)` (who it must go after, or `null`), `ticksLeft(entity)`, `remove(mob)`.

- `Taunt.addDurationScale(who -> .5)`, once in a static block: how much of a taunt is left on this one.
- `Taunt.addImmunity(who -> ...)`, once in a static block: whoever cannot be made to go after somebody.
- **Only mobs.** A player has no AI to steer, so `apply` returns `false` for one (and for marionettes, and when the target is itself, dead or concealed). Pair it with something that works on players too when that matters: Provocation adds `Vulnerable` to whatever it hits.
- While it lasts the mob turns down every other target, and it is pointed at its target again every `Taunt.REAIM_EVERY` ticks, also mobs that keep their target in a brain (piglins).
- It ends early when the target dies, leaves the dimension or gets further away than `Taunt.GIVE_UP_DISTANCE` (48), or becomes a creative player.
- `Blind` and `Concealment` win while they last: a blind mob is left alone until it sees again, and nothing is made to go after someone hidden.
- Monsters and neutral mobs (wolves, golems) know how to fight what they target. A cow that is taunted only looks at it; to make anything walk over and hit, see how `Marionette.think` does it.
- `brawl` needs two mobs that can be taunted and returns how many it set; a new taunt replaces the old one. Saved with the entity.

### Feud

Two mobs fight each other, and only each other, for a while, and you hear how it ended: a brokered conflict, a sown
discord, a duel you arranged. Built on `Taunt` (each is taunted at the other), with what such a power needs on top.

```java
Feud feud = Feud.start(zombie, skeleton, 400, 32, (f, how, winner) -> pay(how, winner));   // 20 s; ends if 32+ apart
Feud.of(mob)              // the feud it is in, or null
feud.opponent(mob)        // who it fights      feud.ticksLeft()   feud.length()   feud.over()
feud.mobA() / mobB()      // the two, if loaded and alive
feud.end(Feud.End.CANCELLED)
Feud.active()             // every running feud
```

- **Any two mobs.** A cow, a villager or a pig cannot fight by itself, so it is walked over and made to hit
  (`Feud.STRIKE_DAMAGE`, 2, every `Feud.STRIKE_EVERY`, 20 ticks), as a marionette is. Monsters and neutral mobs fight
  their target on their own.
- **How it ends** (`Feud.End`, told once to the listener, on the server thread, after the taunts are off): `TIME`,
  `DIED` (`winner` is the one still alive; a death a ward cancels does not count), `APART` (further than the given
  distance, or different worlds), `GONE` (removed, unloaded, made a marionette, or taunted at someone else by other
  code), `CANCELLED` (`end()`).
- **Clean ends.** Only the feud's own taunts come off (a newer one stays), each stops targeting the other, a neutral
  mob forgets its anger and both stop walking.
- A mob is in one feud at a time; `start` returns null for the same mob twice, a dead, concealed or marionette mob,
  or one already feuding. Not saved: after a restart the taunts run out on their own and nobody is told.

Used by the Chaos Mist's brokered conflicts (`chaos_mist/BrokeredConflicts`, docs/CHAOS_MIST_BROKERING.md).

### Burial

An entity is pulled down into the ground, held there and put back where it stood.

```java
if (Burial.bury(target, 20, 40)) { ... }       // under in 1 second, stays for 2. false if it cannot be buried
```

- While it is under it can do nothing (it is rooted for that time) and the ground chokes it the way it chokes anything buried: the game's own damage, about 2 a second.
- When something visible drags it down, give that thing's depth and the two go down together: arms that sink 3.4 blocks with `Ease.IN` in 20 ticks are `Burial.bury(target, 20, 40, 3.4)`. The entity stops going down once all of it is under.
- Not buried: what is buried already, anything taller than `Burial.MAX_HEIGHT` (4) or wider than `MAX_WIDTH` (3), creative players and spectators. `Burial.canBury(target)` tells you beforehand.
- Only part of the way: `Burial.buryTo(target, 8, 100, target.getBbHeight() * 0.5, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT)` buries it to the waist. It still breathes, and is held only by what you name (`ChaosMistPathwayPunishments`, "The grave takes it").
- `Burial.isBuried(entity)`, `ticksLeft(entity)`, `release(target)`.
- Saved with the entity: one that is under when the world closes still comes back up when it opens again.
- Whatever dies while it is under is put back on the surface first, so its loot and experience are not left in the ground.

### DragUnder

The whole scene around a `Burial`: arms of the dead (`FerryManFx.UNDERWORLD_ARM`) burst out of the ground round someone, close on them and sink with them; they are crushed down there; whoever lives through it is flung back out of the ground.

```java
static final DragUnder CLAIM = DragUnder.of(30f)   // 30 damage while under, in 3 crushes (.crushes(n))
        .sink(14).hold(36)                         // goes down in 0.7 s, stays down 1.8 s
        .throwsUp(1.05)                            // flung out at this speed if it lives
        .arms(4)
        .escalates("my_claims");                   // optional: the n-th drag of the same target deals n x damage

if (CLAIM.drag(player, enemy)) { ... }             // false: already being dragged or buried, or dead
DragUnder.isDragging(enemy)                        // from the arms rising until it is back up
CLAIM.totalTicks()                                 // DragUnder.SEIZE + sink + hold
DragUnder.timesDragged(enemy, "my_claims")         // how often that tally has dragged it (saved on the target)
CLAIM.damageFor(enemy)                             // what its next drag would deal: 30, then 60, 90, 120...
```

The damage is the owner's (`Spells.strikeThrough`: they get the kill, Domes and Substitutes do not stop it). Something too big to bury is seized and crushed where it stands, and not thrown. Each tally keeps its own count, so two abilities escalating under different names do not feed each other. The Vestments of Death drag whatever carries more than 6 of their marks, escalating under `death_armor_claims`.

### MaxHealthDrain

Max health taken away bit by bit and given back the same way. Each id is its own drain (one attribute modifier), so several add up and each recovers on its own.

```java
Identifier id = InevitabilityArmor.id("my_curse");
MaxHealthDrain.drain(player, id, 1);        // one more point gone; returns how much is gone in all
MaxHealthDrain.recover(player, id, 1);      // one back; returns how much is still gone
MaxHealthDrain.drained(player, id)
MaxHealthDrain.clear(player, id);
if (MaxHealthDrain.wouldEmpty(player, 1)) { ... }   // one more would leave less than half a heart: your move
```

Current health is cut to the new maximum at once. Saved with the entity (it survives logging out); a player who dies comes back whole. It never kills by itself: it stops at `MaxHealthDrain.FLOOR` (half a heart), and what happens then is yours.

One that not even death gives back, for a player, with a floor of your own that holds whatever else lowers their maximum:

```java
MaxHealthDrain.last(player, id, 2, 10);     // 2 more points gone, 10 always left; returns how much it took now
MaxHealthDrain.lasting(player, id)          // how much is owed in all
MaxHealthDrain.clear(player, id);           // the only way back
```

It is kept in the player's own data and put on their new body after a death. Do not mix it with `drain` and `recover` under one id. Used by The Last Hourglass (Lost for good). Tests: `last_hourglass_lasting_drain`.

### KillToll

Something that must be fed a kill every so often or it punishes whoever carries it: cursed armor, a thirsting blade, a pact.

```java
static final KillToll THIRST = KillToll.of("my_class_thirst", 6000)      // a kill every 5 minutes
        .warnAt(1200, 600, 200)                                        // warn with 60, 30 and 10 s left
        .hud("Thirst", 0xC03030)                                       // a clock beside the hotbar while it binds them
        .onWarning((bearer, ticksLeft) -> ...)
        .onFed(bearer -> ...)
        .onExpired(bearer -> ...);                                     // the punishment

THIRST.tick(player);     // every server tick while it binds them: the clock runs
THIRST.tick(player, 2);  // ...twice as fast (more of a cursed set worn); warnings and the HUD clock stay in real time
THIRST.pause(player);    // it no longer binds them (taken off): the clock leaves the screen
THIRST.ticksLeft(player), THIRST.ticksLeft(player, rate), THIRST.binds(player), THIRST.feed(player), THIRST.forget(player)
```

Any living thing the bearer kills while bound feeds it, however it died (a sword, an ability, a summon striking in their name). The clock only runs while `tick` is called: taking the thing off pauses it where it was, so it cannot be reset that way. After it expires it starts again full. Dying clears it. Saved with the entity.

### Flight

A player can fly for a while the way a creative player does.

```java
Flight.grant(player, 400);                                 // 20 seconds. They are lifted off the ground at once
FerryManFx.wings(sl, player, 400, "my_pathway_wings");    // something to show for it (any model works)
```

`Flight.has(player)`, `ticksLeft(player)`, `end(player)`. However it ends, the fall after it does no damage. Creative players and spectators keep their own flying; for them only the time is counted. Saved with the player, so a flight goes on after logging out and in. Models are not: show the wings again when they log in or change dimension (`wingsAgain` in `Ferry_Man.java`).

### Glide

A player is carried along where they look for a while, fast, sinking a little, with no fall damage after.

```java
Glide.start(player, 50, 0.95, 0.08);                   // 50 ticks, 0.95 blocks a tick, sinking 0.08 a tick
Glide.start(player, 50, 0.95, 0.08, 2.5, (glider, passed) -> {
    // at the end: every enemy that came within 2.5 blocks on the way (still alive), the first one passed first
});
MoonFx.wings(sl, player, 50, "my_pathway_wings"); // something to show for it
```

`Glide.isGliding(entity)`, `ticksLeft(entity)`, `end(player)` (lands them now; the callback still runs). Looking down dives faster (at most `Glide.MAX_DIVE`), looking up climbs. The landing after it is safe for `Glide.LANDING_GUARD_TICKS`. Not saved: dying or logging out drops the glide without its callback. Used by Wings of Darkness (`wings`, `wingsBurst` in `Moon.java`).

### WallWalk

A player passes through solid blocks the way a spectator does, without becoming one: the hotbar, items and abilities keep working, and there is no spectator menu.

```java
WallWalk.start(player, "my_pathway_walk");    // until stopped: pair it with what grants it (a Form, a Phase)
WallWalk.stop(player, "my_pathway_walk");     // ends it only if this source started it (stop(player) ends any)
```

`WallWalk.isOn(player)`, `source(player)`. Walls only give way while the player flies or is already inside blocks, so on the ground in the open they walk as usual and never sink through the floor. Inside blocks they always fly (flight is lent while they are inside if they have none of their own) and nothing smothers them; they cannot leave the bottom of the world or cross the world border. When it ends inside blocks they are put out at the nearest spot where they fit (`OUT_SEARCH` blocks, else on top of the ground above) and the fall after is safe (`FALL_GUARD_TICKS`). It ends on death, logout and a change of dimension, and is not saved. `client/ClientWallWalk` and `network/CWallWalkPacket` are the part that runs on the player's own client; you should not need to touch them. Used by the Sublunary Eye Pathway's Phase in the complete Shadow Form (`updateWallWalk` in `SublunaryEyeDimension.java`).

### Swarm

For a while someone is many small bodies. A blow kills some of them instead of hurting them: one for every `perBody` damage, at least one. While one is left they cannot be hurt; the blow that kills the last one lands with what is left of it.

```java
Swarm.start(player, 120, 12, 4f, new Swarm.Hooks() {     // 6 seconds, 12 bodies, one dies per 4 damage
    @Override public void bodyLost(LivingEntity who, ServerLevel sl, Vec3 at, int left) { /* a bat bursts at 'at' */ }
    @Override public void over(LivingEntity who, ServerLevel sl, Swarm.End why) { /* TIME, BROKEN or ENDED */ }
});
```

`Swarm.isActive(entity)`, `bodiesLeft(entity)`, `ticksLeft(entity)`, `end(entity)` (its `over` runs with `End.ENDED`). Both hooks are optional. It is only the counting: flying, invisibility and the look are yours to add. The void and `/kill` go through. Works on mobs too. Not saved: dying or logging out drops it without `over`. Used by Bat Swarm Transformation (`batSwarm`, `reform` in `Moon.java`).

### Parasite

A player leaves their own body and lives inside another living thing, a mob or a player. The host carries them and keeps acting on its own, unless they steer it (a mob only, see "Steering the host" below). Error's Parasite (`errorPathwayAbility3`) uses it.

```java
Parasite.enter(serverPlayer, host, 2400, HOOKS);     // two minutes at most (0 = no limit). False if refused
Parasite.leave(player, Parasite.End.LEFT);           // back out, standing behind the host
```

`Parasite.isInside(player)`, `hostOf(player)`, `ticksInside(player)`, `isHost(entity)`, `parasiteIn(entity)`, `canEnter(player, host)`.

`Parasite` only moves the player in, carries them and puts them back out. **What the parasite does to its host is the `Hooks` you pass to `enter`.** Every method is optional:

```java
private static final Parasite.Hooks HOOKS = new Parasite.Hooks() {
    @Override public void entered(ServerPlayer parasite, LivingEntity host, ServerLevel sl) { ... }              // once
    @Override public void tick(ServerPlayer parasite, LivingEntity host, ServerLevel sl, int ticksInside) { ... } // every tick
    @Override public void left(ServerPlayer parasite, LivingEntity host, ServerLevel sl, Parasite.End why) { ... } // once
    @Override public boolean allowsKey(int key) { return key == 3; }   // ability keys that work from inside
    @Override public ParasiteControl.Settings control(LivingEntity host) { return STEERING; }   // null = it only rides along
    @Override public void struck(ServerPlayer parasite, LivingEntity host, LivingEntity target, ServerLevel sl) { ... } // after a steered strike
};
```

- While inside, the parasite has no body: nobody sees it, nothing hurts it (except the void and `/kill`), nothing bumps into it, mobs forget it, and `Spells.isEnemy` passes over it. It sees through the host's eyes.
- `Parasite.moveOn(host, other)` sends whoever is inside into somebody else.
- The ability keys do nothing from inside (`Parasite.blocksKey(player, key)`, asked by every key next to `StolenAbilities.blocksKey`), except the ones `allowsKey` names.
- It ends by `leave(...)`, when the time is up, when the host dies or is gone, or when the parasite dies or logs out. `left(...)` is told which (`Parasite.End`: `LEFT`, `TIME_UP`, `OUT_OF_POWER`, `HOST_DIED`, `HOST_GONE`, `PARASITE_GONE`). The parasite already has its body back then, so `left` can hurt it. `host` is null there if it is no longer in the world.
- `tick` may call `Parasite.leave(parasite, Parasite.End.OUT_OF_POWER)` itself (an upkeep that could not be paid).
- One host carries one parasite. A parasite cannot be a host.
- How it is done: the parasite is in spectator mode with its view on the host. Holding sneak takes the view off the host for as long as it is held; that is the game's doing. The game mode from before is kept in the player's saved data and given back however it ends, also at the next login if the server stopped without warning. Who is in whom is not saved: a restart ends every parasitism.
- Settings: `Parasite.OUT_DISTANCE` (how far behind the host they come out), `Parasite.LANDING_TICKS` (no fall damage for that long afterwards).

#### Steering the host

If the `Hooks` give `Settings` from `control(host)` and the host is a `Mob`, the parasite steers it (`status/ParasiteControl`; the client side is `client/ClientParasiteControl`, the packets `SParasiteControlPacket` and `CParasiteControlPacket`). A player host is never steered; it only carries its parasite.

```java
private static final ParasiteControl.Settings STEERING = new ParasiteControl.Settings(
        40,      // idleTicks: this long without input and the host acts on its own again
        1.0,     // walkSpeed (1 = its normal walking speed)
        1.4,     // sprintSpeed
        3.0,     // reach of a hit, blocks from its eyes
        20,      // strikeRest: ticks between two hits
        2f,      // bareDamage: a hit of a host with no attack of its own (a cow)
        24,      // shotRange of a host that shoots (skeleton, pillager, witch, snow golem)
        30,      // shotRest
        24);     // huntRange of right click
```

| The parasite | The host |
| --- | --- |
| walk keys | walks that way, relative to where the parasite looks. In the air or in water (a bee, a fish, a mob that swims) it goes along the look, up and down too |
| jump | jumps; in the air or in water it rises |
| sprint | walks at `sprintSpeed` |
| mouse | looks there. The parasite's view turns at once; the host's head follows a moment later |
| left click | strikes what the parasite looks at: a mob that shoots (`RangedAttackMob`) shoots it, any other hits it with its own attack (`doHurtTarget`) if it is within `reach`. A host with no attack of its own deals `bareDamage`. `Hooks.struck` is called after |
| right click | on something: hunts it on its own until it dies or another is picked. On nothing: it stops hunting |

- **Your input wins.** While the parasite presses, turns the mouse or clicks, the host's own walking, looking and jumping are switched off (its goals with the `MOVE`, `LOOK` and `JUMP` flags do not run and its path is dropped). After `idleTicks` with no input they are on again and it acts on its own, still hunting what it was told to. Holding sneak (the view out of the host) also lets it be.
- What it strikes or hunts is picked like `Spells.aimEnemy`, from the host's eyes along the parasite's look, not through walls, and never the parasite's allies or its own marionettes.
- The clicks never reach the game while steering, so a spectator's click does not jump the view into what it hits.

To add to what Error's parasite does, go to "Parasite: what it does" in `ErrorPathway.java`: `parasiteEntered`, `parasiteTick`, `parasiteLeft`, `parasiteStruck` (after a steered strike) and `parasiteRefusal` (who cannot be taken). Each has a `TODO(parasite)` line where new effects go; its numbers are the `PARASITE_` constants at the top of the file.

### Root and Freeze

These were already there and go well with the rest: `Root.apply(target, 80, RootRestriction.EVERYTHING)` holds something in place (see `root/Root.java` for the single restrictions), `Freeze.apply(target, 80)` puts it in ice.

`Root.addHold((entity, restriction) -> ...)`, once in a static block, holds entities as a root would while it says `true`, with no timer and no ring: `Root.has` then answers `true`, so every check of it refuses (the ability keys, teleports, Flaming Jump). `isRooted`, `remove` and `ticksLeft` only know real roots. A `Decree`'s PASSAGE is one.

For independently removable restrictions, use `Root.applyOwned(target, source, ticks, restrictions)`
with a stable source string and a `Set<RootRestriction>`. `Root.removeOwned(target, source)` ends only
that source's lease. Immunities, duration scaling and normal root queries include these leases.
An explicit `Root.remove(target)` clears every timed source; its restriction overload clears those
restriction kinds across sources.

### Legion: an owner's servants

`Legion.join(owner, mob, slots[, kind])` puts a raised, controlled or built mob on its owner's roster. The roster holds a cap (`Legion.cap`, set with `Legion.addCapRule((owner, cap) -> newCap)`); joining when it is full lets go of the servant with the least time left. `members`, `count`, `free`, `isServantOf`, `nearest` and `letGo` answer and change it. `stow(owner, mob)` takes a servant inside its owner (`stowed`, `stowedSlots`), `unleash(owner, sl, feet, slots)` lets them out again through the `Legion.addRestorer` that knows their kind. `Legion.addRebellion` gives a chance a second that a servant turns (`Legion.rebel`, which uses `Marionette.turnOn(mob, ticks)` for `REBEL_TICKS`); `addListener` hears joins, changes and rebellions (a HUD counter, a look). `Legion.fallen(owner, ticks)` lists the servants that died lately (kept `FELL_KEEP` ticks) and `Legion.raiseAgain(owner, sl, fell, ticks)` stands one up again where it fell, at full health. Used by the Death Pathway.

### Pallor: color drained a level at a time

`Pallor.apply(target, level, ticks)` puts at least that level (1 to 5) on; `Pallor.gather(target, by, upTo, ticks)` adds levels slowly without passing `upTo`. Each level slows 10%, makes it deal 8% less (`Enfeebled`) and makes a player's casts cost 10% more. At level 5 it is dead color: held completely for `DEAD_TICKS`, then back to level 2. `level`, `isPale`, `isDeadColor`, `ticksLeft`, `end`, `addImmunity`; `Pallor.addListener` hears it change, go dead color and end (the Death hangs its grey screen on it). Used by the Pale-White Flame, Nation of the Dead, Pale World, Feather Seal and Sovereign of Spirits.

### Gate: a door that takes someone behind it

`Gate.at(ground, radius).opensAfter(t).lasts(t).pulls(speed).takesWithin(blocks).behind(t).toll(share).bossToll(share).keeps(maxHealth).drinksClouds().open(owner, sl)` pulls the owner's enemies in; whoever reaches its middle is taken behind it (`Exile`) for `behind` ticks and comes back with `toll` of its max health gone, or dies there if it is a weak mob (`keeps`, `wouldKeep`). `onPulse`, `onTaken`, `onBack`, `onKept` and `onEnd` hang looks on it. Used by the Door to the Underworld.

### Physique: a Beyonder's body

Attribute changes (size, health, reach, attack speed, footing) that are on while something is true and off when it is not. Safe to call every second or every tick: it only touches the attribute when the value has to change. In `blasphemy_slate/beyonder/`.

```java
private static final Identifier TALL = Physique.id("my_pathway_tall");
private static final Identifier HEARTS = Physique.id("my_pathway_hearts");
boolean mine = SoulCore.getPathway(player).equals(PATHWAY) && Beyonder.hasSequence(player, 6);
Physique.keep(player, Attributes.SCALE, TALL, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, mine);   // 15% taller
Physique.keep(player, Attributes.MAX_HEALTH, HEARTS, 4.0, AttributeModifier.Operation.ADD_VALUE, mine);       // two more hearts
```

`Physique.remove(entity, attribute, id)` and `Physique.has(entity, attribute, id)`. The modifiers are not saved with the player, so call `keep` once a second for everyone (not only those who have it, or it is never taken off): `bodyTick` in `TwilightGiant.java` does this for Weapon Mastery, Giant's Physique, the Guardian's footing and the Grandmaster's Edge.

---

## KeyTaps: one key, a tap and a double tap

Two actions on one key, server side. A single tap waits `KeyTaps.WINDOW` ticks (8) in case a second one comes; a second
press of the same key inside the window runs the double-tap action at once, and the single never runs.

```java
// in the packet handler for the key
KeyTaps.tap(player, "hanged_man", KeyTaps.WINDOW,
        () -> castSelected(player),        // a single tap, 8 ticks later
        () -> nextSlot(player));           // a double tap, now
KeyTaps.tapNow(player, "key", window, single, twice);   // the single runs at once, the double still fires on the second tap
KeyTaps.waiting(player, "key");                          // a first tap is waiting
KeyTaps.cancel(player);                                  // forget it
```

Use `tapNow` when a single tap should never feel late (and a double tap may follow it harmlessly). A third tap starts a
new pair. Different keys never pair up. The pending tap is dropped on logout, death and dimension change. Used by the
Hanged Man (R casts the selected slot, double R picks the next slot).

---

## KeyHold: the Uniqueness key held down

For a power of a Uniqueness that lasts as long as R is held: the server hears when the key is let go. A press casts as
it always did.

```java
KeyHold.isDown(player)                        // R is down now (true already while its press is being cast)
KeyHold.ticksHeld(player)                     // for how long, by the server's clock (0: it is not down)
KeyHold.repeats(player)                       // this press is only the keyboard repeating a key that is held
KeyHold.onRelease((player, ticks) -> ...);    // once, in a static block: told at each release, with how long it was
```

- A key held for half a second sends press after press, and always did. Whatever a second press ends or undoes asks
  `repeats(player)` first, or holding R would switch it on and off again.
- Let go means: the key came up, a screen opened, the window lost the focus, or the camera left the body. A tap within
  one tick is a press and then a release.
- Death, another dimension and logging out forget the hold and tell nobody: what was built on it must end by itself
  then (a `Performance` does).
- The client only says "pressed" and "let go"; the time is counted on the server, and a release of a key that is not
  down is ignored. A client that never lets go holds it for ever, so let nothing grow without end.

The client's half is `pollUniquenessKey` in `handler/ClientForgeHandler`, the packet `SUniquenessKeyPacket`. Used by the
Fate Spindle (Fate Symphony: hold R for 3 seconds). Tests: `fate_spindle_key_hold_*`.

---

## AbilityWheel: many spells on one key

A round menu of spells on one key. Each entry has its own Sequence, spirituality cost and cooldown, all written under its icon; entries above the player's Sequence are greyed out. The last pick is saved on the player, so a sneak press casts it again without the screen.

```java
private static final AbilityWheel SPELLS = AbilityWheel.create("my_pathway_spells", "Spells")
        .entry("fire",  "my_pathway/fire",  "Fireball", 6, 1250, 40,  MyPathway::fireball)
        .entry("storm", "my_pathway/storm", "Storm",    4, 5000, 200, MyPathway::storm)
        .onCast((player, sl, entry) -> addStack(player, sl));          // after every cast that went off

public static void myPathwaySpells(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
    if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return;
    if (!Beyonder.hasSequence(player, 6)) return;                      // the key's own Sequence
    if (player.isShiftKeyDown()) SPELLS.quickCast(player);             // the last pick (none yet: the wheel)
    else SPELLS.open(player);
}

private static AbilityWheel.Result fireball(ServerPlayer player, ServerLevel sl) {
    LivingEntity target = Spells.aimEnemy(player, sl, 24);
    if (target == null) {
        player.sendSystemMessage(Component.literal("No one stands before you."));
        return AbilityWheel.Result.REFUSED;                            // nothing is taken
    }
    Spells.strike(player, target, 20f);
    return AbilityWheel.Result.DONE;                                   // the cost is taken, the cooldown starts
}
```

| Part | What it does |
|---|---|
| `.entry(key, icon, name, sequence, cost, cooldownTicks, cast)` | One spell. `key` names it in the save data: keep it once players have used it. `icon` as for `AbilityMenu` (a PNG under `textures/gui/`, no `.png`) |
| `.free(player -> ...)` | After an entry: while this says true, that entry skips the cost and cooldown checks (the second press of a two-part spell) |
| `.needs(player -> gateIsOpen(player) ? "" : "The Gate of Lead is closed to you.")` | After an entry: what it asks for besides the Sequence and the cost. While it answers with a reason, the entry is dimmed, shows the reason in place of its cost and cannot be cast; trying it says the reason and takes nothing. `""` or `null`: nothing is missing |
| `.onCast((player, sl, entry) -> ...)` | Runs after every cast that returned `DONE` |
| `.castsWhileSilenced(player -> ...)` | While this says true, a pick from the wheel is not stopped by a root with ABILITIES (pair it with `Silence.addCastsThrough` for the key) |
| `.radius(pixels)` | How far from the middle of the screen the icons sit (default 72) |
| `.opens(player -> LIST.open(player))` | After an entry, in a `selectThenFire` wheel: picking it also opens this, usually an `AbilityList` with what the ability can choose from. The key fires the entry as always (the Black Emperor's Exploit, Bestow, Demarcate) |
| `.quickCastCooldown(false)` | A sneak recast (`quickCast`) ignores cooldowns: it works while the pick is cooling down and starts none. The cost is still paid. Picks from the wheel keep their cooldowns |
| `.quickCastCost(2f)` | A sneak recast costs that many times the entry's cost (default 1). With `.quickCastCooldown(false)`: no cooldown, double the price (Moon's two wheels) |
| `.quickCastCostBy(player -> ...)` | The recast price read from the player instead of one fixed number: 3 at Sequence 9, 1 from Sequence 5 (the Duke Of Entropy's wheels, `DukeOfEntropy.recastCost`) |
| `.noCooldownsWhen(player -> ...)` | While this says true for a player, no entry has a cooldown for them, picked from the wheel or recast (the Duke Of Entropy from Sequence 4) |
| `.cooldownBy((player, ticks) -> ...)` | Every entry's cooldown worked out when it starts and shown under its icon; never longer than the entry's own. Hermit's three wheels: 30% shorter while Indoctrination enlightens you (`Hermit.cooldownFor`) |
| `.costBy((player, cost) -> ...)` | After an entry: its cost worked out when it is cast and shown under its icon. `cost` is what it costs otherwise (already times a recast's price). Raise Mausoleum costs 100 more for every mausoleum standing; a Bribe on a Connected enemy costs half |
| `open(player)`, `quickCast(player)`, `cast(player, entry)` | Show it / cast the last pick / cast one entry with every check |
| `lastPick(player)`, `entry(key)`, `entries()`, `unlocked(player)`, `cooldownLeft(player, entry)`, `reset(player)` | Asking about it |
| `resetCooldown(player, key)` | That one entry is ready again now (the Paragon's arm cannon fires again at once: `ParagonWorkshop`) |

What the cast returns:

- `DONE`: it went off. The cost is taken, the cooldown starts, `onCast` runs.
- `FREE`: it went off but costs nothing and starts no cooldown (Trip-web's second end, Web of Fate's recast).
- `REFUSED`: it could not (no target, no room). Nothing is taken; say why in the cast.

The wheel checks the Sequence, what `.needs` asks for, the cooldown and that the spirituality is there **before** the cast and takes it **after**, so a cast only checks what is its own. Cast through `Beyonder.castUnbound` (a stolen ability) there is no screen: the thief's last pick, or a random entry, goes off at once. The last pick and the cooldowns are saved on the player.

It is built on `AbilityMenu` (`menu/`), which any menu can use for the same look: `.ring(radius)` lays its icons round a circle, and `.details(player -> ...)` and `.lockedWhen(player -> ...)` after an option give it a second line and grey it out.

Used for keys 4 and 7 in `Demoness.java` (`SILKS`, `CATASTROPHES`). A new disaster there is one line in `DISASTERS` and a method.

**The other way round** (sneak opens the wheel, a plain press recasts): call `open` on sneak and `quickCast` otherwise. `quickCast` opens the wheel by itself while there is no last pick. The Duke Of Entropy's three wheels do this (`DukeOfEntropyBribes`, `DukeOfEntropyFallen`, `DukeOfEntropySovereign`).

---

### Guests: entries for one player

(In the section `AbilityWheel`, after its table.)

A wheel can show one player more than its own entries: something they stole, ate or were lent.

```java
WHEEL.guests(player -> hasDarkBolt(player) ? List.of(DARK_BOLT) : List.of());

static final AbilityWheel.Entry DARK_BOLT = AbilityWheel.guest("dark_bolt", "my_pathway/dark_bolt", "Dark Bolt", 6, 900,
        "A bolt of the dark strikes the enemy you look at.", "Moonlit Steak", MyPathway::darkBolt);     // text, group, cast
AbilityWheel.guest("copy/fire", otherWheel.entry("fire"), "...", "Copied", cast);                       // another entry's icon, name and price
```

While there is at least one guest, the wheel opens as a list for that player: its own entries first, then the guests, with the group beside their cost. A guest can be selected, is remembered as the last pick, and can be sealed. It is never copied, and it is in no catalog. When it is gone, a press opens the wheel to choose again. For everyone else the wheel stays as it was.

The rule runs on every press, so keep it cheap. A cast that pays for itself answers `FREE`; the price shown is still asked for before the cast. `guestsOf(player)`, `entriesFor(player)` and `entryFor(player, key)` ask about them.

**A place where some abilities are forbidden:** `AbilityWheel.addRefusal((player, entry) -> "why not", or null)`, once. Every wheel asks it before anything is paid.

## Another Pathway's abilities: listing, casting and stealing them

Three small parts. Error's Theft (`errorPathwayAbility2` in `ErrorPathway.java`) uses all three.

### PathwayAbilities: every ability as a list

```java
for (PathwayAbilities.Ability ability : PathwayAbilities.of("Wanderer")) { ... }     // its seven, in key order
PathwayAbilities.Ability dash = PathwayAbilities.of("Wanderer", 2);                  // the one on key 2 (H), or null
dash.cast().run(player, level, sl);                                                      // casts it for this player
```

| An ability has | Meaning |
|---|---|
| `pathway()` | The exact Pathway name |
| `key()` | 1 to 7: the ability keys G H J K L N M |
| `name()` | What players are told it is called |
| `sequence()` | The weakest Sequence that can use it |
| `sneakForm()` | `true` if it does something else when cast while sneaking |
| `stealable()` | `false` if it only works for its own Pathway: it spends that Pathway's stars (Star Burst, Orbital), opens its menu (Decree, Ability 5, Words), or does nothing yet |
| `cast()` | Casts it for a player, whatever their Pathway is |

- `cast()` skips the "is this your Pathway" check and nothing else. The ability still needs its Sequence and its spirituality, and it still tells the player why it refuses.
- Which form comes out depends on whether the player is sneaking at that moment, as with a key press.
- `PathwayAbilities.ALL` is the whole list. The ability keys do not use it; they still call the methods from the `SKeyPressAbility...Used` packets.
- A new ability gets one line in `PathwayAbilities.ALL`, with the Sequence its method checks.

### Beyonder.castUnbound: no Sequence, no cost

```java
boolean wentOff = Beyonder.castUnbound(player, () -> ability.cast().run(player, level, sl));
```

While the part in the brackets runs, `Beyonder.hasSequence` is `true` for that player and nothing is taken from their spirituality. So a Sequence 8 player can cast a Sequence 3 ability once.

- **It tells you whether the ability went off.** Every ability checks first and pays after, so one that tried to pay has been cast, and one that did not has refused (no target, no room). `false` means: nothing happened, do not use it up.
- **Only what runs inside is free.** What the ability does later (`Later.run`, an upkeep each tick, like the Death Pathway's underworld) is paid as usual.
- It is for that one player only. Everyone else is gated and pays as always.
- For this to work, a new ability must check its Sequence with `Beyonder.hasSequence` and pay through `SoulCore` or `Spells.paySpirituality`, as all of them do.
- **A paid version:** `Beyonder.castUnbound(player, 3f, () -> ...)` still opens every Sequence gate, but the cast costs 3 times what the ability itself costs, and is refused with the usual message when the player cannot pay that. While it runs the ability sees a third of the player's spirituality, and every point it takes comes off three times. `0f` is the free cast above. Used by Grazing in `HangedMan.java`.

### StolenAbilities: who holds what

```java
StolenAbilities.Held held = StolenAbilities.hold(thief, ability, false, victim, 1200, 5);   // for a minute, 5 held at most. null if full
StolenAbilities.Held newest = StolenAbilities.newest(thief);                                // what a release casts, or null
StolenAbilities.spend(thief, newest);                                                       // used up: the victim has it back
```

`false` is "its normal form"; `true` holds the sneak form. `victim` is the player it was taken from, or `null` when it was taken from a mob or from nobody.

**What can be taken from someone** is in `Beyonders` (blasphemy_slate/beyonder), for players and Beyonder mobs alike: `Beyonders.takeableFrom(target)` is every stealable ability their Pathway gives them at their Sequence, `Beyonders.randomTakeable(target, random, null)` one of them (or `null`). A mob that is no Beyonder has nothing ([BEYONDER_MOBS.md](BEYONDER_MOBS.md)). Theft and Grazing ask it.

`StolenAbilities.count(thief)`, `isFull(thief, max)`, `holds(thief, held)`, `isTaken(victim, ability)` and `blocksKey(player, key)` work from anywhere.

- **The victim cannot use that key meanwhile.** Each ability key asks `StolenAbilities.blocksKey(player, key)` before anything else; it tells the player and the key press does nothing. They get the ability back when it is spent, when its time is up, or when the holder dies or logs out.
- **How many can be held is given with each `hold`**, like the time: the last number (`0` or less = no limit). The ability that steals decides it; Error's Theft uses `THEFT_MAX_HELD` (5) and refuses a new theft when full. Ask `isFull(thief, max)` with the same number before paying. The same ability of the same player is never held twice at once: check `isTaken` before `hold`.
- **Newest first.** `newest(thief)` is always the one taken last; once it is spent, the one taken before it is next.
- Each held ability has a `slot()` (0, 1, 2...: the lowest one free when it was taken) that stays the same for as long as it is held. Use it to show each in a place and with a tag of its own, as the lights over the thief's head do.
- Both players see a clock by the hotbar (`HudTimer`): the holder with the ability's name, the victim with `Lost: ...`.
- Nothing is saved. A server restart gives everything back.

To release a held ability in the form it was stolen in, whatever the player is doing, set the sneak for the length of the cast, as `castStolen` in `ErrorPathway.java` does:

```java
boolean wasSneaking = player.isShiftKeyDown();
player.setShiftKeyDown(held.sneakForm());
try {
    return Beyonder.castUnbound(player, () -> held.ability().cast().run(player, level, sl));
} finally {
    player.setShiftKeyDown(wasSneaking);
}
```

---

### Devoured: abilities eaten from others

One key form or one wheel entry of any Pathway, or the trick of a creature, by its `AbilityCatalog` id. Saved, and kept through death.

```java
AbilityCatalog.Power power = AbilityCatalog.soulPowers("Sun", 5).getFirst();

Devoured.eat(eater, victim, power, 12000);                       // the whole of it: from a mob for good, from a player for 10 minutes
Devoured.keep(player, power, "characteristic", "Sun", Devoured.FOREVER);   // only the keeping. False: they have it, or it cannot be eaten
Devoured.takeFrom(victim, power, 900, eater);                    // only the taking, for 45 seconds
Devoured.giveBack(victim, power);
Devoured.isGone(victim, power);                                  // can they not use it now
Devoured.leftTo(victim);                                         // everything that could still be taken from it (a Deprivation Bullet picks one)

for (Devoured.Kept kept : Devoured.of(player)) ...               // kept.power(), kept.from(), kept.isBorrowed(), kept.ticksLeft()
Devoured.cast(player, id, 1f, 1f);                               // times its own price, times their own strength (0 = free)
Devoured.forget(player, id);
Devoured.addListener(change -> ...);                             // once: change.kept() true = theirs now, false = gone again
Devoured.addReturnListener(owner -> ...);                        // once: this one has an ability back that was taken from them, for a look or a word
Devoured.standsOn(MY_WHEEL, 6);                                  // once: a wheel that has no key of its Pathway (an artifact's): its abilities stand on key 6
```

| Taken from | What happens |
|---|---|
| A Beyonder mob, `FOREVER` | It never casts that ability again. Saved with the mob |
| A player | They cannot use it until the time is up. They have it back at once when whoever ate it dies, when they advance or change their Pathway, and when the eater forgets it. The eater loses it in the same moment. If one of the two is offline it is settled when they join |
| An ordinary creature | Its trick is gone (`MobTricks`) |

It is cast with the caster's own Sequence (never as less than it asks for) and at the price it always had. What only works inside its own Pathway cannot be eaten (`Devoured.canBeEaten`). An ability with a key of its own is taken from a player together with that key's other form.

**On the wheels of your Pathway**, each on the key that has the same number:

```java
WHEEL_OF_KEY_4.guests(player -> Devoured.guestsFor(player, 4));
```

`Devoured.keyOf(power)` says which key that is; a creature's trick has none and stands on 5. `Devoured.resolve(id)` finds the `Power` of a saved id quickly (`AbilityCatalog.all()` builds the whole catalog each time: never call it for every row or every tick). `Devoured.original(cast)` says what was really cast when somebody used an eaten ability.

Used by the Tail Devourer: Bite after Deprive (`TailDevourerDepriver`), eaten characteristics and the heads that cast them.

### MobTricks: what an ordinary creature can do

The 14 creatures of the Eternal Aeon's `Bestiary`. A creature that is added there needs a line here too, for what it can no longer do.

```java
AbilityCatalog.Power trick = MobTricks.of(mob);       // "Creeper: Self-Detonation"; null: it has none, or it is a Beyonder
MobTricks.take(mob, 900);                             // for 45 seconds; MobTricks.FOREVER: saved with it
MobTricks.giveBack(mob);     MobTricks.isTaken(mob);  MobTricks.left(mob);     // left: its trick, null when it is taken
MobTricks.use(player, trick.id(), 1f, 1f);            // the player does it, at its price
```

| Creature | Without its trick |
|---|---|
| Creeper | does not swell, and cannot be made to burst |
| Enderman | does not teleport |
| Blaze, ghast, witch, breeze | throw nothing |
| Evoker | no fangs |
| Spider | climbs no walls |
| Slime | hardly gets off the ground |
| Phantom | sinks |
| Wither skeleton | its blows do not wither |
| Elder guardian | its beam does nothing |
| Warden | no sonic boom |
| Bat | nothing that shows |

The `Power` is no ability of a Pathway: `Casts.recast` cannot cast it. Use `use(...)`, or `Devoured.cast`, which knows both.

## 6. Several models on one entity: tags

A frozen mob can also carry a mark and a marionette's strings. `ParticleShapes.clearModels(sl, mob)` would wipe all of them. Give each effect its own tag and remove only that one:

```java
ModelFx mark = MARK.tag("my_pathway_mark");
ParticleShapes.clearModels(sl, target, "my_pathway_mark");       // cast again: one mark, not two
ParticleShapes.modelOn(sl, mark, target, new Vec3(0, target.getBbHeight() + 0.4, 0), 0f, 0f, 0f);
```

Tags in use: `freeze`, `marionette`, Error's `worm_of_time_stolen_<slot>` (one light over the thief's head for each stolen ability) and `worm_of_time_emptied` (the mark under a mob that was stolen from), the Fool's `aom_strings`, `aom_transfer`, `aom_projection`, `aom_miracle`, and the Death Pathway's `pale_emperor_hits`, `pale_emperor_wings`, `pale_emperor_crown`, `pale_emperor_curse` (the mark under those on cursed land), `pale_emperor_revive` (the mark of the second life), `pale_emperor_wraith_curse` (the mark under those the wraiths cursed), `pale_emperor_revive_wings` and `pale_emperor_land_<player UUID>` (what the cursed land put on the ground: seal, headstones, arms).

A tag also lets you remove a model that is **not** on an entity before its time is up, for something that must vanish the moment it hits. An `AnimatedShot` does this by itself; this is for when you build something of your own. Give every cast a tag of its own, or one cast would remove the models of another:

```java
String tag = "my_skull_" + UUID.randomUUID();
ParticleShapes.model(sl, SKULL.tag(tag), from, yaw, 0f, 0f);
// later, where it hit:
ParticleShapes.clearModels(sl, where, tag);
```

## Seeker: a model that hunts an enemy

A summoned thing that goes after someone: a raven, a ghost, a wisp, a homing bolt. It flies at its enemy, curves after it when it runs, and hits it on contact. A `Shot` is worked out once and flies straight; a `Seeker` is steered by the server every tick, so its path bends toward wherever its enemy is now.

`Seeker.addLost(entity -> isCutOff(entity))`, once in a static block: no Seeker of anybody follows those (Cut the Ties of the Darkness Pathway).

The one-line version (default speed, turn and life):

```java
Seeker.send(player, sl, GHOST_MODEL, from, target, 10f);     // flies from 'from' at 'target', 10 damage on contact
```

Or describe it once, like a `Shot` (every method returns a new copy):

```java
private static final ModelFx RAVEN_MODEL = ModelFx.of("conqueror/fire_raven").frames(3).smooth()
        .scale(0.8f).pivot(8, 2.5f, 9).glow().unshaded().aura(0xFFFF6A1A, 0.07f, 3);
private static final Seeker RAVEN = Seeker.of(RAVEN_MODEL)   // its FRONT (north in Blockbench) looks where it flies
        .speed(0.9)              // blocks per tick
        .turn(14)                // degrees a tick it can turn toward its enemy
        .life(80)                // ticks before it gives up and bursts
        .width(0.5)              // how close it must come to an enemy's body to hit it
        .flap(6)                 // a model with frames: 0 -> last -> 0 every 6 ticks (wings beating)
        .trail(SpellFx.FIRE_EMBER, 1)
        .burst(SpellFx.FIRE_EMBER, 14);

RAVEN.onHit((target, at) -> Spells.strike(player, target, 10f))
     .launch(player, sl, from, startDirection, target);       // startDirection null = straight at it

RAVEN.onHit(...).launchAt(player, sl, from, enemies, 6, 2);   // a flock of 6, 2 ticks apart, shared out over the enemies
```

| Part | What it does |
|---|---|
| `Seeker.of(model)` | A Seeker that looks like this `ModelFx`. Its front (north) looks the way it flies. A plain model: not `.following(...)` |
| `.pointsWithTop()` | For models that point with their top (up in Blockbench), like a `Shot`: spears, bolts |
| `.speed(blocksPerTick)` | How fast (default 0.8) |
| `.turn(degreesPerTick)` | How sharply it can turn (default 12). Small = wide curves, a quick enemy can dodge it; 180 = turns on the spot |
| `.life(ticks)` | How long it hunts before it bursts (`Ending.EXPIRED`, default 100) |
| `.windup(ticks)` | Hangs in the air, drifting slowly the way it starts, before it goes |
| `.width(blocks)` | How close it must come to a body to hit (default 0.5) |
| `.seek(blocks)` | How far it looks for a new enemy when it has none (default 24); it gives up on one twice that far away |
| `.keepTarget()` | Never takes another enemy: if its own is gone, it bursts (`Ending.LOST`) |
| `.throughWalls()` | Flies through blocks (default: a block stops it, `Ending.WALL`) |
| `.flap(ticks)` | For a model with `.frames(n)`: frame 0 -> last -> 0 every `ticks` ticks, smooth with `.smooth()` |
| `.trail(particle, perTick)` / `.burst(particle, count)` | Particles left behind it / where it ends, whatever the reason |
| `.onHit((target, at) -> ...)` | What happens to the enemy it reaches |
| `.onEnd((at, why) -> ...)` | Runs where it ends: `why` is `HIT`, `WALL`, `LOST`, `EXPIRED` or `GONE` (`GONE` = the caster died or left; `onHit`/`onEnd` do not run then) |
| `.launch(owner, sl, from, startDirection, target)` | Sends one. `target` may be `null`: it flies along `startDirection` and takes the first enemy it finds |
| `.launchAt(owner, sl, from, enemies, count, everyTicks)` | A flock: `count` of them, `everyTicks` apart, fanned out left and right of the look and a little up, each enemy gets its first before any gets a second |

Good to know:

- It hits the **first enemy it touches**, not only its own. Then it is gone.
- Its enemy dies, hides (`Concealment`) or gets too far away: it turns to the **nearest enemy left** that it can see. With none for 12 ticks it bursts.
- It cannot turn on the spot, so an enemy that dodges sideways at the last moment can make it **miss and come round again**. Close to its enemy it turns much harder, so it never circles round one forever.
- **How it is drawn:** the model is played once and then moved every tick with `ParticleShapes.moveModelFacing` (see docs/MODEL_FX.md, "Models the server moves"). The client glides it between those spots like an entity and keeps playing the model's own keys and frames. A model that should do something of its own while it flies (spin, wings) does it in its keys; `.flap(...)` adds the wing beats for you.

---

## FlyTo: a light that flies into someone

Particles only, nothing to hit or stop: a soul pulled into a glove or lantern, a spark drawn back to a wand, essence
leaving a corpse. Unlike a `Seeker` it has no model and does no damage; it just travels over a fixed number of ticks
from a spot to a creature, following the creature if it moves, with an optional arc, and runs something when it
lands (`combat/FlyTo`).

```java
FlyTo.fly(sl, victim.getEyePosition(), player,                    // lands at the player's chest
        ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.SOUL,        // head, trail (or null)
        16, .8,                                                   // ticks, arc height in blocks
        () -> Spells.sound(sl, player.position(), SoundEvents.SOUL_ESCAPE.value(), 1f, 1.2f));

FlyTo.fly(sl, from, player, HangedMan::glovePos, head, trail, 16, .8, null);   // or aim at a spot of your own
```

It stops without landing (and without running the end) if the creature dies, is removed or leaves the level. Used by
The Hanged Man for the soul wisp on a kill (`HangedManCapture`).

## 7. Where each tool is used

Every tool has a worked example in `MiracleInvoker.java`:

| Tool | Look at |
|---|---|
| `Shot` | `throwDagger` (a fan of them: `paperDaggers`), `airCannon` (a shell with a blast) |
| `AnimatedShot` | `deathPathwaySpearSkull` in `Ferry_Man.java` (a spear that pierces, a skull that bursts; both leave a trail with `.onMove`) |
| `Countdown` | `seizeThreads`, `threadWeb` (silent, with a picture) |
| `SpellFx.tether` | `seizeThreads`, `damageTransfer`, `stitchTogether` |
| `DamageLink.redirect` | `damageTransfer` |
| `DamageLink.share` | `stitchTogether` |
| `Substitute` | `readySubstitute` and `figurineEscape` |
| `Marionette` | `takeHold` |
| `Concealment` | `hideInHistory`, `miracleReturn`; kept up for as long as the caster wants in `enterUnderworld` / `underworldTick` (`DeathPathway.java`) |
| `DeathWard` | `miracle` and `miracleReturn` |
| `FallGuard` | `foolPathwayAirCannon` |
| `Spells.pull` | `graftImpact` |
| `Spells.enemiesInSight`, `Marks`, `SpellFx.overHead`, `Blind` | `deathPathwaySpikes`, `spikesHit` in `Ferry_Man.java` |
| `Burial` | `handsTake` in `Ferry_Man.java` |
| `Spells.wave`, `SpellFx.steadyRing` | `screech` in `Ferry_Man.java` |
| `SpellFx.blast` | `skullBursts` in `Ferry_Man.java` |
| `Flight`, `FerryManFx.wings` | `spreadWings`, `wingsTick` in `Ferry_Man.java` |
| `Spells.blinkSpot` | `stepThere` in `Ferry_Man.java` |
| `SpellFx.homing`, `Vulnerable` | `wraithFlies`, `curse` in `Ferry_Man.java` |
| `Zone`, `Spells.keepEffect`, `FerryManFx.crown` (`modelOnHead`) | `cursedLand`, `landCurses` in `Ferry_Man.java` |
| `HudTimer` with `DeathWard` | `secondLife`, `secondLifeShows`, `risesAgain` in `Ferry_Man.java` |
| `SpellFx.circleUnder` | `landCurses` (it grows and reddens with the depth), `secondLifeShows`, `curse` (brighter with every wraith) in `Ferry_Man.java` |
| `SpellFx.tether` from a fixed point to many moving things | `gateDrags` in `Ferry_Man.java` (chains from the gate to those it pulls) |
| `Spells.groundNear` | `landGraves`, `landBeats` in `Ferry_Man.java` |
| `SpellFx.risingRings` | `risesAgain` in `Ferry_Man.java` |
| Model tags | `stringUp`, `summonProjection` |
| `PathwayAbilities`, `Beyonder.castUnbound`, `StolenAbilities` | `steal`, `pickToSteal`, `releaseStolen`, `castStolen` in `ErrorPathway.java` |
| `Trap`, a fuse with `Later.run`, a blast that is weaker at its rim | `setTrap`, `springTrap`, `plantCharge`, `burnFuse`, `fireBlast` in `RedPriestPathway.java` |
| `Taunt` (on the caster, and `brawl`) with `Vulnerable` and `SpellFx.circleUnder` | `provoke`, `repugnantAura`, `provokeShows`, `auraShows` in `RedPriestPathway.java` |
| `Transit.steered` with a `Shot` whose range grows with digestion; `Concealment` with a decoy that blows up | `flameTransformation`, `flameRange`, `misdirection`, `fuseBlast` in `RedPriestPathway.java` |
| `RedPriestPathwayFx` displays timed to the ability (`trapSet` / `trapSnap`, `powderKeg` with sparks at `kegFuse`, `battleCry`, `flameFigure`) | `setTrap`, `springTrap`, `plantCharge`, `provokeShows`, `misdirection` in `RedPriestPathway.java` |
| `Seeker.launchAt` (a flock of fire ravens with flapping wings), a dash with `FallGuard` | `fireRavens`, `ravenStrikes`, `dash`, `dashTrail` in `RedPriestPathway.java` |
| `SpellFx.tether`, `SpellFx.closingRing`, a model that circles over a head (a pivot away from its middle, and `.spin`) | `theftShows`, `flyInto` in `ErrorPathway.java` |
| `Parasite` with `HudTimer`, an upkeep paid once a second | `parasitize`, `parasiteEntered`, `parasiteTick`, `parasiteLeft` in `ErrorPathway.java` |
| `Contagion` (a plague that jumps on, stronger each time) | `plague` in `Demoness.java` |
| `AbilityWheel` (silk and catastrophe selection, with nearby mirror charge feeding the chosen catastrophe) | `SILKS`, `CATASTROPHES`, `castDisaster` in `Demoness.java`; `feedCatastrophe` in `DemonessMechanics.java` |
| `Zone` that holds once then slows (a snare), that gets worse every second until frozen, one whose size grows with every victim | `laySnare`, `iceAge`, `blackDeath` in `Demoness.java` |
| A line between two points that springs on the first enemy through it, tied with two casts | `tripWeb`, `watchTripLine` in `Demoness.java` |
| `Reel` (a grappling line, a pull to the middle), `DamageLink.share` growing as the web catches more | `webSwing`, `tangle`, `drawInFate` in `Demoness.java` |
| A drain that heals the caster, and a mob it would kill rising as a `Marionette` instead | `drain`, `riseAsServant` in `Demoness.java` |
| Things falling near random enemies in a circle (meteors, lightning), a moving tornado that lifts and throws | `fallingSpot`, `doomFalls`, `tornadoTick` in `Demoness.java` |
| `StoredDamage` (a curse that comes due) | `curse` in `Demoness.java` |
| `EmpoweredHit` (a backstab), a teleport behind someone that faces them | `fatalStep`, `spotBehind` in `Demoness.java` |
| `Substitute` with a mirror that rises and shatters at the attacker | `readyMirrorSubstitute`, `mirrorEscape` in `Demoness.java` |
| `Concealment` that the same key ends (out where you aim, or back where you went in) | `enterMirrorWorld`, `exitWhereYouAim`, `returnFromMirror`, `mirrorWorldTick` in `Demoness.java` |
| Things on the ground that charge while enemies stand in front of them, and go off together | `placeShard`, `chargeShards`, `shatterShards` in `Demoness.java` |
| `Glide` with a `Seeker` flock at the end that goes for everyone passed | `wings`, `wingsBurst` in `Moon.java` |
| `Swarm` with `Flight` and invisibility | `batSwarm`, `swarmTick`, `reform` in `Moon.java` |
| `Marionette.spawnSummon` (creatures out of a door, one after another), `Spells.growPlants` in a `Zone` | `doorOfSummoning`, `creation` in `Moon.java` |
| `AbilityWheel.quickCastCooldown(false).quickCastCost(2f)` (sneak recast: no cooldown, double price) | `POTIONS`, `MOON_WHEEL` in `Moon.java` |
| `Concealment` forms that end each other (only one at a time), `DeathWard` armed only inside your own `Zone` | `endForms`, `moonlightForm` in `Moon.java` |
| `Dome` (a dome that keeps out, a sphere that holds in, mended in place), `DamageLink.redirect` from every ally | `protection`, `cage`, `mendDome`, `transference` in `TwilightGiant.java` |
| `Zone` for friend and foe alike (`affects(one -> true)`), `ConjuredArmor` timed or until cast again, `ConjuredWeapon` with an upkeep and a crescent on a full swing | `lightOfDawn`, `dawnTouches`, `dawnArmor`, `drawSword`, `purifyingHit` in `TwilightGiantDawn.java` |
| A hurricane that rolls along a line tick by tick and hits each one once | `releaseHurricane`, `hurricaneReaches` in `TwilightGiantDawn.java` |
| `WeaponCoat` chosen by the target, `Unnoticed`, `GiantForm` with madness, reading an enemy into chat | `alchemy`, `coatFor`, `mindConcealment`, `giantForm`, `giantSecond`, `read` in `TwilightGiantDemonHunting.java` |
| `Concealment` riding along with a host, `Reel` while hidden, `Spells.lightNear` / `lightAimed`, `Spells.strikeThrough`, `Burial`, `StoredDamage` paid back twice, a `Zone` that weakens what enemies deal | `mercuryLiquefaction`, `mercuryStep`, `lightConcealment`, `twilightSword`, `slam`, `passageOfTime`, `divineKingdom`, `kingdomCut` in `TwilightGiantTwilight.java` |
| `Reel` that drags an enemy in and a `Root` that holds it until a fixed moment, `Bleeding`, `Reel` on the caster for a leap, `GiantForm` + `ConjuredWeapon` claws, `Taunt` or `Fear` by what the target is, `Spells.isFullMoonNight` | `chainOne`, `restraint`, `moonstruck`, `pounce`, `claws`, `werewolfForm`, `fullMoonTick` in `Chained.java` |
| `Fallen` (the dead rise, reserved first), `Zone.around` that freezes each one once, `ConjuredArmor.projectileCut`, one `Countdown` for several targets | `raiseTheDead`, `graveChill`, `undyingFlesh`, `deathSentence` in `ChainedZombie.java` |
| `Hurled` things shared out among the enemies in sight, `DamageLink.share` with a listener for its look, a `Root` renewed while the caster stands still, `Dome.sphere` with a `Zone` inside, a seal that is `Slumber` + `Root` + its own "untouchable" mark (not `Concealment`, which would hide the coffin too), two `Zone`s on one spot (foes and friends) | `animateObjects`, `graveShackles`, `thornedMausoleum`, `coffinOfAges`, `thornGarden` in `ChainedChains.java` |
| `Connection` (the one in sight, else the newest anywhere), `Trap` seen by its owner only, `Zone` + `Taunt.brawl` + `Nocturnality.forceNight`, `Contagion` that deepens by stage, a shrinking `GiantForm` whose end is a `Misfortune.befall` on everyone with your curse (`Misfortune.sourceId`), a wheel entry that ends itself for free (`.free(...)`) | `curseByConnection`, `cursedArtifact`, `riteOfSilence`, `baneMist`, `ancientBlight`, `abominationForm` in `ChainedCurses.java` |
| `Spells.reflectionNear` / `reflectionAimed` with `Concealment` on the way, `Parasite` entered a moment after the cast (paid back if it fails) with an upkeep and the key that steps out, `Marionette.control` on wild vexes before summoning the rest | `mirrorStep`, `possession`, `HOOKS`, `ghostHost` in `ChainedWraith.java` |
| `Study` (every hit on what you know is stronger; an eye only the caster sees through a listener), `Scrolls` (four kinds registered at once, read later, written by hand), `Orbit` with `HermitFx.starGuardTick` as its look, a wheel whose every entry's cost goes through one rule (`.costBy(Hermit::costFor)`: a free next cast), `Substitute` + `EmpoweredHit` (slip a blow, the next hit is a strike), `Spells.strikeTrue` for "ignores armor" | `pry`, `spellbolts`, `readScroll`, `inscribe`, `sidestep`, `costFor` / `pay` / `afterCast` in `Hermit.java`; `cage`, `stellarSelf`, `fall`, `starGuard` in `HermitStars.java` |
| `Tellings` (Obscurity), `Slumber` with a stronger waking blow, an armor-free hit on one marked target (as `strikeTrue` does, by hand), `Countdown` with a rebound, `Invulnerable` + a lure to a decoy, `Dispel`, `Study.takeAround`, `Concealment` that ends on any other cast, `AbilityWheel.cooldownBy`, a `Zone` that halves costs and refills a pouch | `beauty`, `achillesHeel`, `prophecyOfRuin` in `HermitRetellings.java`; `informatization`, `erase`, `condenseKnowledge`, `embodiment`, `indoctrination`, `divineKingdom` in `HermitKnowledge.java` |
| `Corrosion` with a listener for its look, `Falter` through a mark's miss share, `Wall` (a gate), `Dome.crossedBy` + `Dome.flip`, `Zone.covers` (a field that swings damage and makes casts free), `Zone.addShelter`, `Exile` (an enemy, an ally, yourself), `Spells.strikeTrue`, `AbilityWheel.free` for a recast that closes | `corrosion`, `blast`, `magnify`, `exploit` in `DukeOfEntropyFallen.java`; `ruin`, `entropy`, `abolition`, `exile`, `decree` in `DukeOfEntropySovereign.java`; `gate`, `aimedShell`, the events in `DukeOfEntropy.java` |
| `Appraisal` with a `WeaknessTable` and a listener for the lens, every hit routed through one helper that names its kind (`hit`), `Exposed`, `History` (a step back with half the lost health), `Cooldowns` on single keys, one cost rule for keys and wheels (`costFor` / `pay` / `afterCast`, with `addCostRule` for later), a `Zone` that helps allies and slows enemies and counts its own beats, `Zone.covers` for a bonus to casts made inside it | `appraise`, `exploitFlaw`, `flawGives`, `recall`, `survey`, `ritualCircle`, `costFor`, `lasting` in `Paragon.java` |
| `Construct` builders with a material table and a decoy (`.shown()` with copied gear and `Taunt`), creative flight with fuel as a jetpack, `Concealment` + `Spells.blinkSpot` as a steam form, a beam through blocks that touches the hidden too (`Spells.isFriend`), `Enfeebled` + `Spells.addCostScale` (Eroded), a wheel entry that is free while what it made lasts (`.free(...)`); `GiantForm` + `ConjuredArmor` that end each other, a held target kept in its cube by hand, `AbilityLock`, `Exile` with a toll on return, a `Zone` that keeps constructs going (`Construct.extend`) and scales costs and cooldowns (`Cooldowns.addScale`) | `livingDoll`, `golem`, `mechanicalBody`, `bodyTick`, `dissociation`, `knowledgeSpirit` in `ParagonAlchemy.java`; `rewritePrinciples`, `colossus`, `mathematicalMaze`, `illusoryBook`, `mechanicalHeaven` in `ParagonCivilization.java` |
| A hitscan volley that carries the target's weakness, a `Zone` used as a turret (it fires on its own beat, a `Shot` each time), `ConjuredArmor` as a ward that bursts when used up, `Spells.aimAlly`, `AbilityWheel.resetCooldown`; a ladder of curses (`Bleeding` + `NoHeal`, `Enfeebled` + `Vulnerable`), `Gravity` in a `Zone`, `Unreadable` put on again by a `Zone`, a shower that is stronger under another of your zones | `clockworkRifle`, `spiritCannon`, `mysticBrooch` in `ParagonWorkshop.java`; `starOfCurses`, `blessingOfStars`, `falseConstellations`, `meteorShower` in `ParagonAstronomy.java` |

## Tricks worth copying

All in `MiracleInvoker.java`, with the method to look at in brackets.

**Write a spell as a function of where it starts and how hard it hits** (`paperDaggers`, `airCannon`, `flameBurst`). Then the player can cast it and so can anything else: the Historical Void projection repeats them from its own hand at half power with one line each (`echo`). One thing to watch: a copy that repeats a *blast* should do it at once. A moment later it would only find what the first blast threw away.

**Cast again to grow** (`juggle`). A counter and a timer in the player's persistent data. Every cast inside the window adds one; the timer is counted down in the class's tick event.

**Jump points** (`conjureFlame`, `flameToJumpTo`, `aimAngle`). A list of spots you made, and "the one nearest to my crosshair, within 15 degrees" picks between them. Works for any "teleport to my mark" ability.

**Something that keeps pulsing** (`burnInFlame`). A method that does one pulse and then asks `Later.run` to call it again, until its ticks are used up.

**Two models, one flight** (`needleFlight`). The needle and its thread are two models that get the same keys from one method, so they move as one. Use it whenever a solid part and a glowing part belong together.

**Strings on a held enemy** (`stringUp`). Three thin models stuck to the target with `modelOn`, two of them rolled a few degrees outward.

**Timing from one set of numbers** (`draggingArm`, `handsTake` in `Ferry_Man.java`). A few constants (`HANDS_OUT`, `HANDS_GRASP`, `HANDS_PULL`, `HANDS_UNDER`) build the model's keys AND say when the damage lands and the burial starts. Change one number and the animation and what happens move together.

**Stay hidden until something happens** (`enterUnderworld`, `underworldTick` in `Ferry_Man.java`). `Concealment.hide` for a short time, topped up every tick for as long as a flag on the player is set. The flag is cleared by casting again, by dealing damage (a `LivingHurtEvent` whose attacker carries the flag) or when the upkeep cannot be paid.

**A zone that gets worse step by step** (`cursedLand`, `landCurses`, `curseDepth` in `Ferry_Man.java`). One small method turns the time someone has stood in the zone into a depth, and everything the zone does is written from that depth. "It just reached this depth" is `depth > curseDepth(ticksOnLand - LAND_BEAT)`: use it for what should happen once (a sound, a hand that grabs). What must happen once per zone for each enemy is remembered in a `Set<UUID>` made at the cast.

**Everything one cast put down, under one name** (`cursedLand`, `landCloses` in `Ferry_Man.java`). The seal, the headstones and the arms of a cursed land all carry the same tag, made from the caster's id, so one `ParticleShapes.clearModels(sl, ground, tag)` takes all of it away when the land ends early or is cast again. What the cast has to remember (who was told, who was grabbed, which mark each one shows) lives in one small `record` that is handed to every method of the spell.

**What is seen and heard, apart from what happens** (`gateShows` / `gateDrags`, `serpentShows`, `chainsBite` in `Ferry_Man.java`). The pull, the damage and the root are in one method; the rings, mist, sparks and sounds that go with them are in another that only shows things. Either can be changed, or switched off by removing one line, without touching the other. Their moments are the same named ticks the models are built from (`GATE_OPENS`, `SERPENT_BREAKS_OUT`, `SERPENT_BITES`...), so moving one number moves the animation and what is seen and heard at it together.

**Small pictures for what is active** (`showStatus`). `ScreenImages.show(...)` with a duration fades by itself; `ScreenImages.hide(player, id)` removes it early when the effect is used up. The pictures are 16x16 PNGs in `textures/gui/attendant_of_mysteries/`.

---

## Recipe: a mark that goes off after 3 seconds

```java
private static void timeBomb(Player player, ServerLevel sl, LivingEntity target) {
    SpellFx.tether(sl, CHAIN, () -> Countdown.isRunning(player) ? SpellFx.handOf(player, sl) : null,
            () -> SpellFx.middleOf(target, sl), 60);

    Countdown.seconds(3)
            .color(0xFF7A2A)
            .onSecond(left -> SpellFx.closingRing(sl, target.position(), 3, 0xD0FF7A2A, 10, 0))
            .keepWhile(() -> target.isAlive() && target.level() == sl)
            .onFinish(() -> {
                Vec3 center = target.getBoundingBox().getCenter();
                for (LivingEntity enemy : Spells.enemiesAround(player, sl, center, 4)) {
                    Spells.strike(player, enemy, 30f);
                    Spells.push(enemy, center, 1.0, 0.4);
                }
                SpellFx.fireBurst(sl, center, 4);
                Spells.sound(sl, center, SoundEvents.GENERIC_EXPLODE.value(), 1f, 1.2f);
            })
            .start(player);
}
```

## Recipe: chain everything in a circle together

```java
private static void chainGang(Player player, ServerLevel sl, Vec3 ground) {
    List<LivingEntity> caught = Spells.enemiesAround(player, sl, ground, 6);
    if (caught.size() < 2) return;

    DamageLink.share(caught, 0.5f, 200, player);
    Vec3 knot = ground.add(0, 1.2, 0);
    for (LivingEntity enemy : caught) {
        // each chain is there for as long as that one is still linked to the others
        SpellFx.tether(sl, CHAIN, () -> knot,
                () -> DamageLink.isShared(enemy) ? SpellFx.middleOf(enemy, sl) : null, 200);
    }
    SpellFx.runeCircle(sl, ground, 6, 0xA0FF4A5A, 200, 1.5f);
}
```

## Recipe: slip away when hit, and leave a blast behind

```java
private static void smokeStep(Player player, ServerLevel sl) {
    Substitute.arm(player, 200, 1, (saved, source, amount, level) -> {
        Vec3 was = saved.position();
        Vec3 away = Spells.freeSpotNear(player, level, was, Spells.flatLook(player).scale(-1), 6);
        if (away != null) {
            saved.teleportTo(away.x, away.y, away.z);
            saved.fallDistance = 0;
        }
        Concealment.hide(saved, 40);                           // gone for 2 seconds
        for (LivingEntity enemy : Spells.enemiesAround(player, level, was.add(0, 1, 0), 3)) {
            Spells.strike(player, enemy, 15f);
        }
        SpellFx.shockRing(level, was, 3, 0xC0C8CCD4, 8, 0);
    });
}
```

---

## Making a status of your own

Copy `status/FallGuard.java`: it is the smallest one (about 70 lines) and has every part.

```java
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Bleeding {

    private static final String TAG = "circle_of_inevitability_bleeding";      // ticks left, saved with the entity

    private Bleeding() {}

    public static void apply(LivingEntity target, int ticks) {
        if (target.level().isClientSide() || ticks <= 0) return;
        target.getPersistentData().putInt(TAG, Math.max(ticks, target.getPersistentData().getIntOr(TAG, 0)));
    }

    public static boolean has(Entity entity) {
        return entity != null && entity.getPersistentData().getIntOr(TAG, 0) > 0;
    }

    public static void remove(LivingEntity target) {
        target.getPersistentData().remove(TAG);
    }

    @SubscribeEvent
    public static void onBleedingLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !entity.getPersistentData().contains(TAG)) return;
        int left = entity.getPersistentData().getIntOr(TAG, 0) - 1;
        if (left <= 0) {
            remove(entity);
            return;
        }
        entity.getPersistentData().putInt(TAG, left);
        if (left % 20 == 0) entity.hurt(entity.damageSources().magic(), 2f);      // once a second
    }
}
```

The `@Mod.EventBusSubscriber` line is all the registering there is. `@SubscribeEvent` is `net.minecraftforge.eventbus.api.listener.SubscribeEvent`.

**Where to keep the status:**

| Keep it in | When | Example |
|---|---|---|
| `entity.getPersistentData()` | It is only numbers and should survive a reload | `FallGuard`, `Concealment`, `Marionette`, `Root`, `Freeze` |
| A `Map<UUID, ...>` in the class | It carries code to run later (a `-> { }` you were given), which cannot be saved, or it ties several entities together for a short time | `Substitute`, `DeathWard`, `Countdown`, `Zone`, `DamageLink`, `Parasite` (plus one saved value: the game mode to give back) |

A map needs cleaning up: remove the entry on `LivingDeathEvent` and on `PlayerEvent.PlayerLoggedOutEvent`.

Reading from the persistent data is `getIntOr(TAG, 0)` (also `getLongOr`, `getFloatOr`, `getDoubleOr`, `getBooleanOr`, `getStringOr`): the second value is what you get when nothing is stored.

**Which event does what:**

| You want to | Event | How |
|---|---|---|
| Count time, do something every tick | `LivingEvent.LivingTickEvent` | |
| Stop a hit before it lands | `LivingAttackEvent` | return `true` (see below) |
| Change how much a hit does, before armor | `LivingHurtEvent` | `event.setAmount(...)`, as `Vulnerable` does |
| See or change what gets through, after armor | `LivingDamageEvent` | `event.getAmount()`, `event.setAmount(...)`, as `DamageLink` does |
| Stop a death | `LivingDeathEvent` | return `true` **and** give health back with `setHealth`, as `DeathWard` does |
| Stop fall damage | `LivingFallEvent` | return `true` |
| Stop a mob from picking a target | `LivingChangeTargetEvent` | return `true`. `getNewTarget()` is who it wanted |
| React to a player's normal attack | `AttackEntityEvent` | `event.getEntity()` is the player |

**Cancelling.** A handler that may stop its event returns `boolean` instead of `void`: `true` stops it, `false` lets it through. There is no `event.setCanceled(true)`. This is the one in `FallGuard`:

```java
@SubscribeEvent
public static boolean onFallGuardLanding(LivingFallEvent event) {
    LivingEntity entity = event.getEntity();
    if (entity.level().isClientSide() || !isProtected(entity)) return false;      // not ours: let it through
    remove(entity);
    return true;                      // cancelled: no damage and no fall sound for this landing
}
```

**Rules for handlers.** The dev runs have strict checks on (`eventbus.api.strictRuntimeChecks` in `build.gradle`), so the game stops at start with an error when one of these is broken:

- Every handler is `static` and has `@SubscribeEvent`. A method that takes an event but has no `@SubscribeEvent` is an error too.
- The class has at least one handler.
- Only an event that can be stopped may have a `boolean` handler. A handler that never stops anything stays `void`.

And one that gives no error: a handler for a parent event is not called for its child events (with a few exceptions, such as `PlayerInteractEvent`), so name the event you mean.

Start every handler with a server check (`if (entity.level().isClientSide()) return;`, or `return false;`), and give handlers names nobody else has (`onBleedingLivingTick`, not `onTick`), as the other statuses do.

If one status must get its say before another, add a priority: `@SubscribeEvent(priority = Priority.HIGH)` (`net.minecraftforge.eventbus.api.listener.Priority`). `Concealment` cancels hits at `HIGH`, so that a hit on someone hidden never uses up their `Substitute`, which listens at `LOW`.

---

## Troubleshooting

| Problem | Fix |
|---|---|
| A shot flies sideways or tail first | Its model's top must be its front. Model it standing up, tip up |
| A shot stops with its middle on the target, or sinks into the wall | Set `.tip(...)`: blocks from the pivot to the tip at the scale you play it |
| A shot thrown from the hand lands beside the crosshair | Fire it along `Spells.aimFrom(player, sl, hand, range)` instead of `player.getLookAngle()` |
| A shot starts inside the wall the player stands next to | Wrap the start in `Spells.clearStart(player, sl, ...)` |
| `onHit` never runs for an enemy that was on the path | It moved more than 2 blocks out of the way before the shot arrived. Make the shot faster |
| `KNIFE.range(12);` changed nothing | Every method returns a new copy. Fire the result |
| An animated shot flies sideways or tail first | Its model's front must be north in Blockbench, and it must fly with `forward(...)`, not `up(...)` |
| An animated shot hits nothing | It only hits while it moves forward. Moving with `up(...)` or `right(...)` alone needs `.anyDirection()` |
| An animated shot vanishes the moment it starts to move | It started inside a block. Wrap the start in `Spells.clearStart(player, sl, ...)` |
| I changed the animation and the hits are late or early | They should not be: they follow the model. Check that the `AnimatedShot` is made from the model you changed |
| My spell hurts my own summons | `Spells.addAllyCheck(...)` |
| Hits in a row only count once | Use `Spells.strike`, not `target.hurt` |
| The countdown never shows numbers | `.silent()` is on, or another countdown replaced it |
| A second countdown killed the first | One per player. Check `Countdown.isRunning(player)` first |
| A tether never appears | One of its ends returned `null` at the very start |
| A dark tether is invisible | Add `.translucent()` to the line |
| A tether cannot be seen from far away | Slash trails are only sent within 32 blocks (models reach 512) |
| The substitute did not react to fire or a fall | By design: attacks, projectiles and explosions only |
| The death ward did not save from the void or `/kill` | By design |
| A wither or poison I keep putting on never hurts | Every `addEffect` starts its clock again, and it only hurts on certain ticks of that clock. Use `Spells.keepEffect` |
| A zone does nothing to my allies / to me | It acts on the owner's enemies. Give it `.affects(...)`; the owner's own part goes in `onPulse` |
| The models of a zone stay when it ends early | Give them a tag of their own and clear it in `.onEnd(...)` |
| A HudTimer still counts though the thing is over | It only shows time. Call `HudTimer.hide(player, name)` where the thing ends early |
| A message I show above the hotbar never appears | The line above the hotbar is rewritten every tick by the spirituality display. Use chat (`sendSystemMessage`), a `HudTimer` or `ScreenImages` |
| My crown or mask is not there in first person | By design: what is worn on the head (`modelOnHead`) is hidden from its wearer in first person. Press F5. For something held in front of the eyes on purpose, give the model `.seenByWearer()` (or use `ParticleShapes.modelInFront`) |
| A Seeker shows up but never moves, or moves in jumps | Its model has `.following(...)` (Seeker removes it), or the game is not sending its moves: each one is a particle packet, so check that particles are not switched off for models. Jumps are lag: the client glides between the spots the server sends |
| A Seeker flies tail first or belly up | Its model's front must be north in Blockbench and its top up. A model that points with its top needs `.pointsWithTop()` |
| A Seeker circles round its enemy | It should not: close to its enemy it turns harder. A very fast one with a tiny `.turn(...)` can still overshoot once; raise the turn |
| A model on someone concealed is gone | By design: what is stuck to a concealed entity is not drawn. Give it `.shownWhileHidden()` when it is what they turned into |
| A steered transit ends at once | They looked at the ground or a wall close by (it hits it), are rooted, or were sneaking with `.letGoOnSneak()` (the first tick does not count) |
| A transit leaves the caster behind | They are rooted with `TELEPORT` (`go` returned `false`), or they died or left on the way |
| A taunted mob ignores the taunt | It is blind, its target is hidden, too far (48 blocks) or in creative, or it is a marionette. Players cannot be taunted at all |
| A marionette stands still | It only attacks what you hit, what hits you or it, or monsters within 16 blocks. Hit something |
| Removing one model from a mob removed the others too | Give each a `.tag(...)` and clear by tag |
| "Not enough spirituality." is in chat, not above the hotbar | The line above the hotbar is rewritten every tick by the spirituality display |
| Something in a `-> { }` of a countdown, zone, substitute or death ward broke | The error is in the game log ("A countdown failed", "A zone failed", ...). The game goes on and that one effect ends |

The code lives in `src/main/java/net/lukario/circleofinevitability/combat/` (`Spells`, `SpellFx`, `Shot`, `AnimatedShot`, `Countdown`, `HudTimer`, `Zone`, `Trap`, `Dome`, `Wall`, `Transit`, `Later`, `Showing`) and `.../status/` (one file per status: `DamageLink`, `Substitute`, `Marionette`, `Concealment`, `DeathWard`, `FallGuard`, `Marks`, `Blind`, `Vulnerable`, `Taunt`, `Burial`, `Flight`, `SupernaturalResistance`, `Decay`, `WeaponCoat`, `Unnoticed`, `GiantForm`, `ConjuredArmor`, `ConjuredWeapon`, `Bleeding`, `Corrosion`, `Cleansing`, `Falter`, `Exile`, `Study`, `Scrolls`, `Dispel`, `Invulnerable`, `Appraisal`, `WeaknessTable`, `Exposed`, `Enfeebled`, `Gravity`, `Unreadable`, `Construct`, `AbilityLock`). `combat/History` remembers where players were, `combat/Cooldowns` keeps single keys' cooldowns, `combat/Residue` where abilities were cast. `combat/Orbit` circles a player with guarding bodies, `combat/Tellings` counts uses. `combat/Fallen` remembers the dead, `combat/Hurled` throws loose things, and `status/Connection` remembers who touched whom. `client/ClientConcealment` and `network/CConcealPacket` are the part of `Concealment` that runs on the players' screens, and `client/HudTimerOverlay` and `network/CHudTimerPacket` are that part of `HudTimer`; you should not need to touch them.


## Study, prediction and borrowed powers

These parts are shared by White Tower and available to any future pathway. None of the APIs below require
editing a White Tower class. Server authority and the caller's pathway/Sequence gates remain the caller's job.

### Catalog and saved libraries

`AbilityCatalog.all()` returns stable `Power` records with ID, name, icon, required Sequence and concrete `Casts.Cast`.
`AbilityCatalog.of(entity)` filters for the entity's pathway/Sequence, including its individual wheel entries.
`AbilityCatalog.id(cast)` yields `key/<pathway>/<key>/<sneak>` or `wheel/<wheel-id>/<entry-key>`.
Those IDs persist; a `Cast`'s caster/location/time does not belong in a save file.

New wheels register with the catalog when created. Give them explicit ownership:

```java
static final AbilityWheel SPELLS = AbilityWheel.create("example_spells", "Spells")
        .pathway("Example")
        .entry("spark", "ability_menus/example/spark", "Spark", 7, 100, 40, Example::spark);
```

Initialize your wheel class during mod setup so it is available to inspectors before its first cast.
Existing wheel classes are bootstrapped centrally by `AbilityCatalogBootstrap`; new code can initialize its own
class and does not need to change that legacy list. The entry's own Sequence, copyability and icon are authoritative.
A wheel-opening key may be `OWN_PATHWAY_ONLY` while its independent entries remain copyable. Mark an entry
`notCopyable()` only when it needs owner-only state or controls an ongoing effect its borrower cannot operate.

```java
static final AbilityStudy LIBRARY = new AbilityStudy("example_library");
LIBRARY.add(player, power.id(), 12.5);       // clamps to 0..100; ignores non-finite additions
boolean complete = LIBRARY.complete(player, power.id());
LIBRARY.toggleFavorite(player, power.id()); // only known records
LIBRARY.select(player, power.id());         // refuses incomplete records
var rows = LIBRARY.rows(player, AbilityCatalog.all().values());
```

`LIBRARY.forget(player, id)` removes study, favorite and selection for one record, including obsolete IDs.
`LIBRARY.forgetAll(player)` removes only this named library and returns the number of studied records removed;
it leaves other soul data/libraries intact. Callers must authorize administrative resets themselves.

The library lives under the player's persistent soul tag and inherits `SoulCore.onPlayerClone` death persistence.
Rows are reusable GUI data, ordered favorite, study descending, strongest Sequence, name. A caller must additionally
check its learning eligibility, required Sequence, target visibility and which catalog IDs it permits. A library
never grants casting authority by itself. Recheck `complete` and Sequence on the server at selection AND use.

Use `Casts.addAnyCasterListener` for real player and mob observations; copy events are suppressed. Standard
`AbilityWheel.cast` tells the hub the exact entry on success. Key handlers use `keyPressed`/`keyDone` and spirituality
payments to tell the hub. Do not record opening a menu as casting its eventual contents.

`Casts.recastPaid(player, cast, multiplier)` replays an exact entry or native key variant without cooldowns and
pays the original price times the multiplier. `Beyonder.atOwnSequence(player, () -> ...)` retains the borrower's
real Sequence upgrade gates; otherwise this shared unbound casting API intentionally bypasses Sequence gates.
`Casts.lastPerformed(entity)` includes successful borrowed casts without broadcasting them for recursive study;
`Casts.last(entity)` remains the observation history of real native casts. Both histories are transient.

### Prediction and inspection

```java
Vec3 point = Prediction.lead(from, target.getEyePosition(), target.getDeltaMovement(), speed);
Vec3 direction = Prediction.aim(caster, target, from, speed);
Prediction.grant(caster, 240);
Dossier.tell(viewer, target, 3);
```

`lead` solves constant-velocity interception, with a bounded nonnegative lead time and direct-aim fallback when
interception is impossible. `aim` leads only during an active grant. ModelFx `Shot.fire` and newly launched entity
projectiles respect active prediction. It is an estimate, not a guarantee against changed velocity or obstacles.
`Dossier.lines(viewer,target,depth)` returns immutable chat components: body/effects (1), defenses (2), then
Beyonder identity, powers (including wheel entries) and recent cast information (3). Keep weakness rules in a
`WeaknessTable` supplied by your pathway.

`Spells.aimLiving(caster, level, range, throughWalls, allowed)` selects the nearest intersected living hitbox.
Unlike `aimEnemy`, its explicit predicate decides how allies/concealment are handled; `throughWalls=true` is an
intentional scrying privilege. Ordinary combat should continue to use the existing enemy/line-of-sight helpers.

### Conditional protection and Madness

```java
Substitute.armWhen(player, 300, 1,
        (source, amount) -> amount > player.getMaxHealth() * .5f,
        (saved, source, amount, level) -> escape(saved, level));
DamageWard.grant(player, "example_ward", 200,
        (source, amount) -> source.getEntity() == null);
Madness.add(caster, target, 2);
Madness.onBreak((source, target) -> endMyFormIfRelevant(target));
EffectDuration.addRule((entity, effect) -> qualifies(entity, effect) ? .75 : 1);
```

A conditional substitute preserves its charges for hits that fail the rule, including snapshot-based protection.
`DamageWard` is transient, named source/amount-based damage immunity, removed on death/logout and expired on access.
Exclude bypass-invulnerability damage in your predicate if the ward should not block it. `Madness` supplies the
0..10 threshold ladder, five-second decay, source attribution, `get`, `clear`, immunity rules and break callbacks;
register a callback once, and filter it to your own effect. Marks are saved with the affected entity; they are not
part of a player's soul/library death persistence. Form-specific models, aftermath and HUD remain the caller's job.
`EffectDuration` composes reduction multipliers and re-applies the shorter finite effect one tick later with a
recursion guard. Rules are registered once, not once per cast. Code that must know at once whether an effect took uses
`EffectDuration.add(entity, effect)`: it lands shortened in the same tick and says true or false. `EffectDuration.scale(entity, effect)`
only asks how much of its time the rules would leave.

### One-shot modifiers and spell loans

```java
NextCast.arm(ally, 1200, 0f, 1.3f); // next successful cast: free, damage x1.3
AbilityGrants.give(recipient, concreteCast, 1200, 3f, .5f);
boolean used = AbilityGrants.use(recipient);
```

All seven key handlers and wheel entry execution already use `NextCast.run(player, supplier)`. It applies an
Echo-carried damage multiplier once across nested execution. `Spells.paySpirituality` applies the cost rule;
`Casts` consumes the modifier only after success. Opening/refusing a menu or power leaves it intact. A free key
payment is still reported as a successful cast even though its spirituality did not decrease. `NextCast.used`
clears it explicitly; death/logout clear it automatically. Custom casting routes must use the same run/payment/
notification pattern. Copied code that pays via unbound casting must multiply its unbound price by `NextCast.cost`.

`CastContext.id(player)` identifies the exact spell currently checking its cost, for mechanics such as taxing a
specific studied spell. Key handlers and wheel casts set this automatically. `CastContext.run` provides a nested
scope for custom routes and restores the caller even on exceptions. It is not an authorization check.

A loan retains the concrete entry/variant, cost multiplier and damage potency. Recipients of any pathway can use
`/castgrant`; no operator permission is needed. Use checks ability roots, locks, decrees and key seals, but intentionally
allows the lent Sequence and skips cooldowns. Insufficient spirituality or a refused original cast preserves the
loan. A successful use consumes it. One loan per recipient; a later loan replaces it. Loans end on expiry, death,
logout and server restart. `has`, `clear` and `use` let another UI expose the same mechanic without inventing a new
storage/casting system. Damage scaling follows Echo's existing support for delayed hits/projectiles; utility,
healing and durations keep the original ability behavior.

## Growths, mutations and owned wards

See [Mother's extension guide](pathways/mother/MOTHER_EXTENSION_GUIDE.md) for renderer-independent
`Growth` clocks, source-owned `Mutation`, `Healing.addScale`, attributed `Corrosion.onBite`,
independently capped marionette groups, ward snapshot cleanup, and dynamic mob costs/cooldowns.
These public helpers can be used without registering the Mother pathway.

### MagnifiedFates (combat/MagnifiedFates)

Lean on a creature's next moments toward the misfortune its surroundings already hold. Rules are tried in order and the first that fits happens: near a drop it stumbles toward the edge, near lava or fire it catches fire, in water its air runs out, in a thunderstorm lightning finds it, another monster turns on it, it drops its weapon, in the dark it is blinded, at low health it trips, otherwise its next attack misses.

```java
String what = MagnifiedFates.befall(caster, target, serverLevel);   // pick the fitting rule and let it happen now
MagnifiedFates.add("It is stung", (t, sl) -> nearBees(t, sl), (t, sl, caster) -> t.hurt(...));   // a new rule
MagnifiedFates.addFirst(...)                                        // ahead of the built-in ones
```

### Circle (status/Circle)

Loop a creature, or everyone in a place, back to how it was each time its trigger is met; after the last loop its Destined Fate arrives. What counts as a trigger is yours: call `loop(...)` when it happens.

```java
Circle circle = Circle.draw(owner, "self", EnumSet.of(Circle.Reset.BODY, Circle.Reset.PLACE), 3, (c, members) -> fate(members));
circle.add(target);          // it will loop back to how it is now
circle.loop(target);         // the trigger was met; circle.loopAll() for a place
Circle.on(target)   Circle.ownedBy(owner)   circle.close()   circle.fulfil()
```

### Sufferings, Ledger, PastSelves

`Sufferings.recordFor(player -> ...)` keeps the great hurts a player survived (kind, amount, who, the ability); `Ledger.harm / kills / playerKills(entity)` is the harm any creature did in the last five minutes; `PastSelves.of(player)` lists every Pathway and Sequence a player has held.

### Die rolls on the client and the fate bars HUD (Wheel of Fortune)
- `WheelRollPacket.send(roller, face, forced)` (item/artifacts/uniqueness/wheel_of_fortune): tells the roller and everyone
  watching them that a die showed `face` (1-6); `forced` is true for Cast. Already sent for every `WheelOfFortune.roll`
  (wired in WheelOfFortuneWiring, part 8), so anything that rolls the die through `roll` needs nothing more.
- `ClientWheelRolls.addListener((entityId, face, forced) -> ...)` (client/wheel_of_fortune): hear every roll on the client,
  any player's die, e.g. to start a tumble animation. `lastFace()`, `age()` (ticks since) and `lastForced()` give the
  local player's last roll.
- `WheelOfFortuneHud` draws Luck, Hex, Fortune and Misfortune in the bottom-right corner: bright with the die in either
  hand, dimmed while it is only carried, hidden without it. A bar flashes, with a word beside it, when it goes up past a
  mark (Luck 100 "Blessed", 150 "Envy", 300 "Full"; Hex 100 "Spreading", 300 "Full"; Fortune and Misfortune 100) or
  when Fortune or Misfortune drops by 50 or more at once (the encounter or disaster went off). Each roll pops up above
  the bars: a die face tumbles for 10 ticks, settles on the face rolled and says what it gave ("Rolled 5: Luck",
  "(Cast)" for a forced roll), shown 60 ticks and fading over the last 15.
- `WheelHudModel` holds those decisions with no client classes (marks, fill widths, flash pulse, popup timing, colours),
  so it can be tested and reused; its numbers are its public constants. Tests: `-PonlyTests=wheel_of_fortune_hud`.

## Luck and Hex in a fight (fate/LuckOdds, WheelOfFortuneLuck)

Anyone with Luck or Hex in FortuneBars feels them in a fight, so a power that hands out Luck or Hex changes fights with no code of its own. Strength: 1 for a Wheel of Fortune holder with the die in hand, 0.5 while it is only carried, 0.4 for anyone else with bars (`NON_HOLDER_POWER`). Luck and Hex are separate bars, so both can roll at once. Every chance grows in a straight line from 0 at an empty bar to the number below at a full one (200), times strength. The numbers are in WheelOfFortuneTuning (part 4 sections).

| What | Luck | Hex |
|---|---|---|
| Your blows (melee, arrows, ability damage credited to you) | 35%: lucky strike, ×1.5 | 35%: glancing hit, only half lands |
| Blows on you | 30%: shrug off half of it | 30%: lands ×1.5 harder |
| Your arrows | 70%: turns half way toward a foe within 12° ahead and 32 blocks | 70%: thrown off by 6° → 12° (more with more Hex) |
| Your kills (not players) | 50%: one ordinary drop stack +1 (+2 from Luck 100); XP up to +50% | 50%: one ordinary drop stack −1; XP down to −50% |

From Luck 100 up, free (no Luck spent), times strength: heal 2 HP on a critical hit, 25% bonus loot on a kill (a copy of one ordinary drop, or a gold nugget), and every 10 s a 30% chance of a tiny boon (Regeneration I 4 s, Speed I 8 s, Absorption I 10 s, or 3-6 XP).

Filling (Wheel of Fortune holders only, times the die's rate, 1 in hand and 0.25 carried): a kill +2 Luck (+6 for a Beyonder mob), a critical melee hit +1 Luck, a big hit taken (8+ HP or a quarter of your max health, after armour) +4 Hex.

```java
double chance = LuckOdds.chance(luck, 300, .3, WheelOfFortuneLuck.strength(player)); // "luckier = more often"
WheelOfFortuneLuck.smallFortune(level, entity);   // hand out one tiny boon
WheelOfFortuneLuck.homed(dir, from, point, pull)   WheelOfFortuneLuck.thrownWide(dir, degrees, random)
```

Tests: `-PonlyTests=wheel_of_fortune_luck`.

## Dealing and guilt (made for the Chaos Mist Pathway, 2026-12-22)

| Class | What it does |
| --- | --- |
| `combat/SidePrompt` | Asks a player yes or no at the side of the screen without stopping them: `ask(player, title, lines, item, ticks, answered)`. Y accepts, X refuses, silence is a no (`Answer.TIME`). One question at a time: `isAsked(player)`. |
| `status/Shade` | How gray a creature is, 0 to 100: `of(entity)`, `raise(entity, amount)`, `word(shade)`, `priceScale(shade)`. A rule for a new creature: `Shade.addRule(entity -> points)`. |
| `status/Crimes` | What a creature really did, each deed punishable once: `open(entity, accuser)`, `isGuilty`, `charge`, `commit`, `victims`. Something guilty by nature: `Crimes.addInnate(crime, rule)`. |
| `status/SoulPact` | A contract on two souls for a day: `make(maker, signer, term, twist, secret)`, `between(a, b)`, `breach`, `end`, `onMade`, `onBroken`. |
| `combat/Wants` | The one item a creature wants most: `of(creature)`, `is(creature, stack)`. A new creature: `Wants.add(type, items...)`. |
| `combat/MobLoot` | What a mob would drop, without killing it: `roll(mob, level, killer)`, `one(...)`. |
| `Spells.addSidelessCheck(who -> ...)` | Two creatures for whom this holds are never friends (Deconstruct: Friend and Foe). |
| `Spells.addNeitherCheck(who -> ...)` | It is neither good nor evil: no bonus against evil counts on it. |
| `EternalAeonTrinity.isNamed / unname` | Whether an end has been named for a creature, and taking that end back. |
| `AbilityWheel.group(name)` | The entries added after it belong together: a wheel that opens as a list shows the name beside each cost. |
| `Contracts.addPriceRule / addWorthRule` | Change what a mob asks for, or what an item is worth to it, in every deal (the Mist Sphere's too). |

Tests: `-PchaosMistPathwayTests`.

## Riddle: a question that wants an answer

A question that fills a player's screen, with two to six answers to click (or keys 1 to 6). `SidePrompt` is the polite one: yes or no, at the side.

```java
Riddle.ask(player, "What are you waiting for?", List.of(
        new Riddle.Answer("icons/clock", "The end", "It has a patient sound."),      // picture (textures/gui, no .png), answer, hover text ("" for none)
        new Riddle.Answer("icons/door", "You", "")),
        160,                                                 // ticks they have
        chosen -> { if (chosen == 1) letIn(player); });      // 0, 1, 2... or Riddle.NONE
Riddle.isAsked(player);   Riddle.withdraw(player);      // taken back: NONE, and the screen closes
Riddle.answer(player, 1);      // answers for them (a test)
```

`ask` is false, and nothing is asked, while another riddle waits for them.

**A whole ability.** A bargain with another player: they pay or they bleed.

```java
static AbilityWheel.Result bargain(ServerPlayer player, ServerLevel sl) {
    if (!(Spells.aimEnemy(player, sl, 12) instanceof ServerPlayer other)) return AbilityWheel.Result.REFUSED;
    boolean asked = Riddle.ask(other, "Your strength or your blood?", List.of(
            new Riddle.Answer("icons/fist", "My strength", "You are weaker for 10 seconds."),
            new Riddle.Answer("icons/drop", "My blood", "You lose 6 health.")), 100, chosen -> {
        if (!Spells.casterStillHere(player, sl) || !Spells.casterStillHere(other, sl)) return;       // always ask: time has passed
        if (chosen == 0) Enfeebled.apply(other, "my_class_bargain", 0.4f, 200);
        else Spells.strike(player, other, chosen == 1 ? 6 : 12);                                      // NONE: who says nothing pays double
    });
    return asked ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
}
```

- `chosen` runs once, on the server. `NONE` means they let it pass, left, died, or it was withdrawn. Decide what silence costs.
- Whoever only closes the screen is asked again within 2 seconds. They can answer while silenced or rooted. It does not hold them still: `Statue` does.
- Keep the question under 65 letters and an answer under 25.
- A mob cannot read. Choose for it (`EverlastingQuestion.wakes` picks an answer at random and lets the mob say it).

Used by The Question of the Everlasting Pathway. Its questions are a list, one line each: `Questions.ALL`.

## Phantoms: enemies that are not there

An enemy that one player sees and nobody else. It stands up near them, walks at them and is gone when it arrives.

```java
Phantoms.send(player);                                              // a zombie, skeleton, spider or creeper, 6 to 12 blocks off, 3.5 seconds
Phantoms.send(player, EntityTypes.VINDICATOR, 8, 16, 0.2, 100);     // which kind, how near and far, blocks a tick, how long (ticks)
```

It is never in the world: it cannot hurt, be hurt or be found, and a sword goes through it. False when there is no room near them. Steps behind them, whispers and flickering lights are `Illusions`.

**A curse of bad dreams**, ten seconds of it. Every two seconds something comes:

```java
static void badDreams(ServerPlayer victim, ServerLevel sl) {
    Later.repeat(sl, 40, 200, tick -> {
        if (!Spells.casterStillHere(victim, sl)) return false;       // false: stop
        Phantoms.send(victim);
        return true;
    });
}
```

For a mob there is nothing to see: turn it on its neighbours with `Taunt.apply(mob, neighbour, 60)` instead.

Used by The Question (madness) and The Dreamer of the Everlasting Pathway.

## Threads of fate and music (made for the Eternal Edict Pathway, 2026-12-22)

| Class | What it does |
| --- | --- |
| `combat/LatentFates` | What already waits in a creature, made to happen now: `magnify(caster, target, sl, most, strength)`, `happen(id, caster, target, sl, strength)`, `waiting(target, sl)`, `words(id)`. A new fate: `LatentFates.add(...)`, one line. |
| `combat/Performance` | A performance in stages up to a finale, for players and mobs: `Performance.of(who, name).stages(...).finale(...).start()`. |
| `status/FateThreads` | Threads one creature holds of another's fate: `gather`, `count`, `spend`, `takeAll`, `keep`, `cut`. |
| `combat/FalseBody` | A lifelike dead body of a player, hunted and destroyed instead of them: `FalseBody.leave(player).draws(24).at(sl, feet)`. |
| `status/DeclaredDead` | The world treats a creature as dead: `apply(caster, target, ticks)`, `isDeclared`, `ticksLeft`, `end`. |
| `status/BentFate` | For a while everything goes wrong, or right, for someone: `wrong(target, source, ticks)`, `right(...)`, `isWrong`, `isRight`, `end`, `addListener`. |
| `combat/EffectSwap` | Two creatures change potion effects: `swap(first, second, share)`, `movable(one)`. |
| `combat/FateWeave` | "When X happens to this one, then Y": `FateWeave.on(target).by(weaver).when("strikes_me").then("sky").lay()`, `of`, `byWeaver`, `count`, `unpick`, `clear`. A new When or Then is one line. |

Tests: `-PonlyTests=blade_of_fate_*`.

### LatentFates: what already waits in a creature

```java
List<String> what = LatentFates.magnify(caster, target, sl, 2, 1f);   // at most two happen now; returns their ids
LatentFates.waiting(target, sl)                                       // what waits in it (never empty)
LatentFates.words("wound")                                            // "an old wound opens"
LatentFates.happen("mind", caster, target, sl, 1f)                    // this one now, whether it waits or not; false: it did not take hold
```

Which of them come is chance, and the same one never comes twice in one call. `strength` scales the numbers (1 is ordinary). Choosing the target is yours (`Spells.aimEnemy`, `enemiesAround`); holds are shorter on bosses and players, and each status keeps its own immunities.

| Id | Waits when | What happens |
| --- | --- | --- |
| `wound` | below 70% health | Bleeding |
| `fire` | burning, burnt in the last 10 s, or near fire | it burns again, longer |
| `luck` | it carries Misfortune | one mishap now |
| `mind` | angry, or it has Falter or Madness | more Madness; a mob turns on its nearest neighbour, a player's blows go wide |
| `desire` | it holds something | it lets go of it (a boss gets Weakness) |
| `sickness` | it carries harmful effects | they last half as long again (1 minute at most), and one spreads to an enemy within 8 blocks |
| `fear` | afraid, or below 30% health | Fear of the caster |
| `fall` | a block or more off the ground | it comes down hard |
| `silence` | nothing else does | Weakness and Slowness |

A new one, once, in a static block: an id, what is said of it, when it waits, what happens (true when it really did; false gives another its turn). The same id replaces the old one.

```java
LatentFates.add("frost", "the cold closes in", (target, sl) -> target.getTicksFrozen() > 0,
        (caster, target, sl, strength) -> { target.setTicksFrozen((int) (300 * strength)); return true; });
LatentFates.addImmunity((caster, target) -> hasNoFate(target));
```

`MagnifiedFates` is its neighbour: the misfortune the place around a creature holds.

### Performance: played in stages, up to a finale

```java
boolean on = Performance.of(player, "my_class_song")
        .stages(20, 60, 100)                 // in ticks from the start
        .finale(140)                         // over with it
        .slow(0.35f)                         // walks 35% slower meanwhile
        .heavyBlow(0.2f)                     // one blow for 20% of max health ends it
        .onStage(stage -> ...)               // 0, 1, 2
        .onFinale(() -> ...)
        .onEnd(end -> ...)                   // FINISHED, STOPPED or BROKEN; exactly once
        .start();                            // false: silenced, stunned, or busy with another
Performance.isPlaying(player, "my_class_song")
Performance.of(player)                       // the one it is giving, or null: stagesDone(), ticksLeft(), stop()
```

It runs by itself, for mobs too. Death, leaving, another dimension, a silence, a stun or a heavy blow breaks it off. `.still(1)` also breaks it when the performer walks more than a block away, for something written or drawn. Undo looks in `onEnd`. For a steady beat you tick yourself, use `Channel`.

### Voice: who hears it

For every ability that is heard and not seen. Use it where you would have used `Spells.enemiesAround`: it finds the same enemies and friends, but only those the sound reaches.

```java
for (LivingEntity one : Voice.enemiesHearing(player, sl, 20)) ...      // nearest to a mouth first
for (LivingEntity one : Voice.alliesHearing(player, sl, 20)) ...       // friends, without the speaker
Voice.hears(listener, speaker, 20);                                    // is this one reached
Voice.addDeafToRule((listener, speaker) -> isSealedFrom(listener, speaker));   // once: nothing THIS speaker says reaches them, ears or heart
Voice.loudness(listener, spot, 20);                                    // 0 (nothing) to 1 (at the mouth), for one sound at one spot
```

| What is between | What it does to the range |
|---|---|
| A solid block | 4 blocks less for each, three are counted (`WALL`, `WALLS_COUNTED`). Leaves, doors, slabs and fences let a voice through, and it goes over a wall two blocks high |
| The listener's head is under water | half |
| The listener is deaf (`Deafened`), in a `DEEP` or `ETERNAL` `Slumber`, or an `addDeafRule` says so | nothing is heard. A light sleeper hears |

**A whole ability.** A roar that frightens whoever hears it, less the further away they are:

```java
private static final double RANGE = 16;

static AbilityWheel.Result roar(ServerPlayer player, ServerLevel sl) {
    List<LivingEntity> hearing = Voice.enemiesHearing(player, sl, RANGE);
    if (hearing.isEmpty()) {
        Spells.tell(player, Component.literal("Nobody hears you."));
        return AbilityWheel.Result.REFUSED;
    }
    SpokenWords.say(player, "RUN.", 0xB4483C, 30, 1.6f);
    for (LivingEntity one : hearing) {
        double loud = Voice.loudness(one, Voice.nearestMouth(player, one).getEyePosition(), Voice.reach(player, RANGE));
        Fear.apply(one, player, (int) (40 + 60 * loud));               // 2 to 5 seconds
    }
    return AbilityWheel.Result.DONE;
}
```

**Mouthpieces.** A creature from whose mouth everything the speaker says and sings sounds as well, wherever it goes. Every call above asks all the mouths by itself, so an ability written with `Voice` works from them without another line.

```java
Voice.lend(speaker, creature, 3600, 2);      // for 3 minutes, two at a time: the oldest falls silent for a new one
Voice.mouthpieces(speaker);                  // the oldest first
Voice.mouths(speaker, sl);                   // the speaker and their mouthpieces in this world: play your sound at each
Voice.nearestMouth(speaker, listener);       // whom this one hears: let it look there
Voice.isMouthpiece(creature, speaker);   Voice.speakerThrough(creature);   Voice.mouthTicksLeft(creature);
Voice.silence(creature);                     // its mouth is its own again
```

A creature lends its mouth to one speaker at a time; lending it to the same one again only makes it last longer. It falls silent when it or its speaker dies, leaves or changes world.

**Rules of your own**, once, in a static block:

```java
Voice.addReach(speaker -> hasACarryingVoice(speaker) ? 4 : 0);         // blocks added to every range of this speaker
Voice.addInner(speaker -> isAWhisperInTheHeart(speaker));              // walls, water, deafness and sleep do not matter
Voice.addDeafRule(listener -> wearsWax(listener));                     // nothing said aloud reaches this one
Voice.addMouthListener((speaker, creature, on) -> ...);                // the look of a mouthpiece: it begins, it stops
```

- **A voice in the heart** needs no rule if only one ability has it: `Voice.enemiesHearingWithin(player, sl, 48)` and `Voice.hearsWithin(listener, player, 48)` ask for the distance alone. Some minds think nothing, though: `Voice.thinksNothing(listener)` is true for sleepers and for what was made and not born. Leave those out yourself.
- `loudness` is about one sound at one spot, so it knows neither the speaker's `addReach` nor their mouthpieces. For the circle you draw, use `Voice.reach(player, 20)`.
- Enemies and friends are those of `Spells`, so all of it works for a Beyonder mob as the speaker.
- Kept in memory only.

Used by every voice of the Everlasting Pathway (`EverlastingOratory` for mouthpieces, `EverlastingGaze` for the rules).

### SpokenWords: words over a mouth

What someone says, written in the air above them. It appears letter by letter, hangs there, drifts up and fades. For orders, taunts, songs, prayers, and a mob that announces what is coming.

```java
SpokenWords.say(speaker, "Leaving already?", 0xFFF1C9);                // for as long as it takes to read (1.5 to 5 seconds)
SpokenWords.say(speaker, "KNEEL.", 0xB4483C, 30, 1.6f);                // 1.5 seconds, 1.6 times as large
SpokenWords.whisper(player, speaker, "...who are you?", 0xCDBBFF);     // only this one player sees it
SpokenWords.at(sl, spot, "Nothing.", 0xFFFFFF, 40, 2f);                // over a place, with nobody there
SpokenWords.at(player, spot, "Nothing.", 0xFFFFFF, 40, 2f);            // over a place, for this one player, from any distance
```

- **Size is loudness.** A line of the usual size is read from 24 blocks, one twice as large from 48, a small one (`0.5f`) from 12. The speaker always reads their own: over their head when they see themselves, small at the lower edge of the screen when they look out of their own eyes.
- A new line pushes the ones before it up, and three at most hang over one mouth. A wall hides them. Lines are cut at 160 letters; keep them short, a long one is broken into rows.
- For a mob's warning, say it when the cast begins and let the time of the words be the time there is to react:

```java
SpokenWords.say(mob, "I will count to three.", 0xE0484F, 60, 1.2f);
Later.run(sl, 60, () -> { if (mob.isAlive()) itHappens(mob, sl); });
```

- **It is only a look.** Nobody is hurt by it, nothing goes to the chat, and it does not ask who hears: that is `Voice`. From a mouthpiece, say it with the creature as the speaker.
- It is safe with a speaker who dies or vanishes in the middle of a word: the words stay where the mouth was. The packet is `CSpokenWordsPacket` and the client side `client/ClientSpokenWords`; you need neither.

Used by the Everlasting Pathway for everything it says aloud.

### Song: bars that go round

Something sung for as long as the singer likes. Every bar does its part, the last bar of each round is the climax, and with every round the song swells. (`Performance` is the other one: played once, up to a finale.)

**A new song**, whole. Copy it, give it a name of its own and change what a bar and the climax do:

```java
private static final String LULLABY = "my_class_lullaby";              // starts with your class
private static final int START_COST = 800, SECOND_COST = 150;
private static final double RANGE = 20;

static AbilityWheel.Result lullaby(ServerPlayer player, ServerLevel sl) {
    if (Song.isSinging(player, LULLABY)) {                             // picked again: it ends
        Song.of(player).stop();
        return AbilityWheel.Result.FREE;
    }
    boolean begun = Song.of(player, LULLABY)
            .bars(40, 5)                                               // a bar is 2 seconds, 5 make a round (the default)
            .swell(3, 0.15f)                                           // each round 15% stronger, 3 times at most (the default)
            .slow(0.15f)                                               // walks 15% slower meanwhile (default: not slowed)
            .heavyBlow(0.25f)                                          // one blow for a quarter of max health breaks it off (default: none does)
            .pay(20, () -> Spells.paySpirituality(player, SECOND_COST))      // every second. false: out of breath, it fades
            .onBar((song, bar) -> {                                    // bar 0 to 3
                for (LivingEntity one : Voice.enemiesHearing(player, sl, RANGE)) Spells.keepEffect(one, MobEffects.SLOWNESS, bar, 60);
            })
            .onClimax(song -> {                                        // the fifth
                for (LivingEntity one : Voice.enemiesHearing(player, sl, RANGE))
                    Slumber.put(one, Spells.holdLength(one, Math.round(60 * song.strength())), Slumber.Kind.SLEEP);
            })
            .onEnd((song, end) -> MyFx.moonSets(sl, player, end == Song.End.BROKEN))       // once, however it ended
            .start();
    return begun ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;             // false: silenced or dead
}
```

`START_COST` is the cost of the wheel's entry; `.pay` is asked for the first time after its first interval. Give the entry `.free(player -> Song.isSinging(player, LULLABY))`, so that ending it needs no spirituality.

| In `onBar`, `onClimax` | |
|---|---|
| `song.strength()` | 1 in the first round, then 1.15, 1.3, 1.45. Half of that as the second voice. Multiply damage and healing by it |
| `song.swell()` | 0 to 3: for a look that grows |
| `song.isSecond()` | it is sung beneath another melody now |
| `song.singer()`, `song.level()`, `song.ticksSung()` | |

**Changing the melody.** Just start another one. The swell is kept, the bars begin anew, and the old song ends with `End.CHANGED`. With `.second(true)` on the new one the old melody goes on beneath it at half strength, until the song ends or the melody changes again: two songs at once.

```java
Song now = Song.of(player);                  // the first voice, or null
Song beneath = Song.secondOf(player);        // the second, or null
now.stop();   now.breakOff();                // both voices end with the first
```

| It ends with | when |
|---|---|
| `STOPPED` | `stop()` |
| `CHANGED` | another melody took its place |
| `FADED` | `pay` said false. A second voice costs nothing |
| `BROKEN` | the singer died, left, changed world, was silenced or stunned (a root on `ABILITIES`), or took a heavy blow. What counts is what the blow really took |

- `onEnd` runs once for each song and is the place to put looks away. A bar that throws an error ends its song and is written to the log.
- Everything works for a mob: `Song.of(mob, "my_class_dirge")`. Let it end by itself after a few rounds with `if (song.ticksSung() > 400) song.stop();` in `onClimax`.
- Without `onClimax`, the last bar goes to `onBar` like the others. `.bars(20, 4)` is a quick tune, `.bars(60, 2)` a heavy one.
- It runs by itself once started. Not saved.

Used by the Everlasting Pathway's Song key (`EverlastingSongs`, with a table of melodies in `EverlastingMelodies`).

### FateWeave: when this happens, then that

A When and a Then, freely combined, laid on any creature by any other. Built for the Eternal Edict Pathway's Loom; for any Pathway, artifact or mob.

```java
FateWeave.on(husk).by(player).when("strikes_me").then("sky").lay();      // once, within two minutes
FateWeave.Weave weave = FateWeave.on(friend).by(player).when("half").then("heal")
        .times(3)                 // how often it may come true (default 1; 0 = as often as it happens)
        .lasts(3600)              // ticks it waits
        .every(100)               // ticks at least between two times (default 40)
        .strength(1.5f)           // half again as much of everything
        .bossShare(.08f)          // one blow of it takes 8% of a boss's full health at most (default 0: no such limit)
        .onTrue(h -> ...)         // h.weaver, h.target, h.other, h.sl, h.blow
        .onEnd(end -> ...)        // FULFILLED, TIME, TARGET_DIED, WEAVER_GONE or UNPICKED; exactly once
        .lay();                   // null: dead or immune
FateWeave.of(target)   FateWeave.byWeaver(weaver)   FateWeave.count(target)   FateWeave.unpick(weave)   FateWeave.clear(target)
FateWeave.sentence(when, then, "the Husk", false, false)                 // "When the Husk strikes me, the sky falls on it."
```

"Me" is the weaver. The same When and Then by the same weaver on the same target replaces the older one.

| Whens | |
| --- | --- |
| Told by an event | `strikes_me`, `strikes`, `healed`, `death_near` (10 blocks), `kills` |
| Asked four times a second | `half` (below half health), `runs`, `still` (3 s), `looks` (at the weaver), `time` (10 s), `night`, `sun`, `water` |
| Both | `power` (an ability, a shot, a spell, a fuse), `jumps` |

| Thens | At strength 1 |
| --- | --- |
| For an enemy | `sky` 120 damage after a second, `ground` buried 4 s and 50, `disarm` 6 s, `self` its blow lands on itself, `backfire` 60 and no powers 6 s, `sleep` 6 s, `fear` 6 s, `wound` 90 over 10 s, `betray` those near fight it, `brought` to the weaver, `heart` a quarter of its health (120 at most, no boss dies of it) |
| For a friend or oneself | `heal` 40, `live` a death ward for 10 s, `step` to a safe place, `luck`, `shield` 30, `stumble` whoever did it |

A new half is one line, once, in a static block, and shows on the Loom by itself. A When with a check comes true when the check turns true; one without is told by an event of yours:

```java
FateWeave.addWhen(new When("burns", "{it} burns", "I burn", "It is on fire.", "my_pathway/when_burns", 0.9f, (weave, who, sl) -> who.isOnFire()));
FateWeave.addWhen(new When("prays", "{it} prays", "I pray", "At any altar.", "my_pathway/when_prays", 0.8f, null));
FateWeave.tell(player, "prays", null);                                   // from your own event

FateWeave.addThen(new Then("burn", "{it} burns", null, "8 seconds of fire.", "my_pathway/then_burn", 22000, false, 3,
        h -> { h.target.igniteForSeconds(8 * h.strength); return true; }));      // false: it could not take hold, and waits on
```

In order: id, words (`{it}`, `{its}` are the target), words for oneself (null: not for oneself), tooltip, icon under `textures/gui/`, then the price's factor and the check, or the price, whether it is good, the Sequence and what happens. `h.damage(n)`, `h.damage(other, n)` for someone else it catches, and `h.hold(ticks)` follow the strength and the rules for bosses and players; `h.stopBlow()` stops the blow that made it come true. Harm dealt with `h.damage` is an echo (`PassedOn`); harm of your own in a `Then` has to be run in `PassedOn.run`.

A half that is nobody else's (an artifact's own fate) is not added: keep it in a field and give the builder the object. It never shows on the Loom.

```java
static final When SOON = new When("my_soon", "its time has come", null, "Nobody knows when.", "my_artifact/soon", 1,
        (weave, who, sl) -> weave.ticksLeft() <= 200 - momentOf(weave.id()));                       // random, but the same each time it is asked
static final Then BURNS = new Then("my_burns", "{it} burns", null, "...", "my_artifact/burns", 0, false, 9, h -> { h.damage(14); return true; });
FateWeave.on(foe).by(player).when(SOON).then(BURNS).lasts(200).lay();
```

Nothing comes true while the weaver is gone, and after 5 minutes of that the weave ends. The target's death ends it (a When with the id `FateWeave.DIES` hears of it first). A Then never makes its own weave come true again. In memory only. No looks of its own: `addListener((weave, moment, target) -> ...)` and `addLook("sky", (h, at, ticks) -> ...)`. `addImmunity((weaver, target) -> ...)` for those without a fate. Prices and limits are the caller's (`EternalEdictLoom`).

### EffectSwap: two creatures change effects

```java
EffectSwap.Swapped swapped = EffectSwap.swap(player, foe, 1f);   // everything that can move changes sides
swapped.toFirst();                                               // what the player has now (copies), toSecond(): the foe
EffectSwap.swap(player, foe, .5f);                               // half of each side's, which ones is chance
EffectSwap.movable(foe)                                          // what a swap could move, to ask before it
```

- Each effect keeps its level and the time it has left. The same kind on both changes places too.
- Effects without an end and ambient ones (a beacon, a passive) stay where they are: something else keeps them up.
- What cannot land on the other side (an immunity, poison on the undead) goes back to whom it came from. `EffectDuration`'s rules hold.
- Absorption brings only the golden hearts that were left, not a fresh set.

Used by the Fate Spindle's Fatebender. Tests: `fate_spindle_music_bender_effects*`.

### FateThreads: threads of a creature's fate

```java
int now = FateThreads.gather(caster, target, 1);   // how many are held after it
FateThreads.count(caster, target)                  // make your damage grow with it
int used = FateThreads.spend(caster, target, 2);   // up to 2; takeAll(...) for a judgement
FateThreads.of(caster)                             // everything it holds threads of, most first
FateThreads.keep(caster, 200);                     // none of them frays for 10 s
FateThreads.cut(target);                           // it slips everyone's hold
FateThreads.addCapRule(who -> isFateWeaver(who) ? 9 : 0);       // 3 unless a rule says more
FateThreads.addImmunity((holder, target) -> hasNoFate(target));
FateThreads.addListener((holder, target, before, now) -> ...);
```

One thread frays 20 s after the last one was gathered, and then another every 20 s; faster from a creature of a stronger Sequence. The target's death ends the hold. Kept in memory only: a restart lets go of everything.

### BentFate: everything goes wrong, or right

```java
BentFate.wrong(target, caster, Spells.holdLength(target, 400));   // shorter on bosses and players; false: it does not bend
BentFate.right(friend, caster, 400);                              // 'caster' may be null in both
BentFate.isWrong(e)   BentFate.isRight(e)   BentFate.isBent(e)   BentFate.ticksLeft(e)
BentFate.end(e);
```

| | Wrong | Right |
| --- | --- | --- |
| Blows | 30% of its own miss (`Falter`), its critical hits count as plain ones | 25% of those at it miss, 1 in 4 of its own lands 25% harder |
| Shots | its own curve away from what they fly at | its own curve toward the enemy they fly at |
| Body | it stumbles every 3 to 6 seconds (half as often for players and bosses) | falls do not hurt |
| Luck | +3 Misfortune at the start | +2 Fortune at the start |

Applying one ends the other; the same again keeps the later end. A cleanse takes the wrong kind off. It ends on death and logout and is not saved. Shots are vanilla `Projectile`s; a `Shot` or `Seeker` does not curve, but its damage still misses.

It has no look of its own, so draw what happens in a listener. `BEAT` comes every 10 ticks.

```java
static {
    BentFate.addListener((who, moment, wrong, at) -> {
        if (moment == BentFate.Moment.SHOT && who.level() instanceof ServerLevel sl) MyFx.flick(sl, at);
    });
    BentFate.addImmunity(who -> hasNoFate(who));                  // neither bends
}
```

### FalseBody: a dead body of a player

```java
LivingEntity body = FalseBody.leave(player)
        .lasts(1200).health(40)              // a minute, or 40 damage (armour does not count)
        .draws(24)                           // mobs within 24 blocks of it that hunt the player attack it (default 0: none)
        .most(1)                             // older ones go
        .onBeat(one -> ...)                  // once a second
        .onDestroyed(killer -> ...)          // killer may be null
        .onEnd((one, why) -> ...)            // exactly once: DESTROYED, TIME, REPLACED, OWNER_GONE, GONE, ENDED
        .at(sl, player.position());          // null for a mob: only players leave bodies
FalseBody.of(player)     FalseBody.isFalse(entity)     FalseBody.ownerId(entity)     FalseBody.drawn(body)
FalseBody.end(body)      FalseBody.endAll(player)
```

It is a vanilla `Mannequin`, so a `LivingEntity`: enemies' spells can choose it, and it carries potion effects, Misfortune and marks if you move them onto it (`EternalEdictDeath.shed`). The player and their friends do not hurt it, nobody heals it, and poison or wither without an attacker does not wear it down. A mob the player strikes after the body fell is not drawn any more. The armour is only its look: no stats, no enchantments, never an item. Its destruction is no death to the game: no drops, no experience, no `LivingDeathEvent`. Not saved. For a decoy that walks or is built on a mob, use `Lure`.

### DeclaredDead: dead to the world

```java
DeclaredDead.apply(caster, target, 300);     // false: immune or dead already. Half as long on a boss
DeclaredDead.isDeclared(target)   DeclaredDead.ticksLeft(target)   DeclaredDead.end(target)
DeclaredDead.standsDown(servant)             // its master is declared dead
DeclaredDead.addListener((target, begins) -> ...);        // once, in a static block
DeclaredDead.addImmunity(entity -> isEternal(entity));
```

Nothing heals it, `Support` helps are blocked, its beneficial effects end and new ones do not take, and its blows are 30% weaker (`Enfeebled`). Its servants (tamed, marionettes and summons, a Legion, mob friends, helping hands) stop fighting and following and walk off; they stay its own and come back afterwards. Wild mobs of its side let go of its enemies until those strike them, and wild mobs that hunt it lose it; someone else's servants still attack it. Works on mobs and players. Logging out does not end it.

## Rot, bodies and hearing (made for the Second Law Pathway)

### Rot

What a creature has lost for good, from 0 to 100. Time never lowers it: only purity, a new life or, for a player, three quiet minutes do. For decay, age, entropy, a curse that wears someone down over a whole fight.

```java
Rot.add(target, caster, 10);            // 10 Rot, less for the strong and for bosses. Returns what it really gained
Rot.addExactly(target, caster, 10);     // the same with nothing taken off
Rot.of(entity);   Rot.stage(entity);   Rot.atLeast(entity, Rot.Stage.FAILING);   Rot.sourceOf(entity);
Rot.lower(target, 5);                   // takes some away quietly, whatever the rules say
Rot.purify(target, purifier);           // what a purifying ability calls: 25 less, if nothing forbids it. Safe on anyone
Rot.clear(target);                      // a new life: all of it gone
```

| Rot | Stage | What it does (each keeps what the ones before it did) |
|---|---|---|
| 25 | `SPOILED` | Heals 25% less, and good effects put on it run out sooner |
| 50 | `DECLINING` | 20% less damage, 10% slower, its armor and what it holds wear thin (they never break by it) |
| 75 | `FAILING` | One in four of its attacks fails (`Falter`), heals 75% less |
| 100 | `ENDED` | Cannot heal and loses 3% of its max health a second until it dies. Bosses, Beyonders and players lose 1%. An ordinary creature dies at once if a Sequence 4 or stronger ended it |

- **Who gains how much.** `add` takes 15% off for each Sequence the target stands above the caster, down to a quarter; bosses gain half; the undead twice as much and spirits half (`BodyKind`). `Rot.scaled(target, source, amount)` tells you beforehand. The source may be `null`.
- **Rules of your own**, once, in a static block:

```java
Rot.addGainRule((target, source, amount) -> isEternal(target) ? 0 : amount);
Rot.addPurifyRule((target, purifier) -> !sworn(target));       // false: this one may not lower it. 'purifier' may be null
Rot.addListener(new Rot.Listener() {                           // its look; every method is optional
    @Override public void stage(LivingEntity target, Rot.Stage before, Rot.Stage now) { ... }
});
```

- A listener hears `gained`, `stage`, `purified` (also when a rule forbade it: 0 taken) and `rotting`, once a second while there is any.
- An enchanted golden apple purifies. Death clears it. Creative players and spectators do not rot. Saved with the entity. Unlike `Decay`, it has no timer and does not lower max health.
- **Death handlers:** it is cleared at the lowest priority of `LivingDeathEvent`, so read it earlier than that (`Samples` does).
- **Rot that stays** (a price, a debt). A part of someone's Rot can be held under a name. It is ordinary Rot in every other way, but resting, `purify`, `lower`, `clear`, a golden apple and even a player's death stop at what is held. Only its own `release` lets it go:

```java
Rot.hold(player, "my_price", 5, 70);    // 5 more, held; never takes their Rot past 70 (leave the 70 out: 100). Returns what was held
Rot.held(player);   Rot.held(player, "my_price");      // all of it, and the part under one name
Rot.release(player, "my_price");        // lets it go and takes as much Rot away. Returns how much that was
```

  `hold` asks no gain rule. Someone who has more than the limit already gains nothing, but that much of what they have is held from then on. A new body begins with exactly what is held. A mob's goes with its death. Whoever has none held is treated as always. Tests: `last_hourglass_rot_hold*`.

Used by the Second Law Pathway for its disease and everything after it.

### Traits: small changes to a body

Write once what a body can do or suffers from, then lend it or give it from anywhere, to players and mobs. The Tail Devourer's tastes and dishes are built on it (`tail_devourer/TasteTraits` has 29 to copy from).

```java
static final Traits.Trait STONE_SKIN = Traits.trait("my_stone_skin", "Blows hurt you a fifth less, and you are slow.").good()
        .hurt((one, event, strength) -> event.setAmount(event.getAmount() * (1 - 0.2f * strength)))
        .attribute(Attributes.MOVEMENT_SPEED, -0.1, Operation.ADD_MULTIPLIED_TOTAL);

Traits.give(target, STONE_SKIN, "my_potion", 600, 1f);                 // 30 seconds
Traits.give(player, STONE_SKIN, "my_ritual", Traits.FOREVER, 0.5f);    // for good, at half strength
Traits.take(player, STONE_SKIN, "my_ritual");
Traits.takeAll(player, "my_ritual");                                   // everything from this source
Traits.takeIf(player, held -> !held.trait().isGood());                 // every bad one
Traits.has(one, STONE_SKIN)   Traits.strength(one, STONE_SKIN)   Traits.of(one)   Traits.byId("my_stone_skin")
```

| Say | When it runs |
|---|---|
| `attribute(attribute, amount, operation)` | on while it lasts, `amount` times the strength. Put on and taken off by itself |
| `attributeWhile(..., one -> isInTheSun(one))` | the same, but only while that is true (asked every 5 ticks) |
| `tick`, `second` | every tick (only cheap things), every second |
| `attacked` | a blow is about to land on it. `true`: it does not |
| `hurt`, `damaged` | it is struck: before armour, after armour |
| `strikes` | it strikes somebody, by hand, by shot or by ability (`Spells.isMelee(event.getSource(), event.getEntity())` tells) |
| `heals`, `knocked`, `lands` | it is healed, knocked back, falls on something: change the event |
| `given` | each time it is given, also when it had it already (something that happens at once) |
| `begins`, `ends` | with the first source and after the last one |

**Sources.** The same trait from two sources counts once, at the greater strength, and when one ends the other goes on. The same source again never makes it shorter; its strength is the new one. So start the source with the name of your ability.

**What stays.** For good: saved with a player and kept through death. For a time: kept through a logout, lost on death. A mob loses all of its traits when it dies or its chunk unloads. When a player comes back with a trait, `begins` runs again, because their body is a new one; `ends` does not run when a player only leaves.

**Somebody it must not touch.** `Traits.addImmunity((one, trait) -> !trait.isGood() && isPure(one))`, once, in a static block: they never get it, and one they had ends within a second.

What it does not do: it tells and shows nothing (use `trait.text` with `Spells.tell`, or a `HudTimer`), and a cleanse does not take it off. A trait's id is what is saved: never change it once players have it. Its class must be loaded before players log in, so touch it from a `setUp`.

### BodyKind

What a creature is made of, for powers that ask "can this fall ill, rot, bleed, drown?".

```java
switch (BodyKind.of(target)) {
    case LIVING    -> ...      // flesh and blood: animals, players, villagers, most monsters
    case UNDEAD    -> ...      // dead flesh that walks: the game's own undead tag (phantoms too)
    case CONSTRUCT -> ...      // made, not born: status/Construct (golems, dolls, clockwork)
    case SPIRIT    -> ...      // no flesh: vexes, allays, blazes, breezes, and whatever a rule names
}
BodyKind.isLiving(entity);
BodyKind.addRule(entity -> entity instanceof MyGhost ? BodyKind.SPIRIT : null);    // once, in a static block
```

Rules are asked first, the newest before the others, and `null` leaves the question to the next one. So a Pathway can also say that one of its forms is a spirit for as long as it lasts. Used by `Rot` and by the Second Law Pathway's disease, which the living catch, the dead only carry and the rest cannot have.

### Deafened

Deafness that works on mobs too: a disease of the ears, a blast, a silence laid on one mind.

```java
Deafened.apply(target, 80);              // 4 seconds. false if it cannot be deafened
Deafened.apply(target, 80, 5.0);         // ...and a mob still notices what is within 5 blocks
Deafened.isDeaf(entity);   Deafened.ticksLeft(entity);   Deafened.remove(target);
Deafened.addImmunity(entity -> ...);     // some cannot be deafened
```

- **A player hears nothing at all.** What was playing stops, and no new sound starts, music and their own steps included, until it ends. Only that player's game goes quiet; everyone else hears as before.
- **A mob** loses what it was hunting beyond `Deafened.MOB_NOTICES` (8 blocks, or the distance you give) and cannot pick a target further away until it hears again. Mobs that keep their target in a brain, like wardens and piglins, are covered.
- Applying it again never makes it shorter; the newest distance counts. To keep it up, apply it once a second for a little longer than that. Death ends it. Saved with the entity.
- The packet is `CDeafenedPacket` and the client side `client/ClientDeafened`; you need neither.

Used by the Second Law Pathway's rare symptom Deafness.

### Strain.Rule: a disease from outside the Pathway

The Second Law Pathway's diseases (`Strain`, `Case`, `Cases` in `blasphemy_slate/beyonder_characteristics/second_law`) can be given, changed and made stronger by anything: an artifact, a cursed place, a mob. Add one rule, once, in a static block. Every method is optional:

```java
Strain.addRule(new Strain.Rule() {
    public Strain instead(LivingEntity owner) { return holds(owner) ? Strain.lent("Grave Dust", List.of("fever", "cough")) : null; }
    public List<String> more(LivingEntity owner, List<String> has) { return holds(owner) ? List.of("sores") : List.of(); }
    public float strength(LivingEntity owner) { return holds(owner) ? 1.5f : 1f; }
});
Cases.infect(victim, owner, true);       // on purpose. false: it could not catch it
Cases.infect(victim, owner, false);      // by itself: whom the disease spares does not catch it
```

| Say | What it does |
|---|---|
| `instead(owner)` | This owner gives that Strain and not one of their own. `Strain.lent(name, symptoms)`, or with ways to travel as a third list. The first rule with an answer decides |
| `more(owner, has)` | Symptoms on top, more than the owner's slots hold. `has` is what the disease has without them, so you can fill it up to a number |
| `strength(owner)` | It bites this many times as hard. Rules multiply, and 0 makes it harmless |
| `showsInAll(owner)` | Its symptoms show in the undead, golems and spirits too. Asked when they catch it |
| `sparesNobody(owner)` | It spreads to animals and villagers too |
| `spares(owner, victim)` | It does not spread to this one, `sparesNobody` or not. On purpose it can still be given |
| `leavesOut(owner, victim, symptom)` | This symptom does not show in this victim (a boss, say). Asked only about symptoms that rules have brought (`instead`, `more`), never about what an owner raised themself |

- **The ids** are those of `Trait` (`Symptoms`, `RareSymptoms`, `Carriers`): `fever`, `sores`, `cough`, `fatigue`, `delirium`, `laziness`, `obesity`, `degeneracy`, `necrosis`, `tumours`, `brittle_blood`, `failing_mind`, `short_course`, `senescence`...
- **When an answer changes**, say so: `Cases.reshape(owner)` gives everyone ill the new form (what stays goes on undisturbed, only what is gone ends and only what is new begins), and `Cases.forgetImmunity(owner)` lets those who had it catch it again. `Cases.remake(owner)` begins all of it again; a Failing Mind then forgets another ability.
- **When it ends**, end what you lent: `for (Case c : Cases.all(owner)) if (c.isLent()) Cases.end(c, Cases.End.GONE)`. Keep `instead` answering until then, or whoever the sick infect meanwhile gets, and saves, a Strain of the owner's own.
- **Nothing is saved.** A Strain that a rule has touched does not save itself and feeds no Colonies when it is lent. Read the disease with `Strain.of(owner)`; change what an owner raised themself with `Strain.own(owner)`.
- The rules are asked each time a disease does something: look up a map, do not search an inventory twice.
- At most `Cases.MOST` (80) are ill with one owner's disease at once. Higher Sequences and bosses feel less of it by themselves.

Used by The Last Hourglass (`LivingSand`, `ChangingSand`).

## Organisations and filed damage (made for the Second Law Pathway)

### Organisations: who belongs together

For powers that work on a group as a whole: speak for it, share a wound among it, corrupt it, make it fall apart.

```java
Organisations.Organisation its = Organisations.of(entity);   // null: it belongs to nobody
its.kind()   its.name()   its.id()                           // Organisations.VILLAGE, "Village", the same id for every member
its.members()   its.leader()                                 // everyone of it that is loaded and near; the leader may be null
Organisations.together(a, b)   Organisations.isIn(entity, its)
Organisations.masterOf(entity)                               // whom it serves, or null
Organisations.villageAt(sl, pos, null)                       // the village at a place, asked without a villager
Organisations.leftBy(dead)                                   // in a death handler: what it belonged to, itself still in it (did I just kill the leader?)
```

Everyone belongs to one at most. They are asked in this order:

| Kind | Members |
| --- | --- |
| `COURT` | a mob and everything that serves it: marionettes, summons, constructs |
| `TEAM` | a player, their friends nearby and what serves them: pets, summons, companions, befriended Beyonder mobs |
| `RAID` | the raiders of one raid |
| `VILLAGE` | villagers, iron golems nobody built and stray cats in a village; its bell makes it one village |
| `PACK` | three or more hostile mobs of one kind, each within 24 blocks of another; piglins of every sort are one kind |

It is worked out anew each time, so ask once for a cast or once a second, never for every entity every tick. A pack is named after its strongest member, so its id changes when that one dies: to find the same pack again, keep the UUIDs of its members and ask one of them.

A new kind, once, in a static block. It is asked before the built-in ones; null means "not mine":

```java
Organisations.add((entity, sl) -> isCultist(entity)
        ? new Organisations.Organisation("cult", "cult:" + cultOf(entity), "Cult", membersOf(entity), leaderOf(entity)) : null);
```

A companion whose kind called `Companion.countAsAllies` is of its owner's team by itself (`Companion.ownerOf(entity)` says whose it is).

### FiledDamage: a blow that comes due later

For a while every blow one attacker lands on certain victims is held back whole. Each lands a little later, unless something denies it by then.

```java
FiledDamage filing = FiledDamage.on(attacker)
        .against(victim -> victim == player || mine.contains(victim))   // default: everyone it hits
        .lasts(160)                                 // it files for 8 seconds
        .due(60)                                    // each blow lands 3 seconds late
        .deniedIf(blow -> blow.moved() >= 6 || !blow.attacker().isAlive())   // asked once, when it comes due
        .onFiled(blow -> MyFx.sheet(blow.victim(), 60))
        .onDenied(blow -> MyFx.torn(blow.victim()))
        .onDue(blow -> MyFx.stamp(blow.victim()))   // right before it lands
        .onEnd(() -> ...)                           // it files no more; what it has filed is still to come
        .start();
filing.isOpen()   filing.ticksLeft()   filing.stop()   filing.drop()     // drop: forgets what it holds too
FiledDamage.wouldFile(victim, source, amount)   // would such a blow, struck now, be held back? For a rule that listens after HIGH
FiledDamage.waiting(victim)                         // the blows still to come, the soonest first
```

From the other side, what **anyone** alive does to one victim:

```java
FiledDamage filing = FiledDamage.over(player)
        .when((source, amount) -> BigHits.is(player, amount, 8, .3f))        // which blows; default: all. on(attacker) may use it too
        .lands(blow -> passHalfOn(blow) ? blow.amount() / 2 : blow.amount()) // what is left of it when it lands; 0: nothing. Either form may use it
        .due(60).lasts(200).deniedIf(blow -> blow.moved() >= 6).start();
filing.lasts(200);  filing.due(30);                 // while it is open: so much longer from now; for the blows still to be filed
FiledDamage.isLanding()                             // a blow that came due is landing right now
```

`amount` in `when` is what the attacker struck with: before armour, difficulty and every ward.

A `Blow` has `attacker()`, `victim()`, `source()`, `amount()`, `at()` and `level()` (where the victim stood), `moved()` and `ticksLeft()`.

- The blow is stopped before dodges, wards and armour. They have their say once, when it lands, with the same source and amount. An ability's strike lands as an ability's strike (`strikeThrough` and `strikeTrue` too).
- The victim gets the usual moment of safety when a blow is filed. A heavier blow in that moment is filed for what it is more, as in the game.
- Filed `over` a victim, that moment of safety holds back only other blows that are filed. What the filing leaves alone (scratches, fire, poison) hurts as if nothing had been filed.
- A blow that fits an `on(attacker)` and an `over(victim)` goes to the first: that one was cast on purpose.
- A blow that comes due is never filed again, and nothing it causes is. It lands as any blow does, so armour, `HealthDrop` and every save from death see it then.
- Without a rule about it, a dead attacker's last blows still land.
- It files no more when the attacker (`over`: the victim) dies or leaves. Blows are forgotten when their victim dies or leaves, when their attacker logs out, and when the server stops. The void and `/kill` are never held.
- Several may file the same attacker: each blow goes to the first filing it fits.

Neighbours: `StoredDamage` (the sum of what was already taken comes due at once), `DamageWeb` (one blow over many). To hold a blow back yourself: `Spells.strikeOn(victim)` while it lands says what kind of strike it is, `Spells.landLater(kind, victim, source, amount)` lets it land later.

### SecondLawEnd.evenOut: health evens out, one way

The Second Law Pathway's Equilibrium for one body and the others you name, for a uniqueness, a mob or a trap. The caster
rises to the share of health they all have on average; whoever is above it comes down to it; whoever is below stays.

```java
boolean began = SecondLawEnd.evenOut(player, sl, enemies,
        1f,                  // how much of the way everyone goes (0..1)
        enemy -> 1,          // how much of its part each gives (0..1): less for one who resists
        .05f,                // do nothing (and answer false) if the caster would gain less than 5% of their max health
        20);                 // over so many ticks, in ten steps
```

It kills nobody, a boss gives 8% of its max health at most, and what comes in is `Healing.transfer`: no ban on healing
stops it. False too while one of the caster's is still running. Only the warmth that flows is shown; the rest is yours.
Used by The Last Hourglass's Equilibrium.

### Slipping out of what binds

`Zone.addShelter` and the immunities keep someone out for good. An escape is asked last, only once something has really caught them, so a rule may use itself up when it says true (a loophole, a key that breaks):

```java
Zone.addEscape((owner, entity) -> Spells.isEnemy(owner, entity) && spendMyKey(entity));   // Zones from 6 blocks (Zone.DOMAIN),
                                                                      // Decrees, Enclosures and abolished rules, a mob's too
SoulPact.addEscape(who -> spendMyKey(who));                           // no contract is enforced on them; it stays signed
if (Zone.escapes(owner, entity)) continue;                            // for ground of your own that is no Zone: ask it last
```

`Root.addImmunity` is asked all the time, also when nothing holds the entity. A rule that uses itself up there must look first whether a root is there: `Root.ticksLeft(entity, restriction) > 0`.

### What a mob is about to cast

`MobCasting.likelyNext(mob, sl)` is the ability a boss winds up (`DirectedCaster.preparing()`), else the likeliest of what the mob could cast at its target now. Null when it is not fighting. A mob chooses by chance, so it is a good guess and no promise.

`Support.heal(provider, receiver, amount)` now goes through `Healing.apply`, so the rules of `Healing.addScale` count for it too.

#### Notes: what a guide says to one player only

A guide's cards are the same for everyone. `AbilityGuide.addNotes` writes over them what is true for the player who opens it: a line under a card's name, a picture shown dim until something is found, a headline over a section. The server works them out each time `/beyonder` is typed, and `COpenGuidePacket` carries them.

```java
AbilityGuide.addNotes("My Pathway", player -> {              // once, as the mod starts (a static block, setUp)
    Notes notes = new Notes();
    notes.card("Deafness", "Found");                         // the card's name, what is said on it
    notes.missing("Weightlessness", "Not found yet");        // the same, with its picture dimmed
    notes.headline("Samples", "1 of 2 found");               // the section's name (Card.section)
    return notes;
});
```

- A `PASSIVE` card shows its note in place of the word "Passive". Every other card shows it after its key.
- A Pathway may add several. A later one's words replace an earlier one's for the same card.
- `AbilityGuide.notes(pathway, player)` reads them (tests). A guide without notes looks as it always did.
- The model is the book of samples in `SecondLawGuide`: one card per entry of a registry (`Samples.all()`), one note per card, one headline.

## BodyPose: lying, crawling, crouching

`combat/BodyPose` holds a body in one of the game's poses until you let it go. Works on players and mobs, and everybody sees it, the player's own camera and third person view too (the game works a player's pose out anew every tick on both sides, so `setPose` alone does nothing to a player).

```java
BodyPose.hold(caster, Pose.SWIMMING);        // a player lies flat on the ground
BodyPose.hold(caster, Pose.SLEEPING);        // on its back, a mob too
BodyPose.release(caster);                    // gets up again. Always call it when your ability ends
BodyPose.isHeld(caster, Pose.SLEEPING)
```

- It is only the shape of the body: it can still walk, fight and cast. Use `Root` to stop that.
- `Pose.SLEEPING` makes the body very small (0.2 blocks), so a player can hardly hit it. `Pose.SWIMMING` keeps 0.6 blocks, but only players lie down in it: a mob stays upright.
- Not saved: a relog, a respawn or a restart stands a player up. Let go of it in `leaves` and `clearState` as well.
- The model is Sickbed in `SecondLawPatient` (`lieDown`, `getUp`): moving away, a hard blow or the clock ends it.

## Guise: somebody looks like anybody or anything

`combat/Guise`. For players and mobs, and the look can be a player, a creature, a block or a made up person. `Likeness` is the smaller one: a mob with a player's face.

```java
Guise.Look look = Guise.Look.of(entity);            // whoever this is, clothes and all. Null: it has no look of its own
Guise.Look.of(Blocks.OAK_DOOR.defaultBlockState()); // a thing
Guise.Look.nobody("Ada");                           // somebody who does not exist
CompoundTag tag = look.save();    Guise.Look.load(tag)      // to keep it

Guise.wear(who, look);            Guise.wear(who, look, 600)    // until taken off, or for 30 seconds
Guise.of(who)                     Guise.takeOff(who)            // what they look like now, or null
Guise.isFace(entity)              Guise.bodyOf(entity)          // is this only the look of somebody, and of whom
Guise.figure(sl, at, yaw, look, 1200)                           // the look alone, standing somewhere
Guise.addListener(who -> ...)                                   // a guise has come off
```

- It is only a look. Blows at it land on the body, no ability picks it, creatures do not seek it. Names above heads are `FalseName`, who falls for it is yours to decide.
- The wearer does not see it on themselves. Nothing is saved: it is off after a logout or a restart.

Used by the Fool's Take a Face, Give a Face and Dress up.

## Likeness: a mob with a player's face

The mob's own body is hidden, and a likeness of the player walks where it walks, looks where it looks and swings when it swings.

```java
LivingEntity face = Likeness.wear(mob, player);   // from now on; null if it could not be placed. A new face replaces the old
Likeness.faceOf(mob);                             // the likeness it wears now, or null
Likeness.bodyOf(entity);                          // the mob behind a likeness, or null when this is none
Likeness.takeOff(mob);                            // its own body is seen again
```

- The likeness is only a look (a vanilla `Mannequin`). No ability picks it or counts it as an enemy, arrows pass it by, and a player's blow at it lands on the mob, enchantments and all. `Spells.livingAround` does find it: skip it with `Likeness.bodyOf(one) != null` if that matters.
- What it holds and wears is a copy with no effect. Give the mob its own health, armor and damage.
- Use a mob as big as a person, or blows and arrows will seem to miss.
- It goes when the mob dies, vanishes or leaves the dimension. Not saved.
- Used by the Avatars of the Second Law Pathway (`SecondLawAvatars.java`). The Chaos Mist's Substitute Figurine has an older one of its own.

## HandPlace: where a held thing stands

`HandGear` hands a shape the pixels of the arm, and that arm is raised in third person and wildly turned in first person. `client/uniqueness/HandPlace` undoes both, for something that is HELD (a spindle, a staff, a lantern) rather than worn: it stands where you say, whichever arm holds it, and still goes along with every swing.

```java
HandPlace place = firstPerson
        ? HandPlace.inView(rightArm, slim, .70f, -.41f, -1.05f, .63f, HandPlace.Turn.standing(-20, 7, 7))   // blocks from your eye: right, up, toward you; size
        : HandPlace.upright(rightArm, slim, .35f, 8.7f, -2.55f, .84f, 7, 5);                                // pixels of the arm: out, down, front; size, lean, tip
place.at(point, into);              // a point of the thing (y down, front -z, 16 to a block) in the arm's pixels, for QuadMesh
place.along(dx, dy, dz, into);      // a direction (a face's normal)
```

- `upright`: "out" is to the outer side; the fist is 8 to 10 down the arm, its front at -2. `standing(yaw, tip, roll)`: a negative yaw turns it toward the middle of the screen, `tip` leans its top toward you.
- A left arm's is always the mirror of a right arm's; numbers are given for the right one.
- `Turn` has the small 3 x 3 helpers (`axisAngle`, `mul`, `back`, `apply`). Plain Java, no game classes: a shape that uses it can be tested and drawn without the game. `HandPlace.still()` is the thing standing alone, for tests.
- Used by The Fate Spindle (`SpindleShape.inHand`). The hourglass and the die still have their own.

## SandBody: someone made of sand

Everyone sees a creature or player as made of running grey sand: their own shape and movements stay, grains fall off. For a double shaped out of sand, a husk of ash, someone who turns to dust.

```java
SandBody.wear(mob, SandBody.Kind.HUSK);         // from now on, until it is taken off, crumbles or is gone. Ash, on any shape
SandBody.wear(face, SandBody.Kind.SELF);        // thinner over the face, laid out for a player's skin (Likeness.faceOf(mob))
SandBody.kindOf(entity);   SandBody.isSand(entity);
SandBody.takeOff(entity);                       // drawn as it is again
SandBody.crumble(entity, 26);                   // it falls in from the head down in 26 ticks and lies there as a heap
SandBody.crumble(entity, 22, 0xFFA8968A);       // ... in another colour
```

- Only a look. `crumble` does not remove the creature: call it just before you do, or as it dies. It works on anyone, dressed in sand or not: a figure of sand its size falls in and the body itself is not drawn for a second and a half.
- What it wears and holds is drawn as usual. Give a double no armour if it is to be all sand.
- Every client is reminded once a second and told at once when it begins to see the body. Kept with a creature that is saved; a player loses it with a logout.
- Its own model is drawn once more over itself with a half see-through texture, so it fits every creature with a living creature's renderer. Client side: `client/ClientSandBody`.
- Used by the Sand Selves and Sand Husks of The Last Hourglass.

## BlockAging: blocks that age and grow back

For decay, entropy, a hundred years in a minute. One table says what a block becomes as it ages, and everything goes back to what it was first.

```java
// in a field, every 2 ticks: up to 3 blocks somewhere within 48 blocks, found in 40 tries, for 5 minutes. Returns how many aged
BlockAging.sprinkle(caster, sl, center, 48, 3, 40, 6000, pos -> MyFx.flakes(sl, pos));

BlockAging.age(caster, sl, pos, 6000);          // this block, one stage. false: it does not age, or may not be changed
BlockAging.next(state);                         // what it would become, or null
BlockAging.isAged(sl, pos);   BlockAging.original(sl, pos);   BlockAging.restore(sl, pos);   BlockAging.restoreAll(sl);
BlockAging.becomes("stone", "cobblestone");     // one more line of the table, once, in a static block
BlockAging.chain("smooth_stone", "stone", "cobblestone", "gravel");
```

| Block | Ages into |
| --- | --- |
| Logs, stems, bamboo blocks | stripped |
| Planks | their slab: they sag |
| Stone, deepslate, granite, diorite, andesite, tuff | cobblestone (or its cobbled form), then gravel |
| Bricks of stone, deepslate, blackstone, nether brick | cracked, then rubble |
| Sandstone | sand |
| Iron blocks, iron bars | raw iron, copper-red bars |
| Copper that is not waxed | the next stage of its patina |
| Grass, podzol, moss | dirt, then coarse dirt |
| Crops, leaves, small flowers, short grass | back to seedlings, gone, dead bushes, dry grass |

- **The budget is yours, not the radius's.** `sprinkle` picks random places near the surface or near the height of the center and stops at `most`. A wider field changes more slowly and costs the same.
- **It grows back** when its time is up, when its chunk unloads and when the server stops. Ageing again starts the time over and still leads back to the first block. A whole block waits while somebody stands where it has to come back. Only a crash of the server can leave aged blocks behind.
- **What people change stays theirs.** Whatever is something else by then is left alone, and what a player placed less than a minute ago (`TOUCHED`) does not age.
- **Never** block entities, unbreakable blocks, doors, or a block whose change would let something fall, pop off or flow. Gravel that loses its hold turns back at once instead of falling.
- **Who may.** Nothing ages while the mobGriefing rule is off. Mobs also need `BeyonderMobRules.MOBS_CHANGE_BLOCKS`; players only age what they may build on. Pass `null` as the cause for the world itself, which asks nobody.

Used by the Second Law Pathway's Decline.

### Turning blocks into something of your own

`turn` is for ground that becomes what the table does not know. It has all the rules above and the same way back.

```java
BlockAging.turn(player, sl, pos, ash, 500);     // this block is 'ash' for 25 s. false: it may not be changed, or it is ash already
BlockAging.keep(sl, pos, 500);                  // it stays as it is for at least 25 s from now: call it while your field holds it
```

- **Pick a block that stays put.** Nothing that falls, and nothing that changes by itself: concrete powder turns hard in water and would then be somebody else's block. Dead coral blocks and tuff are safe.
- **What stands on it is your business.** Nothing pops off at once, but the next change beside it would do it. Turn a plant to air first and the ground after it, for the same time. They come back together: a plant whose ground is still something else brings that ground back first.
- **It refuses** water, sand or gravel with nothing under it, and a plant that should not be where it is, because none of them would come back.
- **Snow that fell** where a plant had gone is cleared away when the plant returns.

Used by the Ash Desert of The Last Hourglass (`AshDesert`).

## EatenBlocks: blocks that are gone for a while

Blocks vanish and come back as they were. For a few blocks or for a whole hill.

```java
EatenBlocks.sphere(player, sl, center, 12, 6000);         // everything within 12 blocks, back after 5 minutes. Returns how many
EatenBlocks.bowl(player, sl, ground, 24, 6, 8, 6000);     // a hollow: 6 deep in the middle, 2 at the rim, and what stands up to 8 above it
EatenBlocks.these(player, sl, blocks, middle, 200);        // exactly these: a shaft, a wall, any shape you work out
EatenBlocks.eat(player, sl, pos, 200);                    // one block, now. False: it stays

EatenBlocks.isEaten(sl, pos);     EatenBlocks.original(sl, pos);     // is it gone, and what stood there
EatenBlocks.restore(sl, pos);     EatenBlocks.restoreAll(sl);        // back before its time
```

`sphere` and `bowl` do not finish at once. They write down what stands there first, and then up to 1200 blocks go in a tick (`EATS_PER_TICK`), from the middle outward. 800 a tick come back, the lowest first (`RETURNS_PER_TICK`). A sphere of 12 is gone in 6 ticks.

| What | What happens to it |
|---|---|
| Chests, furnaces, signs, every block that holds something | Stays |
| Bedrock, barriers, portals: what cannot be broken | Stays |
| What a painting, an item frame or a leash hangs on | Stays, so that nothing of it drops and is lost |
| Water and lava | Gone, and back |
| What leans on the hole or lies above it | Stays as it is. Nothing drops, falls or flows until somebody changes a block next to it |
| Water that ran into the hole | Is replaced when the block returns |
| Sand that fell into the hole | Drops as an item |
| A returned block that somebody mines | Is settled: no restart brings it a second time |
| What a player built in the hole | Theirs. The block that stood there does not come back |
| A place where somebody stands | They are lifted up with the ground as it returns, so nobody is walled in down there. With no room above them, the block waits until they have left |

**Who may.** The mobGriefing rule, for mobs also `BeyonderMobRules.MOBS_CHANGE_BLOCKS`, for players spawn protection and adventure mode (the same as `BlockAging`). `null` as the first argument is the world itself. When nothing may change, `sphere` and `bowl` return 0: do your damage anyway.

**Nothing is lost.** The blocks are saved with the dimension (`eaten_blocks`), and on the disk before the first one goes. A server that stops or crashes brings them back when their time is up. If nobody is near then, they return as soon as the place is loaded. At most 60000 are gone at once in a dimension (`MOST`).

It has no look of its own, and it does not hurt or move anyone. Give friends a `FallGuard` when the ground goes from under them. `BlockAging` is the one for blocks that turn into others.

Used by Devour the Place (`TailDevourerDevouring`) and The Third Layer (`TailDevourerThirdLayer`).

## Weathering.wear: powers wear away

```java
Weathering.wear(sl, center, radius, owner -> Spells.isEnemy(caster, owner), 0.05f);   // each loses a twentieth of its whole time
```

It reaches every `Zone`, `Dome`, `Wall` and `Enclosure` whose owner passes the test, and every `ConjuredWeapon` and `ConjuredArmor` on such a one; what has no time limit does not wear. Call it once a second for a field. One kind alone: `Zone.wearNear(...)`, `ConjuredWeapon.wear(entity, share)` and so on. `ageNear(..., ticks)` takes a fixed number of ticks instead.

### Declining: what enemies made crumbles

The half of the Second Law Pathway's Decline that is about powers and fire, for a field of decay of your own. It gives no Rot and ages no blocks.

```java
Declining field = new Declining(caster, sl, (level, at) -> MyFx.crumbles(level, at));   // one for as long as the field lasts
field.second(24, 1f);                                                                   // once a second, within 24 blocks, at full strength
```

- Each second at strength 1, enemies' fields, domes, walls, enclosures, conjured gear, summons and absorption hearts lose a twentieth of all they had, and constructs a twentieth of their health. Half of that in purifying light.
- Whoever has burned for three seconds stops burning, enemy or not. So do burning blocks within 16 blocks, except on netherrack and where blocks may not change.
- While the same caster has Decline itself open it does nothing, so nothing wears twice. `Declining.Look` has a method for each look.

Used by the Ash Desert of The Last Hourglass.

### Tempo

How fast time runs for one body. At a third it still jumps as high as ever, only slowly.

```java
Tempo.apply(target, "my_pathway_slow", 1.0 / 3, 10);    // a third of its speed for half a second: call it again and again
Tempo.of(target);                                       // its speed now (1 = its own)
Tempo.remove(target, "my_pathway_slow");
```

- **Reasons never add up.** Every name is its own reason. The slowest counts, and only if nothing slows it the fastest does.
- **What it changes:** walking, flying, jumping, gravity and how fast it strikes. Not timers, effects or cooldowns; shots in the air are `ProjectileTempo`'s.
- For players and mobs. Nothing is saved. Between `SLOWEST` (0.05) and `FASTEST` (4).

Used by the Second Law Pathway's The River's Pace.

### InVain

The next things someone does begin, happen, and lead to nothing. They still swing, shoot, cast and pay for it.

```java
InVain.next(target, 3, 1200, one -> MyFx.nothing(one));   // the next 3 things within a minute; runs for each of them (may be null)
InVain.left(target);
InVain.end(target);
```

| One thing is | What becomes of it |
|---|---|
| a blow (a sweep is one) | it does not land |
| a shot (a volley is one) | it flies, and is gone where it hits |
| an ability that was paid for | for `WINDOW` (40) ticks nothing the caster does harms anyone, heals or strengthens them, and the `Zone`, `Dome`, summons or `Form` it brought are gone at once |

- What was under way before goes on: a shot in the air, a wound that bleeds, a field that stands.
- A move, a teleport or a hold that an ability brought is not taken back.
- Opening a menu costs nothing and is no thing. What a player pays for inside a menu is not counted either.

Used by the Second Law Pathway's Cut the Moment (No outcome).

### WhatHit: what a blow really was

Which ability, weapon or shot of its dealer a hit came from, and which **one** use of it. A field that burns ten times or a volley of nine arrows is one use, not ten or nine. For players and mobs.

```java
WhatHit.Use use = WhatHit.by(source, victim);      // in any damage event. null: nobody else is behind it
use.id();          // the same for the same thing: "cast/Justiciar/1", "blow/minecraft:iron_axe", "shot/minecraft:arrow"
use.name();        // for people: "Halt", "Iron Axe", "Arrow"
use.number();      // the same for all that one use does: remember it for "once per cast"
use.kind();        // ABILITY, POWER, BLOW, SHOT (below)
use.isAbility();   // ABILITY or POWER
use.caster();

WhatHit.now();     // the cast at work at this very moment (whose hold, whose effect is this?), or null
WhatHit.of(shot);  // the use a projectile in the air belongs to
```

| Kind | What it is |
|---|---|
| `ABILITY` | A Beyonder's cast, mob or player, and what it leaves behind |
| `POWER` | Other harm that is no plain weapon: a fireball, a beam, a boom, a thrown potion, a poison with somebody behind it |
| `BLOW` | By hand or weapon. The item in the hand is its id; all it strikes in one tick is one blow |
| `SHOT` | An arrow, a trident or a firework. All that is let go of in one tick is one shot |

- **A cast is followed** through its `Later` tasks (so every `Shot`, `Ray`, `Seeker` and `Later.repeat`), its `Zone`s and the projectiles and fangs it brings into the world.
- **What cannot be followed goes by its dealer.** An ability's strike is what they cast last within `CAST_WINDOW` (200 ticks). Other harm goes by its damage type, one use until it has paused for 2 seconds.
- **One use lasts `LASTS` (400) ticks at most.** A field that stands for a minute is a new use every 20 seconds.
- A blow held back with its own `DamageSource` (`FiledDamage`) is still the same use when it lands.
- For something of your own that ticks by itself: keep `WhatHit.now()` when it begins, then `WhatHit.during(use, () -> tick())`. For a cast that uses neither the keys, a wheel nor `MobCasting`: `WhatHit.during(WhatHit.cast(caster, "my/id", "My Power"), () -> ...)`.

**Example: the first hit of each cast hurts more, the rest does not.**

```java
WhatHit.Use use = WhatHit.by(event.getSource(), victim);                       // Map<UUID, Long> LAST
if (use != null && use.isAbility() && !Objects.equals(LAST.put(victim.getUUID(), use.number()), use.number())) event.setAmount(event.getAmount() * 2);
```

Used by `UseWard`, and through it by The Last Hourglass.

### UseWard: it does nothing to this one

One use of an ability or a weapon comes to nothing (or to less) on one creature, and works on everybody else as ever.

```java
UseWard.add(new UseWard.Ward() {                                               // once, in a static block or a setUp
    public boolean guards(LivingEntity victim) { return isMine(victim); }      // asked for every hit: keep it cheap
    public float through(LivingEntity victim, LivingEntity by, WhatHit.Use use) {
        return use.isAbility() && victim.getRandom().nextFloat() < 0.2f ? 0 : 1;   // asked ONCE for each use: 1 all, 0 nothing, 0.3 three tenths
    }
    public void reached(LivingEntity victim, LivingEntity by, WhatHit.Use use, float through) {}   // optional: once for each use that got to them
});

if (UseWard.refuses(target)) return;                                           // in a condition of your own, before it takes
```

| The answer | What happens |
|---|---|
| `0` | Damage is cancelled before any ward, dodge or shield is used up. A projectile flies on through them. Ice, pushes and harmful effects do not take, a root lasts one tick |
| `0`, a mob's cast at them alone | It does not happen at all, but it is paid for and cools down. "Alone": none of the mob's other enemies within `ALONE` (8) blocks of them |
| between | Damage, roots and harmful effects come to that share |

- Wards are asked in the order they were added, and their answers multiply. After a `0` nobody else is asked.
- **Held off too:** `Fear`, `Blind`, `Slumber`, `Disordered`, `AbilityLock`, `Bleeding`, `Weight`, `Decay`, `Corrosion`, `Deafened`, `Pallor`, `Madness` and `Shock`, through their immunity rules.
- **Not held off:** the mod's other conditions (`Vulnerable`, `Falter`, `Tempo`...) that a player's cast, or a mob's cast at several, lays on them. One line with `refuses` in that condition changes it.
- Damage that bypasses invulnerability always lands. Who is an enemy is for the ward to say.
- `InVain` is the other way round: whatever one creature does next fails, for everybody.

Used by The Last Hourglass's No Outcome and Obsolete.

### SpellSeal

One ability cannot be used for a while: one entry of one wheel. By what they cast before, for players and Beyonder mobs.

```java
Casts.Cast last = Casts.last(target);                     // what it cast last
if (last != null) SpellSeal.seal(target, last, 1200);     // false: this kind of cast cannot be sealed (a combo)
SpellSeal.canSeal(last);   SpellSeal.ticksLeft(target, last);   SpellSeal.unsealAll(target);
```

- A player who tries it is told how long it takes, and pays nothing.
- An ability that has a key of its own is sealed with `KeySeal`.
- Logging out does not help. Forgotten when the server stops.

Used by the Second Law Pathway's It Is Obsolete.

### Executions: who may be ended outright

One set of rules for every power that judges, so that no two of them disagree about bosses, players and the strong.

```java
Executions.mayJudge(judge, one)              // alive and an enemy: never a friend, a creative player or a spectator
Executions.stroke(judge, one, 80, .12f)      // 80 that nothing softens; a boss loses at most 12% of its full health
Executions.finish(judge, one, .1f, .04f)     // whoever is below 10% of their health (a boss: 4%) ends
Executions.end(judge, one, .3f)              // its end has come, whatever health it has; a boss loses 30%
Executions.isBelow(judge, one, .1f, .04f)    // would finish end it?
Executions.resisted(judge, one)              // 1, or 15% less for each Sequence it stands above the judge (0.4 at least)
Executions.justSaved(player)                 // something kept them from dying within the last second
```

The three that judge answer `SPARED` (may not be judged, or not below the line), `STRUCK` or `ENDED`.

| Who | What happens |
| --- | --- |
| An ordinary creature | dies as an execution kills (`Spells.execute`): no ward, shield or armor helps |
| A boss | never dies outright. `stroke` and `end` take their share at most and always leave it 1 health (`SLIVER`). Only `finish` ends one, when it is already below the boss's own line; pass 0 for "no boss, ever". One whose full health was cut down (a scar, `MaxHealthDrain`) is a boss still |
| A player | dies of an ordinary killing blow that nothing softens (`Spells.strikeWhole`), so every save is asked. For a second after one, `finish` leaves them alone: a totem leaves half a heart, and a second blow would make it worthless |
| One of a stronger Sequence | takes less from a `stroke` (and the boss's share shrinks), its line lies lower, and `end` costs it a share of its health instead of its life |
| A friend, a creative player, a spectator | nothing |

- A stroke is one blow. If you answer a blow with one, wait a tick (`Later`), or it lands inside the other.
- If a boss must not end by your own stroke, ask `finish` before it, not after.
- Held back by a `FiledDamage` it lands later as what it was, and is not judged again (a boss loses its share at most then too).

Used by The Fate Spindle: the Judge's blade, Blade of Fate and The Last Edict. Tests: `-PonlyTests=fate_spindle_judgement`.

### EternalEdictVoice: an end named by something else

The Eternal Edict of the Pathway of that name (list of whom, choice of an end, 30 seconds, waiting for one who can't be found, timers,
words and looks), spoken by an artifact or another power with a price and a strength of its own:

```java
static final EternalEdictVoice MINE = new EternalEdictVoice("my_edict") {        // once, in a static field; the id names its timers
    @Override protected int threads() { return 5; }                               // FateThreads that must be held of it
    @Override protected String refuses(ServerPlayer player) { return null; }      // why not now (null: go on)
    @Override protected boolean pays(ServerPlayer player, LivingEntity target, End end) { ... }   // the price, when an end is named
    @Override protected boolean kills(ServerPlayer player, LivingEntity target) { ... }           // what "it dies" means
    @Override protected int lasts(ServerPlayer player, LivingEntity target, int ticks) { ... }    // sleep, exile, service
    // also describe, undoes, and named / comes / undone for looks of its own beside the Pathway's
};
MINE.open(player, level);                    // the list; while an end is on its way: take the word back
MINE.speak(player, target, End.SLEEP);       // at once and for nothing. False: that one's end is already named
MINE.takeBack(player, "Why it is undone.");  MINE.hasten(player);  MINE.isSpoken(player);  MINE.spokenFor(player);
```

Each player has one end on its way for each voice. All voices share one record: a creature whose end was named by one voice can't be named by
another, nor by a second player's lent voice; whoever comes second is told so. `EternalEdictJudgement.OWN` is the Pathway's own. The
caster's death, logout and Sever's cut future undo every voice's; anything else (an artifact put away) is for you: call `takeBack`.
Used by The Fate Spindle's Last Edict (`SpindleLastEdict`).

### NaturalDeath

It was simply this one's time: old age, the end of a life's thread, the last page. There is no blow to stop, so no `DeathWard`, `Substitute`, totem or `DamageLink` helps. Only a power that starts a whole life over does: Reincarnation (Death, Wheel Of Fortune) and the Resurrection of the Fool's Mask.

```java
switch (NaturalDeath.die(target, caster, true)) {
    case DEAD   -> ...      // it is gone; 'caster' has the credit for it
    case REBORN -> ...      // it started over
    case SPARED -> ...      // it cannot die at all (creative, a spectator, a training dummy)
}
NaturalDeath.die(target, null, false);                    // nobody's work, and not even a new life is allowed
NaturalDeath.addRebirth(dying -> MyPhoenix.rises(dying)); // once, in a static block: it raises them itself and says true
```

- A `DeathWard` that is a rebirth and not a save is armed under the name `NaturalDeath.REBIRTH` (`DeathWard.armWhen` with an ability name). Unnamed wards of a Death or Wheel Of Fortune Beyonder count as their Reincarnation.
- To kill someone who fights back, use `Spells.execute` or `Spells.strikeThrough`. This is for the rare death that is nobody's blow.

Used by the Second Law Pathway's Old Age.

## OneWay: nothing is undone

For an arrow of time, a wound that never closes, a death that is final. You say whom it holds; the rest is done.

```java
OneWay.addRule(new OneWay.Rule() {                                             // once, in a static block or a setUp
    public boolean holds(LivingEntity entity) { return isInMyField(entity); }  // asked often: keep it cheap
    public boolean yields(LivingEntity entity, LivingEntity to) { return false; }  // optional: a power of the same rank gets through
    public void refused(LivingEntity entity) { MyFx.no(entity); }              // optional: its look, once a second at most
});

OneWay.holds(entity)                    // is it held now
Healing.transfer(entity, 6)             // health that MOVED to it from others: nothing was undone, so it stays
if (OneWay.stops(entity, by)) return;   // in your own power that turns something back (a rewind, a loop, a renewal). by: whose power, or null
```

| What | How it is stopped |
| --- | --- |
| Healing, totems, `Rot.purify`, a harmful effect taken off (milk too) | Refused when it is tried |
| Health or absorption put back, Rot lowered, harmful effects wiped by a power that asks nobody | Put right within a tick |
| Any second life, `DeathWard`, sealed ward or stand-in that cancels the death | They die on the next tick, wherever they are by then |

- **It is for everyone it holds,** friends and the caster too. Creative players and spectators are never held, and /kill dummies stay alive.
- **A place is only kept if the power asks.** A rewind that moves somebody back still moves them unless it calls `stops` first.
- **Not covered:** endless effects (gear puts them on and takes them off), fire going out, new shields and domes that are cast afresh, and damage that is prevented instead of undone.

Used by the Second Law Pathway's The Arrow.

## Captives: in, but not out

A circle on the ground. Whatever steps into it stays in it: it walks, eats and fights as always, but at the edge it is put back. Nothing hurts it. What the circle is for is yours to do.

```java
Captives circle = Captives.at(ground, 2)            // its middle on the ground, and how far it reaches (blocks)
        .cap(6)                                     // how many it holds (default 6)
        .lasts(36000)                               // ticks it stays (default 6000)
        .height(3)                                  // how far above the ground it still catches someone (default 3)
        .only(one -> one instanceof Animal)         // who, of all it could catch (default: any)
        .players()                                  // players too (default: never)
        .onCatch(one -> ...)                        // it has stepped in
        .onKept(one -> ...)                         // it wanted to walk out: once a second at most
        .onLetGo(one -> ...)                        // it is free again (not when it died in there)
        .onBeat(100, here -> MyFx.circle(here.level(), here.center(), here.count(), here.id()))   // the look
        .onEnd((here, why) -> ...)                  // once: TIME, CLOSED, OWNER_GONE or UNLOADED
        .open(player, sl, "my_class_circle");
```

Every part after `at(...)` is optional. Whoever stands in it when it opens is caught at once.

| Ask | |
|---|---|
| `circle.inside()` | its captives that are alive and in the world now |
| `circle.count()`, `ticksLeft()`, `center()`, `covers(spot)`, `isOpen()` | `count` includes those whose chunk is asleep |
| `Captives.of(player, "my_class_circle")` | every circle of theirs under that name, the oldest first, in any world |
| `Captives.isCaptive(one)`, `Captives.holding(one)` | is it held, and by which circle |

| Let go | |
|---|---|
| `circle.close()`, `Captives.closeAll(player, "my_class_circle")` | the circle is over |
| `Captives.letGo(one)` | only this one. Move it out in the same tick, or it is caught again |

- **Who is caught:** living creatures, but not the owner, their side (`Spells.isFriend`) or armor stands. One creature is in one circle at a time.
- **When it is let go:** the time is up, the circle is closed, the owner leaves the game (a mob: dies or is gone), or some power carried it more than `LOST` blocks (16) past the edge. The owner may die, change world or walk away: the circle waits.
- **It cannot teleport out:** a captive counts as held (`Root`, `TELEPORT`). A power of your own that swaps places with one calls `Captives.letGo(one)` first and moves it with `Teleport.of(one).ignoringTeleportRoots()`.
- **It does not despawn,** so a monster is still there when its owner comes back.
- **What it costs:** nothing while its chunk is asleep, else one small search every `LOOK_EVERY` ticks. `onBeat` rests too while nobody is near.
- There is no limit to how many one owner has. Ask `Captives.of(owner, name).size()` before you open another.
- Kept in memory only: a restart lets everyone go. It draws nothing.

**Example: a pen that feeds its owner,** three at most, one heart a second from everything in it:

```java
static AbilityWheel.Result pen(ServerPlayer player, ServerLevel sl) {
    if (Captives.of(player, PEN).size() >= 3) return refuse(player, "You have three already.");
    Captives.at(Spells.aimGround(player, sl, 16), 3).lasts(1200)
            .onBeat(20, here -> {
                for (LivingEntity one : here.inside()) {
                    Spells.strike(player, one, 2);
                    player.heal(1);
                }
            })
            .open(player, sl, PEN);
    return AbilityWheel.Result.DONE;
}
```

Different from its neighbours: `Zone` does something to whoever stands in it and lets them walk out, `Enclosure` closes a space with a shell and keeps out as well as in, `Trap` springs once.

Used by the Chaos Primogenitor Pathway for its Magic Circles (`PrimogenitorLands`).

## HeldShield: a body held before you

A creature or a player grabbed and carried in front of whoever holds it, wherever they turn. Blows, shots, blasts and abilities that come from there hit it instead. For a hostage, a living shield, a jaw that does not let go, a giant that picks people up. Players and mobs can stand on both ends.

```java
HeldShield.of(target)
        .lasts(80)                                       // let go after 4 seconds (the default)
        .tearsFree(target instanceof Player ? 40 : 1000) // it gets loose by itself, if that is sooner (default: never)
        .onTake((held, from) -> MyFx.sparks(held, from)) // it has just taken a blow for its holder; 'from' is where that came from
        .onEnd((held, how) -> ...)                       // once: RELEASED, THROWN, TORN_FREE, DIED or LOST
        .hold(player, sl);                               // false: it cannot be held, and nothing has happened

HeldShield.heldBy(player);        HeldShield.holderOf(target);       // null: nobody
HeldShield.ticksLeft(player);     HeldShield.canHold(player, target);
HeldShield.release(player);                                          // sets it down
HeldShield.throwHeld(player, 8, (body, struck, at) -> ...);          // 8 blocks where the holder looks; false: they hold nobody
```

**A whole ability.** Grab with the first press, throw with the second:

```java
static AbilityWheel.Result grab(ServerPlayer player, ServerLevel sl) {
    if (HeldShield.throwHeld(player, 8, (body, struck, at) -> {
        Spells.strike(player, body, 5);
        if (struck != null) Spells.strike(player, struck, 5);        // the enemy it came down on
    })) return AbilityWheel.Result.FREE;                             // the throw belongs to the grab
    LivingEntity target = Spells.aimEnemy(player, sl, 3);
    return target != null && HeldShield.of(target).hold(player, sl) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
}
```

| It takes | It does not take |
|---|---|
| Everything whose source stands within 75 degrees of where the holder looks (level): blows, shots, explosions, `Spells.strike` | What comes from behind, or from nowhere: poison, fire, a fall |
| Shots, by the way they fly, not by where the shooter is now | What pierces shields: `Spells.strikeThrough`, `strikeTrue`, `/kill`, `CertainDamage` |

Good to know:

- **One body for each holder.** Grabbing another one sets the first down.
- While it is held it can do nothing (a root on everything that belongs to this class alone, so letting go ends no other root). Whoever becomes immune to roots in the middle of it is `TORN_FREE`.
- **It cannot hold** a boss (`Spells.isBoss`), whoever `Spells.addMoveImmunity` or `Root.addImmunity` protects, somebody who is held already, or its own vehicle.
- Where there is no room (a wall right in front) it is drawn closer, and stays where it is when there is none at all. More than 4 blocks from its holder it is `LOST`.
- A thrown body flies in a low arc and comes down on the first enemy of the thrower it touches, before a wall, or at the end. It takes no fall damage; what the landing does is yours.
- No range, no damage, no look and no Sequence: check the reach yourself, and draw it (`PrimogenitorFx.shieldHeld`).
- Kept in memory only.

Used by Human Shield (`PrimogenitorVillain`, Chaos Primogenitor).

## HidesIn: inside a block of a kind

Somebody steps into a block and is gone. They look out of it, hang still, and can go over into another block of the same kind, however far. For players and mobs.

```java
private static final HidesIn STONE = HidesIn.blocks("my_pathway_stone", state -> state.is(BlockTags.BASE_STONE_OVERWORLD))    // once, in a static field
        .castsFromInside("stone_walk")                        // wheel entries that do not bring them out: the one that does all this
        .onIn((who, sl, at) -> MyFx.sinksIn(who, sl, at))     // also when they go from one into the next
        .everySecond((who, sl, at) -> Healing.apply(who, 2))
        .onOut((who, sl, at, why) -> MyFx.stepsOut(who, sl, at));

static AbilityWheel.Result stoneWalk(ServerPlayer player, ServerLevel sl) {
    BlockPos in = STONE.where(player), aimed = STONE.aimed(player, sl, in == null ? 6 : 32);
    if (in == null) return aimed != null && STONE.enter(player, sl, aimed) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
    if (aimed != null && !aimed.closerThan(in, 2.5)) STONE.enter(player, sl, aimed);        // over there
    else STONE.leave(player);                                                              // or out
    return AbilityWheel.Result.FREE;
}
```

| Call | What it does |
|---|---|
| `aimed(who, sl, range)` | The block of this kind under the crosshair, or one right beside where it ends. `null`: none |
| `enter(who, sl, at)` | In, or over from the one they are in. `false`: no room before it, a `TELEPORT` root, a Decree against `CONCEALMENT`, the wrong kind of block |
| `enter(who, sl, at, () -> stillThere())` | Something that is no block (a `combat/Wall`, a statue). It holds them for as long as that says true |
| `where(who)`, `isIn(who)`, `leave(who)` | For this kind |
| `HidesIn.anywhere(who)` | In a block of any kind |

**What brings them out** (`Why`): `LEFT` (`leave`, a logout), `JUMPED` (a jump), `ACTED` (an attack, any cast that is not in `castsFromInside`, whatever ends `Concealment`), `PULLED` (carried more than 2 blocks away), `GONE` (the block was broken, burned or changed), `DIED`.

- There is no time limit. The answer to it is an axe: whoever breaks the block has them.
- The body waits unseen right in front of the block, so the view stays free. It cannot walk, use items or place blocks.
- No price, no look, no sound. For a moment after they are out a fall does not hurt them.
- Not saved: whoever logs out stands in front of the block when they are back.

Used by Merge with Wood of the Chaos Primogenitor Pathway (`PrimogenitorBestow.mergeWithWood`), which also goes into the hedge of its Gardener and into a tree with a seed.

## Offspring: it takes after another and grows up

`Marionette` lends you a creature, `Hostel` carries one along. `Offspring` makes a new one: small at first, like the one it takes after, and yours until it falls.

```java
static final Offspring.Kind CHILD = Offspring.kind("my_pathway_child")
        .born(0.4f, 1200)                        // at 40% of its size, health and strength, grown after 60 seconds
        .takes(0.75f, 0.75f)                     // grown: this share of the other one's health and damage
        .most(parent -> 60)                      // and never more health than this
        .weaker(2)                               // a Beyonder's child: the same Pathway, two Sequences weaker (9 at the weakest)
        .belongs(parent -> isMine(parent))       // when this stops being true they go; those that are kept wait
        .every(100, (child, sl) -> MyFx.sprig(child.body(), sl))
        .onGrown((child, sl) -> ...)
        .onStruck((child, by, sl) -> ...)        // 'by' is null when nobody did it
        .onFall((child, by, sl) -> ...)
        .register();

Mob one = Offspring.born(player, host, sl, feet, CHILD);      // 'host' may just have died. Null: nothing can take after that, or it could not stand there
```

| What it takes after | What it is |
|---|---|
| A mob | the same type, with its colour, breed, profession and a copy of what it wears |
| A Beyonder mob | the same, and a Beyonder that casts. Also when that mob is dying at this moment |
| A player | a figure with their face (`Likeness`) and their Pathway. `.figure(type, (child, face) -> ...)` says which mob is under it and what the face wears |
| Nobody | `Offspring.born(parent, EntityTypes.WOLF, 20, 5, "Thornling", sl, feet, CHILD)`: a type and its numbers when grown. `child.mark()` tells such ones apart |

`Offspring.adopt(parent, mob, CHILD)` makes a creature that is there already their child, as it is and grown up.

**Asking and telling.**

```java
for (Offspring.Child child : Offspring.of(player, CHILD)) ...     // body() is null while it is on its way to its parent
Offspring.get(entity)   Offspring.isChildOf(entity, player)
child.age()   child.isGrown()   child.strength()   child.health()   child.maxHealth()   child.label()
Offspring.growUp(child)   Offspring.age(child, 200)
Offspring.order(child, Offspring.Order.STAY)                      // FIGHT, GUARD or STAY
Offspring.rename(child, "Pip")   Offspring.letGo(child)
Offspring.keep(child, true)                                       // for good
```

**Whoever is kept** is written down with the player and stands beside them again, as old, as hurt and by the same name, after their death and when they come back into the game. The others vanish when their parent dies or leaves. All of them come along into another dimension, and one that is left more than 32 blocks behind catches up (not one that was told to stay).

**Good to know.** They fight as summons do (`Marionette.summon`), drop nothing, and are friends to their parent's friends. A blow by its attributes is as strong as its age makes it; its shots and spells are scaled the same way. How many somebody may have is not asked here: count `Offspring.of(...)` before you make one. What another power takes whole (devoured, bottled) does not come back.

## Reserve: a second pool

For a Pathway whose abilities cost something besides spirituality. Say once what it is like; it is then counted, shown, saved and drained by itself.

```java
static final Reserve BLOOD = Reserve.of("my_pathway_blood")
        .cap(who -> isMine(who, 7) ? 60 : 0)                              // 0: this one has no such pool, and sees no counter
        .counter("Blood", 0x8E1B2B, "my_pathway/blood")                   // word, colour, picture (textures/gui/, "" for none)
        .pictures("my_pathway/blood_full", "my_pathway/blood_low", 0.2)   // at the cap, and at a fifth of it or less
        .restsAt(0.5, 60)                                                 // out of a fight it falls to half of the cap, a full one within a minute
        .bloodPays(3, 4)                                                  // empty: 1 health for every 3 missing, never the last 4 health
        .register();
```

| Call | What it does |
|---|---|
| `give(who, 12.5f)`, `set(who, 30)` | never over the cap; nothing for whoever has no pool |
| `amount(who)`, `cap(who)`, `share(who)` | `share` is 0 to 1 |
| `lacks(who, 20)` | `""`, or why they cannot pay it. Made for `AbilityWheel.needs(...)` |
| `pay(who, 20)` | the pool first, then blood. All of it, or `false` and nothing is taken |
| `drain(who, 5)` | up to 5 out of the pool alone, and says how much it was |
| `Reserve.inFight(who)` | a blow between them and a foe in the last 8 seconds (`FIGHT_TICKS`) |
| `Reserve.fights(player)` | makes it count as a fight, for a blow of their servant's |

**A whole wheel with it.** The entry is greyed out with the reason when it cannot be paid, and pays when it went off:

```java
static final AbilityWheel SPELLS = AbilityWheel.create("my_spells", "Spells")
        .entry("lance", "ability_menus/my_pathway/lance", "Lance", 7, 200, 0, MyPathway::lance)
        .description("A lance of blood. Costs 12 Blood.")
        .needs(player -> BLOOD.lacks(player, 12))
        .onCast((player, sl, entry) -> { if (entry.key().equals("lance")) BLOOD.pay(player, 12); });
```

**What fills it** is the ability's to say: call `give` where it happens (a blow, a kill, a prayer). What comes or goes by itself every second is `.perSecond(...)`:

```java
.perSecond(who -> Reserve.inFight(who) ? -0.2 : 0)       // a hunger: a point every 5 seconds of a fight
.perSecond(who -> who.isInWater() ? 2 : 0)               // a tide
```

**By the Sequence.** `restsAt` also takes a rule instead of a number, asked every second. With 1 the pool never falls, so a high Sequence can gain what a low one loses:

```java
.restsAt(who -> sequenceOf(who) <= 4 ? 1 : 0.5, 60)
.perSecond(who -> sequenceOf(who) <= 4 ? 1 : 0)
```

**Good to know.** Without `bloodPays` an empty pool simply refuses. `onBlood((who, health) -> ...)` is for the look of a payment in blood. It lasts through logging out and through the End; death empties it, unless `keepsThroughDeath()`. Creative players pay nothing. A mob can have one when `cap` gives it one, but nothing comes or goes by itself for it.

## StandsOn: dead, but still on their feet

Lent to somebody for a while. The blow that should kill them does not: they stand at half a heart, nothing brings them down, and they can fight, walk and cast. Healed in that time they live, else they die of what killed them. For players and mobs.

```java
StandsOn.lend(friend, "my_pathway_last_stand", 1200, 100)     // within a minute: 5 more seconds once they should die
        .shows("You should be dead", 0xD9EE7A)                // a clock by the hotbar while they stand
        .onStand(one -> MyFx.stands(one))                     // the blow that should have killed them
        .onLive(one -> MyFx.breathes(one))                    // somebody healed them
        .onFall(one -> MyFx.falls(one));                      // nobody did: right before they die

StandsOn.isReady(entity)   StandsOn.isStanding(entity)   StandsOn.ticksLeft(entity)   StandsOn.nameOf(entity)
StandsOn.end(entity)                                          // taken away. Whoever stands already falls now
```

**What heals them.** Any healing spell (`Healing.apply`), or `StandsOn.WORTH` (a heart) or more at once: a potion, a golden heart. The slow healing of a full stomach and of Regeneration does nothing, or everybody who had eaten would live.

**A whole ability.** A battle cry after which nobody falls for 8 seconds without a last word:

```java
static AbilityWheel.Result notYet(ServerPlayer player, ServerLevel sl) {
    for (LivingEntity friend : Spells.alliesAround(player, sl, player.position(), 12))
        StandsOn.lend(friend, "my_pathway_not_yet", 160, 60).shows("Not yet", 0xFF5533);
    return AbilityWheel.Result.DONE;
}
```

- **Order.** A `DeathWard` is asked first, and then this one is kept. When the time is up they really die: that death can be answered by a ward or another save like any other, and it is the kill of whoever struck the blow.
- `/kill`, the void, `Spells.strikeThrough` and a Decree against `RESURRECTION` kill at once, also while they stand.
- Lending again replaces the old one (not while they stand). It is used up by the first death.
- A player who logs out while standing stands for the whole time when they come back. The rest is not saved.
- It draws nothing. Neighbours: [`DeathWard`](#deathward) (saves at once), [`Lingering`](#lingering-a-death-that-takes-a-while) (a spirit that comes back), [`Owed`](#owed-a-calm-that-has-its-price) (no blow is felt now, a part is paid later).

Used by Surgery of the Chaos Primogenitor Pathway (`PrimogenitorBestow.makeWhole`).

## LiveLooks: shapes the client builds every frame

A `ModelFx` is a model that plays for a while. Some things are no model: cloth that hangs back when somebody runs, hair, a river that bends with a look, a sentence sewn into the air. Sent as models again and again they jerk, and they cost a packet each time. A **live look** is drawn by the client alone, anew in every frame. The server only says that it is there.

`LiveLooks` (client) draws them and `LiveMesh` (plain Java) is what you draw into.

```java
// client setup, once (FMLClientSetupEvent)
LiveLooks.add(new LiveLooks.Look() {
    public boolean isShown() { return !MINE.isEmpty(); }              // while this is false it costs nothing
    public void tick(ClientLevel level) { ... }                       // 20 times a second: springs, timers. Forget what belongs to another level
    public void draw(LiveLooks.Frame frame) {                         // every frame
        LiveMesh cloth = frame.solid(TEXTURE), water = frame.soft(TEXTURE), light = frame.glow(TEXTURE);
        Vec3 at = entity.getPosition(frame.partialTick);
        cloth.light(packedLight).push().move(at.x - frame.camera.x, at.y - frame.camera.y, at.z - frame.camera.z).turnY(-yaw);
        cloth.grid(rows, columns);                                    // now +z is ahead, +y up, -x to the right
        for (...) cloth.point(row, column, x, y, z, u, v, argb);      // rows downward, columns left to right as its front is looked at
        cloth.sheet(false, LiveMesh.FRONT | LiveMesh.BACK);           // true: a tube, its last column stands where its first does
        cloth.pop();
    }
});
```

| Mesh | How it is drawn |
|---|---|
| `solid` | lit like a mob (`mesh.light(packed)`), hides what is behind it. A spot fainter than a tenth is a hole |
| `soft` | see-through, always as bright as you colour it, hides nothing |
| `glow` | light added on top |

| Shape | Use |
|---|---|
| `grid`, `point`, `sheet` | cloth, skin, hair, water. The shading comes from the shape by itself |
| `strand(n)`, `knot(i, x, y, z, width, argb)`, `sew(u0, v0, u1, v1)` | a thread, always broadside to the viewer |
| `disc(x, y, z, size, ...)` | a square that faces the viewer. With `behind` it is pushed away from them and looks as large as before: light round something solid, without the hard line where it would cut through it |
| `push`, `move`, `turnX/Y/Z`, `size`, `apply`, `pop`, `where` | the place all of it stands in, like a `PoseStack` |
| `LiveMesh.sin`, `cos`, `smooth`, `lerp`, `mix`, `tint` | quick numbers and colours. A cloth asks for a thousand sines a frame |

**Worn or held.** In a `RenderLayer`, or in `RenderHandEvent` for the bearer's own view, keep one `LiveLooks.Worn` for each wearer:

```java
worn.begin(pose, light);                    // empty meshes, standing where the pose does (an arm's: blocks, y down)
draw(worn.solid, worn.soft, worn.glow);
worn.submit(collector, 1);
```

In the bearer's own view `HandGear.bareArm(pose, right, slim, equip, swing)` goes to the bare arm (or to gear on it) and `FirstPersonSwing.toMainHandItem(...)` to the item in the main hand, both swings and all.

**Good to know.**

- **One picture for all of it.** Each texture is a draw call of its own in each of the three ways, so put everything of one look into one png.
- **Fades in `solid` hide too.** A see-through solid face still hides what is drawn behind it later. Let hair grow out from under other hair, don't let it fade in.
- **The server's part** is one small packet when something changes, and once more in `PlayerEvent.StartTracking` for whoever comes later. `SpindleAround` with `SpindleAroundPacket` (how it stands) and `SpindleMomentPacket` (what just happened) is made to be copied.
- **Keep it off the aim.** `frame.isOwnView(entity)` is true for the viewer's own body in first person. Thin out what stands near a camera.
- **Draw it without the game.** `LiveMesh` and everything that only fills it need no Minecraft: `tools/model_gen/fate_spindle/ladies_preview.py` runs the real classes and draws the pictures with the game's light and sorting, and `tools/tests/FateSpindleLadiesTest.java` tests them.
- A look that throws is switched off for the session and says so once in the log.

Used by The Fate Spindle: the three women, the small river, the laws in the air and the Judge's blade (`client/fate_spindle/SpindleBearers`, `BladeLook`).

## Hatchery: an egg to come back from

`DeathWard` saves somebody on the spot, `Lingering` lets them come back after a while. `Hatchery` ties the way back to a thing in the world that can be found and broken.

```java
static final Hatchery EGG = Hatchery.of("my_pathway_egg")          // once, in a static field
        .health(40)                                                // what it takes to break it
        .lasts(12000)                                              // it waits ten minutes
        .hatchesIn(100).returnsWith(0.5f)                          // five seconds after the death, with half their health
        .waits("Hatching", 0xD9EE7A)                               // the clock by the hotbar meanwhile
        .onShown(egg -> MyFx.egg(egg.level(), egg.position(), egg.cracked(), egg.id()))    // every 5 seconds, and when it was struck
        .onStirs((egg, who) -> ...)                                // its owner has died
        .onHatched((egg, who) -> ...)                              // and stands beside it
        .onGone(egg -> ...)                                        // broken, too old, or replaced
        .register();

EGG.lay(player, friend, sl, feet);                                 // for a friend, or (player, player, ...) for oneself. Null: it cannot lie there

@SubscribeEvent(priority = Priority.LOW)                           // after the saves that should go first
public static boolean onMyDeath(LivingDeathEvent event) {
    return !event.getEntity().level().isClientSide() && EGG.takes(event.getEntity(), event.getSource());
}
```

| Question | Answer |
|---|---|
| How many | One of a kind for each person. A new one replaces the old one, wherever it lay |
| From how far | Any distance, and out of another dimension. Its place is loaded for the hatching |
| Between death and hatching | Its owner is a spirit nobody sees or touches (`Lingering`) |
| Broken in that time | They are really dead |
| Who can break it | Everybody but the one who laid it, its owner and their friends |
| What it does not save from | What `DeathSaves` refuses: /kill, the void, a strike that no ward stops, a Decree against resurrection |

**Asking.** `EGG.of(friend)`, `EGG.laidBy(player)`, `EGG.remove(egg)`, `Hatchery.isEgg(entity)`; of an egg `health()`, `cracked()` (0 to 1), `ticksLeft()`, `isStirring()`, `whoseName()`, `level()`, `position()`, `body()`.

**Good to know.** It has no look of its own: what takes the blows is a hidden body about as big as a barrel. For `BodyKind` it is a `CONSTRUCT`, so nothing takes root in it or feeds on it. Mobs can lay and hatch as players do. It is not saved: a restart forgets every egg, and whoever was on the way then comes back where they fell.

## Scenery: a place that looks different

For a wilderness somebody unfolds, a dream, a town as it was the night it burned. The world stays as it is: only what the players' games are told changes. So nothing can be lost or duplicated, nothing drops, and mobs and redstone know nothing of it. (Real blocks that change and come back: `BlockAging`, `EatenBlocks`. For one player's eyes only: `Illusions`.)

First the look, in a constant:

```java
private static final Scenery.Look ASH = Scenery.look()
        .ground(Blocks.CALCITE, Blocks.DIORITE)                  // earth, grass, sand, gravel, snow. Several blocks: they lie in patches
        .stone(Blocks.TUFF)                                      // natural stone of all three worlds, and the ore in it
        .wood(Blocks.BONE_BLOCK).leaves(Blocks.PALE_OAK_LEAVES)
        .plants(Blocks.DEAD_BUSH, Blocks.AIR)                    // what small grows there. AIR: gone
        .grows(0.02f, Blocks.DEAD_BUSH)                          // new ones on bare ground, two in a hundred blocks
        .turns(state -> state.is(Blocks.BRICKS), Blocks.CRACKED_STONE_BRICKS)      // anything else. The first line that fits a block counts
        .biome("circle_of_inevitability:paramita_wilderness")    // the sky, the water and the tint of grass and leaves
        .fog(0xC9C5BC, 18, 60);                                  // clear for 18 blocks, nothing left at 60: the world outside is lost in it
```

Then the place:

```java
Scenery.at(ASH, caster.position(), 32).lasts(800).open(caster, sl, "my_pathway_ash");
Scenery.close(caster, "my_pathway_ash");       // before its time
```

| Call | What it does |
|---|---|
| `.height(20)`, `.depth(8)` | How far up and down it reaches. By default as far as to the sides |
| `.seenBy(player -> ...)` | Who sees it. By default everybody inside |
| `place.seen(pos)` | What stands there for those who see it (for a test, or an effect that should match) |
| `place.isSeenBy(player)`, `covers(at)`, `ticksLeft()`, `end()`, `Scenery.isOpen`, `find` | As the names say |

**What may turn into what.** Only blocks that are the same to the touch: the same collision shape, the same water in them, as fast to walk on, and both or neither to climb. A slab does not become a full block, grass does not become ice, and water stays water (its colour is the biome's). A line of the recipe that would break this is passed over for that block, so a recipe cannot go wrong. Chests, signs and everything else that holds something stay as they are. Ask yourself with `Scenery.sameToTheTouch(real, seen)`.

**The sky.** The biome is an ordinary one, sent to the players' games only. For a new one copy a file in `data/circle_of_inevitability/worldgen/biome/paramita_*.json` and change its colours: no world is ever made with it. An id that nobody has written changes nothing.

**What it costs.** It spreads from the middle outward, a chunk each tick: about 1 second for a radius of 32, 3 seconds for 48. Each player is sent two chunks a tick and gets three back a tick when it ends (`PAINTS_PER_TICK`, `SENDS_PER_TICK`, `RETURNS_PER_TICK`). 64 blocks is the most.

**It holds.** A block that really changes, a block somebody clicks, a chunk that is sent again, a player who walks in, dies or joins: all of them see the picture again a few ticks later.

Not in it: digging takes as long as the real block does, a plant that is only a picture still catches the crosshair (so let few grow), and it neither holds nor hides anybody.

## Seclusion: a world of its own

```java
Seclusion.at(center, 32).lasts(800).open(caster, sl, "my_pathway_place");
Seclusion.isApart(one, other);                       // does the edge of any such place lie between them
Seclusion.covers(caster, "my_pathway_place", at);    Seclusion.isOpen(caster, name);    Seclusion.close(caster, name);
```

Anybody can walk over the edge, both ways, and belongs to the side they are on. Across it:

| | |
|---|---|
| Blows, shots, spells | do nothing (only the void and /kill) |
| Aiming, `Spells.isEnemy`, `Zone` | find nobody on the other side |
| Mobs | forget whoever they were hunting |
| Shots in the air | end at the edge |
| Bodies, armour, names, worn models | are not drawn for the other side |

It holds for friends as well. It has no look: put a `Scenery` with the same size under it. Particles and sounds do go across it, and blocks can be changed from both sides. If somebody should not be able to leave: `Enclosure` or `Dome`.

**A whole ability.** A dream that takes whoever stands near into itself for 20 seconds:

```java
static AbilityWheel.Result dream(ServerPlayer player, ServerLevel sl) {
    Scenery.at(DREAM, player.position(), 24).lasts(400).open(player, sl, "my_pathway_dream");
    Seclusion.at(player.position(), 24).lasts(400).open(player, sl, "my_pathway_dream");
    return AbilityWheel.Result.DONE;
}
```

Both end by themselves when their owner dies, leaves or changes world. Neither is saved. Used by the Chaos Primogenitor's Paramita (`PrimogenitorParamita`).

**Only for those you name.** A hidden half of a place, while everybody else walks through the empty one:

```java
Seclusion half = Seclusion.at(spot, 6).of(friends).silent().lasts(600);   // they are apart from everybody else, wherever those stand
half.follows(caster).knownTo(one -> ...).unmapped();                       // walks along; who may cross it all the same; maps stay blank there
half.open(caster, sl, "my_pathway_hidden");
half.join(one);    half.drop(one);    half.has(one);    Seclusion.find(caster, name);
Scenery.at(Scenery.look().nothing(), spot, 24).depth(0).seenBy(one -> !half.has(one)).open(caster, sl, "gone");   // and what is built there is not seen
```

The Door Pathway's Conceal a Place (`door_pathway/Concealing`) is the example.

## Pocket and Transplant: places outside of the world

```java
BlockPos middle = Pocket.of(server, "my_room/" + player.getUUID());    // always the same place for that name
ServerLevel pockets = Pocket.level(server);                            // a world of air under the stars, saved like any other
Pocket.at(level, spot);                                                // the name of the pocket somebody stands in, or null

Transplant.of(sl, spot, pockets, middle, 12)                           // a ball of 12 blocks here for the ball there
        .takes(one -> one != caster).onDone(() -> ...).start(caster);  // false: they may not change blocks here
Transplant.of(pockets, middle, sl, crater, 12).fillsOnly(pos -> true).start(null);   // only into air
```

A pocket is empty: build its floor, and put back whoever falls out. A `Transplant` waits until everybody who lives in both places has been read from the disk, then changes some thousand blocks a tick. Note what belongs to it in `onDone`: a server that stops before it has begun forgets it. The game tests' server does not know the world of pockets and uses the End, far out. Examples: `door_pathway/Rooms` and `Globes`.

## Coach: a vehicle with seats

`RidingMount` is a beast with a body for one rider. `Coach` is a vehicle for several, without a body: the ability draws a model on it.

A new make is one line in `mount/Mounts.java`, because its box and its seats belong to the entity type:

```java
//                                              speed  step climbs turns   width height health   the seats: x to its left, y up, z to the front
public static final Coach.Make SLED = coach("bone_sled", new Coach.Drive(0.45, 1.2, 0, 10), 1.6F, 1.8F, 60,
        new Vec3(0, 0.8, 0.5), new Vec3(0, 0.8, -0.5));
```

`speed` is the movement speed attribute (the fastest horse has 0.34, the carriage 0.5), `climbs` how many blocks a tick it goes up a wall (0: not at all), `turns` how many degrees a tick it follows the driver's view.

```java
Coach sled = Coach.call(player, sl, Mounts.SLED);                          // it stands there and they sit in it. null: no room
if (sled == null) return AbilityWheel.Result.REFUSED;
sled.guests(one -> Spells.isFriend(player, one))                           // who may get in with a right-click
    .runsOver(0.2, one -> Spells.isEnemy(player, one), one -> Spells.strike(player, one, 14))      // from that speed on, each once a second
    .looks(10, (coach, speed) -> MyFx.sled(coach, sl, 20, speed))          // now, and every 10 ticks
    .waits(400)                                                            // stands empty for 20 seconds, then it is gone
    .onEnd(coach -> MyFx.gone(sl, coach.position()));
```

- Whoever sits in the first seat drives. When they get out, the next one has the reins.
- A mob can call one as well: it is driven at whoever that mob is fighting.
- It has health and can be destroyed, but not by those who may ride it. Nobody in it takes a fall. It floats over water.
- `sled.drivesOff()` ends it. It also ends when its owner dies, logs out or changes world. It is never saved.

Used by the Chaos Primogenitor's Carriage (`PrimogenitorCarriage`).

## BornAttack: an attack comes to life

What an attack becomes goes by what it was.

| The attack | What is born |
|---|---|
| A shot (arrow, trident, potion) | It stops in the air for half a second, turns round and follows whoever sent it for 5 seconds |
| An ability whose name says no element | The same, as a model of yours (`thrown`). Without a model it is a creature of force |
| A flame, bolt, beam, blast or other magic | A small creature of that element. Its health is the damage the attack would have done, its blow a quarter of that (2 to 12) |
| A blow with a weapon, a claw, a fist | It does not land, and the attacker takes it |

```java
private static final BornAttack BORN = BornAttack.named("my_class_born")
        .lives(200)                                          // ticks a creature stays (default 200)
        .most(8)                                             // creatures one owner has at once, the oldest goes (default 8)
        .thrown(MY_MODEL)                                    // the look of an ability that hunts its caster (optional)
        .strikes((owner, target, damage) -> ...)             // how a bite and a thrown ability hurt (default Spells.strike)
        .onBorn((owner, by, sl, at, rgb) -> MyFx.eye(sl, at, rgb))       // once for each attack; 'by' may be null
        .onCreature((creature, sl, element, ticks) -> MyFx.body(...))    // its look: the body under it cannot be seen
        .onBite((attacker, sl) -> MyFx.bites(attacker));
```

| Call | When |
|---|---|
| `BORN.bear(victim, event.getSource(), event.getAmount())` | in `LivingAttackEvent`. True: cancel it |
| `BORN.whenever(one -> isAwake(one))` | once, in a static block: shots are born as they arrive, also those that only splash |
| `BornAttack.elementOf(creature)` | `fire lightning frost dark light force`, or `""` |

- **What still lands:** falls, standing in fire, poison and hunger, `/kill`, thorns, a strike that pierces every ward, a friend's blow, a shot that was sent back once already, and harm that is an echo (`PassedOn`).
- **No loops:** what it does is an echo itself. Two who both have it never throw one attack back and forth.
- **A beam is one attack:** ten hits of one cast make one creature that grows with each of them (`WhatHit`).
- What comes along with the attack in that tick (a harmful effect, a push) does not come through.
- An element is one line in `BornAttack.ELEMENTS`: its id, colour, which of `Maw`'s elements it takes in, and what its touch does.

**Example: a mirror that wakes for five seconds:**

```java
private static final PlayerSet AWAKE = PlayerSet.untilLogout();
private static final BornAttack MIRROR = BornAttack.named("mirror").most(4);
static { MIRROR.whenever(AWAKE::has); }

@SubscribeEvent
public static boolean onMirrorStruck(LivingAttackEvent event) {
    return AWAKE.has(event.getEntity()) && MIRROR.bear(event.getEntity(), event.getSource(), event.getAmount());
}
```

Different from its neighbours: `Maw` swallows what flies and tells you what it was, `Graft` sends a shot straight back once, `UseWard` makes one use come to nothing.

Used by the Chaos Primogenitor Pathway for The Attack Lives and the form of Sequence 0 (`PrimogenitorSin`).

## Unborn: younger, step by step

Every step makes a creature smaller and its blows weaker, and a Beyonder loses the abilities of its highest Sequence, then of the next. What stands at the end is yours to say.

```java
boolean began = Unborn.steps(5, 40)                 // five steps, one every 2 seconds
        .smaller(1 / 6f)                            // each takes this share of its size (default a sixth)
        .weaker(0.15f)                              // and of its damage (default 0.15)
        .keepsAbilities()                           // a Beyonder loses none (default: a Sequence each step)
        .bossesToo()                                // a boss goes all the way (default: it stops halfway)
        .asLong(one -> caster.isAlive())            // asked every tick: false breaks it off
        .comesBack(60, 20)                          // after the last step: 3 seconds later one step back every second (default: all at once)
        .onStep((one, step) -> ...)                 // 1 to 5
        .onUnborn(one -> ...)                       // the last step is done
        .onHalfway(one -> ...)                      // a boss is itself again
        .onBroken(one -> ...)                       // it was broken off
        .begin(target);                             // false: it is growing younger already
```

| Ask | |
|---|---|
| `Unborn.isGoing(one)` | is it growing younger, or coming back |
| `Unborn.step(one)` | how many steps younger it is now, 0 for everybody else |
| `Unborn.end(one)` | it is itself again, at once and without a word |

- **It all comes back exactly.** The size is an attribute that is never saved. Weakness and seals are laid for two seconds and laid again while it lasts, so a death, a logout or a crash leaves nothing behind.
- **What is sealed:** keys (`KeySeal`) and single wheel entries (`SpellSeal`) of its Pathway, by the Sequence each one needs. Seals of somebody else that last longer are left alone. Passives stay.
- **Bosses** (`Spells.isBoss`) are themselves again after half of the time; what that costs them is for `onHalfway`.
- It has no look, does no damage, and does not take anybody out of the world.

**Example: a potion of youth,** a third smaller for ten seconds, and nothing else:

```java
Unborn.steps(1, 1).smaller(1 / 3f).weaker(0).keepsAbilities().bossesToo().comesBack(200, 1).begin(drinker);
```

Different from its neighbours: `Toy` makes something small at once and for a set time, `GiantForm` makes a form with reach and madness, `Devoured` takes one ability for good.

Used by the Chaos Primogenitor Pathway for Unborn (`PrimogenitorUnborn`), which makes an egg of what is left.

### LooseItem: an item nobody holds

Any item, drawn as itself (a sword of any mod, with its glint), wherever you move it. It is only a picture: nobody can pick it up, hit it or stand on it, and the item itself stays where it is.

```java
LooseItem sword = LooseItem.show(sl, one.getMainHandItem(), hand, look, 1f, 240);   // its middle at 'hand', its tip along 'look', a block long, for 12 seconds
sword.to(at, way);                          // it glides there: call it every 2 or 3 ticks
sword.at();   sword.way();                  // where it is, where its tip points
sword.isThere();                            // its time is not over yet
sword.body();                               // the entity that carries it: for a look that goes along with it
sword.end();                                // before its time
```

| | |
|---|---|
| The stack | is copied. Change, take or drop yours as you like |
| Its size | 1 is a block long. 1.3 looks right for a sword that fights |
| Swords and tools | point ahead with their tip, and lean over a little, so that nobody sees them only from their edge |
| When it ends | after its ticks, with `end()`, or with its chunk. It is never saved with the world |

**A whole ability.** Their weapon flies round them for 10 seconds and strikes whoever is near:

```java
static AbilityWheel.Result byItself(ServerPlayer player, ServerLevel sl) {
    ItemStack held = player.getMainHandItem();
    if (held.isEmpty()) return AbilityWheel.Result.REFUSED;
    LooseItem sword = LooseItem.show(sl, held, player.getEyePosition(), player.getLookAngle(), 1.3f, 200);
    Later.repeat(sl, 2, 200, tick -> {
        if (!sword.isThere() || !player.isAlive()) return false;
        double turn = Math.toRadians(tick * 12);
        Vec3 out = new Vec3(Math.cos(turn), 0, Math.sin(turn));
        sword.to(player.position().add(out.scale(1.6)).add(0, 1.2, 0), out.cross(new Vec3(0, -1, 0)));      // its tip goes first
        if (tick % 20 == 0) for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), 3)) {
            Spells.strike(player, one, 8f);
            break;
        }
        return true;
    }, sword::end);
    return AbilityWheel.Result.DONE;
}
```

Used by the Chaos Primogenitor Pathway: a weapon with a will of its own.

## Disorder, Entropy and things that go wrong

Anybody can have the Black Emperor's two meters, whichever Pathway gives them (`blasphemy_slate/beyonder_characteristics/black_emperor`).

```java
DisorderMeter.seed(player, target);             // 5 Disorder over 15 seconds
DisorderMeter.add(player, target, 2);           // at once; at 20 they are destroyed
EntropyMeter.add(player, target, 30);           // at 100 as well
Loopholes.open(target, player);                 // a Black Emperor's next blow goes through it
Misfires.add("sneezes", "You sneeze.").from(5).on(Misfires.On.BLOW).does(m -> true);    // once, in a static block
```

Four small hooks came with it, for any Pathway. Register each once, in a static block:

| Hook | For |
|---|---|
| `AbilityWheel.addTwist((player, sl, wheel, wanted) -> ...)` | A player's cast comes to nothing (return null) or is another entry. It is paid for all the same |
| `wheel.again(player, entry)` | An entry happens once more, late or twice: no price, no checks, nothing remembered |
| `Spells.addFarAim((caster, sl) -> ...)` | Somebody `aimEnemy` finds though they are out of sight or reach |
| `Information.addMisreading((reader, target) -> ...)` | This reader learns nothing from this target now |
| `Suppression.addExemption(player -> ...)` | Every sealed artifact's downsides pass this player by |

## Asked: a question that waits

A line in the chat with [Answer] on it. A click, or `/beyonder answer`, opens the list of everything that still waits. For a prayer, an offer, anything that happens while they fight.

```java
Asked.of("Dana", 1200)                                        // about whom; it waits a minute
        .option("icons/calm", "Calm", "Free", you -> ...)     // icon, name, second line, what happens
        .option("icons/yourself", "Yourself", "8000", you -> ...)
        .ask(player, Component.literal("Dana prays to you."));
Asked.drop(player, "Dana");      Asked.waiting(player);      Asked.answer(player, "Dana", "Calm");
```

One answer settles a question, and a newer one about the same replaces it. Used by Darkness (Prayers, Nobody copies you).

## Rules of one line

Register each once, in a static block. They came with the Permissions of Darkness and work for any Pathway or artifact.

| Rule | For |
|---|---|
| `Slumber.addDurationScale(one -> 2)` | How long they sleep, whatever put them to sleep |
| `Slumber.addDeepSleep((sleeper, by) -> ...)` | A blow of 'by' does not wake them |
| `Leaning.addLuckless(one -> ...)` | No chance of theirs comes true, unless it is certain |
| `Spells.addNoRegen(one -> ...)` | Their spirituality does not come back by itself, players and creatures |
| `Spells.addSpendListener((who, amount) -> ...)` | Hears of all spirituality that is spent |
| `MobSpirituality.addRegenScale(one -> .5)` | How fast a creature gets its spirituality back |
| `Information.addFailedListener((reader, target) -> ...)` | Somebody has tried to learn something about this target and learnt nothing |
| `MobSpirituality.addCostScale(one -> 2)` | What a creature pays (for players: `Spells.addCostScale`) |
| `EntitySight.addHidden((viewer, target) -> ...)` | No outline shows them to this viewer |
| `FogVeil.addClearSight(player -> ...)` | No fog of the mod in front of their eyes |
| `Written.addRule((text, writer, server) -> text)` | The last word on what is written: chat, signs, books, names |
| `Likeness.addListener((mob, player) -> ...)` | Somebody makes an image of a player |
| `Passages.addDelay(door -> 20)` | A passage carries nobody in its first ticks |
| `ErrorPathway.addTheftListener((thief, from) -> ...)` | An ability has been stolen |

## FiveEyes and Lies: who is fooled

Two rules of the [Fool](pathways/fool_pathway/FOOL.md) that anything else may use, a sealed artifact for instance.

```java
FiveEyes.fallsFor(fool, victim, "my_trick");   // one eye closes, once in 3 seconds for the same trick
FiveEyes.shut(fool, victim, 2);                // two close at once
FiveEyes.of(victim)      FiveEyes.stares(victim)      FiveEyes.open(victim, 1)
Lies.of(fool, level, spot, "my_lie")           // something false in the world; whoever believes it makes it true
        .whenTrue(...).every(...).put();
```
