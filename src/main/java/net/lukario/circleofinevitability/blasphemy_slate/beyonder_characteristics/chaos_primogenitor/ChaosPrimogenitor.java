package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Chaos Primogenitor: the Villain Pathway of the Mother Goddess of Depravity (Lord of the Mysteries), Sequence 9 to 0, named after its
 * Sequence 0. It is the Pathway that gives life and then owns whatever lives because of it: plants, blood, seeds that grow into
 * children, the dead, stone, and at last the attacks thrown at it. Its second resource is Life (PrimogenitorLife): wounds fill it,
 * spells and children empty it, and when it is empty the caster's blood pays. Every key is a wheel: sneak + key chooses, the key
 * alone fires the last pick. No entry has a cooldown.
 *
 *   1 Villain 9                        PrimogenitorVillain
 *   2 Gardener 8                       PrimogenitorGardener, Herbs (herbs and bottles)
 *   3 Heretic Spellmaster 7 (a list)   PrimogenitorLands (circles, your ground), PrimogenitorBlood, PrimogenitorCurses
 *   4 Sower 6 (a list)                 PrimogenitorSower and PrimogenitorSeeds, PrimogenitorChildren, PrimogenitorCradle, PrimogenitorBestow
 *   5 Banshee 5                        PrimogenitorBanshee, PrimogenitorSummons
 *   6 Madame and Divine Mother 4 (a list)  PrimogenitorParamita, PrimogenitorMadame, PrimogenitorForms, PrimogenitorConception
 *   7 Reality, Life, Original Sin 2 (a list)  PrimogenitorReality, PrimogenitorValley, PrimogenitorSin, PrimogenitorUniverse
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an entry(...) line in the static block
 * below (what it costs in spirituality and in Life, what it does), and draw its icon in tools/model_gen/chaos_primogenitor_pictures.
 * Events: PrimogenitorPart. How it is built and every number: docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md.
 */
public final class ChaosPrimogenitor {

    public static final String PATHWAY = "Chaos Primogenitor";

    // =========================
    // The Sequences
    // =========================
    static final int VILLAIN = 9;
    static final int GARDENER = 8;
    static final int SPELLMASTER = 7;
    static final int SOWER = 6;
    static final int BANSHEE = 5;
    static final int MADAME = 4;
    static final int MOTHER = 3;
    static final int SUPREME = 2;
    static final int VALLEY_GOD = 1;
    static final int PRIMOGENITOR = 0;

    /** Every Sequence past the one an ability unlocks at makes its damage this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;

    /** What each entry costs in Life besides its spirituality, by its key: filled by entry(...), paid when it went off (PrimogenitorLife). */
    static final Map<String, Integer> LIFE = new HashMap<>();

    /** What listens to the world, in this order: a killing blow is taken by a second heart (Seeds), then a child (Divinity), then the egg (Banshee). */
    static final List<PrimogenitorPart> PARTS = List.of(new PrimogenitorLife(), new PrimogenitorUniverse(), new PrimogenitorPassives(), new PrimogenitorVillain(), new PrimogenitorGardener(),
            new PrimogenitorLands(), new PrimogenitorBlood(), new PrimogenitorCurses(), new PrimogenitorSeeds(), new PrimogenitorChildren(), new PrimogenitorDivinity(), new PrimogenitorSower(),
            new PrimogenitorCradle(), new PrimogenitorBestow(), new PrimogenitorBanshee(), new PrimogenitorSummons(), new PrimogenitorParamita(), new PrimogenitorMadame(),
            new PrimogenitorForms(), new PrimogenitorConception(), new PrimogenitorReality(), new PrimogenitorValley(), new PrimogenitorSin());

    // =========================
    // The wheels
    // =========================
    static final AbilityWheel VILLAIN_KEY = wheel("chaos_primogenitor_villain", "Villain");
    static final AbilityWheel GARDENER_KEY = wheel("chaos_primogenitor_gardener", "Gardener");
    static final AbilityWheel SPELLMASTER_KEY = wheel("chaos_primogenitor_spellmaster", "Heretic Spellmaster");
    static final AbilityWheel SOWER_KEY = wheel("chaos_primogenitor_sower", "Sower");
    static final AbilityWheel BANSHEE_KEY = wheel("chaos_primogenitor_banshee", "Banshee");
    static final AbilityWheel MADAME_KEY = wheel("chaos_primogenitor_madame", "Madame and Divine Mother");
    static final AbilityWheel ORIGIN_KEY = wheel("chaos_primogenitor_origin", "Reality, Life, Original Sin");

    /** Every wheel, key 1 first. */
    static final List<AbilityWheel> WHEELS = List.of(VILLAIN_KEY, GARDENER_KEY, SPELLMASTER_KEY, SOWER_KEY, BANSHEE_KEY, MADAME_KEY, ORIGIN_KEY);

    static {
        // Villain
        entry(VILLAIN_KEY, "intimidate", "Intimidate", VILLAIN, LowSequenceCosts.SEQ9_NORMAL, 0, PrimogenitorVillain::intimidate,
                "Look at them. Everyone in front of you is Cowed: it does a quarter less damage to you, and your other tricks on this key do more to it. The weak run.");
        entry(VILLAIN_KEY, "merciless", "Merciless", VILLAIN, LowSequenceCosts.SEQ9_LIGHT, 0, PrimogenitorVillain::merciless,
                "Close in on the enemy you look at and strike it. Twice as hard on someone Cowed, and it goes down. A kill with it Cows everyone who saw it.");
        entry(VILLAIN_KEY, "human_shield", "Human Shield", VILLAIN, LowSequenceCosts.SEQ9_NORMAL, 0, PrimogenitorVillain::humanShield,
                "Grab the enemy before you by the collar and hold it in front of you for 4 seconds: what comes from there hits it instead of you. Again to throw it.");
        entry(VILLAIN_KEY, "shakedown", "Shakedown", VILLAIN, LowSequenceCosts.SEQ9_LIGHT, 0, PrimogenitorVillain::shakedown,
                "Someone Cowed hands over what it has: a mob a piece of its loot, a villager some emeralds. A player drops what is in their hand.");
        entry(VILLAIN_KEY, "exit", "Exit", VILLAIN, LowSequenceCosts.SEQ9_LIGHT, 0, PrimogenitorVillain::exit,
                "A villain always has a way out. Smoke, and you are 8 blocks back and unseen for 2 seconds. The next Merciless counts as if they were Cowed.");
        // Gardener
        entry(GARDENER_KEY, "prune", "Prune", GARDENER, 50, 0, PrimogenitorGardener::prune,
                "Great shears close on whoever you look at. An enemy is hurt and loses its strongest good effect. A friend loses their worst harmful one.");
        entry(GARDENER_KEY, "mow", "Mow", GARDENER, 60, 0, PrimogenitorGardener::mow,
                "Swing a scythe in a half circle: it hurts, and leaves open wounds. Ripe crops in reach are harvested and sown again.");
        entry(GARDENER_KEY, "garden_bed", "Garden Bed", GARDENER, 80, 0, PrimogenitorGardener::gardenBed,
                "Plant four herbs of one kind in the ground you look at. They ripen every 40 seconds for 10 minutes, and friends may pick them too. More beds from Sequence 6 and 4.");
        entry(GARDENER_KEY, "concoct", "Concoct", GARDENER, 70, 0, PrimogenitorGardener::concoct,
                "Turn two herbs into a bottle: Scorpion Poison, Healing Agent, Bark Agent or Berserk Agent, and a Nest Tonic from Sequence 6. From Sequence 7 Life stands in for a herb you lack.");
        entry(GARDENER_KEY, "hedge", "Hedge", GARDENER, 70, 0, PrimogenitorGardener::hedge,
                "A hedge of thorns rises where you look, 9 blocks wide, for 12 seconds. You and your friends walk through it. Enemies and their shots do not.");
        // Heretic Spellmaster
        SPELLMASTER_KEY.group("Lands");
        entry(SPELLMASTER_KEY, "magic_circle", "Magic Circle", SPELLMASTER, 250, 0, PrimogenitorLands::magicCircle,
                "Draw a circle on the ground you look at. Creatures that step into it cannot leave: they are captives, for the Undying Lands. Three circles at most, and never a player.");
        entry(SPELLMASTER_KEY, "undying_lands", "Undying Lands", SPELLMASTER, 300, 0, PrimogenitorLands::undyingLands,
                "Wake your circles: the ground around is yours, longer for each captive, and their life runs into you. With no circle near, 4 hearts of your own do for a small one. On your ground the spells of this key are half again as strong and cost no Life.");
        entry(SPELLMASTER_KEY, "soul_traversal", "Soul Traversal", SPELLMASTER, 150, 10, PrimogenitorLands::soulTraversal,
                "Only on your own ground: vanish among the souls and step out in the place of the creature you look at, which stands where you stood. Whatever held you holds nothing.");
        SPELLMASTER_KEY.group("Blood");
        entry(SPELLMASTER_KEY, "blood_spirit", "Blood Spirit", SPELLMASTER, 200, 12, PrimogenitorBlood::bloodSpirit,
                "Blood gets up. An enemy's, out of its open wound, and strikes it. A fresh corpse, wrapped in it, and fights for you. Or your own, for 2 hearts, as a red double.");
        entry(SPELLMASTER_KEY, "blood_armour", "Blood Armour", SPELLMASTER, 200, 10, PrimogenitorBlood::bloodArmour,
                "Wear armour of blood for 20 seconds: a quarter less damage and 5 extra hearts. When it breaks or ends it bursts around you.");
        entry(SPELLMASTER_KEY, "life_burning", "Life Burning", SPELLMASTER, 250, 15, PrimogenitorBlood::lifeBurning,
                "Light the open wound of the enemy you look at: a flame like the spring sun that no water puts out. With nobody there you burn your own life: everything you do is 40% stronger for 10 seconds.");
        SPELLMASTER_KEY.group("Curses");
        entry(SPELLMASTER_KEY, "evil_word", "Evil Word", SPELLMASTER, 200, 8, PrimogenitorCurses::evilWord,
                "One word, spoken clearly. Every enemy near you gets two of five: a racing heart, a headache, blurred eyes, a nosebleed, a spinning head.");
        entry(SPELLMASTER_KEY, "black_flame", "Black Flame", SPELLMASTER, 200, 8, PrimogenitorCurses::blackFlame,
                "Malevolent black fire that hardly hurts and eats strength: less damage and speed every second. From Sequence 5 whoever dies in it feeds it, and it leaps on.");
        SPELLMASTER_KEY.group("New life");
        entry(SPELLMASTER_KEY, "new_life_ritual", "New Life Ritual", SPELLMASTER, 300, 20, PrimogenitorCurses::newLifeRitual,
                "A stone woman opens her cloak. You, or the friend you look at, step in and are born anew: no curse, seal, mark, disease or thread that anyone had on you is left.");
        entry(SPELLMASTER_KEY, "command_evil", "Command Evil", SPELLMASTER, 200, 10, PrimogenitorCurses::commandEvil,
                "The undead or evil creature you look at obeys you for a minute. Two at once, four from Sequence 5. Only what has 60 health or less, and no demon; from Sequence 4 strong ones and demons too.");
        // Sower
        SOWER_KEY.group("Seeds");
        entry(SOWER_KEY, "sow", "Sow", SOWER, 500, 10, PrimogenitorSower::sow,
                "Throw a seed. In an enemy it grows, fed by the fight, and opens as a child of yours. In a friend, or in yourself, it is a second heart. In a tree it listens, in the ground it becomes a nest.");
        entry(SOWER_KEY, "harvest", "Harvest", SOWER, 600, 0, PrimogenitorSower::harvest,
                "Every seed of yours near you, now: ripe ones are born, the others are torn out for damage and Life.");
        entry(SOWER_KEY, "the_cradle", "The Cradle", SOWER, 0, 0, PrimogenitorCradle::theCradle,
                "Your family on one page: every child, seed, circle and egg. Tell a child to fight, guard or stay, name it, or lay it in the Cradle to keep it for good.");
        SOWER_KEY.group("Life");
        entry(SOWER_KEY, "bestow_life", "Bestow Life", SOWER, 800, 20, PrimogenitorBestow::bestowLife,
                "Give life to whoever you look at, or to yourself. It heals a friend, grows a child up, makes animals have young and plants bloom. The undead burn.");
        entry(SOWER_KEY, "surgery", "Surgery", SOWER, 1000, 15, PrimogenitorBestow::surgery,
                "Two seconds of steady hands. A friend is healed completely and can live without their organs for a minute. An enemy loses a fifth of its health for a minute.");
        entry(SOWER_KEY, "merge_with_wood", "Merge with Wood", SOWER, 500, 0, PrimogenitorBestow::mergeWithWood,
                "Step into the trunk, plank or hedge you look at. Nobody finds you there, and you heal. Look at other wood and press again to be there. Your skin is a shell when you step out.");
        SOWER_KEY.free(PrimogenitorBestow::isMerged);          // to other wood, or out of it
        entry(SOWER_KEY, "teem", "Teem", SOWER, 900, 20, PrimogenitorBestow::teem,
                "Rats, fleas and mould boil up under the enemy you look at. Wounds do not close in it. Whoever dies in it makes it larger, and it goes for the next one.");
        // Banshee
        entry(BANSHEE_KEY, "death_shriek", "Death Shriek", BANSHEE, 3500, 20, PrimogenitorBanshee::deathShriek,
                "A sound like a drill through the soul: damage that armour does not stop, and wards, domes and walls crack. Half again as strong for each Weakening Curse. Three of them and little health left is death.");
        entry(BANSHEE_KEY, "weakening_curse", "Weakening Curse", BANSHEE, 2500, 10, PrimogenitorBanshee::weakeningCurse,
                "The enemy you look at and those beside it do less damage and have less armour for 20 seconds. It goes on top of itself three times.");
        entry(BANSHEE_KEY, "wings", "Wings", BANSHEE, 2500, 0, PrimogenitorBanshee::wings,
                "Unfold your chestnut wings, or fold them. You fly for as long as you like. In a fight they cost Life after the first 20 seconds. Unfolding them throws back whoever stands close.");
        BANSHEE_KEY.free(PrimogenitorBanshee::hasWings);          // folding them
        entry(BANSHEE_KEY, "feathers", "Feathers", BANSHEE, 1200, 4, PrimogenitorBanshee::feathers,
                "Seven feathers with edges at the enemy you look at. The cursed they do not miss.");
        entry(BANSHEE_KEY, "evil_summoning", "Evil Summoning", BANSHEE, 4500, 40, PrimogenitorSummons::evilSummoning,
                "Call something that should have stayed where it was. You choose which: a devil, an evil spirit, a wraith, a star spawn, and from Sequence 4 a pair of demons.");
        entry(BANSHEE_KEY, "rebirth", "Rebirth", BANSHEE, 5000, 60, PrimogenitorBanshee::rebirth,
                "Lay an egg where you stand, for yourself or for the friend you look at. If they die within 10 minutes they hatch from it. It can be broken.");
        // Madame and Divine Mother
        MADAME_KEY.group("Madame");
        entry(MADAME_KEY, "paramita", "Paramita", MADAME, 12000, 60, PrimogenitorParamita::paramita,
                "Unfold your wilderness, and pull in every enemy near who carries a seed or a curse of yours. What it is like depends on where you unfold it. It counts as your ground. Again to fold it.");
        MADAME_KEY.free(PrimogenitorParamita::isUnfolded);        // folding it
        entry(MADAME_KEY, "carriage", "Carriage", MADAME, 9000, 30, PrimogenitorMadame::carriage,
                "A black carriage drawn by two demons, for you and three friends. It climbs what is in the way and runs over enemies.");
        MADAME_KEY.free(PrimogenitorCarriage::isInside);          // driving off
        entry(MADAME_KEY, "pomelo_sago", "Pomelo Sago", MADAME, 10000, 40, PrimogenitorMadame::pomeloSago,
                "An oak branch wreathed in mistletoe, shaken once: for 8 seconds dew falls around you. It heals friends, takes what is foul off them and gives spirituality back.");
        entry(MADAME_KEY, "resurrection", "Resurrection", MADAME, 15000, 80, PrimogenitorMadame::resurrection,
                "Something that died near where you look gets up for seven days, part corpse, part monster, and serves you. A friend who died in the last minute stands again where they fell.");
        entry(MADAME_KEY, "mythical_form", "Mythical Form", MADAME, 12000, 60, PrimogenitorForms::mythicalForm,
                PrimogenitorForms::description);
        MADAME_KEY.free(PrimogenitorForms::isIn);                 // ending it
        MADAME_KEY.group("Divine Mother");
        entry(MADAME_KEY, "divine_conception", "Divine Conception", MOTHER, 20000, 60, PrimogenitorConception::divineConception,
                "What strikes you is food for the light in your arms: abilities, shots, flames, bolts, but no sword. What fed it most decides which god it becomes, and you have its nature. It waits 1 minute and is carried 3 at Sequence 3, up to 3 and 10 at Sequence 0.");
        entry(MADAME_KEY, "first_cry", "First Cry", MOTHER, 24000, 60, PrimogenitorConception::firstCry,
                "The little god cries, once, and the world does as it says. Then it is gone.");
        // Reality, Life, Original Sin
        ORIGIN_KEY.group("Reality");
        entry(ORIGIN_KEY, "broken_pillar", "Broken Pillar", SUPREME, 26000, 60, PrimogenitorReality::brokenPillar,
                "One of the pillars that held up the sky comes down where you look. While it stands only what is real counts near it: nobody teleports, hides or phases, enemy abilities do less, and nobody seals or moves you and your friends.");
        entry(ORIGIN_KEY, "all_things_have_spirit", "All Things Have Spirit", SUPREME, 24000, 70, PrimogenitorReality::allThingsHaveSpirit,
                "Whatever you look at gets up and is yours for a minute: the ground as a giant, a tree, the weapon in an enemy's hand, or your own.");
        ORIGIN_KEY.group("Life");
        entry(ORIGIN_KEY, "proliferate", "Proliferate", VALLEY_GOD, 44000, 80, PrimogenitorValley::proliferate,
                "Everything of yours near you is there twice for 30 seconds, and every seed leaps to one more enemy. Aimed at an enemy, its own flesh does not stop growing.");
        entry(ORIGIN_KEY, "revoke_life", "Revoke Life", VALLEY_GOD, 48000, 120, PrimogenitorValley::revokeLife,
                "Take back what was given: whoever you look at dies, and no ward or totem has a say in it. An equal, a stronger one or a boss only loses a part.");
        entry(ORIGIN_KEY, "true_resurrection", "True Resurrection", VALLEY_GOD, 50000, 150, PrimogenitorValley::trueResurrection,
                "Whoever died near where you look in the last 10 minutes is back, whole and as they were: a friend, a pet, a villager. A life for a life: your blood does not count here.");
        entry(ORIGIN_KEY, "another_self", "Another Self", VALLEY_GOD, 36000, 60, PrimogenitorValley::anotherSelf,
                "A new person wakes up in the enemy you look at, and calls you mother. An ordinary creature is your child for good. A stronger one, or a player, for a while.");
        ORIGIN_KEY.group("Original Sin");
        entry(ORIGIN_KEY, "the_attack_lives", "The Attack Lives", PRIMOGENITOR, 56000, 100, PrimogenitorSin::theAttackLives,
                "For 15 seconds every attack against you is born instead of landing: shots hunt whoever sent them, flames and bolts become creatures that fight for you, a sword bites the hand that holds it.");
        entry(ORIGIN_KEY, "original_sin", "Original Sin", PRIMOGENITOR, 60000, 100, PrimogenitorSin::originalSin,
                "For 30 seconds every harm that anyone hostile does within 64 blocks counts against them: first the body is corrupted, then the mind, then the spirit. Whoever does no harm is not touched.");
        entry(ORIGIN_KEY, "unborn", "Unborn", PRIMOGENITOR, 58000, 120, PrimogenitorSin::unborn,
                "The enemy you look at grows younger for 10 seconds, smaller and weaker, until it has not been born yet. An ordinary creature ends as an egg that you can keep.");
        entry(ORIGIN_KEY, "the_next_universe", "The Next Universe", PRIMOGENITOR, 78400, 200, PrimogenitorUniverse::theNextUniverse,
                "A seed of light over your head: the universe after this one. Feed it with what dies, with your children and your Life. When it is born every enemy in reach burns and you and your friends are newborn. It can be broken before. Hold sneak to send it your children and your Life.");
        ORIGIN_KEY.free(PrimogenitorUniverse::isUp);              // letting it be born
        PARTS.forEach(PrimogenitorPart::setUp);
        net.lukario.circleofinevitability.menu.AbilityGuide.addNotes(PATHWAY, PrimogenitorGuide::notes);
    }

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns()
                .onCast((player, sl, entry) -> PrimogenitorLife.pay(player, PrimogenitorLife.price(player, entry.key())));
    }

    /** One entry: its icon has its key as name, 'cost' is spirituality, 'life' is Life (refused when neither the pool nor the caster's blood can pay it). */
    private static void entry(AbilityWheel wheel, String key, String name, int sequence, int cost, int life, AbilityWheel.Cast cast, Function<ServerPlayer, String> text) {
        LIFE.put(key, life);
        wheel.entry(key, PrimogenitorFx.WHEEL + key, name, sequence, cost, 0, cast)
                .description(player -> text.apply(player) + (life > 0 ? " Costs " + PrimogenitorLife.price(player, key) + " Life." : ""));
        if (life > 0) wheel.needs(player -> lacks(player, key));
    }

    private static void entry(AbilityWheel wheel, String key, String name, int sequence, int cost, int life, AbilityWheel.Cast cast, String text) {
        entry(wheel, key, name, sequence, cost, life, cast, player -> text);
    }

    /** Why they cannot pay an entry's Life now, or "". For True Resurrection only the pool counts: a life for a life. */
    private static String lacks(ServerPlayer player, String key) {
        int price = PrimogenitorLife.price(player, key);
        if (key.equals("true_resurrection") && PrimogenitorLife.amount(player) < price) return "Needs " + price + " Life in the pool";
        return PrimogenitorLife.lacks(player, price);
    }

    private ChaosPrimogenitor() {}

    // =========================
    // The keys
    // =========================

    /** Key 1: the wheel "Villain". */
    public static void chaosPrimogenitorVillain(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, VILLAIN)) VILLAIN_KEY.press(player);
    }

    /** Key 2: the wheel "Gardener". */
    public static void chaosPrimogenitorGardener(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, GARDENER)) GARDENER_KEY.press(player);
    }

    /** Key 3: the wheel "Heretic Spellmaster". */
    public static void chaosPrimogenitorSpellmaster(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SPELLMASTER)) SPELLMASTER_KEY.press(player);
    }

    /** Key 4: the wheel "Sower". */
    public static void chaosPrimogenitorSower(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SOWER)) SOWER_KEY.press(player);
    }

    /** Key 5: the wheel "Banshee". */
    public static void chaosPrimogenitorBanshee(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BANSHEE)) BANSHEE_KEY.press(player);
    }

    /** Key 6: the wheel "Madame and Divine Mother". */
    public static void chaosPrimogenitorMadame(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, MADAME)) MADAME_KEY.press(player);
    }

    /** Key 7: the wheel "Reality, Life, Original Sin". */
    public static void chaosPrimogenitorOrigin(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SUPREME)) ORIGIN_KEY.press(player);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ChaosPrimogenitorEvents {
        private ChaosPrimogenitorEvents() {}

        @SubscribeEvent
        public static void onPrimogenitorTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            if (!isPrimogenitor(player, VILLAIN)) return;
            for (PrimogenitorPart part : PARTS) part.tick(player, sl);
            if (player.tickCount % 20 == 0) for (PrimogenitorPart part : PARTS) part.second(player, sl);
        }

        @SubscribeEvent
        public static void onPrimogenitorServerTick(TickEvent.ServerTickEvent.Post event) {
            long time = event.server().overworld().getGameTime();
            for (PrimogenitorPart part : PARTS) part.serverTick(time);
        }

        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onPrimogenitorAttacked(LivingAttackEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (PrimogenitorPart part : PARTS) if (part.attacked(event)) return true;
            return false;
        }

        @SubscribeEvent
        public static void onPrimogenitorHurt(LivingHurtEvent event) {
            if (!event.getEntity().level().isClientSide()) for (PrimogenitorPart part : PARTS) part.hurt(event);
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onPrimogenitorDamage(LivingDamageEvent event) {
            if (!event.getEntity().level().isClientSide()) for (PrimogenitorPart part : PARTS) part.damaged(event);
        }

        @SubscribeEvent
        public static boolean onPrimogenitorHeal(LivingHealEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (PrimogenitorPart part : PARTS) if (part.healed(event)) return true;
            return false;
        }

        /** A player's own saves come first. */
        @SubscribeEvent(priority = Priority.LOW)
        public static boolean onPrimogenitorDying(LivingDeathEvent event) {
            return !(event.getEntity() instanceof Mob) && isAnswered(event.getEntity(), event);
        }

        /** Early: a moment later a child or a summon that dies has lost its strings (status/Marionette) and is nobody's friend any more. */
        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onPrimogenitorMobDying(LivingDeathEvent event) {
            return event.getEntity() instanceof Mob && isAnswered(event.getEntity(), event);
        }

        private static boolean isAnswered(LivingEntity one, LivingDeathEvent event) {
            if (one.level().isClientSide()) return false;
            for (PrimogenitorPart part : PARTS) if (part.dying(event)) return true;
            return false;
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onPrimogenitorDied(LivingDeathEvent event) {
            if (!event.getEntity().level().isClientSide()) for (PrimogenitorPart part : PARTS) part.died(event);
        }

        @SubscribeEvent
        public static void onPrimogenitorLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onPrimogenitorRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onPrimogenitorLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) for (PrimogenitorPart part : PARTS) part.leaves(player);
        }

        @SubscribeEvent
        public static void onPrimogenitorServerStops(ServerStoppingEvent event) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) for (PrimogenitorPart part : PARTS) part.leaves(player);
            PARTS.forEach(PrimogenitorPart::stops);
        }
    }

    // =========================
    // Shared helpers
    // =========================

    /** This Pathway, at this Sequence or stronger: a player, or a Beyonder mob by its own Sequence. */
    public static boolean isPrimogenitor(LivingEntity entity, int sequence) {
        String pathway = entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity);
        return PATHWAY.equals(pathway) && Beyonder.hasSequence(entity, sequence);
    }

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { PrimogenitorForms.mythicalForm(player, sl); }

    /** The Sequence of a wielder of this Pathway's powers, 9 to 0 (9 for someone who only borrows them and has none). */
    static int sequenceOf(LivingEntity entity) {
        for (int sequence = 0; sequence < VILLAIN; sequence++) if (Beyonder.hasSequence(entity, sequence)) return sequence;
        return VILLAIN;
    }

    /** Has this Pathway (or the check is skipped) and has reached the Sequence the key needs. */
    private static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return false;
        return Beyonder.hasSequence(player, sequence);
    }

    /** How much stronger an ability unlocked at 'sequence' is for this caster (1 at that Sequence). */
    static float growth(LivingEntity caster, int sequence) {
        return 1f + GROWTH_PER_SEQUENCE * Math.max(0, sequence - sequenceOf(caster));
    }

    /** What every damage in points of this Pathway is multiplied by: growth, and 1.4 while it burns its own life. */
    static float might(LivingEntity caster, int sequence) {
        return growth(caster, sequence) * PrimogenitorBlood.burning(caster);
    }

    /** The same for the spells of key 3 and the shriek: also half again as strong on the caster's own ground, and 30% weaker away from it before Sequence 4 (key 3 only). */
    static float spell(LivingEntity caster, int sequence) {
        return might(caster, sequence) * PrimogenitorLands.strength(caster);
    }

    /** Strikes as this Pathway: a third of what it does to something alive becomes Life. Use it for every blow of the Pathway in place of Spells.strike. */
    static void strike(LivingEntity caster, LivingEntity target, float damage) {
        float before = target.getHealth();
        Spells.strike(caster, target, damage);
        PrimogenitorLife.taken(caster, target, before - target.getHealth());
    }

    /** Says why, and refuses: nothing is paid. */
    static AbilityWheel.Result refuse(ServerPlayer player, String why) {
        Spells.tell(player, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }

    /** After a relog or a death: nothing of the timed casts is left over. */
    static void clearState(Player player) {
        for (PrimogenitorPart part : PARTS) part.clearState(player);
    }
}
