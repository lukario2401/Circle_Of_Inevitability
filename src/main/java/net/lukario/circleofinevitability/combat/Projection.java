package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CProjectionPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Projection: a faint, see-through copy of a mob kind that fights for its master for a while and then fades back into
 * the fog. For "a phantom of a slain foe", "an echo from the past", "a shade called up". It is a Marionette summon
 * underneath (fights the master's foes, never turns on them, not counted toward the marionette cap, gone with no body
 * when its time is up), plus:
 *   - every player near it draws it see-through (client/ClientProjection)
 *   - it is silent, never burns, never picks things up, and drops nothing and no experience if it is killed
 *   - gray wisps come off it while it lasts, a puff of fog when it comes and when it fades
 *   - KillMemory never writes one down, so a projection killed is not "a kill" to project again
 *
 *   Mob shade = Projection.summon(sl, player, EntityTypes.ZOMBIE, feet, yaw, 400);          // a plain one, 20 s
 *   Mob shade = Projection.summon(sl, player, kill, feet, yaw, 400);                        // from a KillMemory.Kill: its kind, a baby or not, what it held
 *   Projection.is(entity)          // a projection (anyone's)
 *   Projection.of(master)          // the master's projections in their level, nearest first
 *   Projection.ticksLeft(entity)   // how long it has left (0 if it is none)
 *   Projection.fade(mob)           // ends it now, with its fade
 *
 * Null from summon: the kind is no mob, the spot is taken, or the master cannot have summons here (Decree...).
 *
 * Its tests: combat/FleeingAndKillMemoryGameTests. The guide: docs/SPELL_KIT.md ("Projection").
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Projection {

    /** How far around the master of(...) looks. */
    public static final double FIND_RANGE = 64;
    /** Ticks between wisps of fog coming off it. */
    public static final int WISP_EVERY = 8;
    /** Ticks between reminders to players' games that it is drawn see-through (the client forgets after 30). */
    public static final int REMIND_EVERY = 20;
    /** The fade starts this many ticks before it is gone. */
    public static final int FADE_TICKS = 10;

    /** Gray fog it comes out of and goes back into. */
    public static final ParticleFx MIST = ParticleFx.of("fx/smoke")
            .color(0xA0BFC4CC).endColor(0x00808690)
            .size(0.4f).endSize(1.0f).sizeRandom(0.3f)
            .lifetime(24, 12).gravity(-0.012f).friction(0.9f)
            .spin(2f).randomRotation();

    /** What a few kinds hold when nothing better is known (they cannot fight bare-handed). */
    private static final Map<String, ItemStack> DEFAULT_WEAPON = Map.of(
            "skeleton", new ItemStack(Items.BOW),
            "stray", new ItemStack(Items.BOW),
            "bogged", new ItemStack(Items.BOW),
            "pillager", new ItemStack(Items.CROSSBOW),
            "vindicator", new ItemStack(Items.IRON_AXE),
            "wither_skeleton", new ItemStack(Items.STONE_SWORD),
            "piglin", new ItemStack(Items.GOLDEN_SWORD),
            "zombified_piglin", new ItemStack(Items.GOLDEN_SWORD));

    private static final String TAG = "circle_of_inevitability_projection";
    private static final String MASTER = "Master";
    private static final String UNTIL = "Until";

    private Projection() {}

    // =========================
    // API
    // =========================

    /** A plain projection of 'kind' (default weapon where it needs one). See the class comment. */
    public static Mob summon(ServerLevel sl, LivingEntity master, EntityType<?> kind, Vec3 feet, float yaw, int ticks) {
        return summon(sl, master, kind, false, ItemStack.EMPTY, ItemStack.EMPTY, feet, yaw, ticks);
    }

    /** A projection of a remembered kill: its kind, a baby or not, and what it held. */
    public static Mob summon(ServerLevel sl, LivingEntity master, KillMemory.Kill kill, Vec3 feet, float yaw, int ticks) {
        return summon(sl, master, kill.type(), kill.baby(), kill.mainHand(), kill.offHand(), feet, yaw, ticks);
    }

    /** True for a projection (anyone's). */
    public static boolean is(Entity entity) {
        return entity != null && entity.getPersistentData().contains(TAG);
    }

    /** The master's projections still in their level, nearest first. */
    public static List<Mob> of(LivingEntity master) {
        if (!(master.level() instanceof ServerLevel sl)) return List.of();
        List<Mob> found = new ArrayList<>(sl.getEntitiesOfClass(Mob.class, master.getBoundingBox().inflate(FIND_RANGE),
                mob -> mob.isAlive() && master.getUUID().equals(masterId(mob))));
        found.sort(Comparator.comparingDouble(master::distanceToSqr));
        return found;
    }

    /** Ticks it has left (0 for anything that is no projection). */
    public static int ticksLeft(Entity entity) {
        if (!is(entity)) return 0;
        long until = entity.getPersistentData().getCompoundOrEmpty(TAG).getLongOr(UNTIL, 0L);
        return (int) Math.max(0, until - entity.level().getGameTime());
    }

    /** Ends it now, with its fade. */
    public static void fade(Mob mob) {
        if (!is(mob) || !(mob.level() instanceof ServerLevel sl)) return;
        puff(sl, mob, 18);
        mob.discard();
    }

    // =========================
    // Internals
    // =========================

    private static Mob summon(ServerLevel sl, LivingEntity master, EntityType<?> kind, boolean baby, ItemStack main,
                              ItemStack off, Vec3 feet, float yaw, int ticks) {
        if (ticks <= 0) return null;
        Entity made = kind.create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (!(made instanceof Mob mob)) {
            if (made != null) made.discard();
            return null;
        }
        mob.snapTo(feet.x, feet.y, feet.z, yaw, 0f);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        if (baby) mob.setBaby(true);
        if (main.isEmpty()) main = DEFAULT_WEAPON.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(kind).getPath(), ItemStack.EMPTY);
        if (!main.isEmpty()) mob.setItemSlot(EquipmentSlot.MAINHAND, main.copy());   // a skeleton picks its bow goal up from this
        if (!off.isEmpty()) mob.setItemSlot(EquipmentSlot.OFFHAND, off.copy());
        mob.setCanPickUpLoot(false);
        mob.setSilent(true);
        mob.setPersistenceRequired();

        CompoundTag tag = new CompoundTag();
        tag.store(MASTER, UUIDUtil.CODEC, master.getUUID());
        tag.putLong(UNTIL, sl.getGameTime() + ticks);
        mob.getPersistentData().put(TAG, tag);

        if (!sl.addFreshEntity(mob)) return null;
        if (!Marionette.summon(mob, master, ticks)) {
            mob.discard();
            return null;
        }
        remind(mob, ticks);
        puff(sl, mob, 26);
        sl.playSound(null, mob.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.7f, 0.6f);
        return mob;
    }

    private static UUID masterId(Entity entity) {
        if (!is(entity)) return null;
        return entity.getPersistentData().getCompoundOrEmpty(TAG).read(MASTER, UUIDUtil.CODEC).orElse(null);
    }

    private static void puff(ServerLevel sl, Mob mob, int count) {
        ParticleShapes.burst(sl, MIST, mob.getBoundingBox().getCenter(), count, 0.02, 0.1);
    }

    private static void remind(Mob mob, int ticks) {
        PacketHandler.sendToTrackingAndSelf(new CProjectionPacket(mob.getId(), ticks), mob);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onProjectionTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl) || !is(mob)) return;
        int left = ticksLeft(mob);
        if (left <= 0 || !Marionette.isSummoned(mob)) {      // its time is up (Marionette ends it too) or its strings were cut
            fade(mob);
            return;
        }
        if (mob.isOnFire()) mob.clearFire();
        if (left == FADE_TICKS) {
            puff(sl, mob, 22);
            sl.playSound(null, mob.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.5f, 1.3f);
        }
        if (mob.tickCount % WISP_EVERY == 0) {
            sl.sendParticles(MIST, mob.getX(), mob.getY(0.6), mob.getZ(), 1,
                    mob.getBbWidth() * 0.3, mob.getBbHeight() * 0.3, mob.getBbWidth() * 0.3, 0.005);
        }
        if (mob.tickCount % REMIND_EVERY == 0) remind(mob, left);
    }

    @SubscribeEvent
    public static void onProjectionDrops(LivingDropsEvent event) {
        if (is(event.getEntity())) event.getDrops().clear();
    }

    @SubscribeEvent
    public static void onProjectionExperience(LivingExperienceDropEvent event) {
        if (is(event.getEntity())) event.setDroppedExperience(0);
    }
}
