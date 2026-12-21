package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * A mob comes to a player's side for a while and then goes back to being itself: a favour repaid, a hired hand for one
 * fight, a passer-by who answers a cry for help. Unlike MobFriends (for good) or Marionette (strings, and it dies when
 * they are cut), nothing is taken from the mob and it walks off unharmed when the time is up.
 *
 *   HelpingHand.send(mob, player, attacker, 400, 300);   // 20 s at their side, then 15 s in which it leaves them alone
 *   HelpingHand.isHelping(mob) / isHelping(mob, player) / ownerOf(mob) / ticksLeft(mob)
 *   HelpingHand.of(player)                                // the mobs helping them now (loaded, in their world)
 *   HelpingHand.end(mob)                                  // it stops now (the calm afterwards still applies)
 *
 * While it helps it is the player's MobFriends friend in Guard order (it never targets or hurts them or their side,
 * fights what attacks them, follows them), with Speed I so it reaches them, and it is pointed at 'foe' first. When that
 * one is gone it takes the next: whatever last hit the player, else the nearest mob hunting them within 16 blocks.
 * A mob that already was the player's friend is helped along the same way, and stays their friend afterwards. When the
 * player has MobFriends.MAX_FRIENDS already, it does not befriend: it is only taunted onto the foe (status/Taunt).
 * Another player's friend, a marionette, a dead mob or one in another world cannot be sent (false).
 *
 * It ends when the time is up, its player leaves its world, logs out or dies, or end(...) is called. Then, unless it
 * was already their friend, it is no one's friend again, and for 'calmTicks' it cannot pick that player as a target
 * (status/Forgotten), so a hostile helper does not turn on them the moment it is done. Saved on the mob (persistent
 * data), so a helper is still one after a reload.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class HelpingHand {

    private HelpingHand() {}

    static final String TAG = "circle_of_inevitability_helping_hand";
    private static final String OWNER = "Owner", UNTIL = "Until", CALM = "Calm", BEFRIENDED = "Befriended", TAUNTED = "Taunted";
    /** How far from its player it looks for the next one to fight. */
    public static double SEEK_RADIUS = 16;
    private static final int THINK = 10;

    // =========================
    // API
    // =========================

    /** 'mob' helps 'player' for 'ticks', fighting 'foe' first (may be null), then leaves them alone for 'calmTicks'. */
    public static boolean send(Mob mob, ServerPlayer player, @Nullable LivingEntity foe, int ticks, int calmTicks) {
        if (mob == null || player == null || ticks <= 0 || !mob.isAlive() || mob.level() != player.level()) return false;
        if (!(mob.level() instanceof ServerLevel sl)) return false;
        if (net.lukario.circleofinevitability.status.Marionette.isMarionette(mob)) return false;
        boolean alreadyFriend = MobFriends.isFriendOf(mob, player);
        if (MobFriends.isFriendMob(mob) && !alreadyFriend) return false;              // someone else's
        if (foe != null && (foe == player || foe == mob || !foe.isAlive())) foe = null;

        boolean befriended = false, taunted = false;
        if (!alreadyFriend) befriended = MobFriends.befriend(mob, player);
        if (alreadyFriend || befriended) {
            MobFriends.setOrder(mob, MobFriends.Order.GUARD);
            if (foe != null) MobFriends.attack(mob, foe);
        } else {
            if (foe == null || !Taunt.apply(mob, foe, ticks)) return false;          // nothing to point it at
            taunted = true;
        }
        if (mob.getTarget() == player) mob.setTarget(null);

        CompoundTag tag = new CompoundTag();
        tag.store(OWNER, UUIDUtil.CODEC, player.getUUID());
        tag.putLong(UNTIL, sl.getGameTime() + ticks);
        tag.putInt(CALM, Math.max(0, calmTicks));
        tag.putBoolean(BEFRIENDED, befriended);
        tag.putBoolean(TAUNTED, taunted);
        mob.getPersistentData().put(TAG, tag);
        mob.addEffect(new MobEffectInstance(MobEffects.SPEED, ticks, 0, false, false));
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + mob.getBbHeight() + .3, mob.getZ(), 5, .3, .2, .3, 0);
        return true;
    }

    /** True while it helps someone. */
    public static boolean isHelping(Entity entity) {
        return entity instanceof Mob && entity.getPersistentData().contains(TAG);
    }

    /** True while it helps this player. */
    public static boolean isHelping(Entity entity, Entity player) {
        UUID owner = ownerOf(entity);
        return owner != null && player != null && owner.equals(player.getUUID());
    }

    /** The player it helps, or null. */
    public static @Nullable UUID ownerOf(Entity entity) {
        CompoundTag tag = tag(entity);
        return tag == null ? null : tag.read(OWNER, UUIDUtil.CODEC).orElse(null);
    }

    /** Ticks of help left (0 when it helps no one). */
    public static int ticksLeft(Entity entity) {
        CompoundTag tag = tag(entity);
        if (tag == null) return 0;
        return (int) Math.max(0, tag.getLongOr(UNTIL, 0L) - entity.level().getGameTime());
    }

    /** The mobs within 64 blocks of 'player' helping them now. */
    public static List<Mob> of(Player player) {
        return player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64), mob -> isHelping(mob, player));
    }

    /** It stops helping now: no one's friend again (unless it was theirs before), and the calm afterwards. */
    public static void end(Mob mob) {
        CompoundTag tag = tag(mob);
        if (tag == null) return;
        mob.getPersistentData().remove(TAG);
        UUID owner = tag.read(OWNER, UUIDUtil.CODEC).orElse(null);
        if (tag.getBooleanOr(BEFRIENDED, false) && owner != null && owner.equals(MobFriends.ownerId(mob))) MobFriends.unfriend(mob);
        if (tag.getBooleanOr(TAUNTED, false)) Taunt.remove(mob);
        Player player = owner == null ? null : mob.level().getPlayerByUUID(owner);
        int calm = tag.getIntOr(CALM, 0);
        if (player != null && calm > 0) Forgotten.apply(mob, player, calm);
        mob.removeEffect(MobEffects.SPEED);
        if (mob.level() instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY() + mob.getBbHeight() / 2, mob.getZ(), 6, .3, .3, .3, .01);
    }

    // =========================
    // Internals
    // =========================

    private static @Nullable CompoundTag tag(Entity entity) {
        if (entity == null) return null;
        CompoundTag data = entity.getPersistentData();
        return data.contains(TAG) ? data.getCompoundOrEmpty(TAG) : null;
    }

    /** The next one to fight for 'player': whatever last hit them, else the nearest mob hunting them. */
    static @Nullable LivingEntity nextFoe(Mob helper, Player player, ServerLevel sl) {
        LivingEntity last = player.getLastHurtByMob();
        if (last != null && last.isAlive() && last != helper && !isHelping(last, player)
                && last.distanceToSqr(player) <= SEEK_RADIUS * SEEK_RADIUS) return last;
        List<Mob> hunters = new ArrayList<>(Forgotten.huntersOf(sl, player, SEEK_RADIUS));
        hunters.removeIf(m -> m == helper || isHelping(m, player));
        return hunters.stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(player))).orElse(null);
    }

    @SubscribeEvent
    public static void onHelpingHandTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
        if ((mob.tickCount + mob.getId()) % THINK != 0) return;
        CompoundTag tag = tag(mob);
        if (tag == null) return;
        UUID owner = tag.read(OWNER, UUIDUtil.CODEC).orElse(null);
        Player player = owner == null ? null : sl.getPlayerByUUID(owner);
        if (player == null || !player.isAlive() || sl.getGameTime() >= tag.getLongOr(UNTIL, 0L)) {
            end(mob);
            return;
        }
        if (mob.getTarget() == player) mob.setTarget(null);
        boolean friend = MobFriends.isFriendOf(mob, player);
        LivingEntity current = friend ? MobFriends.focus(mob) : Taunt.targetOf(mob);
        if (current != null && current.isAlive()) return;
        LivingEntity next = nextFoe(mob, player, sl);
        if (next == null) return;
        if (friend) MobFriends.attack(mob, next);
        else if (Taunt.apply(mob, next, (int) Math.max(20, tag.getLongOr(UNTIL, 0L) - sl.getGameTime()))) tag.putBoolean(TAUNTED, true);
    }
}
