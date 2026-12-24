package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import org.jspecify.annotations.Nullable;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAutoKit;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Devoured;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.combat.MobTricks;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Key 5, Depriver (Sequence 5): swallow, spit, and take abilities from the living. What lies in the Stomach is in Morsels, the open mouth in
 * combat/Maw, eaten abilities in combat/Devoured, the tricks of ordinary creatures in combat/MobTricks, everything foul in Foulness.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerDepriver implements TailDevourerPart {

    // =========================
    // Numbers
    // =========================
    static final int SWALLOW_COST = 2500;
    static final int SPIT_COST = 1200;
    static final int DEPRIVE_COST = 4000;
    static final int CORRUPTION_COST = 3000;
    static final int DIGEST_COST = 0;
    static final int STOMACH_COST = 0;

    static final int SWALLOW_TICKS = 50;
    static final int ALL_SIDES = TailDevourer.HYDRA;
    static final double RANGE = 16;
    /** How long a stripped ability is gone if nobody bites, and how long one eaten from a player stays (ticks). */
    static final int STRIPPED_TICKS = 900, BORROWED_TICKS = 12000;
    /** Most dangerous: what an ability is worth for each Sequence, for its price, for having just been used (within so many ticks). */
    private static final double PER_SEQUENCE = 10, PER_PRICE = 4, JUST_NOW = 25, LATELY = 12, HURTS = 20, HINDERS = 12;
    private static final int NOW = 100;

    private static final String STRIPPED_CLOCK = "tail_devourer_stripped", LOST_CLOCK = "tail_devourer_lost", MENU = "tail_devourer_stomach", CHOICE = "tail_devourer_choice";

    /** Somebody without some abilities, and whose teeth they must fear. */
    private record Stripped(LivingEntity target, LivingEntity eater, List<AbilityCatalog.Power> powers, long until) {}

    /** By target. */
    private static final Map<UUID, Stripped> STRIPPED = new HashMap<>();

    @Override public void setUp() {
        Morsels.setUp();
        Devoured.addReturnListener(owner -> { if (owner.level() instanceof ServerLevel sl) TailDevourerFxHigher.abilityReturns(owner, sl); });
        Stomach.addListener((owner, sl, morsel, what) -> {
            if (!TailDevourer.isTailDevourer(owner, TailDevourer.DEPRIVER)) return;
            if (what == Stomach.Change.DIGESTED) TailDevourerFxHigher.digested(owner, sl, morsel.rgb);
            if (what != Stomach.Change.OVEREATEN) return;
            TailDevourerFxHigher.overeats(owner, sl, morsel.rgb);
            Spells.tell(owner, Component.literal("One too many: " + morsel.name + " goes off inside you."));
        });
    }

    // =========================
    // Swallow
    // =========================

    static AbilityWheel.Result swallow(ServerPlayer player, ServerLevel sl) {
        if (Maw.isOpen(player)) return TailDevourer.refuse(player, "Your mouth is open already.");
        swallow((LivingEntity) player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** The mouth opens: whatever flies at the caster becomes a morsel. */
    static boolean swallow(LivingEntity caster, ServerLevel sl) {
        return swallow(caster, sl, SWALLOW_TICKS);
    }

    static boolean swallow(LivingEntity caster, ServerLevel sl, int ticks) {
        boolean allSides = TailDevourer.sequenceOf(caster) <= ALL_SIDES;
        Map<Maw.Taken, Stomach.Morsel> morsels = new HashMap<>();            // what each attack became
        boolean open = Maw.of(caster).ticks(ticks).allSides(allSides)
                .onTaken(taken -> {
                    Stomach.Morsel morsel = Morsels.of(taken);
                    morsels.put(taken, morsel);
                    TailDevourerFxHigher.swallowed(caster, sl, taken.from(), morsel.rgb);
                    Stomach.swallow(caster, morsel);
                })
                .onMore(taken -> {
                    Stomach.Morsel morsel = morsels.get(taken);
                    if (morsel != null) morsel.power = taken.power();
                })
                .onClose(() -> { if (caster.level() == sl) TailDevourerFxHigher.mawShuts(caster, sl); })
                .open();
        if (!open) return false;
        TailDevourerFxHigher.maw(caster, sl, ticks, allSides);
        return true;
    }

    // =========================
    // Spit
    // =========================

    static AbilityWheel.Result spit(ServerPlayer player, ServerLevel sl) {
        Stomach.Morsel morsel = Stomach.newest(player);
        if (morsel == null) return TailDevourer.refuse(player, "Your Stomach is empty.");
        if (!spit(player, morsel, sl)) return TailDevourer.refuse(player, morsel.name + " finds nobody to land on. Look at an enemy.");
        return AbilityWheel.Result.DONE;
    }

    /** This morsel leaves at whoever the player looks at. False: it stays inside. */
    static boolean spit(ServerPlayer player, Stomach.Morsel morsel, ServerLevel sl) {
        double range = TailDevourer.reach(player, Morsels.SPIT_RANGE);
        LivingEntity target = Spells.aimEnemy(player, sl, range);
        return spit(player, morsel, target, target == null ? Spells.aimPoint(player, sl, range) : target.getBoundingBox().getCenter(), sl);
    }

    /** target: may be null, then toward 'at'. */
    static boolean spit(LivingEntity caster, Stomach.Morsel morsel, LivingEntity target, Vec3 at, ServerLevel sl) {
        if (!Stomach.spit(caster, sl, morsel, target, at, TailDevourerHunger.fury(caster))) return false;
        TailDevourerFxHigher.spit(caster, sl, at, morsel.rgb);
        return true;
    }

    // =========================
    // Deprive
    // =========================

    static AbilityWheel.Result deprive(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, TailDevourer.reach(player, RANGE));
        if (target == null) return TailDevourer.refuse(player, "Look at the enemy whose power you want.");
        Stripped before = STRIPPED.get(target.getUUID());
        if (before != null && before.eater == player) return TailDevourer.refuse(player, "It is stripped already. Now bite it.");
        if (!mayReach(player, target)) return TailDevourer.refuse(player, "It is too far above you. That power would eat you.");
        if (deprive(player, target, sl) == 0) return TailDevourer.refuse(player, "It has no power that you could take.");
        return AbilityWheel.Result.DONE;
    }

    /** Nobody stronger at Sequence 5, one Sequence above from 4. */
    static boolean mayReach(LivingEntity caster, LivingEntity target) {
        if (!Beyonders.isBeyonder(target)) return true;
        int own = TailDevourer.sequenceOf(caster);
        return Beyonders.sequenceOf(target) >= own - (own <= TailDevourer.SEA_MONSTER ? 1 : 0);
    }

    /** How many abilities it takes at once. */
    static int strips(LivingEntity caster) {
        int own = TailDevourer.sequenceOf(caster);
        return own <= TailDevourer.HYDRA ? 3 : own <= TailDevourer.SEA_MONSTER ? 2 : 1;
    }

    /** The target cannot use its most dangerous abilities for 45 seconds. How many that were. */
    static int deprive(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        List<AbilityCatalog.Power> powers = dangers(target).stream().limit(strips(caster)).toList();
        if (powers.isEmpty() || !mayReach(caster, target)) return 0;
        for (AbilityCatalog.Power power : powers) Devoured.takeFrom(target, power, STRIPPED_TICKS, caster);
        STRIPPED.put(target.getUUID(), new Stripped(target, caster, powers, sl.getGameTime() + STRIPPED_TICKS));
        TailDevourerFxHigher.deprive(caster, target, sl, powers.size());
        String names = names(powers);
        Spells.tell(caster, Component.literal(target.getName().getString() + " has lost " + names + ". Bite it, and " + (powers.size() == 1 ? "it is" : "one of them is") + " yours."));
        Spells.tell(target, Component.literal(names + " is torn out of you. Do not let " + caster.getName().getString() + " bite you!"));
        if (caster instanceof Player player) HudTimer.show(player, STRIPPED_CLOCK, "Bite " + target.getName().getString(), STRIPPED_TICKS, TailDevourerFx.WINE & 0xFFFFFF);
        if (target instanceof Player player) HudTimer.show(player, LOST_CLOCK, "Keep away from its teeth", STRIPPED_TICKS, TailDevourerFx.WINE & 0xFFFFFF);
        return powers.size();
    }

    private static String names(List<AbilityCatalog.Power> powers) {
        return String.join(", ", powers.stream().map(AbilityCatalog::shortName).toList());
    }

    /** The ability of this one that threatens you most: of a Beyonder by its Sequence, price, and what it has just used; of a creature its trick. Null: none. */
    static AbilityCatalog.Power mostDangerous(LivingEntity one) {
        List<AbilityCatalog.Power> all = dangers(one);
        return all.isEmpty() ? null : all.getFirst();
    }

    /** Everything it could still use and that can be eaten, the most dangerous first. */
    static List<AbilityCatalog.Power> dangers(LivingEntity one) {
        if (!Beyonders.isBeyonder(one)) {
            AbilityCatalog.Power trick = MobTricks.left(one);
            return trick == null ? List.of() : List.of(trick);
        }
        List<AbilityCatalog.Power> all = new ArrayList<>(AbilityCatalog.soulPowers(Beyonders.pathwayOf(one), Beyonders.sequenceOf(one)));
        Casts.Cast last = Devoured.original(Casts.lastPerformed(one) != null ? Casts.lastPerformed(one) : Casts.last(one));
        String justUsed = last == null || last.combo() != null || last.entry() != null && last.wheel() == null ? "" : AbilityCatalog.id(last);
        if (one instanceof Mob mob) {
            List<MobAbility> known = MobAbilities.knownBy(mob);
            all.removeIf(power -> known.stream().noneMatch(ability -> !ability.isSupport() && isVersionOf(ability, power.cast())));
        } else if (!justUsed.isEmpty() && last.copyable() && all.stream().noneMatch(power -> power.id().equals(justUsed))) {
            AbilityCatalog.Power borrowed = Devoured.resolve(justUsed);              // stolen, grazed or eaten, and still in its hands
            if (borrowed != null) all.add(borrowed);
        }
        all.removeIf(power -> !Devoured.canBeEaten(power) || Devoured.isGone(one, power));
        long age = last == null ? Long.MAX_VALUE : one.level().getGameTime() - last.time();
        Map<String, Double> worth = new HashMap<>();
        for (AbilityCatalog.Power power : all) worth.put(power.id(), danger(one, power, power.id().equals(justUsed) ? age : Long.MAX_VALUE));
        all.sort(Comparator.comparingDouble(power -> -worth.get(power.id())));
        return all;
    }

    private static boolean isVersionOf(MobAbility ability, Casts.Cast cast) {
        if (cast.entry() != null) return ability.entry().equals(cast.entry().key());
        return ability.entry().isEmpty() && ability.key() == cast.key() && ability.sneak() == cast.sneak();
    }

    /** age: ticks since it used this very ability. */
    private static double danger(LivingEntity one, AbilityCatalog.Power power, long age) {
        String name = AbilityCatalog.shortName(power);
        AbilityWheel.Entry entry = power.cast().entry();
        String text = entry != null && one instanceof ServerPlayer player ? entry.description(player) : "";
        double danger = switch (MobAutoKit.kindOf(name, name + " | " + text)) {
            case BOLT, AREA -> HURTS;
            case CONTROL, CURSE, LIGHT, SUMMON -> HINDERS;
            default -> 0;
        };
        return danger + (9 - power.sequence()) * PER_SEQUENCE + Math.log10(1 + Devoured.costOf(power)) * PER_PRICE + (age <= NOW ? JUST_NOW : age <= Casts.KEPT ? LATELY : 0);
    }

    // =========================
    // The bite
    // =========================

    /** A bite: whatever was Deprived of this one is now eaten (called by TailDevourerGlutton.bitten). The target may be dead already. */
    static void bitten(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Stripped stripped = STRIPPED.get(target.getUUID());
        if (stripped == null || stripped.eater != caster || stripped.until <= sl.getGameTime()) return;
        forget(stripped);
        if (stripped.powers.size() == 1 || !(caster instanceof ServerPlayer player)) {
            eats(caster, target, sl, stripped.powers, stripped.powers.getFirst());
            return;
        }
        AbilityList list = AbilityList.create(CHOICE).title("Which one do you keep?").hint("The others go back to " + target.getName().getString() + ".");
        for (AbilityCatalog.Power power : stripped.powers) {
            boolean had = Devoured.has(player, power.id());
            list.row(power.icon(), AbilityCatalog.shortName(power), had ? "You have it already" : "Sequence " + power.sequence() + " \u00b7 key " + Devoured.keyOf(power)).locked(had)
                    .description(power.cast().entry() == null ? power.name() : power.cast().entry().description(player));
        }
        list.onPick((picker, picks) -> chooses(picker, target, stripped, stripped.powers.get(picks.getFirst()), sl)).onCancel(picker -> chooses(picker, target, stripped, stripped.powers.getFirst(), sl)).open(player);
    }

    /** Whoever thinks for too long finds that it has gone back. */
    private static void chooses(ServerPlayer player, LivingEntity target, Stripped stripped, AbilityCatalog.Power kept, ServerLevel sl) {
        LivingEntity victim = now(target);
        if (sl.getGameTime() > stripped.until || victim == null) Spells.tell(player, Component.literal("Too late. It has slipped back to its owner."));
        else eats(player, victim, sl, stripped.powers, kept);
    }

    /** A player who has died or joined again since has a new body. Null: they have left the game. */
    private static @Nullable LivingEntity now(LivingEntity one) {
        if (!(one instanceof ServerPlayer player)) return one;
        ServerPlayer body = player.level().getServer().getPlayerList().getPlayer(player.getUUID());
        return body != null ? body : player.isRemoved() ? null : player;
    }

    private static void goesBack(Stripped stripped) {
        LivingEntity victim = now(stripped.target);
        if (victim != null && !victim.isRemoved()) stripped.powers.forEach(power -> Devoured.giveBack(victim, power));
    }

    /** One is kept, for good from a mob and for 10 minutes from a player, and the rest go back. */
    static boolean eats(LivingEntity caster, LivingEntity target, ServerLevel sl, List<AbilityCatalog.Power> stripped, AbilityCatalog.Power kept) {
        for (AbilityCatalog.Power power : stripped) if (power != kept) Devoured.giveBack(target, power);
        if (!Devoured.eat(caster, target, kept, BORROWED_TICKS)) {
            Devoured.giveBack(target, kept);
            Spells.tell(caster, Component.literal("You have eaten " + AbilityCatalog.shortName(kept) + " before."));
            return false;
        }
        boolean borrowed = target instanceof Player;
        TailDevourerFxHigher.abilityEaten(caster, target, sl, TailDevourerFx.WINE);
        if (caster instanceof ServerPlayer player) {
            if (!borrowed) TailDevourerHunger.addAppetite(player, 1);
            Spells.tell(player, Component.literal(AbilityCatalog.shortName(kept) + " is yours" + (borrowed ? " for " + BORROWED_TICKS / 1200 + " minutes" : "") + ". It is on your key " + Devoured.keyOf(kept) + "."));
        }
        Spells.tell(target, Component.literal("Your " + AbilityCatalog.shortName(kept) + " has been eaten. It comes back in " + BORROWED_TICKS / 1200 + " minutes, when you advance, or when whoever ate it dies."));
        return true;
    }

    private static void forget(Stripped stripped) {
        STRIPPED.remove(stripped.target.getUUID(), stripped);
        if (stripped.eater instanceof Player player) HudTimer.hide(player, STRIPPED_CLOCK);
        if (stripped.target instanceof Player player) HudTimer.hide(player, LOST_CLOCK);
    }

    static boolean isStripped(LivingEntity one) {
        return STRIPPED.containsKey(one.getUUID());
    }

    // =========================
    // Eat Corruption, Digest
    // =========================

    static AbilityWheel.Result eatCorruption(ServerPlayer player, ServerLevel sl) {
        double range = TailDevourer.reach(player, RANGE);
        LivingEntity friend = Spells.aimAlly(player, sl, range), enemy = Spells.aimEnemy(player, sl, range);
        LivingEntity sick = friend != null && Foulness.isFoul(friend) ? friend : enemy != null && Foulness.isFoul(enemy) ? enemy : player;
        if (!eatCorruption(player, sick, sl)) return TailDevourer.refuse(player, "There is nothing foul on them, nor on you.");
        return AbilityWheel.Result.DONE;
    }

    /** Everything foul on it becomes one morsel. False when there is nothing. */
    static boolean eatCorruption(LivingEntity caster, LivingEntity sick, ServerLevel sl) {
        Foulness foul = Foulness.drawnFrom(sick);
        if (foul == null) return false;
        TailDevourerFxHigher.eatCorruption(caster, sick, sl);
        Stomach.swallow(caster, Morsels.corruption(foul));
        return true;
    }

    static AbilityWheel.Result digest(ServerPlayer player, ServerLevel sl) {
        if (Stomach.of(player).isEmpty()) return TailDevourer.refuse(player, "Your Stomach is empty.");
        if (Stomach.digestAll(player, sl) == 0) return TailDevourer.refuse(player, "What is in there takes its time.");
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // The Stomach
    // =========================

    static AbilityWheel.Result theStomach(ServerPlayer player, ServerLevel sl) {
        openStomach(player, sl);
        return AbilityWheel.Result.FREE;
    }

    /** One row of the screen: what a click and a right click do. */
    private record Row(Consumer<ServerPlayer> click, Consumer<ServerPlayer> letGo) {}

    static void openStomach(ServerPlayer player, ServerLevel sl) {
        AbilityList list = AbilityList.create(MENU).title("The Stomach (" + Stomach.of(player).size() + " of " + Stomach.room(player) + ")")
                .hint("Click a morsel to spit it. Right-click anything to let it go for good.");
        List<Row> rows = new ArrayList<>();
        for (Stomach.Morsel morsel : Morsels.menu(player)) morselRow(list, rows, morsel, sl);
        for (Devoured.Kept kept : Devoured.of(player)) abilityRow(list, rows, player, kept);
        for (String dish : Dishes.eaten(player).stream().sorted().toList()) dishRow(list, rows, dish);
        for (TailDevourerHydra.Head head : TailDevourerHydra.heads(player)) headRow(list, rows, head);
        if (rows.isEmpty()) {
            Spells.tell(player, Component.literal("There is nothing in you but hunger."));
            return;
        }
        list.onPick((picker, picks) -> rows.get(picks.getFirst()).click.accept(picker)).onAltPick((picker, index) -> rows.get(index).letGo.accept(picker)).open(player);
    }

    private static void morselRow(AbilityList list, List<Row> rows, Stomach.Morsel morsel, ServerLevel sl) {
        list.row(Morsels.icon(morsel), morsel.name, "Morsel \u00b7 " + Morsels.describe(morsel))
                .description("Click: spit it at whoever you look at, for " + SPIT_COST + ". Right-click: let it go, and nothing comes of it.");
        rows.add(new Row(player -> spitFromMenu(player, morsel), player -> sure(player, sl, morsel.name, "It is gone, and feeds nobody.", () -> letGo(player, morsel))));
    }

    /** As Spit, for a certain one. */
    private static void spitFromMenu(ServerPlayer player, Stomach.Morsel morsel) {
        if (!(player.level() instanceof ServerLevel sl) || !Stomach.of(player).contains(morsel)) return;
        if (SoulCore.getSpirituality(player) < Spells.costFor(player, SPIT_COST)) {
            Spells.paySpirituality(player, SPIT_COST);                              // takes nothing, only says so
            return;
        }
        if (spit(player, morsel, sl)) Spells.paySpirituality(player, SPIT_COST);
        else TailDevourer.refuse(player, morsel.name + " finds nobody to land on. Look at an enemy.");
    }

    /** Whatever lives in there gets out unharmed. */
    private static void letGo(ServerPlayer player, Stomach.Morsel morsel) {
        if (!(player.level() instanceof ServerLevel sl) || !Stomach.remove(player, morsel)) return;
        if (morsel.thing instanceof Morsels.Life life) life.released(player, sl, morsel);
    }

    private static void abilityRow(AbilityList list, List<Row> rows, ServerPlayer owner, Devoured.Kept kept) {
        AbilityCatalog.Power power = kept.power();
        if (power == null) return;
        String name = AbilityCatalog.shortName(power);
        list.row(power.icon(), name, "Eaten \u00b7 key " + Devoured.keyOf(power) + (kept.isBorrowed() ? " \u00b7 goes back in " + Devoured.clock(kept.ticksLeft()) : ""))
                .description(Devoured.describe(owner, kept, power));
        Consumer<ServerPlayer> gone = player -> sure(player, player.level(), name, kept.isBorrowed() ? "It goes back to its owner." : "You lose this ability, and 1 Appetite.", () -> {
            if (Devoured.forget(player, kept.id()) && !kept.isBorrowed() && !growsAHead(player, kept.id())) TailDevourerHunger.addAppetite(player, -1);
        });
        rows.add(new Row(gone, gone));
    }

    /** The Appetite of a head's ability belongs to the head. */
    private static boolean growsAHead(ServerPlayer player, String id) {
        return Heads.of(player).stream().anyMatch(head -> head.id().equals(id));
    }

    private static void dishRow(AbilityList list, List<Row> rows, String key) {
        String kind = key.substring(0, key.indexOf('/')), id = key.substring(kind.length() + 1);
        Dishes.Dish dish = kind.equals("signature") ? Dishes.signatureDish(Signatures.byId(id)) : kind.equals("beyonder") ? Dishes.beyonderDish(id) : Dishes.fieldDish(id, List.of());
        if (dish == null) return;
        String icon = TailDevourerFx.SMALL + (kind.equals("signature") ? "dish_" + id : kind.equals("beyonder") ? "dish_beyonder" : "taste_" + id);
        list.row(icon, dish.name(), "Dish, for good").description(Kitchen.about(dish));
        Consumer<ServerPlayer> gone = player -> sure(player, player.level(), dish.name(), "You lose what it gave you, its aftertaste, and 1 Appetite.", () -> {
            if (!Dishes.hasEaten(player, key)) return;
            Traits.takeIf(player, held -> held.source().equals("dish/" + key) || held.source().equals("aftertaste/" + key));
            TailDevourerHunger.addAppetite(player, -1);
        });
        rows.add(new Row(gone, gone));
    }

    private static void headRow(AbilityList list, List<Row> rows, TailDevourerHydra.Head head) {
        AbilityCatalog.Power power = head.id().isEmpty() ? null : Devoured.resolve(head.id());
        String name = head.pathway() + " head";
        list.row(TailDevourerFx.SMALL + (head.fallenFor() > 0 ? "head_fallen" : "head"), name,
                        (power == null ? "Breathes" : "Casts " + AbilityCatalog.shortName(power)) + (head.fallenFor() > 0 ? " \u00b7 back in " + Devoured.clock(head.fallenFor()) : ""))
                .description("It strikes by itself in Nine Strikes. A blow that would kill you takes a head instead.");
        Consumer<ServerPlayer> gone = player -> sure(player, player.level(), name, "You lose the head, what it casts, and 1 Appetite.", () -> {
            if (TailDevourerHydra.heads(player).stream().noneMatch(one -> one.slot() == head.slot() && one.pathway().equals(head.pathway()) && one.id().equals(head.id()))) return;
            Heads.drop(player, head.slot());
            if (!head.id().isEmpty()) Devoured.forget(player, head.id());
            TailDevourerHunger.addAppetite(player, -1);
        });
        rows.add(new Row(gone, gone));
    }

    /** Asks once more before something is gone for good, then the screen is there again. */
    private static void sure(ServerPlayer player, ServerLevel sl, String name, String what, Runnable action) {
        AbilityList.create(CHOICE).title("Let go of " + name + "?")
                .row(TailDevourerFx.SMALL + "appetite", "Let it go for good", what)
                .row("", "Keep it", "")
                .onPick((picker, picks) -> {
                    if (picks.getFirst() == 0) action.run();
                    openStomach(picker, sl);
                })
                .onCancel(picker -> openStomach(picker, sl)).open(player);
    }

    // =========================
    // Time
    // =========================

    @Override public void serverTick(long time) {
        if (STRIPPED.isEmpty()) return;
        for (Stripped stripped : List.copyOf(STRIPPED.values())) {
            LivingEntity target = stripped.target, eater = stripped.eater;
            if (stripped.until <= target.level().getGameTime() || target.isRemoved() && !(target instanceof Player) || !eater.isAlive() || eater.isRemoved()) {
                forget(stripped);
                goesBack(stripped);
            } else if (time % 20 == 0 && target.isAlive() && target.level() instanceof ServerLevel sl) TailDevourerFxHigher.deprived(eater, target, sl);
        }
    }

    @Override public void clearState(Player player) {
        Maw.close(player);
        for (Stripped stripped : List.copyOf(STRIPPED.values())) {
            if (stripped.eater != player) continue;
            forget(stripped);
            goesBack(stripped);
        }
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override public void stops() {
        STRIPPED.clear();
    }
}
