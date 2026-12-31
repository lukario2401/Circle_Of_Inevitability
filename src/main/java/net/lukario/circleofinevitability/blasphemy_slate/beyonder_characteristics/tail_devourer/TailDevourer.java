package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Devoured;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Tail Devourer: the Tramp Pathway of the Primordial Hunger (Lord of the Mysteries), Sequence 9 to 0, named after its Sequence 0. It
 * is the Pathway that eats: what is thrown at it, the abilities of the living, characteristics, seals, the rules of the world and in
 * the end itself. Its food bar is a second resource (TailDevourerHunger): low is stronger, empty is paid in flesh. What it swallows
 * waits in the Stomach (combat/Stomach) to be spat, digested or cooked. Every key is a wheel: sneak + key chooses, the key alone
 * fires the last pick. No entry has a cooldown: spirituality, food and room in the Stomach are the limits.
 *
 *   1 Tramp 9                    TailDevourerTramp
 *   2 Glutton 8                  TailDevourerGlutton
 *   3 Gourmet 7                  TailDevourerGourmet
 *   4 Chef 6                     TailDevourerChef (casts), Kitchen and Dishes (cooking)
 *   5 Depriver 5                 TailDevourerDepriver, combat/Maw, combat/Devoured
 *   6 Sea Monster and Hydra 4    TailDevourerSeaMonster, TailDevourerHydra, TailDevourerForms
 *   7 Devouring 2 (a list)       TailDevourerRules, TailDevourerDevouring, TailDevourerZero, TailDevourerThirdLayer
 *
 * Abilities eaten from others stand on the wheel of the same key (combat/Devoured). Looks: TailDevourerFx, FxHigher, FxHighest.
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a .description(...)
 * below, its food in FOOD, and draw its icon in tools/model_gen/tail_devourer_pictures. Events: TailDevourerPart.
 * How it is built and every number: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
public final class TailDevourer {

    public static final String PATHWAY = "Tail Devourer";

    // =========================
    // The Sequences
    // =========================
    static final int TRAMP = 9;
    static final int GLUTTON = 8;
    static final int GOURMET = 7;
    static final int CHEF = 6;
    static final int DEPRIVER = 5;
    static final int SEA_MONSTER = 4;
    static final int HYDRA = 3;
    static final int ANGEL = 2;
    static final int JUICES = 1;
    static final int TAIL_DEVOURER = 0;

    /** Every Sequence past the one an ability unlocks at makes its damage this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;

    /** What an entry costs in food points besides its spirituality, by its key. Paid when it went off (TailDevourerHunger.pay). */
    static final Map<String, Integer> FOOD = Map.ofEntries(Map.entry("deprive", 3), Map.entry("maelstrom", 4), Map.entry("breach", 3), Map.entry("mythical_form", 4),
            Map.entry("nine_strikes", 5), Map.entry("eat_a_rule", 4), Map.entry("the_vortex", 4), Map.entry("devour_the_place", 6), Map.entry("chaos_gastric_juices", 6),
            Map.entry("convergence", 6), Map.entry("hunger", 6), Map.entry("the_third_layer", 10));

    /** What listens to the world, in this order. */
    static final List<TailDevourerPart> PARTS = List.of(new TailDevourerHunger(), new TailDevourerPassives(), new TailDevourerTramp(), new TailDevourerGlutton(), new TailDevourerGourmet(), new TailDevourerChef(), new TailDevourerDepriver(), new TailDevourerSeaMonster(), new TailDevourerForms(), new TailDevourerHydra(), new TailDevourerRules(), new TailDevourerDevouring(), new TailDevourerZero(), new TailDevourerThirdLayer());

    // =========================
    // The wheels
    // =========================
    static final AbilityWheel TRAMP_KEY = wheel("tail_devourer_tramp", "Tramp")
            .entry("dirty_blow", icon("dirty_blow"), "Dirty Blow", TRAMP, TailDevourerTramp.BLOW_COST, 0, TailDevourerTramp::dirtyBlow)
            .description("Close in on the enemy you look at and strike it. Each blow in a row is another trick: a kick to the knee, sand in the eyes, a headbutt. Harder with empty hands.")
            .entry("hungry_look", icon("hungry_look"), "Hungry Look", TRAMP, TailDevourerTramp.LOOK_COST, 0, TailDevourerTramp::hungryLook)
            .description("One creature sees how you look at it. It freezes for a second, small ones run away, and for 10 seconds you do 15% more to it.")
            .entry("adapt", icon("adapt"), "Adapt", TRAMP, TailDevourerTramp.ADAPT_COST, 0, TailDevourerTramp::adapt)
            .description("Take 3 seconds to get used to where you stand: water, cold, heat, the dark or heights. It lasts until you adapt to something else. Two at once from Sequence 5, all of them from 3.")
            .entry("scrounge", icon("scrounge"), "Scrounge", TRAMP, TailDevourerTramp.SCROUNGE_COST, 0, TailDevourerTramp::scrounge)
            .description("Search the bush, barrel or patch of ground you look at. There is always something to eat, and now and then an ingredient. Each spot gives once a day.")
            .entry("gnaw", icon("gnaw"), "Gnaw", TRAMP, TailDevourerTramp.GNAW_COST, 0, TailDevourerTramp::gnaw)
            .description("Bite your own arm. It costs 2 hearts and gives 6 food.");

    static final AbilityWheel GLUTTON_KEY = wheel("tail_devourer_glutton", "Glutton")
            .entry("bite", icon("bite"), "Bite", GLUTTON, TailDevourerGlutton.BITE_COST, 0, TailDevourerGlutton::bite)
            .description("Lunge at the enemy you look at and bite. Half the damage heals you, it fills your food bar, and you borrow the creature's taste for 30 seconds. Bite whoever you have Deprived to keep an ability.")
            .entry("crunch", icon("crunch"), "Crunch", GLUTTON, TailDevourerGlutton.CRUNCH_COST, 0, TailDevourerGlutton::crunch)
            .description("Bite what your enemy holds: it lets go for 4 seconds, and its armour counts for a third less for 8. Aimed at a block, you bite the block out, up to obsidian.")
            .entry("finish_the_plate", icon("finish_the_plate"), "Finish the Plate", GLUTTON, TailDevourerGlutton.PLATE_COST, 0, TailDevourerGlutton::finishThePlate)
            .description("An enemy under a quarter of its health is eaten: dead, and your food bar is full. Players under 15%, bosses under 4%, and nobody stronger than you.")
            .entry("binge", icon("binge"), "Binge", GLUTTON, TailDevourerGlutton.BINGE_COST, 0, TailDevourerGlutton::binge)
            .description("Eat up to 8 things from your bag in 3 seconds. What your food bar cannot hold becomes extra hearts for a minute.")
            .entry("belch", icon("belch"), "Belch", GLUTTON, TailDevourerGlutton.BELCH_COST, 0, TailDevourerGlutton::belch)
            .description("Everything in front of you is thrown back and sick. Whatever foul things you ate in the last minute go with it, and each makes it worse.");

    static final AbilityWheel GOURMET_KEY = wheel("tail_devourer_gourmet", "Gourmet")
            .entry("read_the_menu", icon("read_the_menu"), "Read the Menu", GOURMET, TailDevourerGourmet.MENU_COST, 0, TailDevourerGourmet::readTheMenu)
            .description("For 20 seconds every creature you look at shows its card: health, what hurts it most, its taste, whether it is safe to eat and which dishes need it. You do 15% more to whatever you have read.")
            .entry("taste_of_memory", icon("taste_of_memory"), "Taste of Memory", GOURMET, TailDevourerGourmet.MEMORY_COST, 0, TailDevourerGourmet::tasteOfMemory)
            .description("Shortly after a bite or a kill, see what it remembers: a Beyonder's Pathway, Sequence and abilities, or the way to a place an ordinary creature knows.")
            .entry("season", icon("season"), "Season", GOURMET, TailDevourerGourmet.SEASON_COST, 0, TailDevourerGourmet::season)
            .description("Throw a pinch of the right spice at the enemy you look at. Salt stops the undead from healing, pepper breaks casts, ice cools what burns, chili burns what is cold, vinegar eats armour.")
            .entry("pairing", icon("pairing"), "Pairing", GOURMET, TailDevourerGourmet.PAIRING_COST, 0, TailDevourerGourmet::pairing)
            .description("Two harmful effects on the enemy you look at react with each other: fire and wet become steam, fire and poison become fumes. On a friend, two good effects go up a level.")
            .entry("send_it_back", icon("send_it_back"), "Send It Back", GOURMET, TailDevourerGourmet.BACK_COST, 0, TailDevourerGourmet::sendItBack)
            .description("Everything harmful on you goes to the enemy you look at. My compliments to the chef.");

    static final AbilityWheel CHEF_KEY = wheel("tail_devourer_chef", "Chef")
            .entry("field_kitchen", icon("field_kitchen"), "Field Kitchen", CHEF, TailDevourerChef.KITCHEN_COST, 0, TailDevourerChef::fieldKitchen)
            .description("Set down a stove for 10 minutes. Cook cuts of creatures into dishes on it, and dishes that change you for good. Friends may use it too.")
            .entry("carve", icon("carve"), "Carve", CHEF, TailDevourerChef.CARVE_COST, 0, TailDevourerChef::carve)
            .description("Five quick cuts that find every joint, so armour counts for half. If it dies you get two cuts of it. From Sequence 5 they also split shots in the air.")
            .entry("flambe", icon("flambe"), "Flamb\u00e9", CHEF, TailDevourerChef.FLAMBE_COST, 0, TailDevourerChef::flambe)
            .description("Fire leaps out of the pan at everyone in front of you. Double on anyone you have Seasoned.")
            .entry("serve", icon("serve"), "Serve", CHEF, TailDevourerChef.SERVE_COST, 0, TailDevourerChef::serve)
            .description("The first dish in your bag that wears off again is eaten on the spot, by the friend you look at or by you. Dishes that last for good are only eaten by hand.")
            .entry("cocktail", icon("cocktail"), "Cocktail", CHEF, TailDevourerChef.COCKTAIL_COST, 0, TailDevourerChef::cocktail)
            .description("Throw the first dish in your bag that wears off again as a drink. Where it breaks, friends get what is good in it and enemies its aftertaste, three times as strong.")
            .entry("bait", icon("bait"), "Bait", CHEF, TailDevourerChef.BAIT_COST, 0, TailDevourerChef::bait)
            .description("Set down a plate that smells like real steak. For 10 seconds mobs near it want nothing else, and the first to eat it is poisoned.");

    static final AbilityWheel DEPRIVER_KEY = wheel("tail_devourer_depriver", "Depriver")
            .entry("swallow", icon("swallow"), "Swallow", DEPRIVER, TailDevourerDepriver.SWALLOW_COST, 0, TailDevourerDepriver::swallow)
            .description("Open your mouth for 2.5 seconds: every shot, flame, bolt, blast and ability that comes at you from the front goes into your Stomach. From every side from Sequence 3. It cannot take a sword.")
            .entry("spit", icon("spit"), "Spit", DEPRIVER, TailDevourerDepriver.SPIT_COST, 0, TailDevourerDepriver::spit)
            .description("The newest morsel in your Stomach leaves your mouth at the enemy you look at, stronger than it came.")
            .entry("deprive", icon("deprive"), "Deprive", DEPRIVER, TailDevourerDepriver.DEPRIVE_COST, 0, TailDevourerDepriver::deprive)
            .description("Strip the enemy you look at of its most dangerous ability for 45 seconds. Bite it in that time and the ability is yours: for good from a mob, for 10 minutes from a player. More at once from Sequence 4 and 3.")
            .entry("eat_corruption", icon("eat_corruption"), "Eat Corruption", DEPRIVER, TailDevourerDepriver.CORRUPTION_COST, 0, TailDevourerDepriver::eatCorruption)
            .description("Draw poison, disease, curses and corruption out of the friend or enemy you look at, or out of yourself. All of it becomes one morsel.")
            .entry("digest", icon("digest"), "Digest", DEPRIVER, TailDevourerDepriver.DIGEST_COST, 0, TailDevourerDepriver::digest)
            .description("Your Stomach does its work now: everything in it becomes food, health and spirituality. Rules and living creatures take their time.")
            .entry("the_stomach", icon("the_stomach"), "The Stomach", DEPRIVER, TailDevourerDepriver.STOMACH_COST, 0, TailDevourerDepriver::theStomach)
            .description("Look inside: every morsel, every ability you have eaten, every dish and every head. Spit a certain one, or let one go for good.");

    static final AbilityWheel HYDRA_KEY = wheel("tail_devourer_hydra", "Sea Monster and Hydra")
            .entry("maelstrom", icon("maelstrom"), "Maelstrom", SEA_MONSTER, TailDevourerSeaMonster.MAELSTROM_COST, 0, TailDevourerSeaMonster::maelstrom)
            .description("For 8 seconds the ground around you turns like water and drags every enemy to your mouth. Ordinary creatures under half their health are digested at once.")
            .entry("swallow_whole", icon("swallow_whole"), "Swallow Whole", SEA_MONSTER, TailDevourerSeaMonster.WHOLE_COST, 0, TailDevourerSeaMonster::swallowWhole)
            .description("The creature you look at goes into your Stomach alive and is slowly digested. Spit it at someone before it is gone. A player cuts their way out.")
            .entry("breach", icon("breach"), "Breach", SEA_MONSTER, TailDevourerSeaMonster.BREACH_COST, 0, TailDevourerSeaMonster::breach)
            .description("Dive into the ground, swim up to 40 blocks to where you look with only a fin showing, and come up mouth first.")
            .entry("mythical_form", icon("mythical_form"), "Mythical Form", SEA_MONSTER, TailDevourerForms.FORM_COST, 0, TailDevourerForms::mythicalForm)
            .description(TailDevourerForms::description)
            .entry("devour_the_seal", icon("devour_the_seal"), "Devour the Seal", HYDRA, TailDevourerHydra.SEAL_COST, 0, TailDevourerHydra::devourTheSeal)
            .description("Eat the seal, ward, dome, wall or domain you look at. Aimed at a friend, you eat whatever holds them.")
            .entry("nine_strikes", icon("nine_strikes"), "Nine Strikes", HYDRA, TailDevourerHydra.NINE_COST, 0, TailDevourerHydra::nineStrikes)
            .description("All your heads strike at once, each at an enemy of its own. Each casts the ability you kept from what it grew from; your own head bites.");

    static final AbilityWheel DEVOURING_KEY = wheel("tail_devourer_devouring", "Devouring")
            .group("Devouring")
            .entry("eat_a_rule", icon("eat_a_rule"), "Eat a Rule", ANGEL, TailDevourerRules.RULE_COST, 0, TailDevourerRules::eatARule)
            .description("Look at the ground and choose a rule of the world: it is gone within 48 blocks for everyone but you and your friends. Look at someone and only they lose it, twice as long. Spit serves it back, once, as long as it is in your Stomach. Digested, it stays away twice as long. Concepts from Sequence 1.")
            .entry("the_vortex", icon("the_vortex"), "The Vortex", ANGEL, TailDevourerDevouring.VORTEX_COST, 0, TailDevourerDevouring::theVortex)
            .description("For up to 6 seconds your mouth is a vortex. Every enemy and every shot in front of you slides into it, up to 40 blocks away. A peaceful creature only if you look at it as you open your mouth. Pick it again to shut it.")
            .group("Erasure")
            .entry("devour_the_place", icon("devour_the_place"), "Devour the Place", JUICES, TailDevourerDevouring.PLACE_COST, 0, TailDevourerDevouring::devourThePlace)
            .description("Teeth close around the place you look at. Two seconds later it is gone, with everything inside. The blocks come back after 5 minutes.")
            .entry("chaos_gastric_juices", icon("chaos_gastric_juices"), "Chaos Gastric Juices", JUICES, TailDevourerDevouring.JUICES_COST, 0, TailDevourerDevouring::chaosGastricJuices)
            .description("Pour yourself out over 20 blocks for 15 seconds. Enemies, their armour and their blessings dissolve in it, and whatever dies there leaves nothing behind.")
            .entry("digest_your_own_mind", icon("digest_your_own_mind"), "Digest Your Own Mind", JUICES, TailDevourerDevouring.MIND_COST, 0, TailDevourerDevouring::digestYourOwnMind)
            .description("For 15 seconds you have no mind to hurt and nothing holds you back. You cannot use your keys, but your body bites everything hostile near you and heals.")
            .group("Tail Devourer")
            .entry("convergence", icon("convergence"), "Convergence", TAIL_DEVOURER, TailDevourerZero.CONVERGENCE_COST, 0, TailDevourerZero::convergence)
            .description("For 20 seconds everything within 96 blocks is drawn to one spot, and your enemies there are one body: most of what is done to one is done to all.")
            .entry("hunger", icon("hunger"), "Hunger", TAIL_DEVOURER, TailDevourerZero.HUNGER_COST, 0, TailDevourerZero::hunger)
            .description("For 30 seconds everyone within 96 blocks knows what it is like to be you. They starve, turn on each other, and every one who starves feeds you.")
            .entry("swallow_your_own_tail", icon("swallow_your_own_tail"), "Swallow Your Own Tail", TAIL_DEVOURER, TailDevourerZero.TAIL_COST, 0, TailDevourerZero::swallowYourOwnTail)
            .description("Eat yourself and grow yourself anew. For 6 seconds you are a ring that nothing can stop, all that was in you bursts out, and you stand up whole.")
            .entry("the_third_layer", icon("the_third_layer"), "The Third Layer", TAIL_DEVOURER, TailDevourerThirdLayer.LAYER_COST, 0, TailDevourerThirdLayer::theThirdLayer)
            .description("Open the third layer of the Box of the Great Old Ones: the sky becomes a mouth and eats the world in six courses. It does not know whose mouth it is, so each course takes a tenth of your health too.");

    /** Every wheel, key 1 first. */
    static final List<AbilityWheel> WHEELS = List.of(TRAMP_KEY, GLUTTON_KEY, GOURMET_KEY, CHEF_KEY, DEPRIVER_KEY, HYDRA_KEY, DEVOURING_KEY);

    private static final AbilityWheel.Entry DARK_BOLT = AbilityWheel.guest("dark_bolt", TailDevourerFx.SMALL + "dish_moonlit_steak", "Dark Bolt", TRAMP, Signatures.BOLT_COST,
            "A bolt of the dark strikes the enemy you look at. You have it from a Moonlit Steak.", "Moonlit Steak", Signatures::darkBolt);

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns()
                .onCast((player, sl, entry) -> TailDevourerHunger.pay(player, FOOD.getOrDefault(entry.key(), 0)));
    }

    private static String icon(String name) {
        return TailDevourerFx.WHEEL + name;
    }

    static {
        for (int i = 0; i < WHEELS.size(); i++) {
            int key = i + 1;
            WHEELS.get(i).guests(player -> guests(player, key));
        }
        PARTS.forEach(TailDevourerPart::setUp);
        net.lukario.circleofinevitability.menu.AbilityGuide.addNotes(PATHWAY, TailDevourerGuide::notes);
    }

    private TailDevourer() {}

    // =========================
    // The keys
    // =========================

    /** Key 1: the Tramp wheel. */
    public static void tailDevourerTramp(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (opens(player, bypassClassCheck, TRAMP, TRAMP_KEY)) TRAMP_KEY.press(player);
    }

    /** Key 2: the Glutton wheel. */
    public static void tailDevourerGlutton(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (opens(player, bypassClassCheck, GLUTTON, GLUTTON_KEY)) GLUTTON_KEY.press(player);
    }

    /** Key 3: the Gourmet wheel. */
    public static void tailDevourerGourmet(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (opens(player, bypassClassCheck, GOURMET, GOURMET_KEY)) GOURMET_KEY.press(player);
    }

    /** Key 4: the Chef wheel. */
    public static void tailDevourerChef(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (opens(player, bypassClassCheck, CHEF, CHEF_KEY)) CHEF_KEY.press(player);
    }

    /** Key 5: the Depriver wheel. */
    public static void tailDevourerDepriver(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (opens(player, bypassClassCheck, DEPRIVER, DEPRIVER_KEY)) DEPRIVER_KEY.press(player);
    }

    /** Key 6: the Sea Monster and Hydra wheel. */
    public static void tailDevourerHydra(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (opens(player, bypassClassCheck, SEA_MONSTER, HYDRA_KEY)) HYDRA_KEY.press(player);
    }

    /** Key 7: the Devouring wheel. */
    public static void tailDevourerDevouring(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (opens(player, bypassClassCheck, ANGEL, DEVOURING_KEY)) DEVOURING_KEY.press(player);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class TailDevourerEvents {
        private TailDevourerEvents() {}

        @SubscribeEvent
        public static void onTailDevourerTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            if (!isTailDevourer(player, TRAMP)) return;
            for (TailDevourerPart part : PARTS) part.tick(player, sl);
            if (player.tickCount % 20 == 0) for (TailDevourerPart part : PARTS) part.second(player, sl);
        }

        @SubscribeEvent
        public static void onTailDevourerServerTick(TickEvent.ServerTickEvent.Post event) {
            long time = event.server().overworld().getGameTime();
            for (TailDevourerPart part : PARTS) part.serverTick(time);
        }

        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onTailDevourerAttacked(LivingAttackEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (TailDevourerPart part : PARTS) if (part.attacked(event)) return true;
            return false;
        }

        @SubscribeEvent
        public static void onTailDevourerHurt(LivingHurtEvent event) {
            if (!event.getEntity().level().isClientSide()) for (TailDevourerPart part : PARTS) part.hurt(event);
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onTailDevourerDamage(LivingDamageEvent event) {
            if (!event.getEntity().level().isClientSide()) for (TailDevourerPart part : PARTS) part.damaged(event);
        }

        @SubscribeEvent
        public static boolean onTailDevourerHeal(LivingHealEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (TailDevourerPart part : PARTS) if (part.healed(event)) return true;
            return false;
        }

        @SubscribeEvent(priority = Priority.LOW)
        public static boolean onTailDevourerDying(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (TailDevourerPart part : PARTS) if (part.dying(event)) return true;
            return false;
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onTailDevourerDied(LivingDeathEvent event) {
            if (!event.getEntity().level().isClientSide()) for (TailDevourerPart part : PARTS) part.died(event);
        }

        @SubscribeEvent
        public static void onTailDevourerLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onTailDevourerRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onTailDevourerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) for (TailDevourerPart part : PARTS) part.leaves(player);
        }

        @SubscribeEvent
        public static void onTailDevourerServerStops(ServerStoppingEvent event) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) for (TailDevourerPart part : PARTS) part.leaves(player);
            PARTS.forEach(TailDevourerPart::stops);
        }
    }

    // =========================
    // Shared helpers
    // =========================

    /** This Pathway, at this Sequence or stronger: a player, or a Beyonder mob by its own Sequence. */
    public static boolean isTailDevourer(LivingEntity entity, int sequence) {
        String pathway = entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity);
        return PATHWAY.equals(pathway) && Beyonder.hasSequence(entity, sequence);
    }

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { TailDevourerForms.take(player, sl); }

    /** The Sequence of a wielder of this Pathway's powers, 9 to 0 (9 for someone who only borrows them and has none). */
    static int sequenceOf(LivingEntity entity) {
        for (int sequence = 0; sequence < TRAMP; sequence++) if (Beyonder.hasSequence(entity, sequence)) return sequence;
        return TRAMP;
    }

    /** Has this Pathway (or the check is skipped) and has reached the Sequence the key needs. */
    static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return false;
        return Beyonder.hasSequence(player, sequence);
    }

    /** A key opens at its Sequence, and before that for whoever has eaten something that belongs on it. */
    private static boolean opens(Player player, boolean bypassClassCheck, int sequence, AbilityWheel wheel) {
        return ready(player, bypassClassCheck, sequence) || ready(player, bypassClassCheck, TRAMP) && !wheel.guestsOf(player).isEmpty();
    }

    /** What stands on this player's key (1 to 7) besides the Pathway's own: abilities eaten from others, and a Moonlit Steak's bolt. */
    private static List<AbilityWheel.Entry> guests(Player player, int key) {
        List<AbilityWheel.Entry> guests = new ArrayList<>(Devoured.guestsFor(player, key));
        if (key == 4 && Signatures.hasDarkBolt(player)) guests.addFirst(DARK_BOLT);
        return guests;
    }

    /** How much stronger an ability unlocked at 'sequence' is for this caster (1 at that Sequence). */
    static float growth(LivingEntity caster, int sequence) {
        return 1f + GROWTH_PER_SEQUENCE * Math.max(0, sequence - sequenceOf(caster));
    }

    /** What every blow of keys 1, 2, 5, 6 and 7 is multiplied by: growth, and 1.4 while Ravenous. Keys 3 and 4 use growth alone. */
    static float might(LivingEntity caster, int sequence) {
        return growth(caster, sequence) * TailDevourerHunger.fury(caster);
    }

    /** How much further those keys reach now, in blocks: 2 while Ravenous. */
    static double reach(LivingEntity caster, double blocks) {
        return blocks + TailDevourerHunger.longer(caster);
    }

    /** Says why, and refuses: nothing is paid. */
    static AbilityWheel.Result refuse(ServerPlayer player, String why) {
        Spells.tell(player, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }

    /** After a relog or a death: nothing of the timed casts is left over. */
    static void clearState(Player player) {
        for (TailDevourerPart part : PARTS) part.clearState(player);
    }
}
