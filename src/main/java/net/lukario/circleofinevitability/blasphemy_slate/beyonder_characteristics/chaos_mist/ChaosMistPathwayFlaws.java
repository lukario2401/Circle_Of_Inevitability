package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Crimes;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 7 of the Chaos Mist Pathway, what is true of everyone (Sequence 1): The Flaw in Everyone (each enemy is ruled by the one
 * flaw it was born with) and Gray Verdict (every enemy is guilty of the last thing it did).
 *
 * A creature keeps its flaw for life; Size Up shows it. A new flaw: one line in Flaw and what it does in rule(...).
 */
final class ChaosMistPathwayFlaws {

    static final int FLAW_COST = 35000, FLAW_TICKS = 200;
    static final double RADIUS = 32;
    static final float PRIDE_HURT = 1.4f;
    static final int VERDICT_COST = 40000, VERDICT_MOST = 24;

    enum Flaw {
        GREED("Greed", "it drops the fight and runs to the nearest thing worth having"),
        WRATH("Wrath", "it attacks whatever is closest"),
        PRIDE("Pride", "it will not block or step back, and takes 40% more damage"),
        FEAR("Fear", "it runs and uses no abilities"),
        ENVY("Envy", "it attacks the strongest of its own"),
        LOYALTY("Loyalty", "it stops fighting and stands in front of its nearest ally");

        final String title, words;

        Flaw(String title, String words) {
            this.title = title;
            this.words = words;
        }
    }

    private record Ruled(LivingEntity one, LivingEntity by, ServerLevel level, Flaw flaw, long until) {}

    private static final Map<UUID, Ruled> RULED = new HashMap<>();

    private ChaosMistPathwayFlaws() {}

    /** The one it was born with. */
    static Flaw of(LivingEntity one) {
        return Flaw.values()[Math.floorMod(one.getUUID().hashCode() * 31 + 17, Flaw.values().length)];
    }

    static @Nullable Flaw ruling(LivingEntity one) {
        Ruled ruled = RULED.get(one.getUUID());
        return ruled == null || ruled.until <= one.level().getGameTime() ? null : ruled.flaw;
    }

    // =========================
    // The Flaw in Everyone
    // =========================

    static AbilityWheel.Result theFlawInEveryone(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> enemies = Spells.enemiesAround(player, sl, player.position(), RADIUS);
        if (enemies.isEmpty()) return ChaosMistPathway.refuse(player, "There is no enemy near you.");
        for (LivingEntity enemy : enemies) strike(player, sl, enemy, of(enemy));
        ChaosMistPathwayFxHighest.flaws(sl, player, RADIUS);
        HudTimer.show(player, "truth_flaws", enemies.size() + (enemies.size() == 1 ? " flaw" : " flaws"), FLAW_TICKS, ChaosMistPathwayFx.PALE);
        return AbilityWheel.Result.DONE;
    }

    static void strike(LivingEntity by, ServerLevel sl, LivingEntity one, Flaw flaw) {
        int ticks = Spells.holdLength(one, FLAW_TICKS);                      // bosses and players less
        Ruled ruled = new Ruled(one, by, sl, flaw, sl.getGameTime() + ticks);
        RULED.put(one.getUUID(), ruled);
        ChaosMistPathwayFxHighest.flaw(sl, by, one, flaw, ticks);
        if (one instanceof ServerPlayer player) {
            Spells.tell(player, Component.literal(flaw.title + ": your flaw rules you."));
            HudTimer.show(player, "truth_flaw", flaw.title, ticks, ChaosMistPathwayFx.VERDICT);
            switch (flaw) {
                case GREED, LOYALTY -> Root.apply(player, ticks, RootRestriction.ATTACK, RootRestriction.ABILITIES);
                case WRATH, ENVY -> Silence.apply(player, ticks);            // only its hands are left to it
                case FEAR -> {
                    Fear.apply(player, by, ticks);
                    Silence.apply(player, ticks);
                }
                case PRIDE -> { }
            }
        } else switch (flaw) {
            case GREED, LOYALTY -> AbilityLock.apply(one, ticks);
            case FEAR -> {
                Fear.apply(one, by, ticks);
                AbilityLock.apply(one, ticks);
            }
            default -> { }
        }
        rule(ruled);
    }

    /** Every tick of the server; the flaws act twice a second. */
    static void serverTick(long time) {
        if (RULED.isEmpty() || time % 10 != 0) return;
        RULED.values().removeIf(r -> !r.one.isAlive() || r.one.isRemoved() || r.one.level() != r.level || r.until <= r.level.getGameTime());
        for (Ruled ruled : List.copyOf(RULED.values())) rule(ruled);
    }

    private static void rule(Ruled ruled) {
        if (ruled.flaw == Flaw.PRIDE && ruled.one.isBlocking()) ruled.one.stopUsingItem();
        if (!(ruled.one instanceof Mob mob)) return;
        switch (ruled.flaw) {
            case GREED -> {
                forgetFight(mob);
                ItemEntity thing = ruled.level.getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(24), ItemEntity::isAlive).stream()
                        .min(Comparator.comparingDouble(i -> i.distanceToSqr(mob))).orElse(null);
                if (thing != null) mob.getNavigation().moveTo(thing, 1.3);
                else mob.getNavigation().stop();
            }
            case WRATH -> aim(mob, Spells.nearest(others(ruled), mob));
            case ENVY -> aim(mob, others(ruled).stream().filter(o -> o != ruled.by && !Spells.isFriend(ruled.by, o))
                    .max(Comparator.comparingDouble(LivingEntity::getMaxHealth)).orElse(null));
            case LOYALTY -> {
                forgetFight(mob);
                List<LivingEntity> own = others(ruled);
                own.removeIf(o -> o == ruled.by || Spells.isFriend(ruled.by, o));
                LivingEntity ally = Spells.nearest(own, mob);
                if (ally == null) return;
                Vec3 front = ally.position().add(ruled.by.position().subtract(ally.position()).multiply(1, 0, 1).normalize().scale(1.4));
                if (mob.position().distanceToSqr(front) > 1) mob.getNavigation().moveTo(front.x, front.y, front.z, 1.2);
                mob.getLookControl().setLookAt(ruled.by);
            }
            default -> { }
        }
    }

    private static void aim(Mob mob, @Nullable LivingEntity at) {
        if (at != null) Taunt.apply(mob, at, 20);
    }

    private static void forgetFight(Mob mob) {
        LivingEntity target = mob.getTarget();
        if (target != null) LoseTrack.forget(mob, target);
        mob.setTarget(null);
    }

    private static List<LivingEntity> others(Ruled ruled) {
        List<LivingEntity> all = ruled.level.getEntitiesOfClass(LivingEntity.class, ruled.one.getBoundingBox().inflate(RADIUS),
                e -> e != ruled.one && e.isAlive() && !e.isSpectator() && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)
                        && !(e instanceof Player p && p.isCreative()));
        return new java.util.ArrayList<>(all);
    }

    static void hurt(LivingHurtEvent event) {
        if (!RULED.isEmpty() && ruling(event.getEntity()) == Flaw.PRIDE) event.setAmount(event.getAmount() * PRIDE_HURT);
    }

    // =========================
    // Gray Verdict
    // =========================

    static AbilityWheel.Result grayVerdict(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> accused = ChaosMistPathwayOverseer.oversees(player)
                ? ChaosMistPathwayOverseer.inArea(player).stream().filter(e -> e.level() == sl && Spells.isEnemy(player, e)).toList()
                : Spells.enemiesAround(player, sl, player.position(), RADIUS);
        if (accused.isEmpty()) return ChaosMistPathway.refuse(player, "There is nobody here to judge.");
        List<LivingEntity> first = accused.stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player))).limit(VERDICT_MOST).toList();
        for (LivingEntity one : first) judge(player, sl, one);
        ChaosMistPathwayFxHighest.verdict(sl, player);
        Spells.tell(player, Component.literal(first.size() == 1 ? ChaosMistPathwayTable.name(first.getFirst()) + " is guilty." : "Guilty, all " + first.size() + " of them."));
        return AbilityWheel.Result.DONE;
    }

    /** What it did last was a crime, whatever it was. */
    static Crimes.Crime lastDeed(LivingEntity accuser, LivingEntity one) {
        Crimes.Crime worst = null;
        for (Crimes.Crime crime : Crimes.open(one, accuser)) if (worst == null || crime.severity.ordinal() > worst.severity.ordinal()) worst = crime;
        if (worst != null) return worst;
        return net.lukario.circleofinevitability.combat.Casts.last(one) != null ? Crimes.Crime.FRAUD : Crimes.Crime.ASSAULT;
    }

    static void judge(LivingEntity by, ServerLevel sl, LivingEntity one) {
        Crimes.Crime crime = lastDeed(by, one);
        Crimes.charge(one, crime, by);
        ChaosMistPathwayFxHighest.judged(sl, by, one);
        net.lukario.circleofinevitability.combat.Later.run(sl, 12, () -> {
            if (one.isAlive() && one.level() == sl) ChaosMistPathwayPunishments.punish(by, one, sl, crime, ChaosMistPathwayPunishments.draw(crime, by.getRandom()));
        });
    }

    static void clear() {
        RULED.clear();
    }

    static void clearState(Player player) {
        RULED.remove(player.getUUID());
    }
}
