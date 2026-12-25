package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Chaos Primogenitor, All Things Have Spirit: weapons and armour with a will of their own. An enemy's weapon leaves the hand and fights
 * its owner, armour closes around whoever wears it, a friend's weapon strikes by itself.
 *
 * A weapon that is out of the hand is written down on its owner (saved with them) and nowhere else: it can be neither lost nor doubled.
 * It is back in the hand when its time is up, before its owner dies (so it falls with their other things), before they log out, when
 * the server stops, and when they are loaded again after a crash or an unloaded chunk.
 * (Not in ChaosPrimogenitor.PARTS: PrimogenitorReality hands its events on.)
 */
final class PrimogenitorArms implements PrimogenitorPart {

    // =========================
    // Numbers
    // =========================

    static final int OUT_TICKS = 240, CLOSES_TICKS = 120, LEARNT_TICKS = 1200;
    /** A weapon with a will strikes so often, for its own damage, and whatever was in the hand does at least so much. */
    static final int STRIKES_EVERY = 20;
    static final float LEAST = 4;
    /** Closing armour, for each piece, a second. */
    static final float CLOSES = 3;
    static final double LEARNT_REACH = 6;

    /** On its owner: the weapon that is not in their hand. */
    private static final String OUT = "chaos_primogenitor_weapon_out";
    private static final String ITEM = "Item", HAND = "OffHand", SLOT = "Slot";
    private static final String LEARNT_CLOCK = "chaos_primogenitor_weapon";

    // =========================
    // An enemy's weapon
    // =========================

    private record Out(LivingEntity owner, LivingEntity caster, ServerLevel sl, float damage, long began, long until) {}

    private static final Map<UUID, Out> OUTS = new HashMap<>();

    /** Has it something in its hand that could leave it? */
    static boolean isArmed(LivingEntity one) { return !isOut(one) && (!one.getMainHandItem().isEmpty() || !one.getOffhandItem().isEmpty()); }

    static boolean isOut(LivingEntity one) { return one.getPersistentData().contains(OUT); }

    /** What it holds leaves its hand and fights it. False: it holds nothing. */
    static boolean armsItself(LivingEntity caster, LivingEntity owner, ServerLevel sl) {
        if (!isArmed(owner) || !owner.isAlive()) return false;
        float damage = damageOf(owner);                                             // with the weapon still in the hand
        InteractionHand hand = owner.getMainHandItem().isEmpty() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        CompoundTag tag = new CompoundTag();
        ItemStack.CODEC.encodeStart(owner.registryAccess().createSerializationContext(NbtOps.INSTANCE), owner.getItemInHand(hand)).result().ifPresent(item -> tag.put(ITEM, item));
        if (!tag.contains(ITEM)) return false;                                      // it cannot be written down: it stays where it is
        tag.putBoolean(HAND, hand == InteractionHand.OFF_HAND);
        if (owner instanceof Player player) tag.putInt(SLOT, player.getInventory().getSelectedSlot());
        int ticks = Spells.holdLength(owner, OUT_TICKS);
        PrimogenitorFxHighest.armsItself(caster, owner, sl, ticks);                 // the look takes the weapon from the hand: first
        owner.getPersistentData().put(OUT, tag);
        owner.stopUsingItem();
        owner.setItemInHand(hand, ItemStack.EMPTY);
        OUTS.put(owner.getUUID(), new Out(owner, caster, sl, damage, sl.getGameTime(), sl.getGameTime() + ticks));
        Spells.tell(owner, Component.literal("Your weapon has a will of its own now."));
        return true;
    }

    private static float damageOf(LivingEntity one) {
        return one.getAttribute(Attributes.ATTACK_DAMAGE) == null ? LEAST : Math.max(LEAST, (float) one.getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    /** It is in the hand again: in the hand it left, else among their things, else at their feet. */
    static void comesBack(LivingEntity owner) {
        OUTS.remove(owner.getUUID());
        CompoundTag tag = owner.getPersistentData().getCompoundOrEmpty(OUT);
        owner.getPersistentData().remove(OUT);
        if (tag.isEmpty()) return;
        ItemStack stack = tag.read(ITEM, ItemStack.CODEC, owner.registryAccess().createSerializationContext(NbtOps.INSTANCE)).orElse(ItemStack.EMPTY);
        if (stack.isEmpty()) return;
        InteractionHand hand = tag.getBooleanOr(HAND, false) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        int slot = tag.getIntOr(SLOT, -1);
        if (owner instanceof Player player) {
            if (hand == InteractionHand.OFF_HAND && player.getOffhandItem().isEmpty()) player.setItemInHand(hand, stack);
            else if (hand == InteractionHand.MAIN_HAND && slot >= 0 && player.getInventory().getItem(slot).isEmpty()) player.getInventory().setItem(slot, stack);
            else if (!player.getInventory().add(stack)) falls(owner, stack);
            player.inventoryMenu.broadcastChanges();
        } else if (owner.getItemInHand(hand).isEmpty()) owner.setItemInHand(hand, stack);
        else falls(owner, stack);
    }

    private static void falls(LivingEntity owner, ItemStack stack) {
        if (!(owner.level() instanceof ServerLevel sl) || stack.isEmpty()) return;
        ItemEntity item = new ItemEntity(sl, owner.getX(), owner.getY() + 0.5, owner.getZ(), stack);
        item.setDefaultPickUpDelay();
        if (owner instanceof ServerPlayer) item.setTarget(owner.getUUID());         // only they may have it
        sl.addFreshEntity(item);
    }

    private static void fight(Out out) {
        LivingEntity owner = out.owner;
        if (owner.isRemoved() && !(owner instanceof Player)) {                      // its chunk is asleep: what is written on it waits there
            OUTS.remove(owner.getUUID(), out);
            return;
        }
        long now = out.sl.getGameTime();
        if (!owner.isAlive() || owner.level() != out.sl || now >= out.until) {
            comesBack(owner);
            return;
        }
        if (now > out.began && (now - out.began) % STRIKES_EVERY == 0 && Spells.casterStillHere(out.caster, out.sl)) ChaosPrimogenitor.strike(out.caster, owner, out.damage);
    }

    /** Loaded again, and nobody knows of the weapon any more. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        private Events() {}

        @SubscribeEvent
        public static void onPrimogenitorArmsJoin(EntityJoinLevelEvent event) {
            if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity one) || one instanceof Player || !isOut(one)) return;
            Out out = OUTS.get(one.getUUID());
            if (out == null || out.owner != one) comesBack(one);
        }
    }

    // =========================
    // An enemy's armour
    // =========================

    static int pieces(LivingEntity one) {
        int pieces = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) if (slot.isArmor() && !one.getItemBySlot(slot).isEmpty()) pieces++;
        return pieces;
    }

    /** What it wears closes around it: the more of it, the worse. False: it wears nothing. */
    static boolean armourCloses(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (pieces(target) == 0) return false;
        PrimogenitorFxHighest.armourCloses(target, sl, CLOSES_TICKS);
        Later.repeat(sl, 20, CLOSES_TICKS, tick -> {
            int pieces = pieces(target);                                            // taking it off helps
            if (pieces == 0 || !target.isAlive() || target.level() != sl || !Spells.casterStillHere(caster, sl)) return false;
            ChaosPrimogenitor.strike(caster, target, CLOSES * pieces * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.SUPREME));
            return true;
        });
        return true;
    }

    // =========================
    // A friend's weapon
    // =========================

    private record Learnt(LivingEntity one, ServerLevel sl, long began, long until) {}

    private static final Map<UUID, Learnt> LEARNT = new HashMap<>();

    static boolean hasLearnt(LivingEntity one) { return LEARNT.containsKey(one.getUUID()); }

    /** For a minute what they hold strikes by itself, once a second, at whatever hostile is near. False: they hold nothing. */
    static boolean weaponLearns(LivingEntity one, ServerLevel sl) {
        if (one.getMainHandItem().isEmpty()) return false;
        LEARNT.put(one.getUUID(), new Learnt(one, sl, sl.getGameTime(), sl.getGameTime() + LEARNT_TICKS));
        PrimogenitorFxHighest.weaponLearns(one, sl, LEARNT_TICKS);
        if (one instanceof Player player) HudTimer.show(player, LEARNT_CLOCK, "Living Weapon", LEARNT_TICKS, 0xF1E6CF);
        return true;
    }

    private static void strikeByItself(Learnt learnt) {
        LivingEntity one = learnt.one;
        long now = learnt.sl.getGameTime();
        if (!one.isAlive() || one.isRemoved() || one.level() != learnt.sl || now >= learnt.until) {
            forgets(one);
            return;
        }
        if (now == learnt.began || (now - learnt.began) % STRIKES_EVERY != 0 || one.getMainHandItem().isEmpty()) return;     // put away it waits
        List<LivingEntity> near = one instanceof Player player ? Spells.foesAround(player, learnt.sl, one.position(), LEARNT_REACH)
                : Spells.enemiesAround(one, learnt.sl, one.position(), LEARNT_REACH);
        near.removeIf(foe -> !Spells.isEnemy(one, foe) || !Spells.canBeChosen(one, foe));
        LivingEntity foe = Spells.nearest(near, one);
        if (foe == null) return;
        PrimogenitorFxHighest.weaponStrikes(one, foe, learnt.sl);
        ChaosPrimogenitor.strike(one, foe, damageOf(one));
    }

    private static void forgets(LivingEntity one) {
        if (LEARNT.remove(one.getUUID()) != null && one instanceof Player player) HudTimer.hide(player, LEARNT_CLOCK);
    }

    // =========================
    // Events
    // =========================

    @Override public void serverTick(long time) {
        if (!OUTS.isEmpty()) List.copyOf(OUTS.values()).forEach(PrimogenitorArms::fight);
        if (!LEARNT.isEmpty()) List.copyOf(LEARNT.values()).forEach(PrimogenitorArms::strikeByItself);
    }

    /** Before its things fall: the weapon falls with them. */
    @Override public void died(LivingDeathEvent event) {
        if (isOut(event.getEntity())) comesBack(event.getEntity());
        forgets(event.getEntity());
    }

    /** Joined, too: after a crash the weapon is still written down. */
    @Override public void clearState(Player player) {
        if (isOut(player)) comesBack(player);
        forgets(player);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
        for (Out out : List.copyOf(OUTS.values())) if (out.caster.getUUID().equals(player.getUUID())) comesBack(out.owner);
    }

    @Override public void stops() {
        for (Out out : List.copyOf(OUTS.values())) if (!out.owner.isRemoved()) comesBack(out.owner);
        OUTS.clear();
        LEARNT.clear();
    }
}
