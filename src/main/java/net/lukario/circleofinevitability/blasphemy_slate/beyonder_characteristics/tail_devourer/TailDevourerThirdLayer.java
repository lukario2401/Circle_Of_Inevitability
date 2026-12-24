package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality;
import net.lukario.circleofinevitability.combat.Abolish;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Weathering;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contract;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contracts;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Marks;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.SoulPact;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Key 7, The Third Layer (Sequence 0): the sky over 64 blocks is a mouth, and it is served in six courses, one every 5 seconds. Everyone
 * inside reads which one is next, so whoever is quick leaves before the one they fear. Only its caster's death stops it. That mouth does
 * not know whose it is: each course eats a tenth of the caster too, and can be the end of them, unless they are eating themselves just
 * then (TailDevourerZero). COURSES is the menu: serveTo says what each one does to an enemy, serve what it does to the place.
 *
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerThirdLayer implements TailDevourerPart {

    static final int LAYER_COST = 78400;

    static final double RADIUS = 64;
    static final int COURSE_TICKS = 100;
    /** What the caster pays with each course, of their whole health. */
    static final float PRICE = 0.10f;

    // The courses
    static final int FORGETS = 100, EMPTY = 40, DARK = 80;
    static final float FLESH = 0.25f, FLESH_BOSS = 0.05f;
    static final float WORLD = 150, WORLD_BOSS = 0.10f;
    static final double GROUND_RADIUS = 24;
    static final int GROUND_DEEP = 6, GROUND_HIGH = 8;

    /** onClock: short enough to stand beside the hotbar. */
    private record Course(String name, String onClock, int rgb) {}

    static final List<Course> COURSES = List.of(new Course("Emotions and memories", "Emotions", 0xF29AC0), new Course("Spirit and consciousness", "Spirit", 0x9AC8F2), new Course("Flesh and blood", "Flesh and blood", 0xE05A6A),
            new Course("Night and day", "Night and day", 0xF2D27A), new Course("Good and evil, order and disaster", "Good and evil", 0xC0A0F0), new Course("The rules of the world", "The rules", 0xF2EAD8));

    private static final String TIMER = "tail_devourer_course";
    /** The Black Emperor's Abolish a Rule goes where its owner goes: no field of its own to close. */
    private static final String ABOLISH_A_RULE = "black_emperor_abolish";

    /** Whose layer is open: a number that says which one (a new one ends the old). */
    private static final Map<UUID, Integer> OPEN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static int count;

    static AbilityWheel.Result theThirdLayer(ServerPlayer player, ServerLevel sl) {
        if (OPEN.containsKey(player.getUUID())) return TailDevourer.refuse(player, "It is open already.");
        open(player, sl);
        Spells.tell(player, Component.literal("The third layer is open. It will eat you as well: swallow your own tail during the sixth course."));
        return AbilityWheel.Result.DONE;
    }

    /** The meal, served where the caster stands now. */
    static void open(LivingEntity caster, ServerLevel sl) {
        Vec3 at = caster.position();
        int mine = ++count, all = COURSES.size();
        int[] course = {1};
        Set<UUID> readers = new HashSet<>();
        OPEN.put(caster.getUUID(), mine);
        TailDevourerFxHighest.layerOpens(caster, sl, at, RADIUS, all * COURSE_TICKS);
        announce(sl, at, 1, COURSE_TICKS, readers);
        TailDevourerFxHighest.courseNext(sl, at, RADIUS, 1);
        Later.repeat(sl, 1, all * COURSE_TICKS + 1, tick -> {
            if (!Spells.casterStillHere(caster, sl) || OPEN.getOrDefault(caster.getUUID(), 0) != mine) return false;
            if (tick > 0 && tick % COURSE_TICKS == 0) {
                serve(caster, sl, at, course[0]);
                if (++course[0] <= all && caster.isAlive()) TailDevourerFxHighest.courseNext(sl, at, RADIUS, course[0]);
                readers.clear();
            }
            if (tick % 10 == 0 && course[0] <= all) announce(sl, at, course[0], COURSE_TICKS - tick % COURSE_TICKS, readers);
            return true;
        }, () -> {
            if (OPEN.getOrDefault(caster.getUUID(), 0) == mine) OPEN.remove(caster.getUUID());
            for (ServerPlayer player : sl.players()) HudTimer.hide(player, TIMER);
            TailDevourerFxHighest.layerShuts(sl, at);
        });
    }

    /** Everyone inside, friend or foe, reads what is eaten next and when. */
    private static void announce(ServerLevel sl, Vec3 at, int course, int ticks, Set<UUID> readers) {
        Course next = COURSES.get(course - 1);
        for (ServerPlayer player : sl.players()) {
            boolean inside = player.position().distanceToSqr(at) <= RADIUS * RADIUS;
            if (inside && readers.add(player.getUUID())) HudTimer.show(player, TIMER, course + ". " + next.onClock, ticks, next.rgb);
            else if (!inside && readers.remove(player.getUUID())) HudTimer.hide(player, TIMER);
        }
    }

    // =========================
    // The courses
    // =========================

    /** One course (1 to 6), for everyone inside. */
    static void serve(LivingEntity caster, ServerLevel sl, Vec3 at, int course) {
        TailDevourerFxHighest.course(caster, sl, at, RADIUS, course);
        List<LivingEntity> guests = Spells.enemiesAround(caster, sl, at, RADIUS);
        if (course == 4) {
            Nocturnality.forceNight(sl, at, RADIUS, COURSE_TICKS * 2);
            MobKit.effect(caster, MobEffects.NIGHT_VISION, COURSE_TICKS * 2, 0);                                // only they can see
        }
        if (course == 5) endsEveryPower(caster, sl, at, guests);
        for (LivingEntity one : guests) if (one.isAlive()) serveTo(caster, one, course);
        if (course == 6) {
            TailDevourerDevouring.fallsSoftly(caster, sl, at, RADIUS);
            EatenBlocks.bowl(caster, sl, at, GROUND_RADIUS, GROUND_DEEP, GROUND_HIGH, TailDevourerDevouring.PLACE_BACK);
        }
        pays(caster, sl);
    }

    static void serveTo(LivingEntity caster, LivingEntity one, int course) {
        boolean boss = Spells.isBoss(one);
        switch (course) {
            case 1 -> {
                Dispel.boons(one);
                if (one instanceof Mob mob) forgets(mob);
            }
            case 2 -> {
                if (one instanceof ServerPlayer player) SoulCore.setSpirituality(player, 0);
                else MobSpirituality.set(one, 0);
                Root.apply(one, Spells.holdLength(one, EMPTY), RootRestriction.EVERYTHING);
            }
            case 3 -> {
                float flesh = one.getMaxHealth() * (boss ? FLESH_BOSS : FLESH);
                Spells.strikeTrue(caster, one, flesh);
                Healing.apply(caster, caster, flesh);
            }
            case 4 -> MobKit.effect(one, MobEffects.DARKNESS, COURSE_TICKS * 2 + DARK, 0);
            case 5 -> {
                Seals.bared(one);
                endsDeals(caster, one);
                if (!(one instanceof Mob mob)) return;
                if (Dispel.isConjured(mob)) Dispel.unmake(mob);
                else if (EatenConcepts.serves(mob)) EatenConcepts.forgetsMaster(mob);
            }
            default -> {
                if (boss) Spells.strikeTrue(caster, one, one.getMaxHealth() * WORLD_BOSS);
                else if (TailDevourerDevouring.isDigested(caster, one)) TailDevourerDevouring.digest(caster, one);
                else Spells.strike(caster, one, WORLD);
            }
        }
    }

    /** Whom was it fighting? */
    private static void forgets(Mob mob) {
        LivingEntity whom = mob.getTarget();
        mob.setTarget(null);
        if (whom != null) Forgotten.apply(mob, whom, FORGETS);
    }

    /** Every pact on this one's soul, and every deal it has made or was hired for by an enemy. */
    private static void endsDeals(LivingEntity caster, LivingEntity one) {
        if (!(one.level() instanceof ServerLevel sl)) return;
        for (SoulPact.Pact pact : List.copyOf(SoulPact.of(one))) SoulPact.end(sl, pact);
        if (one instanceof ServerPlayer player) for (Contract deal : List.copyOf(Contracts.open(player))) Contracts.voidDeal(player, deal);
        UUID party = Contracts.partyOf(one);
        ServerPlayer whose = party == null ? null : sl.getServer().getPlayerList().getPlayer(party);
        Contract deal = whose == null || Spells.isFriend(caster, whose) ? null : Contracts.with(whose, one);
        if (deal != null) Contracts.voidDeal(whose, deal);
    }

    /** What the enemies there have put on the caster and their friends is gone: seals, locks and marks. */
    static void frees(LivingEntity caster, ServerLevel sl, Vec3 at, Predicate<LivingEntity> hostile, List<LivingEntity> guests) {
        List<LivingEntity> ours = new ArrayList<>(Spells.alliesAround(caster, sl, at, RADIUS));
        if (!ours.contains(caster)) ours.add(caster);
        for (LivingEntity one : ours) {
            if (!TailDevourerZero.isRing(one)) Seals.freed(one, sl, hostile);
            for (LivingEntity guest : guests) Marks.clearFrom(one, guest);
        }
    }

    /** No domain, rule, dome, wall or field of the enemy is left in there. */
    private static void endsEveryPower(LivingEntity caster, ServerLevel sl, Vec3 at, List<LivingEntity> guests) {
        Predicate<LivingEntity> hostile = owner -> owner != null && owner != caster && !Spells.isFriend(caster, owner);
        Weathering.wear(sl, at, RADIUS, hostile, 1);
        for (ServerPlayer owner : List.copyOf(sl.players())) if (hostile.test(owner) && owner.position().distanceToSqr(at) <= RADIUS * RADIUS) Abolish.close(owner, ABOLISH_A_RULE);
        frees(caster, sl, at, hostile, guests);
    }

    /** That mouth does not know whose it is. A mob keeps its last bit of life; a player may lose it (and a head, or their own tail, answers). */
    static void pays(LivingEntity caster, ServerLevel sl) {
        if (TailDevourerZero.isRing(caster)) return;                                                            // swallowed along with the rest
        float price = caster.getMaxHealth() * PRICE;
        if (!(caster instanceof Player) || caster.getHealth() > price) {
            caster.setHealth(Math.max(Math.min(1, caster.getHealth()), caster.getHealth() - price));
            return;
        }
        caster.setAbsorptionAmount(0);
        Morsels.hurtInside(caster, sl, Spells.lethal(caster));
    }

    // =========================
    // Moments
    // =========================

    @Override public void clearState(Player player) {
        OPEN.remove(player.getUUID());
        HudTimer.hide(player, TIMER);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override public void stops() {
        OPEN.clear();
    }
}
