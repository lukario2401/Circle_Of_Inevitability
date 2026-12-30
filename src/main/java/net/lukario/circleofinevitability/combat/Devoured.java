package net.lukario.circleofinevitability.combat;

import java.util.HashSet;
import java.util.Set;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.SpellSeal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Devoured: abilities a player has taken from others and keeps as their own: one key form or one wheel entry of any Pathway, or the trick
 * of an ordinary creature (combat/MobTricks), for good or for a while. What was taken from somebody is gone from them until it returns.
 *
 *   Devoured.eat(eater, victim, power, 12000)                        // the whole of it: from a mob for good, from a player for 10 minutes
 *   Devoured.keep(player, power, "characteristic", "Sun", FOREVER)   // the player has it now; saved, kept through death
 *   Devoured.takeFrom(victim, power, 900, null)                      // only the taking: the victim cannot use it (a mob FOREVER: saved with it)
 *   Devoured.giveBack(victim, power)
 *   Devoured.of(player)   Devoured.has(player, id)   Devoured.forget(player, id)
 *   Devoured.cast(player, id, 1f, 1f)                                // at its own price and strength; 0 = free
 *   Devoured.leftTo(one)                                             // everything that could still be taken from it
 *   Devoured.resolve(id)                                             // the Power of a saved id
 *   Devoured.addListener(change -> ...)                              // once: something was kept, or is gone again
 *   Devoured.addReturnListener(owner -> ...)                         // once: whoever it was taken from has it back, for a look
 *   Devoured.standsOn(MY_WHEEL, 6)                                   // once: everything of this wheel stands on that key when it is kept
 *
 * The abilities stand as guests on the wheel of the same key: AbilityWheel.guests(player -> Devoured.guestsFor(player, key)).
 *
 * How it is cast: with its caster's own Sequence, but never as less than the ability asks for; at the price it always had; the caster's
 * Pathway does not matter. Never kept: what only works inside its own Pathway (Cast.copyable() is false).
 *
 * Borrowed from a player: they have it back at once when whoever ate it dies, when they advance (or leave their Pathway), and when the time
 * is up, also when one of the two is not there: it is settled when they join. The eater loses it in the same moment.
 * An ability that has a key of its own is taken from a player with that whole key (status/KeySeal).
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Devoured {

    public static final int FOREVER = -1;
    /** Where creatures' tricks stand, which have no key: Tail Devourer's own mouth. */
    public static final int TRICK_KEY = 5;

    /** How the keys of its wheel entries begin. */
    private static final String GUEST = "eaten/";
    private static final String KEPT = "DevouredKept", LOST = "DevouredLost", GONE = "circle_of_inevitability_devoured_gone";

    /** id: AbilityCatalog's or MobTricks'. source: who gave it ("bite", "characteristic", "artifact"). from: the name of whom or what it was. */
    public record Kept(String id, String source, String from, int ticksLeft) {
        /** Null when no such ability exists any more. */
        public AbilityCatalog.@Nullable Power power() {
            return resolve(id);
        }

        public boolean isBorrowed() {
            return ticksLeft != FOREVER;
        }
    }

    /** kept: now theirs (true), or gone from them (false: forgotten, its time is up, its owner has it back). */
    public record Change(ServerPlayer player, Kept what, boolean kept) {}

    private static final List<Consumer<Change>> LISTENERS = new ArrayList<>();
    private static final Map<String, AbilityCatalog.Power> POWERS = new HashMap<>();
    private static final Map<String, Integer> KEYS = new HashMap<>();
    private static final List<Consumer<LivingEntity>> RETURNS = new ArrayList<>();
    private static final Map<AbilityWheel, Integer> STANDS_ON = new HashMap<>();
    /** Ids that nothing answers to: the whole catalog is not searched for them again. */
    private static final Set<String> UNKNOWN = new HashSet<>();
    /** When an eater died, and when somebody who was eaten from advanced: the other one may be offline, and is told when they join. */
    private static final Map<UUID, Long> DIED = new HashMap<>(), ADVANCED = new HashMap<>();

    static {
        MobCasting.addBlocker((mob, ability) -> isGone(mob, ability));
    }

    private Devoured() {}

    // =========================
    // Powers
    // =========================

    /** By its id, from the catalog of every Pathway or the tricks of creatures. Null: unknown. */
    public static AbilityCatalog.@Nullable Power resolve(String id) {
        AbilityCatalog.Power known = POWERS.get(id);
        if (known != null || UNKNOWN.contains(id)) return known;
        AbilityCatalog.Power found = id.startsWith(MobTricks.PREFIX) ? MobTricks.byId(id) : AbilityCatalog.all().get(id);
        if (found != null) POWERS.put(id, found);
        else UNKNOWN.add(id);
        return found;
    }

    /** Whether it can be taken and kept at all. */
    public static boolean canBeEaten(AbilityCatalog.Power power) {
        return isTrick(power.id()) || power.cast().copyable() && SpellSeal.canSeal(power.cast());
    }

    /**
     * Everything this one could still use and that can be taken from it: what its Pathway gives a player at their Sequence, what a Beyonder
     * mob casts (not what only helps it), the trick of a creature. In no order that means anything. Empty: it has nothing (left).
     */
    public static List<AbilityCatalog.Power> leftTo(LivingEntity one) {
        if (!Beyonders.isBeyonder(one)) {
            AbilityCatalog.Power trick = MobTricks.left(one);
            return trick == null ? List.of() : List.of(trick);
        }
        List<AbilityCatalog.Power> all = new ArrayList<>(AbilityCatalog.soulPowers(Beyonders.pathwayOf(one), Beyonders.sequenceOf(one)));
        if (one instanceof Mob mob) {
            List<MobAbility> known = MobAbilities.knownBy(mob);
            all.removeIf(power -> known.stream().noneMatch(ability -> !ability.isSupport() && isVersionOf(ability, power.cast())));
        }
        all.removeIf(power -> !canBeEaten(power) || isGone(one, power));
        return all;
    }

    private static boolean isVersionOf(MobAbility ability, Casts.Cast cast) {
        if (cast.entry() != null) return ability.entry().equals(cast.entry().key());
        return ability.entry().isEmpty() && ability.key() == cast.key() && ability.sneak() == cast.sneak();
    }

    private static boolean isTrick(String id) {
        return id.startsWith(MobTricks.PREFIX);
    }

    /** The ability key it stands on, 1 to 7. */
    public static int keyOf(AbilityCatalog.Power power) {
        Integer known = KEYS.get(power.id());
        if (known == null) KEYS.put(power.id(), known = findKey(power));
        return known;
    }

    private static int findKey(AbilityCatalog.Power power) {
        if (isTrick(power.id())) return TRICK_KEY;
        Casts.Cast cast = power.cast();
        Integer stands = STANDS_ON.get(cast.wheel());
        if (stands != null) return stands;
        if (cast.key() > 0) return cast.key();
        for (MobAbility ability : MobAbilities.of(cast.pathway()))
            if (cast.entry() != null && ability.entry().equals(cast.entry().key()) && ability.key() >= 1 && ability.key() <= 7) return ability.key();
        if (cast.wheel() != null) {
            for (PathwayAbilities.Ability ability : PathwayAbilities.of(cast.pathway())) if (ability.name().equalsIgnoreCase(cast.wheel().title())) return ability.key();
            int place = 0;
            for (AbilityWheel wheel : AbilityWheel.registered()) {
                if (!wheel.pathway().equals(cast.pathway())) continue;
                place++;
                if (wheel == cast.wheel()) return Math.clamp(place, 1, 7);
            }
        }
        return 1;
    }

    /** What it costs, roughly: 0 when only the ability itself knows. */
    public static float costOf(AbilityCatalog.Power power) {
        if (power.cast().entry() != null) return power.cast().entry().cost();
        MobAbility ability = MobAbilities.forCast(power.cast());
        return ability == null ? 0 : ability.cost();
    }

    /** Once: a wheel that belongs to no key of its Pathway (an artifact's, a dish's). Whoever keeps one of its abilities finds it on this key. */
    public static void standsOn(AbilityWheel wheel, int key) {
        STANDS_ON.put(wheel, Math.clamp(key, 1, 7));
    }

    /** Once: told of whoever has an ability back that was taken from them. */
    public static void addReturnListener(Consumer<LivingEntity> listener) {
        RETURNS.add(listener);
    }

    /** Once: told of every ability that somebody keeps or loses again. */
    public static void addListener(Consumer<Change> listener) {
        LISTENERS.add(listener);
    }

    // =========================
    // Keeping
    // =========================

    /**
     * It is theirs now. ticks: FOREVER or how long. False when it cannot be eaten or they have it already (a borrowed one that is now for
     * good is replaced).
     */
    public static boolean keep(ServerPlayer player, AbilityCatalog.Power power, String source, String from, int ticks) {
        return keep(player, power, source, from, ticks, null);
    }

    private static boolean keep(ServerPlayer player, AbilityCatalog.Power power, String source, String from, int ticks, @Nullable UUID victim) {
        if (power == null || !canBeEaten(power)) return false;
        CompoundTag mine = find(player, KEPT, power.id());
        if (mine != null && (ticks != FOREVER || until(mine) == FOREVER)) return false;
        if (mine != null) remove(player, KEPT, mine);
        CompoundTag tag = entry(player, power.id(), ticks);
        tag.putString("source", source);
        tag.putString("from", from);
        if (victim != null) tag.putString("other", victim.toString());
        add(player, KEPT, tag);
        tell(player, tag, true);
        return true;
    }

    /** Oldest first. */
    public static List<Kept> of(ServerPlayer player) {
        List<Kept> all = new ArrayList<>();
        for (CompoundTag tag : list(player, KEPT)) if (isLive(player, tag)) all.add(kept(player, tag));
        return all;
    }

    public static boolean has(ServerPlayer player, String id) {
        CompoundTag tag = find(player, KEPT, id);
        return tag != null && isLive(player, tag);
    }

    /** It is not theirs any more. A borrowed one goes back to its owner. */
    public static boolean forget(ServerPlayer player, String id) {
        CompoundTag tag = find(player, KEPT, id);
        if (tag == null) return false;
        remove(player, KEPT, tag);
        tell(player, tag, false);
        ServerPlayer owner = online(player, tag.getStringOr("other", ""));
        if (owner != null) returned(owner, id);
        return true;
    }

    // =========================
    // Taking
    // =========================

    /**
     * Eaten out of somebody: the eater has it and the other has not. A mob loses it for good, and a player for so many ticks, and so long the
     * eater keeps it. A mob that eats only takes. False when the eater has it already, or it cannot be eaten.
     */
    public static boolean eat(LivingEntity eater, LivingEntity victim, AbilityCatalog.Power power, int ticksFromPlayers) {
        boolean borrowed = victim instanceof Player;
        int ticks = borrowed ? ticksFromPlayers : FOREVER;
        if (eater instanceof ServerPlayer player
                && !keep(player, power, "bite", victim.getName().getString(), ticks, borrowed ? victim.getUUID() : null)) return false;
        takeFrom(victim, power, ticks, eater);
        return true;
    }

    /** The victim cannot use it: a mob for so many ticks or FOREVER (saved with it), a player for so long. eater: may be null. */
    public static void takeFrom(LivingEntity victim, AbilityCatalog.Power power, int ticks, @Nullable LivingEntity eater) {
        if (victim.level().isClientSide() || !canBeEaten(power)) return;
        if (isTrick(power.id())) {
            MobTricks.take(victim, ticks);
            return;
        }
        if (!(victim instanceof ServerPlayer player)) {
            if (ticks != FOREVER) {
                SpellSeal.seal(victim, power.cast(), ticks);
                return;
            }
            CompoundTag gone = victim.getPersistentData().getCompoundOrEmpty(GONE).copy();
            gone.putBoolean(power.id(), true);
            victim.getPersistentData().put(GONE, gone);
            return;
        }
        CompoundTag old = find(player, LOST, power.id());
        if (old != null) remove(player, LOST, old);
        CompoundTag tag = entry(player, power.id(), ticks == FOREVER ? Integer.MAX_VALUE : ticks);
        tag.putInt("sequence", SoulCore.getSequence(player));
        tag.putString("pathway", SoulCore.getPathway(player));
        if (eater != null) tag.putString("other", eater.getUUID().toString());
        add(player, LOST, tag);
        shut(player, tag);
    }

    /** It works again for whoever it was taken from. */
    public static void giveBack(LivingEntity victim, AbilityCatalog.Power power) {
        if (isTrick(power.id())) {
            MobTricks.giveBack(victim);
            tellReturned(victim);
        } else if (victim instanceof ServerPlayer player) {
            if (find(player, LOST, power.id()) != null) returned(player, power.id());
            else open(player, power);
        } else {
            CompoundTag gone = victim.getPersistentData().getCompoundOrEmpty(GONE).copy();
            gone.remove(power.id());
            victim.getPersistentData().put(GONE, gone);
            open(victim, power);
            tellReturned(victim);
        }
    }

    /** Whether this one cannot use it now because it was taken. */
    public static boolean isGone(LivingEntity victim, AbilityCatalog.Power power) {
        if (isTrick(power.id())) return MobTricks.isTaken(victim);
        if (victim instanceof ServerPlayer player) return find(player, LOST, power.id()) != null || SpellSeal.ticksLeft(player, power.cast()) > 0;
        return victim.getPersistentData().getCompoundOrEmpty(GONE).getBooleanOr(power.id(), false) || SpellSeal.ticksLeft(victim, power.cast()) > 0;
    }

    /** For MobCasting: the mob's own version of something that was eaten for good. */
    private static boolean isGone(LivingEntity mob, MobAbility ability) {
        CompoundTag gone = mob.getPersistentData().getCompoundOrEmpty(GONE);
        if (gone.isEmpty()) return false;
        if (ability.entry().isEmpty()) return gone.contains("key/" + ability.pathway() + "/" + ability.key() + "/" + ability.sneak());
        for (String id : gone.keySet()) if (id.startsWith("wheel/") && id.endsWith("/" + ability.entry())) return true;
        return false;
    }

    /** SpellSeal and KeySeal keep a player from casting it: both forget, so this is said again whenever they join or stand up again. */
    private static void shut(ServerPlayer player, CompoundTag tag) {
        AbilityCatalog.Power power = resolve(id(tag));
        if (power != null) SpellSeal.seal(player, power.cast(), Math.max(1, ticksLeft(player, tag)));
    }

    private static void open(LivingEntity victim, AbilityCatalog.Power power) {
        if (victim instanceof Player player && power.cast().entry() == null) KeySeal.unseal(player, power.cast().key());
        else if (SpellSeal.ticksLeft(victim, power.cast()) > 0) SpellSeal.seal(victim, power.cast(), 1);
    }

    /** They have it back, and are told. */
    private static void returned(ServerPlayer owner, String id) {
        CompoundTag tag = find(owner, LOST, id);
        if (tag == null) return;
        remove(owner, LOST, tag);
        AbilityCatalog.Power power = resolve(id);
        if (power == null) return;
        open(owner, power);
        owner.sendSystemMessage(Component.literal("Your " + AbilityCatalog.shortName(power) + " returns to you."));
        tellReturned(owner);
    }

    private static void tellReturned(LivingEntity owner) {
        for (Consumer<LivingEntity> listener : RETURNS) listener.accept(owner);
    }

    // =========================
    // Casting
    // =========================

    /** Casts it as if from its key: at its own cost times 'cost', with 'strength' (1 = as strong as the player's own). True if it went off. */
    public static boolean cast(ServerPlayer player, String id, float cost, float strength) {
        AbilityCatalog.Power power = resolve(id);
        if (power == null) return false;
        if (isTrick(id)) return MobTricks.use(player, id, cost, strength);
        int as = Math.min(SoulCore.getSequence(player), power.sequence());
        return Beyonder.castAs(player, as, () -> Echo.weaker(player, strength, () -> Casts.recastPaid(player, power.cast(), cost)));
    }

    /** Whatever this player has eaten that belongs on this key (1 to 7), for AbilityWheel.guests. */
    public static List<AbilityWheel.Entry> guestsFor(Player player, int key) {
        if (!(player instanceof ServerPlayer owner) || list(owner, KEPT).isEmpty()) return List.of();
        List<AbilityWheel.Entry> guests = new ArrayList<>();
        for (Kept kept : of(owner)) {
            AbilityCatalog.Power power = kept.power();
            if (power != null && keyOf(power) == key) guests.add(guest(owner, kept, power));
        }
        return guests;
    }

    private static AbilityWheel.Entry guest(ServerPlayer owner, Kept kept, AbilityCatalog.Power power) {
        AbilityWheel.Entry like = power.cast().entry();
        String group = kept.isBorrowed() ? "Borrowed " + clock(kept.ticksLeft()) : "Eaten", text = describe(owner, kept, power);
        // it pays for itself while it is cast, so the wheel takes nothing more
        AbilityWheel.Cast cast = (player, sl) -> cast(player, kept.id(), 1f, 1f) ? AbilityWheel.Result.FREE : AbilityWheel.Result.REFUSED;
        if (like != null) return AbilityWheel.guest(GUEST + kept.id(), like, text, group, cast);
        return AbilityWheel.guest(GUEST + kept.id(), power.icon(), power.cast().name(), 9, 0, text, group, cast);
    }

    /** Hover text: what it does, whom it is from, and how long it stays. */
    public static String describe(ServerPlayer owner, Kept kept, AbilityCatalog.Power power) {
        String does = power.cast().entry() == null ? "" : power.cast().entry().description(owner);
        float cost = power.cast().entry() == null ? costOf(power) : 0;
        return (does.isEmpty() ? power.name() + "." : does) + " Eaten from " + kept.from() + "."
                + (cost > 0 ? " Costs what it always did, about " + Math.round(cost) + "." : "")
                + (kept.isBorrowed() ? " It goes back in " + clock(kept.ticksLeft()) + "." : "");
    }

    /** What was really cast when somebody used an eaten ability from their own wheel; any other cast as it is. */
    public static Casts.Cast original(Casts.Cast cast) {
        if (cast == null || cast.entry() == null || !cast.entry().key().startsWith(GUEST)) return cast;
        AbilityCatalog.Power power = resolve(cast.entry().key().substring(GUEST.length()));
        if (power == null || isTrick(power.id())) return cast;
        Casts.Cast its = power.cast();
        return new Casts.Cast(cast.caster(), cast.casterName(), its.pathway(), its.key(), its.sneak(), its.wheel(), its.entry(), its.ability(), cast.dimension(), cast.at(), cast.time());
    }

    /** "9:05". */
    public static String clock(int ticks) {
        int seconds = (Math.max(0, ticks) + 19) / 20;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    // =========================
    // What is saved: two lists on a player, kept through death
    // =========================

    private static CompoundTag entry(ServerPlayer player, String id, int ticks) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putLong("since", player.level().getGameTime());
        tag.putLong("until", ticks == FOREVER ? FOREVER : player.level().getGameTime() + ticks);
        return tag;
    }

    private static String id(CompoundTag tag) { return tag.getStringOr("id", ""); }
    private static long until(CompoundTag tag) { return tag.getLongOr("until", FOREVER); }

    private static int ticksLeft(Player player, CompoundTag tag) {
        return until(tag) == FOREVER ? FOREVER : (int) Math.clamp(until(tag) - player.level().getGameTime(), 0, Integer.MAX_VALUE);
    }

    private static boolean isLive(Player player, CompoundTag tag) {
        return until(tag) == FOREVER || until(tag) > player.level().getGameTime();
    }

    private static Kept kept(ServerPlayer player, CompoundTag tag) {
        return new Kept(id(tag), tag.getStringOr("source", ""), tag.getStringOr("from", ""), ticksLeft(player, tag));
    }

    private static List<CompoundTag> list(ServerPlayer player, String which) {
        ListTag saved = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getListOrEmpty(which);
        if (saved.isEmpty()) return List.of();
        List<CompoundTag> all = new ArrayList<>();
        for (int i = 0; i < saved.size(); i++) all.add(saved.getCompoundOrEmpty(i));
        return all;
    }

    private static @Nullable CompoundTag find(ServerPlayer player, String which, String id) {
        for (CompoundTag tag : list(player, which)) if (id(tag).equals(id)) return tag;
        return null;
    }

    private static void add(ServerPlayer player, String which, CompoundTag tag) {
        List<CompoundTag> all = new ArrayList<>(list(player, which));
        all.add(tag);
        save(player, which, all);
    }

    private static void remove(ServerPlayer player, String which, CompoundTag tag) {
        List<CompoundTag> all = new ArrayList<>(list(player, which));
        all.removeIf(one -> id(one).equals(id(tag)));
        save(player, which, all);
    }

    private static void save(ServerPlayer player, String which, List<CompoundTag> all) {
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        ListTag saved = new ListTag();
        saved.addAll(all);
        if (all.isEmpty()) kept.remove(which);
        else kept.put(which, saved);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    private static void tell(ServerPlayer player, CompoundTag tag, boolean kept) {
        Change change = new Change(player, kept(player, tag), kept);
        for (Consumer<Change> listener : LISTENERS) listener.accept(change);
    }

    // =========================
    // Loans end
    // =========================

    private static @Nullable ServerPlayer online(ServerPlayer near, String uuid) {
        return uuid.isEmpty() ? null : near.level().getServer().getPlayerList().getPlayer(UUID.fromString(uuid));
    }

    /** The other one ended it while this one was away. */
    private static boolean isBroken(CompoundTag tag, Map<UUID, Long> ended) {
        String other = tag.getStringOr("other", "");
        return !other.isEmpty() && ended.getOrDefault(UUID.fromString(other), Long.MIN_VALUE) >= tag.getLongOr("since", 0L);
    }

    private static void lose(ServerPlayer eater, Predicate<CompoundTag> which, String why) {
        for (CompoundTag tag : list(eater, KEPT)) {
            if (!which.test(tag)) continue;
            remove(eater, KEPT, tag);
            tell(eater, tag, false);
            AbilityCatalog.Power power = resolve(id(tag));
            if (power != null) eater.sendSystemMessage(Component.literal(AbilityCatalog.shortName(power) + why));
        }
    }

    /** What this player lost, and what they have: is any of it over. Called every second and when they join. */
    public static void settle(ServerPlayer player) {
        for (CompoundTag tag : list(player, LOST)) {
            boolean advanced = SoulCore.getSequence(player) < tag.getIntOr("sequence", 9) || !SoulCore.getPathway(player).equals(tag.getStringOr("pathway", ""));
            if (!advanced && !isBroken(tag, DIED) && isLive(player, tag)) continue;
            returned(player, id(tag));
            if (!advanced) continue;
            ServerPlayer eater = online(player, tag.getStringOr("other", ""));
            if (eater != null) lose(eater, one -> id(one).equals(id(tag)) && one.getStringOr("other", "").equals(player.getStringUUID()), " has gone back to its owner.");
            else ADVANCED.put(player.getUUID(), player.level().getGameTime());
        }
        lose(player, tag -> !isLive(player, tag) || isBroken(tag, ADVANCED), " has gone back to its owner.");
    }

    @SubscribeEvent
    public static void onDevouredServerTick(TickEvent.ServerTickEvent.Post event) {
        if (event.server().getTickCount() % 20 == 0) event.server().getPlayerList().getPlayers().forEach(Devoured::settle);
    }

    /** The one who ate it is dead: everyone has theirs back. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDevouredDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide() || dead.level().getServer() == null) return;
        String name = dead.getStringUUID();
        if (dead instanceof ServerPlayer player) {
            if (list(player, KEPT).stream().noneMatch(tag -> until(tag) != FOREVER)) return;
            lose(player, tag -> until(tag) != FOREVER, " has gone back to its owner.");
            DIED.put(dead.getUUID(), dead.level().getGameTime());
        }
        for (ServerPlayer victim : dead.level().getServer().getPlayerList().getPlayers())
            for (CompoundTag tag : list(victim, LOST)) if (tag.getStringOr("other", "").equals(name)) returned(victim, id(tag));
    }

    @SubscribeEvent
    public static void onDevouredLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) again(player);
    }

    @SubscribeEvent
    public static void onDevouredRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) again(player);
    }

    private static void again(ServerPlayer player) {
        settle(player);
        for (CompoundTag tag : list(player, LOST)) shut(player, tag);
    }

    @SubscribeEvent
    public static void onDevouredServerStopped(ServerStoppedEvent event) {
        DIED.clear();
        ADVANCED.clear();
    }
}
