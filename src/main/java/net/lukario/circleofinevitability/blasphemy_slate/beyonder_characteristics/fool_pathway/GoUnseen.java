package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Go Unseen: nobody pays attention to you (status/Unnoticed), and at Sequence 0 to a whole place (combat/Seclusion and combat/Dome). */
final class GoUnseen {

    static final int TICKS = 600, PLACE = 6000;
    static final double BESIDE = 4, HIDES = 16, WATCHING = 24, NEAR = 24;
    /** Looking down this far means the place, not you. */
    static final float DOWN = 50;
    static final String HIDDEN = "fool_hidden_place";

    private static final class Unseen {
        final long until;
        int blows;
        int struck = -1;

        Unseen(long until, int blows) {
            this.until = until;
            this.blows = blows;
        }
    }

    private static final Map<UUID, Unseen> ALL = new HashMap<>();

    static { Information.addBlocker(one -> one instanceof LivingEntity who && is(who)); }

    private GoUnseen() {}

    static void init() {}

    static boolean is(LivingEntity who) { return !ALL.isEmpty() && ALL.get(who.getUUID()) instanceof Unseen unseen && unseen.until > who.level().getGameTime(); }

    static String tag(LivingEntity you) { return FoolPathway.tag("unseen", you); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (FoolPathway.sequenceOf(player) == 0 && player.getXRot() >= DOWN) hides(player, sl, Spells.aimGround(player, sl, NEAR), HIDES, PLACE);
        else goes(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void goes(LivingEntity you, ServerLevel sl) {
        int ticks = FoolPathway.grownTime(you, 4, TICKS), sequence = FoolPathway.sequenceOf(you);
        ALL.put(you.getUUID(), new Unseen(sl.getGameTime() + ticks, sequence <= 3 ? 3 : 1));
        covers(you, ticks);
        MysteriesFx.goesUnseen(Eyes.all(sl), you, FoolPathway.foes(you, sl, you.position(), WATCHING), ticks, tag(you));
        if (sequence <= 2) friends(you, sl);
    }

    private static void covers(LivingEntity one, int ticks) {
        for (Mob mob : LoseTrack.chasing(one, 48)) LoseTrack.forget(mob, one);
        Unnoticed.hide(one, ticks);
    }

    private static void friends(LivingEntity you, ServerLevel sl) { for (LivingEntity one : Spells.alliesAround(you, sl, you.position(), BESIDE)) if (one != you) covers(one, 30); }

    static void tick(ServerPlayer you, ServerLevel sl) {
        if (ALL.isEmpty() || !(ALL.get(you.getUUID()) instanceof Unseen unseen)) return;
        if (unseen.until <= sl.getGameTime()) ends(you);
        else if (you.tickCount % 20 == 0 && FoolPathway.sequenceOf(you) <= 2) friends(you, sl);
    }

    /** You have hurt somebody: the first time, or the third one from Sequence 3 on, everybody sees you. What you do in one moment counts once. */
    static void struck(LivingEntity you) {
        if (ALL.isEmpty() || !(ALL.get(you.getUUID()) instanceof Unseen unseen) || unseen.struck == you.tickCount || !(you.level() instanceof ServerLevel sl)) return;
        unseen.struck = you.tickCount;
        if (--unseen.blows <= 0) {
            ends(you);
            return;
        }
        Later.run(sl, 1, () -> { if (ALL.get(you.getUUID()) == unseen && you.isAlive() && unseen.until > sl.getGameTime()) covers(you, (int) (unseen.until - sl.getGameTime())); });
    }

    static void ends(LivingEntity you) {
        if (ALL.remove(you.getUUID()) == null) return;
        Unnoticed.end(you);
        if (you.level() instanceof ServerLevel sl) MysteriesFx.seenAgain(Eyes.all(sl), you, tag(you));
    }

    /** From Sequence 1 on nobody hears what you say either, but for your friends. True: the others do not get it. */
    static boolean whispers(ServerPlayer you, Component message) {
        if (!is(you) || FoolPathway.sequenceOf(you) > 1) return false;
        Component said = Component.literal("<").append(you.getDisplayName()).append("> ").append(message).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
        for (ServerPlayer one : you.level().getServer().getPlayerList().getPlayers()) if (one == you || Spells.isFriend(you, one)) one.sendSystemMessage(said);
        return true;
    }

    /** Sequence 0: nobody sees, hears or finds this place, and whoever comes too near walks past it. */
    static void hides(LivingEntity you, ServerLevel sl, Vec3 at, double radius, int ticks) {
        Seclusion.at(at, radius).lasts(ticks).silent().unmapped().knownTo(one -> one == you || Spells.isFriend(you, one)).open(you, sl, HIDDEN);
        Dome.at(at, radius).lasts(ticks).keepsEnemiesOut().stopsProjectiles().onEnd(() -> Seclusion.close(you, HIDDEN)).raise(you, sl, HIDDEN);
        List<LivingEntity> watching = FoolPathway.foes(you, sl, at, radius + WATCHING);
        MysteriesFx.goesUnseen(Eyes.all(sl), you, watching, 20, tag(you) + "_place");
        if (you instanceof ServerPlayer player) {
            Eyes.only(player).ring(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.GLOOM, at.add(0, .3, 0), radius, 60, .02);
            player.sendOverlayMessage(Component.literal("Nobody will find the way here"));
        }
    }

    static void forget(LivingEntity who) { ALL.remove(who.getUUID()); }

    static void stops() { ALL.clear(); }
}
