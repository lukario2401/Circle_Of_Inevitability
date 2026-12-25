package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.NoHeal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DeedBans: somebody, player or mob, is kept from doing one of combat/Deeds for a while. "You shall not jump again."
 *
 *   DeedBans.forbid(target, Deeds.JUMPS, 200)      // 10 seconds; false: this one can't be kept from it (immune, dead)
 *   DeedBans.forbids(entity, Deeds.JUMPS)    DeedBans.ticksLeft(entity, Deeds.JUMPS)    DeedBans.lift(target, Deeds.JUMPS)
 *
 *   HEALS      nothing heals it (status/NoHeal)
 *   ABILITY    no ability keys, no power of a Uniqueness, no casts of a Beyonder mob (status/AbilityLock); an ordinary mob's trick fails
 *              too: fuses go out, spells break off, a guardian's beam does nothing (combat/MobTricks)
 *   JUMPS      a root on JUMP alone; the leap of a spider or a goat falls flat
 *   STRIKES    a root on ATTACK alone: nothing it does hurts anybody
 *   DRAWS      a bow, crossbow or trident sinks at once and can't be raised; what a mob shoots or throws without that never leaves its hand
 *   STILL      whenever it stands, something pushes it along
 *   RUNS       a sprint ends as it begins; a fast mob is slowed until it walks
 *   CONSUMES   no food, no drink, no cake; the potion is gone from a witch's hand
 *   BLOCKS     the shield sinks and can't be raised
 *
 * Applying it again only ever makes it last longer. Each ban runs out by itself. It ends with a death and a logout, and where it is a
 * known hold (a root, NoHeal, AbilityLock) whatever frees from that ends it too. A deed tried in vain is not told by Deeds.
 *
 * A ban for a deed of your own is one line; without a tick the rest is yours, ask forbids where it would be done:
 *   DeedBans.add("my_pathway_prays", (who, ticks) -> true);
 *
 * Bosses and players: the length is the caller's (Spells.holdLength). Server only. The guide with examples for all of these tools:
 * docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DeedBans {

    /** How a deed is kept from somebody. */
    @FunctionalInterface
    public interface Ban {
        /** It begins, or lasts so much longer from now. False: this one can't be kept from it. */
        boolean begins(LivingEntity who, int ticks);

        /** Every tick while it lasts. */
        default void tick(LivingEntity who, int left) {}

        /** False when something else freed them of it. */
        default boolean holds(LivingEntity who) { return true; }

        /** Lifted before its time, 'left' ticks early. */
        default void lifts(LivingEntity who, int left) {}
    }

    /** One that is kept from something, and what is remembered of it for that. */
    private static final class Body {
        final LivingEntity who;
        final Map<String, Long> until = new HashMap<>();
        Vec3 stood;
        boolean grounded;
        int brake;

        Body(LivingEntity who) {
            this.who = who;
            stood = who.position();
            grounded = who.onGround();
        }
    }

    /** How often one that stands is looked for, and how hard it is pushed (blocks a tick, along and up). */
    private static final int LOOK = 10;
    private static final double SHOVE = 0.35, SHOVE_UP = 0.12;
    private static final int SLOWED_TICKS = 20, SLOWEST = 5;
    private static final double LEAP = 0.2;
    private static final String ROOT = "deed_ban_";

    private static final Map<String, Ban> BANS = new HashMap<>();
    private static final PlayerMap<Body> BANNED = PlayerMap.clearedOn(PlayerMap.Clear.DEATH, PlayerMap.Clear.LOGOUT);

    static {
        add(Deeds.HEALS, new Ban() {
            @Override public boolean begins(LivingEntity who, int ticks) {
                NoHeal.apply(who, ticks);
                return true;
            }
            @Override public boolean holds(LivingEntity who) { return NoHeal.isApplied(who); }
            @Override public void lifts(LivingEntity who, int left) { if (NoHeal.ticksLeft(who) <= left) NoHeal.remove(who); }
        });
        add(Deeds.ABILITY, new Ban() {
            @Override public boolean begins(LivingEntity who, int ticks) {
                if (!AbilityLock.apply(who, ticks)) return false;
                if (who instanceof Mob mob && mob.level() instanceof ServerLevel sl) {
                    MobTricks.take(mob, ticks);                                      // (given back by its own clock)
                    Intentions.breakOff(mob, sl, 0);
                }
                return true;
            }
            @Override public void tick(LivingEntity who, int left) {
                if (who instanceof SpellcasterIllager caster && caster.isCastingSpell() && caster.level() instanceof ServerLevel sl) Intentions.breakOff(caster, sl, 0);
            }
            @Override public boolean holds(LivingEntity who) { return AbilityLock.isLocked(who); }
            @Override public void lifts(LivingEntity who, int left) { if (AbilityLock.ticksLeft(who) <= left) AbilityLock.lift(who); }
        });
        add(Deeds.JUMPS, rooted(Deeds.JUMPS, RootRestriction.JUMP));
        add(Deeds.STRIKES, rooted(Deeds.STRIKES, RootRestriction.ATTACK));
        for (String use : List.of(Deeds.DRAWS, Deeds.CONSUMES, Deeds.BLOCKS)) add(use, (who, ticks) -> {
            if (who.isUsingItem() && use.equals(Deeds.useOf(who.getUseItem()))) who.stopUsingItem();
            return true;
        });
        add(Deeds.RUNS, (who, ticks) -> true);
        add(Deeds.STILL, (who, ticks) -> !Spells.cannotBeMoved(who));
    }

    private DeedBans() {}

    /** Once, in a static block: how a deed of your own is kept from somebody. The same deed again replaces the old way. */
    public static void add(String deed, Ban ban) { BANS.put(deed, ban); }

    private static Ban rooted(String deed, RootRestriction restriction) {
        return new Ban() {
            @Override public boolean begins(LivingEntity who, int ticks) {
                if (Root.isImmune(who, restriction)) return false;
                Root.applyOwned(who, ROOT + deed, ticks, Set.of(restriction));
                return true;
            }
            @Override public boolean holds(LivingEntity who) { return Root.has(who, restriction); }
            @Override public void lifts(LivingEntity who, int left) { Root.removeOwned(who, ROOT + deed); }
        };
    }

    // =========================
    // API
    // =========================

    /** It can't do that for so many ticks from now. False when it can't be kept from it, or nobody knows how. */
    public static boolean forbid(LivingEntity who, String deed, int ticks) {
        Ban ban = BANS.get(deed);
        if (ban == null || ticks <= 0 || who.level().isClientSide() || !who.isAlive() || who.isSpectator() || !ban.begins(who, ticks)) return false;
        Body body = BANNED.get(who);
        if (body == null || body.who != who) {
            Body now = new Body(who);                                               // (or it is the same one in a new body: another dimension)
            if (body != null) now.until.putAll(body.until);
            BANNED.put(who, body = now);
        }
        body.until.merge(deed, who.level().getGameTime() + ticks, Math::max);
        return true;
    }

    public static boolean forbids(@Nullable Entity who, String deed) { return ticksLeft(who, deed) > 0; }

    public static int ticksLeft(@Nullable Entity who, String deed) {
        if (BANNED.isEmpty() || !(who instanceof LivingEntity one) || one.level().isClientSide()) return 0;
        Body body = BANNED.get(one);
        Long until = body == null ? null : body.until.get(deed);
        if (until == null) return 0;
        int left = (int) Math.max(0, until - one.level().getGameTime());
        return left > 0 && BANS.get(deed).holds(one) ? left : 0;
    }

    /** It may again. */
    public static void lift(LivingEntity who, String deed) {
        int left = ticksLeft(who, deed);
        Body body = BANNED.get(who);
        if (body == null || body.until.remove(deed) == null) return;
        if (body.until.isEmpty()) BANNED.remove(who);
        if (left > 0) BANS.get(deed).lifts(who, left);
    }

    // =========================
    // While they last
    // =========================

    @SubscribeEvent
    public static void onDeedBansTick(TickEvent.ServerTickEvent.Post event) {
        if (BANNED.isEmpty()) return;
        long now = event.server().overworld().getGameTime();
        for (Body body : new ArrayList<>(BANNED.values())) {
            body.until.values().removeIf(until -> until <= now);
            if (body.until.isEmpty()) {
                BANNED.remove(body.who);
                continue;
            }
            if (body.who.isRemoved() || !body.who.isAlive()) continue;
            for (String deed : List.copyOf(body.until.keySet())) {
                int left = ticksLeft(body.who, deed);
                if (left <= 0) continue;
                try {
                    hold(body, deed, now);
                    BANS.get(deed).tick(body.who, left);
                } catch (RuntimeException e) {
                    CircleOfInevitability.LOGGER.error("A ban on {} failed", deed, e);
                    body.until.remove(deed);
                }
            }
            body.grounded = body.who.onGround();
        }
    }

    /** What no event stops. */
    private static void hold(Body body, String deed, long now) {
        LivingEntity who = body.who;
        switch (deed) {
            case Deeds.JUMPS -> {
                Vec3 moves = who.getDeltaMovement();
                if (who instanceof Mob && body.grounded && !who.onGround() && moves.y > LEAP && !Deeds.isThrown(who)) who.setDeltaMovement(moves.x * .2, 0, moves.z * .2);
            }
            case Deeds.RUNS -> slow(body, now);
            case Deeds.STILL -> {
                if (now % LOOK != 0) return;
                Vec3 at = who.position();
                boolean stands = at.distanceToSqr(body.stood) <= Deeds.STILL_ROOM * Deeds.STILL_ROOM;
                body.stood = at;
                if (!stands || who.isPassenger() || Root.has(who, RootRestriction.MOVE)) return;
                double way = who.getRandom().nextDouble() * Math.PI * 2;
                Spells.push(who, at.subtract(Math.cos(way), 0, Math.sin(way)), SHOVE, SHOVE_UP);
            }
            case Deeds.CONSUMES -> {
                if (who instanceof Witch witch && witch.isDrinkingPotion() && !witch.getMainHandItem().isEmpty()) witch.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            default -> {}
        }
    }

    /** A player's own game begins the sprint again and again as long as the key is down: slowed, that is no faster than walking. */
    private static void slow(Body body, long now) {
        LivingEntity who = body.who;
        if (who.isSprinting()) {
            who.setSprinting(false);
            Spells.keepEffect(who, MobEffects.SLOWNESS, 1, SLOWED_TICKS);
        }
        if (!(who instanceof Mob)) return;
        Deeds.watch(who, SLOWED_TICKS);
        if (!Deeds.isDoing(who, Deeds.RUNS)) return;
        if (now % LOOK == 0) body.brake = Math.min(SLOWEST, body.brake + 1);        // a little more until it walks
        Spells.keepEffect(who, MobEffects.SLOWNESS, body.brake, SLOWED_TICKS * 2);
        if (body.brake > 1) who.setDeltaMovement(who.getDeltaMovement().multiply(.7, 1, .7));   // what flies knows no Slowness
    }

    // =========================
    // Events: what they try
    // =========================

    private static boolean refuses(LivingEntity who, @Nullable String deed) {
        if (deed == null || !forbids(who, deed)) return false;
        if (who instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("Something keeps you from it.").withStyle(ChatFormatting.GRAY));
        return true;
    }

    @SubscribeEvent
    public static boolean onDeedBansUse(LivingEntityUseItemEvent.Start event) {
        return !BANNED.isEmpty() && refuses(event.getEntity(), Deeds.useOf(event.getItem()));
    }

    /** A loaded crossbow is not drawn, it is let off. */
    @SubscribeEvent
    public static boolean onDeedBansRightClick(PlayerInteractEvent.RightClickItem event) {
        return !BANNED.isEmpty() && refuses(event.getEntity(), Deeds.useOf(event.getItemStack()));
    }

    @SubscribeEvent
    public static boolean onDeedBansCake(PlayerInteractEvent.RightClickBlock event) {
        return !BANNED.isEmpty() && forbids(event.getEntity(), Deeds.CONSUMES)
                && BuiltInRegistries.BLOCK.getKey(event.getLevel().getBlockState(event.getPos()).getBlock()).getPath().endsWith("cake")
                && refuses(event.getEntity(), Deeds.CONSUMES);
    }

    /** A drowned throws its trident without raising it first. */
    @SubscribeEvent
    public static boolean onDeedBansShot(EntityJoinLevelEvent event) {
        return !BANNED.isEmpty() && !event.getLevel().isClientSide() && !event.loadedFromDisk() && event.getEntity() instanceof AbstractArrow arrow
                && arrow.getOwner() instanceof Mob mob && forbids(mob, Deeds.DRAWS);
    }

    /** A guardian's beam comes from its own body, and AbilityLock lets that be. */
    @SubscribeEvent
    public static boolean onDeedBansBeam(LivingAttackEvent event) {
        return !BANNED.isEmpty() && event.getSource().getEntity() instanceof Guardian guardian && !event.getSource().is(DamageTypes.THORNS)
                && forbids(guardian, Deeds.ABILITY);
    }

    @SubscribeEvent
    public static boolean onDeedBansTeleport(EntityTeleportEvent.EnderEntity event) {
        return !BANNED.isEmpty() && forbids(event.getEntityLiving(), Deeds.ABILITY);
    }

    @SubscribeEvent
    public static void onDeedBansServerStopped(ServerStoppedEvent event) { BANNED.clear(); }
}
