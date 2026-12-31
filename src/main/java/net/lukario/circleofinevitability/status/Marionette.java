package net.lukario.circleofinevitability.status;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Marionette: a mob whose strings a player holds (or a Beyonder mob: a mob's summons are its marionettes too). It stops hunting its master and fights for them instead.
 * Works from any class/ability:
 *
 *   Marionette.control(mob, player, 600);       // 30 seconds. false if it could not be taken
 *   Marionette.isMarionette(entity)
 *   Marionette.isMarionetteOf(entity, player)
 *   Marionette.of(player)                       // the marionettes that player holds right now
 *   Marionette.ticksLeft(entity)
 *   Marionette.release(mob)                     // lets go: it is its old self again
 *   Marionette.collapse(mob)                    // cuts the strings the way running out of time does
 *   Marionette.summon(mob, player, 600)         // a creature called up for the player: see "Summoned" below
 *   Marionette.spawnSummon(EntityTypes.WOLF, player, sl, feet, yaw, 600)   // spawns one and summons it in one go
 *
 * What a marionette does:
 *   - it attacks, in this order: what its master last hit, what last hit its master, the fight it is already in,
 *     what last hit the marionette itself, the nearest monster. It never picks a target of its own.
 *   - with nothing to fight it walks back to its master
 *   - it can never target or hurt its master or the master's other marionettes
 *   - spells that use Spells.isEnemy leave the caster's own marionettes alone
 *   - mobs that cannot fight (a cow, a villager) are walked up to the enemy and made to hit it
 * Guarding (Marionette.guard(mob, 4)): it stays within that many blocks of its master and only fights what threatens
 * them (whatever hit its master lately, a monster hunting its master, or whatever hit the marionette itself), never
 * what its master strikes or the nearest monster. Marionette.guard(mob, 0) sends it back to fighting freely.
 *
 * It ends when the time is up, when the puppet dies, or when its master dies, logs out or leaves the dimension.
 * When the time runs out the puppet drops dead (DIES_WHEN_TIME_RUNS_OUT); in the other cases it is just let go.
 *
 * Summoned: Marionette.summon(...) is for a creature an ability has just spawned (a Door of Summoning). It fights
 * the same way, but does not count toward MAX_PER_MASTER, shows no control bar, and whenever it ends (time up,
 * released, its master gone) it vanishes: it is removed from the world, with no drops. Spawn the mob, add it to
 * the level, then hand it over. Marionette.isSummoned(entity) says whether it is one.
 *
 * Looks: a wooden control bar turning above it with strings down to its body (models/model_fx/marionette_cross).
 * Saved with the mob, so a marionette is still one after a reload (the model is not shown again, though).
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Marionette {

    /** A marionette whose time runs out falls dead. false = it simply becomes itself again. */
    public static boolean DIES_WHEN_TIME_RUNS_OUT = true;
    /** How many marionettes one master can hold. Taking another lets go of the one with the least time left. */
    public static int MAX_PER_MASTER = 3;

    private static final String TAG = "circle_of_inevitability_marionette";
    private static final String MASTER = "Master";
    private static final String TICKS = "Ticks";
    private static final String STRIKE = "Strike";          // ticks until a mob that cannot fight may be made to hit again
    private static final String SUMMONED = "Summoned";      // true: called up by an ability; it vanishes when it ends
    private static final String TURNED = "Turned";          // ticks left that it goes after its own master (turnOn)
    private static final String GUARD = "Guard";            // blocks it keeps within of its master (guard); 0 = fights freely
    /** The control bar carries this tag, so cutting the strings removes it and nothing else stuck to the mob. */
    private static final String MODEL_TAG = "marionette";

    private static final int THINK = 10;                    // ticks between decisions
    private static final double SEEK_RANGE = 16.0;          // how far from itself it looks for something to fight
    private static final double FOLLOW_DISTANCE = 6.0;      // idle and further from its master than this: it walks back
    private static final float PUPPET_STRIKE_DAMAGE = 4f;   // for mobs that cannot fight on their own
    private static final int PUPPET_STRIKE_COOLDOWN = 20;

    // The model is 28 px (1.75 blocks) from the ends of the strings (its pivot) up to the bar.
    private static final float CROSS_HEIGHT = 28f / 16f;
    private static final ModelFx CONTROL_CROSS = ModelFx.of("marionette_cross")
            .glow().aura(0x50E8D8FF, 0.04f, 2).fade(4, 8).spin(1.5f).tag(MODEL_TAG)
            .key(0, ModelFx.pose().up(1.2f).alpha(0f))
            .key(8, ModelFx.pose().up(0f).alpha(1f), ModelFx.Ease.OUT_BACK);      // drops into place

    private static final ParticleFx STRING_SNAP = ParticleFx.of("fx/sliver")
            .color(0xFFE8E0F8).endColor(0x00786890)
            .size(0.14f).endSize(0.05f).sizeRandom(0.4f)
            .lifetime(14, 8).gravity(0.25f).friction(0.9f)
            .glow().randomRotation();

    private static final Map<UUID, Set<UUID>> HELD = new HashMap<>();   // master -> its marionettes
    private static final Set<String> BARE = new HashSet<>();            // control groups that show no strings (noStrings)
    /** Stays on the body of a summon that was killed (diedSummoned): its strings are off by the time most death handlers run. */
    private static final String DIED_SUMMONED = "circle_of_inevitability_died_summoned";
    private static final Set<String> WAITS = new HashSet<>(), OWN_ORDERS = new HashSet<>();     // control groups that wait for their master, and that somebody else thinks for
    private static boolean aiming;                                      // true while WE are setting a marionette's target

    private Marionette() {}

    // =========================
    // API
    // =========================

    /**
     * Hands the mob's strings to the master for 'ticks' ticks.
     * @return false if it cannot be taken: dead, in another dimension, or another player's marionette
     */
    public static boolean control(Mob mob, LivingEntity master, int ticks) {
        if (Decree.violate(master, Decree.Rule.MARIONETTES)) return false;     // strings are prohibited here
        return take(mob, master, ticks, false);
    }

    /**
     * A creature an ability has just called up fights for the master for 'ticks' ticks, then vanishes (no drops).
     * Does not count toward MAX_PER_MASTER and shows no control bar. False if it could not be taken (as control).
     */
    public static boolean summon(Mob mob, LivingEntity master, int ticks) {
        return take(mob, master, ticks, true);
    }

    /**
     * Spawns a creature of 'type' with its feet at 'feet', facing 'yaw', and summons it for 'master' for 'ticks'
     * (see summon). Returns it, or null if it could not be spawned there.
     *
     *   Mob hound = Marionette.spawnSummon(EntityTypes.WOLF, player, sl, Spells.groundAt(player, sl, spot), yaw, 600);
     */
    public static Mob spawnSummon(EntityType<? extends Mob> type, LivingEntity master, ServerLevel sl, Vec3 feet, float yaw, int ticks) {
        Mob mob = type.create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (mob == null) return null;
        mob.snapTo(feet.x, feet.y, feet.z, yaw, 0f);
        mob.setYHeadRot(yaw);
        if (!sl.addFreshEntity(mob)) return null;
        if (!summon(mob, master, ticks)) {
            mob.discard();
            return null;
        }
        return mob;
    }

    /** True for a creature handed over with summon(...). */
    public static boolean isSummoned(Entity entity) {
        CompoundTag tag = entity == null ? null : marionetteTag(entity);
        return tag != null && tag.getBooleanOr(SUMMONED, false);
    }

    /** True for a body that was a summon when it was killed. isSummoned answers false by then: a death takes the strings off. */
    public static boolean diedSummoned(Entity entity) {
        return entity != null && entity.getPersistentData().getBooleanOr(DIED_SUMMONED, false);
    }

    /** Independently capped control for a pathway's companions; ordinary marionette slots are untouched.
     * The group is saved on the controlled mob. Release has normal control semantics (no summon discard).
     */
    public static boolean controlInGroup(Mob mob, LivingEntity master, int ticks, String group, int cap) {
        if (group == null || group.isBlank() || cap < 1) return false;
        if (Decree.violate(master, Decree.Rule.MARIONETTES)) return false;
        UUID holder = masterId(mob);
        if (holder != null && (!holder.equals(master.getUUID()) || !group.equals(groupOf(mob)))) return false;
        return take(mob, master, ticks, false, group, cap);
    }

    /** Members of this control group (controlInGroup) show no control bar and no strings: something else holds them. Once, at setup. */
    public static void noStrings(String group) {
        BARE.add(group);
    }

    /** Members of this control group are not let go while their master is in another world, dead or logged out: they stand and wait. Once, at setup. */
    public static void waitsForMaster(String group) {
        WAITS.add(group);
    }

    /**
     * Members of this control group do not choose what to do: your ability tells them with send(...). Whatever they cast is on their master's side
     * (Spells.isEnemy and isFriend ask for the master). Once, at setup.
     */
    public static void ownOrders(String group) {
        OWN_ORDERS.add(group);
    }

    /** Whose side a mob of a group with ownOrders is on: its master, wherever they are online, or null. */
    public static LivingEntity sideOf(Mob mob) {
        if (OWN_ORDERS.isEmpty() || !(mob.level() instanceof ServerLevel sl)) return null;
        CompoundTag tag = marionetteTag(mob);
        if (tag == null || !OWN_ORDERS.contains(tag.getStringOr("ControlGroup", ""))) return null;
        UUID holder = masterId(mob);
        if (holder == null) return null;
        Player player = sl.getServer().getPlayerList().getPlayer(holder);
        return player != null ? player : sl.getEntity(holder) instanceof LivingEntity one ? one : null;
    }

    /**
     * For a group with ownOrders, every half second: it goes for this one, also when it cannot fight on its own (a cow is walked there
     * and made to hit). Null: it stops fighting. False when it cannot be made to (its master's side, out of the world).
     */
    public static boolean send(Mob mob, LivingEntity target) {
        CompoundTag tag = marionetteTag(mob);
        if (tag == null) return false;
        if (target != null && (target == mob || !target.isAlive() || target.isSpectator() || target.level() != mob.level() || Concealment.isHidden(target)
                || target.getUUID().equals(masterId(mob)) || masterId(target) != null && masterId(target).equals(masterId(mob)))) return false;
        aim(mob, target);
        if (target != null) goesFor(mob, target, tag);
        return true;
    }

    public static String groupOf(Entity entity) {
        CompoundTag data = entity == null ? null : marionetteTag(entity);
        return data == null ? "" : data.getStringOr("ControlGroup", "");
    }

    private static boolean take(Mob mob, LivingEntity master, int ticks, boolean summoned) {
        return take(mob, master, ticks, summoned, "", MAX_PER_MASTER);
    }

    private static boolean take(Mob mob, LivingEntity master, int ticks, boolean summoned, String group, int cap) {
        if (ticks <= 0 || !mob.isAlive() || !(mob.level() instanceof ServerLevel sl) || master.level() != sl) return false;
        UUID holder = masterId(mob);
        if (holder != null && !holder.equals(master.getUUID())) return false;

        if (holder == null && !summoned) {
            List<Mob> held = of(master);
            held.removeIf(e -> isSummoned(e) || !group.equals(groupOf(e)));              // the summoned do not count
            while (held.size() >= Math.max(1, cap)) {        // make room: the one closest to its end goes
                Mob oldest = held.get(0);
                for (Mob other : held) {
                    if (group.isEmpty() && ticksLeft(other) < ticksLeft(oldest)) oldest = other;
                }
                release(oldest);
                held.remove(oldest);
            }
        }

        CompoundTag tag = new CompoundTag();
        tag.store(MASTER, UUIDUtil.CODEC, master.getUUID());
        tag.putInt(TICKS, ticks);
        if (!group.isEmpty()) tag.putString("ControlGroup", group);
        if (summoned) tag.putBoolean(SUMMONED, true);
        mob.getPersistentData().put(TAG, tag);
        HELD.computeIfAbsent(master.getUUID(), id -> new LinkedHashSet<>()).add(mob.getUUID());

        aim(mob, null);                                     // it forgets whoever it was hunting (often its new master)
        ParticleShapes.clearModels(sl, mob, MODEL_TAG);     // taken again: one control bar, not two
        if (summoned) mob.setPersistenceRequired();         // it leaves when its time is up, not before
        else if (!BARE.contains(group)) hangStrings(sl, mob, ticks);
        return true;
    }

    public static boolean isMarionette(Entity entity) {
        return entity != null && entity.getPersistentData().contains(TAG);
    }

    public static boolean isMarionetteOf(Entity entity, Entity master) {
        UUID holder = masterId(entity);
        return holder != null && master != null && holder.equals(master.getUUID());
    }

    /** The UUID of the player holding this entity's strings, or null if it is not a marionette. */
    public static UUID masterId(Entity entity) {
        CompoundTag tag = entity == null ? null : marionetteTag(entity);
        return tag == null || !tag.read(MASTER, UUIDUtil.CODEC).isPresent() ? null : tag.read(MASTER, UUIDUtil.CODEC).orElseThrow();
    }

    public static int ticksLeft(Entity entity) {
        CompoundTag tag = entity == null ? null : marionetteTag(entity);
        return tag == null ? 0 : tag.getIntOr(TICKS, 0);
    }

    /** Extends only summoned bodies; does not change ownership or ordinary control. */
    public static void extendSummon(Entity entity, int ticks) {
        if (!isSummoned(entity) || ticks <= 0) return;
        CompoundTag tag = marionetteTag(entity);
        tag.putInt(TICKS, (int) Math.min(Integer.MAX_VALUE, (long) tag.getIntOr(TICKS, 0) + ticks));
    }

    /** Shortens only summoned bodies, never another player's ordinary controlled mob. */
    public static void ageSummon(Entity entity, int ticks) {
        if (!isSummoned(entity) || ticks <= 0) return;
        CompoundTag tag = marionetteTag(entity);
        tag.putInt(TICKS, Math.max(0, tag.getIntOr(TICKS, 0) - ticks));
        if (tag.getIntOr(TICKS, 0) <= 0 && entity instanceof Mob mob) collapse(mob);
    }

    /** The marionettes this player holds that are alive and loaded in the player's dimension. */
    public static List<Mob> of(LivingEntity master) {
        List<Mob> result = new ArrayList<>();
        Set<UUID> ids = HELD.get(master.getUUID());
        if (ids == null || !(master.level() instanceof ServerLevel sl)) return result;
        for (UUID id : ids) {
            if (sl.getEntity(id) instanceof Mob mob && mob.isAlive() && isMarionetteOf(mob, master)) result.add(mob);
        }
        return result;
    }

    /**
     * For 'ticks' the marionette turns on its own master: it goes after them and its blows land, then it is theirs
     * again (a servant in rebellion). The strings stay, so its time keeps running. False if it is not a marionette.
     */
    public static boolean turnOn(Mob mob, int ticks) {
        CompoundTag tag = marionetteTag(mob);
        if (tag == null || ticks <= 0) return false;
        tag.putInt(TURNED, Math.max(tag.getIntOr(TURNED, 0), ticks));
        return true;
    }

    /** True while it is turned on its master (turnOn). */
    public static boolean isTurned(Entity entity) {
        CompoundTag tag = entity == null ? null : marionetteTag(entity);
        return tag != null && tag.getIntOr(TURNED, 0) > 0;
    }

    /**
     * Guarding: it stays within 'radius' blocks of its master and fights only what threatens them (see the class
     * comment). 'radius' 0 or less: it fights freely again. False if it is not a marionette.
     */
    public static boolean guard(Mob mob, double radius) {
        CompoundTag tag = marionetteTag(mob);
        if (tag == null) return false;
        if (radius > 0) tag.putDouble(GUARD, radius);
        else tag.remove(GUARD);
        aim(mob, null);                                     // it chooses again under the new orders
        return true;
    }

    /** The radius it guards its master within (guard), or 0 if it fights freely or is no marionette. */
    public static double guardRadius(Entity entity) {
        CompoundTag tag = entity == null ? null : marionetteTag(entity);
        return tag == null ? 0 : tag.getDoubleOr(GUARD, 0);
    }

    /** True while it guards its master (guard). */
    public static boolean isGuarding(Entity entity) {
        return guardRadius(entity) > 0;
    }

    /** Lets go of it: it becomes its old self again. */
    public static void release(Mob mob) {
        end(mob, false);
    }

    /** Cuts the strings the way running out of time does (it drops dead if DIES_WHEN_TIME_RUNS_OUT). */
    public static void collapse(Mob mob) {
        end(mob, DIES_WHEN_TIME_RUNS_OUT);
    }

    // =========================
    // Internals
    // =========================

    private static CompoundTag marionetteTag(Entity entity) {
        CompoundTag data = entity.getPersistentData();
        return data.contains(TAG) ? data.getCompoundOrEmpty(TAG) : null;
    }

    /** The control bar above the mob, with its strings reaching down to the middle of the body. */
    private static void hangStrings(ServerLevel sl, Mob mob, int ticks) {
        float width = Mth.clamp(mob.getBbWidth() * 1.5f, 0.9f, 3.2f);
        double waist = mob.getBbHeight() * 0.55;
        float height = (float) ((mob.getBbHeight() - waist + 0.9) / CROSS_HEIGHT);   // the bar hangs 0.9 blocks above the head
        ModelFx cross = CONTROL_CROSS.scale(width, height, width).lifetime(ticks);
        ParticleShapes.modelOn(sl, cross, mob, new Vec3(0, waist, 0), mob.yBodyRot, 0f, 0f);
        sl.playSound(null, mob.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.9f, 1.6f);
    }

    /** It is about to be removed by whoever called it up: forgotten, without a look or a sound. */
    public static void forget(Mob mob) {
        UUID holder = masterId(mob);
        mob.getPersistentData().remove(TAG);
        Set<UUID> ids = holder == null ? null : HELD.get(holder);
        if (ids != null && ids.remove(mob.getUUID()) && ids.isEmpty()) HELD.remove(holder);
    }

    private static void end(Mob mob, boolean dies) {
        CompoundTag tag = marionetteTag(mob);
        if (tag == null) return;
        UUID holder = tag.read(MASTER, UUIDUtil.CODEC).isPresent() ? tag.read(MASTER, UUIDUtil.CODEC).orElseThrow() : null;
        boolean summoned = tag.getBooleanOr(SUMMONED, false);
        boolean bare = BARE.contains(tag.getStringOr("ControlGroup", ""));
        mob.getPersistentData().remove(TAG);
        if (holder != null) {
            Set<UUID> ids = HELD.get(holder);
            if (ids != null) {
                ids.remove(mob.getUUID());
                if (ids.isEmpty()) HELD.remove(holder);
            }
        }
        if (!(mob.level() instanceof ServerLevel sl)) return;
        ParticleShapes.clearModels(sl, mob, MODEL_TAG);
        if (!mob.isAlive()) return;
        if (summoned) {                                     // called up for a while: it goes back where it came from
            sl.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(0.5), mob.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
            sl.playSound(null, mob.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.6f, 1.4f);
            mob.discard();
            return;
        }

        aim(mob, null);
        if (!bare) {
            ParticleShapes.burst(sl, STRING_SNAP, mob.position().add(0, mob.getBbHeight() + 0.6, 0), 12, 0.03, 0.14);
            sl.playSound(null, mob.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8f, 0.6f);
        }
        if (dies) {
            LivingEntity master = holder == null ? null : sl.getEntity(holder) instanceof LivingEntity found ? found : null;
            // the master gets the kill (and the drops) if they are still around
            if (master != null) mob.hurt(sl.damageSources().indirectMagic(master, master), mob.getMaxHealth() * 100f);
            if (mob.isAlive()) mob.kill(sl);
        }
    }

    /** Points the mob at a target (or at nothing), also for mobs that keep their target in a brain. */
    private static void aim(Mob mob, LivingEntity target) {
        if (mob.getTarget() != target) {
            aiming = true;                  // tells onMarionetteTarget that this choice is ours, not the mob's
            try {
                mob.setTarget(target);
            } finally {
                aiming = false;
            }
        }
        if (target != null) {
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        } else if (mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    private static boolean canFight(Mob mob, LivingEntity master, LivingEntity target) {
        if (target == null || target == mob || target == master || !target.isAlive() || target.isSpectator()) return false;
        if (target.level() != mob.level() || isMarionetteOf(target, master) || Concealment.isHidden(target)) return false;
        if (target instanceof Player player && player.getAbilities().invulnerable) return false;   // creative
        if (Spells.isFriend(master, target)) return false;                                        // the master's side
        return mob.distanceToSqr(target) <= (SEEK_RANGE * 1.5) * (SEEK_RANGE * 1.5);
    }

    /** How far past its guard radius a guarding marionette may chase before it turns back. */
    private static final double GUARD_CHASE = 4.0;

    /** A guarding marionette: only what threatens its master, and only near them. */
    private static LivingEntity pickGuardTarget(Mob mob, LivingEntity master, ServerLevel sl, double radius) {
        double leash = radius + GUARD_CHASE;
        java.util.function.Predicate<LivingEntity> near = e -> e != null && e.distanceToSqr(master) <= leash * leash
                && canFight(mob, master, e);
        LivingEntity attacker = master.getLastHurtByMob();      // what hit its master lately (forgotten after 5 s)
        if (near.test(attacker)) return attacker;
        LivingEntity current = mob.getTarget();                 // the threat it is already dealing with
        if (near.test(current)) return current;
        LivingEntity ownAttacker = mob.getLastHurtByMob();      // whatever hit the guard itself
        if (near.test(ownAttacker)) return ownAttacker;
        LivingEntity nearest = null;                            // a monster hunting its master
        double best = Double.MAX_VALUE;
        for (Mob other : sl.getEntitiesOfClass(Mob.class, master.getBoundingBox().inflate(leash),
                candidate -> candidate.getTarget() == master)) {
            double distance = other.distanceToSqr(master);
            if (distance < best && near.test(other)) {
                best = distance;
                nearest = other;
            }
        }
        return nearest;
    }

    private static LivingEntity pickTarget(Mob mob, LivingEntity master, ServerLevel sl) {
        double guard = tagGuard(mob);
        if (guard > 0) return pickGuardTarget(mob, master, sl, guard);
        if (master instanceof Mob boss) {                       // a mob's summon fights what its master fights
            LivingEntity fought = boss.getTarget();
            if (canFight(mob, master, fought)) return fought;
        }
        LivingEntity struck = master.getLastHurtMob();          // what its master hit last
        if (canFight(mob, master, struck)) return struck;
        LivingEntity attacker = master.getLastHurtByMob();      // what hit its master last
        if (canFight(mob, master, attacker)) return attacker;
        LivingEntity current = mob.getTarget();                 // else it finishes the fight it is in
        if (canFight(mob, master, current)) return current;
        LivingEntity ownAttacker = mob.getLastHurtByMob();      // else whatever hit the marionette itself
        if (canFight(mob, master, ownAttacker)) return ownAttacker;

        LivingEntity nearest = null;                            // else the nearest monster
        double best = SEEK_RANGE * SEEK_RANGE;
        // else the nearest monster (for a mob's summon: the nearest of its master's enemies)
        for (LivingEntity other : sl.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(SEEK_RANGE),
                candidate -> master instanceof Mob boss ? MobSpells.isEnemy(boss, candidate) : candidate instanceof Enemy)) {
            double distance = mob.distanceToSqr(other);
            if (distance <= best && canFight(mob, master, other)) {
                best = distance;
                nearest = other;
            }
        }
        return nearest;
    }

    private static double tagGuard(Mob mob) {
        CompoundTag tag = marionetteTag(mob);
        return tag == null ? 0 : tag.getDoubleOr(GUARD, 0);
    }

    private static void think(Mob mob, LivingEntity master, ServerLevel sl, CompoundTag tag) {
        boolean turned = tag.getIntOr(TURNED, 0) > 0;
        double guard = turned ? 0 : tag.getDoubleOr(GUARD, 0);
        LivingEntity target = turned ? master : pickTarget(mob, master, sl);
        if (guard > 0 && target != null && mob.distanceToSqr(master) > (guard + GUARD_CHASE) * (guard + GUARD_CHASE))
            target = null;                                  // chased too far from its master: back to their side
        aim(mob, target);

        if (target == null) {
            double follow = guard > 0 ? guard : FOLLOW_DISTANCE;
            if (mob.distanceToSqr(master) > follow * follow) mob.getNavigation().moveTo(master, guard > 0 ? 1.3 : 1.2);
            return;
        }
        goesFor(mob, target, tag);
    }

    private static void goesFor(Mob mob, LivingEntity target, CompoundTag tag) {
        // Monsters and neutral mobs (wolves, golems...) know how to fight whatever they target.
        // Everything else has to be walked there and made to hit.
        if (mob instanceof Enemy || mob instanceof NeutralMob) return;
        double reach = (mob.getBbWidth() + target.getBbWidth()) * 0.5 + 1.3;
        if (mob.distanceToSqr(target) > reach * reach) {
            mob.getNavigation().moveTo(target, 1.3);
            return;
        }
        mob.getLookControl().setLookAt(target, 30f, 30f);
        if (tag.getIntOr(STRIKE, 0) > 0) return;
        tag.putInt(STRIKE, PUPPET_STRIKE_COOLDOWN);
        mob.swing(InteractionHand.MAIN_HAND);
        target.hurt(mob.damageSources().mobAttack(mob), PUPPET_STRIKE_DAMAGE);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onMarionetteLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
        CompoundTag tag = marionetteTag(mob);
        if (tag == null) return;
        if (!tag.read(MASTER, UUIDUtil.CODEC).isPresent()) {
            end(mob, false);
            return;
        }
        UUID holder = tag.read(MASTER, UUIDUtil.CODEC).orElseThrow();
        HELD.computeIfAbsent(holder, id -> new LinkedHashSet<>()).add(mob.getUUID());   // (again after a reload)

        int left = tag.getIntOr(TICKS, 0) - 1;
        if (left <= 0) {
            end(mob, DIES_WHEN_TIME_RUNS_OUT);
            return;
        }
        // null when the master is gone or in another dimension (a player, or a Beyonder mob that called it up)
        LivingEntity master = sl.getEntity(holder) instanceof LivingEntity found ? found : null;
        String group = tag.getStringOr("ControlGroup", "");
        if (master == null || !master.isAlive()) {
            if (WAITS.contains(group)) {
                if (mob.getTarget() != null && !OWN_ORDERS.contains(group)) aim(mob, null);
                return;
            }
            end(mob, false);
            return;
        }
        tag.putInt(TICKS, left);
        int strike = tag.getIntOr(STRIKE, 0);
        if (strike > 0) tag.putInt(STRIKE, strike - 1);
        int turned = tag.getIntOr(TURNED, 0);
        if (turned > 0) {
            tag.putInt(TURNED, turned - 1);
            if (turned == 1) aim(mob, null);                // its master's again
        }
        if (mob.tickCount % THINK == 0 && (turned > 0 || !OWN_ORDERS.contains(group))) think(mob, master, sl, tag);
    }

    // A marionette does not choose who it fights: only the targets we hand it (in aim) go through.
    // That also means it can never turn on its master or on a fellow marionette.
    @SubscribeEvent
    public static boolean onMarionetteTarget(LivingChangeTargetEvent event) {
        if (aiming || event.getNewTarget() == null) return false;
        return isMarionette(event.getEntity());
    }

    // ...and cannot hurt them by accident either (a stray arrow, a creeper marionette going off next to its master).
    @SubscribeEvent
    public static boolean onMarionetteHurtsFriend(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        UUID holder = masterId(event.getSource().getEntity());
        if (holder == null) return false;
        if (holder.equals(victim.getUUID()) && isTurned(event.getSource().getEntity())) return false;   // in rebellion
        if (holder.equals(victim.getUUID()) || holder.equals(masterId(victim))) return true;
        if (!(victim.level() instanceof ServerLevel sl)) return false;
        Entity master = sl.getServer().getPlayerList().getPlayer(holder);
        if (master == null) master = sl.getEntity(holder);
        return master instanceof LivingEntity living && Spells.isFriend(living, victim);
    }

    @SubscribeEvent
    public static void onMarionetteDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || !isMarionette(mob)) return;
        if (isSummoned(mob)) mob.getPersistentData().putBoolean(DIED_SUMMONED, true);
        end(mob, false);
    }
}
