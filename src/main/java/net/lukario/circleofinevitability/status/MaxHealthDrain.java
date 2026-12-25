package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/**
 * MaxHealthDrain: max health taken away bit by bit, and given back the same way. For a curse that eats someone's
 * life while it lasts, armor that feeds on its wearer, a wound that will not close. Works on players and mobs:
 *
 *   Identifier id = InevitabilityArmor.id("my_curse");
 *   MaxHealthDrain.drain(player, id, 1);          // one more point of max health gone; returns how much is gone now
 *   MaxHealthDrain.recover(player, id, 1);        // one point back; returns how much is still gone
 *   MaxHealthDrain.drained(player, id)            // how much is gone (0 = none)
 *   MaxHealthDrain.clear(player, id);             // all of it back at once
 *   MaxHealthDrain.wouldEmpty(player, 1)          // true when taking one more point leaves less than half a heart
 *
 * Each id is its own drain (one attribute modifier), so several curses add up and each recovers on its own. Current
 * health is cut down to the new maximum at once. It is saved with the entity, so it survives logging out; a player
 * who dies comes back whole (the game does not carry modifiers over a respawn).
 *
 * One that not even death gives back (a price, until something you decide), and that never leaves less than a floor of
 * your own, whatever else lowers or raises their maximum meanwhile:
 *
 *   MaxHealthDrain.last(player, id, 2, 10);       // 2 more points gone, never below 10 left; returns how much it took
 *   MaxHealthDrain.lasting(player, id)            // how much is owed in all (what the floor held back too)
 *   MaxHealthDrain.clear(player, id);             // the only way back
 *
 * Nothing here kills: when the maximum cannot fall any further, the game keeps it at its floor. What happens then
 * (the curse claims them, it simply stops) is the caller's, with wouldEmpty.
 */
public final class MaxHealthDrain {

    /** The smallest maximum a drain leaves: half a heart. */
    public static final double FLOOR = 1;

    private MaxHealthDrain() {}

    /** Takes 'amount' more max health away. Returns how much this drain has taken in all. */
    public static double drain(LivingEntity entity, Identifier id, double amount) {
        AttributeInstance max = entity.getAttribute(Attributes.MAX_HEALTH);
        if (max == null || amount <= 0) return drained(entity, id);
        double room = Math.max(0, entity.getMaxHealth() - FLOOR);
        double total = drained(entity, id) + Math.min(amount, room);
        set(entity, max, id, total);
        return total;
    }

    /** Gives 'amount' of it back. Returns how much is still gone. */
    public static double recover(LivingEntity entity, Identifier id, double amount) {
        AttributeInstance max = entity.getAttribute(Attributes.MAX_HEALTH);
        if (max == null) return 0;
        double total = Math.max(0, drained(entity, id) - Math.max(0, amount));
        set(entity, max, id, total);
        return total;
    }

    /** How much max health this drain has taken (0 = none). */
    public static double drained(LivingEntity entity, Identifier id) {
        AttributeInstance max = entity.getAttribute(Attributes.MAX_HEALTH);
        AttributeModifier modifier = max == null ? null : max.getModifier(id);
        return modifier == null ? 0 : -modifier.amount();
    }

    public static void clear(LivingEntity entity, Identifier id) {
        owe(entity, id, 0, 0);
        AttributeInstance max = entity.getAttribute(Attributes.MAX_HEALTH);
        if (max != null) max.removeModifier(id);
    }

    /** True when taking 'amount' more would leave a maximum below the floor. */
    public static boolean wouldEmpty(LivingEntity entity, double amount) {
        return entity.getMaxHealth() - amount < FLOOR - 1e-6;
    }

    // =========================
    // Lasting: kept through death, with a floor of its own
    // =========================

    private static final String LASTING = "circle_of_inevitability_lasting_health_drain", AMOUNT = "amount", LEAVES = "leaves";

    /**
     * Takes 'amount' more max health for good: only clear(player, id) gives it back, not logging out, not dying. It never
     * leaves them less than 'leaves', now or later (when something else lowers their maximum, this gives way). Do not mix
     * it with drain and recover under the same id. Returns how much it took now (0: at the floor already).
     */
    public static double last(ServerPlayer player, Identifier id, double amount, double leaves) {
        double room = Math.max(0, player.getMaxHealth() - leaves), took = Math.min(amount, room);
        if (took <= 1e-6) return 0;
        owe(player, id, lasting(player, id) + took, leaves);
        settle(player, id);
        return took;
    }

    /** How much this lasting drain takes in all, what its floor holds back now included (0 = none). */
    public static double lasting(LivingEntity entity, Identifier id) {
        return entity.getPersistentData().getCompoundOrEmpty(LASTING).getCompoundOrEmpty(id.toString()).getDoubleOr(AMOUNT, 0);
    }

    /** Puts every lasting drain on as it should be now. Runs once a second by itself; for tests. */
    public static void settle(ServerPlayer player) {
        for (String id : Set.copyOf(player.getPersistentData().getCompoundOrEmpty(LASTING).keySet())) settle(player, Identifier.parse(id));
    }

    private static void settle(ServerPlayer player, Identifier id) {
        AttributeInstance max = player.getAttribute(Attributes.MAX_HEALTH);
        double owed = lasting(player, id);
        if (max == null || owed <= 0) return;
        double leaves = player.getPersistentData().getCompoundOrEmpty(LASTING).getCompoundOrEmpty(id.toString()).getDoubleOr(LEAVES, FLOOR);
        if (Math.abs(drained(player, id) - owed) < 1e-6 && player.getMaxHealth() >= leaves - 1e-3) return;
        // what a point of this costs them (more than one if something multiplies their maximum), measured with the drain off
        max.removeModifier(id);
        double whole = player.getMaxHealth();
        double probe = Math.min(1, owed);
        max.addOrReplacePermanentModifier(new AttributeModifier(id, -probe, AttributeModifier.Operation.ADD_VALUE));
        double each = Math.max(1e-3, (whole - player.getMaxHealth()) / probe);
        set(player, max, id, Math.min(owed, Math.max(0, whole - leaves) / each));
    }

    private static void owe(LivingEntity entity, Identifier id, double amount, double leaves) {
        CompoundTag all = entity.getPersistentData().getCompoundOrEmpty(LASTING);
        if (amount > 0) {
            CompoundTag one = new CompoundTag();
            one.putDouble(AMOUNT, amount);
            one.putDouble(LEAVES, leaves);
            all.put(id.toString(), one);
        } else if (all.contains(id.toString())) all.remove(id.toString());
        else return;
        if (all.isEmpty()) entity.getPersistentData().remove(LASTING);
        else entity.getPersistentData().put(LASTING, all);
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        private Events() {}

        @SubscribeEvent
        public static void onLastingDrainTick(LivingEvent.LivingTickEvent event) {
            if (event.getEntity().tickCount % 20 == 0 && event.getEntity() instanceof ServerPlayer player
                    && player.getPersistentData().contains(LASTING)) settle(player);
        }

        /** It goes with them into the new body. */
        @SubscribeEvent
        public static void onLastingDrainClone(PlayerEvent.Clone event) {
            CompoundTag before = event.getOriginal().getPersistentData();
            if (!before.contains(LASTING) || !(event.getEntity() instanceof ServerPlayer player)) return;
            player.getPersistentData().put(LASTING, before.getCompoundOrEmpty(LASTING).copy());
            settle(player);
        }
    }

    private static void set(LivingEntity entity, AttributeInstance max, Identifier id, double total) {
        if (total <= 1e-6) max.removeModifier(id);
        else max.addOrReplacePermanentModifier(new AttributeModifier(id, -total, AttributeModifier.Operation.ADD_VALUE));
        if (entity.getHealth() > entity.getMaxHealth()) entity.setHealth(entity.getMaxHealth());
    }
}
