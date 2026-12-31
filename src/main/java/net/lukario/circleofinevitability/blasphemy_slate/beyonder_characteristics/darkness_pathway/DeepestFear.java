package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.HorrorFx.Fear;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Fleeing;
import net.lukario.circleofinevitability.combat.Gaze;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Nemesis;
import net.lukario.circleofinevitability.combat.Paces;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Deafened;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Your Deepest Fear: what somebody fears most steps out of the dark in front of them and strikes. Who fears what is one line each in FEARS, the first that
 * fits counts:
 *
 *   fears("Creepers and Phantoms", Fear.CAT, EntityTypes.CREEPER, EntityTypes.PHANTOM);
 *   fears("Wardens", Fear.SILENCE, one -> ..., (one, ticks) -> ...);          // with something more that it does to them
 *
 * A new thing to be afraid of is one value in HorrorFx.Fear (its model and its icon). The guide reads this list.
 */
final class DeepestFear {

    static final double REACH = 24, OUTRUN = 16, STRIKES_FROM = 8;
    static final int LASTS = 160, EVERY = 5, SECOND = 20, SEES_THROUGH = 40, WAITS = 4, FOR_EVER = 72000;
    /** At Sequence 0 it goes after them: blocks in EVERY ticks (they outrun it, but only while they run), and strikes again after so long. */
    static final double FOLLOWS = 1.2;
    static final int AGAIN = 160;

    record Afraid(String who, Fear of, Predicate<LivingEntity> fits, BiConsumer<LivingEntity, Integer> also) {}

    static final List<Afraid> FEARS = new ArrayList<>();
    /** What has killed a player most often and has a figure of its own here. Everything else comes as WARDEN: what kills people. */
    private static final Map<EntityType<?>, Fear> KILLERS = Map.of(EntityTypes.WOLF, Fear.WOLF, EntityTypes.RAVAGER, Fear.RAVAGER, EntityTypes.WITCH, Fear.WITCH, EntityTypes.PIGLIN, Fear.PIGLIN,
            EntityTypes.PIGLIN_BRUTE, Fear.PIGLIN, EntityTypes.ZOMBIFIED_PIGLIN, Fear.PIGLIN);

    static {
        fears("Players whom nothing has killed yet, if they are Beyonders, and Beyonder creatures", Fear.LOST_CONTROL, one -> one instanceof ServerPlayer player ? Nemesis.of(player) == null && !SoulCore.getPathway(player).equals("none") : BeyonderMobs.isBeyonder(one), (one, ticks) -> {});
        fears("Creepers and Phantoms", Fear.CAT, EntityTypes.CREEPER, EntityTypes.PHANTOM);
        fears("Skeletons and their like", Fear.WOLF, EntityTypes.SKELETON, EntityTypes.STRAY, EntityTypes.BOGGED, EntityTypes.WITHER_SKELETON);
        fears("Spiders", Fear.ARMADILLO, EntityTypes.SPIDER, EntityTypes.CAVE_SPIDER);
        fears("Endermen, Blazes and Striders", Fear.WATER, EntityTypes.ENDERMAN, EntityTypes.BLAZE, EntityTypes.STRIDER);
        fears("Piglins", Fear.PIGLIN, EntityTypes.PIGLIN, EntityTypes.PIGLIN_BRUTE);
        fears("Ravagers", Fear.WITCH, EntityTypes.RAVAGER);
        fears("Villagers, Pillagers and their like", Fear.RAVAGER, one -> one instanceof AbstractVillager || one instanceof AbstractIllager, (one, ticks) -> {});
        fears("Zombies, Drowned and Husks", Fear.SUN, one -> one instanceof Zombie && one.getType() != EntityTypes.ZOMBIFIED_PIGLIN, (one, ticks) -> {});
        // it hears nothing any more, and stands still
        fears("Wardens", Fear.SILENCE, one -> one.getType() == EntityTypes.WARDEN, (one, ticks) -> {
            Deafened.apply(one, ticks);
            Root.applyOwned(one, "darkness_silence", ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES));
        });
        fears("The Wither and the Ender Dragon", Fear.GODDESS, EntityTypes.WITHER, EntityTypes.ENDER_DRAGON);
    }

    private static void fears(String who, Fear of, EntityType<?>... kinds) { fears(who, of, one -> List.of(kinds).contains(one.getType()), (one, ticks) -> {}); }

    private static void fears(String who, Fear of, Predicate<LivingEntity> fits, BiConsumer<LivingEntity, Integer> also) { FEARS.add(new Afraid(who, of, fits, also)); }

    /** It, as it stands before them. */
    private static final class Shape {
        final LivingEntity you, who;
        final ServerLevel sl;
        final Fear fear;
        final int sequence;
        final long begun, until;
        final Eyes eyes;
        final Paces paces = new Paces();
        Vec3 at, before;
        long busy, strikes;

        Shape(LivingEntity you, LivingEntity who, ServerLevel sl, Fear fear, int sequence, int ticks, Eyes eyes) {
            this.you = you;
            this.who = who;
            this.sl = sl;
            this.fear = fear;
            this.sequence = sequence;
            this.eyes = eyes;
            at = HorrorFx.fearSpot(who, fear);
            before = who.position();
            begun = sl.getGameTime();
            until = begun + ticks;
            strikes = begun + HorrorFx.FEAR_STANDS + WAITS;
        }

        String tag() { return DarknessPathway.tag("fear", who); }

        float yaw() { return Spells.yawOf(who.position().subtract(at)); }
    }

    private static final Map<UUID, Shape> ALL = new HashMap<>();

    private DeepestFear() {}

    static Fear of(LivingEntity one) {
        for (Afraid afraid : FEARS) if (afraid.fits.test(one)) return afraid.of;
        if (!(one instanceof ServerPlayer player)) return Fear.OWN_CORPSE;
        EntityType<?> killer = Nemesis.of(player);
        return killer == null ? Fear.WARDEN : KILLERS.getOrDefault(killer, Fear.WARDEN);
    }

    static boolean haunts(LivingEntity one) { return ALL.containsKey(one.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        double reach = DarknessPathway.grownReach(player, 3, REACH);
        LivingEntity target = Spells.aimEnemy(player, sl, reach);
        if (target == null) return DarknessPathway.refuse(player, "Look at an enemy within " + (int) reach + " blocks.");
        if (haunts(target)) return DarknessPathway.refuse(player, "What it fears is already there.");
        Fear fear = comes(player, sl, target);
        player.sendOverlayMessage(Component.literal("Its deepest fear: " + fear.title.toLowerCase(java.util.Locale.ROOT) + "."));
        return AbilityWheel.Result.DONE;
    }

    static Fear comes(LivingEntity you, ServerLevel sl, LivingEntity target) {
        Fear fear = of(target);
        int sequence = DarknessPathway.sequenceOf(you), ticks = sequence == 0 ? FOR_EVER : HorrorFx.FEAR_STANDS + DarknessPathway.grownTime(you, 3, DarknessPathway.great(target) ? LASTS / 2 : LASTS);
        Shape shape = new Shape(you, target, sl, fear, sequence, ticks, sequence > 2 ? Eyes.all(sl) : seenBy(sl, you, target));
        ALL.put(target.getUUID(), shape);
        HorrorFx.fearComes(shape.eyes, target, fear, ticks, shape.tag());
        for (Afraid afraid : FEARS) if (afraid.of == fear && afraid.fits.test(target)) {
            afraid.also.accept(target, Math.min(ticks, DarknessPathway.great(target) ? LASTS / 2 : LASTS));
            break;
        }
        if (target instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal(sequence >= 2 ? "It is what you fear most. Stand still and look at it." : "It is what you fear most. Run."));
        Tide.touched(you, target);
        return fear;
    }

    /** From Sequence 2 on nobody sees it but them, and you. */
    private static Eyes seenBy(ServerLevel sl, LivingEntity you, LivingEntity target) {
        List<ServerPlayer> all = new ArrayList<>();
        if (you instanceof ServerPlayer player) all.add(player);
        if (target instanceof ServerPlayer player) all.add(player);
        return Eyes.only(sl, all);
    }

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Shape shape : List.copyOf(ALL.values())) {
            LivingEntity who = shape.who;
            long now = shape.sl.getGameTime(), age = now - shape.begun;
            if (now >= shape.until || !who.isAlive() || who.isRemoved() || who.level() != shape.sl || !shape.you.isAlive() || shape.you.isRemoved()) {
                goes(shape);
                continue;
            }
            if (now == shape.strikes) strikes(shape, now);
            if (age < HorrorFx.FEAR_STANDS || age % EVERY != 0) continue;
            double walked = shape.paces.walked(who), far = who.position().distanceTo(shape.at);
            if (shape.sequence > 0 && far > OUTRUN) {                                              // outrun
                goes(shape);
                continue;
            }
            if (shape.sequence == 0 && now > shape.busy) follows(shape, far);
            if (shape.sequence >= 2 && DarknessPathway.great(who) && Gaze.stare(who, shape.tag(), walked < .05 && Gaze.looking(who, shape.at.add(0, shape.fear.high / 2, 0), 35, REACH), EVERY, SEES_THROUGH) >= 1) {
                seenThrough(shape);
                continue;
            }
            if (age % SECOND >= EVERY) continue;
            if (Fleeing.away(shape.before, who.position(), shape.at) >= 1) Tide.raise(shape.you, who, 1);
            shape.before = who.position();
            if (who instanceof Mob mob && !DarknessPathway.great(mob)) runs(mob, shape.at);
        }
    }

    /** It strikes whoever still stands before it: a few steps to the side in time are enough. */
    private static void strikes(Shape shape, long now) {
        shape.strikes = shape.sequence == 0 ? now + AGAIN : -1;
        LivingEntity who = shape.who;
        if (who.position().distanceTo(shape.at) > STRIKES_FROM) return;
        shape.busy = now + HorrorFx.FEAR_STRIKES + 14;
        HorrorFx.fearStrikes(shape.eyes, shape.at, who, shape.fear, shape.tag());
        Later.run(shape.sl, HorrorFx.FEAR_STRIKES, () -> {
            if (ALL.get(who.getUUID()) == shape && who.isAlive() && who.level() == shape.sl) DarknessPathway.strike(shape.you, who, DarknessGrowth.FEAR.floatAt(shape.sequence), DarknessPathway.How.PLAIN);
        });
    }

    /** At Sequence 0 it does not stay behind. */
    private static void follows(Shape shape, double far) {
        double near = 1.4 + .55 * shape.fear.high + shape.who.getBbWidth() / 2;
        if (far <= near + .3) return;
        Vec3 way = shape.who.position().subtract(shape.at).normalize();
        shape.at = shape.at.add(way.scale(Math.min(FOLLOWS, far - near)));
        shape.eyes.move(shape.tag(), shape.at, way);
    }

    /** A creature does not stand and look: it runs. */
    private static void runs(Mob mob, Vec3 from) {
        Vec3 away = mob.position().subtract(from).multiply(1, 0, 1);
        if (away.lengthSqr() < .01) return;
        Vec3 to = mob.position().add(away.normalize().scale(8));
        mob.setTarget(null);
        mob.getNavigation().moveTo(to.x, to.y, to.z, 1.3);
    }

    private static void seenThrough(Shape shape) {
        ALL.remove(shape.who.getUUID(), shape);
        Gaze.forget(shape.who, shape.tag());
        HorrorFx.seenThrough(shape.eyes, shape.at, shape.yaw(), shape.fear, shape.tag());
        if (shape.who instanceof ServerPlayer player) DarknessHud.sign(player, DarknessHud.Sign.SEEN_THROUGH, 40);
    }

    private static void goes(Shape shape) {
        if (!ALL.remove(shape.who.getUUID(), shape)) return;
        Gaze.forget(shape.who, shape.tag());
        HorrorFx.fearGoes(shape.eyes, shape.at, shape.yaw(), shape.fear, shape.tag());
    }

    /** They leave, or whoever sent it does. */
    static void forget(LivingEntity who) { for (Shape shape : List.copyOf(ALL.values())) if (shape.who == who || shape.you == who) goes(shape); }

    static void stops() { ALL.clear(); }
}
