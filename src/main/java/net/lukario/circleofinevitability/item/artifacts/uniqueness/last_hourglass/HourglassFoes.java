package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.minecraft.world.damagesource.DamageSource;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.combat.CertainDamage;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * Who is an enemy of the hourglass's holder, and whether they are in a fight: one definition for every part (part 1).
 *
 *   HourglassFoes.near(player, 16)       // enemies within 16 blocks, nearest first
 *   HourglassFoes.isFoe(player, e)       // a monster, whatever hunts them, a player not on their side; never a friend or servant
 *   HourglassFoes.inFight(player)        // a blow given to or taken from a foe in the last FIGHT_MEMORY_SECONDS
 *   HourglassFoes.fightTicks(player)     // how long this fight has lasted (0: none)
 *   HourglassFoes.sinceFight(player)     // ticks since the last such blow (Integer.MAX_VALUE: none remembered)
 *   HourglassFoes.isBoss(e)              // never a player
 *
 * A disease, wasting at 100 Rot and Dying are no blows (isSlowDeath).
 * A fight goes on over a death, a kill or a new target, and is over once FIGHT_MEMORY_SECONDS pass without a blow.
 * It is watched for everyone, hourglass or not, so unsealing it in the middle of a fight knows how long that lasted.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HourglassFoes {
    private HourglassFoes() {}

    /** A fight: its first blow and its last (game time). */
    private record Fight(long began, long last) {}

    private static final PlayerMap<Fight> FIGHTS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    /** An enemy of theirs: hostile or hunting them, or a player not on their side. Never a friend, a pet or a servant. */
    public static boolean isFoe(@Nullable Player player, @Nullable LivingEntity e) {
        return player != null && e != null && e != player && e.isAlive() && e.level() == player.level()
                && Spells.isFoe(player, e) && Spells.isEnemy(player, e) && !MobFriends.isFriendMob(e) && !servesFriend(player, e);
    }

    /** A servant (marionette, summon, construct, companion, pet) of theirs or of someone on their side. */
    private static boolean servesFriend(Player player, LivingEntity e) {
        return Organisations.masterOf(e) instanceof Player master && (master == player || Spells.isFriend(player, master));
    }

    /** Their enemies whose feet are within 'radius' blocks, nearest first. */
    public static List<LivingEntity> near(@Nullable Player player, double radius) {
        if (player == null || !(player.level() instanceof ServerLevel sl)) return List.of();
        List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, new AABB(player.position(), player.position()).inflate(radius),
                e -> e.distanceToSqr(player) <= radius * radius && isFoe(player, e));
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        return foes;
    }

    /** A boss: it never dies outright and resists the great effects. A player never counts as one. */
    public static boolean isBoss(@Nullable LivingEntity e) {
        return e != null && !(e instanceof Player) && Spells.isBoss(e);
    }

    // =========================
    // The fight
    // =========================

    public static boolean inFight(@Nullable Player player) {
        return sinceFight(player) <= HourglassTuning.FIGHT_MEMORY_SECONDS * 20;
    }

    /** Ticks since the last blow between them and a foe. */
    public static int sinceFight(@Nullable Player player) {
        Fight fight = player == null ? null : FIGHTS.get(player);
        return fight == null ? Integer.MAX_VALUE : (int) Math.clamp(player.level().getGameTime() - fight.last, 0, Integer.MAX_VALUE);
    }

    /** Ticks since this fight's first blow; 0 when they are in none. */
    public static int fightTicks(@Nullable Player player) {
        if (!inFight(player)) return 0;
        return (int) Math.clamp(player.level().getGameTime() - FIGHTS.get(player).began, 1, Integer.MAX_VALUE);
    }

    /** A blow fell between the player and a foe (the event below; a part whose power is one without damage may call it). */
    public static void fought(ServerPlayer player) {
        long now = player.level().getGameTime();
        boolean goesOn = inFight(player);
        FIGHTS.put(player, new Fight(goesOn ? FIGHTS.get(player).began : now, now));
    }

    /**
     * Harm that goes on by itself in someone's name, and no blow struck now: a disease at work, the last wasting of whoever is
     * at 100 Rot, Dying (Certain Death). It starts no fight and keeps none alive.
     */
    static boolean isSlowDeath(DamageSource source, LivingEntity victim) {
        return Cases.isOfADisease(source) || source.is(CertainDamage.TYPE)
                || Spells.isPiercing(victim) && Rot.atLeast(victim, Rot.Stage.ENDED);
    }

    /** Forgets the fight (tests, and whatever ends one outright). */
    public static void forget(ServerPlayer player) {
        FIGHTS.remove(player);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHourglassFoesBlow(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim
                || isSlowDeath(event.getSource(), victim)) return;
        if (victim instanceof ServerPlayer player && isFoe(player, attacker)) fought(player);
        if (attacker instanceof ServerPlayer player && isFoe(player, victim)) fought(player);
    }
}
