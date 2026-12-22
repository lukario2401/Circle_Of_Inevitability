package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Performance: something played, sung, danced or written in stages, each one doing its part, up to a finale. The
 * performer may walk meanwhile, and can be broken off. For players and mobs, from any class/ability:
 *
 *   boolean on = Performance.of(player, "my_class_song")     // a name of your own, starting with your class
 *           .stages(20, 60, 100)                             // three stages, 1, 3 and 5 seconds in
 *           .finale(140)                                     // the finale at 7 seconds (then it is over)
 *           .slow(0.35f)                                     // walks 35% slower meanwhile (default: not slowed)
 *           .heavyBlow(0.2f)                                 // one blow for 20% of max health ends it (default: none does)
 *           .onStage(stage -> hurtEveryoneNear(stage))       // 0, 1, 2
 *           .onFinale(() -> hurtEveryoneNearALot())
 *           .onEnd(end -> putTheViolinAway(end == Performance.End.BROKEN))
 *           .start();                                        // false: it cannot perform now, nothing has happened
 *
 *   Performance.isPlaying(player, "my_class_song")
 *   Performance now = Performance.of(player);                // the one it is giving, or null (one at a time)
 *   now.stagesDone()   now.ticksLeft()
 *   now.stop();                                              // it ends it itself: End.STOPPED
 *
 * Something that needs a steady hand (a score written down, a rune drawn) is a performance with only a finale:
 *
 *   Performance.of(player, "my_class_rune").finale(60).still(1).onFinale(() -> theRuneIsDrawn()).start();
 *
 * It ends by itself (End.BROKEN) when the performer dies, leaves, changes dimension, is silenced or stunned (a root on
 * ABILITIES or ATTACK), takes a heavy blow, or with still(...) walks further than that from where it began. onEnd runs
 * exactly once, however it ended, and is the place to undo looks. It runs by itself once started: nothing to tick. A
 * new performance is refused while another is going on, so stop that one first. Not saved.
 *
 * Channel is the other one: a steady beat for a while, rooted if you like, ticked by its owner.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Performance {

    /** How it ended: the finale was played, the performer (or its ability) stopped it, or something broke it off. */
    public enum End { FINISHED, STOPPED, BROKEN }

    private static final Identifier SLOW = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "performance_slow");
    private static final Map<UUID, Performance> PLAYING = new HashMap<>();

    private final LivingEntity performer;
    private final String name;
    private int[] stages = {};
    private int finale = 1;
    private float slow;
    private float heavyBlow;
    private double still = -1;
    private IntConsumer onStage = stage -> {};
    private Runnable onFinale = () -> {};
    private Consumer<End> onEnd = end -> {};

    private ServerLevel level;
    private Vec3 from = Vec3.ZERO;
    private int played;
    private int done;
    private boolean closed;

    private Performance(LivingEntity performer, String name) {
        this.performer = performer;
        this.name = name;
    }

    // =========================
    // Writing one
    // =========================

    /** A performance to be given by this creature. Nothing happens until start(). */
    public static Performance of(LivingEntity performer, String name) {
        return new Performance(performer, name);
    }

    /** When each stage comes, in ticks from the start, earliest first. */
    public Performance stages(int... atTicks) {
        stages = atTicks.clone();
        return this;
    }

    /** When the finale comes, in ticks from the start. The performance is over with it. */
    public Performance finale(int atTick) {
        finale = Math.max(1, atTick);
        return this;
    }

    /** How much slower it walks meanwhile (0.35 = 35%). */
    public Performance slow(float share) {
        slow = Math.clamp(share, 0f, 1f);
        return this;
    }

    /** One blow that takes at least this share of its maximum health breaks it off. */
    public Performance heavyBlow(float shareOfMaxHealth) {
        heavyBlow = shareOfMaxHealth;
        return this;
    }

    /** It must stay within this many blocks of where it began. */
    public Performance still(double blocks) {
        still = blocks;
        return this;
    }

    /** Runs at each stage: 0 for the first. */
    public Performance onStage(IntConsumer action) {
        onStage = action;
        return this;
    }

    public Performance onFinale(Runnable action) {
        onFinale = action;
        return this;
    }

    /** Runs once when it is over, however that came about (after onFinale). */
    public Performance onEnd(Consumer<End> action) {
        onEnd = action;
        return this;
    }

    /** Begins. False (and nothing happens) when it cannot perform now or is giving another performance. */
    public boolean start() {
        if (level != null || !(performer.level() instanceof ServerLevel sl) || of(performer) != null || !able(performer)) return false;
        level = sl;
        from = performer.position();
        PLAYING.put(performer.getUUID(), this);
        var speed = performer.getAttribute(Attributes.MOVEMENT_SPEED);
        if (slow > 0 && speed != null)
            speed.addOrUpdateTransientModifier(new AttributeModifier(SLOW, -slow, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        Later.repeat(sl, 1, Integer.MAX_VALUE, tick -> {
            if (tick > 0) tick();
            return !closed;
        });
        return true;
    }

    // =========================
    // Asking about it
    // =========================

    /** The performance this creature is giving, or null. */
    public static @Nullable Performance of(Entity performer) {
        Performance one = PLAYING.get(performer.getUUID());
        // a body that is gone (a death, a relog, a level unloaded under it) plays nothing
        if (one != null && !one.closed && one.performer != performer) one.close(End.BROKEN);
        return one == null || one.closed ? null : one;
    }

    /** It is giving the performance of this name. */
    public static boolean isPlaying(Entity performer, String name) {
        Performance one = of(performer);
        return one != null && one.name.equals(name);
    }

    public String name() { return name; }
    /** How many stages have been played. */
    public int stagesDone() { return done; }
    public int ticksLeft() { return Math.max(0, finale - played); }

    /** Ends it now, without the finale. */
    public void stop() {
        close(End.STOPPED);
    }

    /** Ends it now as if something had broken it off. */
    public void breakOff() {
        close(End.BROKEN);
    }

    // =========================
    // Playing
    // =========================

    private static boolean able(LivingEntity one) {
        return one.isAlive() && !one.isRemoved() && !Silence.isSilenced(one) && !Root.has(one, RootRestriction.ATTACK);
    }

    /** One tick of it. It is called by itself every tick; only a test calls it by hand. */
    public void tick() {
        if (closed || level == null) return;
        if (!able(performer) || performer.level() != level || still >= 0 && performer.position().distanceTo(from) > still) {
            close(End.BROKEN);
            return;
        }
        played++;
        try {
            while (!closed && done < stages.length && stages[done] <= played) onStage.accept(done++);
            if (closed || played < finale) return;
            onFinale.run();
        } catch (RuntimeException error) {
            close(End.BROKEN);
            throw error;
        }
        close(End.FINISHED);
    }

    private void close(End how) {
        if (closed || level == null) return;
        closed = true;
        PLAYING.remove(performer.getUUID(), this);
        var speed = performer.getAttribute(Attributes.MOVEMENT_SPEED);
        if (slow > 0 && speed != null) speed.removeModifier(SLOW);
        onEnd.accept(how);
    }

    // After every armour, ward and boon has changed the amount: what is really taken counts.
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPerformanceDamage(LivingDamageEvent event) {
        LivingEntity one = event.getEntity();
        if (one.level().isClientSide() || PLAYING.isEmpty()) return;
        Performance now = of(one);
        if (now != null && now.heavyBlow > 0 && event.getAmount() >= one.getMaxHealth() * now.heavyBlow) now.breakOff();
    }

    @SubscribeEvent
    public static void onPerformanceServerStops(ServerStoppingEvent event) {
        PLAYING.clear();
    }
}
