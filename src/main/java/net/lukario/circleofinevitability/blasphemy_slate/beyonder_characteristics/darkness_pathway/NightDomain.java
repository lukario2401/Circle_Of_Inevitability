package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Night Domain: pure darkness fills a place. Calm water for you and your friends, black water for your enemies, and from Sequence 1 on both at once.
 * In it your Night is 10, no light burns, and the Tide never falls.
 */
final class NightDomain {

    static final int LASTS = 600, COST = 9000, SINK = 2000, EVERY = 10, LIGHTS_OUT = 40, FOR_EVER = 72000;
    static final float SOFTER = .7f, DAMAGE = 3;
    private static final String HIDDEN = "darkness_domain";

    static final class Domain {
        final LivingEntity you;
        final ServerLevel level;
        final double radius;
        final int sequence;
        Vec3 at, shown;
        NightFx.Water water;
        long until, began;

        Domain(LivingEntity you, ServerLevel level, Vec3 at, double radius, NightFx.Water water, long now, long until, int sequence) {
            this.you = you;
            this.level = level;
            this.at = this.shown = at;
            this.radius = radius;
            this.water = water;
            this.began = now;
            this.until = until;
            this.sequence = sequence;
        }

        boolean has(LivingEntity one) { return one.level() == level && one.position().distanceToSqr(at) <= radius * radius; }
        boolean calm() { return water == NightFx.Water.CALM || sequence <= 1; }
        boolean black() { return water == NightFx.Water.BLACK || sequence <= 1; }
        int left() { return (int) Math.clamp(until - level.getGameTime(), 0, 1200); }
        String tag() { return DarknessPathway.tag("domain", you); }
    }

    private static final Map<UUID, Domain> DOMAINS = new HashMap<>();

    private NightDomain() {}

    // ---------- the key ----------

    static @Nullable Domain of(LivingEntity you) { return DOMAINS.get(you.getUUID()); }

    /** Nothing to turn it over; 2000 to sink into it and rise somewhere else in it. */
    static int price(ServerPlayer player, int cost) {
        if (of(player) == null) return DarknessPathway.price(player, "night_domain", cost);
        return DarknessPathway.sequenceOf(player) <= 3 ? (int) (SINK * DarknessPathway.cheaper(player)) : 0;
    }

    static NightFx.Water chosen(ServerPlayer player) { return Kept.chosen(player, "night_domain", "black").equals("calm") ? NightFx.Water.CALM : NightFx.Water.BLACK; }

    static void choose(ServerPlayer player) {
        Domain open = of(player);
        boolean both = DarknessPathway.sequenceOf(player) <= 1;
        AbilityList list = AbilityList.create("darkness_night_domain").title("Which water?").hint(open == null ? "The key opens it" : "It turns over at once");
        list.row(DarknessPathway.icon("domain_calm"), "Calm water", both ? "both" : "").marked(chosen(player) == NightFx.Water.CALM)
                .description("For you and your friends: 30% less damage. Poison, fire, curses and every other bad effect end three times as fast. Arrows and lightning are swallowed at its edge.");
        list.row(DarknessPathway.icon("domain_black"), "Black water", both ? "both" : "").marked(chosen(player) == NightFx.Water.BLACK)
                .description("For your enemies: 1 Tide every 2 seconds, 3 damage a second, and 1 Misfortune every 10 seconds.");
        if (open != null) list.row(DarknessPathway.icon("night_domain"), "Take it back", "").description("The darkness flows back into you.");
        list.onPick((you, picks) -> {
            if (picks.isEmpty()) return;
            if (picks.getFirst() == 2) {
                closes(you);
                return;
            }
            NightFx.Water water = picks.getFirst() == 0 ? NightFx.Water.CALM : NightFx.Water.BLACK;
            Kept.choose(you, "night_domain", water.id);
            if (of(you) instanceof Domain domain && domain.water != water) turns(domain);
        }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Domain open = of(player);
        if (open == null) {
            opens(player, sl, chosen(player));
            return AbilityWheel.Result.DONE;
        }
        if (open.sequence > 3) {
            turns(open);
            Kept.choose(player, "night_domain", open.water.id);
            return AbilityWheel.Result.FREE;
        }
        // sink into it, and rise where you look
        if (!open.has(player)) return DarknessPathway.refuse(player, "You have to stand in it.");
        Vec3 wanted = Spells.aimGround(player, sl, open.radius * 2);
        Vec3 there = wanted == null || wanted.distanceTo(open.at) > open.radius ? null : Teleport.standNear(player, sl, wanted, 3);
        if (there == null || !Teleport.canGo(player)) return DarknessPathway.refuse(player, "Look at a spot in it where you can stand.");
        NightFx.sinks(Eyes.all(sl), player);
        Later.run(sl, NightFx.SUNK, () -> {
            if (!player.isAlive() || player.level() != sl) return;
            Vec3 middle = open.at;
            if (!Teleport.of(player).fallGuard(40).go(sl, there)) return;
            open.at = middle;
            NightFx.surfaces(Eyes.all(sl), player, there);
        });
        return AbilityWheel.Result.DONE;
    }

    static void opens(LivingEntity you, ServerLevel sl, NightFx.Water water) {
        int sequence = DarknessPathway.sequenceOf(you);
        long now = sl.getGameTime();
        Domain domain = new Domain(you, sl, you.position(), DarknessGrowth.DOMAIN.at(sequence), water, now, sequence == 0 ? Long.MAX_VALUE / 2 : now + DarknessPathway.grownTime(you, 4, LASTS), sequence);
        DOMAINS.put(you.getUUID(), domain);
        NightFx.domainOpens(seenBy(domain), domain.at, domain.radius, water, domain.left(), domain.tag());
        if (sequence <= 2) Seclusion.at(domain.at, domain.radius).follows(you).silent().lasts(Integer.MAX_VALUE / 4).open(you, sl, HIDDEN);
    }

    /** From Sequence 2 on nobody outside sees it. */
    private static Eyes seenBy(Domain domain) {
        if (domain.sequence > 2) return Eyes.all(domain.level);
        return Eyes.only(domain.level, domain.level.players().stream().filter(one -> one == domain.you || domain.has(one) || Spells.isFriend(domain.you, one)).toList());
    }

    private static void turns(Domain domain) {
        domain.water = domain.water.other();
        NightFx.domainTurns(seenBy(domain), domain.at, domain.radius, domain.water, domain.left(), domain.tag());
    }

    static void closes(LivingEntity you) {
        Domain domain = DOMAINS.remove(you.getUUID());
        if (domain == null) return;
        NightFx.domainEnds(Eyes.all(domain.level), domain.at, domain.radius, domain.tag());
        Seclusion.close(you, HIDDEN);
    }

    // ---------- asking ----------

    /** In your own Domain, or in a friend's, it is always night. */
    static boolean covers(LivingEntity who) {
        for (Domain domain : DOMAINS.values()) if (domain.has(who) && (domain.you == who || Spells.isFriend(domain.you, who))) return true;
        return false;
    }

    /** Their enemy's Domain covers this spot. */
    static boolean enemyAt(LivingEntity one, ServerLevel sl, Vec3 at) {
        for (Domain domain : DOMAINS.values()) if (domain.level == sl && domain.at.distanceTo(at) <= domain.radius && domain.you != one && Spells.isEnemy(domain.you, one)) return true;
        return false;
    }

    /** One of yours stands in your water. */
    static boolean holds(@Nullable LivingEntity you, LivingEntity who) { return you != null && of(you) instanceof Domain domain && domain.has(who); }

    static List<LivingEntity> enemiesIn(LivingEntity you) {
        Domain domain = of(you);
        return domain == null ? List.of() : Spells.enemiesAround(you, domain.level, domain.at, domain.radius).stream().filter(domain::has).toList();
    }

    /** Calm water takes 30% of what strikes you and your friends. */
    static float softens(LivingEntity victim, float amount) {
        for (Domain domain : DOMAINS.values()) if (domain.calm() && domain.has(victim) && (domain.you == victim || Spells.isFriend(domain.you, victim))) return amount * SOFTER;
        return amount;
    }

    // ---------- time ----------

    static void tick(MinecraftServer server) {
        if (DOMAINS.isEmpty()) return;
        for (Domain domain : List.copyOf(DOMAINS.values())) {
            LivingEntity you = domain.you;
            if (!you.isAlive() || you.isRemoved() || you.level() != domain.level || domain.level.getGameTime() >= domain.until) {
                closes(you);
                continue;
            }
            if (domain.sequence <= 3) domain.at = you.position();
            if (domain.calm()) swallows(domain);
            long age = domain.level.getGameTime() - domain.began;
            if (age < NightFx.DOMAIN_FULL || age % EVERY != 0) continue;
            // it comes with you: shown again where it is now
            if (domain.at.distanceTo(domain.shown) > 2 || age % 200 == 0) {
                Eyes.all(domain.level).clear(domain.shown, domain.tag());
                domain.shown = domain.at;
                NightFx.domainStands(seenBy(domain), domain.at, domain.radius, domain.water, Math.min(220, domain.left()), domain.tag());
            }
            if (age % LIGHTS_OUT == 0) darkens(domain);
            if (domain.black()) drowns(domain, age);
            if (domain.calm()) soothes(domain);
        }
    }

    private static void darkens(Domain domain) {
        if (net.lukario.circleofinevitability.Config.darknessPutsOutLights) for (BlockPos pos : LightsOut.near(domain.level, domain.at, domain.radius, 64)) if (LightsOut.out(domain.you, domain.level, pos, domain.left() + 20)) NightFx.lightOut(seenBy(domain), Vec3.atCenterOf(pos));
        for (LivingEntity one : enemiesIn(domain.you)) LightsOut.keepOut(one, LIGHTS_OUT + 5);
    }

    private static void drowns(Domain domain, long age) {
        for (LivingEntity one : enemiesIn(domain.you)) {
            if (age % 40 == 0) Tide.raise(domain.you, one, 1);
            if (age % 20 == 0) BlackHair.quietly(() -> DarknessPathway.strike(domain.you, one, DarknessPathway.grown(domain.you, 4, DAMAGE), DarknessPathway.How.PLAIN));
            if (age % 200 == 0 && one.isAlive()) Curse.gives(domain.you, one, 1, Misfortune.MAX_LEVEL);
        }
    }

    /** Every bad effect ends three times as fast. */
    private static void soothes(Domain domain) {
        List<LivingEntity> yours = new java.util.ArrayList<>(Spells.alliesAround(domain.you, domain.level, domain.at, domain.radius));
        if (!yours.contains(domain.you)) yours.add(domain.you);
        for (LivingEntity one : yours) {
            if (!domain.has(one)) continue;
            one.clearFire();
            for (MobEffectInstance effect : List.copyOf(Spells.harmfulEffects(one))) {
                if (effect.isInfiniteDuration()) continue;
                int left = effect.getDuration() - 2 * EVERY;
                one.removeEffect(effect.getEffect());
                if (left > 0) one.addEffect(new MobEffectInstance(effect.getEffect(), left, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
            }
        }
    }

    /** Arrows are swallowed at its edge. */
    private static void swallows(Domain domain) {
        for (Projectile shot : Spells.hostileShotsAround(domain.you, domain.level, domain.at, domain.radius)) {
            Vec3 way = shot.getDeltaMovement();
            if (shot.position().subtract(way).distanceTo(domain.at) < domain.radius - 3 && shot.tickCount > 2 && way.lengthSqr() > .05) continue;      // shot from inside
            NightFx.swallows(seenBy(domain), shot.position(), way);
            shot.discard();
        }
    }

    /** No lightning strikes in it. */
    static boolean swallowsLightning(LivingEntity victim) {
        for (Domain domain : DOMAINS.values()) if (domain.calm() && domain.has(victim) && !Spells.isEnemy(domain.you, victim)) return true;
        return false;
    }

    static void forget(LivingEntity you) { closes(you); }

    static void stops() { DOMAINS.clear(); }
}
