package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Rot: what a creature has lost for good, from 0 to 100. Time never lowers it: only purity, a new life, or (for a
 * player) three quiet minutes do. For decay, age, entropy, a curse that wears someone down over a whole fight.
 *
 *   Rot.add(target, caster, 10)          // 10 Rot, less for the strong and for bosses; returns what it really gained
 *   Rot.addExactly(target, caster, 10)   // the same with nothing taken off
 *   Rot.of(entity)     Rot.stage(entity)     Rot.atLeast(entity, Rot.Stage.FAILING)
 *   Rot.lower(target, 5)                 // takes it away quietly (a price paid back, a rule of your own)
 *   Rot.purify(target, purifier)         // what a purifying ability calls: PURIFIED less, if nothing forbids it
 *   Rot.clear(target)                    // a new life: all of it gone
 *
 * What the stages do (each keeps what the ones before it did):
 *   25  SPOILED     heals 25% less, and good effects put on it run out sooner
 *   50  DECLINING   20% less damage, 10% slower, its armour and what it holds wear out
 *   75  FAILING     one in four of its blows and abilities fails (status/Falter), heals 75% less
 *   100 ENDED       cannot heal and loses 3% of its max health a second until it dies (bosses and players 1%). An
 *                   ordinary creature dies at once if whoever ended it is of Sequence INSTANT_END or stronger.
 *
 * Who gains how much (add): GAP_PER_SEQUENCE less for each Sequence the target stands above the caster, down to
 * GAP_LEAST; bosses half; undead twice as much, spirits half (status/BodyKind). Rules of your own, once, in a static
 * block:
 *   Rot.addGainRule((target, source, amount) -> isEternal(target) ? 0 : amount);    // 'source' may be null
 *   Rot.addPurifyRule((target, purifier) -> true);                 // false: this one may not lower it
 *   Rot.addListener(new Rot.Listener() { ... });                   // its look: gained, stage changed, purified
 *
 * A player who has gained none for PLAYER_REST ticks loses 1 a second. An enchanted golden apple purifies. Death
 * clears it. Creative players and spectators do not rot. Saved with the entity.
 *
 * Rot that nothing takes away (a price, a debt): a part of it can be held under a name of your own. It is ordinary Rot in
 * every other way, but resting, purifying, lower, clear, an enchanted golden apple and even a player's death stop at what
 * is held (a new body begins with exactly that much). Only its own release lets it go:
 *   Rot.hold(player, "my_price", 5, 70)     // 5 more, all of it held; never takes their Rot past 70. Returns what was held
 *   Rot.held(player)   Rot.held(player, "my_price")         // all of it, and the part under one name
 *   Rot.release(player, "my_price")         // lets it go and takes as much Rot away. Returns how much that was
 * Whoever has none held is treated exactly as before. A mob's goes with its death.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Rot {

    public static final float FULL = 100f;

    /** Each Sequence the target stands above the caster takes this much off what it gains, down to GAP_LEAST. */
    public static float GAP_PER_SEQUENCE = 0.15f, GAP_LEAST = 0.25f;
    public static float BOSS_SHARE = 0.5f, UNDEAD_SHARE = 2f, SPIRIT_SHARE = 0.5f;
    /** What one purifying takes away. */
    public static float PURIFIED = 25f;
    /** A player who has gained none for this long (ticks) loses 1 a second. */
    public static int PLAYER_REST = 3600;
    public static float SPOILED_HEALING = 0.75f, FAILING_HEALING = 0.25f, SPOILED_EFFECTS = 0.67f;
    public static float DECLINING_DAMAGE = 0.8f, DECLINING_SPEED = -0.1f, FAILING_CHANCE = 0.25f;
    /** Share of its max health an ended one loses each second. */
    public static float ENDED_LOSS = 0.03f, ENDED_LOSS_GREAT = 0.01f;
    /** From this Sequence on whoever ends an ordinary creature ends it at once. */
    public static int INSTANT_END = 4;
    /** Every so many ticks what a declining one wears and holds loses this much durability. */
    private static final int WEAR_EVERY = 40, WEAR = 2;

    public enum Stage {
        NONE(0), SPOILED(25), DECLINING(50), FAILING(75), ENDED(100);

        public final float from;

        Stage(float from) {
            this.from = from;
        }

        static Stage at(float rot) {
            Stage stage = NONE;
            for (Stage one : values()) if (rot >= one.from) stage = one;
            return stage;
        }
    }

    /** What this one really gains. 'source' may be null. */
    @FunctionalInterface
    public interface GainRule {
        float gain(LivingEntity target, @Nullable LivingEntity source, float amount);
    }

    /** Whether this one may lower the Rot of that one. 'purifier' may be null (an item). */
    @FunctionalInterface
    public interface PurifyRule {
        boolean mayPurify(LivingEntity target, @Nullable LivingEntity purifier);
    }

    /** Its look and sound, and whoever wants to know. Every method is optional; 'source' may be null. */
    public interface Listener {
        default void gained(LivingEntity target, @Nullable LivingEntity source, float amount, float now) {}
        /** It passed into another stage, up or down. */
        default void stage(LivingEntity target, Stage before, Stage now) {}
        /** A purifying was tried on it; 'taken' is what it lost (0 if a rule forbade it or it had none). */
        default void purified(LivingEntity target, @Nullable LivingEntity purifier, float taken) {}
        /** Once a second while it has any. */
        default void rotting(LivingEntity target, float rot) {}
    }

    private static final String TAG = "circle_of_inevitability_rot", AMOUNT = "amount", GAINED = "gained", SOURCE = "source";
    /** What is held, by name: a tag of its own, so it outlives the Rot itself. */
    private static final String HELD = "circle_of_inevitability_rot_held";
    private static final String FALTER = "rot";
    private static final Identifier SPEED = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "rot_speed");

    private static final List<GainRule> GAIN_RULES = new ArrayList<>();
    private static final List<PurifyRule> PURIFY_RULES = new ArrayList<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();

    static {
        EffectDuration.addRule((entity, effect) -> effect.getEffect().value().isBeneficial() && atLeast(entity, Stage.SPOILED) ? SPOILED_EFFECTS : 1);
    }

    private Rot() {}

    // =========================
    // API
    // =========================

    public static float of(@Nullable Entity entity) {
        return entity == null || !entity.getPersistentData().contains(TAG) ? 0f : tag(entity).getFloatOr(AMOUNT, 0f);
    }

    public static Stage stage(@Nullable Entity entity) {
        return Stage.at(of(entity));
    }

    public static boolean atLeast(@Nullable Entity entity, Stage stage) {
        return of(entity) >= stage.from;
    }

    /** Who gave it its last Rot, if they are here (null otherwise). */
    public static @Nullable LivingEntity sourceOf(LivingEntity target) {
        UUID id = tag(target).read(SOURCE, UUIDUtil.CODEC).orElse(null);
        if (id == null || !(target.level() instanceof ServerLevel sl)) return null;
        return sl.getEntity(id) instanceof LivingEntity living ? living
                : sl.getServer().getPlayerList().getPlayer(id);
    }

    /** What 'amount' comes to for this target from this source: the strong rot slower, bosses half, and every rule. */
    public static float scaled(LivingEntity target, @Nullable LivingEntity source, float amount) {
        if (source != null) {
            int above = SequenceGap.sequenceOf(source) - SequenceGap.sequenceOf(target);
            if (above > 0) amount *= Math.max(GAP_LEAST, 1f - GAP_PER_SEQUENCE * above);
        }
        if (Spells.isBoss(target)) amount *= BOSS_SHARE;
        amount *= switch (BodyKind.of(target)) {
            case UNDEAD -> UNDEAD_SHARE;
            case SPIRIT -> SPIRIT_SHARE;
            default -> 1f;
        };
        for (GainRule rule : GAIN_RULES) amount = rule.gain(target, source, amount);
        return Math.max(0f, amount);
    }

    /** Adds Rot, less for the strong. Returns what it really gained. */
    public static float add(LivingEntity target, @Nullable LivingEntity source, float amount) {
        return addExactly(target, source, scaled(target, source, amount));
    }

    /** Adds exactly this much. Returns what it really gained (0 if it cannot rot or is at 100 already). */
    public static float addExactly(LivingEntity target, @Nullable LivingEntity source, float amount) {
        if (target.level().isClientSide() || amount <= 0f || !target.isAlive()) return 0f;
        if (target instanceof Player player && (player.getAbilities().instabuild || player.isSpectator())) return 0f;
        float before = of(target);
        CompoundTag tag = tag(target);
        tag.putLong(GAINED, target.level().getGameTime());
        if (source != null) tag.store(SOURCE, UUIDUtil.CODEC, source.getUUID());
        float now = Math.min(FULL, before + amount);
        set(target, tag, before, now);
        if (now > before) tell(listener -> listener.gained(target, source, now - before, now));
        if (now >= FULL && before < FULL) ended(target, source);
        return now - before;
    }

    /** Takes some away, whatever the rules say about purifying. Never below what is held (hold). */
    public static void lower(LivingEntity target, float amount) {
        float before = of(target);
        if (amount <= 0f || before <= 0f) return;
        float now = Math.max(held(target), before - amount);
        if (now < before) set(target, tag(target), before, now);
    }

    /** A purifying power touched it: PURIFIED less, unless a rule forbids it. Returns what it lost. Safe to call on anyone. */
    public static float purify(LivingEntity target, @Nullable LivingEntity purifier) {
        if (target.level().isClientSide()) return 0f;
        float before = of(target);
        boolean may = PURIFY_RULES.stream().allMatch(rule -> rule.mayPurify(target, purifier));
        if (may) lower(target, PURIFIED);
        float taken = before - of(target);
        tell(listener -> listener.purified(target, purifier, taken));
        return taken;
    }

    /** All of it gone: a new life. What is held stays (hold). */
    public static void clear(LivingEntity target) {
        lower(target, FULL);
    }

    /** As hold(target, key, amount, FULL). */
    public static float hold(LivingEntity target, String key, float amount) {
        return hold(target, key, amount, FULL);
    }

    /**
     * 'amount' more Rot, held under 'key': nothing but release(target, key) takes it away again, not even a player's death.
     * It never takes their Rot past 'most' nor holds more than that in all; whoever has more from elsewhere gains none, but
     * that much of what they have is held from now on. Exactly this much, whoever they are: no gain rule is asked.
     * Returns how much more is held (0 on a creative player, a spectator, the dead and the client).
     */
    public static float hold(LivingEntity target, String key, float amount, float most) {
        if (target.level().isClientSide() || !target.isAlive() || amount <= 0f) return 0f;
        if (target instanceof Player player && (player.getAbilities().instabuild || player.isSpectator())) return 0f;
        float cap = Math.clamp(most, 0f, FULL), more = Math.min(amount, cap - held(target));
        if (more <= 0f) return 0f;
        CompoundTag held = heldTag(target);
        held.putFloat(key, held.getFloatOr(key, 0f) + more);
        target.getPersistentData().put(HELD, held);
        float now = of(target);
        addExactly(target, null, Math.max(Math.min(more, cap - now), held(target) - now));
        return more;
    }

    /** How much of its Rot is held, by every name together. */
    public static float held(@Nullable Entity entity) {
        if (entity == null || !entity.getPersistentData().contains(HELD)) return 0f;
        CompoundTag held = heldTag(entity);
        float sum = 0f;
        for (String key : held.keySet()) sum += held.getFloatOr(key, 0f);
        return Math.min(FULL, sum);
    }

    /** How much is held under this name. */
    public static float held(@Nullable Entity entity, String key) {
        return entity == null || !entity.getPersistentData().contains(HELD) ? 0f : heldTag(entity).getFloatOr(key, 0f);
    }

    /** Lets go of what is held under this name, and takes that much Rot away. Returns how much was let go. */
    public static float release(LivingEntity target, String key) {
        float was = held(target, key);
        if (target.level().isClientSide() || was <= 0f) return 0f;
        CompoundTag held = heldTag(target);
        held.remove(key);
        if (held.isEmpty()) target.getPersistentData().remove(HELD);
        else target.getPersistentData().put(HELD, held);
        lower(target, was);
        return was;
    }

    public static void addGainRule(GainRule rule) {
        GAIN_RULES.add(rule);
    }

    public static void addPurifyRule(PurifyRule rule) {
        PURIFY_RULES.add(rule);
    }

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    // =========================
    // Internals
    // =========================

    private static CompoundTag tag(Entity entity) {
        return entity.getPersistentData().getCompoundOrEmpty(TAG);
    }

    private static CompoundTag heldTag(Entity entity) {
        return entity.getPersistentData().getCompoundOrEmpty(HELD);
    }

    /** Never less Rot than is held (a new body, a tag somebody else took off). */
    private static void keepHeld(LivingEntity entity) {
        float held = held(entity), now = of(entity);
        if (held > now) set(entity, tag(entity), now, held);
    }

    private static void set(LivingEntity target, CompoundTag tag, float before, float now) {
        if (now <= 0f) target.getPersistentData().remove(TAG);
        else {
            tag.putFloat(AMOUNT, now);
            target.getPersistentData().put(TAG, tag);
        }
        Stage was = Stage.at(before), is = Stage.at(now);
        if (was == is) return;
        slow(target, is.ordinal() >= Stage.DECLINING.ordinal());
        if (is.ordinal() < Stage.FAILING.ordinal()) Falter.remove(target, FALTER);
        tell(listener -> listener.stage(target, was, is));
    }

    private static void slow(LivingEntity target, boolean on) {
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(SPEED);
        if (on) speed.addTransientModifier(new AttributeModifier(SPEED, DECLINING_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** It has nothing left: an ordinary creature dies at once if a demigod of decay ended it. */
    private static void ended(LivingEntity target, @Nullable LivingEntity source) {
        if (source == null || great(target) || SequenceGap.sequenceOf(source) > INSTANT_END) return;
        Spells.execute(source, target);
    }

    /** Players, bosses and Beyonders are never ended at once, and lose less a second. */
    private static boolean great(LivingEntity target) {
        return target instanceof Player || Spells.isBoss(target) || SequenceGap.sequenceOf(target) < SequenceGap.NO_PATHWAY;
    }

    private static void tell(Consumer<Listener> what) {
        for (Listener listener : LISTENERS) {
            try {
                what.accept(listener);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A Rot listener failed", e);
            }
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onRotTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel sl) || !entity.isAlive()) return;
        if (!entity.getPersistentData().contains(TAG)) {
            if (!entity.getPersistentData().contains(HELD)) return;
            keepHeld(entity);
        }
        if (entity.tickCount % 20 == 0) second(entity, sl);
        if (entity.tickCount % WEAR_EVERY == 0 && atLeast(entity, Stage.DECLINING)) wear(entity);
    }

    private static void second(LivingEntity entity, ServerLevel sl) {
        if (entity instanceof Player && of(entity) > 0f && sl.getGameTime() - tag(entity).getLongOr(GAINED, 0L) > PLAYER_REST) lower(entity, 1f);
        float rot = of(entity);
        if (rot <= 0f) return;
        Stage stage = Stage.at(rot);
        if (stage.ordinal() >= Stage.DECLINING.ordinal() && entity.getAttribute(Attributes.MOVEMENT_SPEED) != null
                && !entity.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(SPEED)) slow(entity, true);     // after a reload
        if (stage.ordinal() >= Stage.FAILING.ordinal()) Falter.apply(entity, FALTER, FAILING_CHANCE, 40);
        tell(listener -> listener.rotting(entity, rot));
        if (stage != Stage.ENDED) return;
        float loss = entity.getMaxHealth() * (great(entity) ? ENDED_LOSS_GREAT : ENDED_LOSS);
        LivingEntity source = sourceOf(entity);
        entity.invulnerableTime = 0;
        if (source != null && source != entity) Spells.strikeThrough(source, entity, loss);
        else entity.hurt(sl.damageSources().magic(), loss);
    }

    private static void wear(LivingEntity entity) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.isDamageableItem() && stack.getDamageValue() + WEAR < stack.getMaxDamage()) {
                stack.setDamageValue(stack.getDamageValue() + WEAR);                 // it wears thin, but never breaks by itself
            }
        }
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static boolean onRotHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return false;
        Stage stage = stage(entity);
        if (stage == Stage.ENDED) return true;
        if (stage == Stage.FAILING) event.setAmount(event.getAmount() * FAILING_HEALING);
        else if (stage != Stage.NONE) event.setAmount(event.getAmount() * SPOILED_HEALING);
        return false;
    }

    @SubscribeEvent
    public static void onRotHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (atLeast(event.getSource().getEntity(), Stage.DECLINING)) event.setAmount(event.getAmount() * DECLINING_DAMAGE);
    }

    @SubscribeEvent
    public static void onRotAte(LivingEntityUseItemEvent.Finish event) {
        if (!event.getEntity().level().isClientSide() && event.getItem().is(Items.ENCHANTED_GOLDEN_APPLE)) purify(event.getEntity(), null);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onRotDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        event.getEntity().getPersistentData().remove(TAG);
        if (!(event.getEntity() instanceof Player)) event.getEntity().getPersistentData().remove(HELD);
    }

    /** What is held goes with the player into their new body, and is all the Rot it begins with. */
    @SubscribeEvent
    public static void onRotClone(PlayerEvent.Clone event) {
        CompoundTag before = event.getOriginal().getPersistentData();
        if (!before.contains(HELD)) return;
        Player player = event.getEntity();
        player.getPersistentData().put(HELD, before.getCompoundOrEmpty(HELD).copy());
        CompoundTag tag = tag(player);                          // quietly: the body is not in the world yet
        tag.putFloat(AMOUNT, held(player));
        player.getPersistentData().put(TAG, tag);
    }
}
