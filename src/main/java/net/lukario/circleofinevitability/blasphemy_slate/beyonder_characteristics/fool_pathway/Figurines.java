package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Unreadable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Paper Figurine: what is in your sleeve takes the blow, what stands on the ground looks like you. How many are in a sleeve is kept with the player, a friend's too. */
final class Figurines {

    static final String SLEEVE = "fool_sleeve";
    static final int STANDS = 1200, LOST = 600, CLEARS = 100, GETS_UP = 1200, HEART = 12000;
    static final double AWAY = 8, NEAR = 48, CARRIES = 16;
    static final float A_THIRD = 1f / 3;

    private static final Until CLEARED = new Until(), GOT_UP = new Until();
    private static final Map<UUID, Long> FOLDING = new HashMap<>();
    private static final List<String> SAYS = List.of("Over here!", "Is that all?", "Ha, ha, ha...", "Pick a card.", "You have missed me.", "One moment, please.");

    private Figurines() {}

    static int inSleeve(Player player) { return Kept.of(player).getIntOr(SLEEVE, 0); }

    static int holds(LivingEntity you) { return FoolGrowth.SLEEVE.intAt(FoolPathway.sequenceOf(you)); }

    static void setSleeve(Player player, int many) {
        Kept.of(player).putInt(SLEEVE, Math.max(0, many));
        shows(player);
    }

    static void shows(Player player) {
        if (!(player instanceof ServerPlayer you)) return;
        if (FoolPathway.isFool(you, 7)) FoolHud.sleeve(you, inSleeve(you), holds(you));
        else if (inSleeve(you) > 0) FoolHud.sleeve(you, inSleeve(you), 1);
        else FoolHud.hideSleeve(you);
    }

    /** You look at the ground and have one to put there. */
    static boolean places(ServerPlayer player) { return player.getXRot() > 35 && !player.isShiftKeyDown() && inSleeve(player) > 0; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        if (places(player)) {
            Vec3 at = Spells.aimGround(player, sl, FoolPathway.grownReach(player, 7, 12));
            setSleeve(player, inSleeve(player) - 1);
            stands(player, sl, at);
            return AbilityWheel.Result.FREE;
        }
        if (sequence <= 2 && !player.isShiftKeyDown() && inSleeve(player) > 0 && Spells.aimAlly(player, sl, CARRIES) instanceof ServerPlayer friend && inSleeve(friend) == 0) {
            setSleeve(player, inSleeve(player) - 1);
            setSleeve(friend, 1);
            friend.sendOverlayMessage(Component.literal("Something made of paper is in your sleeve"));
            return AbilityWheel.Result.FREE;
        }
        if (inSleeve(player) >= holds(player)) return FoolPathway.refuse(player, "Your sleeve is full");
        if (FOLDING.getOrDefault(player.getUUID(), 0L) > sl.getGameTime()) return FoolPathway.refuse(player, "You are folding one already");
        FOLDING.put(player.getUUID(), sl.getGameTime() + PaperFx.FOLDED);
        PaperFx.folds(Eyes.all(sl), player);
        Later.run(sl, PaperFx.FOLDED, () -> { if (player.isAlive()) setSleeve(player, Math.min(holds(player), inSleeve(player) + 1)); });
        return AbilityWheel.Result.DONE;
    }

    /** It gets up and looks like you, or like a friend you have just looked at (Sequence 4). */
    static void stands(LivingEntity you, ServerLevel sl, Vec3 at) {
        int sequence = FoolPathway.sequenceOf(you), ticks = FoolPathway.grownTime(you, 7, STANDS);
        float yaw = you.getYRot();
        LivingEntity face = sequence <= 4 && Dreams.seenLately(you, 100) instanceof UUID seen && sl.getEntity(seen) instanceof ServerPlayer friend && Spells.isFriend(you, friend) ? friend : null;
        PaperFx.getsUp(Eyes.all(sl), at, yaw);
        Later.run(sl, PaperFx.GETS_UP, () -> {
            if (!you.isAlive() || you.level() != sl) return;
            Lies.Lie lie = Images.stands(you, sl, at, yaw, "figurine", Math.max(1, Lies.most(you)), ticks, you.getMaxHealth() / 2, true, face);
            if (lie == null) return;
            PaperFx.guise(Eyes.all(sl), lie.body);
            lie.sound().every((one, level) -> lives(one, level, sequence)).whenTrue((one, who) -> fights(one, who)).onEnd(one -> {
                boolean fell = one.body != null && !one.body.isAlive();
                if (one.body != null) PaperFx.scraps(Eyes.all(sl), one.at(), 200, FoolPathway.tag("scraps", one.body));
                Images.gone(one.body);
                if (fell && sequence <= 1) nobodyLeft(you, sl);
            }).put();
        });
    }

    private static void lives(Lies.Lie lie, ServerLevel sl, int sequence) {
        if (!(lie.body instanceof Mob body)) return;
        if (sequence <= 6 && lie.age() % 240 == 120) SpokenWords.say(body, SAYS.get(body.getRandom().nextInt(SAYS.size())), 0xE8DFC8);
        if (!lie.isBelieved()) body.setTarget(null);
        if (sequence <= 5 && lie.age() % 20 == 0 && body.getTarget() == null && lie.you instanceof ServerPlayer you && you.level() == sl) {               // on its thread it goes where you look
            Vec3 to = Spells.aimGround(you, sl, 32);
            body.getNavigation().moveTo(to.x, to.y, to.z, 1.1);
        } else if (lie.age() % 60 == 0 && body.getNavigation().isDone() && body.getTarget() == null) {
            Vec3 to = Spells.spotAround(lie.you.position(), body.getRandom().nextInt(360), 4 + body.getRandom().nextInt(4));
            body.getNavigation().moveTo(to.x, to.y, to.z, 1);
        }
    }

    /** Once somebody believes it, it fights half as hard as you do. */
    private static void fights(Lies.Lie lie, LivingEntity who) {
        if (!(lie.body instanceof Mob body)) return;
        AttributeInstance blow = body.getAttribute(Attributes.ATTACK_DAMAGE);
        double half = FoolGrowth.CARD.at(FoolPathway.sequenceOf(lie.you)) / 2;
        if (blow != null && blow.getValue() < half) Physique.keep(body, Attributes.ATTACK_DAMAGE, Physique.id("fool_figurine"), half - blow.getValue(), AttributeModifier.Operation.ADD_VALUE, true);
        body.setTarget(who);
    }

    // ---------- what paper takes ----------

    /** A blow that would cost a third of your health, or your life: it hits paper, and you stand eight blocks away. True: it did not land. */
    static boolean takes(LivingEntity who, DamageSource source, float amount) {
        if (Smile.billing || !(who instanceof ServerPlayer you) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || inSleeve(you) <= 0) return false;
        if (amount < you.getMaxHealth() * A_THIRD && amount < you.getHealth()) return false;
        if (!(source.getEntity() instanceof LivingEntity) && source.getDirectEntity() == null && amount < you.getHealth()) return false;
        if (FoolMatchups.goesThroughPaper(you, source)) return false;
        setSleeve(you, inSleeve(you) - 1);
        slips(you, source.getEntity());
        return true;
    }

    private static void slips(ServerPlayer you, @Nullable Entity by) {
        ServerLevel sl = you.level();
        Vec3 was = you.position(), away = by == null ? you.getLookAngle().scale(-1) : was.subtract(by.position());
        away = away.multiply(1, 0, 1).lengthSqr() < .01 ? Spells.flatLook(you).scale(-1) : away.multiply(1, 0, 1).normalize();
        Vec3 to = Teleport.standNear(you, sl, was.add(away.scale(AWAY)), 4);
        if (to != null) Teleport.of(you).fallGuard(100).go(sl, to);
        you.invulnerableTime = 20;
        PaperFx.takesTheBlow(Eyes.all(sl), was, you.getYRot(), 1, you);
        if (FoolPathway.isFool(you, 1)) nobodyLeft(you, sl);
    }

    /** They think they have killed you. */
    private static void nobodyLeft(LivingEntity you, ServerLevel sl) {
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), NEAR)) if (one instanceof Mob mob) {
            LoseTrack.forget(mob, you);
            Forgotten.apply(mob, you, LOST);
        }
        Unreadable.apply(you, LOST, 3);
    }

    /** What kills others outright hits paper: one sits in your chest, and it takes ten minutes to fold another one in there. */
    static boolean heart(ServerPlayer you, DamageSource source) {
        if (Smile.billing || !FoolPathway.isFool(you, 3) || Kept.of(you).getLongOr("fool_heart", 0) > you.level().getGameTime() || source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD) || FoolMatchups.goesThroughPaper(you, source)) return false;
        float blow = DeathSaves.lethalAmount(you);
        if (blow < you.getMaxHealth() * 1.5f) return false;                                             // only what is meant to kill outright
        Kept.of(you).putLong("fool_heart", you.level().getGameTime() + HEART);
        you.setHealth(Math.max(1, DeathSaves.healthBefore(you, 1)));
        PaperFx.heart(Eyes.all(you.level()), you);
        return true;
    }

    /** Sequence 0: you get up as one that stands nearby, once a minute. */
    static boolean getsUpAs(ServerPlayer you, DamageSource source) {
        if (Smile.billing || !FoolPathway.isFool(you, 0) || GOT_UP.is(you) || FoolMatchups.goesThroughPaper(you, source)) return false;
        for (Lies.Lie lie : Lies.of(you)) if (lie.kind.equals("figurine") && lie.sl == you.level() && lie.body != null && lie.body.isAlive() && lie.at().distanceTo(you.position()) <= NEAR) {
            GOT_UP.set(you, GETS_UP);
            Vec3 was = you.position(), to = lie.at();
            PaperFx.takesTheBlow(Eyes.all(lie.sl), was, you.getYRot(), 1, you);
            lie.end();
            you.setHealth(you.getMaxHealth() / 2);
            you.clearFire();
            DeathSaves.grace(you, 20);
            Teleport.of(you).ignoringTeleportRoots().fallGuard(60).go(lie.sl, to);
            return true;
        }
        return false;
    }

    /** From Sequence 3 on paper also takes what holds and curses you: one of them for all of it, every five seconds at most. */
    static void tick(ServerPlayer you, long time) {
        if (time % 10 != 0 || FoolPathway.sequenceOf(you) > 3 || inSleeve(you) <= 0 || CLEARED.is(you)) return;
        boolean held = Root.has(you, RootRestriction.MOVE) && Root.ticksLeft(you, RootRestriction.MOVE) > 10;
        if (!held && Misfortune.level(you) < 3 && Spells.harmfulEffects(you).stream().noneMatch(one -> one.getDuration() > 100 && one.getAmplifier() > 0)) return;
        if (FoolMatchups.cursePierces(you)) return;
        CLEARED.set(you, CLEARS);
        setSleeve(you, inSleeve(you) - 1);
        Root.remove(you);
        Spells.cleanse(you);
        Cleansing.cleanseStatuses(you);
        PaperFx.burns(Eyes.all(you.level()), you.position().add(Spells.flatLook(you)), you.getYRot(), .6f);
    }

    static void forget(UUID who) {
        FOLDING.remove(who);
        CLEARED.end(who);
    }

    static void stops() {
        FOLDING.clear();
        CLEARED.clear();
        GOT_UP.clear();
    }
}
