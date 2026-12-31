package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Phase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * Getting up from the dead (Sequence 2): your worms wait in the fog of history, and 5 seconds later you stand up near your body. Four times, six at
 * Sequence 0, and one comes back with every Minecraft day. Creatures of the Pathway do the same, near their body: the fifth time they stay down.
 */
final class GettingUp {

    static final int GONE = 100, DAY = 24000, LIVES = 4, LIVES_ZERO = 6, GRACE = 20;
    static final double FAR = 32, FAR_CREATURE = 12;
    private static final String USED = "fool_lives_used", SINCE = "fool_lives_since", NAME = "fool_gets_up";

    private GettingUp() {}

    static void init() {
        Digestion.addListener((player, sequence) -> {
            if (sequence > 2 || !FoolPathway.isFool(player, 2)) return;
            Kept.of(player).remove(USED);                                                                // all of them are back on the day you advance
            shows(player);
        });
    }

    private static CompoundTag kept(LivingEntity who) { return who instanceof Player player ? Kept.of(player) : who.getPersistentData(); }

    static int all(LivingEntity who) {
        int sequence = FoolPathway.sequenceOf(who), all = !FoolPathway.isFool(who, 2) ? 0 : sequence == 0 ? LIVES_ZERO : LIVES;
        return who instanceof Player ? Math.min(all, Config.foolMostReturns) : all;
    }

    static int left(LivingEntity who) { return Math.max(0, all(who) - kept(who).getIntOr(USED, 0)); }

    static boolean saves(LivingEntity who, DamageSource source) {
        if (left(who) <= 0 || !(who.level() instanceof ServerLevel sl) || who instanceof Mob mob && (Puppets.is(mob) || CallItUp.is(mob) || Marionette.isMarionette(mob)) || !DeathSaves.allowed(who, source, true) || !DeathSaves.spend(who)) return false;
        CompoundTag kept = kept(who);
        int used = kept.getIntOr(USED, 0) + 1;
        if (used == 1) kept.putLong(SINCE, sl.getServer().overworld().getGameTime());
        kept.putInt(USED, used);
        goes(who, sl);
        return true;
    }

    private static void goes(LivingEntity who, ServerLevel sl) {
        FormsFx.dies(Eyes.all(sl), who);
        who.setHealth(1);
        who.clearFire();
        who.fallDistance = 0;
        DeathSaves.grace(who, GONE + GRACE);
        Root.applyOwned(who, NAME, GONE, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES));
        HiddenBody.hide(who, GONE);
        Phase.enter(who, GONE, NAME);
        for (Mob mob : LoseTrack.chasing(who, 64)) LoseTrack.forget(mob, who);
        Vec3 body = who.position();
        if (body.y < sl.getMinY()) body = new Vec3(body.x, sl.getSeaLevel(), body.z);
        Vec3 found = null;
        double far = who instanceof Player ? FAR : FAR_CREATURE;
        for (int i = 0; i < 24 && found == null; i++) found = SafeSpots.randomStandSpot(sl, body, i < 12 ? 4 : 0, far, who.getRandom());
        Vec3 there = found == null ? body : found;
        boolean moves = found != null || body != who.position();
        float yaw = who.getYRot();
        if (who instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("You are dead. Somewhere in the gray fog your worms wake up"));
        Later.run(sl, GONE - FormsFx.RETURNED, () -> { if (who.isAlive() && who.level() == sl) FormsFx.returns(Eyes.all(sl), there, yaw, 1); });
        Later.run(sl, GONE, () -> {
            if (!who.isAlive() || who.isRemoved()) return;
            Root.removeOwned(who, NAME);
            Phase.leave(who);
            HiddenBody.show(who);
            if (moves && who.level() == sl) Teleport.of(who).ignoringTeleportRoots().fallGuard(40).go(sl, there);
            who.setHealth(who.getMaxHealth() / 2);
            if (!(who instanceof ServerPlayer player)) return;
            int left = left(player);
            FormsFx.lives(player, left, 100, FoolPathway.tag("lives", player));
            shows(player);
            player.sendSystemMessage(Component.literal(left == 0 ? "You get up from the dead. The next time you stay down, until a day has passed." : "You get up from the dead. " + left + (left == 1 ? " time" : " times") + " more, and one comes back with every day."));
        });
    }

    static boolean isGone(LivingEntity who) { return NAME.equals(Phase.source(who)); }

    static void shows(ServerPlayer you) {
        if (all(you) > 0) FoolHud.lives(you, left(you), all(you));
        else FoolHud.hideLives(you);
    }

    /** One comes back with every Minecraft day. */
    static void second(ServerPlayer you) {
        CompoundTag kept = Kept.of(you);
        int used = kept.getIntOr(USED, 0);
        if (used > 0) {
            long now = you.level().getServer().overworld().getGameTime(), since = kept.getLongOr(SINCE, now);
            if (now < since) kept.putLong(SINCE, now);
            else if (now - since >= DAY) {
                kept.putInt(USED, used - 1);
                kept.putLong(SINCE, since + DAY);
            }
        }
        if (you.tickCount % 100 == 0) shows(you);
    }
}
