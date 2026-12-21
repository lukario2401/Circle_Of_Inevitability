# Weave the Vortex (the Mist Sphere, part 6)

The Mist Sphere's last resort: with a full Gray bar, sneak + R ties every enemy around you into one web of mist. What
hurts one of them hurts all of them, and inside the web you are mist yourself, stepping from one side of it to the
other with R.

## Playing it

| | |
|---|---|
| Key | Sneak + R with an enemy within 24 blocks (with none, sneak + R opens the Gray Ledger instead). From the multi-Uniqueness chooser, clicking the sphere always opens the Ledger |
| Cost | The whole Gray bar, and it must be full (100) |
| Who is tied in | Every enemy within 24 blocks, nearest first, at most 16: monsters, mobs hunting you, players not on your team. A mob you have a deal with (truce, bribe, hire) is never tied in |
| How long | 20 s with the sphere in either hand; 10 s when it is only carried |
| Shared damage | A hit on any one of them is cut up evenly over all of them, the shares adding up to 20% more than the hit (10% carried). Hit one zombie of four for 10: each of the four loses 3. Kills from the shares are yours |
| You are mist | While you stand inside the web, blows and shots from anything tied into it pass through you. Anything outside it still hits you |
| Blink (tap R) | Behind the tied enemy under your crosshair, else where you look (up to 32 blocks), never past the web's edge. 0.5 s between blinks, no Gray |
| It ends early | When you go 6 blocks past its edge (the web reaches 28 blocks from where you wove it), when every enemy in it is dead, when you die, log out or change dimension, or when the sphere leaves you |
| Its price | The Hungry Mist (downside 4, part 10): the web eats your hunger while it stands, and each blink a little more |

A second sneak + R while a web stands does nothing and costs nothing (one web at a time).

## Numbers (ChaosMistTuning, part 6 section)

| Field | Default | What |
|---|---|---|
| `VORTEX_COST` | 100 | Gray needed; the whole bar is taken |
| `VORTEX_SECONDS` | 20 | How long it holds in hand (carried: x `CARRIED_POWER`, 0.5) |
| `VORTEX_BONUS` | 0.20 | How much bigger a split hit is in all (carried: x 0.5) |
| `VORTEX_MAX_MEMBERS` | 16 (default) | Most enemies tied in, nearest first |
| `VORTEX_SNEAK_RANGE` | 24 (part 1) | Reach of the weave, and of "an enemy near" for sneak + R |
| `VORTEX_EDGE` | 4 (default) | The web reaches this far past the reach: blinks land within 28 blocks of where it was woven |
| `VORTEX_LEAVE_GRACE` | 6 (default) | Going this far past the edge ends it |
| `VORTEX_BLINK_RANGE` | 32 (default) | Farthest blink |
| `VORTEX_BLINK_COOLDOWN` | 10 ticks (default) | Between two blinks |
| `VORTEX_MIST_DODGE` | 1 (default) | Chance a hit from the web passes through you inside it |
| `VORTEX_SYNC_TICKS` | 10 | How often the client hears who is in the web |

## Code map

| Class | What |
|---|---|
| `status/DamageWeb` | The shared helper that splits the hits (docs/SPELL_KIT.md, DamageWeb) |
| `chaos_mist/ChaosMistVortex` | Weaving (`weave`), blinking (`blink`, `blinkTarget`), the mist (`fromTheWeb`, the attack event), early ends (`check`, `end`), the client sync. `Hooks.leaveOut` (part 2 sets `Contracts::isBound`), `Hooks.mistOn` / `mistOff` (the White Mist look, for part 5's MistForm) |
| `chaos_mist/VortexWeb` | What other parts read: `isWoven(e)`, `active(player)`, `members(player)`, `ownerOf(e)`, `holding(e)`, `inside(player)`, `of(player)` (center, radius, start, end, blinks, the DamageWeb), listeners `onWoven`, `onEnded` (with why), `onBlink` |
| `chaos_mist/VortexWebPacket` | Server to client: a bearer's entity id, the tied ids, ticks left, center and radius |
| `client/chaos_mist/ClientVortexWeb` | The client's copy: `isWoven(id)`, `ownerOf(id)`, `webs()`, `mine()` (part 9 draws the threads from it) |
| `chaos_mist/ChaosMistVortexGameTests` | `-PonlyTests=chaos_mist_vortex` |

Wiring (ChaosMistWiring, part 6): `ChaosMistKeys.Hooks.inVortex = VortexWeb::active`, `blink = ChaosMistVortex::blink`,
`vortex = ChaosMistVortex::weave`, `ChaosMistVortex.Hooks.leaveOut = Contracts::isBound`.
