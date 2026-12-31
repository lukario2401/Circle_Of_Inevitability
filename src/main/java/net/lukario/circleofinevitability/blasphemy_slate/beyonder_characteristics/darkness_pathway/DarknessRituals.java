package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.advancing.RitualCondition;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Nemesis;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;

/** What the rituals of this Pathway ask for that the files cannot say by themselves. The files: data/.../advancement_ritual/darkness_&lt;n&gt;.json. */
final class DarknessRituals {

    static final String MISFORTUNE = "darkness_misfortune";
    static final double FEARS = 16, ASLEEP = 32;
    static final float HEARTS = 6;

    private DarknessRituals() {}

    static void init() {
        RitualCondition.Now.register("deepest_fear", (player, table) -> faces(player), () -> Component.literal("What has killed you most often stands within 16 blocks, you have 3 hearts or less, and you do not run"));
        RitualCondition.Now.register("solitude", (player, table) -> DarknessDeeds.wasAlone(player),
                () -> Component.literal("You have been alone in the dark for " + Config.darknessSolitudeMinutes + " minutes: nobody within 128 blocks, no light above 3, not one word in the chat"));
        RitualCondition.Now.register("god_asleep", (player, table) -> godSleeps(player), () -> Component.literal("Within 32 blocks a boss or a Beyonder of Sequence 0 is asleep because of you"));
        RitualCondition.Characteristic.addListener((player, pathway, count) -> {
            if (!DarknessPathway.PATHWAY.equals(SoulCore.getPathway(player)) || SoulCore.getSequence(player) != 5) return;
            for (Bloodlines.One one : Bloodlines.ALL.values()) if (one.pathway().equals(pathway)) {
                Bloodlines.gives(player, one.blood(), count - 1);
                player.sendSystemMessage(Component.literal("From now on the blood of " + one.blood().title + " is in you. " + one.does()));
            }
        });
        Digestion.addListener((player, sequence) -> DarknessDeeds.solitude(player, 0));
        Misfortune.addListener((victim, mishap, source) -> {
            UUID by = source != null ? source.getUUID() : Misfortune.sourceId(victim);
            if (by != null && !by.equals(victim.getUUID()) && victim.level() instanceof ServerLevel sl && sl.getServer().getPlayerList().getPlayer(by) instanceof ServerPlayer player && DarknessPathway.isDarkness(player, 4)) DarknessDeeds.mishap(player, victim);
        });
    }

    /** Whoever has never died of a creature has nothing to be afraid of yet. */
    static boolean faces(ServerPlayer player) {
        EntityType<?> fear = Nemesis.of(player);
        if (fear == null || player.getHealth() > HEARTS || player.isSprinting()) return false;
        return !player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(FEARS), one -> one != player && one.isAlive() && one.getType() == fear && one.distanceTo(player) <= FEARS).isEmpty();
    }

    static boolean godSleeps(ServerPlayer player) {
        for (Sleepers.Sleep sleep : Sleepers.all())
            if (sleep.by == player && sleep.who.isAlive() && sleep.who.level() == player.level() && sleep.who.distanceTo(player) <= ASLEEP && (Spells.isBoss(sleep.who) || SequenceGap.sequenceOf(sleep.who) == 0)) return true;
        return false;
    }
}
