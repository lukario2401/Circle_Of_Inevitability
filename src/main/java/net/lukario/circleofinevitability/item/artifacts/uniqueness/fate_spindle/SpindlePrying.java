package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPrying;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.List;

/**
 * Fate Prying (part 2, on R): for a while a thread runs from every mob near to whatever it goes after, red when that is the
 * bearer, and only the bearer sees it. The action bar says how many hunt them, and those are outlined. As it begins it gathers a
 * thread of up to PRYING_GATHERS enemies in view.
 *
 *  - POWER makes it last longer (30 s for the Pathway), not see further. It goes on when the spindle is put into the bag, and ends when
 *    it leaves the bearer.
 *  - Whoever is hidden (Concealment) or cannot be read (Information) does not show, neither as hunter nor as prey.
 *  - Whom a mob hunts is EternalEdictPrying.preyOf, the Pathway's own eye: its target, or the one its brain means to attack.
 *  - While the Pathway's Pry Into Fate runs for the same player, that one draws the threads and speaks on the action bar; this one only
 *    outlines the hunters, and takes over when it ends.
 *
 *   SpindlePrying.cast(player, sl);          // true: always
 *   SpindlePrying.isPrying(player)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpindlePrying {

    /** Drawn once a second, and a little longer, so that the lines do not blink. */
    private static final int EVERY = 20, SHOWN = 24;
    /** At most so many lines, the nearest hunters first. */
    private static final int MOST_LINES = 40;
    /** Degrees round the crosshair that count as "in view" (the Pathway's own). */
    private static final double VIEW = 50;
    private static final String PRYING = "fate_spindle_prying";

    /** What one look showed. 'hunting': everyone who goes after somebody; 'hunters': those who go after the bearer; 'lines': drawn by this sight. */
    record Look(int hunting, int hunters, int lines) {}

    private SpindlePrying() {}

    // =========================
    // On R
    // =========================

    static boolean cast(ServerPlayer player, ServerLevel sl) {
        int ticks = Math.round(SpindleTuning.PRYING_SECONDS * 20 * FateSpindle.power(player));
        if (ticks <= 0) return false;
        Timers.start(player, PRYING, ticks);
        HudTimer.show(player, PRYING, "Fate Prying", ticks, FateSpindle.SEALED_RGB);
        FateSpindleFx.pryingBegins(player, SpindleTuning.PRYING_RANGE, ticks);
        int gathered = 0;
        for (LivingEntity enemy : Spells.enemiesInSight(player, sl, SpindleTuning.PRYING_RANGE, VIEW)) {
            if (gathered >= SpindleTuning.PRYING_GATHERS) break;
            if (!SpindleFoes.isFoe(player, enemy) || isUnseen(player, enemy)) continue;             // (no herd of cows takes up the five)
            SpindleThreads.gather(player, enemy, 1);
            gathered++;
        }
        look(player, sl);
        return true;
    }

    public static boolean isPrying(ServerPlayer player) {
        return Timers.active(player, PRYING);
    }

    /** Ticks it still lasts (0: it does not run). */
    static int left(ServerPlayer player) {
        return Timers.left(player, PRYING);
    }

    // =========================
    // Once a second
    // =========================

    static Look look(ServerPlayer player, ServerLevel sl) {
        boolean theirOwn = EternalEdictPrying.isPrying(player);             // the Pathway's sight draws it all already
        double range = SpindleTuning.PRYING_RANGE;
        List<Mob> near = sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(range),
                mob -> mob.isAlive() && mob.distanceToSqr(player) <= range * range && !isUnseen(player, mob));
        near.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)));
        int hunting = 0, hunters = 0, lines = 0;
        for (Mob mob : near) {
            LivingEntity prey = EternalEdictPrying.preyOf(mob);
            if (prey == null || !prey.isAlive() || prey.level() != sl || prey != player && isUnseen(player, prey)) continue;
            hunting++;
            if (prey == player) {
                hunters++;
                EntitySight.extend(player, mob, SHOWN);
            }
            if (theirOwn || lines >= MOST_LINES) continue;
            lines++;
            FateSpindleFx.pryingLine(player, mob, prey, SHOWN);
        }
        if (!theirOwn) say(player, hunting, hunters);
        return new Look(hunting, hunters, lines);
    }

    private static void say(ServerPlayer player, int hunting, int hunters) {
        String words = hunters > 0 ? hunters == 1 ? "1 hunts you." : hunters + " hunt you."
                : hunting == 0 ? "Nothing near is on the hunt." : hunting == 1 ? "1 is on the hunt, but not for you." : hunting + " are on the hunt, none for you.";
        player.sendOverlayMessage(Component.literal(words).withStyle(hunters > 0 ? ChatFormatting.RED : ChatFormatting.GRAY));
    }

    private static boolean isUnseen(ServerPlayer player, LivingEntity one) {
        return Concealment.isHidden(one) || Information.blocked(player, one);
    }

    @SubscribeEvent
    public static void onSpindlePryingTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % EVERY != 0 || !isPrying(player)
                || !(player.level() instanceof ServerLevel sl)) return;
        if (FateSpindle.power(player) <= 0) ended(player);
        else look(player, sl);
    }

    /** It left them: the threads go dark. */
    static void ended(ServerPlayer player) {
        if (!isPrying(player)) return;
        Timers.clear(player, PRYING);
        HudTimer.hide(player, PRYING);
    }
}
