package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * A lifelike dead body of a player, left lying at a place: their skin, the look of the armour they wear, their name.
 * For a feigned death, a body left behind by a soul that travels, a false corpse in a trap. Mobs that hunt the player
 * can be made to go for the body instead, and it can be hacked to pieces.
 *
 *   LivingEntity body = FalseBody.leave(player)
 *           .lasts(1200)                              // a minute (default)
 *           .health(40)                               // falls apart after 40 damage; armour does not count (default 40)
 *           .draws(24)                                // mobs within 24 blocks of it that hunt the player attack it (default 0: none)
 *           .most(1)                                  // the player's older ones go (default 1)
 *           .onBeat(one -> MyFx.sway(sl, one))        // once a second while it lies there
 *           .onDestroyed(killer -> ...)               // it took all its damage; killer is null when nobody did it
 *           .onEnd((one, why) -> MyFx.gone(sl, one.position()))      // exactly once, however it ends; after onDestroyed
 *           .at(sl, player.position());               // null: it could not be placed
 *
 *   FalseBody.of(player)          // their bodies that lie somewhere, oldest first
 *   FalseBody.isFalse(entity)     // is this one of them
 *   FalseBody.ownerId(entity)     // whose it is
 *   FalseBody.drawn(body)         // the mobs that go for it now
 *   FalseBody.end(body)           // gone now (End.ENDED)
 *   FalseBody.endAll(player)
 *
 * What it is: a vanilla Mannequin, so a LivingEntity. Spells of the player's enemies can choose it and hit it, area
 * damage hurts it, and it can carry potion effects, Misfortune and marks: move them onto it if your ability says so.
 * The player and their friends do not hurt it, nobody can heal or help it, and nothing pushes it. What clings to a
 * body without an attacker (poison, wither, drowning, hunger) does not wear it down.
 *
 * Mobs: a mob that hunts the player is taunted onto the body (status/Taunt), again every second, for as long as the
 * body lies there. A mob the player strikes after the body fell knows better and is not drawn any more. When the body
 * goes, only the taunts it gave are let go.
 *
 * Items: the armour is a copy of its look only (no enchantments, no stats, nothing stored in it), it never drops, and
 * a copy that is torn off by some other power vanishes as it falls. A death of the body is no death to the game:
 * no drops, no experience, no kill counted, no LivingDeathEvent.
 *
 * Not saved. It ends when its time runs out, its player logs out, its chunk unloads or the server stops. It stays when
 * its player dies or goes to another world. Only players leave bodies: the game cannot lay the model of a mob down, so
 * leave(...) of a mob gives null from at(...).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class FalseBody {

    /** Why it ended. GONE: something else removed it, or its chunk unloaded. */
    public enum End { DESTROYED, TIME, REPLACED, OWNER_GONE, GONE, ENDED }

    /** Told exactly once. The body is still where it lay, but it is about to be removed. */
    @FunctionalInterface
    public interface Ended {
        void run(LivingEntity body, End why);
    }

    /** Ticks between two draws, and how long one draw holds a mob. */
    public static final int DRAW_EVERY = 20, DRAW_TICKS = 40;
    /** The room a lying body takes up: where a player's own blow finds it. */
    private static final float LENGTH = 1.7f, HEIGHT = 0.45f;
    /** On every copied piece of armour. */
    private static final String COPY = "circle_of_inevitability_false_body";

    private static final Map<UUID, Body> BODIES = new LinkedHashMap<>();

    private final LivingEntity owner;
    private int lasts = 1200, most = 1;
    private float health = 40;
    private double draws;
    private @Nullable Consumer<LivingEntity> onBeat;
    private @Nullable Consumer<@Nullable LivingEntity> onDestroyed;
    private @Nullable Ended onEnd;

    static {
        Spells.addSeparationCheck((caster, other) -> other instanceof Body body && body.isOnSide(caster));
        Support.addBlocker((provider, receiver) -> receiver instanceof Body);
        Dispel.addConjuredCheck(FalseBody::isFalse);
    }

    private FalseBody(LivingEntity owner) {
        this.owner = owner;
    }

    // =========================
    // Leaving one
    // =========================

    public static FalseBody leave(LivingEntity owner) {
        return new FalseBody(owner);
    }

    /** Ticks it lies there. */
    public FalseBody lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }
    /** The damage it takes before it falls apart. */
    public FalseBody health(float health) { this.health = Math.max(1, health); return this; }
    /** Mobs this close to it that hunt its owner attack it instead (0: none). */
    public FalseBody draws(double radius) { this.draws = Math.max(0, radius); return this; }
    /** It stands there as its owner stood, instead of lying on its back: a body whose mind is elsewhere. */
    public FalseBody stands() { this.stands = true; return this; }
    private boolean stands;
    /** How many its owner may have at once; the oldest go. */
    public FalseBody most(int bodies) { this.most = Math.max(1, bodies); return this; }
    /** Once a second. */
    public FalseBody onBeat(Consumer<LivingEntity> action) { this.onBeat = action; return this; }
    /** It took all its damage: who did it, or null. */
    public FalseBody onDestroyed(Consumer<@Nullable LivingEntity> action) { this.onDestroyed = action; return this; }
    public FalseBody onEnd(Ended action) { this.onEnd = action; return this; }

    /** Lays it down with its feet at 'feet' and draws at once. Null when its owner is no player or it could not be placed. */
    public @Nullable LivingEntity at(ServerLevel sl, Vec3 feet) {
        if (!(owner instanceof ServerPlayer player)) return null;
        Body body = new Body(sl, player, this);
        body.snapTo(feet.x, feet.y, feet.z, 0, 0);
        if (stands) body.stand(player);
        else body.lieDown(player.getYRot());
        if (!sl.addFreshEntity(body)) return null;
        List<LivingEntity> older = of(player);
        for (int i = 0; i <= older.size() - most; i++) finish((Body) older.get(i), End.REPLACED, null);
        BODIES.put(body.getUUID(), body);
        body.reach = new Reach(sl, body);
        sl.addFreshEntity(body.reach);
        body.draw(sl);
        return body;
    }

    // =========================
    // Asking
    // =========================

    /** The bodies of this one that lie somewhere, oldest first. */
    public static List<LivingEntity> of(LivingEntity owner) {
        List<LivingEntity> bodies = new ArrayList<>();
        for (Body body : BODIES.values()) if (body.ownerId.equals(owner.getUUID()) && body.isAlive()) bodies.add(body);
        return bodies;
    }

    public static boolean isFalse(@Nullable Entity entity) {
        return entity instanceof Body;
    }

    /** Whose body it is, or null. */
    public static @Nullable UUID ownerId(@Nullable Entity entity) {
        return entity instanceof Body body ? body.ownerId : null;
    }

    public static int ticksLeft(@Nullable Entity entity) {
        return entity instanceof Body body && BODIES.get(body.getUUID()) == body ? (int) Math.max(0, body.until - body.level().getGameTime()) : 0;
    }

    /** The mobs that go for it now because of what it is. */
    public static List<Mob> drawn(@Nullable Entity entity) {
        List<Mob> mobs = new ArrayList<>();
        if (!(entity instanceof Body body) || !(body.level() instanceof ServerLevel sl)) return mobs;
        for (UUID id : body.taunts.keySet()) if (sl.getEntity(id) instanceof Mob mob && mob.isAlive() && Taunt.targetOf(mob) == body) mobs.add(mob);
        return mobs;
    }

    /** Looks for hunters now instead of within the next second. */
    public static void draw(@Nullable Entity entity) {
        if (entity instanceof Body body && body.level() instanceof ServerLevel sl) body.draw(sl);
    }

    /** It is gone now. */
    public static void end(@Nullable Entity entity) {
        if (entity instanceof Body body) finish(body, End.ENDED, null);
    }

    public static void endAll(LivingEntity owner) {
        for (LivingEntity body : of(owner)) finish((Body) body, End.ENDED, null);
    }

    // =========================
    // The body
    // =========================

    private static final class Body extends Mannequin {
        final UUID ownerId;
        final long until;
        final double draws;
        final @Nullable Consumer<LivingEntity> onBeat;
        final @Nullable Consumer<@Nullable LivingEntity> onDestroyed;
        final @Nullable Ended onEnd;
        final Map<UUID, String> taunts = new HashMap<>();       // mob -> the taunt it was given
        final Set<UUID> undeceived = new HashSet<>();           // struck by the owner since
        @Nullable Reach reach;

        Body(ServerLevel sl, ServerPlayer owner, FalseBody made) {
            super(EntityTypes.MANNEQUIN, sl);
            ownerId = owner.getUUID();
            until = sl.getGameTime() + made.lasts;
            draws = made.draws;
            onBeat = made.onBeat;
            onDestroyed = made.onDestroyed;
            onEnd = made.onEnd;
            CompoundTag plain = new CompoundTag();
            plain.putBoolean("hide_description", true);         // no "NPC" under its name
            readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), plain));
            setComponent(DataComponents.PROFILE, ResolvableProfile.createResolved(owner.getGameProfile()));
            getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, owner.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION));
            setMainArm(owner.getMainArm());
            setCustomName(owner.getName());
            for (EquipmentSlot slot : EquipmentSlot.values())
                if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) setItemSlot(slot, lookOf(owner.getItemBySlot(slot)));
            var max = getAttribute(Attributes.MAX_HEALTH);
            if (max != null) max.setBaseValue(made.health);
            setHealth(made.health);
            setSilent(true);
        }

        void stand(LivingEntity like) {
            setYRot(like.getYRot());
            setYBodyRot(like.getYRot());
            setYHeadRot(like.getYRot());
        }

        /** On its back, the head where their back was. */
        void lieDown(float yaw) {
            float turned = -yaw - 90;                           // how the game turns a sleeper that lies in no bed
            setYRot(turned);
            setYBodyRot(turned);
            setYHeadRot(turned);
            setPose(Pose.SLEEPING);
            refreshDimensions();
        }

        /** The middle of what is seen: the feet are where it stands, the head a body's length behind. */
        Vec3 middle() {
            if (getPose() != Pose.SLEEPING) return position();
            double turn = Math.toRadians(getYRot());
            return position().add(-Math.cos(turn) * 0.9, 0, Math.sin(turn) * 0.9);
        }

        @Nullable ServerPlayer owner() {
            return level() instanceof ServerLevel sl ? sl.getServer().getPlayerList().getPlayer(ownerId) : null;
        }

        /** Its owner or a friend of theirs. */
        boolean isOnSide(Entity who) {
            if (who.getUUID().equals(ownerId)) return true;
            return who instanceof LivingEntity living && owner() instanceof ServerPlayer player && Spells.isFriend(player, living);
        }

        void draw(ServerLevel sl) {
            ServerPlayer owner = owner();
            if (draws <= 0 || owner == null || owner.level() != sl) return;
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(position(), position()).inflate(draws),
                    m -> m.isAlive() && m.distanceToSqr(this) <= draws * draws && !Construct.isBuilt(m) && !undeceived.contains(m.getUUID()))) {
                LivingEntity after = Taunt.targetOf(mob);
                boolean ours = after == this && taunts.containsKey(mob.getUUID());
                if ((ours || after == owner || LoseTrack.isTargeting(mob, owner)) && Taunt.apply(mob, this, DRAW_TICKS))
                    taunts.put(mob.getUUID(), Taunt.snapshot(mob));
            }
        }

        void letGo(ServerLevel sl, UUID id) {
            String taunt = taunts.remove(id);
            if (taunt == null || !(sl.getEntity(id) instanceof Mob mob)) return;
            Taunt.removeIf(mob, taunt);
            if (!Taunt.isTaunted(mob)) LoseTrack.forget(mob, this);
        }

        @Override
        public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
            Entity by = source.getEntity();
            if (by == null ? source.is(DamageTypes.MAGIC) || source.is(DamageTypes.WITHER) || source.is(DamageTypes.DROWN)
                    || source.is(DamageTypes.STARVE) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING) : isOnSide(by)) return false;
            return super.hurtServer(sl, source, amount);
        }

        /** It was never alive: no death event, no drops, no kill. */
        @Override
        public void die(DamageSource source) {
            finish(this, End.DESTROYED, source.getEntity() instanceof LivingEntity killer ? killer : getKillCredit());
        }

        @Override
        protected void dropAllDeathLoot(ServerLevel sl, DamageSource source) {}

        @Override
        public void heal(float amount) {}

        @Override
        public void knockback(double power, double x, double z, DamageSource source, float damage, boolean fromEffect) {}

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public void push(double x, double y, double z) {}

        @Override
        public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
            return InteractionResult.PASS;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    /** A lying body is nearly nothing to the game (0.2 blocks): this unseen box lets a player's own blow find it. */
    private static final class Reach extends Interaction {
        private final Body body;

        Reach(ServerLevel sl, Body body) {
            super(EntityTypes.INTERACTION, sl);
            this.body = body;
            CompoundTag size = new CompoundTag();
            size.putFloat("width", LENGTH);
            size.putFloat("height", HEIGHT);
            readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), size));
            follow();
        }

        void follow() {
            Vec3 at = body.middle();
            if (position().distanceToSqr(at) > 1.0E-4) setPos(at.x, at.y, at.z);
        }

        @Override
        public boolean skipAttackInteraction(Entity source) {
            if (source instanceof Player player && body.isAlive()) player.attack(body);
            return true;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    /** How a piece of armour looks, and nothing else of it. */
    private static ItemStack lookOf(ItemStack worn) {
        if (worn.isEmpty()) return ItemStack.EMPTY;
        ItemStack look = new ItemStack(worn.getItem());
        keep(worn, look, DataComponents.EQUIPPABLE);
        keep(worn, look, DataComponents.ITEM_MODEL);
        keep(worn, look, DataComponents.CUSTOM_MODEL_DATA);
        keep(worn, look, DataComponents.DYED_COLOR);
        keep(worn, look, DataComponents.TRIM);
        keep(worn, look, DataComponents.PROFILE);
        keep(worn, look, DataComponents.BANNER_PATTERNS);
        keep(worn, look, DataComponents.BASE_COLOR);
        look.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, worn.hasFoil());
        look.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        CustomData.update(DataComponents.CUSTOM_DATA, look, tag -> tag.putBoolean(COPY, true));
        return look;
    }

    private static <T> void keep(ItemStack from, ItemStack to, DataComponentType<T> what) {
        T value = from.get(what);
        if (value != null) to.set(what, value);
    }

    // =========================
    // Its end
    // =========================

    private static void finish(Body body, End why, @Nullable LivingEntity killer) {
        if (!BODIES.remove(body.getUUID(), body)) return;       // once
        if (body.level() instanceof ServerLevel sl) for (UUID id : List.copyOf(body.taunts.keySet())) body.letGo(sl, id);
        try {
            if (why == End.DESTROYED && body.onDestroyed != null) body.onDestroyed.accept(killer);
            if (body.onEnd != null) body.onEnd.run(body, why);
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("The end of a false body failed", e);
        }
        if (body.reach != null) body.reach.discard();
        if (!body.isRemoved()) body.discard();
    }

    @SubscribeEvent
    public static void onFalseBodyLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (BODIES.isEmpty() || !(event.level() instanceof ServerLevel sl)) return;
        long now = sl.getGameTime();
        for (Body body : List.copyOf(BODIES.values())) {
            if (body.level() != sl) continue;
            if (body.isRemoved()) finish(body, End.GONE, null);
            else if (body.isDeadOrDying()) finish(body, End.DESTROYED, body.getKillCredit());
            else if (now >= body.until) finish(body, End.TIME, null);
            else {
                if (body.reach != null) body.reach.follow();
                if ((body.until - now) % DRAW_EVERY != 0) continue;
                body.draw(sl);
                if (body.onBeat != null) body.onBeat.accept(body);
            }
        }
    }

    /** Whoever is struck by the owner has seen that they live. */
    @SubscribeEvent
    public static void onFalseBodyOwnerStrikes(LivingHurtEvent event) {
        if (BODIES.isEmpty() || !(event.getSource().getEntity() instanceof ServerPlayer striker) || !(event.getEntity() instanceof Mob struck)) return;
        for (Body body : BODIES.values()) {
            if (!body.ownerId.equals(striker.getUUID()) || !body.undeceived.add(struck.getUUID())) continue;
            if (body.level() instanceof ServerLevel sl) body.letGo(sl, struck.getUUID());
        }
    }

    /** A copy of a piece of armour is never an item: torn off, it vanishes. True stops it from entering the world. */
    @SubscribeEvent
    public static boolean onFalseBodyItem(EntityJoinLevelEvent event) {
        return event.getEntity() instanceof ItemEntity item && isCopy(item.getItem());
    }

    /** True for the look of a piece of armour on a false body. */
    public static boolean isCopy(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBooleanOr(COPY, false);
    }

    @SubscribeEvent
    public static void onFalseBodyLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        for (LivingEntity body : of(event.getEntity())) finish((Body) body, End.OWNER_GONE, null);
    }

    @SubscribeEvent
    public static void onFalseBodyLevelUnload(LevelEvent.Unload event) {
        BODIES.values().removeIf(body -> body.level() == event.getLevel());
    }

    @SubscribeEvent
    public static void onFalseBodyServerStops(ServerStoppingEvent event) {
        BODIES.clear();
    }
}
