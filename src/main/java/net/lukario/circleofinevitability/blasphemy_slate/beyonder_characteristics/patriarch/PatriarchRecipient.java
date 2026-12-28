package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.*;

/** Key 4, Recipient (Sequence 6): to be seen, and to be given things. */
final class PatriarchRecipient {

    static final int RUSH_TICKS = 300, CRASH_TICKS = 100, ACCLAIM_TICKS = 240, RECEIVE_TICKS = 160, BLESSED_TICKS = 400;
    private static final Identifier SPEED = Identifier.fromNamespaceAndPath("circle_of_inevitability", "patriarch_rush_speed"),
            HASTE = Identifier.fromNamespaceAndPath("circle_of_inevitability", "patriarch_rush_haste");

    static final Map<UUID, Long> RUSH = new HashMap<>(), ACCLAIM = new HashMap<>(), RECEIVE = new HashMap<>(), BLESSED = new HashMap<>();
    /** How many count for Acclaim, ten at most. */
    static final Map<UUID, Integer> CROWD = new HashMap<>();
    /** What is being received is not received again. */
    private static boolean receiving;

    static {
        Fear.addImmunity(PatriarchRecipient::blessed);
    }

    private PatriarchRecipient() {}

    static void init() {}

    private static boolean active(Map<UUID, Long> map, LivingEntity one) {
        Long until = map.get(one.getUUID());
        return until != null && until > one.level().getGameTime();
    }

    static boolean rushing(LivingEntity one) { return active(RUSH, one); }

    static boolean blessed(LivingEntity one) { return active(BLESSED, one); }

    static boolean acclaimed(LivingEntity one) { return active(ACCLAIM, one); }

    static AbilityWheel.Result adrenalineRush(ServerPlayer player, ServerLevel sl) {
        long now = sl.getGameTime();
        Long until = RUSH.get(player.getUUID());
        boolean crashing = until != null && now >= until && now < until + CRASH_TICKS;
        if (rushing(player)) return Patriarch.refuse(player, "The rush is still on you.");
        if (crashing && !player.getAbilities().instabuild && !Spells.payBlood(player, 6f, 1f)) return Patriarch.refuse(player, "Your heart would not stand it.");
        RUSH.put(player.getUUID(), now + RUSH_TICKS);
        player.removeEffect(MobEffects.SLOWNESS);
        player.removeEffect(MobEffects.WEAKNESS);
        PatriarchFx.on(sl, "rush", player, 0.5, 40);
        Spells.sound(sl, player.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("heartbeat"), 1f, 1.8f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result neverEnough(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 24);
        if (target == null) return Patriarch.refuse(player, "Nobody is there to leave unsatisfied.");
        LivingEntity busyWith = target instanceof Mob mob && mob.getTarget() != null ? mob.getTarget() : player;
        if (Craving.add(player, target, Desire.FULFILMENT, 60, Patriarch.RECIPIENT) <= 0) return Patriarch.refuse(player, "It is content as it is.");
        Desire.Fulfilment.begin(target, busyWith);
        PatriarchFx.on(sl, "never_enough", target, 1.1, 30);
        Spells.sound(sl, target.position(), SoundEvents.BOTTLE_FILL, 1f, 0.6f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result wellDone(ServerPlayer player, ServerLevel sl) {
        LivingEntity toHeal = Spells.aimAlly(player, sl, 24);
        if (toHeal != null) PatriarchActor.healedSomebody(player, Math.min(12f, toHeal.getMaxHealth() - toHeal.getHealth()));
        LivingEntity friend = Spells.aimAlly(player, sl, 24);
        if (friend == null) friend = player;
        BLESSED.put(friend.getUUID(), sl.getGameTime() + BLESSED_TICKS);
        Craving.clear(friend);
        Fear.end(friend);
        Healing.apply(player, friend, 12f);
        Spells.giveSpirituality(friend, Spells.maxSpiritualityOf(friend) * 0.2f);
        PatriarchFx.on(sl, "laurel", friend, 1.05, 60);
        Spells.sound(sl, friend.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("applause"), 0.7f, 1.2f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result acclaim(ServerPlayer player, ServerLevel sl) {
        ACCLAIM.put(player.getUUID(), sl.getGameTime() + ACCLAIM_TICKS);
        count(player, sl);
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(20), one -> one != player && one.isAlive())) {
            Spells.face(one, player.getEyePosition());
            if (one instanceof Mob mob && Spells.isEnemy(player, mob)) Taunt.apply(mob, player, ACCLAIM_TICKS);
        }
        PatriarchFx.on(sl, "clapping_hands", player, 1.3, 40);
        Spells.sound(sl, player.position(), SoundEvents.FIREWORK_ROCKET_TWINKLE, 1f, 1f);
        return AbilityWheel.Result.DONE;
    }

    /** Whoever wants you, or your applause, counts twice. */
    private static void count(ServerPlayer player, ServerLevel sl) {
        int crowd = 0;
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(20), one -> one != player && one.isAlive()))
            crowd += Craving.of(one, Desire.APPLAUSE) > 0 || Craving.of(one, Desire.INFATUATION) > 0 ? 2 : 1;
        CROWD.put(player.getUUID(), Math.min(10, crowd));
    }

    static AbilityWheel.Result receive(ServerPlayer player, ServerLevel sl) {
        RECEIVE.put(player.getUUID(), sl.getGameTime() + RECEIVE_TICKS);
        PatriarchFx.on(sl, "open_hands", player, 0.7, RECEIVE_TICKS);
        Spells.sound(sl, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.7f);
        return AbilityWheel.Result.DONE;
    }

    /** Somebody was healed or blessed: whoever holds out their hands nearby gets it too. */
    static void healed(LivingEntity one, float amount) {
        share(one, hands -> Healing.apply(hands, amount));
    }

    static void gifted(LivingEntity one, MobEffectInstance effect) {
        if (effect.getEffect().value().isBeneficial()) share(one, hands -> hands.addEffect(new MobEffectInstance(effect)));
    }

    private static void share(LivingEntity one, java.util.function.Consumer<ServerPlayer> gift) {
        if (receiving || RECEIVE.isEmpty() || !(one.level() instanceof ServerLevel sl)) return;
        receiving = true;
        try {
            for (ServerPlayer hands : sl.players())
                if (hands != one && active(RECEIVE, hands) && hands.distanceToSqr(one) <= 24 * 24) gift.accept(hands);
        } finally {
            receiving = false;
        }
    }

    /** Every tick for a Recipient. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        boolean rush = rushing(player);
        keep(player, Attributes.MOVEMENT_SPEED, SPEED, rush);
        keep(player, Attributes.ATTACK_SPEED, HASTE, rush);
        if (rush) player.removeEffect(MobEffects.SLOWNESS);
        Long until = RUSH.get(player.getUUID());
        if (until != null && sl.getGameTime() == until) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, CRASH_TICKS, 1));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, CRASH_TICKS, 0));
        }
        if (player.tickCount % 20 == 0 && acclaimed(player)) count(player, sl);
    }

    private static void keep(Player player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, Identifier id, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        if (on) instance.addOrUpdateTransientModifier(new AttributeModifier(id, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else instance.removeModifier(id);
    }

    static void clear(LivingEntity one) {
        RUSH.remove(one.getUUID());
        ACCLAIM.remove(one.getUUID());
        RECEIVE.remove(one.getUUID());
        BLESSED.remove(one.getUUID());
        CROWD.remove(one.getUUID());
    }

    static void stops() {
        RUSH.clear();
        ACCLAIM.clear();
        RECEIVE.clear();
        BLESSED.clear();
        CROWD.clear();
    }
}
