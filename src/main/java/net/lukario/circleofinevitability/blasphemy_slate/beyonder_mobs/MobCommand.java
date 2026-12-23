package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.commands.Commands;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Commanding a Beyonder mob (docs/BEYONDER_MOBS.md, "Friends and the command menu"): its menu, the abilities it
 * casts when told to, and the locks that make it a training dummy.
 *
 * The menu: sneak + right-click the mob with an empty hand. Who may: its friend (MobFriends), and any player with
 * cheats (op) for any Beyonder mob, so a dummy can be set up without befriending it (a friend's spells leave it be).
 * The list holds every ability its Pathway and Sequence give it; picking one makes it cast it at what you are looking
 * at (else what it is fighting, else you if it is not your friend). The side panel holds the orders and locks
 * (SIDE below: one line each to add another).
 *
 * Locks (saved with the mob, also by /beyondermob lock; one more is one line in the Lock enum):
 *   Lock.MOVEMENT     it does not walk or fly (knockback still moves it)
 *   Lock.ATTACKS      it targets nothing, hits nothing and casts nothing on its own (ordered casts still go)
 *   Lock.FACING       it keeps looking the way it was locked (at you, when locked from the menu)
 *   Lock.FREE_CASTS   ordered casts cost nothing and ignore cooldowns
 *   Lock.UNKILLABLE   its health never drops below 1 (/kill and the void still kill it)
 *   Lock.AUTO_REFILL  AUTO_REFILL_DELAY after the last hit it refills health, spirituality and cooldowns
 * The ones marked 'dummy' are on for a dummy summon and for "lock all".
 *
 * Set target (Target in the menu, /beyondermob target): it fights that one until it dies or gets TARGET_RANGE away;
 * picked abilities and its repeat cast go at it. MobCommand.setTarget(mob, targetOrNull);  MobCommand.setTarget(mob)
 *
 * Repeat cast: it casts one ability at one target every few seconds, by itself (an order, so locks do not stop it).
 *
 *   MobCommand.lock(mob, Lock.MOVEMENT, true, facingPlayerOrNull);  MobCommand.locked(mob, Lock.ATTACKS)
 *   MobCommand.order(player, mob, ability)      // what the menu does: the line told to the player
 *   MobCommand.repeat(mob, ability, targetOrNull, everyTicks);  MobCommand.stopRepeat(mob);  MobCommand.repeating(mob)
 *   MobCommand.refill(mob, resetDamage)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class MobCommand {

    public static final String LIST_ID = "beyonder_mob_command";
    /** How far you can point at what it should cast at. */
    public static double AIM_RANGE = 48.0;

    /** Ticks after its last hit before Lock.AUTO_REFILL refills it. */
    public static int AUTO_REFILL_DELAY = 60;
    /** The repeat cast intervals the menu cycles through (ticks). */
    public static final int[] REPEAT_INTERVALS = {20, 40, 60, 100, 200};

    /**
     * The toggles saved with a commanded mob. key: its save key. word: its name in /beyondermob lock. dummy: on for a
     * dummy summon and for "lock all". Another toggle is one more line here; what it does goes where it acts.
     */
    public enum Lock {
        MOVEMENT("LockMove", "movement", "Lock movement", true,
                "It stays where it stands: no walking or flying (knockback still moves it)."),
        ATTACKS("LockAttacks", "attacks", "Lock attacks", true,
                "It targets nothing, hits nothing and casts nothing on its own. Abilities you pick here still go off."),
        FACING("LockFacing", "facing", "Lock facing", true,
                "It keeps looking one way. Locked from this menu, it turns to face you first."),
        FREE_CASTS("FreeCasts", "free_casts", "Free casts", false,
                "Abilities you pick here (and its repeat cast) cost it nothing and ignore its cooldowns."),
        UNKILLABLE("Unkillable", "unkillable", "Unkillable", true,
                "Its health never drops below 1, so no ability kills it. The stats panel still counts the full damage. /kill and the void still work."),
        AUTO_REFILL("AutoRefill", "auto_refill", "Auto-refill", true,
                "3 seconds after the last hit it refills its health, spirituality and cooldowns by itself. The damage count of its stats is kept.");

        public final String key, word, label, description;
        public final boolean dummy;

        Lock(String key, String word, String label, boolean dummy, String description) {
            this.key = key;
            this.word = word;
            this.label = label;
            this.dummy = dummy;
            this.description = description;
        }

        /** By its /beyondermob lock word, or null. */
        public static Lock byWord(String word) {
            for (Lock lock : values()) if (lock.word.equalsIgnoreCase(word)) return lock;
            return null;
        }
    }

    private static final String TAG = "circle_of_inevitability_mob_command";
    private static final String YAW = "Yaw", PITCH = "Pitch";
    private static final String HURT_AT = "HurtAt";
    private static final String REPEAT = "Repeat", REPEAT_TARGET = "RepeatTarget", REPEAT_EVERY = "RepeatEvery", REPEAT_NEXT = "RepeatNext";
    private static final Identifier STILL_ID = Physique.id("beyonder_mob_locked_still");
    private static final Identifier STILL_FLY_ID = Physique.id("beyonder_mob_locked_still_fly");

    private MobCommand() {}

    // =========================
    // Locks
    // =========================

    public static boolean locked(Entity mob, Lock lock) {
        CompoundTag tag = tag(mob);
        return tag != null && tag.getBooleanOr(lock.key, false);
    }

    public static boolean movementLocked(Entity mob) { return locked(mob, Lock.MOVEMENT); }
    public static boolean attacksLocked(Entity mob) { return locked(mob, Lock.ATTACKS); }

    /** Sets a lock. For FACING, 'faceToward' (may be null) is turned to first. */
    public static void lock(Mob mob, Lock lock, boolean on, Entity faceToward) {
        CompoundTag tag = orCreate(mob);
        tag.putBoolean(lock.key, on);
        if (lock == Lock.FACING && on) {
            if (faceToward != null && faceToward != mob) {
                Vec3 to = faceToward.getEyePosition().subtract(mob.getEyePosition());
                float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90f;
                float pitch = (float) -(Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
                tag.putFloat(YAW, Mth.wrapDegrees(yaw));
                tag.putFloat(PITCH, pitch);
            } else {
                tag.putFloat(YAW, mob.getYHeadRot());
                tag.putFloat(PITCH, mob.getXRot());
            }
        }
        if (lock == Lock.MOVEMENT) {
            mob.getNavigation().stop();
            if (!on) {
                Physique.remove(mob, Attributes.MOVEMENT_SPEED, STILL_ID);
                Physique.remove(mob, Attributes.FLYING_SPEED, STILL_FLY_ID);
            }
        }
        if (lock == Lock.ATTACKS && on) MobFriends.aim(mob, null);
        mob.setPersistenceRequired();
        tidy(mob);
    }

    public static boolean freeCasts(Entity mob) { return locked(mob, Lock.FREE_CASTS); }

    public static void setFreeCasts(Mob mob, boolean on) { lock(mob, Lock.FREE_CASTS, on, null); }

    /** Every lock off, and no repeat cast. */
    public static void unlockAll(Mob mob) {
        for (Lock lock : Lock.values()) lock(mob, lock, false, null);
        stopRepeat(mob);
    }

    /** Heals it to full, fills its spirituality and clears its cooldowns (and, if asked, the damage count of its stats). */
    public static void refill(Mob mob, boolean resetDamage) {
        mob.setHealth(mob.getMaxHealth());
        MobSpirituality.fill(mob);
        MobCasting.clearCooldowns(mob);
        if (resetDamage) MobStats.resetDamage(mob);
    }

    // =========================
    // Its set target
    // =========================

    private static final String TARGET = "Target";
    /** Its set target is let go past this distance (or when it dies, or leaves the dimension). */
    public static double TARGET_RANGE = 64.0;

    /**
     * It fights 'target' (null: lets go) until it dies or gets away: abilities picked in the menu and its repeat cast
     * go at it too. With its attacks locked it only aims there. A friend never takes one on its friend's side.
     * False if it cannot have that target.
     */
    public static boolean setTarget(Mob mob, LivingEntity target) {
        if (target == null) {
            CompoundTag tag = tag(mob);
            if (tag != null) tag.remove(TARGET);
            if (MobFriends.isFriendMob(mob)) MobFriends.attack(mob, null);
            if (!attacksLocked(mob)) MobFriends.aim(mob, null);
            tidy(mob);
            return true;
        }
        if (target == mob || !target.isAlive() || target.level() != mob.level()) return false;
        if (MobFriends.isFriendMob(mob) && MobFriends.onSideOf(mob, target)) return false;
        orCreate(mob).store(TARGET, UUIDUtil.CODEC, target.getUUID());
        mob.setPersistenceRequired();
        if (MobFriends.isFriendMob(mob)) MobFriends.attack(mob, target);
        if (!attacksLocked(mob)) MobFriends.aim(mob, target);
        return true;
    }

    /** Its set target while it is still there, else null (and it is let go). */
    public static LivingEntity setTarget(Mob mob) {
        CompoundTag tag = tag(mob);
        if (tag == null || !tag.contains(TARGET) || !(mob.level() instanceof ServerLevel sl)) return null;
        UUID id = tag.read(TARGET, UUIDUtil.CODEC).orElse(null);
        if (id != null && sl.getEntity(id) instanceof LivingEntity living && living.isAlive() && !living.isSpectator()
                && living.distanceToSqr(mob) <= TARGET_RANGE * TARGET_RANGE) return living;
        tag.remove(TARGET);
        tidy(mob);
        return null;
    }

    // =========================
    // Abilities it may not cast on its own
    // =========================

    private static final String OFF = "OwnCastsOff";

    /** False: it never casts this one on its own (orders and its repeat cast still can). */
    public static boolean castsOnItsOwn(Entity mob, MobAbility ability) {
        CompoundTag tag = tag(mob);
        return tag == null || !tag.getListOrEmpty(OFF).contains(net.minecraft.nbt.StringTag.valueOf(ability.id()));
    }

    public static void setCastsOnItsOwn(Mob mob, MobAbility ability, boolean on) {
        CompoundTag tag = orCreate(mob);
        net.minecraft.nbt.ListTag off = tag.getListOrEmpty(OFF);
        net.minecraft.nbt.StringTag id = net.minecraft.nbt.StringTag.valueOf(ability.id());
        off.remove(id);
        if (!on) off.add(id);
        if (off.isEmpty()) tag.remove(OFF);
        else tag.put(OFF, off);
        mob.setPersistenceRequired();
        tidy(mob);
    }

    // =========================
    // Repeat cast
    // =========================

    /** It casts 'ability' at 'target' (null: none, for self abilities) every 'every' ticks, from now on. */
    public static void repeat(Mob mob, MobAbility ability, LivingEntity target, int every) {
        CompoundTag tag = orCreate(mob);
        tag.putString(REPEAT, ability.id());
        if (target != null) tag.store(REPEAT_TARGET, UUIDUtil.CODEC, target.getUUID());
        else tag.remove(REPEAT_TARGET);
        tag.putInt(REPEAT_EVERY, Math.max(1, every));
        tag.putLong(REPEAT_NEXT, mob.level().getGameTime());
        mob.setPersistenceRequired();
    }

    public static void stopRepeat(Mob mob) {
        CompoundTag tag = tag(mob);
        if (tag == null) return;
        tag.remove(REPEAT);
        tag.remove(REPEAT_TARGET);
        tag.remove(REPEAT_NEXT);
        tidy(mob);
    }

    /** The ability it repeats, or null. */
    public static MobAbility repeating(Entity mob) {
        CompoundTag tag = tag(mob);
        return tag == null || !tag.contains(REPEAT) ? null : MobAbilities.byId(tag.getStringOr(REPEAT, ""));
    }

    /** Ticks between its repeat casts (the menu's choice, also while it repeats nothing). */
    public static int repeatEvery(Entity mob) {
        CompoundTag tag = tag(mob);
        return tag == null ? REPEAT_INTERVALS[2] : Math.max(1, tag.getIntOr(REPEAT_EVERY, REPEAT_INTERVALS[2]));
    }

    /** The next interval of REPEAT_INTERVALS (the menu's button). */
    public static void cycleRepeatEvery(Mob mob) {
        int now = repeatEvery(mob), next = REPEAT_INTERVALS[0];
        for (int i = 0; i < REPEAT_INTERVALS.length; i++) {
            if (REPEAT_INTERVALS[i] == now) next = REPEAT_INTERVALS[(i + 1) % REPEAT_INTERVALS.length];
        }
        orCreate(mob).putInt(REPEAT_EVERY, next);
        tidy(mob);
    }

    /** What its repeat cast aims at, or null. */
    public static LivingEntity repeatTarget(Mob mob) {
        CompoundTag tag = tag(mob);
        if (tag == null || !(mob.level() instanceof ServerLevel sl)) return null;
        UUID id = tag.read(REPEAT_TARGET, UUIDUtil.CODEC).orElse(null);
        return id != null && sl.getEntity(id) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    /** One repeat cast when it is due. True if it went off. */
    private static boolean repeatTick(Mob mob, ServerLevel sl, CompoundTag tag) {
        long now = sl.getGameTime();
        if (now < tag.getLongOr(REPEAT_NEXT, 0L)) return false;
        MobAbility ability = repeating(mob);
        if (ability == null) {
            stopRepeat(mob);
            return false;
        }
        LivingEntity target = repeatTarget(mob);
        boolean wentOff;
        if (ability.range() > 0 && target == null) wentOff = false;
        else if (freeCasts(mob)) wentOff = MobCasting.forceCast(mob, ability, target, sl) == MobCasting.Refusal.NONE;
        else wentOff = MobCasting.whyNot(mob, ability) == MobCasting.Refusal.NONE && MobCasting.inReach(mob, ability, target)
                    && MobCasting.orderedCast(mob, ability, target, sl);
        tag.putLong(REPEAT_NEXT, now + (wentOff ? repeatEvery(mob) : 5));      // not yet: it tries again soon
        return wentOff;
    }

    // =========================
    // Who may command it
    // =========================

    /** Its friend, or a player with cheats for any Beyonder mob. */
    public static boolean mayCommand(ServerPlayer player, Mob mob) {
        if (MobFriends.isFriendOf(mob, player)) return true;
        return BeyonderMobs.isBeyonder(mob) && Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(player.createCommandSourceStack());
    }

    // =========================
    // Casting on order
    // =========================

    /** Its set target (Target in the menu), else what the player points at within AIM_RANGE, else what it is fighting, else the player (when not its friend). */
    public static LivingEntity targetFor(ServerPlayer player, Mob mob) {
        ServerLevel sl = player.level();
        LivingEntity set = setTarget(mob);
        if (set != null) return set;                                        // the target picked in its menu
        LivingEntity aimed = Spells.aimLiving(player, sl, AIM_RANGE, false, other -> other != mob);
        if (aimed != null) return aimed;
        LivingEntity fighting = MobSpells.fightTarget(mob);
        if (fighting != null) return fighting;
        return MobFriends.isFriendOf(mob, player) ? null : player;
    }

    /** For a helping ability (MobAbility.support): what the player points at within AIM_RANGE, else the player. */
    public static LivingEntity allyFor(ServerPlayer player, Mob mob) {
        LivingEntity aimed = Spells.aimLiving(player, player.level(), AIM_RANGE, false, other -> other != mob);
        return aimed != null ? aimed : player;
    }

    /** Where the menu sends this ability: allyFor for a helping one, else targetFor. */
    public static LivingEntity targetFor(ServerPlayer player, Mob mob, MobAbility ability) {
        return ability.isSupport() ? allyFor(player, mob) : targetFor(player, mob);
    }

    /** It casts the ability at targetFor(player, mob, ability). Returns the line to tell the player. */
    public static Component order(ServerPlayer player, Mob mob, MobAbility ability) {
        ServerLevel sl = player.level();
        String name = mob.getDisplayName().getString();
        if (!mob.isAlive() || mob.level() != sl) return Component.literal(name + " is not here.");
        LivingEntity target = targetFor(player, mob, ability);
        if (ability.range() > 0 && target == null) return Component.literal("Look at something for " + name + " to aim " + ability.name() + " at.");
        if (freeCasts(mob)) {
            MobCasting.Refusal why = MobCasting.forceCast(mob, ability, target, sl);
            if (why == MobCasting.Refusal.NONE) return cast(mob, ability, target);
            return Component.literal(ability.name() + " was not cast: "
                    + (why == null ? "it refused (no room, or nothing it can do there)" : why.words()) + ".");
        }
        MobCasting.Refusal why = MobCasting.whyNot(mob, ability);
        if (why != MobCasting.Refusal.NONE) return Component.literal(ability.name() + " was not cast: " + why.words() + ".");
        if (!MobCasting.inReach(mob, ability, target)) {
            return Component.literal(ability.name() + " was not cast: the target is "
                    + (target != null && mob.distanceTo(target) > ability.range() ? "too far (" + Math.round(ability.range()) + " blocks)" : "out of its sight") + ".");
        }
        if (!MobCasting.orderedCast(mob, ability, target, sl)) return Component.literal(ability.name() + " was not cast: it refused (no room, or nothing it can do there).");
        return cast(mob, ability, target);
    }

    private static Component cast(Mob mob, MobAbility ability, LivingEntity target) {
        // A friend keeps fighting what it was told to hit (unless its attacks are locked).
        if (target != null && !ability.isSupport() && !attacksLocked(mob) && MobFriends.isFriendMob(mob) && !MobFriends.onSideOf(mob, target)) MobFriends.aim(mob, target);
        String on = target == null || ability.range() <= 0 && !ability.isSupport() ? "" : ability.isSupport() ? " on " : " at ";
        return Component.literal(mob.getDisplayName().getString() + " casts " + ability.name()
                + (on.isEmpty() ? "." : on + (target == mob ? "itself" : target.getDisplayName().getString()) + "."));
    }

    // =========================
    // The menu
    // =========================

    /** One button of a side panel. marked: drawn highlighted (an order or toggle that is on). */
    private record Side(java.util.function.Function<Mob, String> name, java.util.function.Function<Mob, String> detail,
                        String description, java.util.function.Predicate<Mob> shown, java.util.function.Predicate<Mob> marked, Press press) {}

    @FunctionalInterface
    private interface Press {
        /** True: the menu opens again (to show the change). */
        boolean run(ServerPlayer player, Mob mob);
    }

    private static String onOff(boolean on) { return on ? "ON" : "off"; }

    private static Side orderButton(MobFriends.Order order) {
        return new Side(mob -> order.label, mob -> MobFriends.order(mob) == order ? "current" : "", order.description,
                MobFriends::isFriendMob, mob -> MobFriends.isFriendMob(mob) && MobFriends.order(mob) == order,
                (player, mob) -> { MobFriends.setOrder(mob, order); return true; });
    }

    /** The main menu's side panel, top to bottom. One line here adds a button. */
    private static final List<Side> SIDE = List.of(
            orderButton(MobFriends.Order.FOLLOW),
            orderButton(MobFriends.Order.GUARD),
            orderButton(MobFriends.Order.STAY),
            new Side(mob -> "Target", mob -> setTarget(mob) == null ? "none set" : setTarget(mob).getDisplayName().getString(),
                    "Pick who it fights: what you look at, you, or anything near it. Abilities you pick here and its repeat cast go at it too.",
                    mob -> true, mob -> setTarget(mob) != null,
                    (player, mob) -> { openTarget(player, mob); return false; }),
            new Side(mob -> "Repeat cast", mob -> {
                        MobAbility repeat = repeating(mob);
                        return repeat == null ? "off" : repeat.name() + ", every " + MobStats.secs(repeatEvery(mob));
                    },
                    "Pick an ability and it casts it by itself every few seconds, at what you looked at (else at you). For testing your defenses.",
                    mob -> true, mob -> repeating(mob) != null,
                    (player, mob) -> { openRepeat(player, mob); return false; }),
            new Side(mob -> "Pathway & Sequence", mob -> BeyonderMobs.isBeyonder(mob)
                            ? "Seq " + BeyonderMobs.sequence(mob) + " " + BeyonderMobs.pathway(mob) : "none",
                    "Make it a Beyonder of another Pathway, or a stronger or weaker Sequence.",
                    mob -> true, mob -> false,
                    (player, mob) -> { openPathway(player, mob); return false; }),
            new Side(mob -> "Settings", MobCommand::settingsSummary,
                    "Its locks and dummy settings: movement, attacks, facing, free casts, unkillable, auto-refill.",
                    mob -> true, mob -> false,
                    (player, mob) -> { openSettings(player, mob); return false; }),
            new Side(mob -> "Show stats", mob -> onOff(MobStats.shown(mob)),
                    "A live panel on your HUD while you look at it: health, spirituality, the last hits and what dealt them, damage per ability, its target, locks, cooldowns and effects.",
                    mob -> true, MobStats::shown,
                    (player, mob) -> { MobStats.show(mob, !MobStats.shown(mob)); return true; }),
            new Side(mob -> "Refill", mob -> "heal, spirit, cooldowns",
                    "Heals it to full, fills its spirituality, clears its cooldowns and the damage count of its stats.",
                    mob -> true, mob -> false,
                    (player, mob) -> { refill(mob, true); return true; }),
            new Side(mob -> "Send away", mob -> "end the friendship",
                    "It stops being your friend: a hostile mob is hostile again.", MobFriends::isFriendMob, mob -> false,
                    (player, mob) -> {
                        MobFriends.unfriend(mob);
                        player.sendOverlayMessage(Component.literal(mob.getDisplayName().getString() + " is no longer your friend."));
                        return false;
                    }));

    private static String settingsSummary(Mob mob) {
        int on = 0;
        for (Lock lock : Lock.values()) if (locked(mob, lock)) on++;
        return on == 0 ? "all off" : on + " on";
    }

    private static void addSide(AbilityList list, List<Side> buttons, Mob mob) {
        for (Side button : buttons) {
            list.sideRow("", button.name().apply(mob), button.detail().apply(mob))
                    .sideDescription(button.description()).sideMarked(button.marked().test(mob));
        }
    }

    private static List<Side> shown(List<Side> buttons, Mob mob) {
        List<Side> result = new ArrayList<>();
        for (Side button : buttons) if (button.shown().test(mob)) result.add(button);
        return result;
    }

    private static void pressSide(ServerPlayer player, Mob mob, List<Side> side, int index, Runnable reopen) {
        if (!mob.isAlive() || !mayCommand(player, mob)) return;
        if (side.get(index).press().run(player, mob) && mob.isAlive()) reopen.run();
    }

    private static String hint(Mob mob) {
        return "Health " + Math.round(mob.getHealth()) + "/" + Math.round(mob.getMaxHealth()) + ". "
                + (BeyonderMobs.isBeyonder(mob) ? "Spirituality " + Math.round(MobSpirituality.get(mob)) + "/" + Math.round(MobSpirituality.max(mob)) + ". " : "");
    }

    public static void openMenu(ServerPlayer player, Mob mob) {
        List<MobAbility> abilities = MobAbilities.knownBy(mob);
        List<Side> side = shown(SIDE, mob);
        AbilityList list = AbilityList.create(LIST_ID).title(mob.getDisplayName().getString())
                .hint(abilities.isEmpty() ? hint(mob) + "It has no abilities." : "Click: cast at your aim.  Right-click: on its own on/off");
        for (MobAbility ability : abilities) {
            boolean own = castsOnItsOwn(mob, ability);
            list.row(icon(ability), ability.name(), (own ? "" : "OFF on its own - ") + detail(mob, ability))
                    .description(description(player, ability) + (own ? "" : "\nIt does not cast this on its own (right-click to allow it again)."));
        }
        list.side("Orders");
        addSide(list, side, mob);
        list.onPick((p, picks) -> {
            if (picks.isEmpty() || !mob.isAlive() || !mayCommand(p, mob)) return;
            p.sendOverlayMessage(order(p, mob, abilities.get(picks.getFirst())));
        });
        list.onAltPick((p, index) -> {
            if (!mob.isAlive() || !mayCommand(p, mob)) return;
            MobAbility ability = abilities.get(index);
            boolean own = !castsOnItsOwn(mob, ability);
            setCastsOnItsOwn(mob, ability, own);
            p.sendOverlayMessage(Component.literal(mob.getDisplayName().getString() + (own ? " may cast " : " no longer casts ")
                    + ability.name() + " on its own."));
            openMenu(p, mob);
        });
        list.onSidePick((p, index) -> pressSide(p, mob, side, index, () -> openMenu(p, mob)));
        list.open(player);
    }

    /** Its Pathway (the rows) and Sequence (the side panel). */
    public static void openPathway(ServerPlayer player, Mob mob) {
        List<String> pathways = new ArrayList<>(net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands.PATHWAYS);
        String current = BeyonderMobs.pathway(mob);
        int sequence = BeyonderMobs.isBeyonder(mob) ? BeyonderMobs.sequence(mob) : 9;
        AbilityList list = AbilityList.create(LIST_ID).title(mob.getDisplayName().getString() + ": Pathway & Sequence")
                .hint("Pick a Pathway (it stays Sequence " + sequence + ")");
        for (String pathway : pathways) {
            int count = 0;
            for (MobAbility ability : MobAbilities.of(pathway)) if (sequence <= ability.sequence()) count++;
            list.row("", pathway, count + " abilit" + (count == 1 ? "y" : "ies") + " at Sequence " + sequence)
                    .description("Makes it a Sequence " + sequence + " " + pathway + " Beyonder: its health, damage, name and abilities change with it.")
                    .marked(pathway.equals(current));
        }
        List<Side> side = List.of(
                new Side(m -> "Stronger", m -> "to Sequence " + Math.max(0, seq(m) - 1),
                        "One Sequence stronger (lower number), same Pathway.", m -> BeyonderMobs.isBeyonder(m), m -> false,
                        (p, m) -> { BeyonderMobs.make(m, BeyonderMobs.pathway(m), Math.max(0, seq(m) - 1)); return true; }),
                new Side(m -> "Weaker", m -> "to Sequence " + Math.min(9, seq(m) + 1),
                        "One Sequence weaker (higher number), same Pathway.", m -> BeyonderMobs.isBeyonder(m), m -> false,
                        (p, m) -> { BeyonderMobs.make(m, BeyonderMobs.pathway(m), Math.min(9, seq(m) + 1)); return true; }),
                new Side(m -> "Back", m -> "to its abilities", "The abilities and orders again.", m -> true, m -> false,
                        (p, m) -> { openMenu(p, m); return false; }));
        List<Side> shownSide = shown(side, mob);
        list.side("Sequence " + (BeyonderMobs.isBeyonder(mob) ? sequence : "-"));
        addSide(list, shownSide, mob);
        list.onPick((p, picks) -> {
            if (picks.isEmpty() || !mob.isAlive() || !mayCommand(p, mob)) return;
            String pathway = pathways.get(picks.getFirst());
            if (BeyonderMobs.make(mob, pathway, sequence)) {
                stopRepeat(mob);
                p.sendOverlayMessage(Component.literal(mob.getDisplayName().getString() + " is a Sequence " + sequence + " " + pathway + " Beyonder now."));
            }
            if (mob.isAlive()) openPathway(p, mob);
        });
        list.onSidePick((p, index) -> pressSide(p, mob, shownSide, index, () -> openPathway(p, mob)));
        list.open(player);
    }

    private static int seq(Mob mob) {
        return BeyonderMobs.isBeyonder(mob) ? BeyonderMobs.sequence(mob) : 9;
    }

    /**
     * Every friend of this player (/beyondermob friends, or the Friends list key): click one for its menu from afar;
     * the side panel orders them all. 'aimed' is what the player looked at as it opened (Attack).
     */
    public static void openFriends(ServerPlayer player) {
        List<Mob> friends = MobFriends.of(player);
        LivingEntity aimed = aimLoosely(player, other -> !MobFriends.isFriendOf(other, player));
        AbilityList list = AbilityList.create(LIST_ID).title("Your friends (" + friends.size() + "/" + MobFriends.MAX_FRIENDS + ")")
                .hint(friends.isEmpty() ? "No friends around. /beyondermob friend <mob> makes one." : "Click one to command it from here.");
        for (Mob mob : friends) {
            String where = mob.level() != player.level() ? "in another dimension" : Math.round(mob.distanceTo(player)) + " blocks";
            list.row("", mob.getDisplayName().getString(),
                    "❤ " + Math.round(mob.getHealth()) + "/" + Math.round(mob.getMaxHealth()) + " - " + where + " - " + MobFriends.order(mob).label)
                    .description("Opens its command menu.");
        }
        List<FriendsButton> side = new ArrayList<>();
        if (aimed != null) {
            side.add(new FriendsButton("Attack", aimed.getDisplayName().getString(),
                    "They all go after what you were looking at when you opened this, until it dies or gets away.",
                    (p, mob) -> setTarget(mob, aimed)));
        }
        for (MobFriends.Order order : MobFriends.Order.values()) {
            side.add(new FriendsButton("All " + order.label.toLowerCase(Locale.ROOT), "", order.description,
                    (p, mob) -> { MobFriends.setOrder(mob, order); return true; }));
        }
        side.add(new FriendsButton("Call to me", "", "They all appear next to you (those in your dimension).", (p, mob) -> MobFriends.callTo(mob, p)));
        list.side("All of them");
        for (FriendsButton button : side) list.sideRow("", button.name(), button.detail()).sideDescription(button.description());
        list.onPick((p, picks) -> {
            if (picks.isEmpty()) return;
            Mob mob = friends.get(picks.getFirst());
            if (mob.isAlive() && mayCommand(p, mob)) openMenu(p, mob);
        });
        list.onSidePick((p, index) -> {
            int done = 0;
            for (Mob mob : friends) if (mob.isAlive() && MobFriends.isFriendOf(mob, p) && side.get(index).press().test(p, mob)) done++;
            p.sendOverlayMessage(Component.literal(side.get(index).name() + ": " + done + " of " + friends.size() + " friend(s)."));
        });
        list.open(player);
    }

    /** How far off the crosshair (degrees) a far creature still counts as looked at, when none is under it. */
    public static double AIM_SLACK_DEGREES = 6.0;

    /** What the player looks at: under the crosshair, else the one nearest to it within AIM_SLACK_DEGREES (in sight). */
    public static LivingEntity aimLoosely(ServerPlayer player, java.util.function.Predicate<LivingEntity> allowed) {
        LivingEntity exact = Spells.aimLiving(player, player.level(), AIM_RANGE, false, allowed);
        if (exact != null) return exact;
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        double best = Math.cos(Math.toRadians(AIM_SLACK_DEGREES));
        LivingEntity found = null;
        for (LivingEntity other : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(AIM_RANGE),
                e -> e != player && e.isAlive() && !e.isSpectator() && allowed.test(e))) {
            Vec3 to = other.getBoundingBox().getCenter().subtract(eye);
            if (to.lengthSqr() > AIM_RANGE * AIM_RANGE) continue;
            double cos = to.normalize().dot(look);
            if (cos > best && player.hasLineOfSight(other)) {
                best = cos;
                found = other;
            }
        }
        return found;
    }

    private record FriendsButton(String name, String detail, String description, java.util.function.BiPredicate<ServerPlayer, Mob> press) {}

    /** How far around the mob the target list looks. */
    public static double TARGET_LIST_RANGE = 32.0;
    /** The most creatures the target list shows (the nearest). */
    public static int TARGET_LIST_SIZE = 40;

    /** Pick its target: what you look at, you, or a creature near it (nearest first); the side panel lets go. */
    public static void openTarget(ServerPlayer player, Mob mob) {
        List<LivingEntity> choices = new ArrayList<>();
        List<String> why = new ArrayList<>();
        LivingEntity aimed = aimLoosely(player, other -> other != mob);
        if (aimed != null) { choices.add(aimed); why.add("what you look at"); }
        if (!choices.contains(player)) { choices.add(player); why.add("you"); }
        List<LivingEntity> near = mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(TARGET_LIST_RANGE),
                e -> e != mob && e.isAlive() && !e.isSpectator() && !choices.contains(e));
        near.sort(java.util.Comparator.comparingDouble(mob::distanceToSqr));
        for (LivingEntity e : near.subList(0, Math.min(TARGET_LIST_SIZE, near.size()))) { choices.add(e); why.add(""); }

        LivingEntity current = setTarget(mob);
        boolean friend = MobFriends.isFriendMob(mob);
        AbilityList list = AbilityList.create(LIST_ID).title(mob.getDisplayName().getString() + ": target")
                .hint(attacksLocked(mob) ? "Attacks locked: it only aims its casts there" : "Pick who it fights");
        for (int i = 0; i < choices.size(); i++) {
            LivingEntity e = choices.get(i);
            boolean side = friend && MobFriends.onSideOf(mob, e);
            String detail = (why.get(i).isEmpty() ? "" : why.get(i) + " - ") + Math.round(mob.distanceTo(e)) + " blocks from it - ❤ "
                    + Math.round(e.getHealth()) + "/" + Math.round(e.getMaxHealth());
            list.row("", e.getDisplayName().getString(), side ? "on your side - " + detail : detail)
                    .description(side ? "A friend never fights its friend's side." : "It goes after this one until it dies or gets more than "
                            + Math.round(TARGET_RANGE) + " blocks away.")
                    .locked(side).marked(e == current);
        }
        List<Side> side = List.of(
                new Side(m -> "Clear", m -> setTarget(m) == null ? "none set" : "let " + setTarget(m).getDisplayName().getString() + " go",
                        "It stops going after its set target and chooses for itself again.", m -> true, m -> false,
                        (p, m) -> { setTarget(m, null); return true; }),
                new Side(m -> "Back", m -> "to its abilities", "The abilities and orders again.", m -> true, m -> false,
                        (p, m) -> { openMenu(p, m); return false; }));
        list.side("Target");
        addSide(list, side, mob);
        list.onPick((p, picks) -> {
            if (picks.isEmpty() || !mob.isAlive() || !mayCommand(p, mob)) return;
            LivingEntity target = choices.get(picks.getFirst());
            p.sendOverlayMessage(Component.literal(setTarget(mob, target)
                    ? mob.getDisplayName().getString() + " targets " + target.getDisplayName().getString() + "."
                    : mob.getDisplayName().getString() + " cannot target " + target.getDisplayName().getString() + "."));
            openMenu(p, mob);
        });
        list.onSidePick((p, index) -> pressSide(p, mob, side, index, () -> openTarget(p, mob)));
        list.open(player);
    }

    /** Its locks and dummy settings: one row per Lock, click to flip. */
    public static void openSettings(ServerPlayer player, Mob mob) {
        List<Lock> locks = List.of(Lock.values());
        AbilityList list = AbilityList.create(LIST_ID).title(mob.getDisplayName().getString() + ": settings")
                .hint("Click to turn on or off.   Esc: close");
        for (Lock lock : locks) {
            list.row("", lock.label, onOff(locked(mob, lock)) + (lock.dummy ? "" : "  (not part of a dummy)"))
                    .description(lock.description).marked(locked(mob, lock));
        }
        List<Side> side = List.of(
                new Side(m -> "Back", m -> "to its abilities", "The abilities and orders again.", m -> true, m -> false,
                        (p, m) -> { openMenu(p, m); return false; }),
                new Side(m -> "Make it a dummy", m -> "every dummy setting on",
                        "Turns on everything a dummy summon has: locked movement, attacks and facing (toward you), unkillable and auto-refill.",
                        m -> true, m -> false,
                        (p, m) -> { for (Lock lock : Lock.values()) if (lock.dummy) lock(m, lock, true, p); return true; }),
                new Side(m -> "All off", m -> "free it", "Turns every setting off and stops its repeat cast.", m -> true, m -> false,
                        (p, m) -> { unlockAll(m); return true; }));
        list.side("Settings");
        addSide(list, side, mob);
        list.onPick((p, picks) -> {
            if (picks.isEmpty() || !mob.isAlive() || !mayCommand(p, mob)) return;
            Lock lock = locks.get(picks.getFirst());
            lock(mob, lock, !locked(mob, lock), p);
            openSettings(p, mob);
        });
        list.onSidePick((p, index) -> pressSide(p, mob, side, index, () -> openSettings(p, mob)));
        list.open(player);
    }

    /** Pick the ability it repeats; the side panel sets how often, or stops it. */
    public static void openRepeat(ServerPlayer player, Mob mob) {
        List<MobAbility> abilities = MobAbilities.knownBy(mob);
        MobAbility current = repeating(mob);
        AbilityList list = AbilityList.create(LIST_ID).title(mob.getDisplayName().getString() + ": repeat cast")
                .hint("Pick one: cast every " + MobStats.secs(repeatEvery(mob)) + " at its target, else your aim");
        for (MobAbility ability : abilities) {
            list.row(icon(ability), ability.name(), detail(mob, ability)).description(description(player, ability))
                    .marked(current != null && current.id().equals(ability.id()));
        }
        List<Side> side = List.of(
                new Side(m -> "Every " + MobStats.secs(repeatEvery(m)), m -> "click for another",
                        "How often it casts. Its cooldowns and spirituality still apply unless Free casts is on in Settings.",
                        m -> true, m -> false,
                        (p, m) -> {
                            cycleRepeatEvery(m);
                            MobAbility repeat = repeating(m);
                            if (repeat != null) repeat(m, repeat, repeatTarget(m), repeatEvery(m));
                            return true;
                        }),
                new Side(m -> "Stop", m -> repeating(m) == null ? "nothing repeats" : "stop " + repeating(m).name(),
                        "It stops repeating.", m -> true, m -> false,
                        (p, m) -> { stopRepeat(m); return true; }),
                new Side(m -> "Back", m -> "to its abilities", "The abilities and orders again.", m -> true, m -> false,
                        (p, m) -> { openMenu(p, m); return false; }));
        list.side("Repeat");
        addSide(list, side, mob);
        list.onPick((p, picks) -> {
            if (picks.isEmpty() || !mob.isAlive() || !mayCommand(p, mob)) return;
            MobAbility ability = abilities.get(picks.getFirst());
            LivingEntity target = ability.isSupport() ? allyFor(p, mob) : setTarget(mob);
            if (target == null) target = Spells.aimLiving(p, p.level(), AIM_RANGE, false, other -> other != mob);
            if (target == null && !MobFriends.isFriendOf(mob, p)) target = p;
            if (ability.range() > 0 && target == null) {
                p.sendOverlayMessage(Component.literal("Look at something for " + mob.getDisplayName().getString() + " to aim " + ability.name() + " at."));
                return;
            }
            repeat(mob, ability, target, repeatEvery(mob));
            p.sendOverlayMessage(Component.literal(mob.getDisplayName().getString() + " casts " + ability.name()
                    + (target == null || ability.range() <= 0 && !ability.isSupport() ? "" : (ability.isSupport() ? " on " : " at ") + target.getDisplayName().getString())
                    + " every " + MobStats.secs(repeatEvery(mob)) + "."));
        });
        list.onSidePick((p, index) -> pressSide(p, mob, side, index, () -> openRepeat(p, mob)));
        list.open(player);
    }

    private static String detail(Mob mob, MobAbility ability) {
        StringBuilder text = new StringBuilder("Seq " + ability.sequence() + " - " + Math.round(ability.cost(mob)) + " spirituality");
        if (ability.range() > 0) text.append(" - ").append(Math.round(ability.range())).append(" blocks");
        int left = MobCasting.cooldownLeft(mob, ability);
        if (left > 0) text.append(" - ready in ").append(MobStats.secs(left));
        else if (!MobSpirituality.has(mob, ability.cost(mob))) text.append(" - not enough spirituality");
        return text.toString();
    }

    private static String description(ServerPlayer player, MobAbility ability) {
        String help = ability.isSupport() ? "\nHelps: picked here it goes on what you look at, else on you." : "";
        if (!ability.description().isEmpty()) return ability.description() + help;
        return playerDescription(player, ability) + help;
    }

    private static String playerDescription(ServerPlayer player, MobAbility ability) {
        if (!ability.entry().isEmpty()) {
            AbilityWheel wheel = AbilityCatalog.wheelFor(ability.pathway(), ability.entry());
            AbilityWheel.Entry entry = wheel == null ? null : wheel.entry(ability.entry());
            if (entry != null && !entry.description(player).isEmpty()) return entry.description(player);
        }
        var guide = AbilityGuide.PATHWAYS.get(ability.pathway());
        if (guide != null) {
            for (AbilityGuide.Card card : guide.get().cards()) {
                if (card.name().equalsIgnoreCase(ability.name()) && !card.summary().isEmpty()) return card.summary();
            }
        }
        return "A Sequence " + ability.sequence() + " ability of the " + ability.pathway() + " Pathway"
                + (ability.range() > 0 ? ", cast at what you are looking at." : ", cast on or around itself.");
    }

    /** Its wheel entry's icon, else its key's ability_menus icon, if the mod has that picture ("" = none). */
    private static String icon(MobAbility ability) {
        String icon = null;
        if (!ability.entry().isEmpty()) {
            AbilityWheel wheel = AbilityCatalog.wheelFor(ability.pathway(), ability.entry());
            AbilityWheel.Entry entry = wheel == null ? null : wheel.entry(ability.entry());
            if (entry != null) icon = entry.icon();
        }
        if (icon == null) {
            String slug = net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames.slug(ability.pathway());
            icon = "ability_menus/" + slug + "/" + ability.name().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        }
        String path = "/assets/" + CircleOfInevitability.MOD_ID + "/textures/gui/" + icon + ".png";
        return !icon.contains(":") && MobCommand.class.getResource(path) != null ? icon : "";
    }

    // =========================
    // Internals
    // =========================

    private static CompoundTag tag(Entity entity) {
        if (entity == null) return null;
        CompoundTag data = entity.getPersistentData();
        return data.contains(TAG) ? data.getCompoundOrEmpty(TAG) : null;
    }

    private static CompoundTag orCreate(Entity entity) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(TAG)) data.put(TAG, new CompoundTag());
        return data.getCompoundOrEmpty(TAG);
    }

    /** Drops the tag once nothing is on. */
    private static void tidy(Entity entity) {
        CompoundTag tag = tag(entity);
        if (tag == null) return;
        for (Lock lock : Lock.values()) if (tag.getBooleanOr(lock.key, false)) return;
        if (tag.contains(REPEAT) || tag.contains(OFF) || tag.contains(TARGET) || tag.getIntOr(REPEAT_EVERY, REPEAT_INTERVALS[2]) != REPEAT_INTERVALS[2]) return;
        entity.getPersistentData().remove(TAG);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onMobCommandTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        CompoundTag tag = tag(mob);
        if (tag == null) return;
        if (tag.getBooleanOr(Lock.MOVEMENT.key, false)) {
            Physique.keep(mob, Attributes.MOVEMENT_SPEED, STILL_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
            Physique.keep(mob, Attributes.FLYING_SPEED, STILL_FLY_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
            mob.getNavigation().stop();
            mob.setXxa(0f);
            mob.setZza(0f);
            mob.setYya(0f);
            mob.setJumping(false);
            if (mob.isNoGravity() || !mob.onGround()) {          // a flyer hangs where it is (falling still falls)
                Vec3 motion = mob.getDeltaMovement();
                if (mob.hurtTime == 0) mob.setDeltaMovement(motion.x * 0.5, mob.isNoGravity() ? 0 : motion.y, motion.z * 0.5);
            }
        }
        if (tag.getBooleanOr(Lock.ATTACKS.key, false) && mob.getTarget() != null) MobFriends.aim(mob, null);
        if (tag.contains(TARGET) && !tag.getBooleanOr(Lock.ATTACKS.key, false) && (mob.tickCount + mob.getId()) % 10 == 0) {
            LivingEntity set = setTarget(mob);
            if (set != null && mob.getTarget() != set) MobFriends.aim(mob, set);
        }
        if (tag.getBooleanOr(Lock.AUTO_REFILL.key, false) && mob.level() instanceof ServerLevel sl
                && sl.getGameTime() - tag.getLongOr(HURT_AT, 0L) >= AUTO_REFILL_DELAY && needsRefill(mob)) {
            refill(mob, false);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 6, 0.3, 0.4, 0.3, 0.0);
        }
        if (tag.contains(REPEAT) && mob.level() instanceof ServerLevel sl) repeatTick(mob, sl, tag);
        if (tag.getBooleanOr(Lock.FACING.key, false)) {
            face(mob, tag);
            FACING_NOW.add(mob);                                             // again once its AI has looked around
        }
    }

    private static final java.util.Set<Mob> FACING_NOW = new java.util.LinkedHashSet<>();

    private static void face(Mob mob, CompoundTag tag) {
        float yaw = tag.getFloatOr(YAW, mob.getYRot());
        float pitch = tag.getFloatOr(PITCH, 0f);
        mob.setYRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setXRot(pitch);
        mob.yRotO = yaw;
        mob.yHeadRotO = yaw;
        mob.yBodyRotO = yaw;
        mob.xRotO = pitch;
        Vec3 ahead = mob.getEyePosition().add(Vec3.directionFromRotation(pitch, yaw).scale(8));
        mob.getLookControl().setLookAt(ahead.x, ahead.y, ahead.z, 360f, 360f);
    }

    // Facing locked: its look goals (a player nearby) turn its head during its tick; turn it back after.
    @SubscribeEvent
    public static void onFacingLockedPostTick(net.minecraftforge.event.TickEvent.LevelTickEvent.Post event) {
        if (FACING_NOW.isEmpty() || event.level().isClientSide()) return;
        for (Mob mob : FACING_NOW) {
            CompoundTag tag = tag(mob);
            if (mob.isAlive() && mob.level() == event.level() && tag != null && tag.getBooleanOr(Lock.FACING.key, false)) face(mob, tag);
        }
        FACING_NOW.removeIf(mob -> mob.level() == event.level() || !mob.isAlive());
    }

    private static boolean needsRefill(Mob mob) {
        if (mob.getHealth() < mob.getMaxHealth()) return true;
        if (BeyonderMobs.isBeyonder(mob) && MobSpirituality.get(mob) < MobSpirituality.max(mob)) return true;
        if (!BeyonderMobs.isBeyonder(mob)) return false;
        for (MobAbility ability : MobAbilities.knownBy(mob)) if (MobCasting.cooldownLeft(mob, ability) > 0) return true;
        return false;
    }

    // Auto-refill waits for the hits to stop.
    @SubscribeEvent
    public static void onCommandedMobHurt(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        CompoundTag tag = tag(mob);
        if (tag != null && tag.getBooleanOr(Lock.AUTO_REFILL.key, false)) tag.putLong(HURT_AT, mob.level().getGameTime());
    }

    // Unkillable: it stays at 1 health (but /kill and the void still kill it).
    @SubscribeEvent(priority = Priority.HIGHEST)                // before anything acts on its death (drops, characteristic)
    public static boolean onUnkillableMobDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || !locked(mob, Lock.UNKILLABLE)) return false;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        mob.setHealth(1f);
        CompoundTag tag = tag(mob);
        if (tag != null && tag.getBooleanOr(Lock.AUTO_REFILL.key, false)) tag.putLong(HURT_AT, mob.level().getGameTime());
        return true;
    }

    // Attacks locked: it picks no target at all...
    @SubscribeEvent
    public static boolean onLockedMobTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() == null || MobFriends.isAiming() || !(event.getEntity() instanceof Mob mob)) return false;
        if (attacksLocked(mob)) return true;
        LivingEntity set = setTarget(mob);                                   // ...and with a set target, no other
        return set != null && event.getNewTarget() != set;
    }

    @SubscribeEvent
    public static boolean onMobCommandInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND) return false;
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return false;
        if (!(event.getTarget() instanceof Mob mob) || !mayCommand(player, mob)) return false;
        openMenu(player, mob);
        return true;
    }
}
