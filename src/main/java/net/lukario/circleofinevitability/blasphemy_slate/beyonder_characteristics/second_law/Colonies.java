package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;

/**
 * The pathogens living in a Second Law Beyonder: what the Pathway spends to spread, to split and not to die. More of them come
 * with every new case and every death of the sick, they grow back by themselves (faster at every Sequence), and fire kills them.
 *
 *   Colonies.of(owner)   Colonies.cap(owner)   Colonies.add(owner, 2)   Colonies.has(owner, 5)
 *   if (!Colonies.spend(owner, 3)) return SecondLaw.refuse(player, Colonies.tooFew(3));
 *
 * A Beyonder mob starts with as many as it can carry. Those that make up another body of the owner (Divide) are locked in it:
 * until it is gone the owner has room for so many fewer (room). An Avatar has none of its own: what its victims
 * feed goes to its owner, and what it casts is free.
 */
public final class Colonies {

    /** The most one can carry, by Sequence 0 to 9. */
    private static final int[] CAPS = {100, 100, 80, 70, 60, 40, 30, 20, 15, 10};
    static final int PER_CASE = 1, PER_DEATH = 2, PER_ROTTEN_MEAL = 3;
    /** Health it takes to lose to grow one. */
    static final float HEALTH_PER_COLONY = 2f;
    /** One grows back by itself every so many seconds, by Sequence 0 to 9. */
    private static final int[] GROWS_EVERY = {1, 2, 3, 4, 5, 8, 10, 12, 15, 20};

    private static final String TAG = "coi_second_law_colonies", HUD = "second_law_colonies";
    private static final int RGB = 0xB7C23A;
    /** Seconds since the last one grew back, and hearts lost that did not make a whole Colony yet. */
    private static final Map<UUID, Integer> GROWING = PlayerMap.untilLogout();
    private static final Map<UUID, Float> BLED = PlayerMap.untilLogout();
    private static final Map<UUID, Integer> SHOWN = PlayerMap.untilLogout();

    private Colonies() {}

    public static int cap(LivingEntity owner) {
        return CAPS[Math.clamp(SecondLaw.sequenceOf(owner), 0, 9)];
    }

    /** Seconds until one more grows back by itself. */
    public static int growsEvery(int sequence) {
        return GROWS_EVERY[Math.clamp(sequence, 0, 9)];
    }

    /** The most it can carry now: the cap, less what is locked in its other bodies. */
    public static int room(LivingEntity owner) {
        return Math.max(0, cap(owner) - SecondLawBodies.locked(owner));
    }

    public static int of(LivingEntity one) {
        LivingEntity owner = SecondLawBodies.mindOf(one);
        CompoundTag root = Strain.root(owner);
        return Math.min(room(owner), root.getIntOr(TAG, owner instanceof Player ? 0 : cap(owner)));
    }

    private static void set(LivingEntity one, int count) {
        LivingEntity owner = SecondLawBodies.mindOf(one);
        CompoundTag root = Strain.root(owner);
        root.putInt(TAG, Math.clamp(count, 0, room(owner)));
        Strain.store(owner, root);
        show(owner);
    }

    public static void add(LivingEntity owner, int count) {
        set(owner, of(owner) + count);
    }

    public static boolean has(LivingEntity owner, int count) {
        return isFree(owner) || of(owner) >= count;
    }

    /** False, and nothing is taken, if there are too few. Free in creative, and for an Avatar. */
    public static boolean spend(LivingEntity owner, int count) {
        if (!has(owner, count)) return false;
        if (!isFree(owner)) add(owner, -count);
        return true;
    }

    private static boolean isFree(LivingEntity owner) {
        return SecondLawBodies.isAvatar(owner) || owner instanceof Player player && player.getAbilities().instabuild;
    }

    public static void spendAll(LivingEntity owner) {
        set(owner, 0);
    }

    public static String tooFew(int needed) {
        return "That takes " + needed + (needed == 1 ? " Colony." : " Colonies.") + " Make someone ill first.";
    }

    // =========================
    // Living and dying (SecondLaw calls these)
    // =========================

    /** Once a second. */
    static void second(ServerPlayer player) {
        if (of(player) >= room(player)) GROWING.remove(player.getUUID());
        else if (GROWING.merge(player.getUUID(), 1, Integer::sum) >= growsEvery(SecondLaw.sequenceOf(player))) {
            GROWING.remove(player.getUUID());
            add(player, 1);
        }
        show(player);
    }

    /** Hearts lost feed them; fire kills them. Only in the owner's own body. */
    static void bled(LivingEntity owner, float health, boolean fire) {
        if (health <= 0f || SecondLawBodies.isAvatar(owner)) return;        // or a dying Avatar would pay for the next one
        if (fire) {
            add(owner, -Math.max(1, Math.round(health)));
            return;
        }
        float bled = BLED.merge(owner.getUUID(), health, Float::sum);
        int grown = (int) (bled / HEALTH_PER_COLONY);
        if (grown == 0) return;
        BLED.put(owner.getUUID(), bled - grown * HEALTH_PER_COLONY);
        add(owner, grown);
    }

    private static void show(LivingEntity owner) {
        if (!(owner instanceof ServerPlayer player)) return;
        int count = of(owner), key = count * 1000 + room(owner);
        if (SHOWN.getOrDefault(player.getUUID(), -1) == key) return;
        SHOWN.put(player.getUUID(), key);
        HudCounter.show(player, HUD, "second_law/colonies", "Colonies", count, room(owner), RGB);
    }

    /** No longer on this Pathway: the counter goes. */
    static void hide(ServerPlayer player) {
        if (SHOWN.remove(player.getUUID()) != null) HudCounter.hide(player, HUD);
    }
}
