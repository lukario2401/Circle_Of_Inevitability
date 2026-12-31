package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Parasite;
import net.lukario.circleofinevitability.status.ParasiteControl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What a puppet does all day: twice a second it follows the order it has. One more order: a value in ThreadsFx.Order (its icon, from which Sequence) and one line in the static block. */
final class Orders {

    static final String ORDER = "fool_order", AT = "fool_order_at";
    static final double GUARDS = 8, CARRIES = 16, TAKES = 16, SEES = 24, FOLLOWS = 10, WORKS = 24;

    /** What it does, twice a second. */
    interface Does { void does(LivingEntity you, Mob puppet, ServerLevel sl); }
    /** What the list says about it, and what it does. Null: it is said once, and the order it had stays (Speak, Dress up). */
    record Is(String says, @Nullable Does does) {}
    static final Map<ThreadsFx.Order, Is> ORDERS = new EnumMap<>(ThreadsFx.Order.class);

    /** A trade for a puppet that works: what it is called, and the block it stands at. */
    record Trade(String name, Block at) {}
    static final List<Trade> TRADES = List.of(new Trade("Baker", Blocks.SMOKER), new Trade("Smith", Blocks.ANVIL), new Trade("Librarian", Blocks.LECTERN), new Trade("Farmer", Blocks.COMPOSTER),
            new Trade("Fishmonger", Blocks.BARREL), new Trade("Carpenter", Blocks.CRAFTING_TABLE), new Trade("Tailor", Blocks.LOOM), new Trade("Mason", Blocks.STONECUTTER));

    /** Those that pass for alive. */
    private static final Map<UUID, Lies.Lie> ALIVE = new HashMap<>();

    static {
        order(ThreadsFx.Order.FIGHT, "They attack whoever you strike, and whoever strikes you.", Orders::fights);
        order(ThreadsFx.Order.GUARD, "They stay within 8 blocks of the place you look at and let no enemy near.", (you, puppet, sl) -> {
            Vec3 at = place(puppet);
            LivingEntity near = Spells.nearest(FoolPathway.foes(you, sl, at, GUARDS), at);
            if (near != null && Marionette.send(puppet, near)) return;
            Marionette.send(puppet, null);
            if (puppet.position().distanceTo(at) > 3) goes(puppet, at);
        });
        order(ThreadsFx.Order.LIVE, "They go on as if nothing had happened: a villager trades, a cow grazes. Your enemies take them for alive.", (you, puppet, sl) -> {
            Marionette.send(puppet, null);
            alive(you, puppet);
        });
        order(ThreadsFx.Order.CARRY, "They pick up what lies around and bring it to you, or to the chest you look at.", Orders::carries);
        order(ThreadsFx.Order.SPEAK, "They say what you write.", null);
        order(ThreadsFx.Order.TAKE, "They take threads for you, one enemy each, half as fast as you.", (you, puppet, sl) -> {
            Marionette.send(puppet, null);
            List<TakeThreads.Hold> held = TakeThreads.by(puppet);
            if (!held.isEmpty()) {
                puppet.getNavigation().stop();
                puppet.getLookControl().setLookAt(held.getFirst().target);
                return;
            }
            LivingEntity next = Spells.nearest(FoolPathway.foes(you, sl, puppet.position(), TAKES).stream().filter(one -> !TakeThreads.taken(one) && TakeThreads.why(you, one) == null
                    && (FoolPathway.great(one) || Puppets.count(you) < Puppets.most(you))).toList(), puppet.position());
            if (next == null) follows(you, puppet);
            else if (puppet.distanceTo(next) > TakeThreads.reach(you) || !puppet.hasLineOfSight(next)) goes(puppet, next.position());
            else TakeThreads.begins(you, puppet, next);
        });
        order(ThreadsFx.Order.DRESS_UP, "They wear a face from your list, in shapes no living body could have.", null);
        order(ThreadsFx.Order.WORK, "Each gets a trade, a bed and a day like everybody else's. A town of them does not look like one.", Orders::works);
        order(ThreadsFx.Order.BE_ME, "They fight with your abilities, without a worm.", Orders::fights);
    }

    private Orders() {}

    private static void order(ThreadsFx.Order order, String says, @Nullable Does does) { ORDERS.put(order, new Is(says, does)); }

    static ThreadsFx.Order of(Mob puppet) {
        String id = puppet.getPersistentData().getStringOr(ORDER, "fight");
        for (ThreadsFx.Order one : ThreadsFx.Order.values()) if (one.id.equals(id)) return one;
        return ThreadsFx.Order.FIGHT;
    }

    static void set(LivingEntity you, Mob puppet, ThreadsFx.Order order, Vec3 at) {
        forget(puppet);
        puppet.getPersistentData().putString(ORDER, order.id);
        puppet.getPersistentData().store(AT, Vec3.CODEC, at);
        if (order == ThreadsFx.Order.WORK && !puppet.getPersistentData().contains("fool_trade")) puppet.getPersistentData().putInt("fool_trade", Math.floorMod(Puppets.of(you).indexOf(puppet), TRADES.size()));
        Marionette.send(puppet, null);
        puppet.getNavigation().stop();
    }

    static Vec3 place(Mob puppet) { return puppet.getPersistentData().read(AT, Vec3.CODEC).orElse(puppet.position()); }

    static void thinks(LivingEntity you, Mob puppet) {
        if (!(puppet.level() instanceof ServerLevel sl)) return;
        if (Parasite.parasiteIn(puppet) instanceof net.minecraft.server.level.ServerPlayer rider && ParasiteControl.isSteering(rider)) return;
        ThreadsFx.Order order = of(puppet);
        Does does = ORDERS.get(order).does;
        if (does != null) does.does(you, puppet, sl);
        if (puppet.getTarget() != null) PuppetPowers.uses(you, puppet, sl);
    }

    // ---------- what they do ----------

    private static void goes(Mob puppet, Vec3 at) { puppet.getNavigation().moveTo(at.x, at.y, at.z, 1.15); }

    private static void follows(LivingEntity you, Mob puppet) { if (puppet.level() == you.level() && puppet.distanceTo(you) > FOLLOWS) goes(puppet, you.position()); }

    /** Whom you struck last, whoever struck you, whoever struck it. */
    static @Nullable LivingEntity prey(LivingEntity you, Mob puppet) {
        LivingEntity struck = you instanceof Mob mob ? mob.getTarget() : you.tickCount - you.getLastHurtMobTimestamp() < 400 ? you.getLastHurtMob() : null;
        for (LivingEntity one : new LivingEntity[]{struck, you.getLastHurtByMob(), puppet.getTarget(), puppet.getLastHurtByMob()})
            if (one != null && one.isAlive() && one.level() == puppet.level() && one.distanceTo(puppet) < SEES * 2 && one != you && !Puppets.isOf(one, you) && !Spells.isFriend(you, one)) return one;
        return null;
    }

    private static void fights(LivingEntity you, Mob puppet, ServerLevel sl) {
        LivingEntity prey = prey(you, puppet);
        if (prey != null && Marionette.send(puppet, prey)) return;
        Marionette.send(puppet, null);
        follows(you, puppet);
    }

    static void alive(LivingEntity you, Mob puppet) {
        Lies.Lie lie = ALIVE.get(puppet.getUUID());
        if (lie == null || lie.over) ALIVE.put(puppet.getUUID(), Lies.of(you, puppet, "puppet").free().sound().lasts(1000000).every(Lies::harmless).put());
    }

    private static void carries(LivingEntity you, Mob puppet, ServerLevel sl) {
        Marionette.send(puppet, null);
        BlockPos pos = BlockPos.containing(place(puppet));
        Container chest = HopperBlockEntity.getContainerAt(sl, pos);
        if (puppet.getFirstPassenger() instanceof ItemEntity item) {
            Vec3 to = chest != null ? Vec3.atBottomCenterOf(pos) : you.position();
            if (chest == null && you.level() != sl) return;
            if (puppet.position().distanceTo(to) > 2.5) {
                goes(puppet, to);
                return;
            }
            item.stopRiding();
            item.setNoPickUpDelay();
            if (chest == null) {
                item.snapTo(you.position());
                return;
            }
            ItemStack left = HopperBlockEntity.addItem(null, chest, item.getItem().copy(), Direction.UP);
            if (left.isEmpty()) item.discard();
            else item.setItem(left);
            return;
        }
        ItemEntity next = null;
        for (ItemEntity one : sl.getEntitiesOfClass(ItemEntity.class, puppet.getBoundingBox().inflate(CARRIES), one -> one.isAlive() && !one.isPassenger() && !one.hasPickUpDelay()))
            if ((chest != null || one.distanceTo(you) > 3) && (next == null || one.distanceToSqr(puppet) < next.distanceToSqr(puppet))) next = one;
        if (next == null) follows(you, puppet);
        else if (puppet.distanceTo(next) > 1.6 + puppet.getBbWidth() / 2) goes(puppet, next.position());
        else next.startRiding(puppet, true, false);
    }

    private static void works(LivingEntity you, Mob puppet, ServerLevel sl) {
        Marionette.send(puppet, null);
        alive(you, puppet);
        if (puppet.tickCount % 40 >= 20 || Provoked.within(puppet, you, 1)) return;
        Vec3 home = place(puppet);
        BlockPos around = BlockPos.containing(home);
        if (sl.isDarkOutside()) {                                                                         // to bed
            if (puppet.isSleeping()) return;
            BlockPos bed = sl.getPoiManager().findClosest(type -> type.is(PoiTypes.HOME), pos -> !sl.getBlockState(pos).getOptionalValue(net.minecraft.world.level.block.BedBlock.OCCUPIED).orElse(true), around, (int) WORKS, PoiManager.Occupancy.ANY).orElse(null);
            if (bed == null) {
                if (puppet.position().distanceTo(home) > 3) goes(puppet, home);
            } else if (puppet.position().distanceTo(Vec3.atCenterOf(bed)) < 2.2) puppet.startSleeping(bed);
            else goes(puppet, Vec3.atBottomCenterOf(bed));
            return;
        }
        if (puppet.isSleeping()) puppet.stopSleeping();
        if (puppet.getRandom().nextInt(4) == 0) {                                                         // a word with the neighbours
            goes(puppet, home.add(puppet.getRandom().nextInt(13) - 6, 0, puppet.getRandom().nextInt(13) - 6));
            return;
        }
        Trade trade = trade(puppet);
        BlockPos at = BlockPos.findClosestMatch(around, 12, 4, pos -> sl.getBlockState(pos).is(trade.at)).orElse(null);
        if (at != null && puppet.position().distanceTo(Vec3.atCenterOf(at)) > 2) goes(puppet, Vec3.atBottomCenterOf(at));
        else if (at != null) {
            puppet.getLookControl().setLookAt(Vec3.atCenterOf(at));
            puppet.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }

    static Trade trade(Mob puppet) { return TRADES.get(Math.floorMod(puppet.getPersistentData().getIntOr("fool_trade", 0), TRADES.size())); }

    /** How many of somebody's puppets live and work somewhere as if they were people. */
    static int working(LivingEntity you) { return (int) Puppets.of(you).stream().filter(one -> of(one) == ThreadsFx.Order.WORK).count(); }

    /** The order it had is over. */
    static void forget(Mob puppet) {
        Lies.Lie lie = ALIVE.remove(puppet.getUUID());
        if (lie != null) lie.end();
        if (puppet.isSleeping()) puppet.stopSleeping();
        if (puppet.getFirstPassenger() instanceof ItemEntity item) item.stopRiding();
        for (TakeThreads.Hold hold : TakeThreads.by(puppet)) TakeThreads.ends(hold, false);
        if (puppet.level() instanceof ServerLevel sl) Eyes.all(sl).clear(puppet, FoolPathway.tag("guards", puppet));
    }

    static void stops() { ALIVE.clear(); }
}
