package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerMap.Clear;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;

/**
 * The Death servant's entity type, and when it comes and goes: while a player carries the Death Uniqueness (the soul
 * lantern, DeathLantern.state != NONE) one servant attends them; when they stop carrying it, it goes back in. One per
 * player. When it is destroyed its owner pays (FALL_DAMAGE, weakness, darkness) and it cannot return for a while
 * (RETURN_AWAKE / RETURN_SEALED). It may take blows meant for its owner (DeathServant.intercept).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class DeathServants {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "death_servant");
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CircleOfInevitability.MOD_ID);
    public static final RegistryObject<EntityType<DeathServant>> SERVANT = ENTITIES.register("death_servant",
            () -> EntityType.Builder.of(DeathServant::new, MobCategory.MISC).sized(.7f, 2.1f).eyeHeight(1.75f)
                    .fireImmune().clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, ID)));

    /** Ticks before a fallen servant can come back: awake, sealed. */
    public static final int RETURN_AWAKE = 20 * 30, RETURN_SEALED = 20 * 45;
    /** What its owner feels when it is destroyed. */
    public static final float FALL_DAMAGE = 4f;
    public static final int FALL_WEAKNESS = 20 * 10, FALL_DARKNESS = 20 * 3;

    /** owner -> their servant. Server only. Forgotten when the owner leaves, dies or changes worlds (the servant goes back in then). */
    private static final Map<UUID, UUID> SERVING = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH, Clear.DIMENSION);
    /** Timer on the owner (kept through death and a relog): game time a fallen servant may return. */
    static final String RETURNS_AT = "circle_of_inevitability_death_servant_returns_at";

    static {
        // It fights beside its owner: their abilities pass over it, and it is never one of their enemies.
        Spells.addAllyCheck((caster, other) -> other instanceof DeathServant servant && servant.ownerId() != null
                && caster.getUUID().equals(servant.ownerId()));
    }

    private DeathServants() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(SERVANT.get(), DeathServant.createAttributes().build());
    }

    /** Called once at common setup: the two ability tasks' registries. */
    public static void registerAbilities() {
        ServantAbilitiesLower.registerAll();
        ServantAbilitiesUpper.registerAll();
        ServantAbilitiesFerryMan.registerAll();
        CircleOfInevitability.LOGGER.info("Death servant: {} abilities", ServantAbilities.all().size());
    }

    /** The servant attending this player right now, or null. */
    public static @Nullable DeathServant of(Player owner) {
        UUID id = SERVING.get(owner.getUUID());
        if (id == null || !(owner.level() instanceof ServerLevel sl)) return null;
        Entity entity = sl.getEntity(id);
        return entity instanceof DeathServant servant && servant.isAlive() ? servant : null;
    }

    /** Ticks before this player's servant may return (0 = it may come now). */
    public static int returnsIn(Player owner) {
        return Timers.kept(owner).left(RETURNS_AT);
    }

    /** Whether this servant is the one serving its owner (it becomes it when its owner has none). */
    static boolean claim(Player owner, DeathServant servant) {
        UUID current = SERVING.get(owner.getUUID());
        if (current == null) {
            SERVING.put(owner.getUUID(), servant.getUUID());
            return true;
        }
        if (current.equals(servant.getUUID())) return true;
        // the one on record is gone (unloaded or dead): this one takes its place
        if (owner.level() instanceof ServerLevel sl && !(sl.getEntity(current) instanceof DeathServant other && other.isAlive())) {
            SERVING.put(owner.getUUID(), servant.getUUID());
            return true;
        }
        return false;
    }

    static void release(DeathServant servant) {
        if (servant.ownerId() != null) SERVING.remove(servant.ownerId(), servant.getUUID());
    }

    /** It was destroyed: its owner feels it and it stays away for a while. */
    static void fallen(DeathServant servant, @Nullable Player owner, boolean awake) {
        release(servant);
        if (owner == null) return;
        Timers.kept(owner).start(RETURNS_AT, awake ? RETURN_AWAKE : RETURN_SEALED);
        if (!(owner.level() instanceof ServerLevel sl) || owner.isCreative()) return;
        owner.invulnerableTime = 0;
        owner.hurtServer(sl, sl.damageSources().magic(), FALL_DAMAGE);
        owner.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, FALL_WEAKNESS, 0));
        owner.addEffect(new MobEffectInstance(MobEffects.DARKNESS, FALL_DARKNESS, 0));
        if (owner instanceof ServerPlayer player)
            player.sendOverlayMessage(Component.literal("Your servant is torn from you. It returns in "
                    + (awake ? RETURN_AWAKE : RETURN_SEALED) / 20 + "s.").withStyle(ChatFormatting.DARK_AQUA));
    }

    /** Calls the servant out of the lantern beside its owner. */
    public static DeathServant summon(ServerPlayer owner) {
        ServerLevel sl = (ServerLevel) owner.level();
        DeathServant servant = new DeathServant(SERVANT.get(), sl);
        servant.setOwner(owner);
        Vec3 at = owner.position().add(Spells.rightOf(owner).scale(1.3)).add(Spells.flatLook(owner).scale(-.9)).add(0, .5, 0);
        servant.snapTo(at.x, at.y, at.z, owner.getYRot(), 0);
        servant.setYHeadRot(owner.getYRot());
        sl.addFreshEntity(servant);
        SERVING.put(owner.getUUID(), servant.getUUID());
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 1, at.z, 20, .3, .6, .3, .03);
        sl.sendParticles(ParticleTypes.SOUL, at.x, at.y + 1, at.z, 10, .3, .6, .3, .02);
        Spells.sound(sl, at, SoundEvents.SOUL_ESCAPE.value(), 1f, .6f);
        return servant;
    }

    /** Twice a second: a lantern bearer without a servant gets one (unless it fell and has not returned yet). */
    @SubscribeEvent
    public static void onServantPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        if (!player.isAlive() || player.isSpectator()) return;
        if (DeathLantern.state(player) == DeathLantern.State.NONE) return;
        if (of(player) != null) return;
        if (returnsIn(player) > 0) return;
        Timers.kept(player).clear(RETURNS_AT);
        summon(player);
    }

    /** A blow meant for a lantern bearer: their servant may take it instead. */
    @SubscribeEvent
    public static boolean onServantGuard(LivingAttackEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Player owner) || !(entity.level() instanceof ServerLevel sl) || SERVING.isEmpty()) return false;
        DeathServant servant = of(owner);
        return servant != null && servant.intercept(sl, owner, event.getSource(), event.getAmount());
    }
}
