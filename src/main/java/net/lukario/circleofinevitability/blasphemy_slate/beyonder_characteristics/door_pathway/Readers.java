package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Reader's eye: look at a Beyonder for two seconds, and you know their Pathway, their Sequence, their bar, and which of their powers your book lacks. */
final class Readers {

    static final int LOOKS = 4;
    static final double REACH = 24;

    private record Look(int who, int times) {}
    private static final Map<UUID, Look> LOOKING = new HashMap<>();

    private Readers() {}

    /** Twice a second, from Sequence 6 on. */
    static void looks(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        double reach = DoorPathway.grownReach(player, 6, REACH);
        LivingEntity aimed = Eye.of(player).first(player, reach, .4, one -> one != player && !one.isSpectator() && Beyonders.isBeyonder(one));
        Look before = LOOKING.get(player.getUUID());
        int times = aimed == null ? 0 : before != null && before.who == aimed.getId() ? before.times + 1 : 1;
        if (aimed == null) LOOKING.remove(player.getUUID());
        else LOOKING.put(player.getUUID(), new Look(aimed.getId(), times));
        if (aimed != null && times >= (sequence <= 4 ? 1 : LOOKS) && reads(player, aimed)) player.sendOverlayMessage(Component.literal(says(player, aimed)));
        if (player.tickCount % 20 != 0) return;
        if (sequence <= 2) {
            int left = 8;
            for (LivingEntity one : Spells.livingAround(player, sl, player.position(), reach)) if (left > 0 && Beyonders.isBeyonder(one) && reads(player, one) && player.hasLineOfSight(one)) {
                shows(player, one);
                left--;
            }
        } else if (aimed != null && times >= (sequence <= 4 ? 1 : LOOKS) && reads(player, aimed)) shows(player, aimed);
    }

    /** From Sequence 4 on through every disguise. */
    static boolean reads(ServerPlayer player, LivingEntity one) { return !KeptSecrets.hiddenFrom(player, one) && (DoorPathway.isDoor(player, 4) || !Interference.covers(one) && !Concealment.isHidden(one)); }

    private static void shows(ServerPlayer player, LivingEntity one) { FormsFx.readersEye(player, one, Beyonders.pathwayOf(one).toLowerCase(Locale.ROOT).replace(' ', '_')); }

    static String says(ServerPlayer player, LivingEntity one) {
        float full = Spells.maxSpiritualityOf(one);
        Set<String> have = new HashSet<>();
        for (Book.Leaf leaf : Book.leaves(player)) have.add(leaf.what());
        List<String> lack = new ArrayList<>();
        for (AbilityCatalog.Power power : AbilityCatalog.soulPowers(Beyonders.pathwayOf(one), Beyonders.sequenceOf(one)).reversed())
            if (power.cast().copyable() && !have.contains(power.id())) lack.add(AbilityCatalog.shortName(power));
        return Beyonders.pathwayOf(one) + ", Sequence " + Beyonders.sequenceOf(one) + (full <= 0 ? "" : ", bar " + Math.round(100 * Spells.spiritualityOf(one) / full) + "%")
                + (lack.isEmpty() ? ". You have all of it." : ". You lack " + lack.size() + ": " + String.join(", ", lack.subList(0, Math.min(2, lack.size()))) + (lack.size() > 2 ? ", ..." : ""));
    }

    static void forget(UUID who) { LOOKING.remove(who); }

    static void stops() { LOOKING.clear(); }
}
