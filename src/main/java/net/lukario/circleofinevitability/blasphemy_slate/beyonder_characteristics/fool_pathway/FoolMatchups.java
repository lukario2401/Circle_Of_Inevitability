package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.error.ErrorPathway;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Marks;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.SpellSeal;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * The Fool against other Pathways: every special case in one place, asked where it matters. One more is a method here and one call. What has a place of its own
 * elsewhere: the White Tower (FiveEyes.most), the Door (whoever leaves No Way Out through a Door is out: combat/Enclosure), the fires of a Red Priest (Flames).
 */
final class FoolMatchups {

    /** What these do to a puppet reaches whoever holds its threads. */
    static final Set<String> CURSES = Set.of("Chained", "Abyss", "Patriarch");
    static final double NEAR = 64, SUN = 16;
    static final float CURSED = .5f;
    static final int EATEN = 1200, DEATHS = 1200;
    /** The mark Error leaves on a creature that has nothing left to steal. */
    private static final String STOLEN_FROM = "worm_of_time_emptied";
    private static boolean passing;

    private FoolMatchups() {}

    private static boolean is(@Nullable LivingEntity one, String pathway) { return one != null && pathway.equals(FoolPathway.pathwayOf(one)); }

    static void init() {
        // Mother: whatever it gives new life to is alive again and no puppet any more, and its healing opens an eye
        Healing.addScale((source, target) -> {
            if (source == target || !is(source, "Mother")) return 1;
            if (target instanceof Mob mob && Puppets.is(mob) && !Puppets.isOf(mob, source)) Later.run((ServerLevel) mob.level(), 1, () -> { if (mob.isAlive() && Puppets.is(mob)) livesAgain(mob, source); });
            if (FiveEyes.of(target) > 0) FiveEyes.open(target, 1);
            return 1;
        });
        // Second Law: when an image of you rots, you rot along
        Rot.addGainRule((target, source, amount) -> {
            if (!passing && is(source, "Second Law") && Lies.is(target) instanceof Lies.Lie lie && lie.body != lie.you && !Puppets.is(target)) {
                passing = true;
                try {
                    Rot.add(lie.you, source, amount);
                } finally {
                    passing = false;
                }
            }
            return amount;
        });
        // Eternal Edict: it weaves fate and you jam it. At the same Sequence neither of you gets anything out of it
        FateWeave.addImmunity((weaver, target) -> is(weaver, "Eternal Edict") && FoolPathway.isFool(target, 2) && Beyonders.sequenceOf(weaver) == FoolPathway.sequenceOf(target));
        ErrorPathway.addTheftListener(FoolMatchups::stolen);
    }

    // ---------- minds ----------

    /** Visionary: their suggestions and your False Thoughts cancel each other out. */
    static boolean cancelsThoughts(LivingEntity you, LivingEntity who) {
        if (!is(who, "Visionary")) return false;
        Spells.tell(you, Component.literal("They know every thought in their head, and this one was not there before."));
        return true;
    }

    /** Justiciar: a contract cannot be fooled. It finds you under any face, and what it has joined you cannot untie. */
    static boolean knowsYou(LivingEntity who) { return is(who, "Justiciar"); }

    /** Wheel Of Fortune: the fate of a puppet is eerily still, so none of them ever passes for alive in front of it. */
    static boolean seesNoLife(LivingEntity who, String lie) { return lie.equals("puppet") && is(who, "Wheel Of Fortune"); }

    // ---------- fate ----------

    /** Whose fate is not yours to jam: a stronger Wheel Of Fortune, and an Eternal Edict of your own Sequence or stronger. */
    static boolean cannotJam(LivingEntity you, LivingEntity who) {
        if (!Spells.isEnemy(you, who)) return false;
        int yours = FoolPathway.sequenceOf(you), theirs = Beyonders.sequenceOf(who);
        if (!(is(who, "Wheel Of Fortune") && theirs < yours || is(who, "Eternal Edict") && theirs <= yours)) return false;
        Spells.tell(you, Component.literal("Somebody holds on to their fate from the other side."));
        return true;
    }

    // ---------- paper ----------

    /** Death: no figurine saves you from its blow. Red Priest: its fire burns the paper before you can slip away. */
    static boolean goesThroughPaper(ServerPlayer you, DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity by)) return false;
        if (is(by, "Death")) return true;
        if (!is(by, "Red Priest") || !source.is(DamageTypeTags.IS_FIRE)) return false;
        Figurines.setSleeve(you, Figurines.inSleeve(you) - 1);
        PaperFx.burns(Eyes.all(you.level()), you.position().add(Spells.flatLook(you)), you.getYRot(), .6f);
        you.sendOverlayMessage(Component.literal("The paper burns before you can slip out of it"));
        return true;
    }

    /** Demoness: a figurine catches the curse of a weaker one. Against a strong one you need the figurine and the fog. */
    static boolean cursePierces(ServerPlayer you) {
        if (FogAndFrost.stands(you) || HideInTheFog.is(you)) return false;
        int yours = FoolPathway.sequenceOf(you);
        return !you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(NEAR), one -> one != you && one.isAlive() && is(one, "Demoness") && Beyonders.sequenceOf(one) < yours && Spells.isEnemy(one, you)).isEmpty();
    }

    // ---------- your images and your puppets ----------

    /** Everlasting: its voice goes past every puppet and every image and finds the real you. */
    static boolean neverPast(LivingEntity attacker) { return is(attacker, "Everlasting"); }

    /** A blow has landed on somebody who may be yours. */
    static void struck(LivingEntity victim, LivingEntity attacker, DamageSource source, float amount) {
        if (passing) return;
        LivingEntity master = Puppets.master(victim);
        LivingEntity you = master != null ? master : Lies.is(victim) instanceof Lies.Lie lie && lie.body != lie.you ? lie.you : null;
        if (you == null || you == attacker || !you.isAlive() || you.level() != victim.level() || !Spells.isEnemy(attacker, you)) return;
        if (neverPast(attacker)) reaches(you, source, amount);
        else if (master != null && CURSES.contains(FoolPathway.pathwayOf(attacker))) {
            reaches(you, source, amount * CURSED);
            for (MobEffectInstance one : Spells.harmfulEffects(victim)) you.addEffect(new MobEffectInstance(one), attacker);
            Spells.tell(you, Component.literal("A curse climbs up your thread."));
        } else if (master != null && is(attacker, "Death") && victim instanceof Mob mob && !WormOfSpirit.has(mob)) {
            Later.run((ServerLevel) mob.level(), 1, () -> { if (mob.isAlive() && Puppets.is(mob) && attacker.isAlive()) belongsToDeath(mob, you, attacker); });
        }
    }

    private static void reaches(LivingEntity you, DamageSource source, float amount) {
        passing = true;
        try {
            you.invulnerableTime = 0;
            you.hurtServer((ServerLevel) you.level(), source, amount);
        } finally {
            passing = false;
        }
    }

    /** Its threads are gone, and nothing else has happened to it. */
    private static void cut(Mob mob) {
        LivingEntity master = Puppets.master(mob);
        if (master instanceof Player player) Puppets.list(player).remove(mob.getStringUUID());
        Orders.forget(mob);
        mob.getPersistentData().remove(Puppets.WORM);
        Marionette.forget(mob);
        Eyes.all((ServerLevel) mob.level()).clear(mob, FoolPathway.tag("puppet", mob));
    }

    static void livesAgain(Mob mob, LivingEntity by) {
        LivingEntity master = Puppets.master(mob);
        cut(mob);
        mob.setTarget(null);
        if (master != null) Spells.tell(master, Component.literal(by.getName().getString() + " has given one of your puppets a life of its own."));
    }

    /** Death takes a puppet that has no worm in it. */
    static void belongsToDeath(Mob mob, LivingEntity you, LivingEntity death) {
        cut(mob);
        if (!Marionette.summon(mob, death, DEATHS)) return;
        Marionette.send(mob, you);
        Spells.tell(you, Component.literal("One of your puppets belongs to Death now. There was no worm in it."));
    }

    /** Tail Devourer: it has eaten a puppet with a worm in it, and with the worm goes what you did last. Ask before the worm is dead. */
    static void eaten(LivingEntity victim, @Nullable LivingEntity killer) {
        if (!is(killer, "Tail Devourer") || !WormOfSpirit.has(victim) || !(Puppets.master(victim) instanceof LivingEntity you)) return;
        Casts.Cast last = Casts.last(you);
        if (last == null || !SpellSeal.seal(you, last, EATEN)) return;
        Spells.tell(you, Component.literal("It has eaten a worm of yours, and " + (last.entry() == null ? "something you could do" : last.entry().name()) + " with it. For a minute you do not know how it goes."));
    }

    // ---------- the rest ----------

    /** Error steals even your people from the past, because their time is only borrowed. From Sequence 1 on, what it steals from a puppet is not missing. */
    static void stolen(Player thief, LivingEntity from) {
        if (from instanceof Mob mob && Puppets.master(mob) instanceof LivingEntity you && FoolPathway.sequenceOf(you) <= 1) {
            Later.run((ServerLevel) mob.level(), 2, () -> Marks.clear(mob, STOLEN_FROM));
            return;
        }
        if (!FoolPathway.isFool(from, 3)) return;
        List<Mob> all = CallItUp.of(from);
        if (all.isEmpty()) return;
        Mob mob = all.getFirst();
        String name = mob.getName().getString();
        CallItUp.taken(mob, thief);
        Spells.tell(from, Component.literal(thief.getName().getString() + " has stolen " + name + " from you. Their time was only borrowed."));
    }

    /** Sun: in its light your Lies last half as long. */
    static boolean inItsLight(Lies.Lie lie) {
        return !lie.sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(lie.at(), lie.at()).inflate(SUN), one -> one.isAlive() && is(one, "Sun") && Spells.isEnemy(lie.you, one)).isEmpty();
    }

    /** Darkness: a stronger one of theirs slips into one of their people whom you have called up. Null: nobody does. */
    static @Nullable LivingEntity slipsIn(LivingEntity you, LivingEntity called, @Nullable ServerPlayer person, ServerLevel sl) {
        LivingEntity who = is(called, "Darkness") ? called : is(person, "Darkness") ? person : null;
        if (who == null) return null;
        int theirs = Beyonders.sequenceOf(who);
        return Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, called.getBoundingBox().inflate(NEAR), one -> one != you && one != called && one != person && one.isAlive() && is(one, "Darkness") && Beyonders.sequenceOf(one) < theirs && !CallItUp.is(one)), called.position());
    }
}
