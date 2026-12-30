package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Crimson Cry: the first line of a poem has ten words. You begin with the last two, and every Sequence gives you one more. */
final class CrimsonCry {

    static final double REACH = 16, EACH = 2, FRONT = 60, EVERYBODY = 48;
    static final int HORROR = 40;

    /** Which cry of theirs is still going: a blow at Sequence 8 ends it. */
    private static final Map<UUID, Integer> CRIES = new HashMap<>();

    private CrimsonCry() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (!Poems.hasVoice(player)) return DarknessPathway.refuse(player, "You have no voice.");
        return cries(player, sl) ? AbilityWheel.Result.DONE : DarknessPathway.refuse(player, "Nobody is in front of you.");
    }

    static boolean cries(LivingEntity you, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(you);
        List<String> words = PoemsFx.wordsAt(sequence);
        Set<LivingEntity> found = new LinkedHashSet<>(Spells.enemiesInSight(you, sl, REACH + EACH * (8 - sequence), FRONT));
        if (sequence <= 4) found.addAll(NightDomain.enemiesIn(you));
        if (sequence > 6) found.removeIf(one -> BodyKind.of(one) == BodyKind.SPIRIT);
        if (found.isEmpty() && sequence == 0) found.addAll(Spells.enemiesAround(you, sl, you.position(), EVERYBODY));
        List<LivingEntity> targets = new ArrayList<>(found);
        if (targets.isEmpty()) return false;
        targets.sort(Comparator.comparingDouble(you::distanceToSqr));
        Set<LivingEntity> afraid = new HashSet<>();
        for (LivingEntity one : targets) if (Moods.isInHorror(one)) afraid.add(one);
        Eyes all = Eyes.all(sl), heard = all;
        if (sequence <= 2) {                                                    // only the one who is hit can hear you
            List<ServerPlayer> ears = new ArrayList<>();
            for (LivingEntity one : targets) if (one instanceof ServerPlayer player) ears.add(player);
            if (you instanceof ServerPlayer player) ears.add(player);
            heard = Eyes.only(sl, ears);
        }
        PoemsFx.cry(all, heard, you, targets, words);
        int mine = CRIES.merge(you.getUUID(), 1, Integer::sum);
        float damage = DarknessGrowth.CRY.floatAt(sequence);
        for (int n = 0; n < words.size(); n++) {
            LivingEntity one = targets.get(n % targets.size());
            boolean last = n == words.size() - 1 && sequence == 0;
            Later.run(sl, PoemsFx.wordHits(n, you.getEyePosition().distanceTo(one.getBoundingBox().getCenter())), () -> {
                if (!you.isAlive() || CRIES.getOrDefault(you.getUUID(), 0) != mine) return;
                if (one.isAlive() && one.level() == sl) hits(you, one, damage, afraid.contains(one), sequence);
                if (!last) return;
                PoemsFx.cryForAll(all, you.position(), EVERYBODY);
                Later.run(sl, PoemsFx.CRY_FOR_ALL, () -> { for (LivingEntity other : Spells.enemiesAround(you, sl, you.position(), EVERYBODY)) if (other != one) hits(you, other, damage, afraid.contains(other), sequence); });
            });
        }
        return true;
    }

    private static void hits(LivingEntity you, LivingEntity one, float damage, boolean afraid, int sequence) {
        BodyKind body = BodyKind.of(one);
        float more = sequence <= 6 && (body == BodyKind.SPIRIT || body == BodyKind.UNDEAD) ? 1.5f : 1;
        if (sequence <= 3 && afraid) more *= 1.5f;
        DarknessPathway.strike(you, one, damage * more, sequence <= 6 ? DarknessPathway.How.THROUGH : DarknessPathway.How.PLAIN);
        if (!one.isAlive()) return;
        Moods.horror(you, one, HORROR);
        if (sequence <= 1) Misfortune.add(one, you, 1, Misfortune.MAX_LEVEL, 600);
    }

    /** At Sequence 8 a blow takes the rest of it out of your mouth. */
    static void struck(LivingEntity you) { if (CRIES.containsKey(you.getUUID()) && DarknessPathway.sequenceOf(you) >= 8) CRIES.merge(you.getUUID(), 1, Integer::sum); }

    static void forget(UUID who) { CRIES.remove(who); }

    static void stops() { CRIES.clear(); }
}
