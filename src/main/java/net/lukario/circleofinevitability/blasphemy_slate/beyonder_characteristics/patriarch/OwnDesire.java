package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequencePassives;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/**
 * Your own desire. The wiki says every Sequence comes with a desire too big for the one who has it: here that is Satisfaction, 0 to
 * 100, full to empty in 20 minutes. 60 or more: every Craving you cause is 20% stronger. Under 20: the pull of this Sequence's desire is
 * on you, weaker the further the Sequence is digested, and gone when it is fully digested. A new Sequence's desire is one line in
 * label() and its pull and its food where the others are. Also the passives of Sequences 9 and 8.
 */
public final class OwnDesire {

    private static final String SATISFACTION = "patriarch_satisfaction", OVERFLOW = "patriarch_overflow";
    private static final float DRAIN_PER_SECOND = 100f / 1200;
    static final float SATISFIED = 60, RESTLESS = 20;

    private OwnDesire() {}

    /** What this Sequence desires, or null: nothing built for it. */
    static String label(int sequence) {
        return sequence == Patriarch.SCROOGE ? "Greed" : sequence == Patriarch.HEDONIST ? "Pleasure"
                : sequence == Patriarch.ACTOR ? "Applause" : sequence == Patriarch.RECIPIENT ? "Recognition"
                : sequence == Patriarch.FALLEN_TREE ? "Possession" : sequence == Patriarch.SUPPLICANT ? "Survival and knowledge"
                : sequence == Patriarch.LEVIATHAN ? "Domination" : null;
    }

    private static boolean active(Player player) {
        return Config.patriarchOwnDesire && Patriarch.isPatriarch(player, Patriarch.SCROOGE) && label(SoulCore.getSequence(player)) != null
                && SoulCore.getDigestion(player) < 100;
    }

    public static float satisfaction(Player player) {
        return player.getPersistentData().getFloatOr(SATISFACTION, 100f);
    }

    static void set(Player player, float value) {
        player.getPersistentData().putFloat(SATISFACTION, Math.max(0, Math.min(100, value)));
    }

    /** Something that satisfies the desire of 'sequence' happened. */
    static void feed(Player player, int sequence, float amount) {
        if (SoulCore.getSequence(player) == sequence) set(player, satisfaction(player) + amount);
    }

    /** 1.2 while Satisfied, for every Craving this one causes. */
    static float strength(LivingEntity caster) {
        if (!(caster instanceof Player player)) return 1f;
        if (Config.patriarchOwnDesire && alwaysSatisfied(player)) return 1.2f;
        return active(player) && satisfaction(player) >= SATISFIED ? 1.2f : 1f;
    }

    /** Sequences 3, 2 and 0 have no desire of their own: it stays at 100. */
    private static boolean alwaysSatisfied(Player player) {
        int sequence = SoulCore.getSequence(player);
        return Patriarch.isPatriarch(player, Patriarch.PRIEST) && sequence != Patriarch.LEVIATHAN;
    }

    /** How hard the pull is now: 0 when it is not on them, else 1 less what has been digested. */
    static float restless(Player player) {
        if (!active(player) || satisfaction(player) >= RESTLESS) return 0;
        return Math.max(0, 1 - SoulCore.getDigestion(player) / 100f);
    }

    /** Once a second for each Patriarch. */
    static void second(ServerPlayer player, ServerLevel sl) {
        if (!active(player)) {
            HudCounter.hide(player, "patriarch_satisfaction");
            return;
        }
        set(player, satisfaction(player) - DRAIN_PER_SECOND);
        int sequence = SoulCore.getSequence(player);
        if (sequence == Patriarch.HEDONIST) {
            if (sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(6), one -> one != player
                    && (one instanceof Player || one instanceof net.minecraft.world.entity.npc.villager.Villager)).size() > 0)
                set(player, satisfaction(player) + 0.3f);
            if (player.tickCount % 100 < 20 && jukebox(player, sl)) set(player, satisfaction(player) + 3);
        }
        // Restless for applause: you cannot stay hidden
        if (sequence == Patriarch.ACTOR && restless(player) > 0 && (player.tickCount / 20) % 10 == 0 && (player.isInvisible() || player.isShiftKeyDown())) {
            player.removeEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 40));
        }
        float value = satisfaction(player);
        HudCounter.show(player, "patriarch_satisfaction", "", label(sequence), Math.round(value), 100,
                value >= SATISFIED ? 0xE98BB0 : value < RESTLESS ? 0xC04040 : 0xD8D0C8);
    }

    /** Recognition: restless, 15% less while nobody watches; moved on, 10% more while three watch. */
    static float audience(Player player) {
        if (!Patriarch.isPatriarch(player, Patriarch.RECIPIENT)) return 1f;
        boolean restless = SoulCore.getSequence(player) == Patriarch.RECIPIENT && restless(player) > 0;
        boolean movedOn = Patriarch.sequenceOf(player) < Patriarch.RECIPIENT;
        if (!restless && !movedOn) return 1f;
        long watching = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16),
                one -> one != player && one.isAlive() && one.hasLineOfSight(player)).size();
        if (restless && watching == 0) return 1 - 0.15f * restless(player);
        return movedOn && watching >= 3 ? 1.1f : 1f;
    }

    private static boolean jukebox(ServerPlayer player, ServerLevel sl) {
        for (BlockPos at : BlockPos.betweenClosed(player.blockPosition().offset(-6, -2, -6), player.blockPosition().offset(6, 2, 6)))
            if (sl.getBlockEntity(at) instanceof JukeboxBlockEntity box && box.getSongPlayer().isPlaying()) return true;
        return false;
    }

    /** Every tick: the pulls, and what stays once you have moved on. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        float restless = restless(player);
        if (restless > 0 && SoulCore.getSequence(player) == Patriarch.HEDONIST) player.causeFoodExhaustion(0.005f * restless);
        // Greed has taught you: loose things come to you
        if (player.tickCount % 2 == 0 && Patriarch.isPatriarch(player, Patriarch.HEDONIST) && !player.isSpectator()) {
            for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6), one -> !one.hasPickUpDelay())) {
                item.setDeltaMovement(player.position().add(0, 0.5, 0).subtract(item.position()).normalize().scale(0.25));
                item.hurtMarked = true;
            }
        }
    }

    // =========================
    // Passives
    // =========================

    private static final Identifier HEART = id("patriarch_heart"), EATEN = id("patriarch_eaten"), SPEED = id("patriarch_speed"), MIGHT = id("patriarch_might");

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath("circle_of_inevitability", name);
    }

    static void passives() {
        SequencePassives.custom(Patriarch.PATHWAY, Patriarch.SCROOGE, "Nothing is wasted", player -> {
            keep(player, Attributes.MAX_HEALTH, HEART, 2, AttributeModifier.Operation.ADD_VALUE);
            float extra = player.getPersistentData().getFloatOr(OVERFLOW, 0f);
            if (extra > 0) keep(player, Attributes.MAX_HEALTH, EATEN, extra, AttributeModifier.Operation.ADD_VALUE);
        });
        SequencePassives.custom(Patriarch.PATHWAY, Patriarch.HEDONIST, "Wide awake", player -> {
            keep(player, Attributes.MOVEMENT_SPEED, SPEED, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            keep(player, Attributes.ATTACK_DAMAGE, MIGHT, 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        });
    }

    /** Refreshed every passive round; taken off by check() when the Pathway is left. */
    private static void keep(Player player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, Identifier id,
                             double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
    }

    /** What is eaten beyond full: up to 3 hearts until you sleep. */
    static void overflow(Player player, float points) {
        float now = Math.min(6, player.getPersistentData().getFloatOr(OVERFLOW, 0f) + points);
        player.getPersistentData().putFloat(OVERFLOW, now);
        keep(player, Attributes.MAX_HEALTH, EATEN, now, AttributeModifier.Operation.ADD_VALUE);
        player.heal(points);
    }

    static void slept(Player player) {
        player.getPersistentData().remove(OVERFLOW);
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.removeModifier(EATEN);
    }

    static void check(Player player) {
        boolean nine = Patriarch.isPatriarch(player, Patriarch.SCROOGE), eight = Patriarch.isPatriarch(player, Patriarch.HEDONIST);
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH), speed = player.getAttribute(Attributes.MOVEMENT_SPEED), might = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (!nine && health != null) {
            health.removeModifier(HEART);
            health.removeModifier(EATEN);
        }
        if (!eight) {
            if (speed != null) speed.removeModifier(SPEED);
            if (might != null) might.removeModifier(MIGHT);
        }
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }
}
