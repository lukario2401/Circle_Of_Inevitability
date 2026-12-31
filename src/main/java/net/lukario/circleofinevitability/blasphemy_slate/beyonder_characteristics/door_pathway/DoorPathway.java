package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.OnceBitten;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Door Pathway: everything is a door, and you hold the key. Not the Planeswalker, which is the old Pathway of that name. All seven keys are
 * here (Door 9, the Magician's tricks 8, Position 7, Replication 6, Space 5, Concealment and Conceptualization 4, Seals 3). The book: docs/pathways/door_pathway/DOOR.md.
 *
 *   DoorLocks, Authority           the seven locks in every enemy (status/Locks)
 *   StandingDoors                  Doors that stay (combat/Passages)
 *   DoorGrowth                     how everything grows: hover texts, the guide and the chat read it (menu/GrowthList)
 *   Eye                            where a cast begins: your own eyes, or a Peephole
 *   Keyhole, DoorOpening, OpenYourself, Peephole, WoodenDoors, Everything      key 1
 *   Openables                      what counts as a Door (one more: Openables.add)
 *   Tricks, Acts                   key 2 (one more trick: Tricks.TRICKS; one more Act: Acts.PAIRS)
 *   Slam, CrystalBall, Interference, Veils, StarKey, Places, Times                 key 3 (one more question: CrystalBall.ask)
 *   Coordinates, Portals           places one knows
 *   Kept                           what one has chosen, counted and written, saved with the player
 *   Book, Recording, Reading, Readers, Deeds, States, Replicas, Scenes      key 4 (one more creature: Deeds.ALL; one more state: States.ALL)
 *   Space, Blink, Travels, Hands, ExileDoors, Rifts, Wander, Crowds, Planets, AnotherWorld, Everywhere                                key 5
 *   Secrets, Concealing, Rooms, KeptSecrets, Nameless, Changes, Charms, MythicalForms, Toys, Globes      key 6 (one more thing a form does: MythicalForms.second)
 *   Seals, Cages, BodySeals, Labyrinth, StarrySky, SealAway, Laws, DarkSphere      key 7 (one more law: Laws and SealsFx.Away; one more seal: BodySeals and SealsFx.BodySeal)
 *   Worms                          Worms of Star and Starry eyes
 *   DoorPermissions                the seven Permissions (combat/Permissions), from Sequence 2, 1 and 0 on
 *   Home, Ascension                At home anywhere, Prayers, Ritualistic Magic; what happens when somebody becomes the Door
 *   DoorPassives, DoorEvents       what one has without doing anything, and everything that listens to the world
 *   DoorMobs, DoorGuide            the creatures of this Pathway; what /beyonder guide says
 *
 * To add an ability: write its cast (it returns AbilityWheel.Result), add a line to a key below and one to DoorGrowth. Its icon is
 * ability_menus/door_pathway/<key>.
 */
public final class DoorPathway {

    public static final String PATHWAY = "Door";
    static final float DAMAGE_GROWS = .15f, REACH_GROWS = .1f, TIME_GROWS = .1f;
    /** Ticks between two casts, and for how long the same hold does nothing to somebody after it has ended. */
    static final int PACE = 8, ONCE = 120;
    private static final Map<UUID, Long> CAST = new HashMap<>();

    /** What each entry does before it grows, for the guide. */
    static final Map<String, String> DOES = new HashMap<>();

    static final AbilityWheel DOOR_KEY = doorKey();
    static final AbilityWheel TRICKS_KEY = Tricks.key(wheel("door_tricks", "The Magician's tricks"));
    static final AbilityWheel POSITION_KEY = positionKey();
    static final AbilityWheel REPLICATION_KEY = replicationKey();

    static {
        DoorLocks.init();
        DoorOpening.init();
        Peephole.init();
        Everything.init();
        Interference.init();
        DoorPassives.init();
        Recording.init();
        States.init();
        Replicas.init();
        Space.init();
        Secrets.init();
        Seals.init();
        DoorPermissions.init();
        Home.init();
        Ascension.init();
    }

    private DoorPathway() {}

    private static AbilityWheel doorKey() {
        AbilityWheel key = wheel("door_door", "Door");
        add(key, "keyhole", "Keyhole", 9, 30, Keyhole::cast, "A straight ray of starlight, there at once. It opens the Door lock: armour and shields count a third less against you.")
                .costBy((player, cost) -> price(player, "keyhole", DoorGrowth.KEYHOLE_COST.at(sequenceOf(player)), cost, 30));
        add(key, "door_opening", "Door Opening", 9, LowSequenceCosts.SEQ9_NORMAL, DoorOpening::cast,
                "Look at a wall, a floor or a ceiling: a Door opens in it, and you come out on the far side. On a door, a gate or a chest it opens what is shut and shuts what is open, for everybody but your side. A chest you have just opened is locked by using it again.");
        add(key, "open_yourself", "Open Yourself", 9, LowSequenceCosts.SEQ9_HEAVY, OpenYourself::cast,
                "A Door in your own body: for a second arrows, blows and abilities go through you, and what holds you falls off. You cannot strike meanwhile. It wounds you, and it can kill you.");
        add(key, "peephole", "Peephole", 7, 150, Peephole::cast, "Look through a wall, a floor or a ceiling, up to 16 blocks deep. Keyhole, Slam the Door and the tricks come out of the hole. Moving ends it.").free(player -> Peephole.looks(player) || net.lukario.circleofinevitability.combat.Elsewhere.isAway(player));
        add(key, "wooden_door", "Wooden Door", 2, 28000, WoodenDoors::cast, "A real door, made of yourself: it costs 6 health as well. Choose the Coordinate it leads to. It stands until somebody breaks it, and you can have three.").notCopyable();
        add(key, "open_everything", "Open or Close Everything", 0, 78000, Everything::cast, "The whole world, for one minute. You choose which when you pick it.").opens(Everything::choose).notCopyable();
        return key;
    }

    private static AbilityWheel positionKey() {
        AbilityWheel key = wheel("door_position", "Position");
        add(key, "slam_the_door", "Slam the Door", 7, 260, Slam::cast,
                "A tall Door opens where the enemy stands, and slams 0.8 seconds later. Armour does not count, and every open lock bangs shut for more damage. Two blocks aside and it misses, unless the Position lock is open.")
                .costBy((player, cost) -> price(player, "slam_the_door", DoorGrowth.SLAM_COST.at(sequenceOf(player)), cost, 260));
        add(key, "crystal_ball", "Crystal Ball", 7, 200, CrystalBall::cast, "Ask it a question, and stand still for 2 seconds.").opens(CrystalBall::choose);
        add(key, "interference", "Interference", 7, 250, Interference::cast,
                "For a minute whoever asks the stars about you gets a wrong answer: senses and tracking point somewhere else, homing shots lose you, and creatures forget you as soon as you are out of their sight.");
        add(key, "dimension_sight", "Dimension Sight", 2, 24000, Veils::cast,
                "A round veil shows another place: a Coordinate, or somebody the Crystal Ball has found. For 30 seconds you cast through it as if you stood there. A friend who touches it looks too. Moving brings you back.").opens(Veils::choose).free(player -> net.lukario.circleofinevitability.combat.Elsewhere.isAway(player));
        add(key, "star_key", "Star Key", 1, 42000, StarKey::cast,
                "Name anything: a player, a kind of creature, a block, a thing you lost. The stars point at it, in any world. Press again, and a Door opens there for you and your friends.").notCopyable();
        add(key, "exchange", "Exchange", 1, 24000, Places::exchange, "Point at one thing, press, point at another, press: they change places, with their speed and with whatever is flying at them. Look at nobody for yourself.");
        add(key, "same_place", "Same Place", 1, 42000, Places::samePlace, "Point at two things, one after the other, and give them the same place. Both take 90 damage past all armour. A wall works as the second.");
        add(key, "lost", "Lost", 1, 36000, Places::lost, "One enemy loses its own place for 10 seconds, players and bosses for 5: it wanders about, its shots fly anywhere, its teleports end anywhere.");
        add(key, "where_it_was", "Where It Was", 0, 60000, Times::was, "One creature, or you if you look at nobody, is back where and how it was 10 seconds ago: place, health, effects, spirituality.");
        add(key, "where_it_will_be", "Where It Will Be", 0, 66000, Times::willBe, "Point at an enemy, press, point at a spot within 64 blocks, press. In 6 seconds it will be there, whatever it does, with all seven locks open.");
        add(key, "where_its_mind_is", "Where Its Mind Is", 0, 56000, Times::mind, "You put its mind somewhere else, and the body stands there empty: 8 seconds, players 4, bosses 3. With nobody before you, your own mind looks around within 128 blocks.").free(player -> Times.isSafe(player));
        return key;
    }

    private static AbilityWheel replicationKey() {
        AbilityWheel key = wheel("door_replication", "Replication");
        add(key, "record", "Record", 6, 700, Recording::cast,
                "For 6 seconds you watch. The first power that anybody in sight within 24 blocks uses is written into your book, if the ink holds. What only a creature can do counts too: a Creeper's blast, a Ghast's fireball.").notCopyable();
        add(key, "read_a_page", "Read a Page", 6, 100, Reading::cast,
                "Choose a page, and it happens the way its owner would have done it, for a third of what it cost them. Then the page burns. The key alone reads the next copy.").opens(Reading::choose).costBy(Reading::price).notCopyable();
        add(key, "copy_a_state", "Copy a State", 4, States.COST, States::cast,
                "You write down what something is instead of what it does: 3 seconds within 8 blocks of it, and a brown page. Reading it makes you that for 60 seconds.").notCopyable();
        add(key, "replicate_a_power", "Replicate a Power", 2, 9000, Replicas::power,
                "No page needed. You use any power you understand: seen five times, read three times, or felt on your own skin twice. It costs one and a half times what it costs its owner.").opens(Replicas::choosePower).costBy(Replicas::powerPrice).notCopyable();
        add(key, "replicate_a_person", "Replicate a Person", 2, Replicas.PERSON_PRICE, Replicas::person,
                "Somebody you have met steps out of a Door, does one single thing and is gone. A player uses the strongest power you have seen from them. A creature does its worst, twice as hard.").opens(Replicas::choosePerson).notCopyable();
        add(key, "replicate_a_scene", "Replicate a Scene", 2, 28000, Scenes::cast,
                "Choose a Coordinate. Go there with everybody within 8 blocks, through every ban and wall. Or bring it here: for 30 seconds 16 blocks around you are that place, and only your enemies drown and burn in it.").opens(Scenes::choose).notCopyable();
        add(key, "replicate_yourself", "Replicate Yourself", 0, 64000, Replicas::yourself,
                "Three more of you for 40 seconds. Each repeats what you cast a second later at 40%. Nobody can tell which one is real, and if you are killed, one of the others was you.").notCopyable();
        add(key, "replicate_an_authority", "Replicate an Authority", 0, 78000, Replicas::authority,
                "Name another Pathway. For 30 seconds this key holds its Sequence 0 abilities as well, and you use them as its god would, at three quarters of the strength.").opens(Replicas::chooseAuthority).notCopyable();
        return key.guests(Replicas::lent);
    }

    /** One entry: its hover text says what it does, what it has learnt so far and what comes next, and its price follows the bar. */
    static AbilityWheel add(AbilityWheel wheel, String id, String name, int sequence, int cost, AbilityWheel.Cast cast, String does) {
        DOES.put(id, does);
        return wheel.entry(id, icon(id), name, sequence, cost, 0, cast)
                .description(player -> DoorGrowth.GROWTH.describe(id, does, player == null ? sequence : sequenceOf(player)))
                .costBy((player, now) -> price(player, id, now, now, now));
    }

    /** Nothing ever becomes free: a fiftieth of the whole bar at least, a twentieth once it has changed form. 'now' may already be a multiple of 'base'. */
    static int price(Player player, String id, double price, float now, float base) {
        float full = Spells.maxSpiritualityOf(player);
        boolean own = id.equals("keyhole") || id.equals("slam_the_door");                        // they have a price for every Sequence
        double least = own ? 0 : full / (DoorGrowth.GROWTH.hasForm(id, sequenceOf(player)) ? 20 : 50);
        double times = own && base > 0 ? now / base : 1;
        return (int) Math.round(Math.max(price * times, least));
    }

    // ---------- the keys ----------

    /** Key 1: Door. */
    public static void doorKeyOne(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 9)) DOOR_KEY.press(player); }

    /** Key 2: the Magician's tricks. */
    public static void doorKeyTwo(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 8)) TRICKS_KEY.press(player); }

    /** Key 3: Position. */
    public static void doorKeyThree(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 7)) POSITION_KEY.press(player); }

    /** Key 4: Replication. */
    public static void doorKeyFour(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 6)) REPLICATION_KEY.press(player); }

    /** Key 5: Space. */
    public static void doorKeyFive(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 5)) Space.KEY.press(player); }

    /** Key 6: Concealment and Conceptualization. */
    public static void doorKeySix(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 4)) Secrets.KEY.press(player); }

    /** Key 7: Seals. */
    public static void doorKeySeven(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 3)) Seals.KEY.press(player); }

    /** Casts this entry now, as if its key had been pressed: for a list whose choice is the cast. */
    static void fire(ServerPlayer player, String id) {
        for (AbilityWheel wheel : keys()) if (wheel.entry(id) != null) wheel.cast(player, wheel.entry(id));
    }

    static AbilityWheel[] keys() { return new AbilityWheel[]{DOOR_KEY, TRICKS_KEY, POSITION_KEY, REPLICATION_KEY, Space.KEY, Secrets.KEY, Seals.KEY}; }

    /** A cast takes about half a second: a key held down does not fire faster than that. */
    private static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY) || !Beyonder.hasSequence(player, sequence)) return false;
        if (player.isShiftKeyDown()) return true;
        long now = player.level().getGameTime(), last = CAST.getOrDefault(player.getUUID(), now - PACE);
        if (now >= last && now - last < PACE) return false;
        CAST.put(player.getUUID(), now);
        return true;
    }

    private static AbilityWheel wheel(String id, String title) { return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).noCooldowns().selectThenFire(); }

    static @Nullable AbilityWheel.Entry entry(String id) {
        for (AbilityWheel wheel : keys()) {
            AbilityWheel.Entry one = wheel.entry(id);
            if (one != null) return one;
        }
        return null;
    }

    static String icon(String name) { return "ability_menus/door_pathway/" + name; }

    // ---------- who ----------

    /** This Pathway, at this Sequence or stronger. */
    public static boolean isDoor(LivingEntity entity, int sequence) {
        String pathway = entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity);
        return PATHWAY.equals(pathway) && Beyonder.hasSequence(entity, sequence);
    }

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { MythicalForms.grows(player, sl); }

    /** 9 to 0 (9 for someone who only borrows these powers). */
    static int sequenceOf(LivingEntity entity) {
        for (int sequence = 0; sequence < 9; sequence++) if (Beyonder.hasSequence(entity, sequence)) return sequence;
        return 9;
    }

    // ---------- how everything grows ----------

    /** Damage of an ability that opened at 'opened'. Numbers that DoorGrowth names count as they are. */
    static float grown(LivingEntity you, int opened, float damage) { return damage * (1 + DAMAGE_GROWS * Math.max(0, opened - sequenceOf(you))); }

    static double grownReach(LivingEntity you, int opened, double blocks) { return blocks * (1 + REACH_GROWS * Math.max(0, opened - sequenceOf(you))); }

    static int grownTime(LivingEntity you, int opened, int ticks) { return Math.round(ticks * (1 + TIME_GROWS * Math.max(0, opened - sequenceOf(you)))); }

    // ---------- blows and holds ----------

    /** The most one blow may do to them: half of a player's full health, three quarters from Sequence 2 on. */
    static float most(LivingEntity you, LivingEntity target) {
        return target instanceof Player ? target.getMaxHealth() * (sequenceOf(you) <= 2 ? .75f : .5f) : Float.MAX_VALUE;
    }

    /** While one of these blows lands: whose it is. DoorEvents holds it to most(...) after the open locks have had their say. */
    static @Nullable LivingEntity striker;

    /** A blow of this Pathway. 'through': past barriers and wards. */
    static void strike(LivingEntity you, LivingEntity target, float damage, boolean through) {
        LivingEntity before = striker;
        striker = you;
        try {
            if (through) Spells.strikeThrough(you, target, Math.min(damage, most(you, target)));
            else Spells.strike(you, target, Math.min(damage, most(you, target)));
        } finally {
            striker = before;
        }
    }

    /** Past all armour, shields and resistance. */
    static void strikeTrue(LivingEntity you, LivingEntity target, float damage) {
        LivingEntity before = striker;
        boolean whole = DoorLocks.whole;
        striker = you;
        DoorLocks.whole = true;
        try {
            Spells.strikeTrue(you, target, Math.min(damage, most(you, target)));
        } finally {
            striker = before;
            DoorLocks.whole = whole;
        }
    }

    /** Nobody falls for the same hold twice in a row: how long it lasts on them now (half on players and bosses), or 0. Its time grows. */
    static int hold(LivingEntity you, LivingEntity who, String trick, int opened, int ticks) {
        int time = grownTime(you, opened, ticks);
        return holdFor(you, who, trick, DoorLocks.great(who) ? Math.max(1, time / 2) : time);
    }

    /** The same for a time that is already right. */
    static int holdFor(LivingEntity you, LivingEntity who, String trick, int ticks) {
        String name = "door/" + trick;
        if (OnceBitten.safeFrom(who, name)) {
            if (you instanceof ServerPlayer player) LocksFx.onceBitten(player, who, Math.min(40, OnceBitten.ticksLeft(who, name)));
            return 0;
        }
        OnceBitten.bitten(who, name, ticks, ONCE);
        return ticks;
    }

    static AbilityWheel.Result refuse(LivingEntity you, String why) {
        Spells.tell(you, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }

    // ---------- seven small stars ----------

    /** The authorities whose key has opened. */
    static Set<Authority> begun(int sequence) {
        Set<Authority> out = EnumSet.noneOf(Authority.class);
        for (Authority one : Authority.values()) if (sequence <= 10 - one.key) out.add(one);
        return out;
    }

    static void stars(ServerPlayer player) {
        if (!isDoor(player, 9)) DoorHud.hideStars(player);
        else {
            Set<Authority> begun = begun(sequenceOf(player));
            DoorHud.stars(player, one -> DoorPermissions.of(one).holds(player) ? DoorHud.Star.BRIGHT : begun.contains(one) ? DoorHud.Star.PALE : DoorHud.Star.DARK);
        }
    }

    static void forget(UUID who) { CAST.remove(who); }
}
