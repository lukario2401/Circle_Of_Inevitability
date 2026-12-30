package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.FxPlaces;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Nightmare Limbs: four black limbs out of your back. One of them strikes every second, whatever you do yourself, and they carry you up any wall. They are
 * your own flesh and blood: a blow you take tears at them too.
 */
final class NightmareLimbs {

    static final int LASTS = 400, FOR_EVER = 1 << 30, LOOK = 1200, STRIKES = 20, HORROR = 40, CARRIES_ENEMY = 60;
    static final double NEAR = 5, FAR = 8, CATCHES = 4;
    static final float HEALTH = 15, TORN = 4, WEAPON = .4f, FASTER = 1 / 3f;
    private static final net.minecraft.resources.Identifier SPEED = Physique.id("darkness_limbs_speed");

    private static final class Grown {
        final LivingEntity who;
        final DreamsFx.Limbs kind;
        final long began;
        long until, shown;
        int left = 4, strikes;
        float health;
        @Nullable LivingEntity carries;
        long carriesUntil;

        Grown(LivingEntity who, DreamsFx.Limbs kind, long now, int ticks) {
            this.who = who;
            this.kind = kind;
            this.began = now;
            this.until = now + ticks;
            this.health = whole();
        }

        float whole() { return DarknessPathway.sequenceOf(who) <= 4 ? 2 * HEALTH : HEALTH; }
    }

    private static final Map<UUID, Grown> GROWN = new HashMap<>();

    private NightmareLimbs() {}

    static boolean has(LivingEntity who) { return !GROWN.isEmpty() && GROWN.containsKey(who.getUUID()); }

    private static String tag(LivingEntity who) { return DarknessPathway.tag("limbs", who); }

    /** While they are there the key costs nothing: it takes them back, or from Sequence 5 on asks what one of them shall do. */
    static boolean takesBack(ServerPlayer player) { return has(player); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Grown grown = GROWN.get(player.getUUID());
        if (grown == null) {
            grows(player, sl, DarknessPathway.sequenceOf(player) == 0 ? FOR_EVER : LASTS);
            return AbilityWheel.Result.DONE;
        }
        if (DarknessPathway.sequenceOf(player) > 5) {
            ends(player);
            return AbilityWheel.Result.FREE;
        }
        LivingEntity aimed = Spells.aimLiving(player, sl, reach(player), false, one -> one != player);
        if (grown.carries == null && aimed == null) {
            ends(player);
            return AbilityWheel.Result.FREE;
        }
        AbilityList list = AbilityList.create("darkness_limbs").title("Nightmare Limbs");
        if (grown.carries != null) list.row(DarknessPathway.icon("nightmare_limbs"), "Put it down", grown.carries.getName().getString());
        else list.row(DarknessPathway.icon("nightmare_limbs"), "Carry it", aimed.getName().getString());
        list.row(DarknessPathway.icon("nightmare_limbs"), "Take them back", "");
        list.onPick((you, picks) -> {
            Grown now = GROWN.get(you.getUUID());
            if (picks.isEmpty() || now == null) return;
            if (picks.getFirst() == 1) ends(you);
            else if (now.carries != null) now.carries = null;
            else if (aimed != null && aimed.isAlive() && you.distanceTo(aimed) < FAR + 4) carries(now, aimed);
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    private static void carries(Grown grown, LivingEntity one) {
        boolean friend = !Spells.isEnemy(grown.who, one);
        int ticks = friend ? FOR_EVER : DarknessPathway.hold(grown.who, one, "carried", 5, CARRIES_ENEMY);
        if (ticks == 0 || Spells.cannotBeMoved(one)) return;
        grown.carries = one;
        grown.carriesUntil = one.level().getGameTime() + ticks;
    }

    static double reach(LivingEntity you) { return DarknessPathway.sequenceOf(you) <= 4 ? FAR : NEAR; }

    static void grows(LivingEntity you, ServerLevel sl, int ticks) {
        int sequence = DarknessPathway.sequenceOf(you);
        Grown grown = new Grown(you, DreamsFx.Limbs.at(sequence), sl.getGameTime(), ticks);
        GROWN.put(you.getUUID(), grown);
        DreamsFx.limbs(Eyes.all(sl), you, grown.kind, Math.min(ticks, LOOK), tag(you));
        grown.shown = sl.getGameTime() + LOOK - 20;
        if (sequence <= 4 && you.getAttribute(Attributes.MOVEMENT_SPEED) != null)
            you.getAttribute(Attributes.MOVEMENT_SPEED).addOrUpdateTransientModifier(new AttributeModifier(SPEED, FASTER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    static void ends(LivingEntity you) {
        Grown grown = GROWN.remove(you.getUUID());
        if (grown == null) return;
        if (you.getAttribute(Attributes.MOVEMENT_SPEED) != null) you.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SPEED);
        if (you.level() instanceof ServerLevel sl) DreamsFx.limbsEnd(Eyes.all(sl), you, tag(you));
        FallGuard.protect(you, 60);
    }

    static void tick(MinecraftServer server) {
        if (GROWN.isEmpty()) return;
        for (Grown grown : List.copyOf(GROWN.values())) {
            LivingEntity you = grown.who;
            if (!you.isAlive() || you.isRemoved() || !(you.level() instanceof ServerLevel sl) || sl.getGameTime() >= grown.until) {
                ends(you);
                continue;
            }
            long now = sl.getGameTime();
            if (now >= grown.shown) {
                DreamsFx.limbsLook(Eyes.all(sl), you, grown.kind, LOOK, tag(you));
                grown.shown = now + LOOK - 20;
            }
            DemonicWolf.climbs(you);
            if (grown.carries != null) holds(grown, sl, now);
            if ((now - grown.began) % STRIKES != STRIKES - 1) continue;
            strikes(grown, sl);
            if (DarknessPathway.sequenceOf(you) <= 1) catches(you, sl, grown);
        }
    }

    private static void strikes(Grown grown, ServerLevel sl) {
        LivingEntity you = grown.who;
        int sequence = DarknessPathway.sequenceOf(you);
        double reach = reach(you);
        LivingEntity target = Spells.enemiesAround(you, sl, you.position(), reach).stream().filter(one -> one != grown.carries && you.hasLineOfSight(one) && !Sleepers.isAsleep(one) && (sequence <= 6 || BodyKind.of(one) != BodyKind.SPIRIT))
                .min(Comparator.comparingDouble(you::distanceToSqr)).orElse(null);
        if (target == null) return;
        int limb = grown.strikes++ % grown.left;
        boolean scythe = sequence == 0 && limb == 0;
        DreamsFx.limbStrikes(Eyes.all(sl), you, grown.kind, limb, target, tag(you));
        float damage = DarknessGrowth.LIMBS.floatAt(sequence);
        boolean third = sequence <= 6 && grown.strikes % 3 == 0;
        Later.run(sl, DreamsFx.LIMB_HITS, () -> {
            if (!you.isAlive() || !target.isAlive() || target.level() != sl) return;
            hits(you, target, damage, third, sequence);
            // the scythe goes through everybody around
            if (scythe) for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), reach)) if (one != target) hits(you, one, damage, false, sequence);
        });
    }

    private static void hits(LivingEntity you, LivingEntity target, float damage, boolean third, int sequence) {
        float weapon = sequence <= 2 && you.getAttribute(Attributes.ATTACK_DAMAGE) != null && !you.getMainHandItem().isEmpty() ? (float) you.getAttributeValue(Attributes.ATTACK_DAMAGE) * WEAPON : 0;
        DarknessPathway.strike(you, target, damage + weapon, DarknessPathway.How.PLAIN);
        if (!target.isAlive()) return;
        if (third) Tide.raise(you, target, 1);
        if (sequence <= 3) Moods.horror(you, target, HORROR);
    }

    /** One arrow, bolt or thrown thing a second. */
    private static void catches(LivingEntity you, ServerLevel sl, Grown grown) {
        for (Projectile shot : Spells.hostileShotsAround(you, sl, you.position(), CATCHES)) {
            Vec3 at = shot.position();
            if (!Graft.projectileBack(shot, you, you)) continue;
            DreamsFx.limbHolds(Eyes.all(sl), you, grown.kind, 1, at);
            return;
        }
    }

    private static void holds(Grown grown, ServerLevel sl, long now) {
        LivingEntity you = grown.who, one = grown.carries;
        if (!one.isAlive() || one.level() != sl || now >= grown.carriesUntil || you.distanceTo(one) > 24) {
            grown.carries = null;
            FallGuard.protect(one, 40);
            return;
        }
        Vec3 spot = FxPlaces.beside(you, you.yBodyRot, .6, 1.8 + one.getBbWidth() / 2).add(0, 1, 0), way = spot.subtract(one.position());
        one.setDeltaMovement(way.length() > 1.2 ? way.normalize().scale(1.2) : way);
        one.fallDistance = 0;
        one.hurtMarked = true;
        if (Spells.isEnemy(you, one)) Root.applyOwned(one, "darkness_carried", 5, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK));
        if (now % 4 == 0) DreamsFx.limbHolds(Eyes.all(sl), you, grown.kind, 3, one.getBoundingBox().getCenter());
    }

    /** A blow you take tears at one of them as well. Each has 15 health, twice that from Sequence 4 on. */
    static void struck(LivingEntity you, float amount) {
        Grown grown = GROWN.isEmpty() ? null : GROWN.get(you.getUUID());
        if (grown == null || amount <= 0 || !(you.level() instanceof ServerLevel sl)) return;
        grown.health -= amount;
        if (grown.health > 0) return;
        grown.left--;
        grown.health = grown.whole();
        DreamsFx.limbTorn(Eyes.all(sl), you);
        if (grown.left <= 0) ends(you);
        if (DarknessPathway.sequenceOf(you) > 3) Later.run(sl, 1, () -> { if (you.isAlive()) Spells.payBlood(you, TORN, 1); });
    }

    static int left(LivingEntity you) { return GROWN.get(you.getUUID()) instanceof Grown grown ? grown.left : 0; }

    static void stops() { GROWN.clear(); }
}
