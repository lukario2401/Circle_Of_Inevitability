package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HitForecast;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Statue;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/** What Sequences 2 to 0 listen to, the passives of 3 to 0, and prayers. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PatriarchHighestEvents {

    static final int PRAYER_HEARING = 256;
    private static final String MOTHER = "patriarch_mother_tree_of_desire";
    /** Who has hesitated before whom (Beautiful). */
    private static final Set<String> HESITATED = new HashSet<>();
    /** Victory: the blows that have landed. */
    private static final Map<UUID, Integer> VICTORIES = new HashMap<>();
    /** Whose orders were heard last time (restless Domination). */
    private static final Set<UUID> DEAF_ONCE = new HashSet<>();
    private record Prayer(UUID worshipper, long until) {}
    private static final Map<UUID, Prayer> HEARD = new HashMap<>();
    private static boolean sharing;

    static {
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            if (caster instanceof LivingEntity one) PatriarchFather.heard(sl, one.position(), one, PatriarchFather.ABILITY);
        });
    }

    private PatriarchHighestEvents() {}

    // ---- Prayers

    static void prayed(ServerPlayer worshipper, String deity) {
        if (!deity.endsWith("the_mother_tree_of_desire") || !(worshipper.level() instanceof ServerLevel sl)) return;
        for (ServerPlayer player : sl.players()) {
            if (player == worshipper || !Patriarch.isPatriarch(player, Patriarch.PRIEST) || player.distanceToSqr(worshipper) > PRAYER_HEARING * PRAYER_HEARING) continue;
            HEARD.put(player.getUUID(), new Prayer(worshipper.getUUID(), sl.getGameTime() + 1200));
            Spells.tell(player, Component.literal(worshipper.getDisplayName().getString() + " prays to the Mother Tree. Call on her within a minute to answer."));
        }
    }

    /** The Mother Tree was called: whoever prayed is given something. */
    static void answerPrayer(ServerPlayer player) {
        Prayer prayer = HEARD.remove(player.getUUID());
        if (prayer == null || prayer.until < player.level().getGameTime()) return;
        ServerPlayer worshipper = ((ServerLevel) player.level()).getServer().getPlayerList().getPlayer(prayer.worshipper);
        if (worshipper == null) return;
        Healing.apply(player, worshipper, 12f);
        Spells.giveSpirituality(worshipper, Spells.maxSpiritualityOf(worshipper) * 0.2f);
        Spells.tell(worshipper, Component.literal("Your prayer is answered."));
    }

    // ---- ticking

    @SubscribeEvent
    public static void onHighestServerTick(TickEvent.ServerTickEvent.Post event) {
        Match.tickAll();
        PatriarchFather.tick();
        int tick = event.server().getTickCount();
        if (tick % 10 == 0) for (ServerLevel level : event.server().getAllLevels()) PatriarchFather.steps(level);
        if (tick % 20 == 0) {
            PatriarchCupid.second(event.server().overworld());
            PatriarchLeviathan.second();
            EnviousThing.second(event.server());
            PatriarchFather.second();
        }
    }

    @SubscribeEvent
    public static void onHighestPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl) || player.tickCount % 10 != 0
                || !Patriarch.isPatriarch(player, Patriarch.SUPPLICANT)) return;
        // moved on from Survival and knowledge: a warning before a blow that would kill
        if (SoulCore.getSequence(player) < Patriarch.SUPPLICANT) {
            HitForecast.Blow worst = HitForecast.worst(player, sl, 24, 25);
            if (worst != null && worst.damage() >= player.getHealth() + player.getAbsorptionAmount()) {
                player.sendOverlayMessage(Component.literal("A blow is coming that would kill you."));
                Spells.sound(sl, player.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1f, 0.6f);
            }
        }
        // Perpetual Blatherer
        if (player.tickCount % 20 == 0 && Patriarch.isPatriarch(player, Patriarch.FATHER))
            for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), 32)) {
                Craving.Want most = Craving.strongest(one);
                Craving.add(player, one, most != null ? most.desire : Desire.natureOf(one), 1, Patriarch.FATHER);
            }
    }

    // ---- blows

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onHighestAttacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        if (PatriarchLeviathan.feelsNothing(victim) && event.getAmount() < 8 && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return false;
        if (PatriarchCupid.cannotStrike(attacker, victim)) return true;
        // Beautiful: the first time, they hesitate
        if (victim instanceof ServerPlayer player && Patriarch.isPatriarch(player, Patriarch.CUPID)
                && HESITATED.add(attacker.getUUID() + " " + player.getUUID()) && !Spells.isSpellHit(victim)) {
            Statue.hold(attacker, "patriarch_beautiful", Spells.isBoss(attacker) ? 20 : 40, 0f);
            return true;
        }
        return Match.has(victim, "luck") && victim.getRandom().nextFloat() < 0.25f;
    }

    @SubscribeEvent
    public static void onHighestHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        float amount = event.getAmount();
        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity one && one != victim ? one : null;
        PatriarchFather.struck(victim);
        if (attacker != null) {
            PatriarchLeviathan.struck(victim);
            boolean direct = event.getSource().getDirectEntity() == attacker;
            // the Leviathan bites for 60
            if (direct && !Spells.isSpellHit(victim) && attacker instanceof Player player && Form.isIn(player, PatriarchForms.LEVIATHAN))
                amount = Math.max(amount, 60f);
            amount *= PatriarchLeviathan.envious(attacker);
            if (Match.has(attacker, "killing")) amount *= 1.5f;
            if (Match.has(attacker, "luck") && attacker.getRandom().nextFloat() < 0.25f) amount *= 1.5f;
            if (Match.has(attacker, "victory")) {
                int landed = VICTORIES.merge(attacker.getUUID(), 1, Integer::sum);
                amount *= Math.min(2f, 1 + 0.1f * (landed - 1));
                Healing.apply(attacker, attacker, 2f);
            } else VICTORIES.remove(attacker.getUUID());
            // Cold scales: blades and arrows slide off
            if (Patriarch.isPatriarch(victim, Patriarch.LEVIATHAN)
                    && (event.getSource().getDirectEntity() instanceof Projectile || direct && !attacker.getMainHandItem().isEmpty())) amount *= 0.7f;
            // Father of All: a Beyonder who lifts a hand against their father does half, and the rest comes back
            if (PatriarchFather.fatherOf(attacker) == victim && (attacker instanceof Player || Beyonders.isBeyonder(attacker))) {
                amount *= 0.5f;
                PatriarchPriest.backAt(victim, attacker, amount);
            }
            // the favourites
            if (victim.level() instanceof ServerLevel sl)
                for (ServerPlayer father : sl.players())
                    if (father != victim && PatriarchFather.fatherOfAll(father) && Spells.isFriend(father, victim) && father.distanceToSqr(victim) <= 64 * 64)
                        amount *= 0.7f;
        }
        event.setAmount(amount);
        // what hurts one of a match hurts the other for half
        Match.Running match = Match.running(victim, "somebody");
        if (!sharing && match != null && match.other != null && attacker != null) {
            LivingEntity other = match.who == victim ? match.other : match.who;
            LivingEntity from = match.caster;
            float half = amount / 2;
            if (other.isAlive() && other.level() instanceof ServerLevel sl) net.lukario.circleofinevitability.combat.Later.run(sl, 1, () -> {
                if (!other.isAlive()) return;
                sharing = true;
                try {
                    other.invulnerableTime = 0;
                    Spells.strikeTrue(from, other, half);
                } finally {
                    sharing = false;
                }
            });
        }
    }

    @SubscribeEvent
    public static boolean onHighestTarget(LivingChangeTargetEvent event) {
        LivingEntity one = event.getEntity(), wanted = event.getNewTarget();
        if (wanted == null || one.level().isClientSide()) return false;
        if (PatriarchCupid.cannotStrike(one, wanted)) return true;
        Match.Running match = Match.running(one, "somebody");
        if (match != null && (match.who == wanted || match.other == wanted)) return true;
        if (PatriarchFather.fatherOf(one) == wanted && !Beyonders.isBeyonder(one) && !Spells.isBoss(one)) return true;
        // Domination, restless: those who serve you listen only every other time
        if (one instanceof Mob mob && PatriarchCupid.LOVE_GROUP.equals(Marionette.groupOf(mob))
                && mob.level() instanceof ServerLevel sl && sl.getPlayerByUUID(Marionette.masterId(mob)) instanceof ServerPlayer master
                && SoulCore.getSequence(master) == Patriarch.LEVIATHAN && OwnDesire.restless(master) > 0 && !DEAF_ONCE.remove(mob.getUUID())) {
            DEAF_ONCE.add(mob.getUUID());
            return true;
        }
        // moved on from Domination: weaker creatures do not strike you first
        return wanted instanceof Player player && Patriarch.isPatriarch(player, Patriarch.FATHER) && one.getLastHurtByMob() != player
                && !Spells.isBoss(one) && SequenceGap.of(player, one) > 0;
    }

    // ---- what makes a sound

    @SubscribeEvent
    public static void onHighestJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity().level() instanceof ServerLevel sl && !event.getEntity().isShiftKeyDown())
            PatriarchFather.heard(sl, event.getEntity().position(), event.getEntity(), PatriarchFather.DOOR);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHighestBlow(LivingDamageEvent event) {
        if (event.getEntity().level() instanceof ServerLevel sl && event.getSource().getEntity() instanceof LivingEntity attacker
                && event.getSource().getDirectEntity() != null && !Spells.isSpellHit(event.getEntity()))
            PatriarchFather.heard(sl, event.getEntity().position(), attacker, PatriarchFather.BLOW);
    }

    @SubscribeEvent
    public static void onHighestBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel sl)
            PatriarchFather.heard(sl, net.minecraft.world.phys.Vec3.atCenterOf(event.getPos()), event.getPlayer(), PatriarchFather.DOOR);
    }

    @SubscribeEvent
    public static void onHighestPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel sl)
            PatriarchFather.heard(sl, net.minecraft.world.phys.Vec3.atCenterOf(event.getPos()), null, PatriarchFather.DOOR);
    }

    @SubscribeEvent
    public static void onHighestBlast(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel sl) PatriarchFather.heard(sl, event.getExplosion().center(), null, PatriarchFather.BLAST);
    }

    /** Its arrows envy the birds. */
    @SubscribeEvent
    public static boolean onHighestShot(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof Projectile shot) || !(shot.getOwner() instanceof LivingEntity one))
            return false;
        Long until = EnviousThing.BIRDS.get(one.getUUID());
        if (until == null || until <= one.level().getGameTime()) return false;
        PatriarchFx.on((ServerLevel) event.getLevel(), "envy_wings", one, 1.1, 20);
        return true;
    }

    // ---- ends

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHighestDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return;
        PatriarchFather.died(dead);
        forget(dead);
        if (dead instanceof Player player) PatriarchFather.dead(player);
    }

    @SubscribeEvent
    public static void onHighestLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        forget(event.getEntity());
        PatriarchCupid.empty(event.getEntity());
        HEARD.remove(event.getEntity().getUUID());
    }

    private static void forget(LivingEntity one) {
        Match.forget(one);
        PatriarchCupid.forget(one);
        PatriarchLeviathan.forget(one);
        EnviousThing.forget(one);
        PatriarchFather.forget(one);
        VICTORIES.remove(one.getUUID());
        DEAF_ONCE.remove(one.getUUID());
        HESITATED.removeIf(pair -> pair.contains(one.getUUID().toString()));
    }

    @SubscribeEvent
    public static void onHighestServerStops(ServerStoppingEvent event) {
        PatriarchCupid.stops();
        PatriarchLeviathan.stops();
        EnviousThing.stops();
        PatriarchFather.stops();
        HESITATED.clear();
        VICTORIES.clear();
        DEAF_ONCE.clear();
        HEARD.clear();
    }
}
