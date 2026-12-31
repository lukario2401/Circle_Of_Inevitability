package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.FalseName;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.combat.Permissions.Permission;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The seven Permissions of the Door: from the Sequence you hold an authority at, nobody near you does certain things unless you let them. Who is bound,
 * how far it reaches and the switches are combat/Permissions; this says what each of the seven does. Everything else in the package asks here:
 * DoorPermissions.SPACE.over(enemy), DoorPermissions.SEALS.holds(player).
 */
public final class DoorPermissions {

    static final int LOSES = 60, HOLDS = 20, HANGS = 14, HEARD = 600, SAID = 20;
    static final double AHEAD = 3, FAR_SHOT = 8, NAMED = 8;
    static final float BODILESS = .4f, LONGER = 1.5f;

    private static final Map<Authority, Permission> ALL = new EnumMap<>(Authority.class);

    public static final Permission SPACE = one(Authority.SPACE, "An enemy that teleports comes out in front of you with its Space lock open. Nobody teleports you. Your hand and your weapon reach 16 blocks, 24 at Sequence 1. At 0 they reach 48, and shots from more than 8 blocks away never arrive.").creatures();
    public static final Permission REPLICATION = one(Authority.REPLICATION, "Every power used in reach writes itself on a free page of your book. Nobody copies, steals or reflects what you do.");
    public static final Permission POSITION = one(Authority.POSITION, "Enemies lose you 3 seconds after you last touched them, and no sense, map or homing shot finds you. Nothing pushes, pulls or swaps you. You see every enemy in reach through walls. At 0 slowing, rewinding, bad luck, charm, fear and sleep pass you by.");
    public static final Permission SEALS = one(Authority.SEALS, "What holds you and your friends ends after 1 second, and what holds enemies lasts half as long again. The sealed artifacts you carry have no downsides. At 0 nothing holds you at all, and nobody breaks a seal of yours.");
    public static final Permission DOOR = one(Authority.DOOR, "Doors and gates open by themselves for your side, and doors, chests and portals stay shut for enemies. Spawners are silent, and no enemy can summon. No wall, barrier or ban stops you or your friends.");
    public static final Permission CONCEALMENT = one(Authority.CONCEALMENT, "Your name cannot be written: it turns into small stars. Whoever tries is seen for 30 seconds, and a Traveler's Door leads to them. Nothing in reach is hidden from you.");
    public static final Permission CONCEPTUALIZATION = one(Authority.CONCEPTUALIZATION, "Poison, curses, marks and transformations have nothing to take hold of. Blows, arrows, fire and falls do 60% less.");

    /** Whom a holder touched last, and when. */
    private static final Map<UUID, Map<UUID, Long>> TOUCHED = new HashMap<>();
    /** How long somebody has been held without a break. */
    private static final Map<UUID, Integer> HELD = new HashMap<>();
    private static final Map<UUID, Long> REFUSED = new HashMap<>();
    /** Shots that hang in the air, until when. */
    private static final Map<UUID, Long> HANGING = new HashMap<>();
    /** Shots of a holder of Replication: they never come back to him. */
    private static final Map<UUID, UUID> SHOTS = new HashMap<>();
    /** Doors that opened by themselves. */
    private static final Set<GlobalPos> SWUNG = new HashSet<>();
    private static final Set<UUID> UNNAMED = new HashSet<>();

    private DoorPermissions() {}

    private static Permission one(Authority authority, String text) {
        Permission one = Permissions.of(DoorPathway.PATHWAY, authority.id, authority.title).heldFrom(authority.heldFrom).says(text).allowed(() -> authority.allowed)
                .shows(holder -> LocksFx.reach(holder, of(authority).reach(holder), 100));
        ALL.put(authority, one);
        return one;
    }

    public static Permission of(Authority authority) { return ALL.get(authority); }

    /** A holder of Sequence 0, or a friend beside one. */
    static boolean god(Permission of, LivingEntity one) {
        if (!(one instanceof Player) && !(one instanceof OwnableEntity)) return false;
        LivingEntity holder = of.underOf(one);
        return holder != null && Beyonders.sequenceOf(holder) == 0;
    }

    /** It needed a Permission: they see the sign of the authority, once a second at most. */
    static void refused(LivingEntity one, Authority authority) {
        long now = one.level().getGameTime();
        if (!(one.level() instanceof ServerLevel sl) || REFUSED.getOrDefault(one.getUUID(), 0L) > now) return;
        REFUSED.put(one.getUUID(), now + SAID);
        LocksFx.permission(Eyes.all(sl), one, authority);
    }

    private static @Nullable LivingEntity casterNow() {
        WhatHit.Use now = WhatHit.now();
        return now == null ? null : now.caster();
    }

    static void init() {
        // ---------- Space ----------
        Teleport.addTurn((who, to, feet) -> {
            LivingEntity by = casterNow();
            boolean moved = by != null && by != who;
            if (moved && !Spells.isFriend(who, by) && (SPACE.holds(who) && SPACE.binds(who, by) || POSITION.holds(who) && POSITION.binds(who, by))) {
                refused(by, SPACE.holds(who) ? Authority.SPACE : Authority.POSITION);
                return null;
            }
            if (moved || to != who.level() || DoorLocks.isMoved(who)) return feet;
            Vec3 there = lands(who, to, feet);
            return there == null ? feet : there;
        });
        // ---------- Replication ----------
        Casts.addSecretive(one -> one instanceof ServerPlayer player && REPLICATION.holds(player));
        // ---------- Position ----------
        Information.addMisreading((reader, target) -> target instanceof ServerPlayer one && reader instanceof LivingEntity who && POSITION.holds(one) && POSITION.binds(one, who));
        Spells.addUnchoosableCheck((chooser, target) -> chooser != null && target instanceof ServerPlayer one && chooser.distanceTo(one) > NAMED && POSITION.holds(one) && POSITION.binds(one, chooser) && !touched(one, chooser));
        Spells.addMoveImmunity(one -> one instanceof ServerPlayer player && POSITION.holds(player) && casterNow() != one);
        Tempo.addImmunity(one -> god(POSITION, one));
        Rewind.addImmunity(one -> god(POSITION, one));
        Misfortune.addImmunity(one -> god(POSITION, one));
        BentFate.addImmunity(one -> god(POSITION, one));
        FateThreads.addImmunity((one, by) -> one != by && god(POSITION, one));
        Fear.addImmunity(one -> god(POSITION, one));
        Slumber.addImmunity(one -> god(POSITION, one));
        Madness.addImmunity(one -> god(POSITION, one));
        // ---------- Seals ----------
        Root.addDurationScale((one, restriction) -> SEALS.over(one) == null ? 1 : LONGER);
        Root.addImmunity((one, restriction) -> god(SEALS, one) && !Elsewhere.isAway(one));
        Freeze.addImmunity(one -> god(SEALS, one));
        AbilityLock.addImmunity(one -> god(SEALS, one));
        Disarm.addImmunity(one -> god(SEALS, one));
        Suppression.addExemption(SEALS::holds);
        // ---------- Door ----------
        Works.addPass((owner, one) -> god(DOOR, one) && DOOR.binds(DOOR.underOf(one), owner));
        Teleport.addPass(one -> god(DOOR, one) && !DoorLocks.LOCKS.isOpen(one, Authority.SPACE));
        net.lukario.circleofinevitability.combat.Written.addRule(DoorPermissions::written);
        // ---------- Conceptualization ----------
        Marks.addImmunity(one -> god(CONCEPTUALIZATION, one));
        Transformed.addImmunity(one -> god(CONCEPTUALIZATION, one));
        Decay.addImmunity(one -> god(CONCEPTUALIZATION, one));
        Corrosion.addImmunity(one -> god(CONCEPTUALIZATION, one));
        Bleeding.addImmunity(one -> god(CONCEPTUALIZATION, one));
        Pallor.addImmunity(one -> god(CONCEPTUALIZATION, one));
        Disordered.addImmunity(one -> god(CONCEPTUALIZATION, one));
        Parasite.addHostImmunity(one -> god(CONCEPTUALIZATION, one));
        Implanted.addImmunity((one, by) -> one != by && god(CONCEPTUALIZATION, one));
    }

    // ---------- Space: whoever teleports comes out before you ----------

    /** Where this teleport of theirs ends instead, or null: they may. Their Space lock opens as they arrive. */
    static @Nullable Vec3 lands(LivingEntity who, ServerLevel sl, Vec3 feet) {
        LivingEntity holder = SPACE.over(who, feet);
        if (holder == null || holder.level() != sl || net.lukario.circleofinevitability.combat.Passages.now() instanceof net.lukario.circleofinevitability.combat.Passages.Passage door && door.owner == holder) return null;
        Vec3 before = holder.position().add(Spells.flatLook(holder).scale(AHEAD)), spot = Teleport.standNear(who, sl, before, 2);
        if (spot == null) return null;
        Later.run(sl, 1, () -> {
            if (!who.isAlive() || !holder.isAlive()) return;
            refused(who, Authority.SPACE);
            DoorLocks.open(holder, who, Authority.SPACE);
        });
        return spot;
    }

    private static final Identifier REACH = id("door_permission_reach"), UNMAPPED = id("door_permission_unmapped");

    private static Identifier id(String name) { return Identifier.fromNamespaceAndPath("circle_of_inevitability", name); }

    /** 'more' of an attribute for as long as it is called with the same; 0 takes it away. */
    private static void keeps(ServerPlayer player, Holder<Attribute> what, Identifier id, double more, AttributeModifier.Operation how) {
        var value = player.getAttribute(what);
        if (value == null) return;
        AttributeModifier now = value.getModifier(id);
        if (now == null ? more == 0 : now.amount() == more) return;
        value.removeModifier(id);
        if (more != 0) value.addTransientModifier(new AttributeModifier(id, more, how));
    }

    static double handReach(ServerPlayer player) { return switch (Beyonders.sequenceOf(player)) { case 0 -> 48; case 1 -> 24; default -> 16; }; }

    /** Shots of enemies from far away hang in the air before whoever stands under a god's Space, and drop. */
    private static void stopsShots(ServerPlayer player, ServerLevel sl) {
        for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(7), one -> !one.onGround() && !HANGING.containsKey(one.getUUID()))) {
            LivingEntity holder = SPACE.underOf(player);
            if (!(shot.getOwner() instanceof LivingEntity by) || holder == null || !SPACE.binds(holder, by) || by.distanceTo(player) <= FAR_SHOT) continue;
            HANGING.put(shot.getUUID(), sl.getGameTime() + HANGS);
            shot.setDeltaMovement(Vec3.ZERO);
            shot.setNoGravity(true);
            shot.hurtMarked = true;
            DoorsFx.refused(Eyes.all(sl), shot.position());
            Later.repeat(sl, 1, HANGS + 1, tick -> {
                if (shot.isRemoved()) return false;
                shot.setDeltaMovement(Vec3.ZERO);
                shot.hurtMarked = true;
                if (tick < HANGS - 1) return true;
                HANGING.remove(shot.getUUID());
                if (shot instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow) {
                    arrow.setNoGravity(false);
                    arrow.setBaseDamage(0);
                    arrow.setOwner(null);
                } else shot.discard();
                return false;
            });
        }
    }

    // ---------- what never reaches somebody ----------

    /** A shot that a god's Space keeps away, or one's own that somebody sends back. */
    static boolean stops(LivingEntity victim, DamageSource source) {
        if (!(source.getDirectEntity() instanceof Projectile shot)) return false;
        if (victim.getUUID().equals(SHOTS.get(shot.getUUID())) && REPLICATION.holds(victim)) return true;
        return source.getEntity() instanceof LivingEntity by && god(SPACE, victim) && SPACE.binds(SPACE.underOf(victim), by) && by.distanceTo(victim) > FAR_SHOT;
    }

    static void shoots(Projectile shot) {
        if (!(shot.getOwner() instanceof ServerPlayer player) || !REPLICATION.holds(player)) return;
        if (SHOTS.size() > 512) SHOTS.clear();
        SHOTS.put(shot.getUUID(), player.getUUID());
    }

    /** Without a body to strike, 60% less is left of it. */
    static float softens(LivingEntity victim, DamageSource source, float amount) {
        if (!god(CONCEPTUALIZATION, victim)) return amount;
        if (source.getEntity() instanceof LivingEntity by && by != victim && !CONCEPTUALIZATION.binds(CONCEPTUALIZATION.underOf(victim), by) && Beyonders.isBeyonder(by)) return amount;
        boolean needsBody = source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_PROJECTILE);
        if (!needsBody) {
            WhatHit.Use use = WhatHit.by(source, victim);
            needsBody = use != null ? !use.isAbility() : source.getEntity() != null && source.getDirectEntity() == source.getEntity() && !source.is(DamageTypeTags.BYPASSES_ARMOR);
        }
        return needsBody ? amount * BODILESS : amount;
    }

    private static final Set<Holder<MobEffect>> OF_THE_BODY = Set.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.INFESTED, MobEffects.OOZING, MobEffects.WEAVING, MobEffects.WIND_CHARGED, MobEffects.HUNGER, MobEffects.NAUSEA),
            OF_TIME_AND_LUCK = Set.of(MobEffects.SLOWNESS, MobEffects.MINING_FATIGUE, MobEffects.UNLUCK, MobEffects.BAD_OMEN);

    static boolean denies(LivingEntity one, Holder<MobEffect> effect) {
        return OF_THE_BODY.contains(effect) && god(CONCEPTUALIZATION, one) || OF_TIME_AND_LUCK.contains(effect) && god(POSITION, one);
    }

    // ---------- Position ----------

    /** You have touched it: for three seconds it knows where you are. */
    static void touches(LivingEntity you, LivingEntity who) {
        if (you instanceof ServerPlayer player && POSITION.isTheirs(player)) TOUCHED.computeIfAbsent(you.getUUID(), id -> new HashMap<>()).put(who.getUUID(), you.level().getGameTime() + LOSES);
    }

    static boolean touched(LivingEntity you, LivingEntity who) { return TOUCHED.getOrDefault(you.getUUID(), Map.of()).getOrDefault(who.getUUID(), 0L) > you.level().getGameTime(); }

    static boolean cannotBePushed(LivingEntity one) { return one instanceof ServerPlayer player && POSITION.holds(player); }

    private static void position(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 10 == 0) for (Mob mob : LoseTrack.chasing(player, POSITION.reach(player))) {
            if (!POSITION.binds(player, mob) || touched(player, mob)) continue;
            LoseTrack.forget(mob, player);
            LoseTrack.ignore(mob, player, 40, 0);
        }
        if (player.tickCount % 20 == 0) for (LivingEntity enemy : POSITION.bound(player, sl)) EntitySight.extend(player, enemy, 30);
    }

    // ---------- Seals ----------

    /** What holds them ends after a second. */
    private static void seals(ServerPlayer one, ServerLevel sl) {
        List<Works.Work> cages = List.of();
        boolean held = !Elsewhere.isAway(one) && (Root.has(one, RootRestriction.MOVE) || Root.has(one, RootRestriction.ABILITIES) || Freeze.isFrozen(one) || Slumber.isAsleep(one) || web(one, sl) != null);
        if (!held && one.tickCount % 5 != 0 && !HELD.containsKey(one.getUUID())) return;
        LivingEntity holder = SEALS.underOf(one, true);
        if (holder == null) {
            HELD.remove(one.getUUID());
            return;
        }
        if (!held) {
            cages = Works.near(sl, one.position(), 2, owner -> SEALS.binds(holder, owner));
            cages.removeIf(work -> !(work instanceof net.lukario.circleofinevitability.combat.Enclosure || work instanceof Cages || work instanceof Labyrinth) || !work.covers(one.position()) || work.reading().spares(one));
        }
        if (!held && cages.isEmpty()) {
            HELD.remove(one.getUUID());
            return;
        }
        if (HELD.merge(one.getUUID(), 1, Integer::sum) <= HOLDS) return;
        HELD.remove(one.getUUID());
        for (Works.Work cage : cages) cage.reading().except(one);
        Unbound.breakControl(one);
        Root.remove(one);
        Silence.lift(one);
        Freeze.thaw(one);
        if (Slumber.isAsleep(one)) Slumber.wake(one);
        for (BlockPos web = web(one, sl); web != null; web = web(one, sl)) sl.destroyBlock(web, false);
        FormsFx.slipsFree(Eyes.all(sl), one);
    }

    private static @Nullable BlockPos web(LivingEntity one, ServerLevel sl) {
        AABB body = one.getBoundingBox();
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(body.getMinPosition()), BlockPos.containing(body.getMaxPosition()))) if (sl.getBlockState(pos).is(Blocks.COBWEB)) return pos.immutable();
        return null;
    }

    /** Nobody breaks a seal of theirs. */
    static boolean keepsSeals(@Nullable LivingEntity owner) { return owner instanceof ServerPlayer player && SEALS.holds(player, 0); }

    // ---------- Door ----------

    private static final Set<String> SHUT = Set.of("door", "chest", "nether_portal", "end_portal");

    /** It stays shut for them. */
    static boolean refuses(ServerLevel sl, BlockPos pos, @Nullable Entity who) {
        if (!(who instanceof LivingEntity one)) return false;
        Openables.Thing thing = Openables.at(sl, pos, 0);
        if (thing == null || !SHUT.contains(thing.id()) || DOOR.over(one) == null) return false;
        refused(one, Authority.DOOR);
        return true;
    }

    /** Doors and gates open before your side by themselves, and shut behind it. */
    private static void doors(ServerPlayer one, ServerLevel sl) {
        if (one.isShiftKeyDown() || !god(DOOR, one)) return;
        Vec3 way = Spells.flatLook(one);
        for (BlockPos pos : BlockPos.betweenClosed(one.blockPosition().offset(-2, 0, -2), one.blockPosition().offset(2, 1, 2))) {
            BlockState state = sl.getBlockState(pos);
            if (!state.hasProperty(BlockStateProperties.OPEN) || state.getValue(BlockStateProperties.OPEN) || state.is(net.minecraft.tags.BlockTags.TRAPDOORS)) continue;
            Openables.Thing thing = Openables.at(sl, pos, 9);
            Vec3 to = Vec3.atBottomCenterOf(pos).subtract(one.position()).multiply(1, 0, 1);
            if (thing == null || !thing.id().equals("door") || to.length() > 1.9 || to.length() > .4 && to.normalize().dot(way) < .3) continue;
            BlockPos foot = Openables.foot(sl, pos);
            if (Openables.holds(sl, foot, one) || !Openables.swing(sl, foot, true)) continue;
            if (state.getBlock() instanceof DoorBlock) Openables.swing(sl, foot.above(), true);
            SWUNG.add(GlobalPos.of(sl.dimension(), foot));
        }
    }

    private static void shutsBehind(MinecraftServer server) {
        SWUNG.removeIf(door -> {
            ServerLevel sl = server.getLevel(door.dimension());
            if (sl == null || !sl.isLoaded(door.pos())) return true;
            BlockState state = sl.getBlockState(door.pos());
            if (!state.hasProperty(BlockStateProperties.OPEN) || !state.getValue(BlockStateProperties.OPEN)) return true;
            Vec3 at = Vec3.atBottomCenterOf(door.pos());
            if (!sl.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(2.4), one -> one instanceof Player || one.getBoundingBox().intersects(new AABB(door.pos()))).isEmpty()) return false;
            Openables.swing(sl, door.pos(), false);
            if (state.getBlock() instanceof DoorBlock) Openables.swing(sl, door.pos().above(), false);
            return true;
        });
    }

    /** A spawner in reach of a Door is silent. */
    static boolean silent(ServerLevel sl, Vec3 at, EntitySpawnReason reason) {
        if (!EntitySpawnReason.isSpawner(reason)) return false;
        for (ServerPlayer player : sl.players()) if (DOOR.holds(player) && player.position().distanceTo(at) <= DOOR.reach(player)) return true;
        return false;
    }

    /** A summoning is a door too: what an enemy calls is gone before it has come. */
    static void joins(Mob mob, ServerLevel sl) {
        boolean any = false;
        for (ServerPlayer player : sl.players()) any |= DOOR.holds(player);
        if (!any) return;
        Later.run(sl, 1, () -> {
            UUID id = mob instanceof Vex vex && vex.getOwner() != null ? vex.getOwner().getUUID() : DeclaredDead.masterOf(mob);
            if (id == null || mob.tickCount >= 40 || !(sl.getEntity(id) instanceof LivingEntity master) || DOOR.over(master, mob.position()) == null) return;
            mob.discard();
            refused(master, Authority.DOOR);
        });
    }

    // ---------- Concealment ----------

    static final String STARS = "✦✦✦✦✦";

    static boolean isNameless(Player player) { return Config.doorHidesNames && CONCEALMENT.holds(player); }

    /** The text with every such name turned into stars. 'writer' is heard by whoever it names. */
    public static String written(String text, @Nullable Entity writer, MinecraftServer server) {
        if (!Config.doorHidesNames || text.isBlank()) return text;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            String name = player.getGameProfile().name();
            if (name.length() < 2 || !text.toLowerCase(java.util.Locale.ROOT).contains(name.toLowerCase(java.util.Locale.ROOT)) || !isNameless(player)) continue;
            text = text.replaceAll("(?i)" + java.util.regex.Pattern.quote(name), STARS);
            if (writer instanceof LivingEntity who && who != player && !Spells.isFriend(player, who)) hears(player, who);
        }
        return text;
    }

    /** Whoever tries to write your name is seen. */
    private static void hears(ServerPlayer player, LivingEntity who) {
        if (who.level() == player.level()) EntitySight.show(player, who, HEARD);
        Travels.pins(player, who, who.getName().getString(), HEARD);
        Spells.tell(player, Component.literal(who.getName().getString() + " tried to write your name, at " + who.blockPosition().toShortString() + ". For 30 seconds a Traveler's Door leads there."));
        ConcealmentFx.unspeakable(Eyes.only(player), who);
    }

    private static void concealment(ServerPlayer player, ServerLevel sl) {
        for (LivingEntity one : CONCEALMENT.bound(player, sl)) {
            boolean hidden = one.isInvisible() || Burial.isBuried(one) || HiddenBody.isHidden(one) || Phase.isPhased(one) || Unnoticed.isUnnoticed(one) || Concealment.isHidden(one) || Transformed.isTransformed(one);
            if (!hidden) continue;
            Unnoticed.end(one);
            Concealment.reveal(one);
            if (one instanceof Player && Transformed.isTransformed(one) && !Silence.isSilenced(one)) Transformed.end(one);
            EntitySight.extend(player, one, 30);
        }
    }

    private static void names(ServerPlayer player) {
        boolean now = isNameless(player), before = UNNAMED.contains(player.getUUID());
        if (now) {
            UNNAMED.add(player.getUUID());
            FalseName.show(player, STARS, 60);
        } else UNNAMED.remove(player.getUUID());
        if (now == before) return;
        if (!now) FalseName.clear(player);
        player.refreshDisplayName();
        player.refreshTabListName();
    }

    // ---------- time ----------

    /** Every player: a friend stands under them as well. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        seals(player, sl);
        if (player.tickCount % 4 == 0) doors(player, sl);
        if (god(SPACE, player)) stopsShots(player, sl);
        if (player.tickCount % 20 == 0) names(player);
        if (!DoorPathway.PATHWAY.equals(Beyonders.pathwayOf(player))) {
            if (player.tickCount % 20 == 0) leaves(player);
            return;
        }
        if (player.tickCount % 10 == 0) {
            double hand = SPACE.holds(player) ? handReach(player) : 0;
            for (var what : List.of(Attributes.ENTITY_INTERACTION_RANGE, Attributes.BLOCK_INTERACTION_RANGE)) keeps(player, what, REACH, hand == 0 ? 0 : hand - player.getAttributeBaseValue(what), AttributeModifier.Operation.ADD_VALUE);
            keeps(player, Attributes.WAYPOINT_TRANSMIT_RANGE, UNMAPPED, POSITION.holds(player) ? -1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        }
        if (POSITION.holds(player)) position(player, sl);
        if (player.tickCount % 20 == 0 && CONCEALMENT.holds(player)) concealment(player, sl);
        if (player.tickCount % 40 == 0) begins(player);
    }

    private static void leaves(ServerPlayer player) {
        for (var what : List.of(Attributes.ENTITY_INTERACTION_RANGE, Attributes.BLOCK_INTERACTION_RANGE)) keeps(player, what, REACH, 0, AttributeModifier.Operation.ADD_VALUE);
        keeps(player, Attributes.WAYPOINT_TRANSMIT_RANGE, UNMAPPED, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** An authority is yours from now on. */
    private static void begins(ServerPlayer player) {
        List<String> had = Kept.chosenAll(player, "authorities"), now = new ArrayList<>();
        List<Authority> fresh = new ArrayList<>();
        for (Authority one : Authority.values()) if (of(one).isTheirs(player)) {
            now.add(one.id);
            if (!had.contains(one.id)) fresh.add(one);
        }
        if (now.equals(had)) return;
        Kept.chooseAll(player, "authorities", now);
        if (fresh.isEmpty() || !(player.level() instanceof ServerLevel sl)) return;
        for (int i = 0; i < fresh.size(); i++) {
            Authority one = fresh.get(i);
            Later.run(sl, 1 + i * 24, () -> { if (player.isAlive() && player.level() == sl) LocksFx.permissionBegins(Eyes.all(sl), player, one); });
        }
        Spells.tell(player, Component.literal((fresh.size() == 1 ? "The authority of " : "The authorities of ") + String.join(", ", fresh.stream().map(one -> one.title).toList()) + (fresh.size() == 1 ? " is" : " are")
                + " yours: nobody within " + Math.round(SPACE.reach(player)) + " blocks does it without your permission. /beyonder permission shows and switches them."));
    }

    static void serverTick(MinecraftServer server) {
        if (server.getTickCount() % 10 == 0 && !SWUNG.isEmpty()) shutsBehind(server);
        if (server.getTickCount() % 200 != 0) return;
        long now = server.overworld().getGameTime();
        REFUSED.values().removeIf(until -> until < now);
        HANGING.values().removeIf(until -> until < now - 20);
        TOUCHED.values().forEach(one -> one.values().removeIf(until -> until < now));
    }

    static void forget(UUID who) {
        TOUCHED.remove(who);
        HELD.remove(who);
        REFUSED.remove(who);
        UNNAMED.remove(who);
    }

    static void stops() {
        TOUCHED.clear();
        HELD.clear();
        REFUSED.clear();
        HANGING.clear();
        SHOTS.clear();
        SWUNG.clear();
        UNNAMED.clear();
    }
}
