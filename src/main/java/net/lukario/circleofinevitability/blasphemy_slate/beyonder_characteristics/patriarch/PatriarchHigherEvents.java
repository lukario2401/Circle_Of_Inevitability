package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Statue;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/** What keys 5 and 6 listen to. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class PatriarchHigherEvents {

    static final String GATE = "patriarch_castle_gate";
    /** What each has suffered lately, for how Survival ends. */
    private static final Map<UUID, Deque<float[]>> SUFFERED = new HashMap<>();
    /** Gone home for good (Fulfilment ended). */
    static final String GONE_HOME = "patriarch_gone_home";

    static {
        Spells.addMoveImmunity(one -> PatriarchPriest.answered(one, "mangrove"));
        // Knowledge: it has to look, every ability cast within 16 blocks holds it for a second
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(16), one -> one != caster)) {
                if (Craving.of(one, Desire.KNOWLEDGE) < Craving.PULL) continue;
                Spells.face(one, caster.getEyePosition());
                Statue.hold(one, "patriarch_must_look", 20, 0f);
            }
        });
    }

    private PatriarchHigherEvents() {}

    /** The last spell blow each creature dealt, for how Knowledge ends. */
    private static final Map<UUID, Float> LAST_SPELL = new HashMap<>();

    static float lastSpell(LivingEntity one) {
        return LAST_SPELL.getOrDefault(one.getUUID(), 0f);
    }

    static float suffered(LivingEntity one) {
        float total = 0;
        Deque<float[]> mine = SUFFERED.get(one.getUUID());
        if (mine != null) for (float[] blow : mine) if (one.level().getGameTime() - blow[0] <= 100) total += blow[1];
        return total;
    }

    @SubscribeEvent
    public static void onHigherServerTick(TickEvent.ServerTickEvent.Post event) {
        Treants.tick();
        WoodenCastle.tick();
        if (event.server().getTickCount() % 20 == 0) {
            Cue.second();
            WoodenCastle.second();
            Desire.Gluttony.devour();
        }
    }

    @SubscribeEvent
    public static void onHigherPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        PatriarchPriest.tick(player, sl);
        if (!Patriarch.isPatriarch(player, Patriarch.FALLEN_TREE)) {
            if (player.tickCount % 20 == 0) TreePassives.check(player);
            return;
        }
        if (player.tickCount % 20 == 0) {
            HostTree.second(player);
            TreePassives.second(player, sl);
        }
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onHigherAttacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        // a blow at a Creaking treant's look lands on the treant
        if (victim instanceof Creaking && victim.entityTags().contains(Treants.TAG)) {
            Mob body = Treants.behind(victim);
            if (body != null && victim.level() instanceof ServerLevel sl) body.hurtServer(sl, event.getSource(), event.getAmount());
            return true;
        }
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return false;
        // Survival, above half health: it strikes half as often
        if (Craving.of(attacker, Desire.SURVIVAL) >= Craving.PULL && attacker.getHealth() >= attacker.getMaxHealth() / 2
                && attacker.getRandom().nextBoolean() && !Spells.isSpellHit(victim)) return true;
        if (PatriarchPriest.answered(victim, "cherry") && victim.getRandom().nextFloat() < 0.25f) {
            if (victim.level() instanceof ServerLevel sl) PatriarchFx.on(sl, "flower_burst", victim, 0.6, 10);
            return true;
        }
        return victim instanceof ServerPlayer player && TreePassives.untouched(player, event.getSource());
    }

    @SubscribeEvent
    public static void onHigherHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity one && one != victim ? one : null;
        if (Statue.isHeld(victim, PatriarchPriest.STRIPPED)) Statue.shorten(victim, PatriarchPriest.STRIPPED, 20);
        if (WoodenCastle.isGate(victim) && attacker instanceof ServerPlayer player && Patriarch.sequenceOfAny(player) <= 2) event.setAmount(event.getAmount() * 5);
        if (victim instanceof ServerPlayer player) {
            for (PrayerTree tree : PatriarchPriest.prayers(player)) tree.struck(player, attacker, event);
            if (event.getSource().is(DamageTypeTags.IS_FIRE) && Patriarch.isPatriarch(player, Patriarch.FALLEN_TREE)) event.setAmount(event.getAmount() * 1.25f);
        } else if (PatriarchPriest.PRAYERS.size() > 0 && victim.level() instanceof ServerLevel sl) {
            // the oak keeps friends near whoever prayed
            for (ServerPlayer player : sl.players())
                if (PatriarchPriest.answered(player, "oak") && player.distanceToSqr(victim) <= 64 && Spells.isFriend(player, victim))
                    event.setAmount(event.getAmount() * 0.75f);
        }
        if (attacker instanceof ServerPlayer player) {
            for (PrayerTree tree : PatriarchPriest.prayers(player)) tree.strikes(player, victim, event);
            event.setAmount(event.getAmount() * TreePassives.strength(player, victim));
        }
        PrayerTree mine = Treants.treeOf(attacker);
        if (mine != null) {
            Treants.swung((Mob) attacker);
            mine.treantStrikes((Mob) attacker, victim, event);
        }
        PrayerTree struck = Treants.treeOf(victim);
        if (struck != null && attacker != null) struck.treantStruck((Mob) victim, attacker, event);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHigherDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0) return;
        if (event.getSource().getEntity() instanceof LivingEntity by && by != victim && Spells.isSpellHit(victim))
            LAST_SPELL.put(by.getUUID(), event.getAmount());
        if (event.getSource().getEntity() != null) {
            Deque<float[]> mine = SUFFERED.computeIfAbsent(victim.getUUID(), id -> new ArrayDeque<>());
            mine.addLast(new float[]{victim.level().getGameTime(), event.getAmount()});
            while (mine.size() > 20) mine.removeFirst();
            if (victim.level() instanceof ServerLevel sl) Cue.happened(victim, "hurt", sl);
        }
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onHigherDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return false;
        if (PatriarchSpirit.saves(dead, event.getSource())) return true;
        if (event.getSource().getEntity() instanceof ServerPlayer killer) TreePassives.won(killer);
        return false;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHigherGone(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return;
        SUFFERED.remove(dead.getUUID());
        LAST_SPELL.remove(dead.getUUID());
        PatriarchSpirit.forget(dead);
        if (dead instanceof ServerPlayer player) {
            PatriarchPriest.forget(player);
            WoodenCastle.fall(player.getUUID());
        }
    }

    /** The azalea: what you kill drops twice as much. */
    @SubscribeEvent
    public static void onHigherDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() instanceof Player
                || !PatriarchPriest.answered(player, "azalea")) return;
        for (ItemEntity item : List.copyOf(event.getDrops()))
            event.getDrops().add(new ItemEntity(item.level(), item.getX(), item.getY(), item.getZ(), item.getItem().copy()));
    }

    @SubscribeEvent
    public static boolean onHigherTarget(LivingChangeTargetEvent event) {
        LivingEntity one = event.getEntity();
        LivingEntity wanted = event.getNewTarget();
        if (wanted == null || one.level().isClientSide()) return false;
        if (one.getPersistentData().getBooleanOr(GONE_HOME, false)) return true;
        return wanted instanceof Player player && TreePassives.notFound(player, one);
    }

    @SubscribeEvent
    public static void onHigherBreakSpeed(PlayerEvent.BreakSpeed event) {
        event.getPosition().ifPresent(at -> {
            for (HostTree.Host host : HostTree.HOSTS.values())
                if (host.at.equals(at) && host.level == event.getEntity().level()) event.setNewSpeed(Math.min(event.getNewSpeed(), 0.6f));   // 5 seconds
        });
    }

    @SubscribeEvent
    public static void onHigherStrikesTree(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        for (Map.Entry<UUID, HostTree.Host> one : HostTree.HOSTS.entrySet())
            if (one.getValue().level == sl && one.getValue().at.equals(event.getPos()) && sl.getServer().getPlayerList().getPlayer(one.getKey()) instanceof ServerPlayer owner
                    && owner != event.getEntity()) HostTree.struck(owner, one.getValue());
    }

    /** Sneak and use a friend, a pet or a villager: they are the one you chose as yours. */
    @SubscribeEvent
    public static void onHigherChoose(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isShiftKeyDown() && event.getTarget() instanceof LivingEntity one
                && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty()) TreePassives.choose(player, one);
    }

    @SubscribeEvent
    public static void onHigherUse(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItemStack().is(net.minecraft.tags.ItemTags.BOOKSHELF_BOOKS))
            TreePassives.read(player);
    }

    /** A Creaking look left over from before a restart. */
    @SubscribeEvent
    public static boolean onHigherJoin(EntityJoinLevelEvent event) {
        return !event.getLevel().isClientSide() && event.loadedFromDisk() && event.getEntity().entityTags().contains(Treants.TAG);
    }

    @SubscribeEvent
    public static void onHigherLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        PatriarchPriest.forget(player);
        PatriarchSpirit.forget(player);
        HostTree.HOSTS.remove(player.getUUID());
        WoodenCastle.fall(player.getUUID());
    }

    @SubscribeEvent
    public static void onHigherServerStops(ServerStoppingEvent event) {
        HostTree.HOSTS.clear();
        Cue.stops();
        PatriarchSpirit.stops();
        PatriarchPriest.stops();
        Treants.stops();
        WoodenCastle.stops();
        Desire.stopsHigher();
        SUFFERED.clear();
        LAST_SPELL.clear();
    }
}
