package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Cleansing;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.LivingUseTotemEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/** Everything of the Darkness Pathway that listens to the world. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class DarknessEvents {

    static { Cleansing.addListener(one -> Tide.lower(one, 5)); }                                                          // milk, and anything else that cleanses

    private DarknessEvents() {}

    // ---------- time ----------

    @SubscribeEvent
    public static void onDarknessServerTick(TickEvent.ServerTickEvent.Post event) {
        var server = event.server();
        Tide.tick(server);
        Moods.tick(server);
        Sleepers.tick(server);
        NightDomain.tick(server);
        NightmareWorld.tick(server);
        NightmareLimbs.tick(server);
        Poems.tick(server);
        BlackCrescent.tick();
        Spirits.tick(server);
        WildSpirits.tick(server);
        Commander.tick();
        DarkMist.tick(server.getTickCount());
        CrossOut.tick();
        ConcealedWorld.tick(server);
        Symbols.tick();
        TenebrousHeaven.tick(server);
        Curse.tick(server.getTickCount());
        IllFated.tick();
        Nation.tick();
        DeepestFear.tick();
        InTheDark.tick();
        NightLooksBack.tick();
        for (ServerLevel sl : server.getAllLevels()) Endings.tick(sl);
        if (server.getTickCount() % 200 != 0) return;
        long now = server.overworld().getGameTime();
        Night.sweep();
        DreamShapes.sweep(now);
        OnlyADream.sweep(now);
        Bloodlines.sweep(now);
        CutTheTies.sweep();
        HorrorAura.sweep(now);
        DarknessPermissions.sweep(now);
    }

    @SubscribeEvent
    public static void onDarknessPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        TenebrousHeaven.doorway(player, sl);
        DarknessPermissions.tick(player, sl);
        if (!DarknessPathway.isDarkness(player, 9)) {
            if (player.tickCount % 20 == 0) DarknessPassives.left(player);
            return;
        }
        DarknessPassives.tick(player, sl);
        AskTheNight.tick(player, sl);
        DreamWalk.tick(player, sl);
        DemonicWolf.tick(player);
        ErasePart.tick(player, sl);
        HorrorAura.tick(player, sl);
        if (player.tickCount % 5 == 0) Tide.gauge(player, sl);
        if (player.tickCount % 20 != 0) return;
        SwordOfDarkness.second(player);
        SingleLine.second(player, sl);
        Poems.presence(player, sl);
        Requiem.presence(player, sl);
        Teeth.second(player);
        Spirits.second(player, sl);
        Erase.second(player);
        CutTheTies.second(player);
        OutOfTheDark.second(player);
        Presence.second(player, sl);
        DarknessDeeds.second(player, sl);
        TenebrousHeaven.second(player);
        if (player.tickCount % 100 == 0) ErasePart.outlines(player);
    }

    // ---------- a blow ----------

    private static @Nullable LivingEntity by(DamageSource source, LivingEntity victim) { return source.getEntity() instanceof LivingEntity one && one != victim ? one : null; }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDarknessAttacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity(), attacker = by(event.getSource(), victim);
        if (victim.level().isClientSide()) return false;
        if (event.getSource().is(DamageTypeTags.IS_LIGHTNING) && NightDomain.swallowsLightning(victim)) return true;
        if (attacker == null) return false;
        if (DreamShapes.trusts(attacker, victim)) return true;
        if (HorrorAura.holdsBack(attacker)) return true;
        Moods.deed(attacker);
        return false;
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onDarknessHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0) return;
        LivingEntity attacker = by(event.getSource(), victim);
        boolean ours = attacker != null && DarknessPathway.striker == attacker;
        float amount = event.getAmount();
        if (attacker != null) {
            if (!ours && !Spells.isSpellHit(victim)) amount = DarknessPassives.strikes(attacker, amount);
            if (!DarknessPathway.quiet) amount = Sleepers.strikes(victim, amount);
            amount = DarkMist.strikes(attacker, victim, Bloodlines.strikes(victim, attacker, amount, ours));
        }
        amount = Presence.softens(victim, attacker, amount);
        amount = Commander.strikes(victim, Poems.strikes(victim, attacker, amount));
        if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount = DemonicWolf.softens(victim, NightDomain.softens(victim, amount));
            int night = Night.of(victim);
            if (night > 0) amount *= 1 - Night.TAKEN * night;
        }
        if (ours) amount = Math.min(amount, DarknessPathway.most(attacker, victim));
        event.setAmount(amount);
    }

    /** What has really arrived. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDarknessDamaged(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0) return;
        LivingEntity attacker = by(event.getSource(), victim);
        Moods.struck(victim);
        Sleepers.struck(victim, attacker, event.getAmount());
        CrimsonCry.struck(victim);
        Poems.struck(victim);
        if (attacker == null) return;
        DarknessDeeds.busy(attacker);
        DarkMist.struck(victim, attacker);
        HorrorAura.struck(attacker, victim);
        NightmareLimbs.struck(victim, event.getAmount());
        if (DarknessPathway.striker != attacker && event.getSource().getDirectEntity() == attacker) DemonicWolf.bites(attacker, victim);
    }

    /** The dark does not push: whoever it hits stays where they are, in the water and in reach. */
    @SubscribeEvent
    public static boolean onDarknessPushes(LivingKnockBackEvent event) { return !event.getEntity().level().isClientSide() && DarknessPathway.striker != null; }

    @SubscribeEvent
    public static void onDarknessStrikes(AttackEntityEvent event) { if (event.getEntity() instanceof ServerPlayer player) Poems.interrupts(player); }

    @SubscribeEvent
    public static void onDarknessJumps(LivingEvent.LivingJumpEvent event) { if (!event.getEntity().level().isClientSide()) Moods.deed(event.getEntity()); }

    @SubscribeEvent
    public static void onDarknessDoor(PlayerInteractEvent.LeftClickBlock event) { if (event.getEntity() instanceof ServerPlayer player) DarknessPassives.breaks(player, event.getPos()); }

    // ---------- whom creatures want ----------

    @SubscribeEvent
    public static boolean onDarknessSought(LivingChangeTargetEvent event) {
        LivingEntity mob = event.getEntity(), target = event.getNewTarget();
        if (target == null || mob.level().isClientSide()) return false;
        if (Moods.isCalm(mob) && !Moods.isInHorror(mob) && !DarknessPathway.great(mob)) return true;
        if (mob.getType() == EntityTypes.PHANTOM && DarknessPathway.isDarkness(target, 9) && !Provoked.within(mob, target, 600)) return true;
        if (DarknessPermissions.servesTheDead(mob, target) || DarknessPermissions.overlooks(mob, target) || Presence.atPeace(mob, target)) return true;
        return Requiem.atPeace(mob, target) || Spirits.nobodyBegins(mob, target) || Endings.leavesAlone(mob, target) || mob instanceof Mob one && nobodyMisses(one, target);
    }

    /** From Sequence 2 on the friends of whoever went under do not react: they forget that they were there. */
    private static boolean nobodyMisses(Mob mob, LivingEntity target) {
        if (!DarknessPathway.isDarkness(target, 2) || Provoked.within(mob, target, 600)) return false;
        for (Sleepers.Sleep sleep : Sleepers.all()) if (sleep.under && sleep.by == target && sleep.who != mob && sleep.who.level() == mob.level() && sleep.who.distanceTo(mob) < 24) return true;
        return false;
    }

    // ---------- death ----------

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDarknessDies(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        if (DemonicWolf.saves(victim, event.getSource()) || NightmareWorld.saves(victim) || Poems.saves(victim, event.getSource()) || OutOfTheDark.saves(victim, event.getSource())) return true;
        DarknessPermissions.dies(victim);
        DarknessDeeds.dies(victim, event.getSource());
        Poems.dies(victim);
        Commander.dies(victim);
        return false;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDarknessDrops(LivingDropsEvent event) { OnlyADream.dies(event.getEntity(), event.getDrops()); }

    @SubscribeEvent
    public static void onDarknessEats(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity().level().isClientSide()) return;
        OnlyADream.uses(event.getEntity(), event.getItem());
        IllFated.swallows(event.getEntity());
    }

    // ---------- bad luck ----------

    @SubscribeEvent
    public static void onDarknessChews(LivingEntityUseItemEvent.Tick event) { if (!event.getEntity().level().isClientSide()) IllFated.chews(event.getEntity()); }

    /** In a drought nothing can be drunk. */
    @SubscribeEvent
    public static boolean onDarknessDrinks(LivingEntityUseItemEvent.Start event) { return Nation.isDry(event.getEntity(), event.getItem()); }

    @SubscribeEvent
    public static void onDarknessHeals(net.minecraftforge.event.entity.living.LivingHealEvent event) { if (!event.getEntity().level().isClientSide()) event.setAmount(IllFated.heals(event.getEntity(), event.getAmount())); }

    @SubscribeEvent
    public static void onDarknessShoots(net.minecraftforge.event.entity.EntityJoinLevelEvent event) { if (event.getEntity() instanceof net.minecraft.world.entity.projectile.Projectile shot && event.getLevel() instanceof ServerLevel sl) IllFated.shoots(shot, sl); }

    @SubscribeEvent
    public static void onDarknessPearl(net.minecraftforge.event.entity.EntityTeleportEvent.EnderPearl event) { IllFated.throwsPearl(event); }

    @SubscribeEvent
    public static boolean onDarknessTrades(PlayerInteractEvent.EntityInteractSpecific event) { return event.getEntity() instanceof ServerPlayer player && Nation.refusesTrade(player, event.getTarget()); }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDarknessTotem(LivingUseTotemEvent event) { OnlyADream.uses(event.getEntity(), event.getTotem()); }

    @SubscribeEvent
    public static void onDarknessBroken(PlayerDestroyItemEvent event) { if (!event.getEntity().level().isClientSide()) OnlyADream.uses(event.getEntity(), event.getOriginal()); }

    // ---------- doors, portals and spirits ----------

    /** Pale hands hold it shut. */
    @SubscribeEvent
    public static boolean onDarknessOpens(PlayerInteractEvent.RightClickBlock event) { return !event.getLevel().isClientSide() && Spirits.holdsShut(event.getEntity(), event.getPos()); }

    @SubscribeEvent
    public static boolean onDarknessTravels(net.minecraftforge.event.entity.EntityTravelToDimensionEvent event) { return !event.getEntity().level().isClientSide() && Spirits.holdsPortal(event.getEntity()); }

    @SubscribeEvent
    public static void onDarknessSpiritTicks(LivingEvent.LivingTickEvent event) { if (event.getEntity().tickCount % 100 == 6 && !event.getEntity().level().isClientSide()) WildSpirits.loaded(event.getEntity()); }

    // ---------- lights, names, voices ----------

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDarknessLights(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl) || event.getEntity() == null) return;
        DarknessPermissions.lights(event.getEntity(), sl, event.getPos());
        DarknessDeeds.busy(event.getEntity());
    }

    @SubscribeEvent
    public static void onDarknessBreaks(net.minecraftforge.event.level.BlockEvent.BreakEvent event) { if (event.getPlayer() instanceof ServerPlayer player) DarknessDeeds.busy(player); }

    /** No luck, no critical hits. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDarknessCrits(net.minecraftforge.event.entity.player.CriticalHitEvent event) { if (!event.getEntity().level().isClientSide() && DarknessPermissions.isLuckless(event.getEntity())) event.setResult(net.minecraftforge.common.util.Result.DENY); }

    /** Before anybody hides it or cancels it: a prayer is heard. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onDarknessChat(net.minecraftforge.event.ServerChatEvent event) {
        DarknessDeeds.speaks(event.getPlayer());
        Prayers.says(event.getPlayer(), event.getRawText());
    }

    @SubscribeEvent
    public static void onDarknessNamed(PlayerEvent.NameFormat event) { if (!event.getEntity().level().isClientSide() && DarknessPermissions.isNameless(event.getEntity())) event.setDisplayname(net.minecraft.network.chat.Component.literal(DarknessPermissions.SCRIBBLE)); }

    @SubscribeEvent
    public static void onDarknessListed(PlayerEvent.TabListNameFormat event) { if (!event.getEntity().level().isClientSide() && DarknessPermissions.isNameless(event.getEntity())) event.setDisplayName(net.minecraft.network.chat.Component.literal(DarknessPermissions.SCRIBBLE)); }

    /** A town in which Darkness lives has no monsters. */
    @SubscribeEvent
    public static void onDarknessSpawns(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn event) {
        if (event.getLevel() instanceof ServerLevel sl && Presence.isQuiet(sl, event.getEntity(), new net.minecraft.world.phys.Vec3(event.getX(), event.getY(), event.getZ()), event.getSpawnReason())) event.setSpawnCancelled(true);
    }

    // ---------- the end ----------

    /** Before anything is saved, everybody is back in the world. */
    @SubscribeEvent
    public static void onDarknessStopping(net.minecraftforge.event.server.ServerStoppingEvent event) {
        ConcealedWorld.stopping();
        WildSpirits.stops();
        Commander.stops();
    }

    @SubscribeEvent
    public static void onDarknessLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var who = player.getUUID();
        ConcealedWorld.forget(player);
        Curse.forget(player);
        IllFated.forget(player);
        BlackCharge.forget(player);
        Nation.ends(player);
        HorrorAura.forget(player);
        DeepestFear.forget(player);
        InTheDark.forget(player);
        NightLooksBack.forget(player);
        Symbols.forget(player);
        TenebrousHeaven.forget(player);
        Spirits.forget(player);
        DarkMist.lifts(player);
        CrossOut.forget(player);
        ErasePart.forget(who);
        WildSpirits.forget(who);
        Teeth.forget(who);
        Bloodlines.forget(who);
        NightDomain.forget(player);
        NightmareWorld.forget(player);
        NightmareLimbs.ends(player);
        SwordOfDarkness.ends(player);
        BlackHair.forget(player);
        Poems.forget(player);
        Tide.forget(player);
        Moods.forget(player);
        Sleepers.forget(player);
        CrimsonCry.forget(who);
        SingleLine.forget(who);
        AskTheNight.forget(who);
        BlackCrescent.forget(who);
        Endings.forget(who);
        DarknessPassives.forget(who);
        DarknessPathway.forget(who);
        DarknessPermissions.forget(who);
        Presence.forget(who);
        Prayers.forget(who);
        DarknessDeeds.forget(who);
    }

    @SubscribeEvent
    public static void onDarknessStopped(ServerStoppedEvent event) {
        Tide.stops();
        Moods.stops();
        Sleepers.stops();
        Night.stops();
        NightDomain.stops();
        NightmareWorld.stops();
        NightmareLimbs.stops();
        Poems.stops();
        CrimsonCry.stops();
        SingleLine.stops();
        BlackCrescent.stops();
        BlackHair.stops();
        AskTheNight.stops();
        SwordOfDarkness.stops();
        DemonicWolf.stops();
        Endings.stops();
        Dreaming.stops();
        DreamShapes.stops();
        DreamWalk.stops();
        OnlyADream.stops();
        DarknessPassives.stops();
        Spirits.stops();
        WildSpirits.stops();
        Teeth.stops();
        Bloodlines.stops();
        Commander.stops();
        DarkMist.stops();
        CutTheTies.stops();
        CrossOut.stops();
        Erase.stops();
        ErasePart.stops();
        ConcealedWorld.stops();
        Symbols.stops();
        TenebrousHeaven.stops();
        Curse.stops();
        IllFated.stops();
        BlackCharge.stops();
        MisfortuneIsMe.stops();
        Nation.stops();
        HorrorAura.stops();
        DeepestFear.stops();
        InTheDark.stops();
        NightLooksBack.stops();
        DarknessPermissions.stops();
        DarknessMatchups.stops();
        Presence.stops();
        Prayers.stops();
        DarknessDeeds.stops();
        DarknessAscension.stops();
    }
}
