package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Door unsealed (door-unsealed/CONTRACT.md, part 1: the core). docs/SEALED_ARTIFACTS.md describes it for players.
 *
 * The sealed key stays exactly as it was. Unsealed, it takes one of two forms, swapped from the first rows of its list
 * (sneak + R), the way the Justiciar's form row turns its sword into a book:
 *   KEY    the key in your hand, built for damage (DoorKeyStats, DoorThrust, DoorAmbush, DoorSharpenedMemory, DoorSwap,
 *          DoorRevolving)
 *   PANTS  the Leggings of the Threshold, worn in the leggings slot, built for defence (DoorPantsStats, DoorSlipped,
 *          DoorSteadySpirit, DoorReturnToSender, DoorLastExit, DoorFracture)
 * In both: Seal Away (DoorSeal) and the random debuffs (DoorDebuffs). Downsides grow by downsideScale while unsealed
 * (DoorWatcher, DoorLostCoordinates, DoorWildCasting).
 *
 * How it is unsealed. Nothing outside you holds the Door shut: its seal is your own restraint. The list of a sealed key
 * starts with "Unseal it: the Key" and "Unseal it: the Leggings"; an unsealed one with "Change into the other form"
 * and "Seal it again". Every change takes SWAP_TICKS (1.5 s: the key turns in a lock that is not there) in which you
 * cannot attack, block or cast; then the key is in its new form. Breaking the seal is noticed: the stars' attention
 * on you jumps by UNSEAL_ATTENTION (DoorWatcher), and from then on the four downsides bite harder (DOWNSIDE_SCALE).
 * Whoever the Door's price spares (DoorUniqueness.exempt: the Unshadowed helmet, creative) changes form at once.
 *
 * The form is kept on the key's own stack (custom data FORM_TAG), so it goes wherever the key goes. The leggings are
 * the same stack, made wearable (DataComponents.EQUIPPABLE, asset door_leggings) and moved into the leggings slot; your
 * old leggings take the key's place. Taken off, the leggings sleep: form(player) reads SEALED until they are worn
 * again or changed back into the key. The item model reads custom_model_data flags 0 (the unsealed key) and 1 (the
 * leggings); the worn 3-D leggings come from tools/model_gen/door_unsealed/leggings.py.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorUnsealed {

    public enum Form {
        SEALED("Sealed Key", "the sealed key", DoorUniqueness.STARLIGHT_RGB),
        KEY("Unsealed Key", "the key", 0xF2F6FF),
        PANTS("Leggings of the Threshold", "the leggings", 0x8E9BFF);

        private final String title, shortName;
        private final int rgb;

        Form(String title, String shortName, int rgb) {
            this.title = title;
            this.shortName = shortName;
            this.rgb = rgb;
        }

        /** "Unsealed Key". */
        public String title() { return title; }

        /** "the key", for sentences. */
        public String shortName() { return shortName; }

        public int rgb() { return rgb; }

        public Component label() {
            return Component.literal(title).withStyle(s -> s.withColor(TextColor.fromRgb(rgb)));
        }

        static Form of(int ordinal) {
            Form[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : SEALED;
        }
    }

    // ---------- numbers

    /** The strength of every Door downside while unsealed (1.0 sealed): DoorWatcher, DoorLostCoordinates, DoorWildCasting. */
    public static final float DOWNSIDE_SCALE = 1.5f;
    /** Ticks a change of form takes: no attacks, no blocking and no casts meanwhile. */
    public static final int SWAP_TICKS = 30;
    /** Ticks after a change before the next one can start (so a double click never turns it twice). */
    public static final int SWAP_GAP = 10;
    /** Attention the stars pay when the seal is broken (DoorWatcher, 0..100). */
    public static final float UNSEAL_ATTENTION = 15f;

    // ---------- the R entries core makes for parts that give only a cast (DoorAmbush, DoorSwap)

    /** Ambush Door (DoorAmbush): out of a door at a creature's back, your next blow doubled. Key form only. */
    public static final UniquePower AMBUSH_DOOR = UniquePower.of("door/unsealed/ambush_door", "Ambush Door", "door/ambush_door", 4, 0,
            "Aim at a creature up to " + (int) DoorAmbush.REACH + " blocks away: a door snaps shut on you and you step out of another right at its back. "
                    + "Your next blow within " + DoorAmbush.ARMED_TICKS / 20 + " s lands twice as hard. Key form only."
                    + DoorRests.text(DoorAmbush.REST, "open again"),
            (player, level) -> DoorAmbush.cast(player));

    /** Swap Places (DoorSwap): you and the creature you look at trade places through two doors. Key form only. */
    public static final UniquePower SWAP_PLACES = UniquePower.of("door/unsealed/swap_places", "Swap Places", "door/swap_places", 4, 0,
            "Aim at a creature up to " + (int) DoorSwap.REACH + " blocks away: a door opens where each of you stands, and you trade places. "
                    + "Friend or foe; a mob comes out muddled. Key form only." + DoorRests.text(DoorSwap.REST, "swap again"),
            (player, level) -> DoorSwap.cast(player));

    /** Seal Away (DoorSeal): a door opens behind the mob you look at and takes it. Both unsealed forms; its wait is DoorSeal's. */
    public static final UniquePower SEAL_AWAY = UniquePower.of("door/unsealed/seal_away", "Seal Away", "door/seal_away", 4, 0,
            "Turn the key on the mob you look at, up to " + (int) DoorSeal.RANGE + " blocks away: a door opens behind it, takes it and shuts. In the key form the door is a cell "
                    + "that wears it down and gives you its body if it dies there; in the leggings it is a shelter that keeps it out "
                    + "longer and hardens you while anything is sealed. Up to " + DoorSeal.MAX_SEALED + " at once. Unsealed only."
                    + DoorRests.text(DoorSeal.COOLDOWN, "seal again"),
            (player, level) -> DoorSeal.cast(player));

    /** The leggings' look when worn (assets/.../equipment/door_leggings.json). */
    public static final ResourceKey<EquipmentAsset> LEGGINGS_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID,
            Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "door_leggings"));

    /** On the key's stack (custom data): the form it is in, and the change under way (to which form, until when). */
    static final String FORM_TAG = "door_form", SWAP_TO = "door_swap_to", SWAP_UNTIL = "door_swap_until";
    /** In the player's Door state: when the next change may start, the pick kept for each form. */
    static final String FORM_READY = "door_form_ready", PICK = "door_pick_";

    /** The R entries that answer only in some forms (by UniquePower id); every other entry answers in every form. */
    private static final Map<String, Set<Form>> ONLY = new HashMap<>();
    /** Players with a change under way (server side). */
    private static final Set<UUID> CHANGING = new HashSet<>();

    static {
        // While the key turns: no blows and no shield (or any other use of an item), held as a root would hold them,
        // without a root's timer or ring. Root.has answers for the client's swing as well as the server's damage.
        Root.addHold((entity, restriction) -> (restriction == RootRestriction.ATTACK || restriction == RootRestriction.USE_ITEMS)
                && entity instanceof Player p && swapping(p));
    }

    private DoorUnsealed() {}

    // =====================================================================================
    // The contract
    // =====================================================================================

    /**
     * The form this player's key is in. A key in the leggings form counts only while worn in the leggings slot: taken
     * off, the leggings sleep, and the Door counts as sealed until they are worn again or changed back into the key.
     */
    public static Form form(Player p) {
        ItemStack key = keyStack(p);
        if (key.isEmpty()) return Form.SEALED;
        Form form = form(key);
        if (form == Form.PANTS && p.getItemBySlot(EquipmentSlot.LEGS) != key) return Form.SEALED;
        return form;
    }

    /** True while the Door is unsealed (form != SEALED). */
    public static boolean unsealed(Player p) {
        return form(p) != Form.SEALED;
    }

    /** True during the 1.5 s change of form: no attacks, no blocking, no casts. Readable on the client too (the stack syncs). */
    public static boolean swapping(Player p) {
        ItemStack key = keyStack(p);
        return !key.isEmpty() && Timers.of(key, p.level()).active(SWAP_UNTIL);
    }

    /** 1.0 sealed; DOWNSIDE_SCALE (1.5) unsealed: the stars notice faster, doors miss more, random casts come more often. */
    public static float downsideScale(Player p) {
        return p != null && unsealed(p) ? DOWNSIDE_SCALE : 1f;
    }

    // =====================================================================================
    // The key's stack
    // =====================================================================================

    /** The form saved on this stack (SEALED for anything else). */
    public static Form form(ItemStack stack) {
        return DoorUniqueness.isKey(stack) ? Form.of(tag(stack).getIntOr(FORM_TAG, 0)) : Form.SEALED;
    }

    /** This player's key: worn as leggings first, then the hands, then the inventory, then the cursor. EMPTY: none. */
    public static ItemStack keyStack(Player p) {
        if (p == null) return ItemStack.EMPTY;
        ItemStack legs = p.getItemBySlot(EquipmentSlot.LEGS);
        if (DoorUniqueness.isKey(legs)) return legs;
        if (DoorUniqueness.isKey(p.getMainHandItem())) return p.getMainHandItem();
        if (DoorUniqueness.isKey(p.getOffhandItem())) return p.getOffhandItem();
        Inventory inventory = p.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (DoorUniqueness.isKey(inventory.getItem(i))) return inventory.getItem(i);
        if (p.containerMenu != null && DoorUniqueness.isKey(p.containerMenu.getCarried())) return p.containerMenu.getCarried();
        return ItemStack.EMPTY;
    }

    /**
     * Puts this stack in a form, at once and in place: the saved form, the model flags (0 the unsealed key, 1 the
     * leggings) and whether it can be worn as leggings. Any change under way is forgotten. Moves nothing.
     */
    public static void setForm(ItemStack stack, Form form) {
        if (!DoorUniqueness.isKey(stack)) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> {
            t.putInt(FORM_TAG, form.ordinal());
            t.remove(SWAP_TO);
            t.remove(SWAP_UNTIL);
        });
        if (form == Form.SEALED) stack.remove(DataComponents.CUSTOM_MODEL_DATA);
        else stack.set(DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(), List.of(form == Form.KEY, form == Form.PANTS), List.of(), List.of()));
        // Its name follows its form (lang: item.circle_of_inevitability.door_uniqueness.key / .leggings).
        if (form == Form.SEALED) stack.remove(DataComponents.ITEM_NAME);
        else stack.set(DataComponents.ITEM_NAME, Component.translatable("item.circle_of_inevitability.door_uniqueness."
                + (form == Form.KEY ? "key" : "leggings")));
        if (form == Form.PANTS) stack.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.LEGS)
                .setAsset(LEGGINGS_ASSET).setEquipSound(SoundEvents.ARMOR_EQUIP_NETHERITE).build());
        else stack.remove(DataComponents.EQUIPPABLE);
    }

    static CompoundTag tag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    private static Form swapTarget(ItemStack stack) {
        return Form.of(tag(stack).getIntOr(SWAP_TO, 0));
    }

    // =====================================================================================
    // Changing form
    // =====================================================================================

    /** Why 'p' cannot start changing into 'to' now, or null if they can. */
    public static Component cannotChange(ServerPlayer p, Form to) {
        ItemStack key = keyStack(p);
        if (key.isEmpty()) return Component.literal("You carry no Door to unseal.");
        if (swapping(p) || CHANGING.contains(p.getUUID())) return Component.literal("The key is still turning.");
        if (p.containerMenu != null && p.containerMenu.getCarried() == key)
            return Component.literal("Put the key down in your inventory first.");
        long ready = DoorUniqueness.UNIQUENESS.state(p).getLongOr(FORM_READY, 0L);
        if (ready > p.level().getGameTime()) return Component.literal("The key is still settling.");
        Form from = form(key);
        boolean worn = p.getItemBySlot(EquipmentSlot.LEGS) == key;
        if (from == to && !(to == Form.PANTS && !worn)) return Component.literal("It is already " + to.shortName() + ".");
        return null;
    }

    /**
     * Starts changing this player's key into 'to' (the form rows of its list). Takes SWAP_TICKS, or no time at all for
     * whoever the price spares. Returns false (with a message) if it cannot start now.
     */
    public static boolean change(ServerPlayer p, Form to) {
        Component refusal = cannotChange(p, to);
        if (refusal != null) {
            p.sendOverlayMessage(refusal.copy().withStyle(ChatFormatting.GRAY));
            return false;
        }
        ItemStack key = keyStack(p);
        Form from = form(key);
        if (from == to) {                                           // the leggings, taken off: put them back on
            finish(p, key, to);
            return true;
        }
        if (p.isUsingItem()) p.stopUsingItem();                     // a raised shield comes down
        if (DoorUniqueness.exempt(p) || SWAP_TICKS <= 0) {
            finish(p, key, to);
            return true;
        }
        long until = p.level().getGameTime() + SWAP_TICKS;
        CustomData.update(DataComponents.CUSTOM_DATA, key, t -> {
            t.putInt(SWAP_TO, to.ordinal());
            t.putLong(SWAP_UNTIL, until);
        });
        CHANGING.add(p.getUUID());
        p.sendOverlayMessage(Component.literal(from == Form.SEALED ? "The key turns in a lock that is not there..."
                        : "The key turns...").withStyle(s -> s.withColor(TextColor.fromRgb(to.rgb()))));
        if (p.level() instanceof ServerLevel sl) {
            Spells.sound(sl, p.position(), SoundEvents.WOODEN_DOOR_OPEN, .8f, .55f);
            Spells.sound(sl, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1f, from == Form.SEALED ? .6f : 1.1f);
        }
        return true;
    }

    /** Ends a change now: the form, the move into or out of the leggings slot, the picks, the look and the sound. */
    private static void finish(ServerPlayer p, ItemStack key, Form to) {
        CHANGING.remove(p.getUUID());
        Form from = form(key);
        boolean worn = p.getItemBySlot(EquipmentSlot.LEGS) == key;
        ItemStack now = key;
        if (to == Form.PANTS && !worn) {
            now = key.copy();
            setForm(now, Form.PANTS);
            ItemStack old = p.getItemBySlot(EquipmentSlot.LEGS).copy();
            int slot = slotOf(p, key);
            if (slot >= 0) p.getInventory().setItem(slot, ItemStack.EMPTY);
            else if (p.getOffhandItem() == key) p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.LEGS, now);
            if (!old.isEmpty()) {                                   // your old leggings take the key's place
                if (slot >= 0 && p.getInventory().getItem(slot).isEmpty()) p.getInventory().setItem(slot, old);
                else if (!p.getInventory().add(old)) p.drop(old, false);
            }
        } else if (to != Form.PANTS && worn) {
            now = key.copy();
            setForm(now, to);
            p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            if (p.getMainHandItem().isEmpty()) p.setItemInHand(InteractionHand.MAIN_HAND, now);
            else if (!p.getInventory().add(now)) p.drop(now, false);
        } else {
            setForm(key, to);
        }
        p.getInventory().setChanged();
        CompoundTag state = DoorUniqueness.UNIQUENESS.state(p);
        state.putLong(FORM_READY, p.level().getGameTime() + SWAP_GAP);
        restorePick(p, to);
        if (from == to) {
            p.sendOverlayMessage(Component.literal("You put the Leggings of the Threshold back on.").withStyle(s -> s.withColor(TextColor.fromRgb(to.rgb()))));
            return;
        }
        if (to == Form.SEALED) DoorSeal.releaseAll(p);                     // every door it shut opens again
        // The seal breaks: the stars look up (their attention, kept with the rest of the Door's state).
        if (from == Form.SEALED && !DoorUniqueness.exempt(p)) DoorWatcher.gain(state, UNSEAL_ATTENTION);
        Component message = switch (to) {
            case SEALED -> Component.literal("You seal the Door again. Its doors close, and the stars look away a little.");
            case KEY -> Component.literal(from == Form.SEALED
                    ? "The seal breaks. The key burns with starlight, and something beyond the stars turns to look."
                    : "The leggings fold back into the key.");
            case PANTS -> Component.literal(from == Form.SEALED
                    ? "The seal breaks. The key opens round you into the Leggings of the Threshold, and something beyond the stars turns to look."
                    : "The key opens round you into the Leggings of the Threshold.");
        };
        p.sendSystemMessage(message.copy().withStyle(s -> s.withColor(TextColor.fromRgb(to.rgb()))));
        p.sendOverlayMessage(Component.literal(DoorUniqueness.UNIQUENESS.name() + ": ").append(to.label()));
        if (p.level() instanceof ServerLevel sl) burst(sl, p, from, to);
    }

    /** The inventory slot holding exactly this stack (equipment slots included), or -1. */
    private static int slotOf(Player p, ItemStack stack) {
        Inventory inventory = p.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i) == stack) return i;
        return -1;
    }

    /** Drops a change under way (death, logging out, the key gone): the key stays in the form it was. */
    private static void abort(Player p) {
        CHANGING.remove(p.getUUID());
        ItemStack key = keyStack(p);
        if (!key.isEmpty() && tag(key).contains(SWAP_UNTIL))
            CustomData.update(DataComponents.CUSTOM_DATA, key, t -> {
                t.remove(SWAP_TO);
                t.remove(SWAP_UNTIL);
            });
    }

    // =====================================================================================
    // The key's list (Uniqueness.picker) and what it refuses (Uniqueness.guard)
    // =====================================================================================

    /** Says that this R entry answers only in these forms (the parts' entries: Ambush Door in the key form...). */
    public static UniquePower only(UniquePower power, Form... forms) {
        ONLY.put(power.id(), forms.length == 0 ? EnumSet.noneOf(Form.class) : EnumSet.of(forms[0], forms));
        return power;
    }

    /** True if this R entry answers in 'form'. */
    public static boolean answersIn(UniquePower power, Form form) {
        Set<Form> only = ONLY.get(power.id());
        return only == null || only.contains(form);
    }

    /** "the key form only", "the key and the leggings" for a list row, or "" for an entry of every form. */
    static String onlyText(UniquePower power) {
        Set<Form> only = ONLY.get(power.id());
        if (only == null) return "";
        boolean key = only.contains(Form.KEY), pants = only.contains(Form.PANTS);
        if (key && pants) return "unsealed only";
        if (key) return "the key form only";
        if (pants) return "the leggings only";
        return "sealed only";
    }

    /**
     * Uniqueness.guard: no cast while the key turns, and an entry of another form waits for its form. Asked for every
     * cast from R or the key in hand, the exempt's too.
     */
    static Component refusal(ServerPlayer p, UniquePower power) {
        if (swapping(p) || CHANGING.contains(p.getUUID())) return Component.literal("The key is still turning: nothing answers until it stops.");
        Form form = form(p);
        if (answersIn(power, form)) return null;
        ItemStack key = keyStack(p);
        if (form(key) == Form.PANTS && form == Form.SEALED)
            return Component.literal("The leggings sleep while you do not wear them.");
        return Component.literal(power.name() + " answers only " + switch (onlyText(power)) {
            case "unsealed only" -> "once the Door is unsealed.";
            case "the key form only" -> "in the key form.";
            case "the leggings only" -> "while you wear the leggings.";
            default -> "while the Door is sealed.";
        });
    }

    /**
     * Uniqueness.picker: the key's list. First the form rows (unseal it into the key or the leggings; change into the
     * other form; seal it again), then every R entry, those of other forms greyed out, then every seen ability. Each
     * form keeps its own pick.
     */
    static void openList(ServerPlayer p, ItemStack used) {
        Uniqueness u = DoorUniqueness.UNIQUENESS;
        ItemStack key = DoorUniqueness.isKey(used) ? used : keyStack(p);
        Form stackForm = form(key);
        Form form = form(p);
        boolean changing = swapping(p) || CHANGING.contains(p.getUUID());
        boolean sleeping = stackForm == Form.PANTS && form == Form.SEALED;
        List<Form> targets = new ArrayList<>();
        switch (stackForm) {
            case SEALED -> { targets.add(Form.KEY); targets.add(Form.PANTS); }
            case KEY -> { targets.add(Form.PANTS); targets.add(Form.SEALED); }
            case PANTS -> {
                if (sleeping) targets.add(Form.PANTS);                  // put them back on
                targets.add(Form.KEY);
                targets.add(Form.SEALED);
            }
        }
        List<UniquePower> powers = u.powers(p);
        UniquePower selected = u.selected(p);
        String seconds = String.format(java.util.Locale.ROOT, "%.1f s", SWAP_TICKS / 20f);
        AbilityList list = AbilityList.create(u.id() + "_select")
                .title(u.name() + " · " + (sleeping ? "the leggings, taken off" : stackForm.title()) + " · pick what R casts")
                .hint(changing ? "The key is turning: wait until it stops." : u.noMeterHint());
        for (Form to : targets) {
            String name, detail, description, icon;
            if (sleeping && to == Form.PANTS) {
                name = "Put the leggings back on";
                detail = "wear them again";
                description = "Moves the Leggings of the Threshold back into your leggings slot.";
                icon = "door/leggings";
            } else if (stackForm == Form.SEALED) {
                name = to == Form.KEY ? "Unseal it: the Key" : "Unseal it: the Leggings";
                detail = "breaks the seal · " + seconds + " to turn · the price grows";
                description = (to == Form.KEY
                        ? "The key in your hand, built for damage: harder, faster blows, doors behind your foes and the powers it saw sharpened. "
                        : "The key opens round you into leggings, built for defence: armour, blows that pass through you, missiles sent back, a wall of fractured space. ")
                        + "Breaking the seal draws the stars' eye, and while it is unsealed its four prices bite harder. "
                        + "For " + seconds + " you cannot attack, block or cast.";
                icon = to == Form.KEY ? "door/unsealed_key" : "door/leggings";
            } else if (to == Form.SEALED) {
                name = "Seal it again";
                detail = "back to the sealed key · " + seconds + " to turn";
                description = "The Door closes: the unsealed powers sleep and its prices go back to their sealed strength.";
                icon = "door/key";
            } else {
                name = to == Form.KEY ? "Change into the Key" : "Change into the Leggings";
                detail = "its other form · " + seconds + " to turn";
                description = to == Form.KEY ? "The leggings fold back into the key in your hand." : "The key opens round you into the leggings, worn in your leggings slot.";
                icon = to == Form.KEY ? "door/unsealed_key" : "door/leggings";
            }
            list.row(UniquenessItem.icon(icon), name, changing ? "the key is turning" : detail).locked(changing);
            list.description(description);
        }
        int formRows = targets.size();
        for (UniquePower power : powers) {
            boolean answers = answersIn(power, form);
            String where = onlyText(power);
            String detail = (where.isEmpty() ? "" : where + " · ") + "Sequence " + power.sequence()
                    + (power.ownCooldown() > 0 ? " · " + seconds(power.ownCooldown()) + " cooldown" : "")
                    + (same(power, selected) ? " · selected" : "");
            list.row(UniquenessItem.icon(power), power.name(), detail).locked(!answers).marked(same(power, selected));
            if (!power.description().isEmpty()) list.description(power.description());
        }
        list.onPick((picker, picks) -> {
            int pick = picks.getFirst();
            if (pick < formRows) {
                change(picker, targets.get(pick));
                return;
            }
            UniquePower power = powers.get(pick - formRows);
            Form now = form(picker);
            if (!answersIn(power, now)) {
                Component why = refusal(picker, power);
                if (why != null) picker.sendOverlayMessage(why);
                return;
            }
            u.select(picker, power);
            u.state(picker).putString(PICK + now.name(), power.id());
            picker.sendOverlayMessage(Component.literal(u.name() + ": " + power.name() + " is ready."));
        }).open(p);
    }

    /** After a change into 'form': R casts the pick kept for it, else the first entry that answers there. */
    static void restorePick(ServerPlayer p, Form form) {
        Uniqueness u = DoorUniqueness.UNIQUENESS;
        UniquePower kept = u.power(p, u.state(p).getStringOr(PICK + form.name(), ""));
        UniquePower current = u.selected(p);
        if (kept != null && answersIn(kept, form)) u.select(p, kept);
        else if (current == null || !answersIn(current, form)) {
            for (UniquePower each : u.powers(p))
                if (answersIn(each, form)) {
                    u.select(p, each);
                    break;
                }
        }
    }

    private static boolean same(UniquePower a, UniquePower b) {
        return a == b || (a != null && b != null && a.id().equals(b.id()));
    }

    static String seconds(int ticks) {
        return ticks % 20 == 0 ? ticks / 20 + " s" : String.format(java.util.Locale.ROOT, "%.1f s", ticks / 20f);
    }

    // =====================================================================================
    // The look of a change
    // =====================================================================================

    /** While the key turns: a ring of starlight closing round you, a door outline drawing itself in front of you. */
    private static void turning(ServerLevel sl, ServerPlayer p, Form to, int left) {
        double t = 1 - left / (double) SWAP_TICKS;
        Vec3 c = p.position();
        int rgb = to.rgb();
        var dust = new DustParticleOptions(rgb, 1.1f);
        double r = 1.6 - t * .9;
        for (int i = 0; i < 6; i++) {
            double a = (p.tickCount * .25) + Math.PI * 2 * i / 6;
            sl.sendParticles(dust, c.x + Math.cos(a) * r, c.y + .2 + t * 1.6, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
        // the outline of a door, one more piece of it each tick, a step in front of you
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-look.z, 0, look.x);
        Vec3 base = c.add(look.scale(1.2));
        int pieces = 16;
        int shown = (int) Math.round(t * pieces);
        for (int i = 0; i < shown; i++) {
            double s = i / (double) pieces * 3;                        // along the frame: up, across, down
            double x, y;
            if (s < 1) { x = -.5; y = s * 2; } else if (s < 2) { x = -.5 + (s - 1); y = 2; } else { x = .5; y = 2 - (s - 2) * 2; }
            Vec3 at = base.add(side.scale(x)).add(0, y, 0);
            sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        if (left % 10 == 0) Spells.sound(sl, c, SoundEvents.CHAIN_PLACE, .5f, .7f + (float) t * .6f);
    }

    /** The change is done: the door flashes open (or shuts), and starlight pours over the key or the leggings. */
    private static void burst(ServerLevel sl, ServerPlayer p, Form from, Form to) {
        Vec3 c = p.position();
        var dust = new DustParticleOptions(to.rgb(), 1.4f);
        double y = to == Form.PANTS ? .6 : 1.1;
        sl.sendParticles(dust, c.x, c.y + y, c.z, 40, .45, .5, .45, .02);
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y + y, c.z, 30, .4, .6, .4, .05);
        sl.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1, c.z, 16, .3, .6, .3, .08);
        switch (to) {
            case SEALED -> {
                Spells.sound(sl, c, SoundEvents.WOODEN_DOOR_CLOSE, 1f, .6f);
                Spells.sound(sl, c, SoundEvents.BEACON_DEACTIVATE, .7f, 1.3f);
            }
            case KEY -> {
                Spells.sound(sl, c, SoundEvents.IRON_DOOR_OPEN, 1f, .7f);
                Spells.sound(sl, c, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.6f);
            }
            case PANTS -> {
                Spells.sound(sl, c, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1f, .8f);
                Spells.sound(sl, c, SoundEvents.IRON_DOOR_OPEN, .8f, .5f);
            }
        }
        if (from == Form.SEALED) {                                       // the seal itself breaks
            Spells.sound(sl, c, SoundEvents.BEACON_ACTIVATE, 1f, .6f);
            sl.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF), c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
        }
    }

    // =====================================================================================
    // Events: the change ticking on, no blows or blocking while it does, a change cut short
    // =====================================================================================

    @SubscribeEvent
    public static void onDoorUnsealedTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (player.level().isClientSide() || CHANGING.isEmpty() || !CHANGING.contains(player.getUUID())) return;
        if (!(player instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel sl)) return;
        ItemStack key = keyStack(p);
        if (key.isEmpty() || !Timers.of(key, sl).has(SWAP_UNTIL) || !p.isAlive()) {
            abort(p);
            return;
        }
        if (p.isUsingItem()) p.stopUsingItem();                     // a shield raised before it began comes down
        int left = Timers.of(key, sl).left(SWAP_UNTIL);
        Form to = swapTarget(key);
        if (left > 0) {
            turning(sl, p, to, left);
            return;
        }
        if (cannotFinish(p, key, to)) {
            abort(p);
            p.sendOverlayMessage(Component.literal("There is nowhere for the key to go: it stays as it was.").withStyle(ChatFormatting.GRAY));
            return;
        }
        finish(p, key, to);
    }

    /** Tests: ends this player's change of form now, as if its 1.5 s had passed. False if none was under way. */
    static boolean finishNow(ServerPlayer p) {
        ItemStack key = keyStack(p);
        if (key.isEmpty() || !tag(key).contains(SWAP_UNTIL)) return false;
        finish(p, key, swapTarget(key));
        return true;
    }

    /** Tests: lets the next change start at once (forgets the gap after the last one). */
    static void ready(ServerPlayer p) {
        DoorUniqueness.UNIQUENESS.state(p).remove(FORM_READY);
    }

    /** True if the change can no longer end where it was meant to (the key picked up on the cursor). A full inventory
     *  is fine at the end: finish() drops the key at your feet rather than lose it. */
    private static boolean cannotFinish(ServerPlayer p, ItemStack key, Form to) {
        if (p.containerMenu != null && p.containerMenu.getCarried() == key) return true;
        return false;
    }

    @SubscribeEvent
    public static void onDoorUnsealedDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player p && !p.level().isClientSide()) abort(p);
    }

    @SubscribeEvent
    public static void onDoorUnsealedLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        abort(event.getEntity());
    }

    @SubscribeEvent
    public static void onDoorUnsealedLogin(PlayerEvent.PlayerLoggedInEvent event) {
        abort(event.getEntity());                                        // a change cut short by a crash or a kick
    }
}
