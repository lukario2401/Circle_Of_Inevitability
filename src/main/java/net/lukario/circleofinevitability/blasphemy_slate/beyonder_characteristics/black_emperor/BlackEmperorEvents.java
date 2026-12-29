package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingUseTotemEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Everything of the Black Emperor Pathway that listens to the world. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class BlackEmperorEvents {

    private BlackEmperorEvents() {}

    private static boolean isOne(LivingEntity one) { return BlackEmperorPathway.isBlackEmperor(one, BlackEmperorPathway.LAWYER); }

    // ---------- time ----------

    @SubscribeEvent
    public static void onBlackEmperorServerTick(TickEvent.ServerTickEvent.Post event) {
        Loopholes.tick();
        DisorderMeter.tick();
        Turns.tick();
        Trial.tick();
        Bribes.tick();
        Distortions.tick();
        Baron.tick();
        Doors.tick();
        Mentor.tick();
        Frenzy.tick();
        Exploits.tick();
        Moods.tick();
        OldLaws.tick();
        Forms.tick();
        Ruin.tick();
        Definitions.tick();
        Bonds.tick();
        WorldTwists.tick();
        Autocracy.tick();
        Oddities.tick();
        Mausoleums.tick(event.server());
        if (event.server().getTickCount() % 200 != 0) return;
        long now = event.server().overworld().getGameTime();
        OnGuard.sweep(now);
        Loopholes.sweep(now);
        Timing.sweep(now);
        Lawyer.sweep(now);
        Briber.sweep(now);
        Baron.sweep(now);
        TwistedWords.sweep(now);
        Frenzy.sweep(now);
        BlackEmperorPassives.sweep(now);
        Magnify.sweep(now);
        Exploits.sweep(now);
        OldLaws.sweep(now);
        Demigod.sweep(now);
        WorldLoopholes.sweep(now);
        Autocracy.sweep(now);
        LawPairs.sweep(now);
    }

    @SubscribeEvent
    public static void onBlackEmperorPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        if (player.tickCount % 20 == 0) {
            BlackEmperorPassives.second(player, sl);
            Demigod.second(player);
            Oddities.ascends(player, sl);
        }
        Lawyer.showMeters(player, sl);
        Mausoleums.shows(player);
        Oddities.walks(player, sl);
        Mentor.walks(player, sl);
        if (!isOne(player)) return;
        BlackEmperorPassives.tick(player);
        if (player.tickCount % 20 == 5) BlackEmperorPassives.entropy(player, sl);
        Timing.show(player, sl);
        Demigod.tick(player, sl);
        WorldLoopholes.tick(player, sl);
        if (BlackEmperorPathway.isBlackEmperor(player, BlackEmperorPathway.MENTOR)) BlackEmperorPassives.doorsOpen(player, sl);
    }

    // ---------- a blow ----------

    /** Before anybody else has their say: what never reaches a Black Emperor, and what lays somebody bare. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onBlackEmperorComes(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return false;
        Loopholes.covered(victim);
        if (OldLaws.spares(victim, event.getSource(), event.getAmount(), sl)) return true;
        if (Forms.misses(victim, event.getSource(), isAbility(event.getSource(), victim))) return true;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return false;
        if (isAbility(event.getSource(), victim) && Strata.reaches(victim, attacker) <= 0) {
            Strata.show(victim, attacker, 0, sl);
            return true;
        }
        if (Loopholes.count(victim) > 0 && BlackEmperorPathway.isBlackEmperor(attacker, BlackEmperorPathway.EARL)) Loopholes.bare(victim);
        return false;
    }

    /** What comes at them is an ability, not a blow or a plain shot. */
    private static boolean isAbility(DamageSource source, LivingEntity victim) {
        if (Spells.isSpellHit(victim)) return true;
        WhatHit.Use use = WhatHit.by(source, victim);
        return use != null && use.isAbility();
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onBlackEmperorAttacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim
                || Misfires.isBusy() || PassedOn.now()) return false;
        if (Bonds.cannotChoose(attacker, victim)) return true;
        if (event.getSource().getDirectEntity() == attacker && !Spells.isSpellHit(victim)) {
            if (Lawyer.doubts(attacker, victim) || Bribes.refusesToFight(attacker, victim)) return true;
            if (isOne(victim) && !BlackEmperorPassives.dares(attacker, victim)) {
                if (attacker instanceof ServerPlayer player) player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("You cannot bring yourself to strike first."));
                return true;
            }
            if (isOne(victim) && BlackEmperorPassives.hesitates(attacker, victim, sl)) return true;
            if (Frenzy.strikesNearest(attacker, victim, event.getAmount(), sl)) return true;
            if (Moods.misses(attacker, true)) {
                Turns.moved(attacker);
                return true;
            }
            Exploits.does(attacker, sl);
            Misfires.Moment moment = new Misfires.Moment(attacker, sl);
            moment.target = victim;
            moment.amount = event.getAmount();
            if (Misfires.happens(moment, Misfires.On.BLOW)) {
                Timing.struck(attacker);
                Turns.moved(attacker);
                return true;
            }
        }
        boolean ability = Spells.isSpellHit(victim) || event.getSource().getDirectEntity() != attacker;
        if (ability && Frenzy.lands(attacker, victim, event.getAmount(), sl)) return true;
        if (Definitions.standsIn(victim, attacker, event.getAmount(), sl) || Forms.catches(victim, event.getSource(), event.getAmount(), sl)) {
            Turns.moved(attacker);
            return true;
        }
        if (Baron.turnsAside(victim, attacker, event.getSource(), event.getAmount(), sl)) {
            Turns.moved(attacker);
            return true;
        }
        if (Briber.washes(victim, attacker, event.getSource(), event.getAmount(), sl)) {
            Turns.moved(attacker);
            return true;
        }
        if (Magnify.covers(victim, attacker, sl)) {
            Turns.moved(attacker);
            return true;
        }
        // from Sequence 6 no shield helps against one who comes through a loophole
        if (victim.isBlocking() && Loopholes.count(victim) > 0 && Lent.rules(attacker, 6)) victim.stopUsingItem();
        return false;
    }

    /** After everybody had their say. */
    @SubscribeEvent(priority = Priority.MONITOR)
    public static void onBlackEmperorStruck(LivingAttackEvent event, boolean wasCancelled) {
        LivingEntity victim = event.getEntity();
        if (wasCancelled || victim.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        if (victim instanceof Mob) Lawyer.struckBy(victim, attacker);
        if (event.getSource().getDirectEntity() != attacker || Spells.isSpellHit(victim)) return;
        Timing.struck(attacker);
        Turns.moved(attacker);
        if (!Misfires.isBusy() && !PassedOn.now() && victim.level() instanceof ServerLevel sl) Forms.strikes(attacker, victim, event.getAmount(), sl);
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onBlackEmperorHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || event.getAmount() <= 0) return;
        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity one && one != victim ? one : null;
        float amount = event.getAmount();
        double armour = 1;
        if (attacker != null) {
            boolean blow = event.getSource().getDirectEntity() == attacker && !PassedOn.now(), ability = !blow || Spells.isSpellHit(victim);
            if (ability && !PassedOn.now()) amount = Frenzy.strikes(attacker, victim, amount, sl);
            WhatHit.Use use = WhatHit.by(event.getSource(), victim);
            if (isAbility(event.getSource(), victim)) {
                float reaches = Strata.reaches(victim, attacker);
                if (reaches < 1) {
                    Strata.show(victim, attacker, reaches, sl);
                    amount *= reaches;
                }
            }
            amount *= Magnify.artifact(attacker, use);
            if (blow && !ability && BlackEmperorPassives.isCannonball(attacker)) {
                amount += BlackEmperorPassives.FIST;
                LivingEntity flies = victim;
                net.lukario.circleofinevitability.combat.Later.run(sl, 1, () -> Spells.push(flies, attacker.position(), 1.1, .35));
            }
            if (isOne(attacker) || Lent.to(attacker)) {
                if (isOne(attacker)) amount *= BlackEmperorPassives.dealt(attacker, victim);
                if (blow && !ability && !Misfires.isBusy()) amount *= OldLaws.strikes(attacker, victim) * (Rank.isTall(attacker) ? Rank.HARDER : 1);
                if (blow) {
                    int through = Loopholes.use(attacker, victim, attacker.isShiftKeyDown());
                    if (through > 0) {
                        amount *= 1 + Loopholes.MORE * through;
                        armour = Lent.rules(attacker, 6) ? 0 : .5;
                    }
                    if (!Misfires.isBusy() && !PassedOn.now()) amount *= Magnify.blow(attacker, victim, use, ability, through > 0, sl);
                    Bribes.struckBy(victim, attacker, sl);
                }
            }
            if (blow) amount *= Barbarian.release(attacker);
            amount *= Bribes.deals(attacker, victim) * Briber.holdsBack(attacker, victim);
            armour *= Bribes.armour(victim, attacker);
            if (Barbarian.fromTheFront(victim, attacker)) amount *= .5f;
        }
        amount *= Trial.softens(victim, attacker) * Bribes.takes(victim);
        if (isOne(victim)) amount *= BlackEmperorPassives.taken(victim) * (attacker == null ? 1 : BlackEmperorPassives.awes(victim, attacker));
        amount *= Forms.taken(victim) * Definitions.holy(victim, attacker, WhatHit.by(event.getSource(), victim));
        if (Bonds.isCut(victim, Bonds.ARMOUR)) armour *= Bonds.SHIRT;
        amount = OldLaws.shared(victim, event.getSource(), amount, sl);
        event.setAmount(amount);
        Loopholes.thin(victim, armour);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBlackEmperorDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return;
        Loopholes.thick(victim);
        Loopholes.covered(victim);
        Moods.took(victim, event.getAmount());
        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity one && one != victim ? one : null;
        if (event.getAmount() <= 0 || attacker == null) return;
        DisorderMeter.struck(victim);
        BlackEmperorPassives.struck(attacker, victim);
        BlackEmperorPassives.fights(attacker, victim);
        LawPairs.struck(attacker, victim);
        Definitions.struck(attacker, victim, sl);
        if (!PassedOn.now()) Mentor.practises(attacker, victim);
        Frenzy.struck(attacker, victim, sl);
        Exploits.struck(attacker, victim, sl);
        if (event.getSource().getDirectEntity() == attacker && !Spells.isSpellHit(victim) && !PassedOn.now()) OldLaws.struck(attacker, victim);
        Trial.counts(victim, attacker, event.getAmount());
        Barbarian.took(victim, sl);
        if (isOne(victim)) Lawyer.took(victim, event.getAmount());
        // things wear out: five times as fast from 25 Entropy, ten times in a place that falls apart
        int wears = Ruin.wear(victim), blunts = Ruin.wear(attacker);
        if (wears > 0) Spells.wearArmor(victim, wears);
        ItemStack weapon = attacker.getMainHandItem();
        if (blunts > 0 && weapon.isDamageableItem()) weapon.hurtAndBreak(blunts, attacker, EquipmentSlot.MAINHAND);
    }

    @SubscribeEvent
    public static boolean onBlackEmperorKnockback(LivingKnockBackEvent event) {
        LivingEntity one = event.getEntity();
        return !one.level().isClientSide() && (Barbarian.isContemptuous(one) || Baron.isUnstoppable(one) || Frenzy.isBloody(one));
    }

    @SubscribeEvent
    public static void onBlackEmperorEffect(MobEffectEvent.Applicable event) {
        if (!event.getEntity().level().isClientSide() && (Barbarian.scorns(event.getEntity(), event.getEffectInstance().getEffect())
                || Strata.refuses(event.getEntity(), event.getEffectInstance()) || WorldTwists.blesses(event.getEntity(), event.getEffectInstance()))) event.setResult(Result.DENY);
    }

    @SubscribeEvent
    public static void onBlackEmperorEffectAdded(MobEffectEvent.Added event) {
        if (!event.getEntity().level().isClientSide()) Baron.halves(event.getEntity(), event.getEffectInstance());
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static void onBlackEmperorShotLands(ProjectileImpactEvent event) {
        if (event.getProjectile().level() instanceof ServerLevel sl && event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity one
                && Baron.turnsShot(one, event.getProjectile(), sl)) event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    @SubscribeEvent
    public static void onBlackEmperorChat(ServerChatEvent event) {
        if (TwistedWords.isTwisted(event.getPlayer())) event.setMessage(net.minecraft.network.chat.Component.literal(TwistedWords.heard(event.getMessage().getString())));
    }

    /** Nothing fragile breaks when a Mentor walks on it. */
    @SubscribeEvent
    public static boolean onBlackEmperorTramples(BlockEvent.FarmlandTrampleEvent event) {
        return event.getEntity() instanceof ServerPlayer player && BlackEmperorPathway.isBlackEmperor(player, BlackEmperorPathway.MENTOR);
    }

    // ---------- other things that can go wrong ----------

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onBlackEmperorHeal(LivingHealEvent event) {
        LivingEntity one = event.getEntity();
        if (!(one.level() instanceof ServerLevel sl) || event.getAmount() <= 0) return false;
        if (Barbarian.isContemptuous(one) || Bribes.has(one, null, Bribes.ARROGANCE) || OldLaws.cannotHeal(one) || WorldTwists.heals(one, event.getAmount())) return true;
        float heals = Exploits.heals(one, event.getAmount());
        if (heals <= 0) return true;
        event.setAmount(heals);
        if (EntropyMeter.of(one) >= EntropyMeter.HALF_HEALING) event.setAmount(event.getAmount() / 2);
        if (DisorderMeter.of(one) < 10 && Distortions.of(one) == null || Healing.isNatural(one)) return false;
        Misfires.Moment moment = new Misfires.Moment(one, sl);
        moment.amount = event.getAmount();
        return Misfires.happens(moment, Misfires.On.HEAL);
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onBlackEmperorShot(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl) || event.loadedFromDisk() || !(event.getEntity() instanceof Projectile shot) || shot instanceof FishingHook
                || !(shot.getOwner() instanceof LivingEntity one)) return false;
        if (Turns.waits(one)) return true;
        Exploits.does(one, sl);
        Misfires.Moment moment = new Misfires.Moment(one, sl);
        moment.shot = shot;
        moment.target = one instanceof Mob mob ? mob.getTarget() : null;
        boolean lost = Misfires.happens(moment, Misfires.On.SHOT);
        Turns.moved(one);
        return lost || one instanceof ServerPlayer player && Magnify.shoots(player, shot, sl);
    }

    @SubscribeEvent
    public static boolean onBlackEmperorOldChair(EntityJoinLevelEvent event) {
        return event.loadedFromDisk() && !event.getLevel().isClientSide() && (Rank.Seats.isLeftOver(event.getEntity()) || WorldTwists.isLeftOver(event.getEntity()));
    }

    @SubscribeEvent
    public static void onBlackEmperorJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel sl) Magnify.jumps(player, sl);
    }

    @SubscribeEvent
    public static void onBlackEmperorRaises(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel sl && event.getItem().has(DataComponents.BLOCKS_ATTACKS)) Magnify.raises(player, sl);
    }

    @SubscribeEvent
    public static void onBlackEmperorEats(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player) Magnify.eats(player, event.getItem());
    }

    /** What goes up must come down: twice as hard, for them. */
    @SubscribeEvent
    public static void onBlackEmperorDown(LivingFallEvent event) {
        if (!event.getEntity().level().isClientSide() && OldLaws.over(event.getEntity(), OldLaws.DOWN) != null) event.setDamageMultiplier(event.getDamageMultiplier() * 2);
    }

    // ---------- a killing blow ----------

    /** Before a Totem in the hand is spent on it. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onBlackEmperorTotem(LivingUseTotemEvent event) {
        return event.getEntity().level() instanceof ServerLevel sl && (Definitions.isElsewhere(event.getEntity(), event.getSource()) || Demigod.saves(event.getEntity(), event.getSource(), sl) || Demigod.promised(event.getEntity(), event.getSource(), sl));
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onBlackEmperorNotQuite(LivingDeathEvent event) {
        return event.getEntity().level() instanceof ServerLevel sl && (Definitions.isElsewhere(event.getEntity(), event.getSource()) || Demigod.saves(event.getEntity(), event.getSource(), sl) || Demigod.promised(event.getEntity(), event.getSource(), sl));
    }

    /** The last answer to a killing blow, after every Totem: a mausoleum. */
    @SubscribeEvent(priority = Priority.LOW)
    public static boolean onBlackEmperorRises(LivingDeathEvent event) {
        return event.getEntity().level() instanceof ServerLevel sl && Resurrection.saves(event.getEntity(), event.getSource(), sl);
    }

    /** To another world, while all ways lead to a Black Emperor. */
    @SubscribeEvent
    public static boolean onBlackEmperorTravels(net.minecraftforge.event.entity.EntityTravelToDimensionEvent event) { return WorldTwists.travels(event.getEntity()); }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onBlackEmperorAnyTeleport(EntityTeleportEvent.ChorusFruit event) { WorldTwists.teleports(event); }

    // ---------- blocks: a sarcophagus, a door that is a wall, a wall that is a door ----------

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onBlackEmperorUsesBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return false;
        if (Mausoleums.uses(player, event.getPos()) || Definitions.isWall(player, event.getPos()) && Doors.isDoor(player.level().getBlockState(event.getPos()))) {
            event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onBlackEmperorHitsBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        Mausoleums.hears(sl, event.getPos(), player);
        if (event.getAction() == net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START) Definitions.strikesThrough(player, sl);
    }

    /** Ten seconds, whatever it is dug with. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBlackEmperorSarcophagus(PlayerEvent.BreakSpeed event) {
        event.getPosition().ifPresent(pos -> {
            float speed = Mausoleums.digs(event.getEntity(), pos, event.getState());
            if (speed <= 0) return;
            event.setNewSpeed(speed);
            if (event.getEntity().level() instanceof ServerLevel sl && event.getEntity().tickCount % 20 == 0) Mausoleums.hears(sl, pos, event.getEntity());
        });
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBlackEmperorBreaks(BlockEvent.BreakEvent event) { if (event.getLevel() instanceof ServerLevel sl) Mausoleums.dug(sl, event.getPos(), event.getPlayer()); }

    @SubscribeEvent
    public static boolean onBlackEmperorOpensChest(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific event) {
        return event.getEntity() instanceof ServerPlayer player && WorldTwists.opens(player, event.getTarget());
    }

    @SubscribeEvent
    public static void onBlackEmperorEnderTeleport(EntityTeleportEvent.EnderEntity event) { Misfires.teleports(event); WorldTwists.teleports(event); }

    @SubscribeEvent
    public static void onBlackEmperorPearl(EntityTeleportEvent.EnderPearl event) { Misfires.teleports(event); WorldTwists.teleports(event); }

    @SubscribeEvent
    public static boolean onBlackEmperorTarget(LivingChangeTargetEvent event) {
        return event.getNewTarget() != null && !event.getEntity().level().isClientSide() && (Bribes.refusesToFight(event.getEntity(), event.getNewTarget()) || Bonds.cannotChoose(event.getEntity(), event.getNewTarget()) || !BlackEmperorPassives.dares(event.getEntity(), event.getNewTarget()));
    }

    // ---------- things that change hands ----------

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBlackEmperorToss(ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && player.level() instanceof ServerLevel sl) Briber.tossed(player, event.getEntity(), sl);
    }

    /** Eloquence: villagers ask a tenth less. Special prices go when the screen shuts. */
    @SubscribeEvent
    public static void onBlackEmperorTrading(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getContainer() instanceof MerchantMenu menu) || !isOne(player)) return;
        for (Villager villager : player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(8), one -> one.getTradingPlayer() == player)) {
            for (MerchantOffer offer : villager.getOffers()) offer.addToSpecialPriceDiff(-Math.max(1, Math.round(offer.getBaseCostA().getCount() * .1f)));
            player.sendMerchantOffers(menu.containerId, villager.getOffers(), villager.getVillagerData().level(), villager.getVillagerXp(), villager.showProgressBar(), villager.canRestock());
        }
    }

    // ---------- the end ----------

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBlackEmperorDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel sl)) return;
        DisorderMeter.clear(dead);
        forget(dead);
        Briber.dies(dead, sl);
    }

    private static void forget(LivingEntity one) {
        OnGuard.forget(one);
        Lawyer.forget(one);
        Barbarian.forget(one);
        Baron.forget(one);
        Mentor.forget(one);
        Frenzy.forget(one);
        Magnify.forget(one);
        Exploits.forget(one);
        Moods.forget(one);
        OldLaws.forget(one);
        Forms.forget(one);
        Demigod.forget(one);
        Ruin.forget(one);
        Definitions.forget(one);
        Bonds.forget(one);
        WorldTwists.forget(one);
        Autocracy.forget(one);
        Oddities.forget(one);
    }

    @SubscribeEvent
    public static void onBlackEmperorLogin(PlayerEvent.PlayerLoggedInEvent event) {
        DisorderMeter.State state = DisorderMeter.find(event.getEntity());
        if (state != null) state.who = event.getEntity();                      // the meter waited for them
    }

    @SubscribeEvent
    public static void onBlackEmperorLogout(PlayerEvent.PlayerLoggedOutEvent event) { forget(event.getEntity()); }

    @SubscribeEvent
    public static void onBlackEmperorServerStops(ServerStoppingEvent event) {
        DisorderMeter.STATES.values().forEach(state -> EntropyMeter.whole(state.who));
        DisorderMeter.STATES.clear();
        Loopholes.stops();
        OnGuard.stops();
        Turns.stops();
        Trial.stops();
        Bribes.stops();
        Briber.stops();
        Timing.stops();
        Lawyer.stops();
        Barbarian.stops();
        BlackEmperorPassives.stops();
        Distortions.stops();
        Baron.stops();
        Doors.stops();
        TwistedWords.stops();
        Mentor.stops();
        Frenzy.stops();
        Strata.stops();
        Magnify.stops();
        Exploits.stops();
        Moods.stops();
        OldLaws.stops();
        Forms.stops();
        Rank.stops();
        Demigod.stops();
        WorldLoopholes.stops();
        Ruin.stops();
        Definitions.stops();
        Bonds.stops();
        WorldTwists.stops();
        Autocracy.stops();
        LawPairs.stops();
        Mausoleums.stops();
        Resurrection.stops();
        Oddities.stops();
    }
}
