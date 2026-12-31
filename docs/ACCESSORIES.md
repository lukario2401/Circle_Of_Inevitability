# Accessories, backpacks and revolvers

## The accessory slots

Every player has accessory slots next to the armour. A gold ring over the off hand slot of the inventory (survival and
creative) shows them in a panel left of the chestplate slot; another click hides them. They are real inventory slots: drag,
shift click, saved with the player, dropped at death unless the inventory is kept, and other players see what is worn.

| File | What it is |
| --- | --- |
| `item/accessory/Accessories` | The list of slots, and `worn(player, slot)` / `wear(...)`. Start here. |
| `item/accessory/AccessoryType` | One slot. Its tag, empty picture and name follow from its id. |
| `item/accessory/Accessory` | Optional interface: what an item does while worn. |
| `item/accessory/AccessoryEvents` | Ticks, put on / taken off, syncing to other players. |
| `client/accessory/AccessoryPanel` | The ring and the panel. Its size follows from the number of slots. |
| `client/mixin/Accessory*Mixin` | The slots in the inventory menu, saving, dropping, the creative inventory. |

### Another item for the back slot

1. Add its id to `data/circle_of_inevitability/tags/item/accessory/back.json`. It can be worn now.
2. If it does something while worn, let its class implement `Accessory`:

```java
public final class LanternBelt extends Item implements Accessory {
    @Override public void wornTick(ServerPlayer player, ItemStack stack) { ... }     // every tick
    @Override public void onEquipped(ServerPlayer player, ItemStack stack) { ... }   // put on, or joined wearing it
    @Override public void onUnequipped(ServerPlayer player, ItemStack stack) { ... } // taken off
    @Override public boolean hasUse() { return true; }                               // the accessory key (I), right click on its slot
    @Override public void use(ServerPlayer player, ItemStack stack) { ... }
}
```

The key uses the first worn accessory that has a use.

### The belt

The `belt` slot holds a revolver (tag `accessory/belt`; anything added there works the same). The belt key (R) puts it into the empty main hand
and back (`item/accessory/Belt`). R is also the Uniqueness key: `client/accessory/BeltKeyClient` says who gets which press. A right click on the slot
opens the gun's cylinder. It hangs by its handle at the side of the main hand (`client/gear/BeltGear`, model `tools/model_gen/gear/gun_belt.py`).

### Hiding what is worn

The two buttons under the slots choose what this player sees: their own accessories, and those of other players. Saved with the player
(`AccessoryContainer.isHidden`). Anything that draws an accessory asks `client/accessory/AccessoryLooks.shown(wearer)` first.

### Another slot (a ring, a mask...)

1. In `Accessories`: `public static final AccessoryType RING = AccessoryType.of("ring");` and add it to `SLOTS`.
2. `data/circle_of_inevitability/tags/item/accessory/ring.json`: the items that fit.
3. `textures/gui/sprites/accessories/slot_ring.png`: 16 x 16, the faint picture of the empty slot.
4. `accessory.circle_of_inevitability.ring` in `lang/en_us.json`: its name.

Slots are saved by id, so adding or reordering them never mixes up what players wear. Do not rename the id of a slot players
already use: what they wear in it would be gone.

## Backpacks (`item/backpack`)

`backpack_1` to `backpack_3`: 18, 36 and 54 slots. What is inside is saved on the item, and upgrading at a smithing table
keeps it. No backpack, shulker box or the like goes into a backpack. `BackpackItem.takeOneFromWorn(player, wanted)` takes
an item out of the worn one, also while it is open: use it for anything that should find its supplies there.

Another tier: its rows in `BackpackItem.ROWS`, its name, item model and worn model, a recipe, and its id in the tag `accessory/back`.

## Revolvers (`item/revolver`)

`revolver_1` to `revolver_3`. All numbers are in `RevolverItem.TIERS`:

| Tier | Damage | Rounds | Ticks between shots | Range | Ticks per round loaded |
| --- | --- | --- | --- | --- | --- |
| 1 | 8 | 6 | 10 | 32 | 8 |
| 2 | 12 | 6 | 8 | 48 | 6 |
| 3 | 18 | 6 | 6 | 64 | 4 |

Right click fires, sneak + right click (or an empty gun) reloads. Bullets come from the inventory, then from the worn backpack.
By hand: right click the gun in the inventory to open its cylinder (`CylinderMenu`), one bullet for each chamber, fired from 1 on;
the "Order" button there sets which bullet each chamber should get at a reload (`ReloadOrder`; every item in `revolver_ammo` is listed by itself);
or right click the gun with bullets on the cursor to put one in behind the others. Another item that opens like this or like the
backpack: extend `item/OpenItemMenu`, which locks the opened item in its place and shuts when it is gone.
Bullets in the off hand are loaded first, so holding a kind there chooses it; kinds can be mixed and are fired in the order they
were loaded. Everything in the item tag `revolver_ammo` is a bullet: `revolver_bullet`, and the Broker's seven special ones, which do the
gun's damage and their own effect. Another special bullet: [GEAR_MODELS.md](GEAR_MODELS.md#a-new-special-bullet). Damage type `circle_of_inevitability:bullet`, a projectile to armour
enchantments. A hit in the head does 1.5x the gun's damage
(`RevolverItem.HEADSHOT`). Friends (`Spells.isFriend`) are never hit.

Another tier: a line in `TIERS`, its name, item model and a recipe (and a sound in `ModSounds.REVOLVER_FIRE`, or it uses the last one).

Tests: `./gradlew runGameTestServer -PonlyTests=gear_*`
