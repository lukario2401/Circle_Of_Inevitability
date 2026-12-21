# The Mist Sphere: how it looks and sounds

Part 9 of the Chaos Mist Uniqueness (`/mnt/project-files/chaos-mist/CONTRACT.md`). Everything here is looks: nothing
hurts, moves or changes anyone. Preview sheet: `tools/model_gen/chaos_mist/preview.py` (see below).

## The sphere

**In either hand** (first and third person, everyone sees it): a clear glass sphere with pale white fog shifting
inside, held in the fingers and floating a little up and down in them (`client/chaos_mist/ChaosMistSphere`, built on the
shared `HandGear`, `steady()`). The shape is `client/chaos_mist/SphereShape` (plain Java):

| Layer | What it is |
| --- | --- |
| Glass | A thin shell drawn twice: its outside (faint, a few soft streaks) and its far wall seen from inside, so it reads as round glass |
| Veil | A slightly smaller shell of patchy mist turning slowly about a tilted axis, so the fog against the glass always moves |
| Fog | 4 lumps with an empty Gray bar, up to 8 with a full one; each drifts on its own slow path, swells, thins and draws out into a wisp; each is three nested faint shells, so it reads as soft fog, never a ball. No lump ever pokes through the glass |
| Heart | A small pale glow in the middle that breathes; bigger and brighter the fuller the bar |
| Highlights | A bright spot up front on the left and a faint rim light low at the back (drawn full bright) |

How it looks follows its holder: **Gray** (more fog, a bigger heart, the fog turning from pale white to pearl gray),
**the Vortex** (the fog races, 4x) and **white mist** (it churns, 2.2x). At 60 Gray and more thin wisps leak out of the
hand; in the Vortex mist pours off it. The server paints these onto the stack once a second and at once when mist form or
the Vortex starts or ends (`ChaosMistLook`: custom_model_data float 0 = Gray shown in steps of 10, flags 0/1 = Vortex /
mist, colours 0/1 = fog / heart), so every player sees the same sphere.

**Inventory and hotbar:** an animated icon (24 frames, the fog turning inside the glass). **Dropped, item frames, mobs:**
a glass orb (a cube whose faces are glass discs) with three crossed fog planes inside, the fog animated and tinted with
the stack's fog colour (`items/chaos_mist.json` picks the icon for `gui`, the orb everywhere else). **HUD:**
`textures/gui/chaos_mist/sphere.png`, one frame of the icon at 32 x 32.

Assets: `tools/model_gen/chaos_mist/sphere.py` (the in-hand texture, the icon, the orb, the HUD icon, the item models).
Checks without the game: `tools/tests/ChaosMistSphereTest.java` (javac line in its header).

## In the world (ChaosMistFx)

| Moment | Look | Sound |
| --- | --- | --- |
| Under the Table: an offer | Coins (a valuable item) or paper float from your hand to the mob | `offer` |
| A deal struck (Contracts.onMade) | A wax seal pressed with the scales rises over the mob: white for a truce, blue for a hire, gold for a bribe | `deal` |
| Refused | A dull puff of smoke over it | `refused` |
| Kept to term (onKept) | Warm glints rise off it, a little mist drifts to you | `kept` |
| Breach (onBroken) | Shadows boil up round you, a shackle snaps, the seal cracks and falls | `breach` |
| Swindled (onSwindled) | The coins vanish into smoke | `swindled` |
| Bound to you | A slow pale shimmer on every creature you have a deal with (only you see it) | |
| The Gray Ledger opens | | `ledger` (only you) |
| A favour called in | A soft line from each helper to you for 1.5 s | `favour` |
| The Gray bar fills | The sphere's heart flares | `gray_full` (only you) |
| Overseer's Protection hits back (part 3: `bounce`) | Glass splinters fly at the attacker | `bounce` |
| The barrier stops a Beyonder (part 3: `barrier`) | A shell of white flashes round you | `barrier` |
| A weak mob calms (part 3: `pacified`) | A faint white puff over it | `pacify` (quiet) |
| Accused (Accusation) | The scales and a verdict over it | `accuse`, higher with each stack |
| Guilty (Guilt.onChange) | A gray sigil (a diamond with an open eye under the scales' beam) turns over its head, one per stack, red at 3; everyone sees it | |
| Shifting Blame | A smear of mist from you to the one who takes the hit | `blame` |
| A guilty Beyonder's power turns back | Mist folds in on the caster | `backfire` |
| White mist (MistForm) | Your body is not drawn at all (body, armour, what you hold) on any client; a white cloud the shape of a body drifts with you. In your own view your hands are gone, a pale wash breathes over the world and mist curls round your feet. Going in and coming out: a rush of mist; reforming draws a trail from where the mist began | `mist_form`, `mist_reform` |
| Uncertainty: a blow that never happened | Ripples round you; your own view shivers for half a second | `uncertain` |
| An arrow loses its way | A puff of mist where it turned | `arrow_bend` |
| A crit fizzles | Dull smoke where it landed | `fizzle` |
| The Vortex woven (VortexWeb.onWoven) | Mist spirals out over the web and a ring races across it; while it stands, fine pale threads join every creature in it to its two nearest, a faint one runs from you to its middle and mist turns round its middle | `vortex_weave` |
| A hit shared by the web (DamageWeb) | A bright pulse runs from the one hit to every other member (at most every 5 ticks) | `vortex_share` |
| A blink inside it | Mist bursts at both ends; a white flash fades from your view | `vortex_blink` |
| The web unravels | The mist scatters | `vortex_end` |
| Brokering: the first pick (part 8: `brokerMarked`) | A small gray ring under it for 5 s | `broker_mark` |
| Brokered (part 8: `brokered`) | A stitched gray line with a faint red heart joins the two while they fight, a puff of mist like a handshake between them | `broker` |

Parts 3 (Overseer's Protection, Pacifying Aura) and 8 (brokering) call these themselves:

```java
ChaosMistFx.bounce(player, attacker);          // a normal mob's hit bounced back
ChaosMistFx.barrier(player, attacker);         // the barrier stopped a Beyonder's hit
ChaosMistFx.pacified(mob);                     // once, when it calms (not every tick)
ChaosMistFx.brokerMarked(player, a);           // the first double-tap
ChaosMistFx.brokered(player, a, b, ticks);     // the second: the line lasts 'ticks' or until Hooks.BROKERED says no
ChaosMistFx.Hooks.BROKERED = Brokering::fighting;   // in ChaosMistWiring, part 8's section
```

Every other moment is heard through the parts' own listeners (`ChaosMistFx.connect()`, from `ChaosMistWiring`, part
9's section) or a one-line call where it happens. `MistForm.SERVER_PARTICLES` is switched off there: the white cloud
replaces MistForm's plain puffs and breeze sounds.

`ChaosMistFx.Hooks` reads the other parts (`GRAY`, `MIST`, `VORTEX`, `VORTEX_MEMBERS`, `GUILT`, `BOUND`, `BROKERED`);
a hook that throws counts as "nothing to show" and is logged once.

Client side: `client/chaos_mist/ClientMistForms` (hides mist bodies through MistForm's own sync, your hands, the wash,
the shiver and the flash; `ChaosMistFxPacket` carries the shiver and the flash).

## Sounds

26 events `chaos_mist.<name>`, all made from scratch by `tools/model_gen/chaos_mist/sounds.py` (numpy and ffmpeg only):
glass and mist for the sphere, coins and paper for deals, a low murmur of voices for the shadows of a broken deal, a
gavel's tap for Accusation, taut threads for the Vortex, a chime run backwards for Uncertainty. Registered in
`ModSounds.CHAOS_MIST`, subtitled in `lang/en_us.json`. `bounce` and `vortex_share` have two variants each.

## Models

`models/model_fx/chaos_mist/guilt_mark.json` and `contract_seal.json` (two crossed planes each, textures near white so
`.color()` tints them), made by `tools/model_gen/chaos_mist/fx.py`.

## Previews and tests

```text
javac -d /tmp/sphere-dump src/main/java/net/lukario/circleofinevitability/client/uniqueness/QuadMesh.java \
    src/main/java/net/lukario/circleofinevitability/client/chaos_mist/SphereShape.java tools/model_gen/chaos_mist/SphereDump.java
python3 tools/model_gen/chaos_mist/preview.py /tmp/sphere-dump sphere.png
```

Game tests `chaos_mist_look_*` (`-PonlyTests=chaos_mist_look`): the stack's paint, colours, following the bar, every
sound registered, the web's threads, and every look taking nulls and real creatures without throwing.
