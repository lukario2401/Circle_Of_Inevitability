package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Fate notices (part 10, unsealed; that the debt grows twice as fast is FateDebt's): from half the debt on, a Fated Hunter
 * comes for the bearer every few minutes. It is a Beyonder of the Eternal Edict Pathway at the bearer's own Sequence (never
 * stronger than HUNTER_STRONGEST, so never one of the great bosses), and casts what its Sequence knows.
 *
 *   FatedHunter.of(player)                 // the one that is after them now, or null. Never two at once
 *   FatedHunter.isHunter(entity)           // anyone's
 *   FatedHunter.comesFor(entity, player)   // theirs
 *
 * WHEN: the wait (HUNTER_LEAST..MOST_SECONDS) counts only while the open spindle is on them and half the debt is there, at half
 * speed dormant; with less debt than that it starts over. Never on Peaceful, nor in the first minute after a boss joined the fight:
 * then it comes once that is over. It stands up 16 to 24 blocks away, where there is ground to stand on.
 *
 * WHAT IT IS: a real enemy, so its death pays the debt (HUNTER_PAYS, FateDebt.worth) and is work for the Judge. But Fate made it: it
 * leaves no characteristic, no body and no soul (Fallen.addBodiless, a BeyonderMobs death rule), so nobody farms it for them.
 *
 * WHEN IT GOES: after HUNTER_STAYS_SECONDS; when the bearer dies (also when Eternal Life takes them), leaves, changes worlds or seals the spindle (FateSpindle.onEnd);
 * HUNTER_LOSES_SECONDS after they put it away; or as soon as the debt is under a quarter. What it is after is kept in memory only: one that
 * nobody's hunt knows fades within a second, and one from a saved chunk never enters the world again.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FatedHunter implements UniquenessDrawback {

    public static final FatedHunter PRICE = new FatedHunter();
    public static final String NAME = "The Fated Hunter";

    /** Seconds left until the next one, in the spindle's saved state on the player. */
    static final String LEFT = "fate_spindle/hunter_in";
    /** On the hunter: {Prey}. */
    private static final String TAG = "circle_of_inevitability_fated_hunter", PREY = "Prey";
    /** It notices them from this far, whatever its kind usually does. */
    private static final double NOTICES = 64;
    /** Tries for a place to stand, and seconds until it looks again when there was none. */
    private static final int TRIES = 6, AGAIN_SECONDS = 5;
    /** A boss that was not in the fight for so many ticks begins a new one when it is back. */
    private static final int BOSS_FORGOTTEN = 200;

    /** One hunt: who, and until when (game time). */
    private static final class Hunt {
        final Mob hunter;
        final long until;
        /** Since when the spindle has not been on its prey (game time); -1 while it is. */
        long lostAt = -1;

        Hunt(Mob hunter, long until) {
            this.hunter = hunter;
            this.until = until;
        }
    }

    /** A boss in their fight: since when, and when it was last seen there (game time). */
    private static final class BossFight {
        final long began;
        long seen;

        BossFight(long now) {
            began = seen = now;
        }
    }

    private static final PlayerMap<Hunt> HUNTS = PlayerMap.untilLogout();
    private static final PlayerMap<Map<UUID, BossFight>> BOSSES = PlayerMap.untilLogout();

    private FatedHunter() {}

    /** Once, from SpindlePrices. */
    static void connect() {
        FateSpindle.onEnd((player, why) -> {
            if (why != FateSpindle.End.PUT_AWAY) leaves(player);                    // put away: it takes a while to lose them (goesOn)
            SpindlePrices.holdOff(player, LEFT, SpindleTuning.HUNTER_NOT_WITHIN_SECONDS);
            BOSSES.remove(player);
        });
        SpindleSaves.onSaved((player, how, from) -> {
            if (how == SpindleSaves.Save.ETERNAL_LIFE) leaves(player);              // it has seen them die
        });
        Fallen.addBodiless(FatedHunter::isHunter);
        BeyonderMobs.addDeathRule((sl, body, killer) -> isHunter(body) ? BeyonderMobs.Death.TAKEN : BeyonderMobs.Death.PASS);
    }

    @Override public int minLevel() { return FateSpindle.UNSEALED; }

    @Override
    public Component describe() {
        return Component.literal("Fate notices: while you owe " + Math.round(100 * SpindleTuning.HUNTER_FROM) + " Fate Debt or more, a Fated Hunter comes for you every "
                + SpindleTuning.HUNTER_LEAST_SECONDS / 60 + " to " + SpindleTuning.HUNTER_MOST_SECONDS / 60 + " minutes, a Beyonder of the spindle's own Pathway as strong as you. "
                + "Its death pays back " + Math.round(SpindleTuning.HUNTER_PAYS) + ".");
    }

    // =========================
    // Asking
    // =========================

    public static boolean isHunter(@Nullable Entity e) {
        return e != null && e.getPersistentData().contains(TAG);
    }

    private static @Nullable UUID preyId(@Nullable Entity hunter) {
        return isHunter(hunter) ? hunter.getPersistentData().getCompoundOrEmpty(TAG).read(PREY, UUIDUtil.CODEC).orElse(null) : null;
    }

    /** True if it is this one's own hunter. */
    public static boolean comesFor(@Nullable Entity hunter, ServerPlayer player) {
        return player.getUUID().equals(preyId(hunter));
    }

    /** The one that is after them now, or null. */
    public static @Nullable Mob of(ServerPlayer player) {
        Hunt hunt = HUNTS.get(player);
        return hunt != null && hunt.hunter.isAlive() ? hunt.hunter : null;
    }

    // =========================
    // Once a second
    // =========================

    @Override
    public void second(Wielder w) {
        second(w, w.level().getGameTime(), w.player().getRandom());
    }

    static void second(Wielder w, long now, RandomSource random) {
        ServerPlayer player = w.player();
        Hunt hunt = HUNTS.get(player);
        if (hunt != null) {
            goesOn(w, hunt, now);
            return;
        }
        if (!UniquenessItem.active(PRICE, w)) return;
        if (FateDebt.fraction(player) < SpindleTuning.HUNTER_FROM) {
            SpindlePrices.next(player, LEFT);
            BOSSES.remove(player);
            return;
        }
        watchBosses(player, now);
        if (!SpindlePrices.waited(w, LEFT, SpindleTuning.HUNTER_LEAST_SECONDS, SpindleTuning.HUNTER_MOST_SECONDS, random)) return;
        if (!mayCome(w.level().getDifficulty()) || bossJustCame(player, now)) return;                   // asked again next second
        if (comes(w, now, random) == null) SpindlePrices.holdOff(player, LEFT, AGAIN_SECONDS);
        else SpindlePrices.next(player, LEFT);
    }

    /** The eye opened: not right now. */
    @Override
    public void modeSwitched(Wielder w, int to) {
        SpindlePrices.holdOff(w.player(), LEFT, SpindleTuning.HUNTER_NOT_WITHIN_SECONDS);
    }

    static boolean mayCome(Difficulty difficulty) {
        return difficulty != Difficulty.PEACEFUL;
    }

    // ---- bosses

    /** Which bosses are in their fight, and since when. */
    private static void watchBosses(ServerPlayer player, long now) {
        Map<UUID, BossFight> known = BOSSES.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        boolean fighting = SpindleFoes.inFight(player);
        for (LivingEntity foe : SpindleFoes.near(player, SpindleTuning.HUNTER_BOSS_REACH))
            if (SpindleFoes.isBoss(foe) && (fighting || foe instanceof Mob mob && mob.getTarget() == player))
                known.computeIfAbsent(foe.getUUID(), id -> new BossFight(now)).seen = now;
        known.values().removeIf(boss -> now - boss.seen > BOSS_FORGOTTEN);
    }

    /** True in the first minute of a fight with a boss. */
    private static boolean bossJustCame(ServerPlayer player, long now) {
        Map<UUID, BossFight> known = BOSSES.get(player);
        return known != null && known.values().stream().anyMatch(boss -> now - boss.began < SpindleTuning.HUNTER_BOSS_SECONDS * 20L);
    }

    // =========================
    // It comes
    // =========================

    /** It stands up somewhere near them and has their scent already. Null when it found no place, or one is after them. */
    static @Nullable Mob comes(Wielder w, long now, RandomSource random) {
        ServerPlayer player = w.player();
        ServerLevel sl = w.level();
        if (HUNTS.has(player)) return null;
        Mob hunter = EntityTypes.VINDICATOR.create(sl, EntitySpawnReason.TRIGGERED);
        if (hunter == null) return null;
        Vec3 spot = place(hunter, player, sl, random);
        if (spot == null) {
            hunter.discard();
            return null;
        }
        float yaw = Spells.yawOf(player.position().subtract(spot));
        hunter.snapTo(spot.x, spot.y, spot.z, yaw, 0);
        hunter.setYHeadRot(yaw);
        CompoundTag tag = new CompoundTag();
        tag.store(PREY, UUIDUtil.CODEC, player.getUUID());
        hunter.getPersistentData().put(TAG, tag);
        arm(hunter, sequenceFor(player));
        if (!sl.addFreshEntity(hunter)) return null;
        HUNTS.put(player, new Hunt(hunter, now + SpindleTuning.HUNTER_STAYS_SECONDS * 20L));
        chases(hunter, player);
        puff(sl, hunter);
        w.reveal(PRICE);
        w.hear(SoundEvents.WARDEN_HEARTBEAT, 1f, .6f);
        FateSpindleFx.hunterComes(player, hunter);
        player.sendSystemMessage(Component.literal("Fate has noticed what you owe. A Fated Hunter rises ").append(Threats.side(player, spot)).append(".")
                .withStyle(ChatFormatting.DARK_RED));
        return hunter;
    }

    /** Where it can stand and nothing hurts it, HUNTER_NEAR to HUNTER_FAR blocks from them. */
    private static @Nullable Vec3 place(Mob hunter, ServerPlayer player, ServerLevel sl, RandomSource random) {
        for (int i = 0; i < TRIES; i++) {
            Vec3 spot = SafeSpots.randomStandSpot(sl, player.position(), SpindleTuning.HUNTER_NEAR, SpindleTuning.HUNTER_FAR, random);
            if (spot != null && SafeSpots.standSafe(hunter, sl, BlockPos.containing(spot), spot, true)) return spot;
        }
        return null;
    }

    /** What it is: its name, its knife, its Pathway, and the strength of its Sequence. */
    private static void arm(Mob hunter, int sequence) {
        hunter.setCustomName(Component.literal(NAME).withStyle(ChatFormatting.DARK_RED));           // (first: BeyonderMobs keeps a name that is there)
        hunter.setCustomNameVisible(true);
        hunter.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        hunter.setDropChance(EquipmentSlot.MAINHAND, 0);
        hunter.setCanPickUpLoot(false);
        hunter.setPersistenceRequired();                                                            // it goes when the hunt is over, not before
        BeyonderMobs.make(hunter, EternalEdict.PATHWAY, sequence);
        AttributeInstance most = hunter.getAttribute(Attributes.MAX_HEALTH), notices = hunter.getAttribute(Attributes.FOLLOW_RANGE);
        if (most != null) most.setBaseValue(most.getBaseValue() * healthAt(sequence) / hunter.getMaxHealth());      // (what its Sequence adds stays on it)
        if (notices != null) notices.setBaseValue(NOTICES);
        hunter.setHealth(hunter.getMaxHealth());
    }

    /** The bearer's own Sequence, within what a hunter can be; without a Pathway by their health: 9 for twenty, one stronger for each twenty more. */
    static int sequenceFor(ServerPlayer player) {
        int own = SequenceGap.sequenceOf(player);
        if (own < SequenceGap.NO_PATHWAY) return Math.clamp(own, SpindleTuning.HUNTER_STRONGEST, Beyonder.WEAKEST_SEQUENCE);
        return Math.clamp(Beyonder.WEAKEST_SEQUENCE - (int) ((player.getMaxHealth() - 20) / 20), SpindleTuning.HUNTER_PLAIN_STRONGEST, Beyonder.WEAKEST_SEQUENCE);
    }

    /** All of its health at this Sequence. Never enough to count as a boss. */
    static float healthAt(int sequence) {
        return Math.min(Spells.BOSS_HEALTH - 1, SpindleTuning.HUNTER_HEALTH + SpindleTuning.HUNTER_HEALTH_MORE * (Beyonder.WEAKEST_SEQUENCE - sequence));
    }

    // =========================
    // It hunts, and goes
    // =========================

    private static void goesOn(Wielder w, Hunt hunt, long now) {
        ServerPlayer player = w.player();
        if (!hunt.hunter.isAlive()) HUNTS.remove(player);                   // killed, or left behind in land that nobody has loaded
        else if (isOver(w, hunt, now)) {
            leaves(player);
            SpindlePrices.tell(player, "The Fated Hunter turns away. Fate will ask again.");
        } else chases(hunt.hunter, player);
    }

    private static boolean isOver(Wielder w, Hunt hunt, long now) {
        if (now >= hunt.until || hunt.hunter.level() != w.level() || FateDebt.fraction(w.player()) < SpindleTuning.HUNTER_LEAVES_UNDER) return true;
        if (w.carried()) {
            hunt.lostAt = -1;
            return !UniquenessItem.active(PRICE, w);                        // sealed, or their downsides are held off altogether
        }
        if (hunt.lostAt < 0) hunt.lostAt = now;
        return now - hunt.lostAt >= SpindleTuning.HUNTER_LOSES_SECONDS * 20L;
    }

    /** It wants them and nobody else, unless somebody else pulls its strings. Whoever is hidden from every mob is hidden from it too. */
    private static void chases(Mob hunter, ServerPlayer player) {
        if (hunter.getTarget() != player && !Marionette.isMarionette(hunter)) hunter.setTarget(player);
    }

    /** The hunt is over. Nothing while none is on. */
    static void leaves(ServerPlayer player) {
        Hunt hunt = HUNTS.remove(player);
        if (hunt != null && !hunt.hunter.isRemoved() && hunt.hunter.isAlive()) fades(hunt.hunter);
    }

    /** Nobody knows of the hunt any more, as after a restart. For game tests. */
    static void forget(ServerPlayer player) {
        HUNTS.remove(player);
    }

    private static void fades(Mob hunter) {
        if (hunter.level() instanceof ServerLevel sl) puff(sl, hunter);
        FateSpindleFx.hunterLeaves(hunter);
        hunter.discard();
    }

    /** The plain look. The rest is FateSpindleFx's. */
    private static void puff(ServerLevel sl, Mob hunter) {
        sl.sendParticles(ParticleTypes.WHITE_ASH, hunter.getX(), hunter.getY(.5), hunter.getZ(), 40, .3, .6, .3, .02);
    }

    // =========================
    // Events
    // =========================

    /** One that no hunt knows any more (its prey left while nobody looked, a restart) fades by itself. */
    @SubscribeEvent
    public static void onFatedHunterTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob hunter) || hunter.tickCount % 20 != 0 || !(hunter.level() instanceof ServerLevel sl)
                || !isHunter(hunter) || !hunter.isAlive()) return;
        UUID prey = preyId(hunter);
        Hunt hunt = prey == null ? null : HUNTS.get(prey);
        if (hunt == null || hunt.hunter != hunter || sl.getGameTime() >= hunt.until + 40) fades(hunter);
    }

    /** Out of a saved chunk: it never comes back into the world. */
    @SubscribeEvent
    public static boolean onFatedHunterLoads(EntityJoinLevelEvent event) {
        return event.loadedFromDisk() && isHunter(event.getEntity());
    }
}
