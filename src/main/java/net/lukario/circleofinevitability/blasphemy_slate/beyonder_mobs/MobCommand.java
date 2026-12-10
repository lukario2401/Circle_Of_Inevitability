package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
 * Locks (saved with the mob, also by /beyondermob lock):
 *   Lock.MOVEMENT  it does not walk or fly (knockback still moves it)
 *   Lock.ATTACKS   it targets nothing, hits nothing and casts nothing on its own (ordered casts still go)
 *   Lock.FACING    it keeps looking the way it was locked (at you, when locked from the menu)
 *   free casts     ordered casts cost nothing and ignore cooldowns
 *
 *   MobCommand.lock(mob, Lock.MOVEMENT, true, facingPlayerOrNull);  MobCommand.locked(mob, Lock.ATTACKS)
 *   MobCommand.order(player, mob, ability)      // what the menu does: the line told to the player
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class MobCommand {

    public static final String LIST_ID = "beyonder_mob_command";
    /** How far you can point at what it should cast at. */
    public static double AIM_RANGE = 48.0;

    public enum Lock {
        MOVEMENT("LockMove", "Lock movement", "It stays where it stands: no walking or flying (knockback still moves it)."),
        ATTACKS("LockAttacks", "Lock attacks", "It targets nothing, hits nothing and casts nothing on its own. Abilities you pick here still go off."),
        FACING("LockFacing", "Lock facing", "It keeps looking one way. Locked from this menu, it turns to face you first.");

        public final String key, label, description;

        Lock(String key, String label, String description) {
            this.key = key;
            this.label = label;
            this.description = description;
        }
    }

    private static final String TAG = "circle_of_inevitability_mob_command";
    private static final String FREE = "FreeCasts";
    private static final String YAW = "Yaw", PITCH = "Pitch";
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

    public static boolean freeCasts(Entity mob) {
        CompoundTag tag = tag(mob);
        return tag != null && tag.getBooleanOr(FREE, false);
    }

    public static void setFreeCasts(Mob mob, boolean on) {
        orCreate(mob).putBoolean(FREE, on);
        tidy(mob);
    }

    /** Every lock off. */
    public static void unlockAll(Mob mob) {
        for (Lock lock : Lock.values()) lock(mob, lock, false, null);
        setFreeCasts(mob, false);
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

    /** What the player points at within AIM_RANGE, else what it is fighting, else the player (when not its friend). */
    public static LivingEntity targetFor(ServerPlayer player, Mob mob) {
        ServerLevel sl = player.level();
        LivingEntity aimed = Spells.aimLiving(player, sl, AIM_RANGE, false, other -> other != mob);
        if (aimed != null) return aimed;
        LivingEntity fighting = MobSpells.fightTarget(mob);
        if (fighting != null) return fighting;
        return MobFriends.isFriendOf(mob, player) ? null : player;
    }

    /** It casts the ability at targetFor(player). Returns the line to tell the player. */
    public static Component order(ServerPlayer player, Mob mob, MobAbility ability) {
        ServerLevel sl = player.level();
        String name = mob.getDisplayName().getString();
        if (!mob.isAlive() || mob.level() != sl) return Component.literal(name + " is not here.");
        LivingEntity target = targetFor(player, mob);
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
        if (target != null && !attacksLocked(mob) && MobFriends.isFriendMob(mob) && !MobFriends.onSideOf(mob, target)) MobFriends.aim(mob, target);
        return Component.literal(mob.getDisplayName().getString() + " casts " + ability.name()
                + (target == null || ability.range() <= 0 ? "." : " at " + target.getDisplayName().getString() + "."));
    }

    // =========================
    // The menu
    // =========================

    /** One button of the side panel. */
    private record Side(String icon, java.util.function.Function<Mob, String> name, java.util.function.Function<Mob, String> detail,
                        String description, java.util.function.Predicate<Mob> shown, Press press) {}

    @FunctionalInterface
    private interface Press {
        /** True: the menu opens again (to show the change). */
        boolean run(ServerPlayer player, Mob mob);
    }

    private static String onOff(boolean on) { return on ? "ON" : "off"; }

    /** The side panel, top to bottom. One line here adds a button. */
    private static final List<Side> SIDE = List.of(
            new Side("", mob -> MobFriends.Order.FOLLOW.label, mob -> MobFriends.order(mob) == MobFriends.Order.FOLLOW ? "current" : "",
                    MobFriends.Order.FOLLOW.description, MobFriends::isFriendMob,
                    (player, mob) -> { MobFriends.setOrder(mob, MobFriends.Order.FOLLOW); return true; }),
            new Side("", mob -> MobFriends.Order.STAY.label, mob -> MobFriends.order(mob) == MobFriends.Order.STAY ? "current" : "",
                    MobFriends.Order.STAY.description, MobFriends::isFriendMob,
                    (player, mob) -> { MobFriends.setOrder(mob, MobFriends.Order.STAY); return true; }),
            lockButton(Lock.MOVEMENT),
            lockButton(Lock.ATTACKS),
            lockButton(Lock.FACING),
            new Side("", mob -> "Show stats", mob -> onOff(MobStats.shown(mob)),
                    "A live panel on your HUD while you look at it: health, spirituality, the hits it took, its target, locks, cooldowns and effects.", mob -> true,
                    (player, mob) -> { MobStats.show(mob, !MobStats.shown(mob)); return true; }),
            new Side("", mob -> "Free casts", mob -> onOff(freeCasts(mob)),
                    "Abilities you pick here cost it nothing and ignore its cooldowns.", mob -> true,
                    (player, mob) -> { setFreeCasts(mob, !freeCasts(mob)); return true; }),
            new Side("", mob -> "Refill", mob -> "heal, spirit, cooldowns",
                    "Heals it to full, fills its spirituality, clears its cooldowns and the damage count of its stats.", mob -> true,
                    (player, mob) -> {
                        mob.setHealth(mob.getMaxHealth());
                        MobSpirituality.fill(mob);
                        MobCasting.clearCooldowns(mob);
                        MobStats.resetDamage(mob);
                        return true;
                    }),
            new Side("", mob -> "Send away", mob -> "end the friendship",
                    "It stops being your friend: a hostile mob is hostile again.", MobFriends::isFriendMob,
                    (player, mob) -> {
                        MobFriends.unfriend(mob);
                        player.sendOverlayMessage(Component.literal(mob.getDisplayName().getString() + " is no longer your friend."));
                        return false;
                    }));

    private static Side lockButton(Lock lock) {
        return new Side("", mob -> lock.label, mob -> onOff(locked(mob, lock)), lock.description, mob -> true,
                (player, mob) -> { lock(mob, lock, !locked(mob, lock), player); return true; });
    }

    public static void openMenu(ServerPlayer player, Mob mob) {
        List<MobAbility> abilities = MobAbilities.knownBy(mob);
        List<Side> side = new ArrayList<>();
        for (Side button : SIDE) if (button.shown().test(mob)) side.add(button);

        String spirit = "Health " + Math.round(mob.getHealth()) + "/" + Math.round(mob.getMaxHealth()) + ". "
                + (BeyonderMobs.isBeyonder(mob) ? "Spirituality " + Math.round(MobSpirituality.get(mob)) + "/" + Math.round(MobSpirituality.max(mob)) + ". " : "");
        AbilityList list = AbilityList.create(LIST_ID).title(mob.getDisplayName().getString())
                .hint(spirit + (abilities.isEmpty() ? "It has no abilities." : "Cast at what you look at."));
        for (MobAbility ability : abilities) {
            list.row(icon(ability), ability.name(), detail(mob, ability)).description(description(player, ability));
        }
        list.side("Orders");
        for (Side button : side) {
            list.sideRow(button.icon(), button.name().apply(mob), button.detail().apply(mob));
        }
        list.onPick((p, picks) -> {
            if (picks.isEmpty() || !mob.isAlive() || !mayCommand(p, mob)) return;
            p.sendOverlayMessage(order(p, mob, abilities.get(picks.getFirst())));
        });
        list.onSidePick((p, index) -> {
            if (!mob.isAlive() || !mayCommand(p, mob)) return;
            if (side.get(index).press().run(p, mob) && mob.isAlive()) openMenu(p, mob);
        });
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
            String slug = ability.pathway().toLowerCase(Locale.ROOT).replace(' ', '_');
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
        if (tag.getBooleanOr(FREE, false)) return;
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
        if (tag.getBooleanOr(Lock.FACING.key, false)) {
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
    }

    // Attacks locked: it picks no target at all...
    @SubscribeEvent
    public static boolean onLockedMobTarget(LivingChangeTargetEvent event) {
        return event.getNewTarget() != null && attacksLocked(event.getEntity()) && !MobFriends.isAiming();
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
