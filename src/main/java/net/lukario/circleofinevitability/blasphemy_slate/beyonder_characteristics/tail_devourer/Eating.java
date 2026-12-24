package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Devoured;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerSet;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.artifacts.MonocleItem;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.item.artifacts.SunBroochItem;
import net.lukario.circleofinevitability.item.artifacts.storing.StoredAbilities;
import net.lukario.circleofinevitability.item.artifacts.storing.StoringArtifactItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Eating characteristics and sealed artifacts (from Sequence 4). For anyone else the characteristic of another Pathway is a gamble with
 * death; a Tail Devourer eats it like food. It lies in their stomach for 3 minutes, one at a time, then they choose one ability of that
 * Pathway and keep it for good (combat/Devoured). It costs 1 Appetite for each ability, and a head grows from it (Heads).
 *
 *   Eating.eats(player, sl, stack, characteristic)     // BeyonderCharacteristicItem asks first. True: it was dealt with here
 *   Eating.offers(player, sl, stack)                   // SealedArtifactItem, sneak + right-click: "Eat it?"
 *
 * What is being digested is saved with the player, through death too. The wheel EATEN holds what the Sun Brooch and the Monocle leave
 * behind: their power, without the price.
 */
public final class Eating {

    // =========================
    // Numbers
    // =========================
    static final int DIGESTS = 3600;
    /** A choice that was closed is asked again after so long. */
    private static final int ASKS_AGAIN = 600, PROMPT = 200;
    static final int BROOCH_COST = 1500, MONOCLE_COST = 3000;
    /** The Sequence of the characteristic that the head of an artifact falls apart into. */
    private static final int ARTIFACT_SEQUENCE = 5;

    private static final String MEAL = "TailDevourerMeal", PATHWAY = "pathway", SEQUENCE = "sequence", LEFT = "left", FROM = "from", KEEPS = "keeps";
    private static final String CHARACTERISTIC = "characteristic", ARTIFACT = "artifact", TIMER = "tail_devourer_meal";

    /** What two of the artifacts leave behind. They stand beside whatever else was eaten (combat/Devoured). */
    static final AbilityWheel EATEN = AbilityWheel.create("tail_devourer_eaten", "Eaten Artifacts").pathway("none").noCooldowns()
            .entry("purification", TailDevourerFx.SMALL + "eaten_sun_brooch", "Purification", TailDevourer.SEA_MONSTER, BROOCH_COST, 0, Eating::purification)
            .description("The Sun Brooch in your stomach shines: evil and undead enemies within 6 blocks burn, and poison and wither leave you. It no longer makes you hot.")
            .entry("monocle", TailDevourerFx.SMALL + "eaten_monocle", "Gaze of the Monocle", TailDevourer.SEA_MONSTER, MONOCLE_COST, 0, Eating::monocle)
            .description("See the one you look at through the Monocle in your stomach: pull the threads of an enemy creature and it is yours for a minute, or read everyone else in full. Nobody looks back any more.");

    private static final Set<UUID> SHOWN = PlayerSet.untilLogout();
    private static final Map<UUID, Long> ASKS = PlayerMap.untilLogout();
    private static final Set<UUID> COUGHED = PlayerSet.untilLogout();

    private Eating() {}

    // =========================
    // Down it goes
    // =========================

    /** False: this is not food for them (another Pathway, too weak, or their own characteristic, which still advances them). */
    public static boolean eats(ServerPlayer player, ServerLevel sl, ItemStack stack, BeyonderCharacteristic characteristic) {
        if (!mayEat(player) || characteristic.pathway().equals(TailDevourer.PATHWAY) || !SequenceCommands.PATHWAYS.contains(characteristic.pathway())) return false;
        if (isBusy(player)) return true;
        CompoundTag meal = new CompoundTag();
        meal.putString(PATHWAY, characteristic.pathway());
        meal.putInt(SEQUENCE, characteristic.sequence());
        meal.putString(FROM, characteristic.pathway());
        stack.shrink(1);
        begins(player, sl, meal);
        return true;
    }

    private static boolean mayEat(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && TailDevourer.isTailDevourer(player, TailDevourer.SEA_MONSTER);
    }

    private static boolean isBusy(ServerPlayer player) {
        if (meal(player) == null) return false;
        if (left(player) <= 0) choose(player);
        else Spells.tell(player, Component.literal("One of these at a time. The last one still has " + (left(player) + 19) / 20 + " seconds to go."));
        return true;
    }

    private static void begins(ServerPlayer player, ServerLevel sl, CompoundTag meal) {
        meal.putInt(LEFT, DIGESTS);
        save(player, meal);
        TailDevourerFxHigher.eatsCharacteristic(player, sl, rgbOf(meal), DIGESTS);
        SHOWN.remove(player.getUUID());
        show(player);
        Spells.tell(player, Component.literal("It goes down. In 3 minutes you will know what it tasted of."));
    }

    /**
     * Sneak + right-click with a sealed artifact: would you like to eat it? "No" uses it as ever. Somebody of another Pathway is not asked,
     * and a Uniqueness only makes them cough (once), then it does what it always does.
     */
    public static boolean offers(ServerPlayer player, ServerLevel sl, ItemStack stack) {
        if (!mayEat(player)) return false;
        if (stack.getItem() instanceof UniquenessItem) {
            if (COUGHED.add(player.getUUID())) Spells.tell(player, Component.literal("You cough it up again. Not even your stomach can digest a Uniqueness."));
            return false;
        }
        if (!isFood(stack) || SidePrompt.isAsked(player)) return false;
        String name = stack.getHoverName().getString();
        return SidePrompt.ask(player, "Eat it?", List.of(name, "Keep its power without its price", "No: use it as ever"), stack.copy(), PROMPT, answer -> {
            if (!StoringArtifactItem.stillCarried(player, stack)) return;
            if (answer.yes()) eatsArtifact(player, sl, stack);
            else if (answer == SidePrompt.Answer.NO && stack.getItem() instanceof SealedArtifactItem item) item.useFrom(sl, player, stack, true);
        });
    }

    private static boolean isFood(ItemStack stack) {
        return stack.getItem() instanceof SunBroochItem || stack.getItem() instanceof MonocleItem || stack.getItem() instanceof StoringArtifactItem;
    }

    /** The item is gone. True: it goes down. */
    static boolean eatsArtifact(ServerPlayer player, ServerLevel sl, ItemStack stack) {
        if (!mayEat(player) || !isFood(stack) || isBusy(player)) return false;
        List<String> keeps;
        String pathway;
        if (stack.getItem() instanceof SunBroochItem) {
            pathway = "Sun";
            keeps = List.of(idOf("purification"));
        } else if (stack.getItem() instanceof MonocleItem) {
            pathway = "Error";
            keeps = List.of(idOf("monocle"));
        } else {
            pathway = "Hanged Man";
            keeps = StoredAbilities.powers(stack).stream().map(AbilityCatalog.Power::id).toList();
            if (keeps.isEmpty()) {
                Spells.tell(player, Component.literal("It is as empty as you are. Let it devour somebody first."));
                return false;
            }
        }
        CompoundTag meal = new CompoundTag();
        meal.putString(PATHWAY, pathway);
        meal.putInt(SEQUENCE, ARTIFACT_SEQUENCE);
        meal.putString(FROM, stack.getHoverName().getString());
        meal.putString(KEEPS, String.join("\n", keeps));
        stack.shrink(1);
        begins(player, sl, meal);
        return true;
    }

    private static String idOf(String entry) {
        return "wheel/" + EATEN.id() + "/" + entry;
    }

    // =========================
    // Digesting
    // =========================

    /** One second (called by TailDevourerHydra). */
    static void second(ServerPlayer player) {
        if (meal(player) == null) return;
        if (left(player) > 0) digest(player, 20);
        else if (!TailDevourerHunger.isFighting(player) && player.level().getGameTime() >= ASKS.getOrDefault(player.getUUID(), 0L)) choose(player);
    }

    /** So many ticks of it are over. */
    static void digest(ServerPlayer player, int ticks) {
        CompoundTag meal = meal(player);
        if (meal == null) return;
        meal.putInt(LEFT, Math.max(0, left(player) - ticks));
        save(player, meal);
        show(player);
    }

    static int left(ServerPlayer player) {
        CompoundTag meal = meal(player);
        return meal == null ? 0 : meal.getIntOr(LEFT, 0);
    }

    static boolean isDigesting(ServerPlayer player) {
        return meal(player) != null;
    }

    private static void show(ServerPlayer player) {
        if (left(player) <= 0) HudTimer.hide(player, TIMER);
        else if (SHOWN.add(player.getUUID())) HudTimer.show(player, TIMER, "Digesting", left(player), TailDevourerFx.WINE & 0xFFFFFF);
    }

    // =========================
    // What is kept
    // =========================

    /** The abilities they may choose one of: that Pathway's, up to the Sequence of the characteristic, without what they have already. */
    static List<AbilityCatalog.Power> choices(ServerPlayer player) {
        CompoundTag meal = meal(player);
        if (meal == null) return List.of();
        Set<String> had = new HashSet<>();
        for (Devoured.Kept one : Devoured.of(player)) had.add(one.id());
        return AbilityCatalog.soulPowers(meal.getStringOr(PATHWAY, ""), meal.getIntOr(SEQUENCE, 9)).stream().filter(power -> !had.contains(power.id())).toList();
    }

    /** It is digested: the list opens. An artifact asks nothing: all that was in it is theirs. */
    static void choose(ServerPlayer player) {
        CompoundTag meal = meal(player);
        if (meal == null) return;
        String keeps = meal.getStringOr(KEEPS, "");
        if (!keeps.isEmpty()) {
            keeps(player, java.util.Arrays.stream(keeps.split("\n")).map(Devoured::resolve).filter(java.util.Objects::nonNull).toList(), ARTIFACT);
            return;
        }
        List<AbilityCatalog.Power> choices = choices(player);
        if (choices.isEmpty()) {
            keeps(player, List.of(), CHARACTERISTIC);
            return;
        }
        ASKS.put(player.getUUID(), player.level().getGameTime() + ASKS_AGAIN);
        AbilityList list = AbilityList.create("tail_devourer_meal").title("It tasted of the " + meal.getStringOr(PATHWAY, "") + ". Which ability do you keep?")
                .hint("For good. The rest of it is only food.");
        for (AbilityCatalog.Power power : choices) {
            list.row(StoringArtifactItem.icon(power), AbilityCatalog.shortName(power), "Sequence " + power.sequence());
            if (power.cast().entry() != null) list.description(power.cast().entry().description(player));
        }
        list.onPick((picker, picks) -> { if (!picks.isEmpty() && picks.getFirst() < choices.size()) keep(picker, choices.get(picks.getFirst())); })
                .onCancel(one -> Spells.tell(one, Component.literal("It can wait. You will be asked again."))).open(player);
    }

    /** This one of the choices is theirs, and the rest is digested. False: there is nothing to choose. */
    static boolean keep(ServerPlayer player, AbilityCatalog.Power power) {
        if (meal(player) == null || left(player) > 0 || choices(player).stream().noneMatch(one -> one.id().equals(power.id()))) return false;
        keeps(player, List.of(power), CHARACTERISTIC);
        return true;
    }

    private static void keeps(ServerPlayer player, List<AbilityCatalog.Power> powers, String source) {
        CompoundTag meal = meal(player);
        String from = meal.getStringOr(FROM, ""), pathway = meal.getStringOr(PATHWAY, "");
        save(player, null);
        ASKS.remove(player.getUUID());
        HudTimer.hide(player, TIMER);
        AbilityCatalog.Power strongest = null;
        for (AbilityCatalog.Power power : powers) {
            if (!Devoured.keep(player, power, source, from, Devoured.FOREVER)) continue;
            TailDevourerHunger.addAppetite(player, 1);
            if (strongest == null || power.sequence() < strongest.sequence()) strongest = power;
            Spells.tell(player, Component.literal(AbilityCatalog.shortName(power) + " is yours for good."));
        }
        if (strongest == null) TailDevourerHunger.addAppetite(player, 1);              // it was eaten all the same
        growHead(player, pathway, meal.getIntOr(SEQUENCE, 9), strongest == null ? "" : strongest.id());
    }

    // =========================
    // The head it grows
    // =========================

    private static void growHead(ServerPlayer player, String pathway, int sequence, String id) {
        if (Heads.grow(player, pathway, sequence, id)) {
            headIsThere(player, pathway);
            return;
        }
        AbilityList list = AbilityList.create("tail_devourer_heads").title("You have eight heads. Which one makes room for the " + pathway + "?")
                .hint("You keep its ability. Close this to keep all eight.");
        for (Heads.Grown head : Heads.of(player)) list.row(TailDevourerFx.SMALL + "head", head.pathway(), describe(head));
        list.onPick((picker, picks) -> { if (!picks.isEmpty()) replaceHead(picker, picks.getFirst(), pathway, sequence, id); }).open(player);
    }

    /** That head gives way to the new one. */
    static void replaceHead(ServerPlayer player, int slot, String pathway, int sequence, String id) {
        if (Heads.drop(player, slot) != null && Heads.grow(player, pathway, sequence, id)) headIsThere(player, pathway);
    }

    private static void headIsThere(ServerPlayer player, String pathway) {
        if (!TailDevourer.isTailDevourer(player, TailDevourer.HYDRA)) {
            Spells.tell(player, Component.literal("Something of the " + pathway + " stirs behind your shoulder. It will be a head at Sequence 3."));
            return;
        }
        int slot = Heads.of(player).size() - 1;
        TailDevourerFxHigher.headGrows(player, player.level(), slot, Heads.of(player).get(slot).rgb());
        Spells.tell(player, Component.literal("A head of the " + pathway + " grows from your neck."));
    }

    /** What it does, for a list. */
    static String describe(Heads.Grown head) {
        AbilityCatalog.Power power = head.id().isEmpty() ? null : Devoured.resolve(head.id());
        return (power == null ? "It breathes" : AbilityCatalog.shortName(power)) + (Heads.isDelicacy(head.pathway()) ? ", a delicacy" : "");
    }

    // =========================
    // What the artifacts leave behind
    // =========================

    private static AbilityWheel.Result purification(ServerPlayer player, ServerLevel sl) {
        SunBroochItem.purify(sl, player, TailDevourer.growth(player, TailDevourer.SEA_MONSTER));
        return AbilityWheel.Result.DONE;
    }

    private static AbilityWheel.Result monocle(ServerPlayer player, ServerLevel sl) {
        return MonocleItem.look(sl, player) ? AbilityWheel.Result.DONE : TailDevourer.refuse(player, "There is nobody to look at.");
    }

    // =========================
    // Saved with the player
    // =========================

    private static CompoundTag meal(ServerPlayer player) {
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        return kept.contains(MEAL) ? kept.getCompoundOrEmpty(MEAL) : null;
    }

    private static void save(ServerPlayer player, CompoundTag meal) {
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        if (meal == null) kept.remove(MEAL);
        else kept.put(MEAL, meal);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    private static int rgbOf(CompoundTag meal) {
        return 0xFF000000 | ProfanePresbyter.pathwayColor(meal.getStringOr(PATHWAY, ""));
    }

    static void clearState(Player player) {
        SHOWN.remove(player.getUUID());
    }
}
