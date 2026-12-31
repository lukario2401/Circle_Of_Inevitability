package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Fear;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Illusion: what one paints into the world. Every picture is a Lie: it does nothing until somebody believes it. One more picture: its looks in FoolingFx.Picture, and
 * one paint(...) below: what creatures do as long as it is only painted, what it does to whoever believes it, and what it goes on doing to them.
 */
final class Painting {

    static final double REACH = 24, TIES = 2;
    static final int LASTS = 400, CLIMBS = 40, HOLDS = 40, KNEELS = 60, DAZED = 20, BEAST_EVERY = 25;
    static final float FIRE = 3, PIT = 8, BEAST = 12, STRANGER = 5, END = .1f;
    static final int STRANGERS = 10;

    interface Seen { void does(Lies.Lie lie, ServerLevel sl, LivingEntity who); }
    interface Beat { void beats(Lies.Lie lie, ServerLevel sl); }

    /** 'size': how large its place is, in blocks from the middle. */
    record Paint(double size, String says, Seen painted, Seen believed, Beat goesOn) {}

    static final Map<FoolingFx.Picture, Paint> PAINTS = new EnumMap<>(FoolingFx.Picture.class);
    private static final Map<Lies.Lie, Vec3[]> WALLS = new WeakHashMap<>();

    static {
        paint(FoolingFx.Picture.FIRE, 2.5, "They walk around it. Once they believe it, it burns them: 3 damage a second.", Painting::turnsAway,
                (lie, sl, who) -> FoolingFx.fireBurns(Eyes.all(sl), who, 40, FoolPathway.tag("painted_fire", who)),
                (lie, sl) -> { if (lie.age() % 20 == 0) for (LivingEntity one : believersIn(lie, sl, 2.5)) {
                    FoolPathway.strikeFlat(lie.you, one, FoolPathway.grown(lie.you, 7, FIRE), FoolPathway.How.PLAIN);
                    FoolingFx.fireBurns(Eyes.all(sl), one, 24, FoolPathway.tag("painted_fire", one));
                } });
        paint(FoolingFx.Picture.PIT, 2.5, "They stop at the edge. Once they believe it, they fall in: 8 damage, and 2 seconds to climb out.", Painting::turnsAway, (lie, sl, who) -> {
            FoolingFx.pitSwallows(Eyes.all(sl), lie.at(), lie.size);
            FoolPathway.strikeFlat(lie.you, who, FoolPathway.grown(lie.you, 7, PIT), FoolPathway.How.PLAIN);
            holds(lie.you, who, "pit", CLIMBS);
        }, (lie, sl) -> {});
        paint(FoolingFx.Picture.WALL, 2.5, "They look for a way around. Once they believe it, they can't get through, and neither can their shots.", Painting::turnsAway,
                (lie, sl, who) -> FoolingFx.wallStops(Eyes.all(sl), lie.at().add(0, 1.5, 0), who.position().subtract(lie.at()).multiply(1, 0, 1).normalize()), Painting::wall);
        paint(FoolingFx.Picture.BEAST, 2, "They run from it or strike at it. Once they believe it, it strikes back as hard as a Ravager.", (lie, sl, who) -> { if (!Spells.isBoss(who)) Fear.apply(who, lie.you, 20); }, (lie, sl, who) -> {}, (lie, sl) -> {
            if (lie.age() % BEAST_EVERY != 0) return;
            LivingEntity one = Spells.nearest(believersIn(lie, sl, 5), lie.at());
            if (one == null) return;
            float yaw = Spells.yawOf(one.position().subtract(lie.at()));
            FoolingFx.beastStrikes(Eyes.all(sl), lie.at(), yaw, lie.size, tag(lie));
            Later.run(sl, FoolingFx.BEAST_STRIKES, () -> {
                FoolPathway.strikeFlat(lie.you, one, FoolPathway.grown(lie.you, 7, BEAST), FoolPathway.How.PLAIN);
                Spells.push(one, lie.at(), .7, .25);
                if (lie.left() > 0) FoolingFx.painted(Eyes.all(sl), FoolingFx.Picture.BEAST, lie.at(), yaw, lie.size, lie.left(), tag(lie));
            });
        });
        paint(FoolingFx.Picture.THUNDER, 6, "They look where it came from. Once they believe it, they are deaf and dazed for a second.", (lie, sl, who) -> Spells.face(who, lie.at()), (lie, sl, who) -> {
            FoolingFx.thunderDeafens(Eyes.all(sl), who);
            Deafened.apply(who, FoolPathway.grownTime(lie.you, 7, DAZED));
            holds(lie.you, who, "thunder", DAZED);
        }, (lie, sl) -> {});
        paint(FoolingFx.Picture.TREASURE, 1.5, "They come closer to look. Then the lid shuts over their hand and holds them for 2 seconds.", (lie, sl, who) -> { if (who instanceof Mob mob) mob.getNavigation().moveTo(lie.at().x, lie.at().y, lie.at().z, 1.1); }, (lie, sl, who) -> {
            FoolingFx.treasureShuts(Eyes.all(sl), lie.at(), 0, lie.size, HOLDS, tag(lie));
            holds(lie.you, who, "treasure", HOLDS);
        }, (lie, sl) -> {});
        paint(FoolingFx.Picture.CROWD, 4, "Ten strangers stand between you and them. Once somebody believes it, each of the ten strikes once.", (lie, sl, who) -> { if (who instanceof Mob mob && mob.getTarget() == lie.you && mob.distanceTo(lie.you) > 4) LoseTrack.forget(mob, lie.you); },
                (lie, sl, who) -> { for (int n = 0; n < STRANGERS; n++) {
                    int number = n;
                    Later.run(sl, 2 + 3 * n, () -> {
                        if (!who.isAlive()) return;
                        FoolingFx.strangerStrikes(Eyes.all(sl), stranger(lie, number), Spells.yawOf(who.position().subtract(lie.at())), number);
                        who.invulnerableTime = 0;
                        FoolPathway.strikeFlat(lie.you, who, FoolPathway.grown(lie.you, 5, STRANGER), FoolPathway.How.PLAIN);
                    });
                } }, (lie, sl) -> {});
        paint(FoolingFx.Picture.END_OF_THE_WORLD, 24, "The sky comes down, and everybody looks up. Whoever believes it kneels for 3 seconds and loses a tenth of their health.", (lie, sl, who) -> Spells.face(who, who.position().add(0, 20, 0)), (lie, sl, who) -> {
            holds(lie.you, who, "end", KNEELS);
            FoolPathway.strikeFlat(lie.you, who, who.getMaxHealth() * END, FoolPathway.How.TRUE);
        }, (lie, sl) -> {});
        PAINTS.put(FoolingFx.Picture.MADE_UP, new Paint(1, "Somebody you made up. They live, they trade, they remember you, and they never learn that they were made up.", null, null, null));
    }

    private Painting() {}

    private static void paint(FoolingFx.Picture picture, double size, String says, Seen painted, Seen believed, Beat goesOn) { PAINTS.put(picture, new Paint(size, says, painted, believed, goesOn)); }

    // ---------- choosing ----------

    static void choose(ServerPlayer player) {
        int sequence = FoolPathway.sequenceOf(player);
        String chosen = Kept.chosen(player, "illusion", "wall"), how = how(player);
        AbilityList list = AbilityList.create("fool_paint").title("Paint").hint("Up to 24 blocks away");
        for (FoolingFx.Picture one : FoolingFx.Picture.values()) list.row(FoolPathway.icon("paint_" + one.id), one.title, sequence > one.from ? "Sequence " + one.from : "").description(PAINTS.get(one).says).locked(sequence > one.from).marked(one.id.equals(chosen));
        if (sequence == 0) list.side("It is").sideRow(FoolPathway.icon("illusion"), "A Lie", "the usual price").sideMarked(how.equals("lie")).sideRow(FoolPathway.icon("illusion"), "True at once", "three times the price").sideMarked(how.equals("true"))
                .sideRow(FoolPathway.icon("illusion"), "True for good", "five times the price").sideMarked(how.equals("good")).onSidePick((you, pick) -> {
                    Kept.choose(you, "illusion_how", pick == 1 ? "true" : pick == 2 ? "good" : "lie");
                    choose(you);
                });
        list.onPick((you, picks) -> { if (!picks.isEmpty() && picks.getFirst() >= 0) Kept.choose(you, "illusion", FoolingFx.Picture.values()[picks.getFirst()].id); }).open(player);
    }

    private static String how(Player player) { return FoolPathway.sequenceOf(player) == 0 ? Kept.chosen(player, "illusion_how", "lie") : "lie"; }

    static int price(Player player, double price) {
        int usual = FoolPathway.price(player, "illusion", price);
        return switch (how(player)) { case "true" -> usual * 3; case "good" -> usual * 5; default -> usual; };
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        FoolingFx.Picture picture = FoolingFx.Picture.WALL;
        for (FoolingFx.Picture one : FoolingFx.Picture.values()) if (one.id.equals(Kept.chosen(player, "illusion", "wall")) && FoolPathway.sequenceOf(player) <= one.from) picture = one;
        Vec3 at = Spells.aimGround(player, sl, FoolPathway.grownReach(player, 7, REACH));
        LivingEntity on = FoolPathway.sequenceOf(player) <= 1 ? Spells.aimEnemy(player, sl, FoolPathway.grownReach(player, 7, REACH)) : null;
        paints(player, sl, picture, at, on, how(player));
        return AbilityWheel.Result.DONE;
    }

    // ---------- painting ----------

    static void paints(LivingEntity you, ServerLevel sl, FoolingFx.Picture picture, Vec3 at, @Nullable LivingEntity tied, String how) {
        int sequence = FoolPathway.sequenceOf(you);
        float yaw = you.getYRot(), size = sequence <= 4 ? 2 : 1;
        Eyes all = Eyes.all(sl);
        if (picture == FoolingFx.Picture.MADE_UP) {
            FoolingFx.madeUp(all, at, yaw + 180);
            Later.run(sl, FoolingFx.MADE_UP, () -> madeUp(you, sl, at, yaw + 180));
            return;
        }
        Paint paint = PAINTS.get(picture);
        int ticks = FoolPathway.grownTime(you, 7, LASTS);
        int begins = picture == FoolingFx.Picture.END_OF_THE_WORLD ? FoolingFx.SKY_LANDS : FoolingFx.PAINTED;
        Vec3 place = picture == FoolingFx.Picture.CROWD ? you.position().add(at.subtract(you.position()).multiply(1, 0, 1).normalize().scale(4)) : tied != null ? tied.position() : at;
        Lies.Lie lie = Lies.of(you, sl, place, "painted_" + picture.id).shape(picture.lie, size).lasts(ticks);
        if (picture == FoolingFx.Picture.END_OF_THE_WORLD) FoolingFx.skyFalls(all, place, paint.size);
        else if (picture == FoolingFx.Picture.CROWD) for (int n = 0; n < STRANGERS; n++) FoolingFx.stranger(all, stranger(lie, n), yaw, n, ticks, tag(lie) + "_" + n);
        else FoolingFx.paints(all, picture, place, yaw, size, how.equals("good") ? 100000 : ticks, tag(lie));
        Later.run(sl, begins, () -> {
            if (!you.isAlive()) return;
            lie.sound().whenTrue((one, who) -> paint.believed.does(one, sl, who)).every((one, level) -> beat(one, level, picture, paint, tied, yaw)).onEnd(one -> {
                if (picture != FoolingFx.Picture.CROWD && picture != FoolingFx.Picture.END_OF_THE_WORLD) FoolingFx.runsAway(all, one.at(), yaw, one.size, tag(one));
            });
            if (how.equals("good")) lie.forEver();
            lie.put();
            if (!how.equals("lie")) {
                lie.trueForAll();
                for (LivingEntity one : seers(lie, sl, paint.size * size + 1)) paint.believed.does(lie, sl, one);
            }
        });
    }

    private static List<LivingEntity> seers(Lies.Lie lie, ServerLevel sl, double radius) {
        List<LivingEntity> all = FoolPathway.foes(lie.you, sl, lie.at(), radius);
        all.removeIf(one -> !Spells.clearLine(one, sl, one.getEyePosition(), lie.at().add(0, 1, 0)));
        return all;
    }

    private static List<LivingEntity> believersIn(Lies.Lie lie, ServerLevel sl, double radius) {
        List<LivingEntity> all = FoolPathway.foes(lie.you, sl, lie.at(), radius * lie.size);
        all.removeIf(one -> !lie.isTrueFor(one));
        return all;
    }

    private static void beat(Lies.Lie lie, ServerLevel sl, FoolingFx.Picture picture, Paint paint, @Nullable LivingEntity tied, float yaw) {
        double place = paint.size * lie.size;
        if (tied != null && tied.isAlive() && tied.level() == sl) moves(lie, sl, tied.position());
        else if (picture != FoolingFx.Picture.WALL && FoolPathway.sequenceOf(lie.you) <= 6 && lie.age() % 2 == 0 && Spells.nearest(FoolPathway.foes(lie.you, sl, lie.at(), 12), lie.at()) instanceof LivingEntity one) {      // it goes along with whoever it is meant for
            Vec3 way = one.position().subtract(lie.at());
            if (way.length() > place) moves(lie, sl, lie.at().add(way.normalize().scale(.25)));
        }
        if (lie.age() % 10 == 0) for (LivingEntity one : seers(lie, sl, place + 4)) if (!lie.isTrueFor(one)) {
            if (one instanceof Player ? one.position().distanceTo(lie.at()) <= place : one.position().distanceTo(lie.at()) <= place + 1 || sl.getRandom().nextInt(6) == 0) lie.believe(one);
            if (!lie.isTrueFor(one)) paint.painted.does(lie, sl, one);
        }
        if (lie.isBelieved()) paint.goesOn.beats(lie, sl);
    }

    private static void moves(Lies.Lie lie, ServerLevel sl, Vec3 to) {
        if (to.distanceToSqr(lie.at) < .001) return;
        Vec3 way = to.subtract(lie.at);
        lie.at = to;
        Eyes.all(sl).move(tag(lie), to, way);
    }

    static String tag(Lies.Lie lie) { return "fool_painted_" + System.identityHashCode(lie); }

    private static Vec3 stranger(Lies.Lie lie, int n) { return Spells.spotAround(lie.at(), n * 36 + 7, 1.2 + n % 3); }

    private static void turnsAway(Lies.Lie lie, ServerLevel sl, LivingEntity who) {
        if (!(who instanceof Mob mob)) return;
        Vec3 out = who.position().subtract(lie.at()).multiply(1, 0, 1), side = Spells.turned(out, 60).normalize().scale(4 * lie.size);
        mob.getNavigation().moveTo(lie.at().x + side.x, who.getY(), lie.at().z + side.z, 1);
    }

    private static void holds(LivingEntity you, LivingEntity who, String trick, int ticks) {
        int time = FoolPathway.hold(you, who, trick, 7, ticks);
        if (time > 0) Root.applyOwned(who, "fool_" + trick, time, RootRestriction.EVERYTHING);
    }

    /** Five blocks wide and four high, across the way you looked. Whoever believes it does not get through, and neither do their shots. */
    private static void wall(Lies.Lie lie, ServerLevel sl) {
        Vec3 across = WALLS.computeIfAbsent(lie, one -> {
            Vec3 way = one.at().subtract(one.you.position()).multiply(1, 0, 1);
            way = way.lengthSqr() < .01 ? Spells.flatLook(one.you) : way.normalize();
            return new Vec3[]{way};
        })[0];
        double half = 2.5 * lie.size, high = 4 * lie.size;
        Vec3 along = new Vec3(-across.z, 0, across.x);
        AABB box = new AABB(lie.at(), lie.at()).inflate(half + 2, high, half + 2);
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, box, one -> lie.isTrueFor(one) && one != lie.you && !Spells.isFriend(lie.you, one))) {
            Vec3 from = one.position().subtract(lie.at());
            double off = from.dot(across);
            if (Math.abs(from.dot(along)) > half || from.y > high || from.y < -2 || Math.abs(off) > 1) continue;
            Vec3 out = across.scale(off >= 0 ? 1 : -1);
            Vec3 v = one.getDeltaMovement();
            double into = v.dot(out);
            one.setDeltaMovement(v.subtract(out.scale(Math.min(0, into))).add(out.scale(.18)));
            one.hurtMarked = true;
            if (lie.age() % 15 == 0) FoolingFx.wallStops(Eyes.all(sl), lie.at().add(along.scale(from.dot(along))).add(0, 1.2, 0), out);
        }
        for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, box, one -> one.isAlive() && one.getOwner() instanceof LivingEntity owner && owner != lie.you && !Spells.isFriend(lie.you, owner) && lie.isTrueFor(owner))) {
            Vec3 now = shot.position().subtract(lie.at()), next = now.add(shot.getDeltaMovement());
            if (now.dot(across) * next.dot(across) > 0 || Math.abs(now.dot(along)) > half || now.y > high) continue;
            FoolingFx.wallStops(Eyes.all(sl), shot.position(), across.scale(now.dot(across) >= 0 ? 1 : -1));
            shot.discard();
        }
        if (FoolPathway.sequenceOf(lie.you) > 2) return;                                                // your friends can stand on it
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, box, one -> one == lie.you || Spells.isFriend(lie.you, one))) {
            Vec3 from = one.position().subtract(lie.at());
            if (Math.abs(from.dot(along)) > half || Math.abs(from.dot(across)) > .6 || Math.abs(from.y - high) > .5 || one.getDeltaMovement().y > 0) continue;
            one.setDeltaMovement(one.getDeltaMovement().x, Math.max(0, (high - from.y) * .4), one.getDeltaMovement().z);
            one.fallDistance = 0;
            one.setOnGround(true);
            one.hurtMarked = true;
        }
    }

    /** They live, they trade, and they never learn that they were made up. */
    static @Nullable Villager madeUp(LivingEntity you, ServerLevel sl, Vec3 at, float yaw) {
        Villager made = EntityTypes.VILLAGER.create(sl, EntitySpawnReason.TRIGGERED);
        if (made == null) return null;
        made.snapTo(at.x, at.y, at.z, yaw, 0);
        made.finalizeSpawn(sl, sl.getCurrentDifficultyAt(BlockPos.containing(at)), EntitySpawnReason.TRIGGERED, null);
        var jobs = BuiltInRegistries.VILLAGER_PROFESSION.listElements().filter(job -> !job.is(VillagerProfession.NONE) && !job.is(VillagerProfession.NITWIT)).toList();
        made.setVillagerData(made.getVillagerData().withProfession(jobs.get(sl.getRandom().nextInt(jobs.size()))).withLevel(3));
        made.setVillagerXp(70);
        ItemStack held = you.getMainHandItem();
        List<String> names = List.of("Dwayne", "Melissa", "Benson", "Audrey", "Alger", "Derrick", "Emlyn", "Leonard", "Fors", "Xio");
        made.setCustomName(held.is(Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME) ? held.getHoverName() : Component.literal(names.get(sl.getRandom().nextInt(names.size()))));
        made.setPersistenceRequired();
        made.addTag("fool_made_up");
        sl.addFreshEntity(made);
        return made;
    }
}
