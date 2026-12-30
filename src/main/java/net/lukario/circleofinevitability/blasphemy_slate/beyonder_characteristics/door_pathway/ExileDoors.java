package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.SpaceFx.ExileDoor;
import net.lukario.circleofinevitability.combat.Confiscated;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Exile: one of six Doors, and what is behind it. One more Door is one more constant in SpaceFx.ExileDoor and one more case in back(...). */
final class ExileDoors {

    static final GrowthList.Numbers LASTS = GrowthList.from(4, 400, 400, 800), GREAT = GrowthList.from(4, 120, 120, 240);
    static final double REACH = 24, NEXT = 12, RETURNS = 48;
    static final float HURTS = 40, HEALS = .2f;
    static final int FROZEN = 80, STRIPPED = 200;
    private static final String CHOSEN = "exile", LADEN = "door_treasury";
    /** What a treasury may add. One more: a line. */
    private static final List<Item> RARE = List.of(Items.DIAMOND, Items.EMERALD, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.NETHERITE_SCRAP, Items.TOTEM_OF_UNDYING, Items.TRIDENT, Items.HEART_OF_THE_SEA, Items.ECHO_SHARD, Items.NAME_TAG);
    /** Sequence 3: the Door just picked out of two. */
    private static final Map<UUID, ExileDoor> PICKED = new HashMap<>();

    private ExileDoors() {}

    static String says(ExileDoor door) {
        return switch (door) {
            case STORM -> "A storm without ground. It comes back with 40 more damage.";
            case FROZEN_SEA -> "A frozen sea. It comes back frozen for 4 seconds, players and bosses 2.";
            case WAR -> "A war of another age. Its weapon and armour lie at your feet. A player has them back after 10 seconds.";
            case DARKNESS -> "Nothing, for a very long time. It comes back with all seven locks open.";
            case MEADOW -> "A quiet meadow. It is healed by a fifth, but it has forgotten why it fought.";
            case TREASURY -> "A treasury. When it dies it drops twice as much and something rare.";
        };
    }

    static void choose(ServerPlayer player) {
        if (!DoorPathway.isDoor(player, 2)) {
            Spells.tell(player, Component.literal(DoorPathway.isDoor(player, 3) ? "You choose between two Doors each time." : "You cannot choose the Door yet."));
            return;
        }
        String now = Kept.chosen(player, CHOSEN);
        AbilityList list = AbilityList.create("door_exile").title("Which Door opens?");
        for (ExileDoor door : ExileDoor.values()) list.row(DoorPathway.icon("exile_" + door.id), door.title, "").description(says(door)).marked(now.equals(door.id));
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, CHOSEN, ExileDoor.values()[picks.getFirst()].id); }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        int sequence = DoorPathway.sequenceOf(player);
        LivingEntity aimed = eye.enemy(player, DoorPathway.grownReach(player, 4, REACH));
        if (aimed == null) return DoorPathway.refuse(player, "Look at an enemy.");
        if (!DoorLocks.control(player, aimed)) return DoorPathway.refuse(player, "You have no control over it yet. Open three of its locks: " + DoorLocks.count(player, aimed) + " of 3.");
        ExileDoor door = PICKED.remove(player.getUUID());
        if (door == null && sequence == 3) {
            two(player);
            return AbilityWheel.Result.FREE;
        }
        if (door == null && sequence <= 2) for (ExileDoor one : ExileDoor.values()) if (one.id.equals(Kept.chosen(player, CHOSEN))) door = one;
        if (door == null) door = ExileDoor.values()[player.getRandom().nextInt(ExileDoor.values().length)];
        List<LivingEntity> all = new ArrayList<>(List.of(aimed));
        if (sequence <= 1) for (LivingEntity one : Spells.enemiesAround(player, sl, aimed.position(), NEXT)) if (all.size() < 3 && one != aimed && DoorLocks.control(player, one)) all.add(one);
        boolean any = false;
        for (LivingEntity one : all) any |= falls(player, sl, one, door, DoorPathway.holdFor(player, one, "exile", (DoorLocks.great(one) ? GREAT : LASTS).intAt(sequence)));
        return any ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED;
    }

    private static void two(ServerPlayer player) {
        List<ExileDoor> doors = new ArrayList<>(List.of(ExileDoor.values()));
        java.util.Collections.shuffle(doors, new java.util.Random(player.getRandom().nextLong()));
        AbilityList list = AbilityList.create("door_exile_two").title("Two Doors are ajar.");
        for (ExileDoor door : doors.subList(0, 2)) list.row(DoorPathway.icon("exile_" + door.id), door.title, "").description(says(door));
        list.onPick((you, picks) -> {
            if (picks.isEmpty()) return;
            PICKED.put(you.getUUID(), doors.get(picks.getFirst()));
            DoorPathway.fire(you, "exile");
        }).open(player);
    }

    /** It falls through the Door. Also for a creature of this Pathway that exiles you. */
    static boolean falls(LivingEntity you, ServerLevel sl, LivingEntity target, ExileDoor door, int ticks) {
        if (ticks <= 0) return false;
        Vec3 way = target.position().subtract(you.position()).multiply(1, 0, 1), flat = way.lengthSqr() < .01 ? Spells.flatLook(you) : way.normalize();
        float yaw = Spells.yawOf(flat);
        Vec3 behind = target.position().add(flat.scale(SpaceFx.EXILE_BEHIND)), home = target.position();
        String tag = Space.tag("exile", target);
        Eyes eyes = Eyes.all(sl);
        SpaceFx.exile(eyes, target, yaw, door);
        Root.apply(target, SpaceFx.EXILED, RootRestriction.MOVE);
        Later.run(sl, SpaceFx.EXILED, () -> {
            if (!target.isAlive() || target.level() != sl || !Exile.banish(target, ticks, home, (back, there) -> back(you, there, back, door, behind, yaw + 180, tag))) return;
            SpaceFx.exileClock(eyes, behind, yaw + 180, ticks, tag);
        });
        return true;
    }

    private static void back(LivingEntity you, ServerLevel sl, LivingEntity target, ExileDoor door, Vec3 behind, float yaw, String tag) {
        Vec3 at = behind;
        // from Sequence 1 on they come back where you look
        if (you instanceof ServerPlayer player && player.isAlive() && player.level() == sl && DoorPathway.isDoor(player, 1) && Eye.of(player).ground(player, RETURNS) instanceof Vec3 wanted) {
            Vec3 spot = Teleport.standNear(target, sl, wanted, 4);
            if (spot != null && DoorLocks.takes(target, sl, spot, 0)) at = spot;
        }
        SpaceFx.exileBack(Eyes.all(sl), at, yaw, door, tag);
        Later.run(sl, 2, () -> { if (target.isAlive() && you.isAlive()) comes(you, sl, target, door); });
    }

    static void comes(LivingEntity you, ServerLevel sl, LivingEntity target, ExileDoor door) {
        boolean great = DoorLocks.great(target);
        if (door == ExileDoor.TREASURY) target.getPersistentData().putBoolean(LADEN, true);
        DoorPathway.strike(you, target, Space.grown(you, 4, door == ExileDoor.STORM ? HURTS * 2 : HURTS), true);
        if (!target.isAlive()) return;
        if (DoorPathway.isDoor(you, 0) && !great) {                                         // it does not have to come back
            Spells.execute(you, target);
            return;
        }
        switch (door) {
            case FROZEN_SEA -> Freeze.apply(target, great ? FROZEN / 2 : FROZEN);
            case WAR -> Confiscated.take(target, Confiscated.EVERYTHING, STRIPPED, you.position());
            case DARKNESS -> DoorLocks.openAll(you, target);
            case MEADOW -> {
                target.setHealth(Math.min(target.getMaxHealth(), target.getHealth() + target.getMaxHealth() * HEALS));
                if (target instanceof Mob mob) {
                    Taunt.remove(mob);
                    mob.setTarget(null);
                    LoseTrack.ignore(mob, you, 400, 0);
                }
            }
            default -> {}
        }
        DoorLocks.open(you, target, Authority.SPACE);
    }

    /** It dies laden. */
    static void drops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (!dead.getPersistentData().getBooleanOr(LADEN, false) || dead instanceof Player || !(dead.level() instanceof ServerLevel sl)) return;
        for (ItemEntity item : List.copyOf(event.getDrops())) event.getDrops().add(new ItemEntity(sl, item.getX(), item.getY(), item.getZ(), item.getItem().copy()));
        event.getDrops().add(new ItemEntity(sl, dead.getX(), dead.getY() + .5, dead.getZ(), new ItemStack(RARE.get(dead.getRandom().nextInt(RARE.size())))));
    }

    static void forget(UUID who) { PICKED.remove(who); }
}
