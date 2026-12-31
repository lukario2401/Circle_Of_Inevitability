package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Residue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public class SoulCore {

    private static final String MOD_TAG = "circle_of_inevitability";

    private static CompoundTag getModData(Player player) {
        CompoundTag data = player.getPersistentData();

        if (!data.contains(MOD_TAG)) {
            data.put(MOD_TAG, new CompoundTag());
        }

        return data.getCompoundOrEmpty(MOD_TAG);
    }

    // =========================
    // Sequence: 9 (weakest) .. 0 (strongest). The old ascension level was 9 - Sequence.
    // Ability gates go through Beyonder.hasSequence, scaling through Beyonder.powerLevel / powerScale.
    // =========================
    public static int getSequence(Player player) {
        CompoundTag tag = getModData(player);

        if (!tag.contains("sequence")) {
            tag.putInt("sequence", Beyonder.WEAKEST_SEQUENCE); // everyone starts at Sequence 9
        }

        return tag.getIntOr("sequence", Beyonder.WEAKEST_SEQUENCE);
    }


    public static void setSequence(Player player, int value) {
        int clamped = Math.min(Beyonder.WEAKEST_SEQUENCE, Math.max(Beyonder.STRONGEST_SEQUENCE, value));
        getModData(player).putInt("sequence", clamped);

        setSpiritualityQuietly(player, getSpirituality(player)); // the maximum may have changed
    }

    // =========================
    // Corruption
    // =========================

    public static final int FIRST_HARMFUL_CORRUPTION = 66;
    public static final int MAX_CORRUPTION = 100;

    private static CompoundTag getModDataCorruption(LivingEntity entity) {
        CompoundTag persistentData = entity.getPersistentData();

        if (!persistentData.contains(MOD_TAG)) {
            persistentData.put(MOD_TAG, new CompoundTag());
        }

        return persistentData.getCompoundOrEmpty(MOD_TAG);
    }

    public static int getCorruption(LivingEntity livingEntity) {
        CompoundTag tag = getModDataCorruption(livingEntity);

        if (!tag.contains("corruption_level")) {
            tag.putInt("corruption_level", 0);
        }

        return tag.getIntOr("corruption_level", 0);
    }

    public static void setCorruption(LivingEntity livingEntity, int value) {
        int clamped = Math.min(MAX_CORRUPTION, Math.max(0, value));

        getModDataCorruption(livingEntity).putInt("corruption_level", clamped);
    }

    // =========================
    // Spirituality (the resource abilities spend)
    // =========================
    /** What getSpirituality answers during Beyonder.castUnbound: more than any ability costs. */
    private static final float UNBOUND_SPIRITUALITY = 10_000_000f;

    public static float getSpirituality(Player player) {
        if (Beyonder.isCastingUnbound(player)) {
            float multiplier = Beyonder.unboundCostMultiplier(player);
            if (multiplier <= 0f) return UNBOUND_SPIRITUALITY;                // a stolen ability costs nothing
            return storedSpirituality(player) / multiplier;                  // ...or several times its cost (see castUnbound)
        }
        return storedSpirituality(player);
    }

    private static float storedSpirituality(Player player) {
        CompoundTag tag = getModData(player);

        if (!tag.contains("spirituality")) {
            tag.putFloat("spirituality", 0);
        }

        // never above the maximum: when a max potion runs out, what no longer fits is gone, and nobody counts it as spent
        return Math.min(tag.getFloatOr("spirituality", 0f), Beyonder.maxSpirituality(player));
    }

    /** Sets spirituality (clamped to 0..max). A decrease counts as spirituality spent on an ability and feeds digestion. */
    public static void setSpirituality(Player player, float value) {
        if (Beyonder.isCastingUnbound(player)) {
            float multiplier = Beyonder.unboundCostMultiplier(player);
            if (multiplier <= 0f) {
                // a stolen ability: nothing is taken. A lower value is the ability paying, which tells castUnbound it went off
                if (value < UNBOUND_SPIRITUALITY) Beyonder.costWaived();
                return;
            }
            // paid several times over: the ability saw stored / multiplier, so each point it takes is 'multiplier' points
            float stored = storedSpirituality(player);
            float seen = stored / multiplier;
            if (value < seen) Beyonder.costWaived();                         // (it paid: it went off)
            float after = storeSpirituality(player, stored + (value - seen) * multiplier);
            if (after < stored) {
                Digestion.onSpiritualitySpent(player, stored - after);
                net.lukario.circleofinevitability.combat.Spells.spent(player, stored - after);
                Residue.spent(player);                                       // where it was cast (combat/Residue)
                Casts.spent(player);                                         // a key press that paid went off (combat/Casts)
            }
            return;
        }
        float before = getSpirituality(player);
        float after = setSpiritualityQuietly(player, value);
        if (after < before) {
            Digestion.onSpiritualitySpent(player, before - after);
            net.lukario.circleofinevitability.combat.Spells.spent(player, before - after);
            Residue.spent(player);                                           // where it was cast (combat/Residue)
            Casts.spent(player);                                             // a key press that paid went off (combat/Casts)
        }
    }

    /** Sets spirituality without feeding digestion (commands, a lower maximum after a Sequence change). Returns the stored value. */
    public static float setSpiritualityQuietly(Player player, float value) {
        if (Beyonder.isCastingUnbound(player)) {
            float multiplier = Beyonder.unboundCostMultiplier(player);
            if (multiplier <= 0f) return storedSpirituality(player);         // nothing changes during a free stolen cast
            float stored = storedSpirituality(player);
            return storeSpirituality(player, stored + (value - stored / multiplier) * multiplier);
        }
        return storeSpirituality(player, value);
    }

    /** Clamps to 0..max and saves it. Returns what was saved. */
    private static float storeSpirituality(Player player, float value) {
        float clamped = Math.min(Beyonder.maxSpirituality(player), Math.max(0, value));
        getModData(player).putFloat("spirituality", clamped);
        return clamped;
    }

    // =========================
    // Digestion of the current Sequence: 0..100 percent (Digestion, DigestionRates)
    // =========================
    public static float getDigestion(Player player) {
        return getModData(player).getFloatOr("digestion", 0f);
    }

    public static void setDigestion(Player player, float percent) {
        getModData(player).putFloat("digestion", Math.min(100f, Math.max(0f, percent)));
    }

    // =========================
    // Pathway ("none" until one is chosen)
    // =========================
    public static String getPathway(Player player) {
        CompoundTag tag = getModData(player);

        if (!tag.contains("pathway")) {
            tag.putString("pathway", "none");
        }

        return tag.getStringOr("pathway", "");
    }


    public static void setPathway(Player player, String pathwayName) {
        getModData(player).putString("pathway", pathwayName);
    }

    // =========================
    // Copy data on death
    // =========================
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;

        CompoundTag oldData = event.getOriginal().getPersistentData();
        event.getEntity().getPersistentData().put(MOD_TAG, oldData.getCompoundOrEmpty(MOD_TAG));
    }
}
