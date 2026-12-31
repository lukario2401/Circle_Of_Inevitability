package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Disordered;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The puppets of a Fool: creatures whose threads somebody holds for good (status/Marionette, a group of its own). The list is kept with the player, so a puppet
 * in another world or in a chunk nobody loads is still one of theirs.
 *
 *   Puppets.takes(you, mob)      Puppets.is(mob)      Puppets.master(mob)
 *   Puppets.of(you)              // all of them that are loaded, in every world, the nearest first
 *   Puppets.letsGo(mob)          // nobody holds it: it falls over dead
 *   Orders                       // what they do
 */
final class Puppets {

    static final String GROUP = "fool_puppets", LIST = "fool_puppets", WORM = "fool_worm";
    /** Too far away for this long: it falls over dead. */
    static final int ALONE = 12000, BEAT = 10;
    static final double STRONGER = .15;
    private static final Identifier STRENGTH = Physique.id("fool_puppet_strength"), HEALTH = Physique.id("fool_puppet_health");

    private Puppets() {}

    static {
        Marionette.noStrings(GROUP);
        Marionette.waitsForMaster(GROUP);
        Marionette.ownOrders(GROUP);
        Taunt.addImmunity(Puppets::is);                                                                  // nothing that works on the mind works on it
        Fear.addImmunity(Puppets::is);
        Madness.addImmunity(Puppets::is);
        Disordered.addImmunity(Puppets::is);
        Slumber.addImmunity(Puppets::is);
    }

    static void init() {}

    static boolean is(@Nullable Entity who) { return who instanceof Mob && Marionette.isMarionette(who) && GROUP.equals(Marionette.groupOf(who)); }

    /** Who holds it, if they are there: a player anywhere on the server, or a creature in its world. */
    static @Nullable LivingEntity master(@Nullable Entity puppet) { return puppet instanceof Mob mob && is(mob) ? Marionette.sideOf(mob) : null; }

    static boolean isOf(@Nullable Entity puppet, LivingEntity you) { return is(puppet) && Marionette.isMarionetteOf(puppet, you); }

    // ---------- how many, how far ----------

    static int most(LivingEntity you) {
        int sequence = FoolPathway.sequenceOf(you), most = switch (sequence) {
            case 0 -> 40;
            case 1 -> 30;
            case 2 -> 20;
            case 3 -> 12;
            case 4 -> 8;
            default -> you instanceof Player player && Digestion.percent(player) >= 100 ? 3 : 1;
        };
        return Math.min(most, Config.foolMostPuppets);
    }

    /** Blocks; from Sequence 2 on the whole world, from 1 on other worlds too. */
    static double range(int sequence) { return sequence >= 5 ? 100 : sequence == 4 ? 256 : sequence == 3 ? 1000 : Double.MAX_VALUE; }

    static CompoundTag list(Player you) {
        CompoundTag kept = Kept.of(you), all = kept.getCompoundOrEmpty(LIST);
        kept.put(LIST, all);
        return all;
    }

    static int count(LivingEntity you) { return you instanceof Player player ? list(player).size() : Marionette.of(you).size(); }

    /** Loaded, alive, in whatever world, the nearest first. */
    static List<Mob> of(LivingEntity you) {
        List<Mob> all = new ArrayList<>();
        if (!(you.level() instanceof ServerLevel here)) return all;
        if (you instanceof Player player) {
            for (String id : list(player).keySet()) if (find(here, UUID.fromString(id)) instanceof Mob mob && mob.isAlive() && isOf(mob, you)) all.add(mob);
        } else for (Mob mob : Marionette.of(you)) if (is(mob)) all.add(mob);
        all.sort(Comparator.comparingDouble(mob -> mob.level() == here ? mob.distanceToSqr(you) : Double.MAX_VALUE));
        return all;
    }

    /** Those in your world, within so many blocks. */
    static List<Mob> near(LivingEntity you, double blocks) {
        List<Mob> all = of(you);
        all.removeIf(mob -> mob.level() != you.level() || mob.distanceTo(you) > blocks);
        return all;
    }

    static @Nullable Entity find(ServerLevel here, UUID who) {
        Entity found = here.getEntity(who);
        if (found == null) for (ServerLevel sl : here.getServer().getAllLevels()) if (sl != here && (found = sl.getEntity(who)) != null) break;
        return found;
    }

    /** The one you look at, or null. */
    static @Nullable Mob aimed(LivingEntity you, ServerLevel sl, double range) {
        return Spells.aimLiving(you, sl, range, false, who -> isOf(who, you)) instanceof Mob mob ? mob : null;
    }

    // ---------- becoming one, and no longer being one ----------

    /** Its threads are yours. False when it cannot be one, or you hold as many as you can. */
    static boolean takes(LivingEntity you, Mob mob) {
        if (Spells.isBoss(mob) || !mob.isAlive() || isOf(mob, you) || count(you) >= most(you)) return false;
        String from = came(mob);
        LivingEntity old = master(mob);
        if (old instanceof Player player) list(player).remove(mob.getStringUUID());
        CallItUp.becomesPuppet(mob);
        if (Marionette.isMarionette(mob)) Marionette.release(mob);
        if (!mob.isAlive() || mob.isRemoved() || !Marionette.controlInGroup(mob, you, Integer.MAX_VALUE, GROUP, Integer.MAX_VALUE)) return false;
        mob.setPersistenceRequired();
        mob.ejectPassengers();
        CompoundTag data = mob.getPersistentData();
        data.putString("fool_came", from);
        data.remove(WORM);
        Orders.forget(mob);
        if (you instanceof Player player) keep(player, mob);
        strong(you, mob);
        ThreadsFx.rises(Eyes.all((ServerLevel) mob.level()), mob, FoolPathway.tag("rises", mob));
        return true;
    }

    /** What it knew before it was yours: where it stayed and whom it served. */
    private static String came(Mob mob) {
        String home = mob.hasHome() ? "Its camp is at " + mob.getHomePosition().toShortString() + ". " : "";
        LivingEntity served = Marionette.isMarionette(mob) && mob.level().getServer() != null ? mob.level().getServer().getPlayerList().getPlayer(Marionette.masterId(mob)) : null;
        LivingEntity wanted = mob.getTarget();
        return home + (served != null ? "It served " + served.getName().getString() + ". " : "Nobody sent it. ") + (wanted != null ? "It was after " + wanted.getName().getString() + "." : "It was after nobody.");
    }

    private static void keep(Player you, Mob mob) {
        CompoundTag one = list(you).getCompoundOrEmpty(mob.getStringUUID());
        one.putString("name", mob.getName().getString());
        one.putString("world", mob.level().dimension().toString());
        one.putDouble("x", mob.getX());
        one.putDouble("y", mob.getY());
        one.putDouble("z", mob.getZ());
        list(you).put(mob.getStringUUID(), one);
    }

    static Vec3 seen(CompoundTag one) { return new Vec3(one.getDoubleOr("x", 0), one.getDoubleOr("y", 0), one.getDoubleOr("z", 0)); }

    /** One body has become another: it stays yours, with its orders and its worm. */
    static void replaces(LivingEntity master, Mob old, Mob now, CompoundTag data) {
        if (master instanceof Player player) list(player).remove(old.getStringUUID());
        Marionette.forget(old);
        if (!takes(master, now)) return;
        for (String key : List.of(WORM, Orders.ORDER, Orders.AT, "fool_came", "fool_trade")) if (data.contains(key)) now.getPersistentData().put(key, data.get(key).copy());
    }

    /** Nobody holds its threads any more. It is dead for all intents and purposes, and now it looks it. */
    static void letsGo(Mob puppet) {
        LivingEntity master = master(puppet);
        if (master instanceof Player player) list(player).remove(puppet.getStringUUID());
        if (puppet.level() instanceof ServerLevel sl) ThreadsFx.letsGo(Eyes.all(sl), puppet);
        drops(puppet);
    }

    private static void drops(Mob puppet) {
        ServerLevel sl = (ServerLevel) puppet.level();
        ThreadsFx.falls(Eyes.all(sl), puppet, FoolPathway.tag("puppet", puppet));
        Orders.forget(puppet);
        puppet.getPersistentData().remove(WORM);
        Marionette.forget(puppet);
        puppet.kill(sl);
    }

    /** It has died. */
    static void died(Mob puppet) {
        LivingEntity master = master(puppet);
        ServerLevel sl = (ServerLevel) puppet.level();
        ThreadsFx.falls(Eyes.all(sl), puppet, FoolPathway.tag("puppet", puppet));
        Orders.forget(puppet);
        if (master instanceof Player player) list(player).remove(puppet.getStringUUID());
        if (master != null) WormOfSpirit.died(master, puppet, sl);
    }

    /** It comes back into the world: whoever held it has let go of it long ago. */
    static void joins(Mob puppet) {
        if (master(puppet) instanceof Player player && !list(player).contains(puppet.getStringUUID())) net.lukario.circleofinevitability.combat.Later.run((ServerLevel) puppet.level(), 1, () -> {
            if (puppet.isAlive() && is(puppet) && !list(player).contains(puppet.getStringUUID())) drops(puppet);
        });
    }

    // ---------- while they are yours ----------

    /** 15% for each Sequence past 5, and twice as strong with a worm from Sequence 1 on. */
    static void strong(LivingEntity you, Mob puppet) {
        int sequence = FoolPathway.sequenceOf(you);
        double more = STRONGER * Math.max(0, 5 - sequence);
        if (sequence <= 1 && WormOfSpirit.has(puppet)) more = more * 2 + 1;
        float share = puppet.getHealth() / puppet.getMaxHealth();
        Physique.keep(puppet, Attributes.ATTACK_DAMAGE, STRENGTH, more, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, more > 0);
        Physique.keep(puppet, Attributes.MAX_HEALTH, HEALTH, more, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, more > 0);
        puppet.setHealth(share * puppet.getMaxHealth());
    }

    static void tick(ServerPlayer you, ServerLevel here) {
        if (you.tickCount % BEAT != 0 || !Kept.of(you).contains(LIST) || list(you).isEmpty()) return;
        boolean second = you.tickCount % 20 == 0;
        int sequence = FoolPathway.sequenceOf(you);
        for (Mob puppet : of(you)) {
            Orders.thinks(you, puppet);
            if (!second) continue;
            keep(you, puppet);
            puppet.setAirSupply(puppet.getMaxAirSupply());
            strong(you, puppet);
            if (puppet.level() == here && puppet.distanceTo(you) < 64) {
                ThreadsFx.puppet(you, puppet, 25, FoolPathway.tag("puppet", puppet));
                if (WormOfSpirit.has(puppet)) ThreadsFx.wormShines(you, puppet, 25, FoolPathway.tag("worm", puppet));
            }
        }
        if (second) for (String id : List.copyOf(list(you).keySet())) far(you, here, id, sequence);
    }

    /** Is it still within reach of your threads? After ten minutes it falls over dead. */
    private static void far(ServerPlayer you, ServerLevel here, String id, int sequence) {
        CompoundTag one = list(you).getCompoundOrEmpty(id);
        boolean sameWorld = here.dimension().toString().equals(one.getStringOr("world", ""));
        if (sequence <= 1 || sameWorld && seen(one).distanceTo(you.position()) <= range(sequence)) {
            one.remove("away");
            return;
        }
        int away = one.getIntOr("away", 0) + 20;
        one.putInt("away", away);
        if (away == ALONE - 1200) Spells.tell(you, net.minecraft.network.chat.Component.literal(one.getStringOr("name", "A puppet") + " is too far away. In a minute it falls over dead."));
        if (away < ALONE) return;
        list(you).remove(id);
        if (find(here, UUID.fromString(id)) instanceof Mob mob && is(mob)) drops(mob);
    }
}
