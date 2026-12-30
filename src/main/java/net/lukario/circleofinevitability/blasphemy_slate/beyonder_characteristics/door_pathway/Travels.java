package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Whereabouts;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Traveler's Door and Coordinate: the places one knows, the people one has pinned, and how one was when one wrote it down. */
final class Travels {

    static final int STANDS = 200, PER_THOUSAND = 20, LONGEST = 160, FADES = 120, PINNED = 1200;
    static final double PINS = 24, UNDER = 24;
    private static final String CHOSEN = "travel", WERE = "door_moments";

    /** Where a Door leads. 'remembers': the Coordinate that knows how you were. */
    private record Goal(ServerLevel level, Vec3 at, String name, @Nullable String remembers) {}
    record Pin(UUID who, String name, long until) {}
    private static final Map<UUID, List<Pin>> PINS_OF = new HashMap<>();
    private static final Map<UUID, Goal> NAMED = new HashMap<>();
    /** Whoever is on the way through the Spirit World. */
    private static final Set<UUID> ON_THE_WAY = new HashSet<>();

    private Travels() {}

    // ---------- where to ----------

    static List<Pin> pins(ServerPlayer player) {
        List<Pin> all = PINS_OF.getOrDefault(player.getUUID(), new ArrayList<>());
        all.removeIf(one -> one.until <= player.level().getServer().overworld().getGameTime() || entity(player, one.who) == null);
        return all;
    }

    private static @Nullable Entity entity(ServerPlayer player, UUID id) {
        for (ServerLevel sl : player.level().getServer().getAllLevels()) if (sl.getEntity(id) instanceof Entity one && one.isAlive()) return one;
        return null;
    }

    static void choose(ServerPlayer player) {
        int sequence = DoorPathway.sequenceOf(player);
        String now = Kept.chosen(player, CHOSEN);
        List<String> rows = new ArrayList<>();
        AbilityList list = AbilityList.create("door_travel").title("Where does it lead?").hint(sequence <= 1 ? "Look at somebody when you open it, and they go instead of you." : "");
        for (Coordinates.Coordinate one : Coordinates.all(player)) {
            boolean here = one.isIn(player.level());
            list.row(DoorPathway.icon("coordinate"), one.name(), one.where()).locked(!here && sequence > 3).description(here || sequence <= 3 ? "Right-click forgets it." : "Other worlds come with Sequence 3.").marked(now.equals("place|" + one.name()));
            rows.add("place|" + one.name());
        }
        for (Pin pin : pins(player)) {
            list.row(DoorPathway.icon("coordinate"), pin.name, "pinned, " + (pin.until - player.level().getServer().overworld().getGameTime()) / 20 + " seconds left").marked(now.equals("pin|" + pin.who));
            rows.add("pin|" + pin.who);
        }
        if (sequence <= 2 && CrystalBall.found(player) instanceof Entity found) {
            list.row(DoorPathway.icon("crystal_ball"), found.getName().getString(), "found with the Crystal Ball").marked(now.equals("found|"));
            rows.add("found|");
        }
        if (sequence == 0) {
            list.row(DoorPathway.icon("star_key"), "Any place you can name", "a player, a village, a biome, a block");
            rows.add("name|");
        }
        if (rows.isEmpty()) {
            Spells.tell(player, Component.literal("You know no place yet. Write a Coordinate first."));
            return;
        }
        list.onPick((you, picks) -> {
            if (picks.isEmpty()) return;
            String row = rows.get(picks.getFirst());
            if (row.equals("name|")) names(you);
            else Kept.choose(you, CHOSEN, row);
        }).onAltPick((you, index) -> {
            if (rows.get(index).startsWith("place|")) Coordinates.forget(you, rows.get(index).substring(6));
            choose(you);
        }).open(player);
    }

    private static void names(ServerPlayer player) {
        AbilityTextPrompt.create("door_any_place").title("Where to?").hint("village, warden, a player's name...").otherwise((you, level, text) -> Whereabouts.find(you, text, 20000, true, Whereabouts.EVERYTHING, found -> {
            if (found == null) {
                Spells.tell(you, Component.literal("There is no such place."));
                return;
            }
            NAMED.put(you.getUUID(), new Goal(found.level(), found.at(), found.name(), null));
            Kept.choose(you, CHOSEN, "name|");
            DoorPathway.fire(you, "travelers_door");
        })).open(player);
    }

    private static @Nullable Goal goal(ServerPlayer player) {
        String[] chosen = Kept.chosen(player, CHOSEN).split("\\|", 2);
        if (chosen.length < 2) return null;
        switch (chosen[0]) {
            case "place" -> {
                Coordinates.Coordinate one = Coordinates.named(player, chosen[1]);
                ServerLevel to = one == null ? null : one.level(player);
                return to == null ? null : new Goal(to, one.at(), one.name(), one.name());
            }
            case "pin" -> {
                for (Pin pin : pins(player)) if (pin.who.toString().equals(chosen[1]) && entity(player, pin.who) instanceof Entity one) return beside(one);
                return null;
            }
            case "found" -> { return DoorPathway.isDoor(player, 2) && CrystalBall.found(player) instanceof Entity one ? beside(one) : null; }
            default -> { return DoorPathway.isDoor(player, 0) ? NAMED.get(player.getUUID()) : null; }
        }
    }

    private static Goal beside(Entity one) { return new Goal((ServerLevel) one.level(), one.position().add(Vec3.directionFromRotation(0, one.getYRot()).scale(-2)), one.getName().getString(), null); }

    // ---------- the Door ----------

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        Goal goal = goal(player);
        if (goal == null) {
            choose(player);
            return AbilityWheel.Result.FREE;
        }
        if (goal.level != sl && sequence > 3) return DoorPathway.refuse(player, "That is in another world. Your Doors reach other worlds from Sequence 3 on.");
        SafeSpots.load(goal.level, goal.at);
        LivingEntity target = sequence <= 1 ? Eye.of(player).enemy(player, UNDER) : null;
        if (target != null) return under(player, sl, target, goal);
        if (Teleport.isStopped(player) || !Teleport.canGo(player)) {
            Concealment.hide(player, FADES);
            player.sendOverlayMessage(Component.literal("Something keeps you here. You fade into the Spirit World."));
            return AbilityWheel.Result.DONE;
        }
        Vec3 ahead = player.position().add(Spells.flatLook(player).scale(2.4)), at = Teleport.fits(player, sl, ahead) ? ahead : Teleport.standNear(player, sl, ahead, 2);
        Vec3 door = at == null ? player.position() : at;
        float yaw = Spells.yawOf(player.position().subtract(door).lengthSqr() < .1 ? Spells.flatLook(player).scale(-1) : player.position().subtract(door));
        String tag = Space.tag("travel", player);
        SpaceFx.travelersDoor(Eyes.all(sl), DoorsFx.standing(sequence, player.getId() + sl.getGameTime()), door, yaw, STANDS, tag);
        int delay = delay(sequence, sl, door, goal);
        Set<UUID> gone = new HashSet<>();
        AABB frame = new AABB(door, door).inflate(.9, 0, .9).expandTowards(0, 2.4, 0);
        Later.repeat(sl, 2, STANDS, tick -> {
            if (tick < SpaceFx.WAY_OPEN) return true;
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, frame, one -> one.isAlive() && !one.isSpectator() && !gone.contains(one.getUUID()))) {
                if (one != player && !Spells.isFriend(player, one) && one.getControllingPassenger() != player) continue;
                gone.add(one.getUUID());
                sets(player, one, sl, goal, delay, sequence);
            }
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    static int delay(int sequence, ServerLevel sl, Vec3 from, Goal goal) {
        if (sequence <= 2) return 0;
        int ticks = goal.level != sl ? LONGEST : Math.clamp((long) Math.ceil(from.distanceTo(goal.at) / 1000) * PER_THOUSAND, PER_THOUSAND, LONGEST);
        return sequence == 4 || sequence == 3 ? ticks / 2 : ticks;
    }

    /** Through the Spirit World, and out at the other end; with the boat, the horse and what is on the lead from Sequence 4 on. */
    private static void sets(ServerPlayer owner, LivingEntity one, ServerLevel sl, Goal goal, int delay, int sequence) {
        if (!ON_THE_WAY.add(one.getUUID())) return;
        List<Entity> along = new ArrayList<>();
        Entity whole = sequence <= 4 ? one.getRootVehicle() : one;
        if (sequence > 4) one.stopRiding();
        along.add(whole);
        if (sequence <= 4) for (Mob mob : sl.getEntitiesOfClass(Mob.class, one.getBoundingBox().inflate(12), mob -> mob.getLeashHolder() == one)) along.add(mob);
        if (delay > 0) {
            for (Entity each : along) for (Entity body : each.getSelfAndPassengers().toList()) if (body instanceof LivingEntity living) {
                Concealment.hide(living, delay);
                Root.apply(living, delay, RootRestriction.MOVE);
            }
            if (one instanceof ServerPlayer you) you.sendOverlayMessage(Component.literal("Through the Spirit World to " + goal.name + "."));
        }
        Later.run(sl, Math.max(1, delay), () -> {
            ON_THE_WAY.remove(one.getUUID());
            Vec3 spot = Teleport.standNear(one, goal.level, goal.at, 6), there = spot == null ? goal.at : spot;
            for (Entity each : along) {
                if (!each.isAlive() || each.level() != sl) continue;
                if (each instanceof LivingEntity living && !each.isVehicle()) {
                    Concealment.reveal(living);
                    if (!Teleport.of(living).ignoringTeleportRoots().fallGuard(100).goTo(goal.level, there)) continue;
                } else each.teleport(new TeleportTransition(goal.level, there, Vec3.ZERO, each.getYRot(), each.getXRot(), TeleportTransition.DO_NOTHING));
            }
            DoorsFx.comesOut(Eyes.all(goal.level), there);
            if (one == owner && goal.remembers != null && DoorPathway.isDoor(owner, 0)) returns(owner, goal.remembers);
        });
    }

    /** Sequence 1: it opens under somebody else. They go, and you stay. */
    private static AbilityWheel.Result under(ServerPlayer player, ServerLevel sl, LivingEntity target, Goal goal) {
        if (Spells.cannotBeMoved(target)) return DoorPathway.refuse(player, "Nothing moves that one.");
        SpaceFx.travelersDoor(Eyes.all(sl), DoorsFx.standing(1, target.getId()), target.position(), target.getYRot(), 30, Space.tag("under", target));
        DoorLocks.open(player, target, Authority.SPACE);
        Later.run(sl, SpaceFx.WAY_OPEN, () -> {
            if (!target.isAlive() || target.level() != sl) return;
            Vec3 spot = Teleport.standNear(target, goal.level, goal.at, 6);
            DoorLocks.takes(target, goal.level, spot == null ? goal.at : spot, 0);
            DoorsFx.comesOut(Eyes.all(goal.level), spot == null ? goal.at : spot);
        });
        return AbilityWheel.Result.DONE;
    }

    /** Somebody a Door of yours leads to for a while: a pin of theirs in the list of the Traveler's Door. */
    /** A Traveler's Door of theirs leads to this one now. */
    static boolean leadsTo(ServerPlayer player, net.minecraft.world.entity.Entity one) {
        long now = player.level().getServer().overworld().getGameTime();
        return PINS_OF.getOrDefault(player.getUUID(), List.of()).stream().anyMatch(pin -> pin.who.equals(one.getUUID()) && pin.until > now);
    }

    static void pins(ServerPlayer player, net.minecraft.world.entity.Entity one, String name, int ticks) {
        List<Pin> all = PINS_OF.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
        long until = player.level().getServer().overworld().getGameTime() + ticks;
        all.removeIf(pin -> pin.who.equals(one.getUUID()) && pin.until < until);
        if (all.stream().noneMatch(pin -> pin.who.equals(one.getUUID()))) all.add(new Pin(one.getUUID(), name, until));
    }

    // ---------- Coordinate ----------

    static AbilityWheel.Result writes(ServerPlayer player, ServerLevel sl) {
        LivingEntity aimed = DoorPathway.isDoor(player, 4) ? Eye.of(player).anybody(player, PINS) : null;
        if (aimed != null) {
            List<Pin> all = PINS_OF.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
            all.removeIf(one -> one.who.equals(aimed.getUUID()));
            all.add(new Pin(aimed.getUUID(), aimed.getName().getString(), sl.getServer().overworld().getGameTime() + PINNED));
            SpaceFx.coordinate(Eyes.only(player), aimed.position(), 60, Space.tag("pin", aimed));
            player.sendOverlayMessage(Component.literal(aimed.getName().getString() + " is a Coordinate of yours for a minute."));
            return AbilityWheel.Result.DONE;
        }
        int most = Coordinates.MOST.intAt(DoorPathway.sequenceOf(player));
        if (Coordinates.all(player).size() >= most) return DoorPathway.refuse(player, "You can have " + most + " Coordinates. Forget one with a right-click in the list of the Traveler's Door.");
        AbilityTextPrompt.create("door_coordinate").title("What is this place called?").hint("home").otherwise((you, level, text) -> {
            String name = text.strip();
            if (name.isEmpty() || !DoorPathway.isDoor(you, 5) && !you.isCreative()) return;
            if (!Spells.paySpirituality(you, DoorPathway.price(you, "coordinate", 500, 1, 1))) return;
            names(you, level, name);
        }).open(player);
        return AbilityWheel.Result.FREE;                                                     // it is paid when it has a name
    }

    static boolean names(ServerPlayer player, ServerLevel sl, String name) {
        if (!Coordinates.write(player, name, sl, player.position(), player.getYRot())) return false;
        SpaceFx.coordinate(Eyes.all(sl), player.position(), 100, Space.tag("coordinate", player) + "_" + sl.getGameTime());
        if (DoorPathway.isDoor(player, 0)) remembers(player, name);
        player.sendOverlayMessage(Component.literal(name + " is written down."));
        return true;
    }

    // ---------- Sequence 0: as you were ----------

    static void remembers(ServerPlayer player, String name) {
        CompoundTag one = new CompoundTag(), all = Kept.of(player).getCompoundOrEmpty(WERE);
        one.putFloat("health", player.getHealth());
        one.putInt("food", player.getFoodData().getFoodLevel());
        one.store("effects", MobEffectInstance.CODEC.listOf(), player.registryAccess().createSerializationContext(NbtOps.INSTANCE), List.copyOf(player.getActiveEffects()));
        all.put(name, one);
        Kept.of(player).put(WERE, all);
    }

    static boolean returns(ServerPlayer player, String name) {
        CompoundTag one = Kept.of(player).getCompoundOrEmpty(WERE).getCompoundOrEmpty(name);
        if (one.isEmpty() || OneWay.stops(player, null)) return false;
        player.setHealth(Math.min(player.getMaxHealth(), one.getFloatOr("health", player.getHealth())));
        player.getFoodData().setFoodLevel(one.getIntOr("food", 20));
        player.removeAllEffects();
        for (MobEffectInstance effect : one.read("effects", MobEffectInstance.CODEC.listOf(), player.registryAccess().createSerializationContext(NbtOps.INSTANCE)).orElse(List.of())) player.addEffect(new MobEffectInstance(effect));
        return true;
    }

    // ---------- Never lost ----------

    /** Once a second: your Coordinates stand on the horizon, for friends too from Sequence 3 on. */
    static void horizon(ServerPlayer player, ServerLevel sl) {
        List<Vec3> all = new ArrayList<>();
        for (Coordinates.Coordinate one : Coordinates.all(player)) if (one.isIn(sl)) all.add(one.at());
        for (Pin pin : pins(player)) if (sl.getEntity(pin.who) instanceof Entity one) all.add(one.position());
        all.sort(Comparator.comparingDouble(at -> at.distanceToSqr(player.position())));
        List<ServerPlayer> see = new ArrayList<>(List.of(player));
        if (DoorPathway.isDoor(player, 3)) for (LivingEntity one : Spells.alliesAround(player, sl, player.position(), 24)) if (one instanceof ServerPlayer friend && friend != player) see.add(friend);
        for (Vec3 at : all.subList(0, Math.min(8, all.size()))) for (ServerPlayer one : see) SpaceFx.coordinateFar(one, at, 24);
        if (!DoorPathway.isDoor(player, 1)) return;
        for (var effect : List.of(MobEffects.BLINDNESS, MobEffects.DARKNESS, MobEffects.NAUSEA)) player.removeEffect(effect);
        if (Blind.isBlind(player)) Blind.remove(player);
    }

    static void forget(UUID who) {
        PINS_OF.remove(who);
        NAMED.remove(who);
        ON_THE_WAY.remove(who);
    }

    static void stops() {
        PINS_OF.clear();
        NAMED.clear();
        ON_THE_WAY.clear();
    }
}
