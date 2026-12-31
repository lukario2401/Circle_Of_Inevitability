package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.fool.FoolFigurineFx;
import net.lukario.circleofinevitability.status.DeclaredDead;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Darkness against other Pathways: every special case in one place, asked where it matters. One more is a method here and one call. What has a place of its
 * own elsewhere: the Sun's light (Lamps, Tide), the fate Pathways (Curse), lightning in the Night Domain (NightDomain).
 */
final class DarknessMatchups {

    /** Who knows everything and who hides everything are equals. */
    static final Set<String> KNOWS_ALL = Set.of("White Tower", "Hermit");
    /** Dreams that mean well. */
    private static final Set<DreamsFx.Dream> GENTLE = EnumSet.of(DreamsFx.Dream.CONFESSION, DreamsFx.Dream.HOME, DreamsFx.Dream.AN_OLD_FRIEND);
    static final float CRUEL = 1.5f;
    static final int DOOR_LATE = 20, STOLEN = 600;

    /** Stolen from their Night: until when each level comes back. */
    private static final Map<UUID, List<Long>> THEFTS = new HashMap<>();

    private DarknessMatchups() {}

    private static boolean is(LivingEntity one, String pathway) { return pathway.equals(DarknessPathway.pathwayOf(one)); }

    static void init() {
        // a Dreamless never goes under
        Tide.addFloor(one -> is(one, "Eternal Edict") && Beyonder.hasSequence(one, 9));
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.error.ErrorPathway.addTheftListener(DarknessMatchups::stolen);
        // in your Domain the Doors of an enemy open a second later
        Passages.addDelay(door -> is(door.owner, "Door") && holdsUp(door.owner, door.level, door.at) ? DOOR_LATE : 0);
    }

    /** They stand, or their Door does, in the Night Domain of an enemy. */
    static boolean holdsUp(LivingEntity one, ServerLevel sl, net.minecraft.world.phys.Vec3 at) { return NightDomain.enemyAt(one, sl, at); }

    /** Two masters of dreams: against a Visionary the gentle ones fail. */
    static boolean fails(LivingEntity who, DreamsFx.Dream dream) { return is(who, "Visionary") && GENTLE.contains(dream); }

    /** ...and the cruel ones do half as much again. */
    static float cruel(LivingEntity who) { return is(who, "Visionary") ? CRUEL : 1; }

    /** Death keeps the undead: only from Sequence 1 on can its servants be taken. */
    static boolean belongsToDeath(LivingEntity you, Mob mob) {
        if (DarknessPathway.sequenceOf(you) <= 1 || !(mob.level() instanceof ServerLevel sl)) return false;
        UUID master = DeclaredDead.masterOf(mob);
        return master != null && sl.getEntity(master) instanceof LivingEntity owner && owner != you && is(owner, "Death");
    }

    /** The Moon sees in your dark as well as you do. */
    static boolean seesInTheDark(LivingEntity one) { return is(one, "Moon"); }

    /** Hair against hair. */
    static boolean hasOwnHair(LivingEntity one) { return is(one, "Demoness"); }

    /** A paper substitute goes under in its place. */
    static boolean paperGoesUnder(LivingEntity who, ServerLevel sl) {
        if (net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway.paperTakesIt(who)) return true;
        if (!is(who, "Miracle Invoker") || !Substitute.isArmed(who)) return false;
        Substitute.disarm(who);
        FoolFigurineFx.figurine(sl, who.position(), who.getYRot());
        Spells.tell(who, Component.literal("A paper figurine went under in your place."));
        return true;
    }

    /** Error has stolen from them: one level of the Night is gone for 30 seconds, and they feel it at once. */
    static void stolen(Entity thief, LivingEntity from) {
        if (!DarknessPathway.isDarkness(from, 9)) return;
        THEFTS.computeIfAbsent(from.getUUID(), id -> new java.util.ArrayList<>()).add(from.level().getGameTime() + STOLEN);
        Spells.tell(from, Component.literal("It has become a little lighter around you. " + thief.getName().getString() + " has stolen a piece of your night."));
        if (from instanceof net.minecraft.server.level.ServerPlayer player) DarknessHud.danger(player, thief.position(), 40);
    }

    /** How many levels of their Night are gone. */
    static int missing(LivingEntity who) {
        if (THEFTS.isEmpty() || !(THEFTS.get(who.getUUID()) instanceof List<Long> all)) return 0;
        all.removeIf(until -> until <= who.level().getGameTime());
        if (all.isEmpty()) THEFTS.remove(who.getUUID());
        return all.size();
    }

    static void stops() { THEFTS.clear(); }
}
