package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Rewind;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

/** Everything of the Fool Pathway that listens to the world. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class FoolEvents {

    private FoolEvents() {}

    // ---------- time ----------

    @SubscribeEvent
    public static void onFoolServerTick(TickEvent.ServerTickEvent.Post event) {
        var server = event.server();
        long time = server.getTickCount();
        FiveEyes.tick(server);
        Lies.tick(server);
        JamFate.tick(server, time);
        SevenLights.tick(time);
        Sentences.tick(server);
        Smile.tick();
        HideAThing.tick(time);
        FalseThought.tick(server, time);
        ControlFlames.tick(time);
        LendAConcept.tick(time);
        TakeThreads.tick();
        ChangeThePlace.tick();
        SomethingIsWrong.tick();
        HallOfPeople.tick(time);
        MakeAWish.tick(time);
        TheCurtain.tick();
        Kingdom.tick();
        CallItUp.tick();
        FogAndFrost.tick();
        Scenes.tick();
        if (time % 20 == 0) FoolPermissions.sweep(server, server.overworld().getGameTime());
        if (time % 200 != 0) return;
        long now = server.overworld().getGameTime();
        Deck.sweep(now);
        DamageTransfer.sweep(now);
    }

    @SubscribeEvent
    public static void onFoolPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        FoolPermissions.tick(player, sl);
        SleightOfHand.tick(player, player.tickCount);
        Yesterday.tick(player);
        HideInTheFog.tick(player, sl);
        if (!FoolPathway.isFool(player, 9)) {
            if (player.tickCount % 20 == 0) FoolPassives.left(player);
            if (BodyAndSpirit.is(player)) BodyAndSpirit.ends(player);
            ThroughItsEyes.tick(player);
            return;
        }
        int time = player.tickCount;
        FoolPassives.tick(player, sl);
        FoolForms.tick(player);
        SpiritVision.tick(player, sl, time);
        Dowsing.tick(player, sl, time);
        Dreams.tick(player, sl, time);
        SpiritWalk.tick(player, sl, time);
        PaperDaggers.tick(player, sl);
        Somersault.tick(player);
        Figurines.tick(player, time);
        FlamingJump.tick(player, sl, time);
        if (time % 20 == 0 && FoolPathway.isFool(player, 2)) Rewind.remember(player, 10);
        TakeAFace.tick(player, sl);
        NoFace.tick(player, sl);
        Bookmark.tick(player, sl);
        BodyAndSpirit.tick(player, sl);
        ThroughItsEyes.tick(player);
        Puppets.tick(player, sl);
        WormOfSpirit.tick(player);
        GoUnseen.tick(player, sl);
        GrantAWish.tick(player, sl);
        Acquaintances.tick(player, sl);
        if (time % 20 == 0) StruckByAMiracle.shows(player);
        if (time % 40 == 0 && FoolPathway.isFool(player, 5) && !Bookmark.is(player)) for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16), one -> one != player && one.isAlive() && player.hasLineOfSight(one) && !Puppets.is(one) && FiveEyes.most(player, one) > 1)) ThreadsFx.threads(player, one, 45, FoolPathway.tag("seen", one));
    }

    /** Creatures: one that wears a villager's face, and one that finds bread with a thread in it. */
    @SubscribeEvent
    public static void onFoolCreatureTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.tickCount % 40 != 3 || !(mob.level() instanceof ServerLevel sl)) return;
        FoolMobs.wearsAFace(mob);
        if (!Puppets.is(mob)) OldThreads.grazes(mob, sl);
    }

    // ---------- a blow ----------

    private static @Nullable LivingEntity by(DamageSource source, LivingEntity victim) { return source.getEntity() instanceof LivingEntity one && one != victim ? one : null; }

    /** Does it reach them at all? */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onFoolAttacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity(), attacker = by(event.getSource(), victim);
        if (victim.level().isClientSide() || Smile.billing || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && (FlamingJump.unburnt(victim) || ControlFlames.spares(victim, event.getSource()))) return true;
        if (Coin.trapless(victim, event.getSource())) return true;
        if (BodyAndSpirit.goesThrough(attacker, victim) || HideInTheFog.unreachable(attacker, victim)) return true;
        if (attacker == null) return false;
        if (FoolForms.misses(attacker, victim, event.getSource())) return true;
        if (FoolPermissions.idle(attacker) || FoolPermissions.comesApart(attacker, event.getSource())) return true;
        FiveEyes.deed(attacker);
        ChangeThePlace.loud(attacker);
        if (Somersault.turns(victim) || Reveal.bows(victim)) return true;
        if (Sentences.friendly(attacker, victim) || SevenLights.stops(attacker, victim) || JamFate.misses(attacker, victim)) return true;
        if (HideAThing.touched(attacker, victim)) return true;
        if (AnotherTarget.hitsAnother(attacker, victim, event.getAmount())) return true;
        if (FoolPermissions.landsElsewhere(attacker, victim, event.getAmount())) return true;
        if (SomethingIsWrong.wrongPerson(attacker, victim, event.getAmount())) return true;
        if (Lies.is(victim) != null) Lies.struck(victim, attacker);
        return FiveEyes.goesPast(attacker, victim);
    }

    /** How hard is it? */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onFoolHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0 || Smile.billing) return;
        LivingEntity attacker = by(event.getSource(), victim);
        float amount = event.getAmount();
        if (attacker != null) {
            amount *= FoolPassives.strikes(attacker) * JamFate.times(attacker) * FlamingJump.strikes(attacker) * LendAConcept.gives(attacker) * TakeThreads.strikes(attacker) * Bookmark.strikes(attacker) * MakeAWish.strikes(attacker) * TheCurtain.strikes(attacker, victim) * Yesterday.strikes(attacker) * CallItUp.strikes(attacker) * FoolForms.strikes(attacker, victim);
            if (WipeTheFace.noHands(attacker)) amount *= .5f;
            if (SevenLights.leaden(attacker)) amount *= .5f;
        }
        amount = FoolPassives.takes(victim, event.getSource(), amount);
        amount = FoolForms.softens(victim, event.getSource(), amount * LendAConcept.takes(victim, event.getSource().getEntity()));
        if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount = DamageTransfer.before(victim, amount);
        if (attacker != null && FoolPathway.striker == attacker) amount = Math.min(amount, FoolPathway.most(attacker, victim));
        event.setAmount(amount);
    }

    /** What would land, before it does: a Smile laughs at it, and paper takes it. */
    @SubscribeEvent(priority = Priority.LOW)
    public static boolean onFoolSaved(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0) return false;
        return Smile.takes(victim, event.getSource(), event.getAmount()) || Figurines.takes(victim, event.getSource(), event.getAmount()) || FoolMobs.takes(victim, event.getSource());
    }

    /** What has really arrived. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onFoolDamaged(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0) return;
        float amount = event.getAmount();
        LivingEntity attacker = by(event.getSource(), victim);
        FiveEyes.struck(victim, attacker);
        Dreams.struck(victim);
        TheStar.struck(victim, amount);
        TakeThreads.hurt(victim, amount);
        ThroughItsEyes.hurt(victim, amount);
        GrantAWish.hurt(victim, amount);
        DamageTransfer.wounded(victim, event.getSource().getEntity(), amount);
        JamFate.wears(victim, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        if (attacker == null) return;
        GoUnseen.struck(attacker);
        HallOfPeople.struck(victim);
        FoolMatchups.struck(victim, attacker, event.getSource(), amount);
        Acquaintances.fought(attacker, victim);
        Deck.hurt(victim, attacker, amount);
        ChangeThePlace.blow(attacker, victim);
        JamFate.wears(attacker, EquipmentSlot.MAINHAND);
        if (FoolPathway.striker != attacker) return;
        FoolPathway.landed = amount;
        if (FoolPathway.blamed != null && victim instanceof Mob mob) blames(mob, attacker, FoolPathway.blamed);
    }

    /** Somebody else has done it: whoever was struck turns on them, or on nobody. */
    private static void blames(Mob mob, LivingEntity you, LivingEntity other) {
        LivingEntity had = mob.getTarget();
        Later.run((ServerLevel) mob.level(), 1, () -> {
            if (!mob.isAlive()) return;
            if (mob.getLastHurtByMob() == you) mob.setLastHurtByMob(other == mob ? null : other);
            Provoked.forgive(mob, you);
            if (had != you && mob.getTarget() == you) mob.setTarget(null);
            if (other != mob) mob.setTarget(other);
        });
    }

    // ---------- death ----------

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onFoolDies(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        if (victim instanceof ServerPlayer player && (Figurines.heart(player, event.getSource()) || Figurines.getsUpAs(player, event.getSource()))) return true;
        if (!Smile.billing && JamFate.endsWell(victim)) {
            victim.setHealth(Math.max(1, DeathSaves.healthBefore(victim, 1)));
            return true;
        }
        if (victim instanceof Mob mob && Puppets.is(mob) && WormOfSpirit.getsUp(mob) || LetThemOut.keeps(victim)) return true;
        if (FoolForms.saves(victim, event.getSource())) return true;
        if (victim instanceof ServerPlayer player && ChangePlaces.saves(player, event.getSource())) return true;
        return Sentences.cannotDie(victim) || Sentences.isBack(victim, event.getSource().getEntity()) || FoolPermissions.wakes(victim, event.getSource()) || GettingUp.saves(victim, event.getSource());
    }

    /** Last of all: something has kept them alive. */
    @SubscribeEvent(priority = Priority.MONITOR)
    public static void onFoolEscapes(LivingDeathEvent event, boolean wasCancelled) { if (wasCancelled && !event.getEntity().level().isClientSide()) FoolPermissions.escapes(event.getEntity()); }

    @SubscribeEvent(priority = Priority.MONITOR)
    public static void onFoolTotem(net.minecraftforge.event.entity.living.LivingUseTotemEvent event, boolean wasCancelled) { if (!wasCancelled && !event.getEntity().level().isClientSide()) FoolPermissions.escapes(event.getEntity()); }

    /** It is really dead: after everything above that could have saved it, before its threads are taken off it (status/Marionette). */
    @SubscribeEvent(priority = (byte) (Priority.NORMAL + 10))
    public static void onFoolDead(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return;
        TakeThreads.forget(victim);
        FogAndFrost.died(victim);
        Acquaintances.died(victim, event.getSource().getEntity());
        CallItUp.died(victim, event.getSource().getEntity() instanceof LivingEntity by ? by : null);
        Yesterday.forget(victim);
        FogAndFrost.forget(victim);
        Scenes.forget(victim);
        CallItUp.forget(victim);
        GrantAWish.died(victim, event.getSource().getEntity(), sl);
        GoUnseen.forget(victim);
        SomethingIsWrong.forget(victim);
        MakeAWish.forget(victim);
        FoolMatchups.eaten(victim, event.getSource().getEntity() instanceof LivingEntity by ? by : null);
        FoolDeeds.dies(victim, event.getSource().getEntity() instanceof LivingEntity by ? by : null, sl);
        if (victim instanceof ServerPlayer player) {
            TakeAFace.off(player, true);
            Bookmark.forget(player);
            BodyAndSpirit.forget(player);
            NoFace.forget(player);
            ChangeThePlace.forget(player);
            HideInTheFog.forget(player);
        } else if (victim instanceof Mob mob) {
            OldThreads.died(mob, sl);
            if (Puppets.is(mob)) Puppets.died(mob);
        }
    }

    @SubscribeEvent
    public static void onFoolDrops(LivingDropsEvent event) {
        LivingEntity died = event.getEntity();
        if (!(died.level() instanceof ServerLevel sl)) return;
        if (CallItUp.is(died)) {                                                                          // it was never really here
            event.getDrops().clear();
            return;
        }
        ItemStack more = JamFate.worthIt(died, sl);
        if (!more.isEmpty()) event.getDrops().add(new ItemEntity(sl, died.getX(), died.getY() + .5, died.getZ(), more));
        event.getDrops().removeIf(drop -> SleightOfHand.isLent(drop.getItem()));
    }

    @SubscribeEvent
    public static boolean onFoolExperience(net.minecraftforge.event.entity.living.LivingExperienceDropEvent event) { return CallItUp.is(event.getEntity()); }

    /** From Sequence 1 on nobody blinks out of the fog of a Scholar of Yore. */
    @SubscribeEvent
    public static void onFoolBlinks(net.minecraftforge.event.entity.EntityTeleportEvent event) {
        if (event instanceof net.minecraftforge.event.entity.EntityTeleportEvent.TeleportCommand || !(event.getEntity() instanceof LivingEntity who) || !(FogAndFrost.blinks(who, event.getTarget()) instanceof net.minecraft.world.phys.Vec3 to)) return;
        event.setTargetX(to.x);
        event.setTargetY(to.y);
        event.setTargetZ(to.z);
    }

    // ---------- whom creatures want ----------

    @SubscribeEvent
    public static boolean onFoolSought(LivingChangeTargetEvent event) {
        LivingEntity mob = event.getEntity(), target = event.getNewTarget();
        if (target == null || mob.level().isClientSide()) return false;
        return TakeAFace.passes(target, mob) || Coin.peaceful(target, mob) || HideAThing.forgotten(target) || Sentences.friendly(mob, target) || FoolPermissions.idle(mob) || FoolPermissions.serves(mob, target) || FoolPermissions.unknown(mob, target);
    }

    // ---------- hands ----------

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onFoolSays(ServerChatEvent event) {
        if (GoUnseen.whispers(event.getPlayer(), event.getMessage())) return true;                       // nobody hears it, not even gods whose name you speak
        FoolPrayers.says(event.getPlayer(), event.getRawText());
        GrantAWish.prays(event.getPlayer(), event.getRawText());
        Sentences.typed(event.getPlayer(), event.getRawText());
        ChangeThePlace.loud(event.getPlayer());
        return false;
    }

    @SubscribeEvent
    public static void onFoolTurnsBack(net.minecraftforge.event.entity.living.LivingConversionEvent.Post event) { GrantAWish.turned(event.getEntity(), event.getOutcome()); }

    /** In the kingdom: whoever strikes a door breaks it open, and the walls are not for breaking. */
    @SubscribeEvent
    public static boolean onFoolStrikesADoor(PlayerInteractEvent.LeftClickBlock event) { return !event.getLevel().isClientSide() && Kingdom.forces(event.getEntity(), event.getPos()); }

    @SubscribeEvent
    public static boolean onFoolThanks(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getEntity() instanceof ServerPlayer you)) return false;
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getTarget() instanceof net.minecraft.world.entity.npc.villager.AbstractVillager) FoolDeeds.taken(you);
        if (event.getHand() == InteractionHand.MAIN_HAND && (Bookmark.touches(you, event.getTarget()) || TakeAFace.isYours(you, event.getTarget()) || CallItUp.touches(you, event.getTarget()))) return true;
        return GrantAWish.gives(you, event.getTarget(), event.getHand()) || Sentences.thanks(you, event.getTarget(), event.getHand());
    }

    @SubscribeEvent
    public static boolean onFoolTouches(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer you)) return false;
        FalseThought.touches(you, event.getPos());
        if (FalseThought.handsAreEmpty(you) || WipeTheFace.noHands(you) || FoolAscension.handsAreEmpty(you)) return true;
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getLevel().getBlockState(event.getPos()).is(net.minecraft.tags.BlockTags.BEDS) && TakeAFace.sleeps(you, event.getPos())) return true;
        SleightOfHand.opened(you, event.getPos());
        FoolMemory.opens(you, event.getPos());
        return event.getHand() == InteractionHand.MAIN_HAND && FoolPassives.lights(you, event.getPos(), event.getItemStack());
    }

    /** They trade with a face that is not theirs. */
    @SubscribeEvent
    public static void onFoolTrades(net.minecraftforge.event.entity.player.TradeWithVillagerEvent event) { if (event.getEntity() instanceof ServerPlayer you) FoolDeeds.taken(you); }

    /** A night in a bed of somebody whose face they wear. */
    @SubscribeEvent
    public static void onFoolWakes(net.minecraftforge.event.entity.player.PlayerWakeUpEvent event) { if (event.getEntity() instanceof ServerPlayer you && !event.wakeImmediately()) FoolDeeds.taken(you); }

    @SubscribeEvent
    public static void onFoolShutsAChest(net.minecraftforge.event.entity.player.PlayerContainerEvent.Close event) { if (event.getEntity() instanceof ServerPlayer you) FoolMemory.shuts(you); }

    @SubscribeEvent
    public static boolean onFoolUses(PlayerInteractEvent.RightClickItem event) { return !event.getLevel().isClientSide() && (FalseThought.handsAreEmpty(event.getEntity()) || WipeTheFace.noHands(event.getEntity()) || FoolAscension.handsAreEmpty(event.getEntity())); }

    @SubscribeEvent
    public static boolean onFoolPicksUp(EntityItemPickupEvent event) { return !event.getEntity().level().isClientSide() && HideAThing.hidesFrom(event.getEntity(), event.getItem()); }

    @SubscribeEvent
    public static void onFoolComes(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (Puppets.is(event.getEntity())) Puppets.joins((Mob) event.getEntity());
        if (event.getEntity() instanceof Mob mob) CallItUp.joins(mob);
        Kingdom.joins(event.getEntity());
        if (!event.loadedFromDisk() && event.getLevel() instanceof ServerLevel sl) FoolRituals.hatches(event.getEntity(), sl);
    }

    /** What is only there for five minutes is nothing once it is out of the hand. */
    @SubscribeEvent
    public static boolean onFoolTosses(EntityJoinLevelEvent event) { return event.getEntity() instanceof ItemEntity item && !event.getLevel().isClientSide() && SleightOfHand.isLent(item.getItem()); }

    @SubscribeEvent
    public static void onFoolBegins(LivingEntityUseItemEvent.Start event) {
        LivingEntity who = event.getEntity();
        if (who.level().isClientSide()) return;
        FiveEyes.deed(who);
        if (FoolTheWorld.ownTime(who) && event.getItem().has(DataComponents.CONSUMABLE)) event.setDuration(1);               // what you begin is finished at once
    }

    @SubscribeEvent
    public static void onFoolEats(LivingEntityUseItemEvent.Finish event) { if (!event.getEntity().level().isClientSide()) OldThreads.eats(event.getEntity(), event.getItem()); }

    /** A face without anything in it: no blow finds the right place. */
    @SubscribeEvent
    public static void onFoolCritical(CriticalHitEvent event) { if (!event.getEntity().level().isClientSide() && event.getTarget() instanceof LivingEntity target && NoFace.is(target)) event.setResult(Result.DENY); }

    @SubscribeEvent
    public static void onFoolGoesOn(LivingEntityUseItemEvent.Tick event) {
        if (!event.getEntity().level().isClientSide()) event.setDuration(FoolTheWorld.ownTime(event.getEntity()) && event.getDuration() > 1000 ? event.getDuration() - 20 : FoolPassives.uses(event.getEntity(), event.getDuration()));
    }

    @SubscribeEvent
    public static void onFoolDigs(PlayerEvent.BreakSpeed event) { if (FoolTheWorld.ownTime(event.getEntity())) event.setNewSpeed(event.getNewSpeed() * 100); }

    @SubscribeEvent
    public static void onFoolDrinks(MobEffectEvent.Applicable event) {
        if (!event.getEntity().level().isClientSide() && (LendAConcept.dry(event.getEntity()) || Yesterday.refuses(event.getEntity(), event.getEffectInstance()))) event.setResult(Result.DENY);
    }

    // ---------- feet, fire and the world ----------

    @SubscribeEvent
    public static boolean onFoolFalls(LivingFallEvent event) {
        LivingEntity who = event.getEntity();
        if (who.level().isClientSide()) return false;
        if (LendAConcept.falls(who)) event.setDamageMultiplier(event.getDamageMultiplier() * 2);
        if (!(who instanceof ServerPlayer) || !FoolPathway.isFool(who, 8)) return false;
        double safe = FoolPassives.falls(FoolPathway.sequenceOf(who));
        if (event.getDistance() <= safe + 1) return true;
        event.setDistance((float) (event.getDistance() - safe));
        return false;
    }

    @SubscribeEvent
    public static boolean onFoolSteps(VanillaGameEvent event) { return event.getCause() instanceof LivingEntity who && NoFace.unheard(who) || event.getCause() instanceof LivingEntity one && (event.getVanillaEvent() == GameEvent.STEP.value() || event.getVanillaEvent() == GameEvent.HIT_GROUND.value()) && FoolPassives.silent(one); }

    @SubscribeEvent
    public static boolean onFoolTravels(EntityTravelToDimensionEvent event) { return !event.getEntity().level().isClientSide() && Sentences.cannotLeave(event.getEntity()); }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onFoolPlaces(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel sl && event.getEntity() instanceof LivingEntity by && Flames.burns(event.getPlacedBlock())) Flames.lit(by, sl, event.getPos());
        if (event.getLevel() instanceof ServerLevel sl) FoolRituals.lays(event.getEntity(), sl, event.getPos());
    }

    /** A blast tears a Lie, whoever believes it. */
    @SubscribeEvent
    public static void onFoolBlast(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        Lies.tearAround(sl, event.getExplosion().center(), 5);
        FoolForms.blast(sl, event.getExplosion().center(), 5);
    }

    // ---------- the end ----------

    @SubscribeEvent
    public static void onFoolLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var who = player.getUUID();
        Kingdom.forget(player);
        SpiritWalk.left(player);
        HideAThing.forget(player);
        FiveEyes.forget(player);
        for (Mob puppet : Puppets.of(player)) net.lukario.circleofinevitability.status.Marionette.send(puppet, null);              // they stand and wait
        for (Lies.Lie lie : Lies.of(player)) lie.end();
        Deck.forget(who);
        SpiritVision.forget(who);
        Coin.forget(who);
        Dowsing.forget(who);
        Dreams.forget(who);
        JamFate.forget(who);
        SevenLights.forget(who);
        Sentences.forget(who);
        Smile.forget(who);
        Somersault.forget(who);
        Figurines.forget(who);
        FalseThought.forget(who);
        FoolTheWorld.forget(who);
        DamageTransfer.forget(who);
        FlamingJump.forget(who);
        ControlFlames.forget(who);
        SleightOfHand.forget(who);
        AnotherTarget.forget(who);
        LendAConcept.forget(who);
        TheStar.forget(who);
        FoolPassives.forget(who);
        FoolPermissions.forget(who);
        FoolForms.forget(player);
        FoolDeeds.forget(who);
        TakeAFace.forget(player);
        NoFace.forget(player);
        Bookmark.forget(player);
        BodyAndSpirit.forget(player);
        ChangeThePlace.forget(player);
        TakeThreads.forget(player);
        SomethingIsWrong.forget(player);
        GoUnseen.forget(player);
        GrantAWish.forget(who);
        MakeAWish.forget(player);
        Yesterday.forget(player);
        CallItUp.forget(player);
        HideInTheFog.forget(player);
        FogAndFrost.forget(player);
        Scenes.forget(player);
        Acquaintances.forget(who);
        StruckByAMiracle.forget(who);
        FoolPathway.forget(who);
    }

    /** Before anything is saved: what was hidden is there again. */
    @SubscribeEvent
    public static void onFoolStopping(ServerStoppingEvent event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) SpiritWalk.left(player);
        Kingdom.stops();
        HideAThing.stops();
        SleightOfHand.stops();
        CallItUp.stops();
    }

    @SubscribeEvent
    public static void onFoolStopped(ServerStoppedEvent event) {
        FiveEyes.stops();
        Lies.stops();
        Deck.stops();
        SpiritVision.stops();
        Coin.stops();
        Dowsing.stops();
        Dreams.stops();
        JamFate.stops();
        SpiritWalk.stops();
        SevenLights.stops();
        Sentences.stops();
        PaperDaggers.stops();
        Smile.stops();
        Somersault.stops();
        Figurines.stops();
        Reveal.stops();
        FalseThought.stops();
        FoolTheWorld.stops();
        DamageTransfer.stops();
        Flames.stops();
        FlamingJump.stops();
        ControlFlames.stops();
        AnotherTarget.stops();
        LendAConcept.stops();
        TheStar.stops();
        FoolPassives.stops();
        FoolPermissions.stops();
        FoolForms.stops();
        FoolDeeds.stops();
        HallOfPeople.stops();
        FoolRituals.stops();
        FoolAscension.stops();
        TakeAFace.stops();
        NoFace.stops();
        WipeTheFace.stops();
        Bookmark.stops();
        BodyAndSpirit.stops();
        ChangeThePlace.stops();
        TakeThreads.stops();
        Orders.stops();
        WormOfSpirit.stops();
        OldThreads.stops();
        SomethingIsWrong.stops();
        LetThemOut.stops();
        GoUnseen.stops();
        GrantAWish.stops();
        MakeAWish.stops();
        StruckByAMiracle.stops();
        TheCurtain.stops();
        Yesterday.stops();
        HideInTheFog.stops();
        FogAndFrost.stops();
        Scenes.stops();
        Acquaintances.stops();
    }
}
