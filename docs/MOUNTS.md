# Riding mounts

![An amethyst-winged wyvern in flight and a crested teal raptor mid-stride](images/riding_mounts.png)

Use a whistle in open space to summon the mount beneath you. Steer with your movement keys. Dismount with your sneak key to dismiss it. You keep the whistle and can call the mount again.

| Mount | Shapeless whistle recipe | Riding controls |
| --- | --- | --- |
| Wyvern | Saddle + copper ingot + phantom membrane | Hold jump to take off. Fly forward while looking up or down to climb or dive. Release movement to slow to a hover. |
| Raptor | Saddle + copper ingot + feather | Run with the movement keys. Press jump on the ground to leap, or hold it to jump again after landing. |

Both whistles appear in **Tools & Utilities** in Creative. An operator can also place a mount with `/summon circle_of_inevitability:wyvern` or `/summon circle_of_inevitability:raptor`. Right-click a placed mount to ride it. Placed mounts stay in the world after dismounting.

## Call a mount from an ability

On the server, call the same method as the whistle. It checks space for both mount and rider, seats the player, and returns whether the ride started. Apply any ability cost or cooldown after a successful call.

```java
if (RidingMount.summon(player, Mounts.WYVERN)) {
    // Start this ability's cooldown.
}
```

## Add a mount

1. Add a breed in `mount/Mounts.java`. Registration creates the entity type, attributes, whistle, creative entry and client renderer. The final three arguments are hitbox width, hitbox height and saddle attachment height, in blocks.

   ```java
   public static final Breed BASILISK = register("basilisk", Gait.runner(0.30, 0.65), 1.2F, 1.6F, 1.36F);
   ```

   The runner arguments are the Minecraft movement speed and jump strength attributes. For a flying mount, use `Gait.flyer(0.058)`. Its argument controls acceleration per tick in air.

2. Under `assets/circle_of_inevitability/`, copy the nearest example into `mounts/basilisk.rig.json` and `textures/entity/mount/basilisk.png`. Both stock rigs use Minecraft box UVs, 16 model pixels per block, local pivots, and rotations in degrees. List parents before children. The riding animation uses these paths.

   ```text
   body
     neck/head
     tail/tip
     left_leg/shin
     right_leg/shin
     left_wing/tip       (optional wing pair)
     right_wing/tip
   ```

   New pieces follow the bone they are attached to. Attach a saddle to the body and align its upper surface with the breed's seat height. The two shipped rigs and their painted atlases can also be regenerated with `python3 tools/model_gen/mounts/generate.py` (Pillow required).

3. Copy a whistle's `items/`, `models/item/` and `textures/item/` files using the new `basilisk_whistle` name. Add the entity and item names to `lang/en_us.json`. To make it craftable, copy the recipe and recipe-book advancement under `data/circle_of_inevitability/` and update the ingredients, item and recipe IDs.

Run `./gradlew -PmountTests build runGameTestServer` to check the whistle lifecycle, raptor movement and wyvern flight.

## Vehicles with seats

`mount/Coach.java` is a vehicle that an ability calls: whoever called it drives, others get in with a right-click, it climbs what is in the way, floats over water and runs over whoever stands there. The Chaos Primogenitor's Carriage is one (`Mounts.DEMON_CARRIAGE`: four seats, 100 health).

It has no whistle and no body. The ability puts a model on it, so it needs no texture, rig or item.

1. Add a make in `mount/Mounts.java`. Registration creates the entity type, its attributes and an empty client renderer. The arguments are how it drives (movement speed, step height, blocks a tick up a wall, degrees a tick it turns), hitbox width and height, health, and one position for each seat, in blocks from the middle of its floor.

   ```java
   public static final Coach.Make SLED = coach("bone_sled", new Coach.Drive(0.45, 1.2, 0, 10), 1.6F, 1.8F, 60,
           new Vec3(0, 0.8, 0.5), new Vec3(0, 0.8, -0.5));
   ```

2. Call it from the ability, on the server. `null` means that there is no room, or that the caller is riding something already.

   ```java
   Coach sled = Coach.call(player, sl, Mounts.SLED);
   if (sled != null) sled.guests(one -> Spells.isFriend(player, one))
           .looks(10, (coach, speed) -> MyFx.sled(coach, sl, 20, speed));
   ```

3. Add its name to `lang/en_us.json` as `entity.circle_of_inevitability.bone_sled`.

A coach disappears when it has stood empty for its waiting time, when it is destroyed, and when its owner dies, logs out or changes world. It is never saved. `PrimogenitorCarriage` is a whole example, with what it does to those it runs over.
