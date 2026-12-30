package net.lukario.circleofinevitability.particles.fx;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * A model somebody wears that knows whether they stand or walk: a wolf that breathes while its wearer stands and gallops when they run, a giant that strides, four
 * limbs on a back that strike now and then and breathe in between.
 * <pre>
 * Gait.of(ticks -&gt; SHELF.living("form_4", ticks, 12))                  // while they stand, for so many ticks
 *         .moves(ticks -&gt; SHELF.turning("form_4_runs", ticks, 1.5f))   // while they move
 *         .step(5, wolf -&gt; paws(wolf))                                  // every 5 ticks of moving
 *         .wear(eyes, who, 800, tag);
 *
 * Gait.once(eyes, who, tag, SHELF.run("form_1_swings", 14), 14);        // this instead for 14 ticks, then on as before
 * Gait.end(eyes, who, tag);
 * </pre>
 * It only swaps models (worn like {@link Eyes#worn}, true to size); how fast or how large the wearer is, is somebody else's business (status/GiantForm).
 * With 'above' and 'size' it sits where you want it. It ends by itself after its time, or with its wearer.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Gait {

    /** It looks this often whether they move, and believes it after two looks that say the same. */
    private static final int LOOK = 2;
    /** Blocks a tick; a slow walk is .06. */
    private static final double MOVING = .035;
    /** The old model stays this long under the new one, so that nobody sees the body between them. */
    private static final int OVERLAP = 2;

    private enum Way { STANDS, MOVES, ONCE }

    private record Key(UUID who, String tag) {}

    private static final class Worn {
        final Gait gait;
        final Eyes eyes;
        final long until;
        Way shown;
        int number;                 // each model it sends has a tag of its own
        long onceUntil;
        Vec3 last;
        int looks;                  // so many looks said something else than what is shown

        Worn(Gait gait, Eyes eyes, long until, Vec3 last) {
            this.gait = gait;
            this.eyes = eyes;
            this.until = until;
            this.last = last;
        }
    }

    private static final Map<Key, Worn> WORN = new HashMap<>();

    private final IntFunction<ModelFx> stands;
    private IntFunction<ModelFx> moves;
    private Consumer<LivingEntity> onStep;
    private int stepEvery = 10;
    private double above;
    private int fadeIn;

    private Gait(IntFunction<ModelFx> stands) {
        this.stands = stands;
    }

    /** What is seen while they stand (and always, without .moves), made for as many ticks as it is asked for. */
    public static Gait of(IntFunction<ModelFx> stands) {
        return new Gait(stands);
    }

    /** What is seen while they move. */
    public Gait moves(IntFunction<ModelFx> moves) { this.moves = moves; return this; }
    /** Something to do every so many ticks while they move: the sound of a step, a print on the ground. */
    public Gait step(int every, Consumer<LivingEntity> action) { this.stepEvery = Math.max(LOOK, every); this.onStep = action; return this; }
    /** So many blocks over their feet. */
    public Gait above(double blocks) { this.above = blocks; return this; }
    /** The first model fades in this slowly. */
    public Gait fadeIn(int ticks) { this.fadeIn = ticks; return this; }

    /** They wear it from now on for 'ticks'. Another one with the same tag on the same body ends first. */
    public void wear(Eyes eyes, LivingEntity who, int ticks, String tag) {
        end(eyes, who, tag);
        Key key = new Key(who.getUUID(), tag);
        long now = eyes.level().getGameTime();
        Worn worn = new Worn(this, eyes, now + ticks, who.position());
        WORN.put(key, worn);
        show(worn, who, tag, Way.STANDS, stands.apply(ticks).fadeIn(fadeIn));
        Later.repeat(eyes.level(), LOOK, ticks, tick -> {
            if (WORN.get(key) != worn) return false;                                                            // ended, or another one took its place
            if (!who.isAlive() || who.isRemoved() || who.level() != eyes.level()) return false;
            look(worn, who, tag, tick);
            return true;
        }, () -> {
            if (WORN.get(key) == worn) end(eyes, who, tag);
        });
    }

    private void look(Worn worn, LivingEntity who, String tag, int tick) {
        long now = worn.eyes.level().getGameTime();
        double far = who.position().subtract(worn.last).horizontalDistance();
        worn.last = who.position();
        boolean moving = moves != null && far > MOVING * LOOK && far < 8;                                       // a blink is no step
        if (moving && onStep != null && tick % stepEvery < LOOK) onStep.accept(who);
        if (now < worn.onceUntil) return;
        Way wanted = moving ? Way.MOVES : Way.STANDS;
        if (worn.shown == wanted) {
            worn.looks = 0;
            return;
        }
        if (worn.shown != Way.ONCE && ++worn.looks < 2) return;
        worn.looks = 0;
        int left = (int) Math.max(1, worn.until - now);
        show(worn, who, tag, wanted, (moving ? moves : stands).apply(left).fadeIn(0));
    }

    private static void show(Worn worn, LivingEntity who, String tag, Way way, ModelFx fx) {
        String old = worn.number == 0 ? null : name(tag, worn.number);
        worn.number++;
        worn.shown = way;
        worn.eyes.worn(fx.tag(name(tag, worn.number)), who, worn.gait.above);
        if (old != null) worn.eyes.later(OVERLAP, () -> worn.eyes.clear(who, old));
    }

    private static String name(String tag, int number) {
        return tag + "#" + number;
    }

    /** For 'ticks' this instead: a blow, a howl. Its frames and lifetime are yours. Nothing happens if they wear nothing of this tag. */
    public static void once(LivingEntity who, String tag, ModelFx fx, int ticks) {
        Worn worn = WORN.get(new Key(who.getUUID(), tag));
        if (worn == null) return;
        worn.onceUntil = worn.eyes.level().getGameTime() + ticks;
        show(worn, who, tag, Way.ONCE, fx.lifetime(ticks + 2 * LOOK + OVERLAP).fade(0, 0));
    }

    public static boolean wears(LivingEntity who, String tag) {
        return WORN.containsKey(new Key(who.getUUID(), tag));
    }

    /** It comes off now. */
    public static void end(Eyes eyes, LivingEntity who, String tag) {
        Worn worn = WORN.remove(new Key(who.getUUID(), tag));
        if (worn == null) return;
        eyes.clear(who, name(tag, worn.number));
        if (worn.number > 1) eyes.clear(who, name(tag, worn.number - 1));
    }

    @SubscribeEvent
    public static void onGaitServerStopped(ServerStoppedEvent event) {
        WORN.clear();
    }
}
