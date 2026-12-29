package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.combat.Dossier;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Appraisal;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.WeaknessTable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Key 1, Sight (docs/pathways/death/DEATH.md, "Keys"): Spirit Vision (Corpse Collector 9) on the plain
 * key, Eye of Death (Gravedigger 8) sneaking. Both grow at Spirit Medium (7) and Undying (4). No cooldown.
 */
final class DeathPathwaySight {

    private DeathPathwaySight() {}

    // =========================
    // Spirit Vision (Corpse Collector 9)
    // For VISION_TICKS you see the spirit world: everything alive within reach shows as a pale outline through walls,
    // the undead and the evil sickly green. From Spirit Medium (7) the hidden within VISION_PULL are pulled out of
    // hiding. Press again: it ends (free).
    // =========================
    static final int VISION_SEQUENCE = DeathPathway.CORPSE_COLLECTOR;
    static final int VISION_COST = LowSequenceCosts.SEQ9_NORMAL;
    static final int VISION_TICKS = 400;
    static final double VISION_RANGE = 32.0;
    static final double VISION_RANGE_MEDIUM = 48.0;         // Spirit Medium (7)
    static final double VISION_RANGE_UNDYING = 64.0;        // Undying (4)
    static final double VISION_PULL = 12.0;                 // Spirit Medium (7): no one hides this close

    // =========================
    // Eye of Death (Gravedigger 8)
    // For EYE_TICKS the enemy you look at is read in chat (Dossier) and its node found: your ability hits on it do
    // EYE_BONUS more, EYE_BONUS_DEAD on the undead, spirits and rampagers (anyone gone mad: Madness).
    // =========================
    static final int EYE_SEQUENCE = DeathPathway.GRAVEDIGGER;
    static final int EYE_COST = LowSequenceCosts.SEQ8_NORMAL;
    static final int EYE_TICKS = 240;
    static final double EYE_RANGE = 40.0;
    static final double EYE_RANGE_MEDIUM = 60.0;
    static final double EYE_RANGE_UNDYING = 80.0;
    static final float EYE_BONUS = 0.15f;
    static final float EYE_BONUS_DEAD = 0.30f;

    /** What a read enemy is: "dead" (undead, spirits, rampagers) or "living". */
    static final WeaknessTable SOULS = WeaknessTable.otherwise("living")
            .rule("dead", one -> DeathPathway.isDead(one) || Madness.get(one) > 0);

    static final String VISION_UNTIL = "pale_emperor_vision_until";
    static final String VISION_TAG = "pale_emperor_vision_tag";

    // =========================
    // Spirit Vision
    // =========================

    static boolean hasVision(Player player) {
        return DeathPathway.isActive(player, VISION_UNTIL);
    }

    static void spiritVision(ServerPlayer player, ServerLevel sl) {
        if (hasVision(player)) {
            endVision(player, sl);
            return;
        }
        if (!DeathPathway.pay(player, VISION_COST)) return;
        String tag = DeathPathwayFx.tagFor("spirit_vision");
        player.getPersistentData().putLong(VISION_UNTIL, sl.getGameTime() + VISION_TICKS);
        player.getPersistentData().putString(VISION_TAG, tag);
        DeathPathwayFx.spiritVision(sl, player, VISION_TICKS, tag);
        visionSees(player, sl);
    }

    private static double visionRange(Player player) {
        return DeathPathway.grown(player, DeathPathway.UNDYING) ? VISION_RANGE_UNDYING
                : DeathPathway.grown(player, DeathPathway.SPIRIT_MEDIUM) ? VISION_RANGE_MEDIUM : VISION_RANGE;
    }

    private static void visionSees(ServerPlayer player, ServerLevel sl) {
        boolean pulls = DeathPathway.grown(player, DeathPathway.SPIRIT_MEDIUM);
        for (LivingEntity one : Spells.livingAround(player, sl, player.position(), visionRange(player))) {
            DeathPathwayFx.spiritVisionSees(player, one, DeathPathway.isDead(one) || Spells.isEvil(one));
            if (pulls && one.distanceTo(player) <= VISION_PULL && !Spells.isFriend(player, one)) Exposed.apply(one, 20);
        }
    }

    private static void endVision(ServerPlayer player, ServerLevel sl) {
        String tag = player.getPersistentData().getStringOr(VISION_TAG, "");
        player.getPersistentData().remove(VISION_UNTIL);
        player.getPersistentData().remove(VISION_TAG);
        DeathPathwayFx.spiritVisionEnd(sl, player, tag);
    }

    /** Every 10 ticks for a Death Beyonder: what Spirit Vision shows, and its end. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        if (hasVision(player)) {
            visionSees(player, sl);
        } else if (player.getPersistentData().contains(VISION_TAG)) {
            endVision(player, sl);
        }
    }

    // =========================
    // Eye of Death
    // =========================

    static void eyeOfDeath(ServerPlayer player, ServerLevel sl) {
        boolean undying = DeathPathway.grown(player, DeathPathway.UNDYING);
        boolean medium = DeathPathway.grown(player, DeathPathway.SPIRIT_MEDIUM);
        LivingEntity target = Spells.aimEnemy(player, sl, undying ? EYE_RANGE_UNDYING : medium ? EYE_RANGE_MEDIUM : EYE_RANGE);
        if (target == null) {
            Spells.tell(player, Component.literal("Your grey eyes find no one to read."));
            return;                                                             // nothing spent
        }
        if (!DeathPathway.pay(player, EYE_COST)) return;
        read(player, sl, target, undying ? 3 : medium ? 2 : 1);
    }

    /** The read itself (paid): the Dossier, the node found, the grey sight. */
    static void read(ServerPlayer player, ServerLevel sl, LivingEntity target, int depth) {
        String tag = DeathPathwayFx.tagFor("eye_of_death");
        DeathPathwayFx.eyeOfDeath(sl, player, EYE_TICKS, tag);
        DeathPathwayFx.deathRead(player, target, EYE_TICKS);
        String soul = SOULS.of(target);
        Appraisal.mark(player, target, soul, EYE_TICKS, soul.equals("dead") ? EYE_BONUS_DEAD : EYE_BONUS);
        Dossier.tell(player, target, depth);
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(VISION_UNTIL);
        player.getPersistentData().remove(VISION_TAG);
    }
}
