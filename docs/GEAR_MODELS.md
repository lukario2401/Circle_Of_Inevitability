# Gear models: revolvers, backpacks, what is worn on the back

Everything you can see and hear of the revolvers, the backpacks and the accessories panel is made by scripts in `tools/model_gen/gear/`.
Change a number, run the script, build. Needs python3 with numpy and Pillow; the sounds also need ffmpeg.

| What | Script | What it writes |
|---|---|---|
| Revolvers | `revolver.py` | item models and textures, `gear/revolver_N.mesh.json` (the gun in moving parts, drawn in the hand) |
| Backpacks | `backpack.py` | item models and textures, `accessory/backpack_N.worn.json` (the pack on a back) |
| Special bullets | `bullets.py` | item models (some with animated textures), `models/model_fx/gear/bullet_<name>.json` (thrown by hand), 32x32 pictures for lists |
| Plain bullet, gold ring, panel, slot | `small_things.py` | item model, `textures/gui/sprites/accessories/` |
| Smoke, ghosts, tracers, bullet holes | `fx.py` | `textures/particle/fx/gear/`, `models/model_fx/gear/` |
| Sounds | `sounds.py` | `sounds/gear/*.ogg`, their entries in `sounds.json` and subtitles |

`revolver.py --look folder`, `backpack.py --look folder`, `fx.py --look file.png` and `sounds.py --look file.png` draw pictures of the result without
the game; `film.py out.png 3 0,1,2,4,8 0:fire` draws a shot or a reload frame by frame.

## A new revolver tier

1. `revolver.py`: copy a line in `TIERS` (metals, grip, barrel length, colours of the fire) and run it.
2. `sounds.py`: a line in `SHOTS` and one in `SOUNDS`, run it. `fx.py`: a line in `TIERS`, run it.
3. `client/revolver/RevolverLooks.LOOKS`: its colours and how large its smoke is. `RevolverMotion.FEELS`: how hard it kicks.
4. The item itself: see the code of `RevolverItem`.

## A new special bullet

1. `item/ModItems`: `bullet("my_bullet", "my", () -> MyBullets::effect)`, where `effect(shooter, level, at, target)` is what happens where it lands
   (`item/revolver/SpecialBullet`). It is in the creative tabs by itself.
2. Its id in the item tag `revolver_ammo`, its name and tooltip in `en_us.json`.
3. `bullets.py`: a function that builds it on `cartridge(...)` and a line in `SPECIAL`, run it. `t` runs from 0 to 1 through its animation.
4. `revolver.py`: a line in `BULLETS` (the colour of its tip and base in the cylinder, and of its fire), run it.
5. `client/revolver/RevolverLooks.BULLETS`: a line under the item's name with the colours of its flash, tracer and smoke.

Without steps 4 and 5 it works too; it just looks like the tier's own in the gun. Something that is no `SpecialBullet` can be ammo as well: the tag, and
`RevolverRound` on its item class.

| Special bullet | Whose it is in the book | What it does |
|---|---|---|
| Life-Drinking, Implosion, Impregnating, Poison, Putrid, Weakening, Deprivation | A Broker's connections (Jebus Lata, Circle of Inevitability chapters 715 and 716) | `chaos_mist/ChaosMistPathwayBullets` |

The books have others that belong to other Pathways and are not in the mod: Error (Deceit, Parasite, Deprivation, Aging), Fool (Control Spirit), Sun
(Purifying, Exorcism), Twilight Giant (Demon Hunting).

## Something new on the back (a quiver, a scroll case)

Give the item a file `assets/circle_of_inevitability/accessory/<item id>.worn.json` and it shows on the player, no code. `backpack.py` shows how to
build one: y = 0 is the hips, 12 the shoulders, z = 0 the wearer's back. Parts with these names move by themselves (`client/gear/WornGear`):
`straps` (widen over armor), `lantern` and `charm` (swing with the steps), `flap` (bounces on a run), `mote_0`, `mote_1`... (float).

## A slot for another kind of accessory

`small_things.py` has the faint outline of each slot in `OUTLINES`: add one drawn in characters, run it, and use the picture as that slot's icon.

## Something else held in the hand with moving parts

`gear_kit.py` builds shapes out of boxes, prisms and strips with painted metal, wood and leather, and writes them with their moving parts.
`client/gear/GearMesh` reads that file: `mesh.pose().turn("drum", 0, 0, 60).hide("round_2")`. `client/revolver/RevolverClient` shows how to hang it on
the hand through `client/uniqueness/HandGear`.
