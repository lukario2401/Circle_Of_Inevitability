package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The souls in The Hanged Man (the glove), per player: up to MAX_SOULS of them, SLOTS slots whose souls' powers are
 * on, and which slot R uses. The one place that changes them; every part of the glove goes through this API.
 * Saved in the glove's own per-player state (HangedMan.UNIQUENESS.state: persisted player data, so it survives
 * relogging and death) and sent to the player's client after every change (HangedManSoulsPacket, read on the client
 * from client/hanged_man/HangedManClientSouls).
 *
 *   HangedManSoul soul = HangedManSouls.capture(player, mob);      // a kill: its soul goes in (null: full, or no Beyonder)
 *   HangedManSouls.setSlot(player, 0, soul.id());                  // its power is on
 *   HangedManSouls.release(player, soul.id());                     // out as a servant (Hooks.summon makes it)
 *   HangedManSouls.recall(player, soul.id());                      // back in (Hooks.dismiss takes it away)
 *   HangedManSouls.lose(player, soul.id());                        // its servant died: the soul is gone
 *   for (HangedManSoul s : HangedManSouls.slotted(player)) ...     // the souls whose powers are on (one per mob type)
 *
 * A soul is named by its id (HangedManSoul.id): indices shift when one is lost, so packets and screens send ids.
 * Index overloads are there for tests and quick code.
 *
 * Kept here so the other parts never have to: a servant's death loses its soul, and every servant comes back in (its
 * soul kept) when its owner logs out, changes dimension or no longer carries the glove. The parts that make servants
 * and powers plug in through Hooks.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HangedManSouls {
    /** The most souls the glove holds. */
    public static final int MAX_SOULS = 33;
    /** Slots whose souls' powers are on at once. */
    public static final int SLOTS = 3;
    /** The most servants out at once (a soft cap: lower it to keep fights readable). */
    public static int MAX_OUT = MAX_SOULS;

    static final String SOULS = "hanged_man_souls", SLOT = "hanged_man_slot_", SELECTED = "hanged_man_selected",
            PICKS = "hanged_man_picks";
    /** How many abilities R can fire at once (picked with sneak + R). */
    public static final int MAX_PICKS = 3;

    /**
     * Where the other parts plug in (set once, in a static block or at join time). The defaults do nothing, so the core
     * works and is testable on its own.
     */
    public static final class Hooks {
        private Hooks() {}

        /**
         * Brings a soul out as a servant beside its owner and returns it (already in the world), or null if it could
         * not come out (no room, an unknown mob). Part 3 (the servants). The core records it and calls lose() when it
         * dies.
         */
        public static BiFunction<ServerPlayer, HangedManSoul, @Nullable Entity> summon = (player, soul) -> null;

        /** Takes a servant out of the world (recalled, owner gone). Part 3 may add a look; the default just removes it. */
        public static BiConsumer<ServerPlayer, Entity> dismiss = (player, servant) -> servant.discard();

        /** True if this soul's power is one you use with R (an active); false for a passive. Part 4 (the powers). */
        public static Predicate<HangedManSoul> isActive = soul -> false;

        /** Uses this soul's active power now; true if it went off. Part 4 (the powers). */
        public static BiPredicate<ServerPlayer, HangedManSoul> castActive = (player, soul) -> false;

        /**
         * R pressed (not sneaking). Part 3 sets this; the default uses the selected slot's power. True if something
         * happened.
         */
        public static BiPredicate<ServerPlayer, ServerLevel> pressR = (player, level) -> useSelected(player);

        /** Sneak + right-click with the glove: opens the soul screen. Part 3. */
        public static Consumer<ServerPlayer> openScreen = player -> {};

        /** A servant's mode changed (setGuard): true Guard, false Attack. Part 3 moves the servant that is out. */
        public static BiConsumer<ServerPlayer, HangedManSoul> guard = (player, soul) -> {};
    }

    /** servant entity id -> owner id, for every soul out now (rebuilt as souls go out; servants never outlive a login). */
    private static final Map<UUID, UUID> SERVANTS = new HashMap<>();

    private HangedManSouls() {}

    // =========================
    // Reading
    // =========================

    /** The glove's saved state for this player (never null). */
    static CompoundTag state(ServerPlayer player) {
        return HangedMan.UNIQUENESS.state(player);
    }

    /** Every soul in the glove, oldest first (a copy: change them through this API). */
    public static List<HangedManSoul> souls(ServerPlayer player) {
        ListTag list = state(player).getListOrEmpty(SOULS);
        List<HangedManSoul> souls = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            HangedManSoul soul = HangedManSoul.load(list.getCompoundOrEmpty(i));
            if (soul != null) souls.add(soul);
        }
        return souls;
    }

    /** How many souls the glove holds. */
    public static int count(ServerPlayer player) {
        return souls(player).size();
    }

    /** True if it holds MAX_SOULS and can take no more. */
    public static boolean full(ServerPlayer player) {
        return count(player) >= MAX_SOULS;
    }

    /** The soul at this index (oldest first), or null. */
    public static @Nullable HangedManSoul soul(ServerPlayer player, int index) {
        List<HangedManSoul> souls = souls(player);
        return index >= 0 && index < souls.size() ? souls.get(index) : null;
    }

    /** The soul with this id, or null. */
    public static @Nullable HangedManSoul soul(ServerPlayer player, @Nullable UUID id) {
        if (id == null) return null;
        for (HangedManSoul soul : souls(player)) if (soul.id().equals(id)) return soul;
        return null;
    }

    /** Where the soul with this id is in souls(player), or -1. */
    public static int indexOf(ServerPlayer player, @Nullable UUID id) {
        List<HangedManSoul> souls = souls(player);
        for (int i = 0; i < souls.size(); i++) if (souls.get(i).id().equals(id)) return i;
        return -1;
    }

    /** The souls out as servants now. */
    public static List<HangedManSoul> out(ServerPlayer player) {
        List<HangedManSoul> out = new ArrayList<>();
        for (HangedManSoul soul : souls(player)) if (soul.out()) out.add(soul);
        return out;
    }

    // ---------- slots

    /** The soul in each of the SLOTS slots (null: empty). A soul out as a servant still fills its slot. */
    public static @Nullable HangedManSoul[] slots(ServerPlayer player) {
        HangedManSoul[] slots = new HangedManSoul[SLOTS];
        CompoundTag state = state(player);
        for (int i = 0; i < SLOTS; i++) slots[i] = soul(player, HangedManSoul.uuid(state.getStringOr(SLOT + i, "")));
        return slots;
    }

    /** The soul in slot 'slot' (0..SLOTS-1), or null. */
    public static @Nullable HangedManSoul slot(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= SLOTS) return null;
        return soul(player, HangedManSoul.uuid(state(player).getStringOr(SLOT + slot, "")));
    }

    /**
     * The souls whose powers are on now, slot order, at most one per mob type (the same mob twice does not stack: the
     * first slot wins). Empty slots are skipped. The powers part ticks and casts from this.
     */
    public static List<HangedManSoul> slotted(ServerPlayer player) {
        List<HangedManSoul> on = new ArrayList<>();
        Set<String> types = new HashSet<>();
        for (HangedManSoul soul : slots(player)) if (soul != null && types.add(soul.type())) on.add(soul);
        return on;
    }

    /** True if this soul is in a slot. */
    public static boolean isSlotted(ServerPlayer player, UUID id) {
        CompoundTag state = state(player);
        for (int i = 0; i < SLOTS; i++) if (id.toString().equals(state.getStringOr(SLOT + i, ""))) return true;
        return false;
    }

    /** The slot R uses now (0..SLOTS-1). */
    public static int selected(ServerPlayer player) {
        return Math.clamp(state(player).getIntOr(SELECTED, 0), 0, SLOTS - 1);
    }

    /** The soul in the slot R uses now, or null. */
    public static @Nullable HangedManSoul selectedSoul(ServerPlayer player) {
        return slot(player, selected(player));
    }

    // =========================
    // Changing
    // =========================

    /**
     * True if 'mob' could give the glove its soul: a Beyonder mob (BeyonderMobs.isBeyonder; normal mobs have no soul to
     * take, luka 2026-12-18), no player, no summon or projection, nobody's servant.
     */
    public static boolean capturable(LivingEntity mob) {
        if (mob instanceof Player || !(mob instanceof Mob) || !BeyonderMobs.isBeyonder(mob)) return false;
        if (Marionette.isSummoned(mob) || Projection.is(mob) || Fallen.leavesNoBody(mob)) return false;
        return !SERVANTS.containsKey(mob.getUUID());
    }

    /**
     * Takes the soul of 'mob' (as it dies) into the player's glove. Returns the new soul, or null if the glove is full
     * or the mob cannot give one (capturable). No look or message: HangedManCapture adds those for a kill.
     */
    public static @Nullable HangedManSoul capture(ServerPlayer player, LivingEntity mob) {
        if (!capturable(mob) || full(player)) return null;
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        String name = mob.hasCustomName() && mob.getCustomName() != null ? mob.getCustomName().getString()
                : mob.getType().getDescription().getString();
        HangedManSoul soul = new HangedManSoul(UUID.randomUUID(), type, name, mob.getMaxHealth(), mob.isBaby(),
                java.util.Objects.requireNonNullElse(BeyonderMobs.pathway(mob), ""), BeyonderMobs.sequence(mob), HangedManSoul.State.IN, null, false, mob.level().getGameTime(), body(mob));
        List<HangedManSoul> souls = souls(player);
        souls.add(soul);
        save(player, souls);
        return soul;
    }

    /**
     * Brings this soul out as a servant (Hooks.summon makes it). False if it is not in the glove, already out, too
     * many are out (MAX_OUT) or it could not come out.
     */
    public static boolean release(ServerPlayer player, UUID id) {
        HangedManSoul soul = soul(player, id);
        if (soul == null || !soul.in() || out(player).size() >= MAX_OUT) return false;
        Entity servant;
        try {
            servant = Hooks.summon.apply(player, soul);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("The Hanged Man could not bring out {}", soul.type(), e);
            servant = null;
        }
        if (servant == null) return false;
        SERVANTS.put(servant.getUUID(), player.getUUID());
        replace(player, soul.releasedAs(servant.getUUID()));
        return true;
    }

    /** release by index. */
    public static boolean release(ServerPlayer player, int index) {
        HangedManSoul soul = soul(player, index);
        return soul != null && release(player, soul.id());
    }

    /** Sends this servant back into the glove (Hooks.dismiss takes it away); its soul is kept. False if it was not out. */
    public static boolean recall(ServerPlayer player, UUID id) {
        HangedManSoul soul = soul(player, id);
        if (soul == null || !soul.out()) return false;
        Entity servant = servant(player, soul);
        if (soul.servant() != null) SERVANTS.remove(soul.servant());
        if (servant != null) {
            try {
                Hooks.dismiss.accept(player, servant);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("The Hanged Man could not dismiss {}", soul.type(), e);
                servant.discard();
            }
            if (!servant.isRemoved()) servant.discard();
        }
        replace(player, soul.recalled());
        return true;
    }

    /**
     * Its servant is already gone without dying (part 3 recalled or faded it): the soul is back inside the glove.
     * Nothing is dismissed. False if it was not out.
     */
    public static boolean back(ServerPlayer player, UUID id) {
        HangedManSoul soul = soul(player, id);
        if (soul == null || !soul.out()) return false;
        if (soul.servant() != null) SERVANTS.remove(soul.servant());
        replace(player, soul.recalled());
        return true;
    }

    /** recall by index. */
    public static boolean recall(ServerPlayer player, int index) {
        HangedManSoul soul = soul(player, index);
        return soul != null && recall(player, soul.id());
    }

    /** Every servant back in. Returns how many came back. */
    public static int recallAll(ServerPlayer player) {
        int back = 0;
        for (HangedManSoul soul : out(player)) if (recall(player, soul.id())) back++;
        return back;
    }

    /**
     * The soul is lost (its servant died): it leaves the glove and its slot, its power and servant are gone for good, and
     * the player is told "<name>'s soul is lost". Returns the lost copy (state LOST), or null if there was no such soul.
     */
    public static @Nullable HangedManSoul lose(ServerPlayer player, UUID id) {
        return lose(player, id, true);
    }

    /** As lose(player, id), with the chat line only if 'say' (false when the servant's own death already said it). */
    public static @Nullable HangedManSoul lose(ServerPlayer player, UUID id, boolean say) {
        List<HangedManSoul> souls = souls(player);
        HangedManSoul found = null;
        for (int i = 0; i < souls.size(); i++)
            if (souls.get(i).id().equals(id)) {
                found = souls.remove(i);
                break;
            }
        if (found == null) return null;
        if (found.servant() != null) SERVANTS.remove(found.servant());
        CompoundTag state = state(player);
        for (int i = 0; i < SLOTS; i++)
            if (id.toString().equals(state.getStringOr(SLOT + i, ""))) state.remove(SLOT + i);
        save(player, souls);
        if (say) player.sendSystemMessage(Component.literal(found.name() + "'s soul is lost.").withStyle(ChatFormatting.DARK_AQUA));
        return found.lost();
    }

    /**
     * Discards a stored soul (luka, 2026-12-18): a servant out comes back first, then the soul leaves the glove and its
     * slots for good and its Beyonder characteristic (its Pathway and Sequence) goes into the player's inventory, or
     * drops at their feet when it is full. Returns the characteristic given (EMPTY for a soul with no Pathway), or
     * null if there is no such soul.
     */
    public static net.minecraft.world.item.@Nullable ItemStack discard(ServerPlayer player, UUID id) {
        HangedManSoul soul = soul(player, id);
        if (soul == null) return null;
        if (soul.out()) recall(player, id);
        lose(player, id, false);
        net.minecraft.world.item.ItemStack stack = soul.pathway().isEmpty() ? net.minecraft.world.item.ItemStack.EMPTY
                : net.lukario.circleofinevitability.item.BeyonderCharacteristicItem.of(soul.pathway(), soul.sequence());
        if (!stack.isEmpty() && !player.getInventory().add(stack.copy())) player.drop(stack.copy(), false);
        player.sendSystemMessage(Component.literal(stack.isEmpty()
                ? "You let " + soul.name() + "'s soul go."
                : "You let " + soul.name() + "'s soul go. Its " + soul.pathway() + " Sequence " + soul.sequence()
                        + " characteristic is yours.").withStyle(ChatFormatting.DARK_AQUA));
        sync(player);
        return stack;
    }

    /** lose by index. */
    public static @Nullable HangedManSoul lose(ServerPlayer player, int index) {
        HangedManSoul soul = soul(player, index);
        return soul == null ? null : lose(player, soul.id());
    }

    /**
     * Puts this soul in slot 'slot' (0..SLOTS-1); a null id empties it. The same soul may fill several slots. False if the slot or the soul does not exist.
     */
    public static boolean setSlot(ServerPlayer player, int slot, @Nullable UUID id) {
        if (slot < 0 || slot >= SLOTS) return false;
        CompoundTag state = state(player);
        if (id == null) {
            state.remove(SLOT + slot);
        } else {
            if (soul(player, id) == null) return false;
            if (id.toString().equals(state.getStringOr(SLOT + slot, ""))) return true;    // already there: keep its pick
            state.putString(SLOT + slot, id.toString());                             // one soul may fill several slots
        }
        sync(player);
        return true;
    }

    /** setSlot by soul index (-1 empties it). */
    public static boolean setSlot(ServerPlayer player, int slot, int index) {
        if (index < 0) return setSlot(player, slot, (UUID) null);
        HangedManSoul soul = soul(player, index);
        return soul != null && setSlot(player, slot, soul.id());
    }

    /** Empties slot 'slot'. */
    public static boolean clearSlot(ServerPlayer player, int slot) {
        return setSlot(player, slot, (UUID) null);
    }

    /** Makes 'slot' the one R uses. */
    public static void select(ServerPlayer player, int slot) {
        state(player).putInt(SELECTED, Math.clamp(slot, 0, SLOTS - 1));
        sync(player);
    }

    /** One ability picked in the sneak + R list: a slotted soul and one of its abilities, by its AbilityCatalog id. */
    public record Pick(UUID soul, String ability) {}

    /**
     * The abilities R fires together (luka, 2026-12-18: "you use R and every selected ability fires"), at most
     * MAX_PICKS, in the order they were picked. Picks whose soul left every slot are left out.
     */
    public static List<Pick> picks(ServerPlayer player) {
        List<Pick> picks = new ArrayList<>();
        ListTag list = state(player).getListOrEmpty(PICKS);
        for (int i = 0; i < list.size() && picks.size() < MAX_PICKS; i++) {
            CompoundTag tag = list.getCompoundOrEmpty(i);
            UUID id = HangedManSoul.uuid(tag.getStringOr("soul", ""));
            String ability = tag.getStringOr("ability", "");
            if (id != null && !ability.isEmpty() && isSlotted(player, id)) picks.add(new Pick(id, ability));
        }
        return picks;
    }

    /** Sets the abilities R fires (the first MAX_PICKS; duplicates once). */
    public static void setPicks(ServerPlayer player, List<Pick> picks) {
        ListTag list = new ListTag();
        Set<Pick> seen = new HashSet<>();
        for (Pick pick : picks) {
            if (pick == null || pick.soul() == null || pick.ability() == null || !seen.add(pick)) continue;
            if (list.size() >= MAX_PICKS) break;
            CompoundTag tag = new CompoundTag();
            tag.putString("soul", pick.soul().toString());
            tag.putString("ability", pick.ability());
            list.add(tag);
        }
        state(player).put(PICKS, list);
        sync(player);
    }

    /** Bit i set: slot i holds a soul with a picked ability (the HUD and the soul screen mark those). */
    public static int pickedSlots(ServerPlayer player) {
        Set<UUID> souls = new HashSet<>();
        for (Pick pick : picks(player)) souls.add(pick.soul());
        HangedManSoul[] slots = slots(player);
        int mask = 0;
        for (int i = 0; i < slots.length; i++) if (slots[i] != null && souls.contains(slots[i].id())) mask |= 1 << i;
        return mask;
    }

    /** R moves on to the next slot (wrapping round). Returns the slot it is on now. */
    public static int selectNext(ServerPlayer player) {
        int next = (selected(player) + 1) % SLOTS;
        select(player, next);
        return next;
    }

    /** Puts a servant in Guard mode (true: stays by you) or Attack mode (false: hunts). False if there is no such soul. */
    public static boolean setGuard(ServerPlayer player, UUID id, boolean guard) {
        HangedManSoul soul = soul(player, id);
        if (soul == null) return false;
        HangedManSoul changed = soul.guarding(guard);
        replace(player, changed);
        if (changed.out()) {
            try {
                Hooks.guard.accept(player, changed);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("The Hanged Man could not change {}'s mode", soul.type(), e);
            }
        }
        return true;
    }

    /**
     * Uses the selected slot's power (R): its active power through Hooks.castActive. False (with a short message) if the
     * slot is empty or its power is a passive.
     */
    public static boolean useSelected(ServerPlayer player) {
        HangedManSoul soul = selectedSoul(player);
        if (soul == null) {
            player.sendOverlayMessage(Component.literal("Slot " + (selected(player) + 1) + " of The Hanged Man is empty."));
            return false;
        }
        if (!Hooks.isActive.test(soul)) {
            player.sendOverlayMessage(Component.literal(soul.name() + "'s power works by itself."));
            return false;
        }
        try {
            return Hooks.castActive.test(player, soul);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("The Hanged Man: {}'s power failed", soul.type(), e);
            return false;
        }
    }

    /** Forgets every soul and slot of this player's (servants are dismissed first). For tests and commands. */
    public static void clear(ServerPlayer player) {
        recallAll(player);
        CompoundTag state = state(player);
        state.remove(SOULS);
        for (int i = 0; i < SLOTS; i++) state.remove(SLOT + i);
        state.remove(SELECTED);
        sync(player);
    }

    // =========================
    // Servants
    // =========================

    /** The servant this soul is out as, if it is in the player's world now. */
    public static @Nullable Entity servant(ServerPlayer player, HangedManSoul soul) {
        if (soul.servant() == null || !(player.level() instanceof ServerLevel level)) return null;
        return level.getEntity(soul.servant());
    }

    /** The id of the player whose glove 'entity' is a servant of, or null. */
    public static @Nullable UUID ownerOf(Entity entity) {
        return SERVANTS.get(entity.getUUID());
    }

    /** True if 'entity' is a Hanged Man servant (anyone's). */
    public static boolean isServant(Entity entity) {
        return SERVANTS.containsKey(entity.getUUID());
    }

    /** The soul 'entity' is a servant of, or null. */
    public static @Nullable HangedManSoul soulOf(ServerPlayer owner, Entity entity) {
        for (HangedManSoul soul : souls(owner)) if (entity.getUUID().equals(soul.servant())) return soul;
        return null;
    }

    // =========================
    // Saving and the client
    // =========================

    private static void replace(ServerPlayer player, HangedManSoul changed) {
        List<HangedManSoul> souls = souls(player);
        for (int i = 0; i < souls.size(); i++) if (souls.get(i).id().equals(changed.id())) souls.set(i, changed);
        save(player, souls);
    }

    private static void save(ServerPlayer player, List<HangedManSoul> souls) {
        ListTag list = new ListTag();
        for (HangedManSoul soul : souls) list.add(soul.save());
        state(player).put(SOULS, list);
        sync(player);
    }

    /** Sends the player's souls, slots and selected slot to their client (after every change; on login). */
    public static void sync(ServerPlayer player) {
        if (player.connection == null) return;                                   // a test player without a client
        try {
            PacketHandler.sendToPlayer(HangedManSoulsPacket.of(souls(player), slots(player), pickedSlots(player)), player);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.warn("The Hanged Man could not sync souls to {}", player.getName().getString(), e);
        }
    }

    /** The mob as it was (Entity.saveWithoutId), minus what only mattered where and how it died. */
    private static CompoundTag body(LivingEntity mob) {
        try {
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, mob.level().registryAccess());
            mob.saveWithoutId(out);
            CompoundTag tag = out.buildResult();
            for (String gone : new String[]{"UUID", "Pos", "Motion", "Rotation", "Health", "DeathTime", "HurtTime",
                    "HurtByTimestamp", "Fire", "FallDistance", "fall_distance", "active_effects", "Brain", "Leash", "leash"})
                tag.remove(gone);
            return tag;
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.warn("The Hanged Man could not save the body of {}", mob.getType(), e);
            return new CompoundTag();
        }
    }

    // =========================
    // Events: servants never outlive a login, a world or the glove; a servant's death loses its soul
    // =========================

    @SubscribeEvent
    public static void onHangedManLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // servants do not survive a logout or a restart: whatever was saved as out is back in
        List<HangedManSoul> souls = souls(player);
        boolean changed = false;
        for (int i = 0; i < souls.size(); i++)
            if (souls.get(i).out()) {
                souls.set(i, souls.get(i).recalled());
                changed = true;
            }
        if (changed) save(player, souls);
        else sync(player);
    }

    @SubscribeEvent
    public static void onHangedManLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) recallAll(player);
    }

    @SubscribeEvent
    public static void onHangedManDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            recallAll(player);
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onHangedManRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    /**
     * A servant died: its soul is lost (with the chat line). LOWEST: whatever cheats death has had its say.
     * HangedManServants only adds the look.
     */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHangedManServantDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        UUID owner = SERVANTS.get(dead.getUUID());
        if (owner == null || dead.getHealth() > 0f) return;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        SERVANTS.remove(dead.getUUID());
        if (player == null) return;
        HangedManSoul soul = soulOf(player, dead);
        if (soul != null) lose(player, soul.id());
    }

    /** Once a second: an owner who no longer carries the glove gets every servant back in. */
    @SubscribeEvent
    public static void onHangedManServerTick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer server = event.server();
        if (server.getTickCount() % 20 != 0 || SERVANTS.isEmpty()) return;
        for (UUID owner : new HashSet<>(SERVANTS.values())) {
            ServerPlayer player = server.getPlayerList().getPlayer(owner);
            if (player == null) {
                SERVANTS.values().removeIf(owner::equals);
                continue;
            }
            if (!HangedMan.carries(player)) recallAll(player);
        }
    }
}
