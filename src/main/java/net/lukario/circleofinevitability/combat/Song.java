package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Song: something sung for as long as the singer likes, in bars that go round. Every bar does its part, the last bar of each
 * round is the climax, and with every round the song swells. (combat/Performance is the other one: played once, up to a
 * finale.) For players and mobs, from any class:
 *
 *   Song.of(singer, "my_class_dirge")                   // the melody's name, starting with your class
 *       .bars(40, 5)                                    // a bar is 2 seconds, 5 make a round (the default)
 *       .swell(3, 0.15f)                                // each round 15% stronger, 3 times at most (the default)
 *       .slow(0.15f)                                    // walks 15% slower meanwhile (default: not slowed)
 *       .heavyBlow(0.25f)                               // one blow for a quarter of max health breaks it off (default: none does)
 *       .pay(20, () -> takeSpirituality(player, 150))   // every second; it ends (FADED) when this says false
 *       .onBar((song, bar) -> ...)                      // bar 0 to 3: song.strength() is 1 to 1.45
 *       .onClimax(song -> ...)                          // instead of the last bar
 *       .onEnd((song, end) -> ...)                      // exactly once, however it ended: undo looks here
 *       .start();                                       // false: they cannot sing now (silenced, dead), nothing has happened
 *
 *   Song now = Song.of(singer);                         // the one they sing, or null
 *   Song.isSinging(singer, "my_class_dirge")            // this melody, first voice
 *   now.stop();                                         // End.STOPPED
 *
 * Another start(...) while one is going on changes the melody: the swell is kept, the bar begins anew, the old one ends
 * with End.CHANGED. With .second(true) on the NEW one, the old melody goes on as the second voice at half strength (its onBar and
 * onClimax go on, song.isSecond() is true) until the song ends or the melody changes again: two songs at once.
 *
 * The first bar is sung at once, and pay(...) is asked for the first time after its first interval: take the price of beginning
 * yourself, before start().
 *
 * It ends by itself (End.BROKEN) when the singer dies, leaves, changes world, is silenced or stunned (a root on ABILITIES), or
 * takes a heavy blow; a second voice always ends with the first. It runs by itself once started. Not saved.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Song {
    /** stop() was called, another melody took its place, it was not paid for, or something broke it off. */
    public enum End { STOPPED, CHANGED, FADED, BROKEN }

    @FunctionalInterface public interface Bar { void sung(Song song, int bar); }
    @FunctionalInterface public interface Ended { void ended(Song song, End end); }

    /** How strong a melody is as the second voice. */
    public static final float SECOND_VOICE = 0.5f;

    private static final Identifier SLOW = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "song_slow");
    private static final Map<UUID, Song> FIRST = new HashMap<>(), SECOND = new HashMap<>();

    private final LivingEntity singer;
    private final String name;
    private int barTicks = 40;
    private int round = 5;
    private int swellMost = 3;
    private float swellEach = 0.15f;
    private float slow;
    private float heavyBlow;
    private int payEvery;
    private BooleanSupplier price = () -> true;
    private boolean keepOld;
    private Bar onBar = (song, bar) -> {};
    private @Nullable Consumer<Song> onClimax;
    private Ended onEnd = (song, end) -> {};

    private @Nullable ServerLevel level;
    private int keptSwell;
    private int sung;
    private boolean second;
    private boolean closed;

    private Song(LivingEntity singer, String name) {
        this.singer = singer;
        this.name = name;
    }

    // =========================
    // Writing one
    // =========================

    /** A song for this creature to sing. Nothing happens until start(). */
    public static Song of(LivingEntity singer, String name) { return new Song(singer, name); }

    /** How long a bar is, and how many make a round (the last of them is the climax). */
    public Song bars(int ticks, int round) {
        barTicks = Math.max(1, ticks);
        this.round = Math.max(1, round);
        return this;
    }

    /** Every round makes it this much stronger, so many times at most. */
    public Song swell(int most, float each) {
        swellMost = Math.max(0, most);
        swellEach = each;
        return this;
    }

    /** How much slower the singer walks meanwhile (0.15 = 15%). */
    public Song slow(float share) {
        slow = Math.clamp(share, 0f, 1f);
        return this;
    }

    /** One blow that takes at least this share of the singer's maximum health breaks it off. */
    public Song heavyBlow(float shareOfMaxHealth) {
        heavyBlow = shareOfMaxHealth;
        return this;
    }

    /** Asked every so many ticks: false, and it fades. As a second voice it costs nothing more. */
    public Song pay(int every, BooleanSupplier price) {
        payEvery = every;
        this.price = price;
        return this;
    }

    /** The melody that is sung now goes on beneath this one, at half strength. */
    public Song second(boolean keepTheOldOne) {
        keepOld = keepTheOldOne;
        return this;
    }

    public Song onBar(Bar action) { onBar = action; return this; }
    /** Runs in place of the last bar of a round. Without it onBar gets that one too. */
    public Song onClimax(Consumer<Song> action) { onClimax = action; return this; }
    /** Runs once when it is over, however that came about. */
    public Song onEnd(Ended action) { onEnd = action; return this; }

    /** Begins, in place of whatever was sung before. False (and nothing happens) when they cannot sing now. */
    public boolean start() {
        if (level != null || !(singer.level() instanceof ServerLevel sl) || !able(singer)) return false;
        level = sl;
        Song old = of(singer), beneath = secondOf(singer);
        if (old != null) keptSwell = Math.min(swellMost, old.swell());
        FIRST.put(singer.getUUID(), this);
        if (beneath != null) beneath.close(End.CHANGED);
        if (old != null && keepOld) {
            old.second = true;
            SECOND.put(singer.getUUID(), old);
        } else if (old != null) {
            old.close(End.CHANGED);
        }
        slowDown(singer);
        return true;
    }

    // =========================
    // Asking about it
    // =========================

    /** What this one sings now (first voice), or null. */
    public static @Nullable Song of(Entity singer) { return in(FIRST, singer); }
    /** What sounds beneath it, or null. */
    public static @Nullable Song secondOf(Entity singer) { return in(SECOND, singer); }

    public static boolean isSinging(Entity singer, String name) {
        Song one = of(singer);
        return one != null && one.name.equals(name);
    }

    private static @Nullable Song in(Map<UUID, Song> voice, Entity singer) {
        Song one = voice.get(singer.getUUID());
        // a body that is gone (a death, a relog) sings nothing
        if (one != null && one.singer != singer) one.end(End.BROKEN);
        return one == null || one.closed ? null : one;
    }

    public LivingEntity singer() { return singer; }
    public String name() { return name; }

    /** 1, and more with every round; half of that as the second voice. */
    public float strength() { return (1f + swellEach * swell()) * (second ? SECOND_VOICE : 1f); }

    /** How often it has swelled: 0 in the first round (what a changed melody brought along counts). */
    public int swell() { return Math.min(swellMost, keptSwell + Math.max(0, sung - 1) / (barTicks * round)); }

    public boolean isSecond() { return second; }
    public int ticksSung() { return sung; }
    public ServerLevel level() { return level != null ? level : (ServerLevel) singer.level(); }

    /** Ends it now (and the second voice, if this is the first). */
    public void stop() { end(End.STOPPED); }

    /** Ends it now as if something had broken it off. */
    public void breakOff() { end(End.BROKEN); }

    // =========================
    // Singing
    // =========================

    private static boolean able(LivingEntity one) {
        return one.isAlive() && !one.isRemoved() && !Silence.isSilenced(one);
    }

    /** One tick of it. It is called by itself every tick; only a test calls it by hand. */
    public void tick() {
        if (closed || level == null) return;
        if (!able(singer) || singer.level() != level) {
            end(End.BROKEN);
            return;
        }
        int at = sung++;
        try {
            if (at % barTicks == 0) {
                int bar = at / barTicks % round;
                if (bar == round - 1 && onClimax != null) onClimax.accept(this);
                else onBar.sung(this, bar);
            }
            if (!closed && !second && payEvery > 0 && sung % payEvery == 0 && !price.getAsBoolean()) end(End.FADED);
        } catch (RuntimeException error) {
            CircleOfInevitability.LOGGER.error("The song {} failed", name, error);
            end(End.BROKEN);
        }
    }

    /** The first voice takes the second along. */
    private void end(End how) {
        Song beneath = second || level == null ? null : SECOND.get(singer.getUUID());
        close(how);
        if (beneath != null && beneath.singer == singer) beneath.close(how);
    }

    private void close(End how) {
        if (closed || level == null) return;
        closed = true;
        FIRST.remove(singer.getUUID(), this);
        SECOND.remove(singer.getUUID(), this);
        slowDown(singer);
        try {
            onEnd.ended(this, how);
        } catch (RuntimeException error) {
            CircleOfInevitability.LOGGER.error("The end of the song {} failed", name, error);
        }
    }

    /** As slow as the first voice asks for. */
    private static void slowDown(LivingEntity singer) {
        AttributeInstance speed = singer.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        Song first = FIRST.get(singer.getUUID());
        if (first == null || first.slow <= 0) speed.removeModifier(SLOW);
        else speed.addOrUpdateTransientModifier(new AttributeModifier(SLOW, -first.slow, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onSongServerTick(TickEvent.ServerTickEvent.Post event) {
        if (FIRST.isEmpty()) return;
        for (Song one : List.copyOf(FIRST.values())) {
            Song beneath = SECOND.get(one.singer.getUUID());
            one.tick();
            if (beneath != null) beneath.tick();
        }
    }

    // After every armour, ward and boon has changed the amount: what is really taken counts.
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSongDamage(LivingDamageEvent event) {
        LivingEntity one = event.getEntity();
        if (FIRST.isEmpty() || one.level().isClientSide()) return;
        Song now = of(one);
        if (now != null && now.heavyBlow > 0 && event.getAmount() >= one.getMaxHealth() * now.heavyBlow) now.breakOff();
    }

    // their last breath: onEnd still finds them where they fell
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSongDeath(LivingDeathEvent event) {
        if (FIRST.isEmpty() || event.getEntity().level().isClientSide()) return;
        Song now = of(event.getEntity());
        if (now != null) now.breakOff();
    }

    @SubscribeEvent
    public static void onSongLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Song now = of(event.getEntity());
        if (now != null) now.breakOff();
    }

    @SubscribeEvent
    public static void onSongServerStops(ServerStoppingEvent event) {
        FIRST.clear();
        SECOND.clear();
    }
}
