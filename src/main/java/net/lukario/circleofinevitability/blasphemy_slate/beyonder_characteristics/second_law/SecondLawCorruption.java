package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Organisations.Organisation;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Betrayal;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 3, Corruption (Sequence 7): a Vermin is little threat to one person and a disaster for a village. It hollows the
 * members of an organisation (Hollow) one by one, lives off them, and at last pushes the whole of it over.
 */
public final class SecondLawCorruption implements SecondLawPart {

    // Corrupt
    static final int CORRUPT_COST = 300;
    static final double CORRUPT_RANGE = 24;
    static final int CORRUPT_TICKS = 300, CORRUPT_PLAYER_TICKS = 160;
    /** It turns on the nearest within this, and grabs what lies within CORRUPT_GRAB. */
    static final double CORRUPT_FOE = 16, CORRUPT_GRAB = 8, CORRUPT_HAND = 2;
    private static final int CORRUPT_AGAIN = 60;

    // Parasitic Counterpart: one at a time, 2 from Sequence 5, 3 from 3
    static final int COUNTERPART_COST = 500;
    static final double COUNTERPART_RANGE = 24;

    // Live Off the Host
    static final int HOST_COST = 200;
    static final float HOST_UPKEEP = 20f;                       // a second
    static final double HOST_REACH = 48;
    static final int HOST_EVERY = 2, HOST_MOST = 10;            // seconds; members that count
    static final float HOST_HEAL = 0.5f, HOST_SPIRITUALITY = 0.005f, HOST_ROT = 1f;

    // Collapse
    static final int COLLAPSE_COST = 800;
    static final double COLLAPSE_REACH = 48;
    static final float COLLAPSE_NEEDS = 0.5f;
    static final float COLLAPSE_LOSS = 0.3f, COLLAPSE_ROT = 25f;
    static final int COLLAPSE_PANIC = 200;
    static final double COLLAPSE_FOE = 24;
    static final int COLLAPSE_COLONIES = 2;
    static final float COLLAPSE_SPIRITUALITY = 0.03f;
    /** Whoever breaks a raid this way is thanked as if they had beaten it (ticks). */
    private static final int COLLAPSE_HERO = 48000;

    // Corruption Aura (7): about one member within 12 blocks every 20 seconds
    static final double AURA_REACH = 12;
    static final float AURA_CHANCE = 1f / 20;

    private static final String CORRUPT_TIMER = "second_law_corrupted";
    private static final int INK = 0xA8322C;

    private record Corrupted(LivingEntity who, UUID by, long until) {}

    private static final Map<UUID, Corrupted> CORRUPTED = new HashMap<>();
    /** Who lives off their hosts now, and for how many seconds. */
    private static final Map<UUID, Integer> FEEDING = new HashMap<>();
    private static final Map<UUID, LivingEntity> FEEDERS = new HashMap<>();
    private static int seconds;

    @Override public void setUp() {
        // one who has given up their principles helps nobody but themselves
        Support.addBlocker((provider, receiver) -> isCorrupted(provider));
        Healing.addScale((source, target) -> source != null && source != target && isCorrupted(source) ? 0 : 1);
    }

    // =========================
    // Corrupt
    // =========================

    static AbilityWheel.Result corrupt(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, CORRUPT_RANGE);
        if (target == null) return SecondLaw.refuse(player, "Look at whom you want to corrupt.");
        corrupt((LivingEntity) player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** It fights for itself alone. If it belongs to an organisation it is hollow from now on; a player only loses the use of their help. */
    static void corrupt(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        int ticks = target instanceof Player ? CORRUPT_PLAYER_TICKS : Spells.holdLength(target, CORRUPT_TICKS);
        CORRUPTED.put(target.getUUID(), new Corrupted(target, caster.getUUID(), sl.getGameTime() + ticks));
        SecondLawFx.corrupt(sl, caster, target, ticks);
        if (target instanceof Player player) {
            HudTimer.show(player, CORRUPT_TIMER, "Corrupted", ticks, INK);
            player.sendOverlayMessage(Component.literal("Why help anyone but yourself?"));
            return;
        }
        if (!(target instanceof Mob mob)) return;
        if (Organisations.of(mob) != null) Hollow.make(caster, mob);
        Hollow.forget(mob, caster);
        if (Betrayal.ownerOf(mob) != null && Marionette.isMarionette(mob)) Betrayal.turnOnOwner(mob, ticks);       // its strings are cut for as long
        fightForItself(mob, caster, sl);
    }

    static boolean isCorrupted(@Nullable LivingEntity one) {
        if (CORRUPTED.isEmpty() || one == null) return false;
        Corrupted corrupted = CORRUPTED.get(one.getUUID());
        return corrupted != null && corrupted.until > one.level().getGameTime();
    }

    /** Once a second, for each. */
    private static void selfish(Corrupted corrupted) {
        if (!(corrupted.who instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
        grab(mob, sl);
        if (!Taunt.isTaunted(mob)) fightForItself(mob, sl.getEntity(corrupted.by) instanceof LivingEntity by ? by : null, sl);
    }

    /** Whoever is nearest is in its way, friend or not; only the one who corrupted it is not. */
    private static void fightForItself(Mob mob, @Nullable LivingEntity by, ServerLevel sl) {
        LivingEntity nearest = nearestTo(mob, by, sl, CORRUPT_FOE);
        if (nearest != null) Taunt.apply(mob, nearest, CORRUPT_AGAIN);
    }

    private static @Nullable LivingEntity nearestTo(LivingEntity one, @Nullable LivingEntity except, ServerLevel sl, double radius) {
        return Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(radius), other -> other != one && other != except
                && other.isAlive() && !other.isSpectator() && !(other instanceof ArmorStand)
                && !(other instanceof Player player && player.getAbilities().invulnerable)), one);
    }

    /** It takes what it can hold and goes after the rest. */
    static void grab(Mob mob, ServerLevel sl) {
        ItemEntity item = Spells.nearest(sl.getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(CORRUPT_GRAB),
                one -> one.isAlive() && !one.getItem().isEmpty() && !one.hasPickUpDelay()), mob);
        if (item == null) return;
        if (mob.distanceToSqr(item) > CORRUPT_HAND * CORRUPT_HAND) {
            mob.getNavigation().moveTo(item, 1.2);
            return;
        }
        ItemStack stack = item.getItem().copy();
        int before = stack.getCount(), left;
        if (mob instanceof InventoryCarrier carrier) left = carrier.getInventory().addItem(stack).getCount();
        else left = before - mob.equipItemIfPossible(sl, stack).getCount();
        if (left >= before) return;
        mob.take(item, before - left);
        if (left <= 0) item.discard();
        else item.setItem(item.getItem().copyWithCount(left));
    }

    // =========================
    // Parasitic Counterpart
    // =========================

    static AbilityWheel.Result parasiticCounterpart(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, COUNTERPART_RANGE);
        if (target == null) return SecondLaw.refuse(player, "Look at the creature you want to replace.");
        String why = whyNotReplace(player, target);
        if (why != null) return SecondLaw.refuse(player, why);
        replace(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Null: it can be. */
    static @Nullable String whyNotReplace(LivingEntity caster, LivingEntity target) {
        if (target instanceof Player) return "A player cannot be replaced.";
        if (Spells.isBoss(target)) return "That is too great to be replaced.";
        if (SequenceGap.of(caster, target) < 0) return "It is stronger than you.";
        if (Hollow.isCounterpart(target) && Hollow.isHollowOf(target, caster)) return "That one is a Counterpart already.";
        return target instanceof Mob ? null : "That cannot be replaced.";
    }

    static boolean replace(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (whyNotReplace(caster, target) != null || !Hollow.replace(caster, target, counterpartsOf(caster))) return false;
        SecondLawFx.counterpart(sl, caster, target);
        return true;
    }

    /** How many they can have at once. One more: the oldest stays hollow, but hollows nobody any more. */
    static int counterpartsOf(LivingEntity caster) {
        int sequence = SecondLaw.sequenceOf(caster);
        return sequence <= SecondLaw.LEFT_HAND ? 3 : sequence <= SecondLaw.CHILD_OF_DECAY ? 2 : 1;
    }

    // =========================
    // Live Off the Host
    // =========================

    static AbilityWheel.Result liveOffTheHost(ServerPlayer player, ServerLevel sl) {
        if (isFeeding(player)) {
            stopFeeding(player);
            return AbilityWheel.Result.FREE;
        }
        if (Hollow.near(player, HOST_REACH).isEmpty()) return SecondLaw.refuse(player, "Nobody hollow is near enough to feed you.");
        startFeeding(player);
        return AbilityWheel.Result.DONE;
    }

    static boolean isFeeding(LivingEntity caster) {
        return FEEDING.containsKey(caster.getUUID());
    }

    static void startFeeding(LivingEntity caster) {
        FEEDING.put(caster.getUUID(), 0);
        FEEDERS.put(caster.getUUID(), caster);
        if (caster instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("Your hosts feed you."));
    }

    static void stopFeeding(LivingEntity caster) {
        FEEDERS.remove(caster.getUUID());
        if (FEEDING.remove(caster.getUUID()) != null && caster instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("Your hosts feed you no more."));
    }

    /** One second of it: it is paid for, and every second one the hosts give. */
    static void feedingSecond(LivingEntity caster) {
        List<LivingEntity> hosts = Hollow.near(caster, HOST_REACH);
        if (!caster.isAlive() || caster.isRemoved() || hosts.isEmpty() || !Spells.paySpirituality(caster, HOST_UPKEEP)) {
            stopFeeding(caster);
            return;
        }
        if (FEEDING.merge(caster.getUUID(), 1, Integer::sum) % HOST_EVERY == 0) feed(caster, hosts.subList(0, Math.min(HOST_MOST, hosts.size())));
    }

    static void feed(LivingEntity caster, List<LivingEntity> hosts) {
        if (!(caster.level() instanceof ServerLevel sl)) return;
        Healing.apply(caster, HOST_HEAL * hosts.size());
        Spells.giveSpirituality(caster, HOST_SPIRITUALITY * hosts.size() * Spells.maxSpiritualityOf(caster));
        for (LivingEntity host : hosts) {
            SecondLawFx.feeds(sl, host, caster);
            Rot.add(host, caster, HOST_ROT);
        }
    }

    // =========================
    // Collapse
    // =========================

    static AbilityWheel.Result collapse(ServerPlayer player, ServerLevel sl) {
        Organisation its = ripest(player, sl);
        if (its == null) return SecondLaw.refuse(player, "There is no organisation here with your hollow ones in it.");
        int hollow = hollowIn(player, its).size(), all = its.members().size();
        if (hollow < all * COLLAPSE_NEEDS) return SecondLaw.refuse(player, its.name() + " still stands: " + hollow + " of " + all + " are hollow, and it takes half.");
        collapse(player, its, sl);
        return AbilityWheel.Result.DONE;
    }

    static List<LivingEntity> hollowIn(LivingEntity caster, Organisation its) {
        return its.members().stream().filter(one -> Hollow.isHollowOf(one, caster)).toList();
    }

    /** The organisation of whoever they look at if any of it is hollow, else the one near them that is the most hollow. Never their own. */
    static @Nullable Organisation ripest(LivingEntity caster, ServerLevel sl) {
        Organisation aimed = Organisations.of(Spells.aimEnemy(caster, sl, COLLAPSE_REACH));
        if (aimed != null && !aimed.members().contains(caster) && !hollowIn(caster, aimed).isEmpty()) return aimed;
        Organisation best = null;
        float most = 0f;
        Set<UUID> seen = new HashSet<>();
        for (LivingEntity one : Hollow.near(caster, COLLAPSE_REACH)) {
            Organisation its = seen.contains(one.getUUID()) ? null : Organisations.of(one);
            if (its == null || its.members().contains(caster)) continue;
            its.members().forEach(member -> seen.add(member.getUUID()));
            float share = hollowIn(caster, its).size() / (float) its.members().size();
            if (share > most) {
                best = its;
                most = share;
            }
        }
        return best;
    }

    /** It falls: the hollow ones drop dead, the honest ones panic. Returns how many died. */
    static int collapse(LivingEntity caster, Organisation its, ServerLevel sl) {
        List<LivingEntity> hollow = hollowIn(caster, its), honest = new ArrayList<>(its.members());
        honest.removeAll(hollow);
        boolean village = its.kind().equals(Organisations.VILLAGE);
        SecondLawFx.collapse(sl, caster, middle(its.members()), its.members());
        if (its.kind().equals(Organisations.RAID)) endRaid(caster, its);
        int dead = 0;
        for (LivingEntity one : hollow) {
            SecondLawFx.hollowDeath(sl, one);
            if (Spells.isBoss(one) || Beyonders.isBeyonder(one)) {
                Rot.add(one, caster, COLLAPSE_ROT);
                float loss = one.getMaxHealth() * COLLAPSE_LOSS;
                if (one.getHealth() > loss) one.setHealth(one.getHealth() - loss);
                else Spells.execute(caster, one);
            } else if (village) {
                one.kill(sl);                                                   // nobody's deed: the village holds nothing against them
            } else {
                Spells.execute(caster, one);
            }
            if (!one.isAlive()) dead++;
        }
        for (LivingEntity one : honest) if (one.isAlive()) panic(caster, one, village, sl);
        if (dead > 0) {
            Colonies.add(caster, COLLAPSE_COLONIES * dead);
            Spells.giveSpirituality(caster, COLLAPSE_SPIRITUALITY * dead * Spells.maxSpiritualityOf(caster));
        }
        return dead;
    }

    private static Vec3 middle(List<LivingEntity> members) {
        Vec3 sum = Vec3.ZERO;
        for (LivingEntity one : members) sum = sum.add(one.position());
        return sum.scale(1.0 / Math.max(1, members.size()));
    }

    /** Whoever can fight turns on the nearest, the others run; a village only runs. Players keep their heads. */
    private static void panic(LivingEntity caster, LivingEntity one, boolean village, ServerLevel sl) {
        if (!(one instanceof Mob mob)) return;
        SecondLawFx.panics(sl, one, COLLAPSE_PANIC);
        boolean fights = !village && !(mob instanceof AbstractVillager) && mob.getAttribute(Attributes.ATTACK_DAMAGE) != null;
        LivingEntity nearest = fights ? nearestTo(mob, caster, sl, COLLAPSE_FOE) : null;
        if (nearest == null || !Taunt.apply(mob, nearest, COLLAPSE_PANIC)) Fear.apply(mob, caster, COLLAPSE_PANIC);
    }

    /** It counts as beaten: it is over, whoever is left is only a band of its kind, and the village is grateful. */
    private static void endRaid(LivingEntity caster, Organisation its) {
        Raid raid = null;
        for (LivingEntity one : its.members()) if (raid == null && one instanceof Raider raider) raid = raider.getCurrentRaid();
        if (raid == null) return;
        int omen = Math.max(1, raid.getRaidOmenLevel());
        raid.stop();
        for (Raider raider : List.copyOf(raid.getAllRaiders())) raider.setCurrentRaid(null);
        if (caster instanceof Player player) player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, COLLAPSE_HERO, omen - 1, false, false, true));
    }

    // =========================
    // Corruption Aura (passive, 7)
    // =========================

    /** Once a second for a Vermin: now and then someone near them is hollowed without a word. True if someone was. */
    static boolean corruptionAura(LivingEntity caster) {
        return caster.getRandom().nextFloat() < AURA_CHANCE && hollowSomeone(caster);
    }

    static boolean hollowSomeone(LivingEntity caster) {
        if (!(caster.level() instanceof ServerLevel sl)) return false;
        List<LivingEntity> near = Spells.livingAround(caster, sl, caster.position(), AURA_REACH);
        while (!near.isEmpty()) {
            LivingEntity one = near.remove(caster.getRandom().nextInt(near.size()));
            if (Hollow.isHollow(one) || !Hollow.canBe(caster, one) || SequenceGap.of(caster, one) < 0) continue;
            Organisation its = Organisations.of(one);
            if (its == null || its.members().contains(caster) || isSpared(caster, its)) continue;
            return Hollow.make(caster, one);
        }
        return false;
    }

    /** A village is left in peace as long as their Strain spares the harmless, unless they hold office for another one. */
    private static boolean isSpared(LivingEntity caster, Organisation its) {
        return its.kind().equals(Organisations.VILLAGE) && Strain.own(caster).sparesHarmless && !SecondLawOffice.speaksForAnother(caster, its);
    }

    // =========================
    // Moments
    // =========================

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        if (SecondLaw.isSecondLaw(player, SecondLaw.VERMIN) && !player.isSpectator()) corruptionAura(player);
    }

    @Override public void serverTick(long time) {
        if (++seconds % 20 != 0) return;
        Hollow.second();
        for (LivingEntity caster : List.copyOf(FEEDERS.values())) feedingSecond(caster);
        for (Corrupted corrupted : List.copyOf(CORRUPTED.values())) {
            LivingEntity who = corrupted.who;
            if (!who.isAlive() || who.isRemoved() || !isCorrupted(who)) CORRUPTED.remove(who.getUUID());
            else selfish(corrupted);
        }
    }

    @Override public void clearState(Player player) {
        FEEDING.remove(player.getUUID());
        FEEDERS.remove(player.getUUID());
        if (CORRUPTED.remove(player.getUUID()) != null) HudTimer.hide(player, CORRUPT_TIMER);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override public void stops() {
        FEEDING.clear();
        FEEDERS.clear();
        CORRUPTED.clear();
        Hollow.stops();
    }
}
