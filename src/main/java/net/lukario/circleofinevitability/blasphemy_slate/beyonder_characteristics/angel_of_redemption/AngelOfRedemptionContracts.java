package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.Bestiary;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.ContractBurden;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.Creature;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.Price;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.ritual.Worship;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Seal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 3, the Contract Book (Contractee 7): a list. Two fixed rows (Sign a Contract, Annul a Contract), then one row per
 * Contract. Picking a Contract readies it; the key alone casts the readied one at its own cost.
 *
 * Signing works only while a Summoning Dance spirit is in you: its terms open in the Mystical Language of Fate (the
 * list in enchanting glyphs, plain under the mouse) with Sign, Negotiate (once, a luck roll) and Refuse. A Contract
 * costs SIGN_COST spirituality and its creature's Price once, and leaves its ContractBurden for as long as it holds
 * (and BURDEN_LINGERS after it is annulled). Worshipping the Circle at friendship BACKING_FRIENDSHIP or more is "the
 * backing of a great figure": every price a step cheaper.
 *
 * Saved on the player (kept through death): the Contracts, the readied one and the lingering burdens.
 * Choices the design left open (ETERNAL_AEON.md, "Questions for luka"), each one constant to change:
 *   SIGN_ONLY_WHILE_POSSESSED  true: you dance a spirit in, then sign it (the doc's proposal); false: sign any Bestiary
 *                              creature you look at.
 *   BURDENS_PERMANENT          true: a burden lasts while the Contract holds; false: it fades after BURDEN_FADES.
 */
public final class AngelOfRedemptionContracts {

    private AngelOfRedemptionContracts() {}

    static final boolean SIGN_ONLY_WHILE_POSSESSED = true;
    static final boolean BURDENS_PERMANENT = true;
    static final int BURDEN_FADES = 72000;                   // (if not permanent) three in-game days

    static final int SIGN_SEQUENCE = AngelOfRedemption.CONTRACTEE;
    static final int SIGN_COST = 400;
    static final double SIGN_REACH = 8;                      // (if not only while possessed) how far you sign what you look at
    static final int HELD_CONTRACTEE = 3, HELD_EXTRA = 2;    // a Contractee holds 3, and 2 more with doubled burdens
    static final int HELD_ASCETIC = 8;
    static final int HELD_APPROPRIATOR = 12;
    static final int BURDEN_LINGERS = 24000;                 // one in-game day after annulling
    static final int BACKING_FRIENDSHIP = 50;
    static final double CHEAPER = 0.5, DEARER = 1.5;         // a negotiated step
    static final int BEYONDER_LEAVES_ALONE = 6000;           // a signed Beyonder mob forgets you for 5 minutes
    static final String SUPPRESSED_AS = "angel_of_redemption_contracts";   // the id Suppression knows burdens by

    static final String DATA = "angel_of_redemption_contracts";
    static final String LIST = "eternal_aeon_contract_book";

    /** One signed Contract. */
    public record Contract(String uid, String key, String name, int status, ContractBurden burden, boolean heart, long signed) {
        String save() {
            return String.join("\t", uid, key, name, Integer.toString(status), burden.name(), heart ? "1" : "0", Long.toString(signed));
        }

        static Contract load(String line) {
            String[] p = line.split("\t");
            if (p.length < 7) return null;
            try {
                return new Contract(p[0], p[1], p[2], Integer.parseInt(p[3]), ContractBurden.valueOf(p[4]), p[5].equals("1"), Long.parseLong(p[6]));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }

        public Creature creature() {
            return Bestiary.byKey(key);
        }
    }

    /** Terms being read: who, what it costs now, and whether it was haggled over already. */
    private record Terms(Creature creature, Price price, boolean negotiated, LivingEntity from) {}

    private static final Map<UUID, Terms> TERMS = new HashMap<>();

    static {
        Casts.addListener((caster, sl, cast) -> {                // Show Off, The Deep Listens: every cast
            for (Held held : burdens(caster)) held.burden().cast(caster, sl, held.weight());
        });
    }

    // =========================
    // What is saved
    // =========================

    private static CompoundTag data(Player player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(DATA)) all.put(DATA, new CompoundTag());
        return all.getCompoundOrEmpty(DATA);
    }

    public static List<Contract> contracts(Player player) {
        String saved = data(player).getStringOr("list", "");
        if (saved.isEmpty()) return List.of();
        return Arrays.stream(saved.split("\n")).map(Contract::load).filter(java.util.Objects::nonNull).toList();
    }

    private static void setContracts(Player player, List<Contract> contracts) {
        data(player).putString("list", String.join("\n", contracts.stream().map(Contract::save).toList()));
    }

    /** How many Contracts this player can hold at once. */
    public static int capacity(Player player) {
        if (Beyonder.hasSequence(player, AngelOfRedemption.FATE_APPROPRIATOR)) return HELD_APPROPRIATOR;
        if (Beyonder.hasSequence(player, AngelOfRedemption.ASCETIC)) return HELD_ASCETIC;
        return HELD_CONTRACTEE + HELD_EXTRA;
    }

    /** Burdens lingering after an annulment: burden -> until (game time). */
    private static Map<ContractBurden, Long> lingering(Player player) {
        Map<ContractBurden, Long> found = new java.util.EnumMap<>(ContractBurden.class);
        String saved = data(player).getStringOr("lingering", "");
        if (saved.isEmpty()) return found;
        for (String line : saved.split("\n")) {
            String[] p = line.split("\t");
            try {
                found.put(ContractBurden.valueOf(p[0]), Long.parseLong(p[1]));
            } catch (RuntimeException ignored) {}
        }
        return found;
    }

    private static void setLingering(Player player, Map<ContractBurden, Long> lingering) {
        List<String> lines = new ArrayList<>();
        lingering.forEach((burden, until) -> lines.add(burden.name() + "\t" + until));
        data(player).putString("lingering", String.join("\n", lines));
    }

    /** A burden on a player now, with how hard it bites. */
    public record Held(ContractBurden burden, double weight) {}

    /** Every burden on this player now: one per Contract, and the lingering ones. */
    public static List<Held> burdens(Player player) {
        List<Held> held = new ArrayList<>();
        if (!player.getPersistentData().contains(DATA)) return held;
        double softened = Suppression.remaining(player, SUPPRESSED_AS);
        List<Contract> contracts = contracts(player);
        long now = player.level().getGameTime();
        for (int i = 0; i < contracts.size(); i++) {
            Contract contract = contracts.get(i);
            if (!BURDENS_PERMANENT && now - contract.signed() > BURDEN_FADES) continue;
            double weight = i >= HELD_CONTRACTEE && !Beyonder.hasSequence(player, AngelOfRedemption.ASCETIC) ? 2 : 1;
            held.add(new Held(contract.burden(), weight * softened));
        }
        lingering(player).forEach((burden, until) -> {
            if (until > now) held.add(new Held(burden, softened));
        });
        return held;
    }

    // =========================
    // The book
    // =========================

    static void openBook(ServerPlayer player) {
        List<Contract> contracts = contracts(player);
        String ready = data(player).getStringOr("ready", "");
        AbilityList list = AbilityList.create(LIST)
                .title("Contract Book · " + contracts.size() + "/" + capacity(player))
                .hint("Click a Contract to ready it; the key alone casts it.")
                .row(AngelOfRedemptionFx.icon("sign_a_contract"), "Sign a Contract",
                        SIGN_ONLY_WHILE_POSSESSED ? (AngelOfRedemptionDance.possessed(player) ? "the spirit of " + AngelOfRedemptionDance.possessedName(player) + " is in you"
                                : "dance a spirit into you first") : "sign the creature you look at")
                .description("While a spirit possesses you, bind it in the Mystical Language of Fate and keep its power for good. "
                        + "It costs " + SIGN_COST + " spirituality and the creature's price, and leaves its burden. Read the terms before you sign.")
                .row(AngelOfRedemptionFx.icon("annul_a_contract"), "Annul a Contract", "free · its burden lingers a day")
                .description("Tear up one of your Contracts. Its power leaves at once; its burden lingers for a day.");
        for (Contract contract : contracts) {
            Creature creature = contract.creature();
            String power = creature == null ? "(lost)" : creature.power().name();
            int cost = creature == null ? 0 : creature.power().cost();
            list.row(AngelOfRedemptionFx.icon("contract"), power + " · " + contract.name(),
                            "Sequence " + contract.status() + " · " + (cost < 0 ? "its own cost" : cost + " spirituality") + " · " + contract.burden().title())
                    .marked(contract.uid().equals(ready))
                    .description((creature == null ? "" : creature.power().description() + " ") + "Burden: " + contract.burden().words() + ".");
        }
        list.onPick((picker, picks) -> {
            int pick = picks.getFirst();
            if (pick == 0) signContract(picker);
            else if (pick == 1) openAnnul(picker);
            else {
                Contract chosen = contracts.get(pick - 2);
                data(picker).putString("ready", chosen.uid());
                Spells.tell(picker, Component.literal("Ready: " + (chosen.creature() == null ? chosen.name() : chosen.creature().power().name())
                        + ". Press the key to cast it."));
            }
        });
        list.open(player);
        if (player.level() instanceof ServerLevel sl) {
            AngelOfRedemptionFx.unfold(sl, AngelOfRedemptionFx.CONTRACT_BOOK, player.position().add(Spells.flatLook(player).scale(0.8)).add(0, 1.2, 0),
                    player.getYRot(), 0.6f, 8, 30);
            bookLook(sl, player);
        }
    }

    /** The key alone: the readied Contract's power, at its own cost. */
    static void castReady(ServerPlayer player, ServerLevel sl) {
        String ready = data(player).getStringOr("ready", "");
        Contract contract = contracts(player).stream().filter(c -> c.uid().equals(ready)).findFirst().orElse(null);
        if (contract == null) {
            Spells.tell(player, Component.literal(contracts(player).isEmpty()
                    ? "You hold no Contracts. Dance a spirit into you, then sign it (sneak + key)."
                    : "No Contract is ready. Sneak + press the key to ready one."));
            return;
        }
        Creature creature = contract.creature();
        if (creature == null) {
            Spells.tell(player, Component.literal("The Contract with " + contract.name() + " no longer answers."));
            return;
        }
        if (castPower(player, sl, creature.power(), contract.status(), contract.name())) {
            callLook(sl, player);
            AngelOfRedemption.counted(player, sl);
        }
    }

    /**
     * Casts a creature's power (a Contract's, or a possessing spirit's) at the creature's status, paying its cost
     * (halved on the End). True if it went off.
     */
    static boolean castPower(ServerPlayer player, ServerLevel sl, Creature.Power power, int status, String name) {
        if (Seal.isSealed(player) || Exile.isExiled(player)) {
            Spells.tell(player, Component.literal("Cut off from the Spirit World, your Contracts do not answer."));
            return false;
        }
        int cost = power.cost() < 0 ? 0 : AngelOfRedemption.cost(player, power.cost());
        if (cost > 0 && SoulCore.getSpirituality(player) < Spells.costFor(player, cost)) {
            Spells.paySpirituality(player, cost);                          // takes nothing, only says so
            return false;
        }
        boolean wentOff = power.cast().cast(player, sl, status);
        if (wentOff && cost > 0) Spells.paySpirituality(player, cost);
        return wentOff;
    }

    // =========================
    // Signing
    // =========================

    static void signContract(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        if (contracts(player).size() >= capacity(player)) {
            Spells.tell(player, Component.literal("Your Contract Book is full (" + capacity(player) + "). Annul one first."));
            return;
        }
        Creature spirit;
        LivingEntity from;
        if (SIGN_ONLY_WHILE_POSSESSED) {
            spirit = AngelOfRedemptionDance.possessing(player);
            from = AngelOfRedemptionDance.possessedFrom(player, sl);
            if (spirit == null) {
                Spells.tell(player, Component.literal("No spirit is in you. Dance one in with the Summoning Dance, then sign it."));
                return;
            }
        } else {
            from = Spells.aimLiving(player, sl, SIGN_REACH, false, e -> !(e instanceof Player));
            spirit = from == null ? null : Bestiary.of(from, player.getRandom());
            if (spirit == null) {
                Spells.tell(player, Component.literal("Look at a creature of the Bestiary to sign it."));
                return;
            }
        }
        if (spirit.type() == null && from != null && Bestiary.spellsOf(from).size() > 1) {
            chooseSpell(player, spirit, from);                             // a Beyonder: pick the spell first
            return;
        }
        openTerms(player, spirit, firstPrice(player, spirit), false, from);
    }

    /** A Beyonder mob's spirit: which of its spells to keep. */
    private static void chooseSpell(ServerPlayer player, Creature spirit, LivingEntity from) {
        List<AbilityCatalog.Power> spells = Bestiary.spellsOf(from);
        AbilityList list = AbilityList.create(LIST + "_spell").title("Which of its spells will you keep?").glyphs(true);
        for (AbilityCatalog.Power spell : spells) list.row(spell.icon(), spell.name(), "Sequence " + spell.sequence());
        list.onPick((picker, picks) -> {
            Creature chosen = Bestiary.beyonder(from, spells.get(picks.getFirst()));
            openTerms(picker, chosen, firstPrice(picker, chosen), false, from);
        });
        list.open(player);
    }

    /** The price as first written: a step cheaper with the backing of the Circle. */
    static Price firstPrice(ServerPlayer player, Creature creature) {
        return backed(player) ? creature.price().scaled(CHEAPER) : creature.price();
    }

    /** Worships the Circle of Inevitability at friendship BACKING_FRIENDSHIP or more. */
    static boolean backed(ServerPlayer player) {
        return AngelOfRedemptionDance.CIRCLE_DEITY.equals(Worship.deityOf(player)) && Worship.friendshipOf(player) >= BACKING_FRIENDSHIP;
    }

    private static void openTerms(ServerPlayer player, Creature creature, Price price, boolean negotiated, LivingEntity from) {
        TERMS.put(player.getUUID(), new Terms(creature, price, negotiated, from));
        boolean doubled = contracts(player).size() >= HELD_CONTRACTEE && !Beyonder.hasSequence(player, AngelOfRedemption.ASCETIC);
        String terms = creature.power().name() + ": " + creature.power().description()
                + " Burden: " + creature.burden().words() + (doubled ? " (doubled: a Contractee's 4th and 5th Contracts weigh twice)." : ".");
        AbilityList list = AbilityList.create(LIST + "_terms")
                .title("Contract with " + creature.name() + (backed(player) ? " · backed by the Circle" : ""))
                .hint("The terms are written in the Mystical Language of Fate. Hover to read them.")
                .glyphs(true)
                .row(AngelOfRedemptionFx.icon("sign_a_contract"), "Sign", SIGN_COST + " spirituality, " + price.describe())
                .description(terms);
        if (!negotiated)
            list.row(AngelOfRedemptionFx.icon("contract"), "Negotiate", "once: your luck decides")
                    .description("Haggle once. Good luck may cut the price a step; bad luck may raise it.");
        list.row(AngelOfRedemptionFx.icon("annul_a_contract"), "Refuse", "the spirit keeps its power")
                .description("Walk away. The spirit stays until its time is up.");
        list.onPick((picker, picks) -> {
            int pick = picks.getFirst();
            if (pick == 0) sign(picker);
            else if (pick == 1 && !negotiated) negotiate(picker);
            else {
                TERMS.remove(picker.getUUID());
                Spells.tell(picker, Component.literal("You refuse the terms."));
            }
        });
        list.onCancel(picker -> TERMS.remove(picker.getUUID()));
        list.open(player);
        if (player.level() instanceof ServerLevel sl) {
            AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.FATE_GLYPHS, player.getEyePosition().add(Spells.flatLook(player).scale(1.2)),
                    player.getYRot(), AngelOfRedemptionFx.SLATE_LIGHT, 0.9f, 40);
            AngelOfRedemptionFx.scriptRise(sl, player.getEyePosition().add(Spells.flatLook(player).scale(1.2)), 8, 0.6, AngelOfRedemptionFx.SLATE_LIGHT);
        }
    }

    /** Once: luck decides whether the price moves a step down, a step up or not at all. */
    static void negotiate(ServerPlayer player) {
        Terms terms = TERMS.get(player.getUUID());
        if (terms == null) return;
        double luck = Luck.balance(player);
        double cut = Math.clamp(0.35 + luck / 200.0, 0.05, 0.9);
        double raise = luck < 0 ? Math.clamp(-luck / 200.0, 0.0, 0.5) : 0.1;
        double roll = player.getRandom().nextDouble();
        Price price = terms.price();
        if (roll < cut) {
            price = price.scaled(CHEAPER);
            Spells.tell(player, Component.literal("The spirit gives way: the price falls."));
        } else if (roll < cut + raise) {
            price = price.scaled(DEARER);
            Spells.tell(player, Component.literal("The spirit takes offence: the price rises."));
        } else {
            Spells.tell(player, Component.literal("The spirit will not move."));
        }
        openTerms(player, terms.creature(), price, true, terms.from());
    }

    /** Signs the terms being read: pays, binds, and the spirit leaves your body for the book. */
    static boolean sign(ServerPlayer player) {
        Terms terms = TERMS.remove(player.getUUID());
        if (terms == null || !(player.level() instanceof ServerLevel sl)) return false;
        Creature creature = terms.creature();
        if (SIGN_ONLY_WHILE_POSSESSED && AngelOfRedemptionDance.possessing(player) == null) {
            Spells.tell(player, Component.literal("The spirit has left you before you could sign."));
            return false;
        }
        if (contracts(player).size() >= capacity(player)) {
            Spells.tell(player, Component.literal("Your Contract Book is full."));
            return false;
        }
        int cost = AngelOfRedemption.cost(player, SIGN_COST);
        if (SoulCore.getSpirituality(player) < Spells.costFor(player, cost)) {
            Spells.paySpirituality(player, cost);
            return false;
        }
        Price.Part missing = terms.price().missing(player);
        if (missing != null) {
            Spells.tell(player, Component.literal("You cannot pay: " + missing.describe() + "."));
            return false;
        }
        String uid = UUID.randomUUID().toString().substring(0, 8);
        Spells.paySpirituality(player, cost);
        terms.price().pay(player, uid);
        Contract contract = new Contract(uid, creature.key(), creature.name(), creature.status(), creature.burden(),
                terms.price().takesMaxHearts(), sl.getGameTime());
        List<Contract> all = new ArrayList<>(contracts(player));
        all.add(contract);
        setContracts(player, all);
        data(player).putString("ready", uid);
        if (SIGN_ONLY_WHILE_POSSESSED) AngelOfRedemptionDance.endPossession(player, sl, false);
        if (terms.from() instanceof Mob mob && mob.isAlive() && creature.type() == null) Forgotten.apply(mob, player, BEYONDER_LEAVES_ALONE);
        Vec3 front = player.position().add(Spells.flatLook(player).scale(0.9)).add(0, 1.1, 0);
        AngelOfRedemptionFx.unfold(sl, AngelOfRedemptionFx.CONTRACT_BOOK, front, player.getYRot(), 0.7f, 10, 50);
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.CONTRACT_QUILL, front.add(0, 0.4, 0), player.getYRot(), AngelOfRedemptionFx.THORN_BLACK, 0.7f, 40);
        signLook(sl, player, front);
        Spells.tell(player, Component.literal("Contract signed with " + creature.name() + ": " + creature.power().name()
                + " is yours. Burden: " + creature.burden().words() + "."));
        AngelOfRedemption.counted(player, sl);
        return true;
    }

    // =========================
    // Annulling
    // =========================

    private static void openAnnul(ServerPlayer player) {
        List<Contract> contracts = contracts(player);
        if (contracts.isEmpty()) {
            Spells.tell(player, Component.literal("You hold no Contracts."));
            return;
        }
        AbilityList list = AbilityList.create(LIST + "_annul").title("Annul which Contract?")
                .hint("Its power leaves at once; its burden lingers for a day.");
        for (Contract contract : contracts) {
            Creature creature = contract.creature();
            list.row(AngelOfRedemptionFx.icon("contract"), (creature == null ? "?" : creature.power().name()) + " · " + contract.name(),
                    contract.burden().title());
        }
        list.onPick((picker, picks) -> annul(picker, contracts.get(picks.getFirst()).uid()));
        list.open(player);
    }

    /** Tears up a Contract: the power goes, the burden lingers BURDEN_LINGERS, a max heart paid comes back. */
    public static boolean annul(ServerPlayer player, String uid) {
        List<Contract> all = new ArrayList<>(contracts(player));
        Contract gone = all.stream().filter(c -> c.uid().equals(uid)).findFirst().orElse(null);
        if (gone == null) return false;
        all.remove(gone);
        setContracts(player, all);
        if (gone.heart()) Physique.remove(player, Attributes.MAX_HEALTH, Price.heartId(uid));
        Map<ContractBurden, Long> lingering = lingering(player);
        lingering.merge(gone.burden(), player.level().getGameTime() + BURDEN_LINGERS, Math::max);
        setLingering(player, lingering);
        if (player.level() instanceof ServerLevel sl) {
            AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.FATE_GLYPHS, player.getEyePosition().add(Spells.flatLook(player)), player.getYRot(),
                    AngelOfRedemptionFx.TULIP_CRIMSON, 0.8f, 24);
            annulLook(sl, player);
        }
        Spells.tell(player, Component.literal("The Contract with " + gone.name() + " is torn. Its burden lingers for a day."));
        return true;
    }

    // =========================
    // Burdens at work
    // =========================

    /** Once a second for every player who has ever signed: burdens, and max hearts paid. */
    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (!player.getPersistentData().contains(DATA)) return;
        for (Contract contract : contracts(player))
            if (contract.heart())
                Physique.keep(player, Attributes.MAX_HEALTH, Price.heartId(contract.uid()), -2.0,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE, true);
        for (Held held : burdens(player)) held.burden().second(player, sl, held.weight());
        Map<ContractBurden, Long> lingering = lingering(player);
        if (lingering.values().removeIf(until -> until <= sl.getGameTime())) setLingering(player, lingering);
    }

    /** For tests and commands: every Contract and lingering burden gone, max hearts back. */
    public static void clearAll(ServerPlayer player) {
        for (Contract contract : contracts(player)) Physique.remove(player, Attributes.MAX_HEALTH, Price.heartId(contract.uid()));
        player.getPersistentData().remove(DATA);
        TERMS.remove(player.getUUID());
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class BurdenEvents {

        @SubscribeEvent
        public static void onBurdenKnockback(LivingKnockBackEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            float scale = 1f;
            for (Held held : burdens(player)) scale *= held.burden().knockback(held.weight());
            if (scale != 1f) event.setStrength(event.getStrength() * scale);
        }

        @SubscribeEvent(priority = Priority.LOW)
        public static void onBurdenDamage(LivingDamageEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            if (event.getAmount() <= 0) return;
            for (Held held : burdens(player)) held.burden().hit(player, sl, event.getAmount(), held.weight());
        }

        @SubscribeEvent
        public static void onBurdenHeal(LivingHealEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() > 1f) return;   // natural regeneration heals 1
            float scale = 1f;
            for (Held held : burdens(player)) scale *= held.burden().naturalHeal(held.weight());
            var spirit = AngelOfRedemptionDance.possessing(player);
            if (spirit != null && spirit.possession() == net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.SideEffect.NO_REGEN)
                scale = 0f;
            if (scale != 1f) event.setAmount(event.getAmount() * scale);
        }

        @SubscribeEvent
        public static void onBurdenSleep(PlayerSleepInBedEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            for (Held held : burdens(player))
                if (held.burden().refusesSleep() && held.weight() > 0) {
                    event.setResult(new Player.BedSleepingProblem(Component.literal("Your Contract will not let you sleep.")));
                    return;
                }
        }

        @SubscribeEvent
        public static boolean onBurdenLove(BabyEntitySpawnEvent event) {
            Player player = event.getCausedByPlayer();
            if (player == null || player.level().isClientSide()) return false;
            for (Held held : burdens(player)) if (held.burden().refusesLove() && held.weight() > 0) return true;
            for (Contract contract : contracts(player)) {
                Creature creature = contract.creature();
                if (creature != null && creature.price().takesLove()) return true;
            }
            return false;
        }

        @SubscribeEvent
        public static void onBurdenShot(EntityJoinLevelEvent event) {
            if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Projectile shot)) return;
            if (!(shot.getOwner() instanceof ServerPlayer player) || shot.tickCount > 0) return;
            double drift = 0;
            for (Held held : burdens(player)) drift += held.burden().drift(held.weight());
            if (drift <= 0) return;
            Vec3 motion = shot.getDeltaMovement();
            Vec3 side = new Vec3(-motion.z, 0, motion.x).normalize().scale(drift * (player.getRandom().nextBoolean() ? 1 : -1));
            shot.setDeltaMovement(motion.add(side));
        }

        @SubscribeEvent
        public static void onContractsClone(PlayerEvent.Clone event) {
            CompoundTag before = event.getOriginal().getPersistentData();
            if (before.contains(DATA)) event.getEntity().getPersistentData().put(DATA, before.getCompoundOrEmpty(DATA).copy());
        }

        @SubscribeEvent
        public static void onContractsLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            TERMS.remove(event.getEntity().getUUID());
        }
    }
    // =========================
    // Looks and sounds (particles in AngelOfRedemptionFx, sounds in sounds/eternal_aeon/)
    // =========================

    private static Vec3 bookSpot(ServerPlayer player) {
        return player.position().add(Spells.flatLook(player).scale(0.9)).add(0, 1.2, 0);
    }

    /** The Contract Book opens: its script lifts off the pages. */
    static void bookLook(ServerLevel sl, ServerPlayer player) {
        AngelOfRedemptionFx.scriptRise(sl, bookSpot(player), 6, 0.3, AngelOfRedemptionFx.GRAY_AMBER);
        AngelOfRedemptionFx.sound(sl, player.position(), "contract_book", 0.8f, 1f);
    }

    /** A Contract's power answers: the script runs from the book into your hand. */
    static void callLook(ServerLevel sl, ServerPlayer player) {
        Vec3 hand = player.position().add(Spells.flatLook(player).scale(0.5)).add(Spells.rightOf(player).scale(0.35)).add(0, 1.1, 0);
        AngelOfRedemptionFx.scriptRise(sl, hand, 5, 0.25, AngelOfRedemptionFx.GRAY_AMBER);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.SPIRIT, hand, 2, 0.2, 0.03);
        AngelOfRedemptionFx.sound(sl, player.position(), "contract_call", 0.8f, 1f);
    }

    /** A Contract signed: the script written, the seal pressed. */
    static void signLook(ServerLevel sl, ServerPlayer player, Vec3 front) {
        AngelOfRedemptionFx.scriptRise(sl, front, 12, 0.4, AngelOfRedemptionFx.GRAY_AMBER);
        net.lukario.circleofinevitability.combat.Later.run(sl, 24, () -> {
            ParticleShapes.spawn(sl, AngelOfRedemptionFx.SEAL, front);
            AngelOfRedemptionFx.thornBurst(sl, front, 6, 0.12);
        });
        AngelOfRedemptionFx.sound(sl, player.position(), "contract_sign", 1f, 1f);
    }

    /** A Contract torn up. */
    static void annulLook(ServerLevel sl, ServerPlayer player) {
        ParticleShapes.burst(sl, AngelOfRedemptionFx.SCRAP, bookSpot(player), 16, 0.05, 0.16);
        AngelOfRedemptionFx.sound(sl, player.position(), "contract_annul", 1f, 1f);
    }
}
