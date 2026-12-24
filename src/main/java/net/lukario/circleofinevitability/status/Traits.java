package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Traits: small lasting changes to a body, each written once and then lent or given by anything: climbs walls, burns in the sun, heals
 * less, is knocked back twice as far. Good or bad, for a while or for good, on players and mobs.
 *
 *   static final Traits.Trait CLIMBS = Traits.trait("climbs", "You climb any wall.").good()
 *           .tick((one, strength) -> ...)                 // every tick (cheap things only)
 *           .second((one, strength) -> ...)               // every second
 *           .attribute(Attributes.MOVEMENT_SPEED, -0.1, Operation.ADD_MULTIPLIED_TOTAL)   // times 'strength', by itself
 *           .attributeWhile(Attributes.MOVEMENT_SPEED, -0.1, Operation.ADD_MULTIPLIED_TOTAL, one -> isInTheSun(one))      // asked every 5 ticks
 *           .attacked((one, event, strength) -> ...)      // a blow is about to land on it. True: it does not
 *           .hurt((one, event, strength) -> ...)          // it is struck, before armour
 *           .damaged((one, event, strength) -> ...)       // what that comes to after armour
 *           .strikes((one, event, strength) -> ...)       // it strikes somebody, before armour
 *           .heals((one, event, strength) -> ...)         // it is healed
 *           .knocked((one, event, strength) -> ...)       // it is knocked back
 *           .lands((one, event, strength) -> ...)         // it falls on something
 *           .given((one, strength) -> ...)                // each time it is given, also when it had it already
 *           .begins(...) .ends(...);                      // the first source, the last source
 *   Traits.give(target, CLIMBS, "my_bite", 600, 1f);      // 30 seconds, from the source "my_bite"
 *   Traits.give(player, CLIMBS, "my_dish", Traits.FOREVER, 1f);   // for good: saved, kept through death (players)
 *   Traits.take(target, CLIMBS, "my_dish");   Traits.takeAll(target, "my_dish");   Traits.has(target, CLIMBS)
 *   Traits.takeIf(player, held -> !held.trait().isGood());        // whatever fits
 *   Traits.addImmunity((one, trait) -> ...);              // once: this one never gets it (and loses what it had)
 *
 * The same trait from two sources counts once, at the greater strength; when one ends the other goes on. The same source again never
 * makes it shorter, and its strength is the new one. A trait's id is what is saved: keep it once players have it.
 *
 * Players keep what was given for a time through a logout, and lose it when they die. A mob that dies, or whose chunk unloads, has none
 * any more. 'begins' runs again when a player comes back with a trait (login, respawn), because their body is a new one; 'ends' does
 * not run when a player only leaves. Server only. Nobody is told that they have one: say it yourself (Trait.text).
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Traits {

    public static final int FOREVER = -1;

    /** How often attributeWhile asks its question, in ticks. */
    private static final int WHILE_EVERY = 5;
    private static final String SAVED = "CoiTraits";

    @FunctionalInterface
    public interface Beat {
        void run(LivingEntity one, float strength);
    }

    @FunctionalInterface
    public interface On<E> {
        void run(LivingEntity one, E event, float strength);
    }

    @FunctionalInterface
    public interface Stops<E> {
        boolean run(LivingEntity one, E event, float strength);
    }

    /** An attribute it changes. when: null for always. */
    private record Change(Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation operation, Predicate<LivingEntity> when) {}

    private static final Map<String, Trait> ALL = new LinkedHashMap<>();
    private static final List<BiPredicate<LivingEntity, Trait>> IMMUNE = new ArrayList<>();

    /** What one is: made once with trait(...), kept in a constant. */
    public static final class Trait {
        public final String id, text;
        private boolean good;
        private final List<Change> changes = new ArrayList<>();
        private Beat tick, second, given, begins, ends;
        private Stops<LivingAttackEvent> attacked;
        private On<LivingHurtEvent> hurt, strikes;
        private On<LivingDamageEvent> damaged;
        private On<LivingHealEvent> heals;
        private On<LivingKnockBackEvent> knocked;
        private On<LivingFallEvent> lands;

        private Trait(String id, String text) {
            this.id = id;
            this.text = text;
        }

        public Trait good() {
            good = true;
            return this;
        }

        public boolean isGood() {
            return good;
        }

        /** 'amount' is multiplied by the strength it is given at. */
        public Trait attribute(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
            return attributeWhile(attribute, amount, operation, null);
        }

        public Trait attributeWhile(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation, Predicate<LivingEntity> when) {
            changes.add(new Change(attribute, Physique.id("trait_" + id + "_" + changes.size()), amount, operation, when));
            return this;
        }

        public Trait tick(Beat action) { tick = action; return this; }
        public Trait second(Beat action) { second = action; return this; }
        public Trait given(Beat action) { given = action; return this; }
        public Trait begins(Beat action) { begins = action; return this; }
        public Trait ends(Beat action) { ends = action; return this; }
        public Trait attacked(Stops<LivingAttackEvent> action) { attacked = action; return this; }
        public Trait hurt(On<LivingHurtEvent> action) { hurt = action; return this; }
        public Trait damaged(On<LivingDamageEvent> action) { damaged = action; return this; }
        public Trait strikes(On<LivingHurtEvent> action) { strikes = action; return this; }
        public Trait heals(On<LivingHealEvent> action) { heals = action; return this; }
        public Trait knocked(On<LivingKnockBackEvent> action) { knocked = action; return this; }
        public Trait lands(On<LivingFallEvent> action) { lands = action; return this; }
    }

    /** One that somebody has now. ticksLeft: FOREVER for good. */
    public record Held(Trait trait, String source, float strength, int ticksLeft) {}

    /** until: the server's time, or FOREVER. */
    private record Source(float strength, long until) {
        boolean isOver(long now) {
            return until != FOREVER && until <= now;
        }
    }

    /** A body and what it has: for each trait, its sources by name. */
    private static final class Body {
        LivingEntity one;
        final Map<Trait, Map<String, Source>> traits = new LinkedHashMap<>();

        Body(LivingEntity one) {
            this.one = one;
        }

        float strength(Trait trait) {
            Map<String, Source> sources = traits.get(trait);
            if (sources == null) return 0;
            long now = now();
            float most = 0;
            for (Source source : sources.values()) if (!source.isOver(now)) most = Math.max(most, source.strength);
            return most;
        }

        /** A copy: what a trait does may give or take others. */
        List<Trait> list() {
            return List.copyOf(traits.keySet());
        }
    }

    private static final Map<UUID, Body> BODIES = new HashMap<>();

    private Traits() {}

    // =========================
    // API
    // =========================

    public static Trait trait(String id, String text) {
        Trait trait = new Trait(id, text);
        ALL.put(id, trait);
        return trait;
    }

    public static Trait byId(String id) {
        return ALL.get(id);
    }

    public static Collection<Trait> all() {
        return List.copyOf(ALL.values());
    }

    /** While it says true, this one never gets that trait, and one it had ends within a second. */
    public static void addImmunity(BiPredicate<LivingEntity, Trait> rule) {
        IMMUNE.add(rule);
    }

    public static boolean isImmune(LivingEntity one, Trait trait) {
        for (BiPredicate<LivingEntity, Trait> rule : IMMUNE) if (rule.test(one, trait)) return true;
        return false;
    }

    public static void give(LivingEntity one, Trait trait, String source, int ticks, float strength) {
        if (one.level().isClientSide() || !one.isAlive() || strength <= 0 || (ticks <= 0 && ticks != FOREVER) || isImmune(one, trait)) return;
        Body body = BODIES.computeIfAbsent(one.getUUID(), id -> new Body(one));
        body.one = one;
        boolean had = body.strength(trait) > 0;
        Map<String, Source> sources = body.traits.computeIfAbsent(trait, t -> new LinkedHashMap<>());
        Source old = sources.get(source);
        long until = ticks == FOREVER || old != null && old.until == FOREVER ? FOREVER : Math.max(now() + ticks, old == null ? 0 : old.until);
        sources.put(source, new Source(strength, until));
        if (until == FOREVER) save(body, false);
        change(one, trait, body.strength(trait));
        if (!had && trait.begins != null) trait.begins.run(one, body.strength(trait));
        if (trait.given != null) trait.given.run(one, strength);
    }

    public static void take(LivingEntity one, Trait trait, String source) {
        takeIf(one, held -> held.trait == trait && held.source.equals(source));
    }

    /** Everything it has from this source. */
    public static void takeAll(LivingEntity one, String source) {
        takeIf(one, held -> held.source.equals(source));
    }

    public static void takeIf(LivingEntity one, Predicate<Held> which) {
        Body body = BODIES.get(one.getUUID());
        if (body == null) return;
        boolean forGood = false;
        for (Held held : of(one)) {
            if (!which.test(held)) continue;
            Map<String, Source> sources = body.traits.get(held.trait);
            if (sources == null || sources.remove(held.source) == null) continue;
            forGood |= held.ticksLeft == FOREVER;
            settle(body, held.trait, held.strength);
        }
        if (forGood) save(body, false);
        if (body.traits.isEmpty()) BODIES.remove(one.getUUID());
    }

    public static boolean has(LivingEntity one, Trait trait) {
        return strength(one, trait) > 0;
    }

    /** 0 when it has it not. */
    public static float strength(LivingEntity one, Trait trait) {
        if (BODIES.isEmpty() || one == null) return 0;
        Body body = BODIES.get(one.getUUID());
        return body == null ? 0 : body.strength(trait);
    }

    public static List<Held> of(LivingEntity one) {
        Body body = BODIES.get(one.getUUID());
        if (body == null) return List.of();
        long now = now();
        List<Held> all = new ArrayList<>();
        body.traits.forEach((trait, sources) -> sources.forEach((name, source) -> {
            if (!source.isOver(now)) all.add(new Held(trait, name, source.strength, source.until == FOREVER ? FOREVER : (int) (source.until - now)));
        }));
        return all;
    }

    // =========================
    // Inside
    // =========================

    private static long now() {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? 0 : server.overworld().getGameTime();
    }

    /** One of its sources went. was: how strong that one had been. */
    private static void settle(Body body, Trait trait, float was) {
        float left = body.strength(trait);
        change(body.one, trait, left);
        if (left > 0) return;
        body.traits.remove(trait);
        if (trait.ends != null) trait.ends.run(body.one, was);
    }

    private static void change(LivingEntity one, Trait trait, float strength) {
        for (Change change : trait.changes) {
            boolean wanted = strength > 0 && (change.when == null || change.when.test(one));
            Physique.keep(one, change.attribute, change.id, change.amount * strength, change.operation, wanted);
        }
    }

    private static void tick(Body body, long now) {
        LivingEntity one = body.one;
        boolean second = (now + one.getId()) % 20 == 0, asks = (now + one.getId()) % WHILE_EVERY == 0;
        for (Trait trait : body.list()) {
            wearOff(body, trait, now, second);
            float strength = body.strength(trait);
            if (strength <= 0 || !one.isAlive()) continue;
            if (asks) change(one, trait, strength);
            if (trait.tick != null) trait.tick.run(one, strength);
            if (second && trait.second != null) trait.second.run(one, strength);
        }
    }

    private static void wearOff(Body body, Trait trait, long now, boolean second) {
        Map<String, Source> sources = body.traits.get(trait);
        if (sources == null) return;
        boolean refused = second && isImmune(body.one, trait), forGood = false;
        for (String name : List.copyOf(sources.keySet())) {
            Source source = sources.get(name);
            if (source == null || !refused && !source.isOver(now)) continue;
            sources.remove(name);
            forGood |= source.until == FOREVER;
            settle(body, trait, source.strength);
        }
        if (forGood) save(body, false);
    }

    // =========================
    // Saving (players)
    // =========================

    /** What is for good; with 'all', also what is left of the rest. */
    private static void save(Body body, boolean all) {
        if (!(body.one instanceof Player player)) return;
        ListTag list = new ListTag();
        for (Held held : of(player)) {
            if (!all && held.ticksLeft != FOREVER) continue;
            CompoundTag tag = new CompoundTag();
            tag.putString("id", held.trait.id);
            tag.putString("source", held.source);
            tag.putFloat("strength", held.strength);
            tag.putInt("left", held.ticksLeft);
            list.add(tag);
        }
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        if (list.isEmpty()) kept.remove(SAVED);
        else kept.put(SAVED, list);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    /** A player has a new body: what is saved is on it again. */
    private static void load(Player player) {
        BODIES.remove(player.getUUID());
        ListTag list = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getListOrEmpty(SAVED);
        if (list.isEmpty()) return;
        Body body = new Body(player);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompoundOrEmpty(i);
            Trait trait = byId(tag.getStringOr("id", ""));
            if (trait == null) continue;
            int left = tag.getIntOr("left", FOREVER);
            body.traits.computeIfAbsent(trait, t -> new LinkedHashMap<>())
                    .put(tag.getStringOr("source", ""), new Source(tag.getFloatOr("strength", 1), left == FOREVER ? FOREVER : now() + left));
        }
        if (body.traits.isEmpty()) return;
        BODIES.put(player.getUUID(), body);
        for (Trait trait : body.list()) {
            float strength = body.strength(trait);
            change(player, trait, strength);
            if (trait.begins != null) trait.begins.run(player, strength);
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onTraitsServerTick(TickEvent.ServerTickEvent.Post event) {
        if (BODIES.isEmpty()) return;
        long now = now();
        for (Map.Entry<UUID, Body> entry : List.copyOf(BODIES.entrySet())) {
            Body body = entry.getValue();
            if (body.traits.isEmpty() || body.one.isRemoved() && !(body.one instanceof Player)) BODIES.remove(entry.getKey(), body);
            else if (!body.one.isRemoved()) tick(body, now);
        }
    }

    @SubscribeEvent
    public static boolean onTraitsAttacked(LivingAttackEvent event) {
        Body body = bodyOf(event.getEntity());
        if (body == null) return false;
        for (Trait trait : body.list()) {
            if (trait.attacked != null && body.strength(trait) > 0 && trait.attacked.run(body.one, event, body.strength(trait))) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onTraitsHurt(LivingHurtEvent event) {
        if (BODIES.isEmpty()) return;
        Body striker = event.getSource().getEntity() instanceof LivingEntity by && by != event.getEntity() ? bodyOf(by) : null;
        if (striker != null) for (Trait trait : striker.list()) run(striker, trait, trait.strikes, event);
        Body struck = bodyOf(event.getEntity());
        if (struck != null) for (Trait trait : struck.list()) run(struck, trait, trait.hurt, event);
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onTraitsDamage(LivingDamageEvent event) {
        Body body = bodyOf(event.getEntity());
        if (body != null) for (Trait trait : body.list()) run(body, trait, trait.damaged, event);
    }

    @SubscribeEvent
    public static void onTraitsHeal(LivingHealEvent event) {
        Body body = bodyOf(event.getEntity());
        if (body != null) for (Trait trait : body.list()) run(body, trait, trait.heals, event);
    }

    @SubscribeEvent
    public static void onTraitsKnockback(LivingKnockBackEvent event) {
        Body body = bodyOf(event.getEntity());
        if (body != null) for (Trait trait : body.list()) run(body, trait, trait.knocked, event);
    }

    @SubscribeEvent
    public static void onTraitsFall(LivingFallEvent event) {
        Body body = bodyOf(event.getEntity());
        if (body != null) for (Trait trait : body.list()) run(body, trait, trait.lands, event);
    }

    private static Body bodyOf(LivingEntity one) {
        return BODIES.isEmpty() || one.level().isClientSide() ? null : BODIES.get(one.getUUID());
    }

    private static <E extends LivingEvent> void run(Body body, Trait trait, On<E> action, E event) {
        if (action == null) return;
        float strength = body.strength(trait);
        if (strength > 0) action.run(body.one, event, strength);
    }

    /** What was for a while dies with them; what is for good is saved already, and is there again when they stand up. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onTraitsDeath(LivingDeathEvent event) {
        if (bodyOf(event.getEntity()) == null) return;
        takeIf(event.getEntity(), held -> held.ticksLeft != FOREVER);
        if (!(event.getEntity() instanceof Player)) BODIES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onTraitsLogin(PlayerEvent.PlayerLoggedInEvent event) {
        load(event.getEntity());
    }

    /** Also the way back from the End, which is no death: what they had for a while goes on. */
    @SubscribeEvent
    public static void onTraitsRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Body body = BODIES.get(event.getEntity().getUUID());
        if (body != null) {
            body.one = event.getEntity();
            save(body, true);
        }
        load(event.getEntity());
    }

    @SubscribeEvent
    public static void onTraitsLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Body body = BODIES.get(event.getEntity().getUUID());
        if (body == null) return;
        save(body, true);
        BODIES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onTraitsServerStopped(ServerStoppedEvent event) {
        BODIES.clear();
    }

    /** For tests: as if this player had left and come back. */
    public static void comesBack(ServerPlayer player) {
        Body body = BODIES.get(player.getUUID());
        if (body != null) save(body, true);
        load(player);
    }
}
