package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Key 5, Mentor of Disorder (Sequence 5): Disorder at once, and Majesty. Frenzy has a file of its own. */
final class Mentor {

    static final double REACH = 32, PLACE = 10, PLACE_WITHIN = 24, STEP = 6, KNEELS_WITHIN = 12, HOUSE = 10, HOUSE_WITHIN = 32;
    static final int PLACE_FOR = 200, STEPS = 8, STEPS_FOR = 100, LESSON = 400, KNEELS = 15, BURIED = 60, BLOCKS_BACK = 6000;
    static final float HOUSE_DAMAGE = 40;

    private static final class Walk {
        final long until;
        int left = STEPS;
        Vec3 last;
        long rests;

        Walk(long until, Vec3 last) {
            this.until = until;
            this.last = last;
        }
    }

    private static final class Pupil {
        final LivingEntity who;
        final ServerPlayer teacher;
        final long until;
        int blows;

        Pupil(LivingEntity who, ServerPlayer teacher, long until) {
            this.who = who;
            this.teacher = teacher;
            this.until = until;
        }
    }

    private static final Map<UUID, Walk> WALKS = new HashMap<>();
    private static final Map<UUID, Long> FAR = new HashMap<>();
    private static final Map<UUID, Pupil> PUPILS = new HashMap<>();

    private Mentor() {}

    // ---------- Out of Order, General Disorder ----------

    static AbilityWheel.Result outOfOrder(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target == null) return BlackEmperorPathway.refuse(player, "There is nobody to put out of order.");
        BlackEmperorFx.on(sl, BlackEmperorFx.run("out_of_order", 30), target, .5, player);
        Spells.sound(sl, target.position(), SoundEvents.CHAIN_BREAK, 1f, .8f);
        DisorderMeter.add(player, target, 4);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result generalDisorder(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.aimGround(player, sl, PLACE_WITHIN);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("general_disorder", PLACE_FOR), at.add(0, .05, 0), player.getYRot());
        Spells.sound(sl, at, SoundEvents.TRIAL_SPAWNER_BREAK, 1.2f, .6f);
        Set<UUID> entered = new HashSet<>();
        Zone.at(at, PLACE).height(6).depth(3).lasts(PLACE_FOR).every(40)
                .onEnter(one -> { if (entered.add(one.getUUID())) DisorderMeter.add(player, one, 2); })
                .onInside((one, inside) -> { if (inside >= 40) DisorderMeter.add(player, one, 1); })
                .open(player, sl, "black_emperor_general_disorder");
        return AbilityWheel.Result.DONE;
    }

    // ---------- A Few Steps ----------

    static AbilityWheel.Result aFewSteps(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target == null) {
            WALKS.put(player.getUUID(), new Walk(sl.getGameTime() + STEPS_FOR, player.position()));
            BlackEmperorFx.at(sl, BlackEmperorFx.run("folding_rule", 24), player.position().add(Spells.flatLook(player).scale(2)).add(0, .1, 0), player.getYRot());
            BlackEmperorSounds.play(sl, player.position(), BlackEmperorSounds.PAGE, 1f, .8f);
            return AbilityWheel.Result.DONE;
        }
        if (OnGuard.against(target, "few_steps")) return OnGuard.refuse(player, target);
        OnGuard.fooled(target, "few_steps", STEPS_FOR);
        FAR.put(target.getUUID(), sl.getGameTime() + STEPS_FOR);
        far(target, true);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("folding_rule", STEPS_FOR), target.position().add(0, .1, 0), BlackEmperorFx.facing(target, player));
        BlackEmperorSounds.play(sl, target.position(), BlackEmperorSounds.PAGE, 1f, .6f);
        Later.run(sl, STEPS_FOR, () -> {
            if (FAR.getOrDefault(target.getUUID(), 0L) > sl.getGameTime()) return;
            FAR.remove(target.getUUID());
            far(target, false);
        });
        return AbilityWheel.Result.DONE;
    }

    /** Eight steps for one. */
    private static void far(LivingEntity one, boolean on) {
        for (var speed : List.of(Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED))
            Physique.keep(one, speed, Physique.id("black_emperor_far"), -.875, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on);
    }

    static int stepsLeft(LivingEntity who) {
        Walk walk = WALKS.get(who.getUUID());
        return walk == null || walk.until <= who.level().getGameTime() ? 0 : walk.left;
    }

    /** Whoever has set one foot before the other is six blocks further, over gaps too. */
    static void walks(ServerPlayer player, ServerLevel sl) {
        Walk walk = WALKS.isEmpty() ? null : WALKS.get(player.getUUID());
        if (walk == null) return;
        long now = sl.getGameTime();
        if (now >= walk.until || walk.left <= 0) {
            WALKS.remove(player.getUUID());
            return;
        }
        Vec3 gone = player.position().subtract(walk.last).multiply(1, 0, 1);
        if (gone.length() > 4) walk.last = player.position();                    // something else has moved you
        if (gone.length() < .5 || gone.length() > 4 || now < walk.rests) return;
        walk.rests = now + 5;
        Vec3 spot = stepTo(player, sl, gone.normalize());
        if (spot != null && Teleport.of(player).fallGuard(20).go(sl, spot)) {
            walk.left--;
            BlackEmperorFx.at(sl, BlackEmperorFx.run("step_stone", 12), spot, player.getYRot());
            Spells.sound(sl, spot, SoundEvents.STONE_STEP, 1f, .7f);
            player.sendOverlayMessage(Component.literal(walk.left + (walk.left == 1 ? " step" : " steps")));
        }
        walk.last = player.position();
    }

    /** As far as nothing solid stands in between. */
    static @Nullable Vec3 stepTo(LivingEntity who, ServerLevel sl, Vec3 way) {
        Vec3 eye = who.getEyePosition();
        for (double far = STEP; far >= 2; far--) {
            Vec3 there = who.position().add(way.scale(far));
            if (!Spells.clearLine(who, sl, eye, eye.add(way.scale(far)))) continue;
            Vec3 spot = SafeSpots.landing(who, sl, there, 1.5, true);
            if (spot != null) return spot;
        }
        return null;
    }

    // ---------- Wrong Address ----------

    static AbilityWheel.Result wrongAddress(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, REACH), from = friend != null && friend != player && Burdens.any(friend) ? friend : player;
        if (!Burdens.any(from)) return BlackEmperorPathway.refuse(player, "Nothing is laid on you.");
        LivingEntity to = Spells.nearest(Spells.enemiesAround(player, sl, player.position(), 24), player.position());
        if (to == null) return BlackEmperorPathway.refuse(player, "There is nobody else it could have been meant for.");
        List<String> passed = Burdens.pass(from, to, player);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("wrong_address", 20), from, .5, to);
        Later.run(sl, 8, () -> { if (to.isAlive()) BlackEmperorFx.on(sl, BlackEmperorFx.run("wrong_address", 20), to, .5, from); });
        BlackEmperorSounds.play(sl, from.position(), BlackEmperorSounds.PAGE, 1f, 1.4f);
        player.sendOverlayMessage(Component.literal("Meant for " + to.getName().getString() + ": " + String.join(", ", passed) + "."));
        return AbilityWheel.Result.DONE;
    }

    /** It can be cast while you are held, asleep or possessed: when it is the pick, or to pick it. */
    static boolean goesThrough(Player player) {
        if (!BlackEmperorPathway.isBlackEmperor(player, BlackEmperorPathway.MENTOR)) return false;
        AbilityWheel.Entry last = BlackEmperorPathway.MENTOR_KEY.lastPick(player);
        return player.isShiftKeyDown() || last != null && last.key().equals("wrong_address");
    }

    // ---------- Lesson ----------

    static AbilityWheel.Result lesson(ServerPlayer player, ServerLevel sl) {
        LivingEntity pupil = Spells.aimAlly(player, sl, REACH);
        if (pupil == null || pupil == player) {
            pupil = Spells.aimEnemy(player, sl, REACH);
            if (pupil != null && !Bribes.has(pupil, player, null)) pupil = null;
        }
        if (pupil == null) return BlackEmperorPathway.refuse(player, "There is nobody to teach: look at a friend, or at somebody you have bought.");
        PUPILS.put(pupil.getUUID(), new Pupil(pupil, player, sl.getGameTime() + LESSON));
        BlackEmperorFx.at(sl, BlackEmperorFx.still("lesson", 0, 40), pupil.position().add(Spells.flatLook(pupil).scale(1.6)), pupil.getYRot() + 180);
        Spells.sound(sl, pupil.position(), SoundEvents.VILLAGER_WORK_LIBRARIAN, 1f, .8f);
        return AbilityWheel.Result.DONE;
    }

    static boolean isPupil(LivingEntity who) {
        Pupil pupil = PUPILS.isEmpty() ? null : PUPILS.get(who.getUUID());
        return pupil != null && pupil.until > who.level().getGameTime();
    }

    /** Every fourth blow of a pupil lies the wrong way. */
    static void practises(LivingEntity who, LivingEntity on) {
        if (!isPupil(who) || on == PUPILS.get(who.getUUID()).teacher) return;
        Pupil pupil = PUPILS.get(who.getUUID());
        if (++pupil.blows % 4 == 0) DisorderMeter.add(pupil.teacher, on, 1);
    }

    static void tick() {
        if (PUPILS.isEmpty()) return;
        for (Pupil one : List.copyOf(PUPILS.values())) {
            if (!one.who.isAlive() || !(one.who.level() instanceof ServerLevel sl) || one.until <= sl.getGameTime() || one.teacher.level() != sl) {
                PUPILS.remove(one.who.getUUID(), one);
                continue;
            }
            if ((one.until - sl.getGameTime()) % 20 != 0) continue;
            BlackEmperorFx.on(sl, BlackEmperorFx.still("pupil_cap", 0, 21), one.who, 0, null);
            if (!(one.who instanceof Mob mob) || !Spells.isEnemy(one.teacher, mob) || Taunt.isTaunted(mob)) continue;
            LivingEntity other = Spells.nearest(Spells.enemiesAround(one.teacher, sl, mob.position(), 16).stream().filter(it -> it != mob).toList(), mob.position());
            if (other != null) Taunt.apply(mob, other, 60);                       // the bought practise on their own side
        }
    }

    // ---------- Majesty ----------

    static AbilityWheel.Result majesty(ServerPlayer player, ServerLevel sl) {
        LivingEntity guarded = null;
        int knelt = 0;
        for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), KNEELS_WITHIN)) {
            int weight = Standing.weight(player, one);
            if (weight == 0) continue;
            if (OnGuard.against(one, "majesty")) {
                guarded = one;
                continue;
            }
            int ticks = kneelsFor(one, weight);
            OnGuard.fooled(one, "majesty", ticks);
            Intentions.breakOff(one, sl, ticks);
            Root.applyOwned(one, "black_emperor_majesty", ticks, EnumSet.allOf(RootRestriction.class));
            BlackEmperorFx.around(sl, BlackEmperorFx.run("kneel", ticks), one, 0);
            knelt++;
        }
        if (knelt == 0) return guarded != null ? OnGuard.refuse(player, guarded) : BlackEmperorPathway.refuse(player, "Nobody here stands below you.");
        BlackEmperorFx.at(sl, BlackEmperorFx.run("majesty", 40), player.position().subtract(Spells.flatLook(player).scale(.8)), player.getYRot());
        BlackEmperorSounds.play(sl, player.position(), BlackEmperorSounds.KNEEL, 1.4f, 1f);
        return AbilityWheel.Result.DONE;
    }

    /** 0.75 seconds for each point of weight, players half, bosses a quarter. */
    static int kneelsFor(LivingEntity one, int weight) {
        int ticks = KNEELS * weight;
        return Math.max(1, one instanceof Player ? ticks / 2 : Spells.isBoss(one) ? ticks / 4 : ticks);
    }

    // ---------- Bring the House Down ----------

    static AbilityWheel.Result bringTheHouseDown(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.aimGround(player, sl, HOUSE_WITHIN);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("house_falls", 26).scale(2.2f), at, player.getYRot());
        Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, .5f);
        Later.run(sl, 8, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            List<LivingEntity> there = Spells.enemiesAround(player, sl, at, HOUSE);
            EatenBlocks.bowl(player, sl, at, HOUSE, 3, 12, BLOCKS_BACK);
            for (LivingEntity one : there) {
                Spells.strike(player, one, HOUSE_DAMAGE * BlackEmperorPathway.growth(player, 4));
                DisorderMeter.add(player, one, 3);
                if (!one.isAlive() || OnGuard.against(one, "buried")) continue;
                int ticks = Spells.holdLength(one, BURIED);
                OnGuard.fooled(one, "buried", ticks);
                Root.applyOwned(one, "black_emperor_buried", ticks, EnumSet.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.TELEPORT));
                BlackEmperorFx.on(sl, BlackEmperorFx.still("buried", 0, ticks), one, -one.getBbHeight(), player);
            }
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- keeping house ----------

    static void forget(LivingEntity who) {
        WALKS.remove(who.getUUID());
        PUPILS.remove(who.getUUID());
        if (FAR.remove(who.getUUID()) != null) far(who, false);
    }

    static void stops() {
        WALKS.clear();
        PUPILS.clear();
        FAR.clear();
    }
}
