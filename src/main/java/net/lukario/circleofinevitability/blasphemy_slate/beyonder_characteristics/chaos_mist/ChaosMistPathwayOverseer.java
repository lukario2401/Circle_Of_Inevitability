package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Command;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistProtection;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contracts;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Crimes;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.Shade;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.SoulPact;
import net.lukario.circleofinevitability.status.Transformed;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Key 6 of the Chaos Mist Pathway, first half (Overseer, Sequence 4): claiming an area, knowing everything in it, speaking
 * words of order in it, and the Protection that comes with the duty. The Vortex is ChaosMistPathwayVortex.
 *
 *   ChaosMistPathwayOverseer.oversees(player)              it has an area now
 *   ChaosMistPathwayOverseer.covers(player, entity)        that one is in it
 *   ChaosMistPathwayOverseer.dealMade(player, with, how)   tells the overseers of that place that a deal was made
 *
 * Protection, inside the area: nothing without Godhood (ordinary mobs, explosions, Sequence 9 to 5) can hurt the
 * overseer, and it gets its own blow back. Against Godhood three barriers each stop one strike. The Mist Sphere has the
 * same power weaker: this one answers first and spends the Sphere's barrier with its own, so they never add up.
 */
public final class ChaosMistPathwayOverseer {

    static final int OVERSEE_COST = 12000;
    static final int OVERSEE_TICKS = 3600;
    /** How far it reaches at Sequence 4, 3 and from 2 on. */
    static final double RADIUS_FOUR = 100, RADIUS_THREE = 200, RADIUS_TWO = 400;
    /** No more than this many creatures are shown at once (the nearest). */
    static final int SHOWN = 60;

    static final int SECRETS_COST = 6000;
    static final int WORDS_COST = 5000;
    static final double WORDS_RANGE = RADIUS_TWO;               // as far as the area goes
    static final int HALT_TICKS = 80, SILENCE_TICKS = 160, EXILE_TICKS = 120, RELEASE_TICKS = 60;
    /** How often a word is defied at an even gap, less for the weaker and more for the stronger. */
    static final Command.Odds ODDS = Command.Odds.of(.10, .10, 0, .75);

    static final int LOOK_COST = 2000;
    static final String LOOK_CAMERA = "truth_look_through";      // data/.../camera_presets: 20 seconds

    static final int BARRIERS = 3;
    static final int BARRIER_BACK = 600;
    static final float BARRIER_STRIKE = 20;
    static final int SUSPENDED = 1200;
    static final float BREAKER_SHARE = 0.25f, BREAKER_MOST = 60;
    static final int GODHOOD = 4;
    static final int TRACES = 40;                               // Shade that leaves a trace

    private static final String TIMER = "truth_oversee", OFF = "truth_protection_off", COUNTER = "truth_barriers";

    private record Area(ServerLevel level, Vec3 center, double radius, long until) {}

    /** The game times at which spent barriers are back. */
    private static final PlayerMap<List<Long>> SPENT = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** What the counter on their screen says: -1 when it is hidden. */
    private static final PlayerMap<Integer> COUNTED = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final PlayerMap<Area> AREAS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Whom they look through now. */
    private static final PlayerMap<UUID> LOOKING = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static boolean reflecting;

    static {
        Contracts.onBroken((player, contract) -> broken((ServerLevel) player.level(), player));
        SoulPact.onBroken((sl, pact, breaker) -> broken(sl, breaker));
        Contracts.onMade((player, contract) -> dealMade(player, player, "with " + contract.mobName()));
        SoulPact.onMade((sl, pact, maker, signer) -> dealMade(maker, signer, "a soul contract"));
    }

    private ChaosMistPathwayOverseer() {}

    // =========================
    // Oversee
    // =========================

    static double radius(LivingEntity who) {
        return Beyonder.hasSequence(who, ChaosMistPathway.BLASPHEMER) ? RADIUS_TWO : Beyonder.hasSequence(who, ChaosMistPathway.VORTEX_WEAVER) ? RADIUS_THREE : RADIUS_FOUR;
    }

    static AbilityWheel.Result oversee(ServerPlayer player, ServerLevel sl) {
        double radius = radius(player);
        AREAS.put(player, new Area(sl, player.position(), radius, sl.getGameTime() + OVERSEE_TICKS));
        HudTimer.show(player, TIMER, "Overseeing", OVERSEE_TICKS, ChaosMistPathwayFx.PALE);
        ChaosMistPathwayFxHigher.oversee(sl, player, radius);
        Spells.tell(player, Component.literal("Everything within " + (int) radius + " blocks is yours to watch."));
        showBarriers(player);
        sense(player, sl);
        return AbilityWheel.Result.DONE;
    }

    public static boolean oversees(Player player) {
        return area(player) != null;
    }

    private static @Nullable Area area(Player player) {
        Area area = AREAS.get(player);
        return area != null && area.until > area.level.getGameTime() ? area : null;
    }

    public static boolean covers(Player player, Entity entity) {
        Area area = area(player);
        return area != null && entity.level() == area.level && entity.position().distanceToSqr(area.center) <= area.radius * area.radius;
    }

    /** Every creature in the area, nearest to the overseer first. */
    static List<LivingEntity> inArea(ServerPlayer player) {
        Area area = area(player);
        if (area == null) return List.of();
        List<LivingEntity> all = new ArrayList<>(area.level.getEntitiesOfClass(LivingEntity.class,
                net.minecraft.world.phys.AABB.ofSize(area.center, area.radius * 2, area.radius * 2, area.radius * 2),
                e -> e != player && e.isAlive() && !e.isSpectator() && covers(player, e)));
        all.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        return all;
    }

    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (AREAS.get(player) == null) return;
        if (area(player) == null) {
            end(player);
            return;
        }
        sense(player, sl);
        List<Long> spent = SPENT.get(player);
        if (spent != null && spent.removeIf(back -> back <= sl.getGameTime())) ChaosMistPathwayFxHigher.barrierBack(player);
        showBarriers(player);
        if (LOOKING.has(player) && !DetachedCamera.active(player)) LOOKING.remove(player);
    }

    /** One second of knowing: every creature shows, the guilty with their crimes, the hidden too. */
    private static void sense(ServerPlayer player, ServerLevel sl) {
        if (area(player).level != sl) return;     // they left that world: nothing of it can be shown here
        int shown = 0;
        for (LivingEntity one : inArea(player)) {
            if (++shown > SHOWN) break;
            EntitySight.show(player, one, 30);
            if (one.distanceToSqr(player) > 48 * 48) continue;
            Set<Crimes.Crime> crimes = Crimes.open(one, player);
            if (!crimes.isEmpty() && shown <= 20) ChaosMistPathwayFx.crimes(player, one, crimes);
        }
    }

    static void dealMade(LivingEntity by, LivingEntity with, String how) {
        if (!(by.level() instanceof ServerLevel sl)) return;
        for (ServerPlayer overseer : sl.players()) {
            if (overseer == by || !covers(overseer, by)) continue;
            overseer.sendSystemMessage(Component.literal("You sense a deal: " + ChaosMistPathwayTable.name(by) + (with == by ? ", " : " and " + ChaosMistPathwayTable.name(with) + ", ")
                    + how + ", at " + by.blockPosition().toShortString() + ".").withStyle(ChatFormatting.GRAY));
        }
    }

    static void end(Player player) {
        AREAS.remove(player);
        SPENT.remove(player);
        COUNTED.remove(player);
        HudTimer.hide(player, TIMER);
        HudCounter.hide(player, COUNTER);
    }

    // =========================
    // Protection
    // =========================

    static boolean isProtected(Player player) {
        return covers(player, player) && !Timers.active(player, OFF);
    }

    /** Sequence 4 and stronger, the Wither, the Warden, the dragon. */
    static boolean hasGodhood(LivingEntity who) {
        return Contracts.isBoss(who) || Beyonders.isBeyonder(who) && Beyonders.sequenceOf(who) <= GODHOOD;
    }

    static int barriers(Player player) {
        List<Long> spent = SPENT.get(player);
        return BARRIERS - (spent == null ? 0 : spent.size());
    }

    /** The counter stands only while they are under Protection: it goes when they leave the area or lose it. */
    private static void showBarriers(ServerPlayer player) {
        int left = isProtected(player) ? barriers(player) : -1;
        if (Integer.valueOf(left).equals(COUNTED.get(player))) return;
        COUNTED.put(player, left);
        if (left < 0) HudCounter.hide(player, COUNTER);
        else HudCounter.show(player, COUNTER, "", "Barriers", left, BARRIERS, left > 0 ? 0xE4E4E8 : 0x808080);
    }

    static boolean attacked(LivingAttackEvent event) {
        if (reflecting || !(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl) || !isProtected(player)) return false;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        boolean explosion = source.is(DamageTypeTags.IS_EXPLOSION);
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == player) {
            if (explosion && source.getEntity() == null) ChaosMistPathwayFxHigher.reflected(sl, player, null);
            return explosion && source.getEntity() == null;     // your own blasts are your own business
        }
        if (!hasGodhood(attacker)) {
            // the blow comes in several ticks at once (a flurry): only one of them is thrown back
            if (!Timers.active(attacker, "truth_reflected")) {
                Timers.start(attacker, "truth_reflected", 8);
                reflect(player, attacker, event.getAmount());
                ChaosMistPathwayFxHigher.reflected(sl, player, attacker);
            }
            return true;
        }
        if (barriers(player) <= 0 || event.getAmount() < 1) return false;
        List<Long> spent = SPENT.get(player);
        if (spent == null) SPENT.put(player, spent = new ArrayList<>());
        spent.add(sl.getGameTime() + BARRIER_BACK);
        var sphere = ChaosMistProtection.barrier(player);
        if (sphere != null) sphere.take();                      // one barrier, not two behind each other
        reflect(player, attacker, BARRIER_STRIKE * ChaosMistPathway.growth(player, ChaosMistPathway.OVERSEER));
        attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1), player);
        if (attacker.distanceTo(player) < 6) Spells.push(attacker, player.position(), 1.2, 0.3);
        ChaosMistPathwayFxHigher.barrier(sl, player, attacker, barriers(player));
        showBarriers(player);
        return true;
    }

    private static void reflect(ServerPlayer player, LivingEntity attacker, float amount) {
        if (!attacker.isAlive() || attacker instanceof Creeper) return;
        reflecting = true;
        try {
            Spells.strikeThrough(player, attacker, amount);
        } finally {
            reflecting = false;
        }
    }

    /** Striking an innocent first costs the overseer their Protection. */
    static void hurt(LivingHurtEvent event) {
        if (reflecting || !(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player || !oversees(player)) return;
        LivingEntity victim = event.getEntity();
        if (!isInnocent(victim, player)) return;
        suspend(player, "You struck an innocent. Your Protection leaves you for a minute.");
    }

    /** It has done nothing, it is not after you, and you were not fighting already. */
    static boolean isInnocent(LivingEntity victim, Player player) {
        if (Crimes.isGuilty(victim) || victim instanceof net.minecraft.world.entity.monster.Enemy) return false;
        if (victim instanceof Mob mob && mob.getTarget() == player) return false;
        return victim.getLastHurtMob() != player;
    }

    private static void suspend(ServerPlayer player, String why) {
        if (Timers.active(player, OFF)) return;
        Timers.start(player, OFF, SUSPENDED);
        HudTimer.show(player, OFF, "No Protection", SUSPENDED, 0xC03030);
        showBarriers(player);
        ChaosMistPathwayFxHigher.protectionLost((ServerLevel) player.level(), player);
        Spells.tell(player, Component.literal(why));
    }

    /** A deal was broken: the breaker loses their own Protection, and the overseer of the place punishes them. */
    static void broken(ServerLevel sl, LivingEntity breaker) {
        if (breaker instanceof ServerPlayer player && oversees(player)) suspend(player, "You broke a deal. Your Protection leaves you for a minute.");
        for (ServerPlayer overseer : sl.players()) {
            if (overseer == breaker || !covers(overseer, breaker) || !Beyonder.hasSequence(overseer, ChaosMistPathway.OVERSEER)) continue;
            Spells.strikeTrue(overseer, breaker, Math.min(BREAKER_MOST, breaker.getMaxHealth() * BREAKER_SHARE));
            ChaosMistPathwayFx.guilty(sl, overseer, breaker, Crimes.Crime.FRAUD);
            Spells.tell(overseer, Component.literal(ChaosMistPathwayTable.name(breaker) + " broke a deal under your eyes, and was punished."));
        }
    }

    // =========================
    // All Secrets
    // =========================

    static AbilityWheel.Result allSecrets(ServerPlayer player, ServerLevel sl) {
        if (!oversees(player)) return ChaosMistPathway.refuse(player, "You oversee nothing. Oversee first.");
        int found = 0;
        for (LivingEntity one : inArea(player)) {
            if (Spells.isFriend(player, one)) continue;
            if (!expose(one)) continue;
            found++;
            EntitySight.show(player, one, 200);
            ChaosMistPathwayFxHigher.exposed((ServerLevel) one.level(), one);
        }
        Area area = area(player);
        found += Dome.closeNear(area.level, area.center, area.radius, owner -> owner != player && !Spells.isFriend(player, owner));
        ChaosMistPathwayFxHigher.allSecrets(sl, player, area.center, Math.min(area.radius, 100));
        Spells.tell(player, Component.literal(found == 0 ? "An Overseer sees all secrets. There are none here."
                : "An Overseer sees all secrets! " + found + (found == 1 ? " is" : " are") + " laid bare."));
        return AbilityWheel.Result.DONE;
    }

    /** Whatever hides it, ends. True when it hid. */
    static boolean expose(LivingEntity one) {
        boolean hid = one.isInvisible() || Concealment.isHidden(one) || Unnoticed.isUnnoticed(one) || Phase.isPhased(one) || Transformed.isTransformed(one);
        if (Dispel.isConjured(one) && !Marionette.isSummoned(one)) {
            Dispel.unmake(one);
            return true;
        }
        if (!hid) return false;
        if (Phase.isPhased(one)) Phase.leave(one);
        Concealment.reveal(one);
        Unnoticed.end(one);
        Transformed.end(one);
        one.removeEffect(MobEffects.INVISIBILITY);
        one.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
        if (one instanceof ServerPlayer player) net.lukario.circleofinevitability.combat.FalseName.clear(player);
        return true;
    }

    // =========================
    // Words of Order
    // =========================

    enum Word {
        HALT("word_halt", "Halt", "It stands still for 4 seconds and cannot attack or cast."),
        SILENCE("word_silence", "Silence", "Its abilities stop answering it for 8 seconds."),
        EXILE("word_exile", "Exile", "It is out of the world for 6 seconds. Something too great for that is thrown far back."),
        RELEASE("word_release", "Release", "Every hold, silence and lock on it ends. With no friend in sight it is spoken to yourself.");

        final String icon, title, words;

        Word(String icon, String title, String words) {
            this.icon = icon;
            this.title = title;
            this.words = words;
        }
    }

    static AbilityWheel.Result wordsOfOrder(ServerPlayer player, ServerLevel sl) {
        if (!oversees(player)) return ChaosMistPathway.refuse(player, "Your word is law only where you oversee.");
        LivingEntity aimed = aimedInArea(player, sl);
        AbilityList list = AbilityList.create("truth_words_of_order").title("Words of Order")
                .hint(aimed == null ? "No one in your sight: only Release answers" : "To " + ChaosMistPathwayTable.name(aimed));
        for (Word word : Word.values()) list.row(ChaosMistPathwayFx.SMALL + word.icon, word.title, word == Word.RELEASE && (aimed == null || !Spells.isFriend(player, aimed)) ? "to yourself" : "").description(word.words).locked(aimed == null && word != Word.RELEASE);
        list.onPick((p, picks) -> {
            if (picks.isEmpty()) return;
            Word word = Word.values()[picks.getFirst()];
            LivingEntity target = word == Word.RELEASE && (aimed == null || !Spells.isFriend(p, aimed)) ? p : aimed;
            if (target == null || !target.isAlive() || !(p.level() instanceof ServerLevel level) || !covers(p, target)) {
                ChaosMistPathway.refuse(p, "It is not where your word reaches.");
                return;
            }
            if (Spells.paySpirituality(p, WORDS_COST)) speak(p, level, target, word);
        }).castsWhileSilenced(p -> true).open(player);
        return AbilityWheel.Result.FREE;
    }

    private static @Nullable LivingEntity aimedInArea(ServerPlayer player, ServerLevel sl) {
        LivingEntity aimed = AimCreature.pick(player, sl, WORDS_RANGE, 8);
        return aimed != null && covers(player, aimed) ? aimed : null;
    }

    /** The word is spoken. False when it was defied. */
    static boolean speak(ServerPlayer player, ServerLevel sl, LivingEntity target, Word word) {
        ChaosMistPathwayFxHigher.word(sl, player, target, word);
        if (word == Word.RELEASE) {
            ChaosMistPathwayAmbition.release(target, RELEASE_TICKS);
            return true;
        }
        int gap = SequenceGap.of(player, target);
        Command.Heard heard = Command.give(gap, SequenceGap.scale(gap), ODDS, Leaning.roll(player.getRandom(), player, target));
        if (heard.defied()) {
            ChaosMistPathwayFxHigher.defied(sl, target);
            Spells.tell(player, Component.literal(ChaosMistPathwayTable.name(target) + " defies you."));
            return false;
        }
        switch (word) {
            case HALT -> {
                int ticks = Spells.holdLength(target, heard.ticks(HALT_TICKS));
                target.stopUsingItem();
                Root.apply(target, ticks, RootRestriction.EVERYTHING);
                if (target instanceof Mob mob) mob.getNavigation().stop();
            }
            case SILENCE -> {
                int ticks = Spells.holdLength(target, heard.ticks(SILENCE_TICKS));
                Silence.apply(target, ticks);
                AbilityLock.apply(target, ticks);
            }
            case EXILE -> {
                if (Contracts.isBoss(target) || SequenceGap.of(player, target) < 0) {
                    Spells.push(target, player.position(), 2.6, 0.6);
                } else if (!Exile.banish(target, heard.ticks(EXILE_TICKS))) Spells.push(target, player.position(), 2.6, 0.6);
            }
            default -> { }
        }
        return true;
    }

    // =========================
    // Look Through
    // =========================

    /** Who their sight is with now, or null. Prosecution reaches from there. */
    static @Nullable LivingEntity lookingThrough(ServerPlayer player) {
        UUID who = LOOKING.get(player);
        return who != null && DetachedCamera.active(player) && player.level() instanceof ServerLevel sl && sl.getEntity(who) instanceof LivingEntity one ? one : null;
    }

    static AbilityWheel.Result lookThrough(ServerPlayer player, ServerLevel sl) {
        if (!oversees(player)) return ChaosMistPathway.refuse(player, "You oversee nothing. Oversee first.");
        List<LivingEntity> all = new ArrayList<>();
        List<String> why = new ArrayList<>();
        for (UUID id : partners(player)) {
            if (sl.getEntity(id) instanceof LivingEntity one && one.isAlive() && covers(player, one)) {
                all.add(one);
                why.add("partner");
            }
        }
        for (LivingEntity one : inArea(player)) {
            if (all.size() >= 30) break;
            if (all.contains(one)) continue;
            all.add(one);
            why.add(Crimes.isGuilty(one) ? "guilty" : "");
        }
        if (all.isEmpty()) return ChaosMistPathway.refuse(player, "There are no eyes here but yours.");
        AbilityList list = AbilityList.create("truth_look_through").title("Whose eyes?");
        for (int i = 0; i < all.size(); i++) {
            LivingEntity one = all.get(i);
            list.row(ChaosMistPathwayFx.SMALL + "request_find", ChaosMistPathwayTable.name(one), Math.round(one.distanceTo(player)) + " blocks" + (why.get(i).isEmpty() ? "" : ", " + why.get(i)))
                    .description("See from beside it for up to 20 seconds. Your body stays where it is.");
        }
        list.onPick((p, picks) -> {
            if (picks.isEmpty()) return;
            LivingEntity one = all.get(picks.getFirst());
            if (!one.isAlive() || !covers(p, one) || !Spells.paySpirituality(p, LOOK_COST)) return;
            if (DetachedCamera.follow(p, LOOK_CAMERA, one, ChaosMistPathwayOverseer::accuseFrom)) {
                LOOKING.put(p, one.getUUID());
                ChaosMistPathwayFxHigher.lookThrough(p, one);
                Spells.tell(p, Component.literal("You see what " + ChaosMistPathwayTable.name(one) + " sees."));
                Spells.tell(p, Component.keybind("key.use").append(": accuse. ")
                        .append(Component.keybind("key.circle_of_inevitability.exit_detached_camera")).append(": return."));
            } else {
                Spells.giveSpirituality(p, Spells.costFor(p, LOOK_COST));
                ChaosMistPathway.refuse(p, "Its eyes stay shut to you.");
            }
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    /** Use while looking through someone: the one in the middle of the sight (or whose eyes they are) is accused. */
    private static void accuseFrom(ServerPlayer player, DetachedCamera.View view) {
        LivingEntity target = seen(player, view);
        DetachedCamera.stop(player);
        LOOKING.remove(player);
        if (target != null) ChaosMistPathwayProsecution.accuse(player, target);
    }

    private static @Nullable LivingEntity seen(ServerPlayer player, DetachedCamera.View view) {
        LivingEntity best = lookingThrough(player);
        double straight = Math.cos(Math.toRadians(8));
        for (LivingEntity one : inArea(player)) {
            Vec3 to = ChaosMistPathwayFx.chest(one).subtract(view.position());
            if (to.length() > 48) continue;
            double how = to.normalize().dot(view.direction().normalize());
            if (how > straight) {
                straight = how;
                best = one;
            }
        }
        return best;
    }

    /** Everyone they have an open deal with. */
    static List<UUID> partners(ServerPlayer player) {
        List<UUID> out = new ArrayList<>();
        for (SoulPact.Pact pact : SoulPact.of(player)) out.add(pact.other(player));
        for (var contract : Contracts.open(player)) out.add(contract.mob());
        return out;
    }

    // =========================
    // Passive: Partial Godhood
    // =========================

    /** Traces of the gray in the area glow, for the overseer alone. Once a second, from SequencePassives. */
    public static void partialGodhood(Player who) {
        if (!(who instanceof ServerPlayer player) || !oversees(player) || area(player).level != player.level()) return;
        for (LivingEntity one : inArea(player)) {
            if (one.distanceToSqr(player) > 64 * 64) break;
            if (Shade.of(one) >= TRACES) ChaosMistPathwayFxHigher.trace(player, one);
        }
    }

    static void clearState(Player player) {
        end(player);
        LOOKING.remove(player);
        Timers.clear(player, OFF);
        HudTimer.hide(player, OFF);
    }
}
