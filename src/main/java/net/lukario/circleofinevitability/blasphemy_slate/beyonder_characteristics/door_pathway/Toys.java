package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Toy;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Turn into a Toy: a creature, which can be picked up and stood on a shelf (DoorToyItem), or a whole place (Globes). */
final class Toys {

    static final int LASTS = 400, GREAT = 160, FIGHTS = 1200, DAY = 24000;
    static final double REACH = 24, THIRD = 1 / 3.0;
    static final String PLACE = "place";
    private static final String CHOSEN = "toy", MINE = "door_toy_of", EVER = "door_toy_ever", MADE = "door_toy_made", INSIDE = "door_toy";
    private static final Identifier SMALL = Physique.id("door_toy_ever");
    /** What a toy does not remember: where it was, that it was hurt, and who it belonged to. */
    private static final List<String> FORGOTTEN = List.of("UUID", "Pos", "Motion", "Passengers", "leash", "HurtTime", "DeathTime", "Fire", "AngryAt", "angry_at", "anger_end_time");

    private Toys() {}

    static void choose(ServerPlayer player) {
        String now = Kept.chosen(player, CHOSEN);
        List<String> rows = new ArrayList<>(List.of(""));
        AbilityList list = AbilityList.create("door_toy").title("What becomes a toy?");
        list.row(DoorPathway.icon("turn_into_a_toy"), "A creature", "").description("20 seconds, players and bosses 8. Pick an ordinary one up with an empty hand.").marked(!now.equals(PLACE) && !now.startsWith(Globes.GLOBE));
        if (Config.doorScenesMoveBlocks) {
            int wide = (int) Globes.radius(DoorPathway.sequenceOf(player)) * 2;
            if (Globes.free(player) >= 0) {
                rows.add(PLACE);
                list.row(DoorPathway.icon("snow_globe"), "A place", wide + " blocks wide").description("It goes into a snow globe with everybody in it. Stand outside of it.").marked(now.equals(PLACE));
            }
            for (Globes.Globe one : Globes.all(player)) {
                rows.add(Globes.GLOBE + one.slot());
                list.row(DoorPathway.icon("snow_globe"), "Set down: " + one.label(), "Free").description("It stands where you look, and what was there closes the hole it came from.").marked(now.equals(Globes.GLOBE + one.slot()));
            }
        }
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, CHOSEN, rows.get(picks.getFirst())); }).open(player);
    }

    static boolean setsDown(net.minecraft.world.entity.player.Player player) { return Kept.chosen(player, CHOSEN).startsWith(Globes.GLOBE); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        String chosen = Kept.chosen(player, CHOSEN);
        if (chosen.equals(PLACE)) return Globes.takes(player, level);
        if (chosen.startsWith(Globes.GLOBE)) {
            AbilityWheel.Result out = Globes.setsDown(player, level, Integer.parseInt(chosen.substring(Globes.GLOBE.length())));
            if (out == AbilityWheel.Result.DONE) Kept.choose(player, CHOSEN, PLACE);
            return out;
        }
        Eye eye = Eye.of(player);
        LivingEntity target = eye.enemy(player, DoorPathway.grownReach(player, 2, REACH));
        if (target == null) return DoorPathway.refuse(player, "Look at an enemy.");
        if (!DoorLocks.control(player, target)) return DoorPathway.refuse(player, "You have no control over it yet. Open three of its locks: " + DoorLocks.count(player, target) + " of 3.");
        int ticks = DoorPathway.holdFor(player, target, "toy", DoorLocks.great(target) ? GREAT : LASTS);
        if (ticks == 0) return AbilityWheel.Result.REFUSED;
        shrinks(player, eye.level(), target, ticks);
        return AbilityWheel.Result.DONE;
    }

    static void shrinks(LivingEntity you, ServerLevel sl, LivingEntity target, int ticks) {
        ConcealmentFx.toy(Eyes.all(sl), target);
        Later.run(sl, ConcealmentFx.TOY, () -> {
            if (!target.isAlive() || target.level() != sl) return;
            if (Spells.isBoss(target)) GiantForm.of(THIRD).lasts(ticks).grow(target);
            else {
                Toy.make(target, ticks);
                target.getPersistentData().putString(MINE, you.getUUID().toString());
            }
            ConcealmentFx.toyLook(Eyes.all(sl), target, ticks, Space.tag("toy", target));
            DoorLocks.open(you, target, Authority.CONCEPTUALIZATION);
        });
    }

    // ---------- on a shelf ----------

    /** An empty hand picks up your own ordinary toy, or one that is a toy for good. */
    static boolean picksUp(ServerPlayer player, Entity what) {
        if (!(what instanceof Mob one) || !player.getMainHandItem().isEmpty() || !one.isAlive()) return false;
        boolean ever = one.getPersistentData().getBooleanOr(EVER, false);
        boolean mine = Toy.isToy(one) && one.getPersistentData().getStringOr(MINE, "").equals(player.getUUID().toString());
        if (!ever && !mine || DoorLocks.great(one) || Beyonders.isBeyonder(one)) return false;
        ItemStack toy = of(one, ever);
        if (toy == null) return false;
        ServerLevel sl = player.level();
        DoorsFx.comesOut(Eyes.all(sl), one.position());
        one.discard();
        if (!player.getInventory().add(toy)) player.drop(toy, false);
        return true;
    }

    private static long now(ServerLevel sl) { return sl.getServer().overworld().getGameTime(); }

    /** The item of this creature. It still stands there: whoever calls this takes it away. Null for what cannot be saved. */
    static @Nullable ItemStack of(Mob one, boolean ever) {
        if (!one.getType().canSerialize() || !(one.level() instanceof ServerLevel sl)) return null;
        Toy.release(one);
        if (GiantForm.isGiant(one)) GiantForm.end(one);
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, one.registryAccess());
        one.saveWithoutId(out);
        CompoundTag tag = out.buildResult();
        FORGOTTEN.forEach(tag::remove);
        tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(one.getType()).toString());
        CompoundTag holds = new CompoundTag();
        holds.put(INSIDE, tag);
        holds.putLong(MADE, ever ? now(sl) - DAY : now(sl));
        return with(holds);
    }

    private static ItemStack with(CompoundTag holds) {
        ItemStack toy = new ItemStack(ModItems.DOOR_TOY.get());
        toy.set(DataComponents.CUSTOM_DATA, CustomData.of(holds));
        return toy;
    }

    private static CompoundTag holds(ItemStack toy) {
        CustomData data = toy.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    static @Nullable EntityType<?> typeIn(ItemStack toy) {
        Identifier id = Identifier.tryParse(holds(toy).getCompoundOrEmpty(INSIDE).getStringOr("id", ""));
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    /** From Sequence 1 on it fights for you. Else it is itself again, until a day has passed: then it is a toy for good. False: it has no room. */
    static boolean stands(ServerPlayer player, ServerLevel sl, ItemStack toy, Vec3 feet) {
        EntityType<?> type = typeIn(toy);
        if (type == null || !(type.create(sl, EntitySpawnReason.SPAWN_ITEM_USE) instanceof Mob one)) return false;
        CompoundTag holds = holds(toy), tag = holds.getCompoundOrEmpty(INSIDE).copy();
        tag.remove("id");
        one.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), tag));
        one.setUUID(UUID.randomUUID());
        one.getPersistentData().remove(MINE);
        one.getPersistentData().remove(EVER);
        one.setNoAi(false);
        if (one.getAttribute(Attributes.SCALE) != null) one.getAttribute(Attributes.SCALE).removeModifier(SMALL);
        one.snapTo(feet.x, feet.y, feet.z, player.getYRot() + 180, 0);
        one.setYHeadRot(player.getYRot() + 180);
        boolean fights = DoorPathway.isDoor(player, 1), ever = now(sl) - holds.getLongOr(MADE, 0) >= DAY;
        if (!fights && ever) {
            one.setNoAi(true);
            one.setSilent(true);
            one.setPersistenceRequired();
            one.getPersistentData().putBoolean(EVER, true);
            if (one.getAttribute(Attributes.SCALE) != null) one.getAttribute(Attributes.SCALE).addPermanentModifier(new AttributeModifier(SMALL, Toy.SIZE - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (!fights && !sl.noCollision(one)) return false;
        if (!sl.addFreshEntity(one)) return false;
        if (fights) winds(player, sl, one, holds);
        else if (!ever) DoorsFx.comesOut(Eyes.all(sl), feet);
        else ConcealmentFx.toyLook(Eyes.all(sl), one, 200, Space.tag("toy", one));
        return true;
    }

    /** For a minute, as small as it is and as strong as it was. Then it is in your hands again, or lies where it stood. */
    private static void winds(ServerPlayer player, ServerLevel sl, Mob one, CompoundTag holds) {
        GiantForm.of(Toy.SIZE).lasts(FIGHTS + 40).grow(one);
        Marionette.summon(one, player, FIGHTS + 40);
        ConcealmentFx.toyWinds(Eyes.all(sl), one);
        ConcealmentFx.toyLook(Eyes.all(sl), one, FIGHTS, Space.tag("toy", one));
        Later.run(sl, FIGHTS, () -> {
            if (!one.isAlive() || one.isRemoved()) return;
            Vec3 at = one.position();
            one.discard();
            ItemStack back = with(holds);
            if (player.isRemoved() || player.level() != sl || !player.getInventory().add(back)) sl.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(sl, at.x, at.y + .3, at.z, back));
        });
    }
}
