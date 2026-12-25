package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.item.artifacts.Suppression;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.SwingAnimation;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * The item of a Uniqueness. Right-click casts the selected ability; sneak + right-click opens the list of every
 * ability it lends, with the corruption level each needs (the ones out of reach greyed out). Nothing here is specific
 * to one uniqueness: declare a new one with Uniqueness.
 */
public class UniquenessItem extends SealedArtifactItem {
    public static final String DEFAULT_ICON = "storing_artifact/stored";
    static final String OWNER = "uniqueness_owner", STACK_GENERATION = "uniqueness_generation";

    private final Uniqueness uniqueness;

    public UniquenessItem(Properties properties, Uniqueness uniqueness) {
        super(uniqueness.isSpear() ? properties.component(DataComponents.SWING_ANIMATION, new SwingAnimation(SwingAnimationType.STAB, 8)) : properties,
                uniqueness.id(), Math.max(1, uniqueness.cooldown() + 20 * 60), uniqueness.lore());
        this.uniqueness = uniqueness;
    }

    /** A spear is held like the vanilla ones (arm raised, the point following your gaze); a worn one (a crown) is
     *  drawn on the head by the model registered for it in client/uniqueness/UniquenessClient. Runs inside the Item
     *  constructor, before 'uniqueness' is set, so it is only read when a frame is drawn. */
    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(net.lukario.circleofinevitability.client.uniqueness.UniquenessClient.extensions(() -> uniqueness));
    }

    public Uniqueness uniqueness() { return uniqueness; }

    @Override
    public int rank() { return Uniqueness.TIER; }

    // ---------- casting

    /** A lock that this one knows the reason of (Uniqueness.whenLocked) is said over the hotbar, any other as ever. */
    @Override
    protected void tellLocked(ServerPlayer player) {
        Component why = uniqueness.whyLocked(player);
        if (why == null) super.tellLocked(player);
        else player.sendOverlayMessage(why);
    }

    @Override
    protected int cooldownFor(ServerPlayer player, ItemStack stack) {
        return Math.round(uniqueness.cooldown() / Math.max(.25f, uniqueness.potency(player)));
    }

    @Override
    protected boolean activate(ServerLevel level, ServerPlayer player, ItemStack stack) {
        if (uniqueness.isPassive()) {
            // Nothing to cast (Uniqueness.passive): right-click in hand puts on one that is worn; worn, it only says so.
            if (uniqueness.isWorn() && player.getItemBySlot(uniqueness.wornSlot()) != stack) return putOn(level, player, stack);
            player.sendOverlayMessage(Component.literal(uniqueness.name() + " has nothing to cast: everything it does happens by itself."));
            return false;
        }
        if (uniqueness.turnsByItself()) {
            // No hand can turn it, so right-click in hand puts it on (swapping whatever is worn there), like armour.
            EquipmentSlot slot = uniqueness.wornSlot();
            ItemStack worn = player.getItemBySlot(slot);
            if (worn == stack) {
                // Worn: the key (or this) casts the ability picked for the mode it is in, if it lends any.
                if (!uniqueness.powers().isEmpty()) return castInMode(level, player, stack);
                player.sendOverlayMessage(Component.literal(uniqueness.name() + " turns at its own pace. No hand can hurry it."));
                return false;
            }
            return putOn(level, player, stack);
        }
        if (uniqueness.isCastInModes()) return castInMode(level, player, stack);       // its key casts (The Fate Spindle)
        if (uniqueness.hasModes()) return switchMode(level, player, stack, 1);
        UniquePower power = uniqueness.hasForms() ? uniqueness.selectedInForm(player, uniqueness.form(stack)) : uniqueness.selected(player);
        if (power == null) return false;
        Wielder wielder = uniqueness.wielder(level, player, stack);
        int needs = uniqueness.requiredLevel(power.sequence());
        if (wielder.corruptionLevel() < needs) {
            String meter = " " + uniqueness.meter().toLowerCase(java.util.Locale.ROOT);
            player.sendOverlayMessage(Component.literal(power.name() + " needs ").append(uniqueness.level(needs).label())
                    .append(Component.literal(meter + " (yours is ")).append(uniqueness.level(wielder.corruptionLevel()).label())
                    .append(Component.literal(").")));
            return false;
        }
        return castPower(level, player, stack, wielder, power);
    }

    /**
     * Puts 'stack' (held in a hand) on in the uniqueness's worn slot, swapping whatever was worn there into that hand,
     * like armour (one that turns by itself, or a passive one). True if it was put on.
     */
    private boolean putOn(ServerLevel level, ServerPlayer player, ItemStack stack) {
        EquipmentSlot slot = uniqueness.wornSlot();
        ItemStack worn = player.getItemBySlot(slot);
        net.minecraft.world.InteractionHand hand;
        if (player.getMainHandItem() == stack) hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        else if (player.getOffhandItem() == stack) hand = net.minecraft.world.InteractionHand.OFF_HAND;
        else return false;                                     // not in a hand (the key reached it elsewhere)
        // Copies, as the Monocle does: the use that is running still owns the stack in hand.
        player.setItemSlot(slot, stack.copy());
        player.setItemInHand(hand, worn.copy());
        Spells.sound(level, player.position(), SoundEvents.ARMOR_EQUIP_GOLD.value(), 1f, 1f);
        // A held right-click repeats every 4 ticks: keep what came off from swapping straight back.
        ItemStack off = player.getItemInHand(hand);
        if (!off.isEmpty()) player.getCooldowns().addCooldown(off, 10);
        return true;
    }

    /**
     * A worn uniqueness that turns by itself, or one that casts in its modes (castsInModes): the ability selected for the mode it is in now (Uniqueness.selectedIn).
     * An ability of another mode never answers; each mode keeps its own pick.
     */
    private boolean castInMode(ServerLevel level, ServerPlayer player, ItemStack stack) {
        int mode = uniqueness.mode(stack);
        UniquePower power = uniqueness.selectedIn(player, mode);
        if (power == null) {
            player.sendOverlayMessage(Component.literal("Nothing of " + uniqueness.name() + " answers in the ")
                    .append(uniqueness.level(mode).label()).append(Component.literal(".")));
            return false;
        }
        return castPower(level, player, stack, uniqueness.wielder(level, player, stack), power);
    }

    /** Casts 'power' now: its own cooldown, every downside's refusal and twist, then the cast and its price. */
    private boolean castPower(ServerLevel level, ServerPlayer player, ItemStack stack, Wielder wielder, UniquePower power) {
        power = uniqueness.redirected(player, power);       // Uniqueness.redirect: what the key really does now
        if (DeedBans.forbids(player, Deeds.ABILITY)) {      // kept from every power, this kind too (combat/DeedBans)
            player.sendOverlayMessage(Component.literal("You can use no power now."));
            return false;
        }
        Component guarded = uniqueness.refusal(player, power);  // Uniqueness.guard: refused before anything is spent
        if (guarded != null) {
            player.sendOverlayMessage(guarded);
            return false;
        }
        String readyKey = "ready_" + power.id();
        long left = wielder.state().getLongOr(readyKey, 0L) - level.getGameTime();
        if (left > 0) {
            player.sendOverlayMessage(Component.literal(power.name() + " recovers in " + (left + 19) / 20 + " s."));
            return false;
        }
        for (UniquenessDrawback drawback : uniqueness.drawbacks()) {
            if (!bites(drawback, wielder)) continue;
            Component refusal = drawback.blocksCast(wielder, power);
            if (refusal != null) {
                player.sendOverlayMessage(refusal);
                return false;
            }
        }
        UniquePower meant = power;
        for (UniquenessDrawback drawback : uniqueness.drawbacks()) {
            if (power == null || !bites(drawback, wielder)) continue;
            power = drawback.distort(wielder, power);
        }
        if (power == null) {                    // a downside took the cast (it backfired): it still counts as cast
            uniqueness.addCorruption(player, Suppression.scale(player, uniqueness.id(), uniqueness.perCast(meant.sequence())));
            return true;
        }
        if (power.chooser() != null) {
            UniquePower chosen = power;
            power.chooser().open(player, level, () -> {
                if (!player.isAlive()) return;
                Wielder now = uniqueness.wielder(level, player, stack);
                charge(level, player, now, chosen, "ready_" + chosen.id());
            });
            return true;
        }
        boolean wentOff;
        net.lukario.circleofinevitability.combat.CastCheck.begin(player);
        try {
            wentOff = power.cast(player, level);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("A {} ability failed: {}", uniqueness.id(), power.name(), e);
            wentOff = false;
        }
        if (!wentOff) {
            // A power that told its own reason keeps it on screen (CastCheck.refuse, Uniqueness.powersExplainRefusals)
            boolean explained = net.lukario.circleofinevitability.combat.CastCheck.explained(player);
            if (!explained && !uniqueness.explainsRefusals()) player.sendOverlayMessage(Component.literal(power.name() + " found nothing to act on."));
            return false;
        }
        charge(level, player, wielder, power, readyKey);
        return true;
    }

    /** A power went off: its own cooldown, the meter, the cast effects and every downside's cast hook. */
    private void charge(ServerLevel level, ServerPlayer player, Wielder wielder, UniquePower power, String readyKey) {
        if (power.ownCooldown() > 0) wielder.state().putLong(readyKey, level.getGameTime() + power.ownCooldown());
        uniqueness.addCorruption(player, Suppression.scale(player, uniqueness.id(), uniqueness.perCast(power.sequence())));
        uniqueness.effects().cast(level, player, power);
        for (UniquenessDrawback drawback : uniqueness.drawbacks())
            if (bites(drawback, wielder)) drawback.cast(wielder, power);
        Deeds.tell(player, Deeds.ABILITY, null);            // a power of a Uniqueness is an ability used, like any other (combat/Deeds)
    }

    /**
     * The Uniqueness key: casts (or, sneaking, opens the list of) the Uniqueness the key reaches: worn, held, or one
     * that answers from anywhere on you. With more than one, sneak + key picks which one the key uses (UniquenessKey).
     * Returns false if they have none there.
     */
    public static boolean castFromKey(ServerLevel level, ServerPlayer player, boolean sneak) {
        return UniquenessKey.press(level, player, sneak);
    }

    /** A downside acts on this wielder now: it applies at their level and they suffer (carried or bound, not creative). */
    public static boolean active(UniquenessDrawback drawback, Wielder wielder) {
        return wielder.suffering() && drawback.appliesAt(wielder.corruptionLevel()) && wielder.uniqueness().inForm(drawback, wielder);
    }

    /**
     * active(), and the wielder does not hold this one off (item/artifacts/Suppression): a refusal, a twist or a price
     * fails with the suppressed share as its chance. Use for what the downside does to them, not for bookkeeping.
     */
    public static boolean bites(UniquenessDrawback drawback, Wielder wielder) {
        return active(drawback, wielder) && !Suppression.resists(wielder.player(), wielder.uniqueness().id());
    }

    // ---------- the ability list

    @Override
    protected boolean ignoresRightClick(Player player, ItemStack stack, boolean sneak) {
        return !sneak && uniqueness != null && uniqueness.keyOnly();
    }

    @Override
    protected boolean sneakRightClick(ServerLevel level, ServerPlayer player, ItemStack stack) {
        if (uniqueness.isCastInModes()) {                                       // sneak + right-click: the next mode
            if (isLocked(player)) tellLocked(player);
            else switchMode(level, player, stack, 1);
            return true;
        }
        if (uniqueness.useScreen() == null) return false;                       // sneak + right-click = sneak + R
        uniqueness.useScreen().accept(player, stack);
        return true;
    }

    @Override
    protected boolean sneakUse(ServerLevel level, ServerPlayer player, ItemStack stack) {
        if (uniqueness.isPassive()) {                                           // no list: nothing to pick
            if (uniqueness.hasModes()) return switchMode(level, player, stack, 1);  // sneak: the next mode (The Fool's Mask)
            return activate(level, player, stack);
        }
        if (uniqueness.turnsByItself()) {
            if (!uniqueness.powers().isEmpty() && player.getItemBySlot(uniqueness.wornSlot()) == stack) {
                openModePicker(player, stack);
                return true;
            }
            return activate(level, player, stack);
        }
        if (uniqueness.isCastInModes()) {                                       // sneak + R: its list
            openModePicker(player, stack);
            return true;
        }
        if (uniqueness.hasModes()) {
            switchMode(level, player, stack, -1);
            return true;
        }
        openPicker(player, stack);
        return true;
    }

    // ---------- modes (Uniqueness.mode)

    /** Right-click in hand: the next mode ('step' 1) or the one before (-1). Every downside may refuse the switch. */
    public boolean switchMode(ServerLevel level, ServerPlayer player, ItemStack stack, int step) {
        int count = uniqueness.levels().size();
        if (count < 2) return false;
        String readyKey = "mode_ready";
        long left = uniqueness.state(player).getLongOr(readyKey, 0L) - level.getGameTime();
        if (left > 0) {
            player.sendOverlayMessage(Component.literal(uniqueness.name() + " can change again in " + (left + 19) / 20 + " s."));
            return false;
        }
        int from = uniqueness.mode(stack);
        int to = Math.floorMod(from + step, count);
        Wielder wielder = uniqueness.wielder(level, player, stack);
        for (UniquenessDrawback drawback : uniqueness.drawbacks()) {
            if (!bites(drawback, wielder)) continue;
            Component refusal = drawback.refusesModeSwitch(wielder, to);
            if (refusal != null) {
                player.sendOverlayMessage(refusal);
                return false;
            }
        }
        uniqueness.setMode(stack, to);
        uniqueness.state(player).putLong(readyKey, level.getGameTime() + uniqueness.modeSwitchCooldown());
        Uniqueness.Level mode = uniqueness.level(to);
        player.sendOverlayMessage(Component.literal(uniqueness.name() + ": ").append(mode.label()));
        Wielder now = uniqueness.wielder(level, player, stack);
        uniqueness.effects().levelReached(level, player, mode);
        for (UniquenessDrawback drawback : uniqueness.drawbacks())
            if (active(drawback, now)) drawback.modeSwitched(now, to);
        return true;
    }

    // ---------- forms (Uniqueness.form)

    /**
     * Changes its shape into form 'to' (the first row of its ability list): every downside may refuse, then a cooldown,
     * the message, the look, every old-form downside's formSwitched and every boon's formSwitched.
     */
    public boolean switchForm(ServerLevel level, ServerPlayer player, ItemStack stack, int to) {
        if (!uniqueness.hasForms()) return false;
        String readyKey = "form_ready";
        long left = uniqueness.state(player).getLongOr(readyKey, 0L) - level.getGameTime();
        if (left > 0) {
            player.sendOverlayMessage(Component.literal(uniqueness.name() + " can change again in " + (left + 19) / 20 + " s."));
            return false;
        }
        int from = uniqueness.form(stack);
        to = Math.floorMod(to, uniqueness.forms().size());
        if (to == from) return false;
        Wielder before = uniqueness.wielder(level, player, stack);
        List<UniquenessDrawback> acting = new java.util.ArrayList<>();
        for (UniquenessDrawback drawback : uniqueness.drawbacks()) {
            if (!active(drawback, before)) continue;
            acting.add(drawback);
            if (!bites(drawback, before)) continue;
            Component refusal = drawback.refusesFormSwitch(before, to);
            if (refusal != null) {
                player.sendOverlayMessage(refusal);
                return false;
            }
        }
        uniqueness.setForm(stack, to);
        uniqueness.state(player).putLong(readyKey, level.getGameTime() + uniqueness.formSwitchCooldown());
        player.sendOverlayMessage(Component.literal(uniqueness.name() + ": ").append(uniqueness.form(to).label()));
        Wielder now = uniqueness.wielder(level, player, stack);
        for (UniquenessDrawback drawback : acting) drawback.formSwitched(now, from, to);
        for (UniquenessBoon boon : uniqueness.boons()) boon.formSwitched(now, from, to);
        uniqueness.effects().formChanged(level, player, uniqueness.form(to));
        return true;
    }

    // ---------- tooltip (Uniqueness.tooltip)

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display,
                                java.util.function.Consumer<Component> builder, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        if (uniqueness != null && uniqueness.tooltip() != null) uniqueness.tooltip().append(stack, builder);
    }

    /** Every ability it lends; the ones the corruption does not reach yet are greyed out with the level they need. */
    public void openPicker(ServerPlayer player) {
        openPicker(player, ItemStack.EMPTY);
    }

    /**
     * The ability list of 'stack'. One with forms (Uniqueness.form) gets a first row that changes its shape, greys out
     * the abilities of its other forms, and keeps one pick per form.
     */
    public void openPicker(ServerPlayer player, ItemStack stack) {
        if (uniqueness.picker() != null) {                      // a list of its own (Uniqueness.picker)
            uniqueness.picker().accept(player, stack);
            return;
        }
        if (uniqueness.hasForms() && !stack.isEmpty()) {
            openFormPicker(player, stack);
            return;
        }
        List<UniquePower> powers = uniqueness.powers(player);       // its playerPowers too (Uniqueness.playerPowers)
        double corruption = uniqueness.corruption(player);
        int now = uniqueness.levelAt(corruption);
        UniquePower selected = uniqueness.selected(player);
        Uniqueness.Level level = uniqueness.level(now);
        AbilityList list = AbilityList.create(uniqueness.id() + "_select")
                .title(uniqueness.name() + (uniqueness.meterHidden() || uniqueness.hasNoMeter() ? ""
                        : " · " + uniqueness.meter().toLowerCase(java.util.Locale.ROOT) + " " + level.name() + " " + (int) corruption + "/100")
                        + " · pick the ability to cast")
                .hint(hint(now));
        for (UniquePower power : powers) {
            int needs = uniqueness.requiredLevel(power.sequence());
            boolean locked = needs > now;
            String detail = "Sequence " + power.sequence()
                    + (locked ? " · needs " + uniqueness.level(needs).name() + " " + uniqueness.meter().toLowerCase(java.util.Locale.ROOT) : "")
                    + (power.ownCooldown() > 0 ? " · " + power.ownCooldown() / 20 + " s cooldown" : "")
                    + (same(power, selected) ? " · selected" : "");
            list.row(icon(power), power.name(), detail).locked(locked).marked(same(power, selected));
            if (!power.description().isEmpty()) list.description(power.description());
        }
        list.onPick((picker, picks) -> {
            UniquePower power = powers.get(picks.getFirst());
            if (uniqueness.requiredLevel(power.sequence()) > uniqueness.levelAt(uniqueness.corruption(picker))) return;
            uniqueness.select(picker, power);
            picker.sendOverlayMessage(Component.literal(uniqueness.name() + ": " + power.name() + " is ready."));
        }).open(player);
    }

    /** The same ability (by id: playerPowers are made afresh for every list). */
    private static boolean same(UniquePower a, @Nullable UniquePower b) {
        return a == b || (a != null && b != null && a.id().equals(b.id()));
    }

    private void openFormPicker(ServerPlayer player, ItemStack stack) {
        List<UniquePower> powers = uniqueness.powers();
        double corruption = uniqueness.corruption(player);
        int now = uniqueness.levelAt(corruption);
        int form = uniqueness.form(stack);
        int next = (form + 1) % uniqueness.forms().size();
        UniquePower selected = uniqueness.selectedInForm(player, form);
        String meter = uniqueness.meter().toLowerCase(java.util.Locale.ROOT);
        AbilityList list = AbilityList.create(uniqueness.id() + "_select")
                .title(uniqueness.name() + " · " + uniqueness.form(form).name()
                        + (uniqueness.meterHidden() ? "" : " · " + meter + " " + uniqueness.level(now).name() + " " + (int) corruption + "/100")
                        + " · pick the ability to cast")
                .hint(hint(now));
        list.row(icon(uniqueness.hudIcon()), "Change into the " + uniqueness.form(next).name(),
                "its other form · " + uniqueness.formSwitchCooldown() / 20 + " s before it can change back");
        list.description(uniqueness.form(next).hint());
        for (UniquePower power : powers) {
            int needs = uniqueness.requiredLevel(power.sequence());
            boolean otherForm = !uniqueness.answersIn(power, form);
            boolean locked = needs > now || otherForm;
            String detail = (otherForm ? uniqueness.form(uniqueness.powerForm(power)).name() + " only · " : "")
                    + "Sequence " + power.sequence()
                    + (needs > now ? " · needs " + uniqueness.level(needs).name() + " " + meter : "")
                    + (power.ownCooldown() > 0 ? " · " + power.ownCooldown() / 20 + " s cooldown" : "")
                    + (power == selected ? " · selected" : "");
            list.row(icon(power), power.name(), detail).locked(locked).marked(power == selected);
            if (!power.description().isEmpty()) list.description(power.description());
        }
        list.onPick((picker, picks) -> {
            int pick = picks.getFirst();
            if (pick == 0) {
                ItemStack held = heldCopy(picker, uniqueness);
                if (!held.isEmpty() && picker.level() instanceof ServerLevel sl) switchForm(sl, picker, held, uniqueness.form(held) + 1);
                return;
            }
            UniquePower power = powers.get(pick - 1);
            ItemStack held = heldCopy(picker, uniqueness);
            int in = uniqueness.form(held);
            if (!uniqueness.answersIn(power, in)) {
                picker.sendOverlayMessage(Component.literal(power.name() + " answers only in the ")
                        .append(uniqueness.form(uniqueness.powerForm(power)).label()).append(Component.literal(".")));
                return;
            }
            if (uniqueness.requiredLevel(power.sequence()) > uniqueness.levelAt(uniqueness.corruption(picker))) return;
            uniqueness.selectInForm(picker, in, power);
            picker.sendOverlayMessage(Component.literal(uniqueness.name() + ": " + power.name() + " is ready."));
        }).open(player);
    }

    /** The copy the picker meant: the one in either hand, else any carried copy (EMPTY: none). */
    private static ItemStack heldCopy(ServerPlayer player, Uniqueness uniqueness) {
        for (ItemStack hand : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()})
            if (uniqueness.is(hand)) return hand;
        return net.lukario.circleofinevitability.item.artifacts.SealedArtifacts.carried(player, uniqueness.id());
    }

    /**
     * The list of a worn uniqueness that turns by itself, or of one that casts in its modes (castsInModes): every ability it lends, those of other modes greyed out with
     * the mode they answer in. The pick is kept for the mode it is in now (Uniqueness.selectIn).
     */
    public void openModePicker(ServerPlayer player, ItemStack stack) {
        List<UniquePower> powers = uniqueness.powers();
        int mode = uniqueness.mode(stack);
        UniquePower selected = uniqueness.selectedIn(player, mode);
        AbilityList list = AbilityList.create(uniqueness.id() + "_select")
                .title(uniqueness.name() + " · " + uniqueness.level(mode).name() + " · pick what its key casts now")
                .hint(uniqueness.isCastInModes() ? "Sneak + right-click with it in hand: " + uniqueness.level((mode + 1) % uniqueness.levels().size()).name() + "."
                        : "Each ability answers in one phase only. Each phase keeps its own pick.");
        for (UniquePower power : powers) {
            int only = uniqueness.powerMode(power);
            boolean locked = only >= 0 && only != mode;
            String detail = (only >= 0 ? uniqueness.level(only).name() + " only · " : uniqueness.isCastInModes() ? "" : "every phase · ")
                    + "Sequence " + power.sequence()
                    + (power.ownCooldown() > 0 ? " · " + power.ownCooldown() / 20 + " s cooldown" : "")
                    + (power == selected ? " · selected" : "");
            list.row(icon(power), power.name(), detail).locked(locked).marked(power == selected);
            if (!power.description().isEmpty()) list.description(power.description());
        }
        list.onPick((picker, picks) -> {
            UniquePower power = powers.get(picks.getFirst());
            int only = uniqueness.powerMode(power);
            if (only >= 0 && only != mode) {
                if (uniqueness.isCastInModes()) {
                    picker.sendOverlayMessage(Component.literal(power.name() + " answers only while it is ").append(uniqueness.level(only).label()).append(Component.literal(".")));
                    return;
                }
                picker.sendOverlayMessage(Component.literal(power.name() + " answers only in the ")
                        .append(uniqueness.level(only).label()).append(Component.literal(".")));
                return;
            }
            uniqueness.selectIn(picker, mode, power);
            uniqueness.effects().picked(picker.level(), picker, power);
            picker.sendOverlayMessage(Component.literal(uniqueness.name() + ": " + power.name() + " is ready."));
        }).open(player);
    }

    private String hint(int now) {
        if (uniqueness.hasNoMeter()) return uniqueness.noMeterHint();
        if (uniqueness.meterHidden()) {                        // no numbers and no current level: read it by colour
            StringBuilder text = new StringBuilder("Its " + uniqueness.meter().toLowerCase(java.util.Locale.ROOT) + " deepens: ");
            for (int i = 0; i < uniqueness.levels().size(); i++) text.append(i == 0 ? "" : " → ").append(uniqueness.levels().get(i).name());
            return text.append(". Judge it by the colour.").toString();
        }
        StringBuilder text = new StringBuilder("Levels: ");
        List<Uniqueness.Level> levels = uniqueness.levels();
        for (int i = 0; i < levels.size(); i++) {
            if (i > 0) text.append(" · ");
            text.append(i == now ? "[" + levels.get(i).name() + "]" : levels.get(i).name())
                    .append(" ").append((int) levels.get(i).from()).append("+");
        }
        return text.toString();
    }

    /** The catalog icon if the mod has that picture, else a generic one. */
    public static String icon(UniquePower power) {
        return icon(power.icon());
    }

    /** This gui picture if the mod has it, else a generic one. */
    public static String icon(String icon) {
        String path = "/assets/" + CircleOfInevitability.MOD_ID + "/textures/gui/" + icon + ".png";
        return icon != null && !icon.contains(":") && UniquenessItem.class.getResource(path) != null ? icon : DEFAULT_ICON;
    }

    // ---------- carrying, binding, the stale copies a recall leaves behind

    @Override
    public void carriedTick(ServerLevel level, ServerPlayer player, ItemStack carried) {
        if (!carried.isEmpty()) stamp(carried, player, uniqueness.state(player).getIntOr(Uniqueness.GENERATION, 0));
        uniqueness.second(level, player, carried);
    }

    private static void stamp(ItemStack stack, ServerPlayer owner, int generation) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (owner.getUUID().toString().equals(tag.getStringOr(OWNER, "")) && tag.getIntOr(STACK_GENERATION, -1) == generation) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> {
            t.putString(OWNER, owner.getUUID().toString());
            t.putInt(STACK_GENERATION, generation);
        });
    }

    /** A copy left behind by a recall (its owner's uniqueness came back to them since) crumbles where it is found. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, holder, slot);
        if (holder.tickCount % 20 != 0 || !isStale(stack, level)) return;
        stack.setCount(0);
        if (holder instanceof ServerPlayer player)
            player.sendSystemMessage(Component.literal("The " + uniqueness.name() + " you held crumbles to ash: it went back to its bearer.")
                    .withStyle(ChatFormatting.DARK_GRAY));
    }

    boolean isStale(ItemStack stack, ServerLevel level) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        String owner = tag.getStringOr(OWNER, "");
        if (owner.isEmpty()) return false;
        ServerPlayer player;
        try {
            player = level.getServer().getPlayerList().getPlayer(UUID.fromString(owner));
        } catch (IllegalArgumentException e) {
            return false;
        }
        return player != null && tag.getIntOr(STACK_GENERATION, 0) < uniqueness.state(player).getIntOr(Uniqueness.GENERATION, 0);
    }

    /**
     * It is bound and not on the player: bring it back. From the menu they have open (a chest), from the ground near
     * them, or, if it is nowhere to be found, it forms again in their hands and the copy left behind becomes stale.
     * Returns the stack now on them.
     */
    static ItemStack recall(Uniqueness uniqueness, ServerLevel level, ServerPlayer player) {
        ItemStack found = ItemStack.EMPTY;
        for (Slot slot : player.containerMenu.slots) {
            if (slot.container == player.getInventory()) continue;
            ItemStack in = slot.getItem();
            if (uniqueness.is(in)) {
                found = in.copy();
                slot.set(ItemStack.EMPTY);
                break;
            }
        }
        if (found.isEmpty()) {
            for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(64),
                    e -> uniqueness.is(e.getItem()))) {
                found = entity.getItem().copy();
                entity.discard();
                break;
            }
        }
        if (found.isEmpty()) {
            int generation = uniqueness.state(player).getIntOr(Uniqueness.GENERATION, 0) + 1;
            uniqueness.state(player).putInt(Uniqueness.GENERATION, generation);
            found = new ItemStack(uniqueness.item());
            stamp(found, player, generation);
        }
        if (!player.getInventory().add(found)) {
            ItemStack held = player.getMainHandItem().copy();
            player.setItemSlot(EquipmentSlot.MAINHAND, found);
            player.drop(held, false, true);
        }
        player.sendSystemMessage(Component.literal(uniqueness.name() + " will not leave you. It is back in your hands.")
                .withStyle(ChatFormatting.DARK_RED));
        Spells.sound(level, player.position(), SoundEvents.SOUL_ESCAPE.value(), 1f, .6f);
        return net.lukario.circleofinevitability.item.artifacts.SealedArtifacts.carried(player, uniqueness.id());
    }
}
