package net.lukario.circleofinevitability;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Forge's config APIs
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config
{
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.IntValue DAMAGE_FX_RESET_SECONDS = BUILDER
            .comment("Seconds without damage to a target before its gold cumulative damage resets. Players can override with /damagefx reset <seconds>.")
            .defineInRange("damageFxResetSeconds", 5, 1, 3600);

    private static final ForgeConfigSpec.IntValue BEYONDER_MOB_FRIEND_LIMIT = BUILDER
            .comment("The most Beyonder mob friends one player can have around at once. /beyondermob friendlimit <n> changes it in game.")
            .defineInRange("beyonderMobFriendLimit", 5, 1, 100);

    private static final ForgeConfigSpec.BooleanValue LOG_DIRT_BLOCK = BUILDER
            .comment("Whether to log the dirt block on common setup")
            .define("logDirtBlock", true);

    private static final ForgeConfigSpec.IntValue MAGIC_NUMBER = BUILDER
            .comment("A magic number")
            .defineInRange("magicNumber", 42, 0, Integer.MAX_VALUE);

    public static final ForgeConfigSpec.ConfigValue<String> MAGIC_NUMBER_INTRODUCTION = BUILDER
            .comment("What you want the introduction message to be for the magic number")
            .define("magicNumberIntroduction", "The magic number is... ");

    // a list of strings that are treated as resource locations for items
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> ITEM_STRINGS = BUILDER
            .comment("A list of items to log on common setup.")
            .defineListAllowEmpty("items", List.of("minecraft:iron_ingot"), Config::validateItemName);

    private static final ForgeConfigSpec.BooleanValue PATRIARCH_OWN_DESIRE = BUILDER
            .comment("The Patriarch Pathway's own desire (Satisfaction), with its pull when it runs low. false turns it off.")
            .define("patriarchOwnDesire", true);

    private static final ForgeConfigSpec.BooleanValue BLACK_EMPEROR_SCREEN_TRICKS = BUILDER
            .comment("The Black Emperor Pathway's Disorder may turn a player's walking keys, change their hotbar slot and show them a full health bar, and when an Emperor rises lamps, clocks, compasses and signs look odd for a minute. false turns it off, on a server for everybody and on a client for yourself.")
            .define("blackEmperorScreenTricks", true);

    private static final ForgeConfigSpec.BooleanValue BLACK_EMPEROR_TWISTED_CHAT = BUILDER
            .comment("The Black Emperor Pathway's Twist Its Words may turn a few words of an enemy player's chat into their opposite for 30 seconds. false turns it off for the whole server.")
            .define("blackEmperorTwistedChat", true);

    /** One switch for each loophole a Black Emperor finds in the world's law (WorldLaw). */
    private static final java.util.Map<net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.WorldLaw, ForgeConfigSpec.BooleanValue> BLACK_EMPEROR_LOOPHOLES = new java.util.LinkedHashMap<>();

    static {
        for (var law : net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.WorldLaw.values())
            BLACK_EMPEROR_LOOPHOLES.put(law, BUILDER.comment(law.comment + " false turns it off.").define(law.configName(), true));
    }

    private static final ForgeConfigSpec.BooleanValue DOOR_OPENS_OTHERS = BUILDER
            .comment("The Door Pathway's Door Opening gets chests open that somebody has locked, and keeps other players out of what it has shut. false: it does not touch the locks of other players and only keeps creatures out.")
            .define("doorOpensOthers", true);

    private static final ForgeConfigSpec.BooleanValue DOOR_SCENES_MOVE_BLOCKS = BUILDER
            .comment("The Door Pathway's Replicate a Scene can bring a remembered place here: for a while the blocks around you are the blocks of that place, and then everything is as it was. false: you can only go there.")
            .define("doorScenesMoveBlocks", true);

    private static final java.util.Map<net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.Authority, ForgeConfigSpec.BooleanValue> DOOR_PERMISSIONS = new java.util.LinkedHashMap<>();

    static {
        for (var authority : net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.Authority.values())
            DOOR_PERMISSIONS.put(authority, BUILDER.comment("Door Pathway: the Permission of " + authority.title + ", from Sequence " + authority.heldFrom + ". false turns it off for everybody.").define(authority.configName(), true));
    }

    private static final ForgeConfigSpec.BooleanValue DOOR_HIDES_NAMES = BUILDER
            .comment("Door Pathway, Sequence 0: the name of a Door turns into small stars in chat, on signs, in the player list and in death messages. false keeps names readable.")
            .define("doorHidesNames", true);

    private static final java.util.Map<net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.Authority, ForgeConfigSpec.BooleanValue> DARKNESS_PERMISSIONS = new java.util.LinkedHashMap<>();

    static {
        for (var authority : net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.Authority.values())
            DARKNESS_PERMISSIONS.put(authority, BUILDER.comment("Darkness Pathway: the Permission of " + authority.title + ", from Sequence " + authority.heldFrom + ". false turns it off for everybody.").define(authority.configName(), true));
    }

    private static final ForgeConfigSpec.BooleanValue DARKNESS_HIDES_NAMES = BUILDER
            .comment("Darkness Pathway, Sequence 0: the name of Darkness and the place they are at turn into pencil scribble in chat and on signs. false keeps both readable.")
            .define("darknessHidesNames", true);

    private static final ForgeConfigSpec.IntValue DARKNESS_SOLITUDE_MINUTES = BUILDER
            .comment("Darkness Pathway, the ritual to Sequence 2: how many real minutes alone in the dark it takes. 60 are three Minecraft days.")
            .defineInRange("darknessSolitudeMinutes", 60, 1, 600);

    private static final ForgeConfigSpec.BooleanValue DARKNESS_PUTS_OUT_LIGHTS = BUILDER
            .comment("The Darkness Pathway's Lights Out, Night Domain and Nightfall put out torches and lamps in the world for a while; they burn again by themselves. false: the blocks stay as they are.")
            .define("darknessPutsOutLights", true);

    private static final ForgeConfigSpec.BooleanValue DARKNESS_WATER_ON_SCREEN = BUILDER
            .comment("Darkness Pathway: players see the black water rise over their own screen. false: only as a small gauge.")
            .define("darknessWaterOnScreen", true);

    private static final ForgeConfigSpec.BooleanValue DARKNESS_BLACK_SCREEN = BUILDER
            .comment("Darkness Pathway: the screen turns black for a moment when a player goes under. false: it only gets darker.")
            .define("darknessBlackScreen", true);

    private static final ForgeConfigSpec.BooleanValue DARKNESS_SPIRITS_WANDER = BUILDER
            .comment("Darkness Pathway: natural spirits wander at night near Darkness Beyonders of Sequence 6 and stronger, one or two at a time. false: none come by themselves.")
            .define("darknessSpiritsWander", true);

    private static final ForgeConfigSpec.BooleanValue DARKNESS_ERASES_BLOCKS = BUILDER
            .comment("Darkness Pathway: Erase a Part and Cross Out may take blocks out of the world for a few seconds; they come back by themselves. false: the ground and all buildings stay.")
            .define("darknessErasesBlocks", true);

    /** What the disasters of the Darkness Pathway do to blocks. */
    public enum DisasterBlocks { COME_BACK, STAY_BROKEN, NOTHING }

    private static final ForgeConfigSpec.EnumValue<DisasterBlocks> DARKNESS_DISASTERS = BUILDER
            .comment("Darkness Pathway: what Ill-Fated Ground, A Nation's Misfortune and Catastrophe do to blocks. COME_BACK: everything is as it was a little later. STAY_BROKEN: it is real, cracks, craters and withered fields stay. NOTHING: no block changes.")
            .defineEnum("darknessDisasters", DisasterBlocks.COME_BACK);

    private static final ForgeConfigSpec.BooleanValue FOOL_LIES_FOOL_PLAYERS = BUILDER
            .comment("Players can believe the Lies of a Fool Beyonder (painted fires, figurines, images). Off: only creatures do.")
            .define("foolLiesFoolPlayers", true);

    private static final ForgeConfigSpec.BooleanValue FOOL_THOUGHTS_FOOL_PLAYERS = BUILDER
            .comment("A Fool Beyonder can lay a False Thought into the head of a player. Off: only into those of creatures.")
            .define("foolThoughtsFoolPlayers", true);

    private static final ForgeConfigSpec.BooleanValue FOOL_FACES_FOOL_PLAYERS = BUILDER
            .comment("Players see the false faces of a Fool Beyonder (Take a Face, Give a Face), and their friends' abilities spare whoever looks like one of them. The chat always keeps real names. Off: a Fool can look like creatures and things and like people who don't exist, but not like another player.")
            .define("foolFacesFoolPlayers", true);

    private static final ForgeConfigSpec.IntValue FOOL_MOST_PUPPETS = BUILDER
            .comment("The most puppets one Fool Beyonder can have, whatever their Sequence allows (1 at Sequence 5 up to 40 at Sequence 0). A server has to carry them.")
            .defineInRange("foolMostPuppets", 40, 1, 200);

    private static final java.util.Map<net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.Authority, ForgeConfigSpec.BooleanValue> FOOL_PERMISSIONS = new java.util.LinkedHashMap<>();

    static {
        for (var authority : net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.Authority.values())
            FOOL_PERMISSIONS.put(authority, BUILDER.comment("Fool Pathway: the Permission of " + authority.title + ", from Sequence " + Math.max(authority.inPartFrom, 0) + ". false turns it off for everybody.").define(authority.configName(), true));
    }

    private static final ForgeConfigSpec.IntValue FOOL_MOST_RETURNS = BUILDER
            .comment("Fool Pathway: how often at most somebody can get up from the dead before they have to wait for a new Minecraft day (4 from Sequence 2 on, 6 at Sequence 0, whatever is less). 0: never.")
            .defineInRange("foolMostReturns", 6, 0, 6);

    private static final ForgeConfigSpec.BooleanValue FOOL_WORDS_COME_TRUE = BUILDER
            .comment("Fool Pathway, Sequence 0: small things they mention in the chat happen (rain, luck, something to eat). false: they are only words.")
            .define("foolWordsComeTrue", true);

    private static final ForgeConfigSpec.BooleanValue FOOL_CITY_STAYS = BUILDER
            .comment("The city a Fool Beyonder has wished for stays in the world for good. Off: it is gone after ten minutes, and everything is as it was.")
            .define("foolCityStays", true);

    static final ForgeConfigSpec SPEC = BUILDER.build();

    public static boolean logDirtBlock;
    public static int damageFxResetSeconds = 5;
    public static boolean patriarchOwnDesire = true;
    public static boolean blackEmperorScreenTricks = true;
    public static boolean blackEmperorTwistedChat = true;
    public static boolean doorOpensOthers = true;
    public static boolean doorScenesMoveBlocks = true;
    public static boolean doorHidesNames = true;
    public static boolean darknessHidesNames = true;
    public static int darknessSolitudeMinutes = 60;
    public static boolean darknessPutsOutLights = true;
    public static boolean darknessWaterOnScreen = true;
    public static boolean darknessBlackScreen = true;
    public static boolean darknessSpiritsWander = true;
    public static boolean darknessErasesBlocks = true;
    public static DisasterBlocks darknessDisasters = DisasterBlocks.COME_BACK;
    public static boolean foolLiesFoolPlayers = true;
    public static boolean foolThoughtsFoolPlayers = true;
    public static boolean foolFacesFoolPlayers = true;
    public static int foolMostPuppets = 40;
    public static boolean foolCityStays = true;
    public static int foolMostReturns = 6;
    public static boolean foolWordsComeTrue = true;
    public static int magicNumber;
    public static String magicNumberIntroduction;
    public static Set<Item> items;

    private static boolean validateItemName(final Object obj)
    {
        return obj instanceof final String itemName && ForgeRegistries.ITEMS.containsKey(Identifier.tryParse(itemName));
    }

    /** Sets the Beyonder mob friend limit now and saves it to the config file. */
    public static void setBeyonderMobFriendLimit(int limit) {
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends.MAX_FRIENDS = limit;
        try {
            BEYONDER_MOB_FRIEND_LIMIT.set(limit);
            BEYONDER_MOB_FRIEND_LIMIT.save();
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.warn("Could not save the Beyonder mob friend limit", e);   // (no config loaded: tests)
        }
    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event)
    {
        if (event.getConfig().getSpec() != SPEC) return;
        damageFxResetSeconds = DAMAGE_FX_RESET_SECONDS.get();
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends.MAX_FRIENDS = BEYONDER_MOB_FRIEND_LIMIT.get();
        patriarchOwnDesire = PATRIARCH_OWN_DESIRE.get();
        blackEmperorScreenTricks = BLACK_EMPEROR_SCREEN_TRICKS.get();
        blackEmperorTwistedChat = BLACK_EMPEROR_TWISTED_CHAT.get();
        doorOpensOthers = DOOR_OPENS_OTHERS.get();
        doorScenesMoveBlocks = DOOR_SCENES_MOVE_BLOCKS.get();
        doorHidesNames = DOOR_HIDES_NAMES.get();
        darknessPutsOutLights = DARKNESS_PUTS_OUT_LIGHTS.get();
        darknessWaterOnScreen = DARKNESS_WATER_ON_SCREEN.get();
        darknessBlackScreen = DARKNESS_BLACK_SCREEN.get();
        darknessSpiritsWander = DARKNESS_SPIRITS_WANDER.get();
        darknessErasesBlocks = DARKNESS_ERASES_BLOCKS.get();
        darknessDisasters = DARKNESS_DISASTERS.get();
        foolLiesFoolPlayers = FOOL_LIES_FOOL_PLAYERS.get();
        foolThoughtsFoolPlayers = FOOL_THOUGHTS_FOOL_PLAYERS.get();
        foolFacesFoolPlayers = FOOL_FACES_FOOL_PLAYERS.get();
        foolMostPuppets = FOOL_MOST_PUPPETS.get();
        foolCityStays = FOOL_CITY_STAYS.get();
        foolMostReturns = FOOL_MOST_RETURNS.get();
        foolWordsComeTrue = FOOL_WORDS_COME_TRUE.get();
        FOOL_PERMISSIONS.forEach((authority, value) -> authority.allowed = value.get());
        darknessHidesNames = DARKNESS_HIDES_NAMES.get();
        darknessSolitudeMinutes = DARKNESS_SOLITUDE_MINUTES.get();
        DARKNESS_PERMISSIONS.forEach((authority, value) -> authority.allowed = value.get());
        DOOR_PERMISSIONS.forEach((authority, value) -> authority.allowed = value.get());
        BLACK_EMPEROR_LOOPHOLES.forEach((law, value) -> law.on = value.get());
        logDirtBlock = LOG_DIRT_BLOCK.get();
        magicNumber = MAGIC_NUMBER.get();
        magicNumberIntroduction = MAGIC_NUMBER_INTRODUCTION.get();

        // convert the list of strings into a set of items
        items = ITEM_STRINGS.get().stream()
                .map(itemName -> ForgeRegistries.ITEMS.getValue(Identifier.tryParse(itemName)))
                .collect(Collectors.toSet());
    }
}
