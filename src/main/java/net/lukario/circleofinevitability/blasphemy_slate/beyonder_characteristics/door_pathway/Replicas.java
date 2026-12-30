package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.DeathWard;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Replicate a Power, a Person, Yourself and an Authority: what the book is no longer needed for. */
final class Replicas {

    static final int PERSON_PRICE = 26000, DEED_EVERY = 20, SELF = 800, AFTER = 20, AUTHORITY = 600;
    static final float DOUBLE = 2, TWIN = .4f, BORROWED = .75f, OWN = 1.5f;

    /** The other three of somebody. */
    private record Twins(List<LivingEntity> bodies, long until) {}
    private record Lent(String pathway, long until, List<AbilityWheel.Entry> entries) {}

    /** Bodies that a Replicate a Person has called: nobody strikes them, and you strike through them. */
    private static final Set<UUID> CALLED = new HashSet<>();
    private static final Map<UUID, Twins> TWINS = new HashMap<>();
    private static final Map<UUID, Lent> AUTHORITY_OF = new HashMap<>();

    private Replicas() {}

    static void init() {
        Spells.addSeparationCheck((caster, other) -> !CALLED.isEmpty() && CALLED.contains(other.getUUID()));
        Casts.addListener((caster, sl, cast) -> {
            Twins twins = TWINS.get(caster.getUUID());
            if (twins != null && cast.copyable()) Later.run(sl, AFTER, () -> {
                List<Vec3> spots = twins.bodies.stream().filter(one -> one.isAlive() && one.level() == sl).map(Entity::position).toList();
                if (Spells.casterStillHere(caster, sl)) Echo.repeat(caster, cast, spots, TWIN, null);
            });
        });
    }

    // ---------- a power ----------

    static void choosePower(ServerPlayer player) {
        List<Book.What> all = Book.understood(player);
        if (all.isEmpty()) {
            Spells.tell(player, Component.literal("You understand no power yet: see it " + (DoorPathway.isDoor(player, 0) ? "once" : DoorPathway.isDoor(player, 1) ? "three times" : "five times") + ", read it three times, or feel it twice."));
            return;
        }
        String now = Kept.chosen(player, "power");
        AbilityList list = AbilityList.create("door_power").title("What you understand");
        for (Book.What what : all) list.row(what.icon(), what.name(), (Book.pathway(what).isEmpty() ? "a creature" : Book.pathway(what) + " " + what.sequence()) + ", about " + Math.round(what.price() * OWN)).marked(what.id().equals(now));
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, "power", all.get(picks.getFirst()).id()); }).open(player);
    }

    static int powerPrice(Player player, int cost) { return Book.what(Kept.chosen(player, "power")) instanceof Book.What what ? DoorPathway.price(player, "replicate_a_power", what.price() * OWN, 1, 1) : cost; }

    static AbilityWheel.Result power(ServerPlayer player, ServerLevel sl) {
        String id = Kept.chosen(player, "power");
        if (id.isEmpty() || Book.what(id) == null || !Book.understands(player, id)) {
            choosePower(player);
            return AbilityWheel.Result.FREE;
        }
        int sequence = DoorPathway.sequenceOf(player);
        boolean went = Reading.does(player, Book.what(id), sequence, sequence == 0 ? 1 : sequence == 1 ? .9f : .8f);
        if (!went) return AbilityWheel.Result.REFUSED;
        ReplicationFx.readPage(Eyes.all(sl), player, Book.what(id).colour(), false);
        LivingEntity target = Eye.of(player).enemy(player, 32);
        if (target != null) DoorLocks.open(player, target, Authority.REPLICATION);
        return AbilityWheel.Result.DONE;
    }

    // ---------- a person ----------

    static void choosePerson(ServerPlayer player) {
        CompoundTag people = Kept.of(player).getCompoundOrEmpty(Recording.PEOPLE);
        List<String> ids = new ArrayList<>(people.keySet()), now = Kept.chosenAll(player, "person");
        if (ids.isEmpty()) {
            Spells.tell(player, Component.literal("You have met nobody worth calling."));
            return;
        }
        ids.sort(Comparator.comparing((String id) -> !id.startsWith(Recording.PLAYER)).thenComparing(id -> people.getCompoundOrEmpty(id).getStringOr("name", "")));
        AbilityList list = AbilityList.create("door_person").title("Who steps out of the Door?").maxPicks(DoorPathway.isDoor(player, 0) ? 5 : 1).confirmLabel("Remember them");
        for (String id : ids) {
            CompoundTag one = people.getCompoundOrEmpty(id);
            boolean person = id.startsWith(Recording.PLAYER);
            Book.What what = person ? Book.what(one.getStringOr("what", "")) : null;
            EntityType<?> type = person ? null : type(id);
            list.row(person ? DoorPathway.icon("ask_is_it_who") : type == null ? "" : Deeds.icon(type), one.getStringOr("name", "?"), person ? what == null ? "you have seen no power of theirs" : what.name() : type != null && Deeds.of(type) != null ? Deeds.of(type).name() + ", twice as strong" : "")
                    .locked(person ? what == null : type == null).marked(now.contains(id));
        }
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.chooseAll(you, "person", picks.stream().map(ids::get).toList()); }).open(player);
    }

    private static @Nullable EntityType<?> type(String id) {
        Identifier name = Identifier.tryParse(id);
        return name == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(name).orElse(null);
    }

    static AbilityWheel.Result person(ServerPlayer player, ServerLevel level) {
        List<String> ids = Kept.chosenAll(player, "person");
        CompoundTag people = Kept.of(player).getCompoundOrEmpty(Recording.PEOPLE);
        ids = ids.stream().filter(people::contains).limit(DoorPathway.isDoor(player, 0) ? 5 : 1).toList();
        if (ids.isEmpty()) {
            choosePerson(player);
            return AbilityWheel.Result.FREE;
        }
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        Vec3 look = eye.look().multiply(1, 0, 1).normalize(), side = new Vec3(-look.z, 0, look.x), feet = eye.away() ? eye.at().subtract(0, 1.6, 0) : player.position();
        LivingEntity aimed = eye.enemy(player, 48);
        int deeds = DoorPathway.isDoor(player, 1) ? 3 : 1;
        for (int i = 0; i < ids.size(); i++) {
            Vec3 wanted = feet.add(look.scale(1.5)).add(side.scale((i + 1) / 2 * (i % 2 == 0 ? 2 : -2) + (ids.size() == 1 ? 1.2 : 0)));
            Vec3 spot = Teleport.standNear(player, sl, wanted, 3);
            stands(player, sl, ids.get(i), people.getCompoundOrEmpty(ids.get(i)), spot == null ? feet : spot, look, aimed, deeds);
        }
        return AbilityWheel.Result.DONE;
    }

    private static void stands(ServerPlayer player, ServerLevel sl, String id, CompoundTag one, Vec3 spot, Vec3 look, @Nullable LivingEntity aimed, int deeds) {
        boolean person = id.startsWith(Recording.PLAYER);
        EntityType<?> type = person ? null : type(id);
        Book.What what = person ? Book.what(one.getStringOr("what", "")) : null;
        if (person ? what == null : type == null) return;
        float size = type == null ? 1 : Math.clamp(type.getHeight() / 1.9f, .6f, 3), yaw = Spells.yawOf(look);
        Eyes eyes = Eyes.all(sl);
        ReplicationFx.person(eyes, spot, yaw, size);
        int lasts = deeds * DEED_EVERY + 10;
        Later.run(sl, ReplicationFx.PERSON_STANDS, () -> {
            LivingEntity body = null;
            if (person && sl.getServer().getPlayerList().getPlayer(UUID.fromString(id.substring(Recording.PLAYER.length()))) instanceof ServerPlayer other) body = FalseBody.leave(other).stands().lasts(lasts).health(1000).most(24).at(sl, spot);
            else if (!person && type.getHeight() < 3.4 && Projection.summon(sl, player, type, spot, yaw, lasts) instanceof Mob mob) {
                mob.setNoAi(true);
                body = mob;
            }
            if (body == null) return;
            UUID called = body.getUUID();
            CALLED.add(called);
            Later.run(sl, lasts + 5, () -> CALLED.remove(called));
            ReplicationFx.copyRing(eyes, body, lasts, "door_person_" + body.getId());
        });
        Later.times(sl, ReplicationFx.PERSON_STANDS + 5, DEED_EVERY, deeds, i -> {
            if (!player.isAlive()) return;
            Vec3 from = spot.add(0, type == null ? 1.62 : Math.min(3, type.getHeight() * .85), 0);
            LivingEntity target = aimed != null && aimed.isAlive() && aimed.level() == sl ? aimed : Spells.nearest(Spells.enemiesAround(player, sl, spot, 32), spot);
            Vec3 way = target == null ? look : target.getBoundingBox().getCenter().subtract(from).normalize();
            if (person) {
                if (player.level() == sl) Echo.standing(player, spot, way, () -> Reading.does(player, what, one.getIntOr("as", what.sequence()), 1));
            } else Deeds.itself(player, sl, type, from, way, target, DOUBLE);
            if (target != null) DoorLocks.open(player, target, Authority.REPLICATION);
        });
        Later.run(sl, ReplicationFx.PERSON_STANDS + lasts, () -> ReplicationFx.personGone(eyes, spot, size));
    }

    // ---------- yourself ----------

    static AbilityWheel.Result yourself(ServerPlayer player, ServerLevel sl) {
        endTwins(player);
        List<Vec3> spots = new ArrayList<>();
        for (int i = 0; i < 3; i++) spots.add(beside(player, sl, i));
        ReplicationFx.yourself(Eyes.all(sl), player, spots);
        Later.run(sl, ReplicationFx.TWINS_STAND, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            List<LivingEntity> bodies = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                LivingEntity body = FalseBody.leave(player).stands().lasts(SELF).health(40).draws(24).most(24).onDestroyed(killer -> {
                    if (killer != null && Spells.isEnemy(player, killer)) DoorLocks.open(player, killer, Authority.REPLICATION);
                }).at(sl, beside(player, sl, i));
                if (body != null) bodies.add(body);
            }
            Twins twins = new Twins(bodies, sl.getGameTime() + SELF);
            TWINS.put(player.getUUID(), twins);
            follows(player, sl, twins);
            wards(player, twins, SELF);
        });
        return AbilityWheel.Result.DONE;
    }

    private static Vec3 beside(ServerPlayer player, ServerLevel sl, int which) {
        Vec3 wanted = player.position().add(Vec3.directionFromRotation(0, player.getYRot() + 60 + 120 * which).scale(2.6));
        Vec3 spot = Teleport.fits(player, sl, wanted) ? wanted : Teleport.standNear(player, sl, wanted, 2);
        return spot == null ? player.position() : spot;
    }

    /** They walk as you walk and strike as you strike. */
    private static void follows(ServerPlayer player, ServerLevel sl, Twins twins) {
        Later.repeat(sl, 1, SELF, tick -> {
            if (!Spells.casterStillHere(player, sl) || TWINS.get(player.getUUID()) != twins) {
                if (TWINS.get(player.getUUID()) == twins) endTwins(player);
                return false;
            }
            for (int i = 0; i < twins.bodies.size(); i++) {
                LivingEntity body = twins.bodies.get(i);
                if (!body.isAlive()) continue;
                if (tick % 2 == 0) {
                    Vec3 to = beside(player, sl, i), way = to.subtract(body.position());
                    Vec3 next = way.length() > 8 ? to : body.position().add(way.scale(Math.min(1, .7 / Math.max(.01, way.length()))));
                    body.teleportTo(next.x, next.y, next.z);
                }
                body.setYRot(player.getYRot());
                body.setYHeadRot(player.getYHeadRot());
                body.setXRot(player.getXRot());
                if (player.swinging && player.swingTime <= 1) body.swing(InteractionHand.MAIN_HAND);
            }
            return true;
        }, () -> { if (TWINS.get(player.getUUID()) == twins) endTwins(player); });
    }

    /** If you are killed, one of the others was you. */
    private static void wards(ServerPlayer player, Twins twins, int ticks) {
        DeathWard.armWhen(player, "door_yourself", ticks, .5f, 20, () -> twins.bodies.stream().anyMatch(LivingEntity::isAlive), (saved, source, sl) -> {
            LivingEntity other = twins.bodies.stream().filter(LivingEntity::isAlive).findFirst().orElse(null);
            if (other == null) return;
            Vec3 there = other.position();
            ReplicationFx.personGone(Eyes.all(sl), saved.position(), 1);
            FalseBody.end(other);
            if (saved.level() == sl) saved.teleportTo(there.x, there.y, there.z);
            int left = (int) (twins.until - sl.getGameTime());
            if (left > 0) Later.run(sl, 1, () -> { if (saved.isAlive()) wards(player, twins, left); });
        });
    }

    static boolean hasTwins(LivingEntity one) { return TWINS.containsKey(one.getUUID()); }

    static List<LivingEntity> twins(LivingEntity one) { return TWINS.containsKey(one.getUUID()) ? TWINS.get(one.getUUID()).bodies : List.of(); }

    private static void endTwins(ServerPlayer player) {
        Twins twins = TWINS.remove(player.getUUID());
        if (twins == null) return;
        for (LivingEntity body : twins.bodies) if (body.isAlive()) {
            if (body.level() instanceof ServerLevel sl) ReplicationFx.personGone(Eyes.all(sl), body.position(), 1);
            FalseBody.end(body);
        }
        if (DeathWard.isArmedBy(player, "door_yourself")) DeathWard.disarm(player);
    }

    // ---------- an authority ----------

    private static List<AbilityCatalog.Power> godly(String pathway) { return AbilityCatalog.soulPowers(pathway, 0).stream().filter(one -> one.sequence() == 0 && one.cast().entry() != null).toList(); }

    /** The Pathways whose Sequence 0 abilities work in other hands. */
    static List<String> authorities() {
        Set<String> all = new TreeSet<>();
        for (AbilityWheel wheel : AbilityWheel.registered()) if (!wheel.pathway().equals("none") && !wheel.pathway().equals(DoorPathway.PATHWAY)) all.add(wheel.pathway());
        return all.stream().filter(one -> !godly(one).isEmpty()).toList();
    }

    static void chooseAuthority(ServerPlayer player) {
        List<String> names = authorities();
        String now = Kept.chosen(player, "authority");
        AbilityList list = AbilityList.create("door_authority").title("Whose authority?");
        for (String name : names) list.row(godly(name).getFirst().icon(), name, godly(name).size() + (godly(name).size() == 1 ? " ability" : " abilities")).description(String.join(", ", godly(name).stream().map(AbilityCatalog::shortName).toList())).marked(name.equals(now));
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, "authority", names.get(picks.getFirst())); }).open(player);
    }

    static AbilityWheel.Result authority(ServerPlayer player, ServerLevel sl) {
        String pathway = Kept.chosen(player, "authority");
        List<AbilityCatalog.Power> all = pathway.isEmpty() ? List.of() : godly(pathway);
        if (all.isEmpty()) {
            chooseAuthority(player);
            return AbilityWheel.Result.FREE;
        }
        List<AbilityWheel.Entry> entries = new ArrayList<>();
        for (AbilityCatalog.Power one : all) entries.add(AbilityWheel.guest("lent/" + one.cast().entry().key(), one.cast().entry(), one.cast().entry().description(player), pathway,
                (you, level) -> Beyonder.castAs(you, 0, () -> Echo.weaker(you, BORROWED, () -> Casts.recast(you, one.cast()))) ? AbilityWheel.Result.DONE : AbilityWheel.Result.REFUSED));
        AUTHORITY_OF.put(player.getUUID(), new Lent(pathway, sl.getGameTime() + AUTHORITY, entries));
        ReplicationFx.authority(Eyes.all(sl), player, AUTHORITY, "door_crown_" + player.getId());
        DoorsFx.emblem(Eyes.all(sl), pathway.toLowerCase(java.util.Locale.ROOT).replace(' ', '_'), player.position().subtract(Spells.flatLook(player).scale(1.2)), player.getYRot() + 180, 100, "door_emblem_" + player.getId());
        Later.run(sl, 2, () -> { if (Spells.casterStillHere(player, sl)) DoorPathway.REPLICATION_KEY.open(player); });
        return AbilityWheel.Result.DONE;
    }

    /** What key 4 holds besides its own while an authority is borrowed. */
    static List<AbilityWheel.Entry> lent(Player player) {
        Lent lent = AUTHORITY_OF.isEmpty() ? null : AUTHORITY_OF.get(player.getUUID());
        return lent == null || lent.until <= player.level().getGameTime() ? List.of() : lent.entries;
    }

    static void second(ServerPlayer player) {
        Lent lent = AUTHORITY_OF.isEmpty() ? null : AUTHORITY_OF.get(player.getUUID());
        if (lent == null || lent.until > player.level().getGameTime()) return;
        AUTHORITY_OF.remove(player.getUUID());
        ReplicationFx.authorityEnds(Eyes.all(player.level()), player, "door_crown_" + player.getId());
    }

    static void forget(ServerPlayer player) {
        endTwins(player);
        AUTHORITY_OF.remove(player.getUUID());
    }

    static void stops() {
        TWINS.clear();
        CALLED.clear();
        AUTHORITY_OF.clear();
    }
}
