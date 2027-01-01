package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Getting up from the dead (Sequence 2): your worms wait in the fog of history, and five seconds after your death you stand up near your body. Four times
 * (Config.foolReturnsFromTheDead), two more as a god, and one comes back every Minecraft day. For creatures: FoolMobs.
 */
final class Returns {

    static final int AWAY = 100, DAY = 24000, GOD = 2, TRIES = 10;
    static final double NEAR = 32;
    private static final String USED = "fool_returns_used", SINCE = "fool_returns_since", ROOT = "fool_dead";
    private static final Set<UUID> DEAD = new HashSet<>();

    private Returns() {}

    static void init() {
        Digestion.addListener((player, sequence) -> { if (sequence == 1 && FoolPathway.isFool(player, 2)) Kept.of(player).putInt(USED, 0); });          // the day you advance
    }

    /** How often in all. None when the server has switched it off. */
    static int all(Player you) { return !FoolPathway.isFool(you, 2) || Config.foolReturnsFromTheDead <= 0 ? 0 : Config.foolReturnsFromTheDead + (FoolPathway.sequenceOf(you) == 0 ? GOD : 0); }

    private static long now(Player you) { return you.level().getServer().overworld().getGameTime(); }

    /** How often you still can. One comes back for every day that has gone by since. */
    static int left(Player you) {
        var kept = Kept.of(you);
        int used = kept.getIntOr(USED, 0);
        if (used > 0) {
            int back = (int) Math.min(used, Math.max(0, (now(you) - kept.getLongOr(SINCE, 0)) / DAY));
            if (back > 0) {
                used -= back;
                kept.putInt(USED, used);
                kept.putLong(SINCE, kept.getLongOr(SINCE, 0) + (long) back * DAY);
            }
        }
        return Math.max(0, all(you) - used);
    }

    static boolean isDead(LivingEntity who) { return DEAD.contains(who.getUUID()); }

    /** You have died. True: not for good. */
    static boolean saves(ServerPlayer you, DamageSource source) {
        if (!(you.level() instanceof ServerLevel sl) || isDead(you) || left(you) <= 0 || !DeathSaves.allowed(you, source, false)) return false;
        var kept = Kept.of(you);
        int used = kept.getIntOr(USED, 0);
        if (used == 0) kept.putLong(SINCE, now(you));
        kept.putInt(USED, used + 1);
        Vec3 body = you.position();
        DEAD.add(you.getUUID());
        FormsFx.dies(Eyes.all(sl), you);
        you.setHealth(Math.max(1, you.getMaxHealth() / 2));
        you.clearFire();
        Spells.cleanse(you);
        for (var bad : Spells.harmfulEffects(you)) you.removeEffect(bad.getEffect());
        DeathSaves.grace(you, AWAY + 20);
        Seclusion.at(body, 3).of(List.of(you)).follows(you).lasts(AWAY).silent().open(you, sl, ROOT);
        Root.applyOwned(you, ROOT, AWAY, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES));
        for (Mob mob : LoseTrack.chasing(you, 64)) LoseTrack.forget(mob, you);
        Spells.tell(you, Component.literal("You are dead. Your worms are waiting in the fog."));
        Later.run(sl, AWAY, () -> standsUp(you, sl, body));
        shows(you);
        return true;
    }

    private static void standsUp(ServerPlayer you, ServerLevel sl, Vec3 body) {
        if (!DEAD.remove(you.getUUID()) || !you.isAlive() || you.level() != sl) return;
        Seclusion.close(you, ROOT);
        Root.removeOwned(you, ROOT);
        Vec3 best = null;
        double farthest = -1;
        for (int i = 0; i < TRIES; i++) {                                                            // as far from whoever did it as it can be
            double way = you.getRandom().nextDouble() * Math.PI * 2, far = NEAR * (.25 + .7 * you.getRandom().nextDouble());
            Vec3 at = Teleport.standNear(you, sl, body.add(Math.cos(way) * far, 0, Math.sin(way) * far), 3);
            if (at == null || at.distanceTo(body) > NEAR) continue;
            LivingEntity foe = Spells.nearest(FoolPathway.foes(you, sl, at, NEAR), at);
            double free = foe == null ? NEAR : foe.position().distanceTo(at);
            if (free > farthest) {
                farthest = free;
                best = at;
            }
        }
        if (best != null) Teleport.of(you).ignoringTeleportRoots().fallGuard(40).go(sl, best);
        you.setHealth(FoolPermissions.MIRACLES.over(you) != null ? 1 : Math.max(1, you.getMaxHealth() / 2));
        FormsFx.returns(Eyes.all(sl), you.position(), you.getYRot(), 1);
        you.sendOverlayMessage(Component.literal(left(you) == 0 ? "You get up. Not another time today." : "You get up. " + left(you) + " more."));
    }

    static void shows(ServerPlayer you) {
        if (all(you) > 0) FoolHud.lives(you, left(you), all(you));
        else FoolHud.hideLives(you);
    }

    static void forget(UUID who) { DEAD.remove(who); }

    static void stops() { DEAD.clear(); }
}
