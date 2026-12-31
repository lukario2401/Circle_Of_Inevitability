package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.advancing.Acting;
import net.lukario.circleofinevitability.advancing.Milestones;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What a Darkness Beyonder has done that takes a whole night, or twenty minutes, or an hour: for acting (data/.../acting/darkness.json) and for the rituals
 * (DarknessRituals). What happens in one moment says Acting.did where it happens.
 */
final class DarknessDeeds {

    /** Seconds: awake at night, in a village at night, without anybody who sees you. */
    static final int AWAKE = 200, WATCHES = 300, UNSEEN = 1200;
    static final int ALONE = 128, DARK_ENOUGH = 3, MANY = 30, CAMP = 96;
    private static final String SOLITUDE = "darkness_solitude";

    private static final class Tonight {
        int awake, watched, unseen;
        boolean busy, died, spoke;
        Vec3 from;
    }

    private static final Map<UUID, Tonight> ALL = new HashMap<>();

    /** One night of bad luck in one place. */
    private record Woe(ServerLevel sl, Vec3 at, long day, Set<UUID> who) {}
    private static final Map<UUID, List<Woe>> WOES = new HashMap<>();

    private DarknessDeeds() {}

    private static Tonight of(Player player) { return ALL.computeIfAbsent(player.getUUID(), id -> new Tonight()); }

    /** They have struck, dug or built something. */
    static void busy(Entity who) { if (who instanceof ServerPlayer player && DarknessPathway.isDarkness(player, 9)) of(player).busy = true; }

    /** A word in the chat, and the solitude is over. */
    static void speaks(ServerPlayer player) { of(player).spoke = true; }

    static void second(ServerPlayer player, ServerLevel sl) {
        Tonight now = of(player);
        boolean night = Night.hour(sl) > 0;
        if (night) {
            if (now.from == null) now.from = player.position();
            if (!player.isSleeping()) now.awake++;
            if (player.position().distanceTo(now.from) > 64) now.busy = true;
            if (sl.isVillage(player.blockPosition())) now.watched++;
        } else if (now.from != null) sunrise(player, now);
        unseen(player, sl, now);
        if (SoulCore.getSequence(player) == 3) alone(player, sl, now);
        now.spoke = false;
    }

    static void sunrise(ServerPlayer player, Tonight now) {
        if (now.awake >= AWAKE && now.busy) Acting.did(player, "sunrise_seen");
        if (now.watched >= WATCHES && !now.died) Acting.did(player, "village_watched");
        now.awake = now.watched = 0;
        now.busy = now.died = false;
        now.from = null;
    }

    /** For a test: a night as long as that lies behind them. */
    static void nightIsOver(ServerPlayer player, int awake, int watched, boolean busy) {
        Tonight now = of(player);
        now.awake = awake;
        now.watched = watched;
        now.busy = busy;
        sunrise(player, now);
    }

    private static void unseen(ServerPlayer player, ServerLevel sl, Tonight now) {
        boolean seen = false;
        if (HorrorAura.canBeSeen(player)) for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(48), one -> one != player && (one instanceof Player || one instanceof Enemy || one instanceof AbstractVillager)))
            if (!one.isSpectator() && HorrorAura.looksAt(one, player, 48)) {
                seen = true;
                break;
            }
        now.unseen = seen ? 0 : now.unseen + 1;
        if (now.unseen < UNSEEN) return;
        now.unseen = 0;
        Acting.did(player, "nobody_saw_you");
    }

    // ---------- alone in the dark ----------

    static boolean isAlone(ServerPlayer player, ServerLevel sl) {
        for (ServerPlayer one : sl.players()) if (one != player && !one.isSpectator() && one.distanceTo(player) <= ALONE) return false;
        return true;
    }

    /** Company and words begin it again; a lamp or a nap only does not count. */
    private static void alone(ServerPlayer player, ServerLevel sl, Tonight now) {
        CompoundTag kept = Kept.of(player);
        int had = kept.getIntOr(SOLITUDE, 0), whole = Config.darknessSolitudeMinutes * 60;
        if (had >= whole) return;
        if (now.spoke || !isAlone(player, sl)) {
            if (had > 60) player.sendOverlayMessage(Component.literal("You are not alone any more. The solitude begins again."));
            kept.putInt(SOLITUDE, 0);
            return;
        }
        if (player.isSleeping() || LightsOut.light(player) > DARK_ENOUGH) return;
        kept.putInt(SOLITUDE, had + 1);
        if (had + 1 == whole) player.sendSystemMessage(Component.literal("You have been alone in the dark for long enough. Nothing ties you to anybody."));
        else if ((had + 1) % 300 == 0) player.sendOverlayMessage(Component.literal("Alone in the dark: " + (had + 1) / 60 + " of " + whole / 60 + " minutes."));
    }

    static boolean wasAlone(ServerPlayer player) { return Kept.of(player).getIntOr(SOLITUDE, 0) >= Config.darknessSolitudeMinutes * 60; }

    static void solitude(ServerPlayer player, int seconds) { Kept.of(player).putInt(SOLITUDE, seconds); }

    // ---------- misfortune ----------

    /** Thirty of one village or camp in one night. */
    static void mishap(ServerPlayer by, LivingEntity victim) {
        if (!(victim.level() instanceof ServerLevel sl)) return;
        if (Beyonders.sequenceOf(victim) <= 9 && DarknessPathway.pathwayOf(victim) != null && !DarknessPathway.pathwayOf(victim).isEmpty()) Acting.did(by, "beyonder_mishap");
        if (Night.hour(sl) == 0 || !(victim instanceof AbstractIllager) && !sl.isVillage(victim.blockPosition())) return;
        long day = Night.time(sl) < 0 ? 0 : sl.getServer().overworld().getGameTime() / 24000;
        List<Woe> all = WOES.computeIfAbsent(by.getUUID(), id -> new ArrayList<>());
        all.removeIf(one -> one.day != day);
        Woe here = all.stream().filter(one -> one.sl == sl && one.at.distanceTo(victim.position()) <= CAMP).findFirst().orElse(null);
        if (here == null) all.add(here = new Woe(sl, victim.position(), day, new HashSet<>()));
        here.who.add(victim.getUUID());
        if (here.who.size() == MANY) wasTheirMisfortune(by);
    }

    static void dies(LivingEntity victim, DamageSource source) {
        if (victim.level() instanceof ServerLevel sl && (victim instanceof AbstractVillager || victim instanceof Player)) for (ServerPlayer player : sl.players()) if (ALL.containsKey(player.getUUID()) && player.distanceTo(victim) <= CAMP) of(player).died = true;
        if (!Misfortune.isMishapDamage(victim) || !Spells.isBoss(victim) && SequenceGap.sequenceOf(victim) > 2) return;
        UUID by = Misfortune.sourceId(victim);
        if (by != null && victim.level().getServer().getPlayerList().getPlayer(by) instanceof ServerPlayer player && DarknessPathway.isDarkness(player, 4)) wasTheirMisfortune(player);
    }

    private static void wasTheirMisfortune(ServerPlayer player) {
        if (!Milestones.has(player, DarknessRituals.MISFORTUNE)) player.sendSystemMessage(Component.literal("Their misfortune is you."));
        Milestones.done(player, DarknessRituals.MISFORTUNE);
    }

    static void forget(UUID who) {
        ALL.remove(who);
        WOES.remove(who);
    }

    static void stops() {
        ALL.clear();
        WOES.clear();
    }
}
