package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/**
 * WhatHappened: what people did in a place, for whoever can look back: a medium at a grave, a detective, a scene that stands up out of the ground.
 *
 *   for (WhatHappened.Deed deed : WhatHappened.near(sl, spot, 16, 12000)) deed.says();       // the last ten minutes, the oldest first
 *           // "Klein struck a Zombie (3 times)", "A Creeper died", "Audrey opened a Chest", "Fors used Blink"
 *   deed.who()   deed.at()   deed.time()   deed.ago(sl)      // "4 minutes ago"
 *
 * Kept: abilities, blows by or against players, deaths, blocks players broke or placed, and chests, doors and the like they opened. The same deed
 * again in the same place within ten seconds only counts up. A day long, MOST of them, and not saved. Ask Information.blocked(reader, who) before
 * you name somebody. What was cast only: combat/Casts. The guide: docs/SPELL_KIT.md
 */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class WhatHappened {

    public static final int KEPT = 24000, MOST = 20000;
    private static final int SAME = 200;

    public static final class Deed {
        private final ServerLevel level;
        private final @Nullable Entity who;
        private final UUID id;
        private final String name, does;
        private Vec3 at;
        private long time;
        private int times = 1;

        private Deed(ServerLevel level, Entity who, String does, Vec3 at) {
            this.level = level;
            this.who = who;
            this.id = who.getUUID();
            this.name = who instanceof Player ? who.getName().getString() : "A " + who.getType().getDescription().getString();
            this.does = does;
            this.at = at;
            this.time = level.getGameTime();
        }

        public @Nullable Entity who() { return who; }
        public String name() { return name; }
        public String does() { return does + (times > 1 ? " (" + times + " times)" : ""); }
        public String says() { return name + " " + does(); }
        public Vec3 at() { return at; }
        public long time() { return time; }

        public String ago(ServerLevel sl) {
            long seconds = Math.max(0, sl.getGameTime() - time) / 20;
            return seconds < 60 ? seconds + " seconds ago" : seconds < 120 ? "a minute ago" : seconds / 60 + " minutes ago";
        }
    }

    private static final Deque<Deed> DEEDS = new ArrayDeque<>();

    static { Casts.addAnyCasterListener((caster, sl, cast) -> { if (!Casts.isSecretive(caster)) writes(sl, caster, "used " + cast.name(), caster.position()); }); }

    private WhatHappened() {}

    /** Something of your own that somebody who looks back should see: "drew a circle". */
    public static void writes(ServerLevel sl, Entity who, String does, Vec3 at) {
        long now = sl.getGameTime();
        int looked = 0;
        for (var it = DEEDS.descendingIterator(); it.hasNext() && looked < 40; looked++) {
            Deed deed = it.next();
            if (now - deed.time > SAME) break;
            if (deed.level != sl || !deed.id.equals(who.getUUID()) || !deed.does.equals(does) || deed.at.distanceToSqr(at) > 100) continue;
            deed.times++;
            deed.time = now;
            deed.at = at;
            return;
        }
        DEEDS.add(new Deed(sl, who, does, at));
        while (DEEDS.size() > MOST || !DEEDS.isEmpty() && DEEDS.getFirst().level == sl && now - DEEDS.getFirst().time > KEPT) DEEDS.removeFirst();
    }

    public static List<Deed> near(ServerLevel sl, Vec3 at, double radius, int age) {
        List<Deed> all = new ArrayList<>();
        long since = sl.getGameTime() - age;
        for (Deed deed : DEEDS) if (deed.level == sl && deed.time >= since && deed.at.distanceToSqr(at) <= radius * radius) all.add(deed);
        return all;
    }

    private static String the(Entity one) { return one instanceof Player ? one.getName().getString() : "a " + one.getType().getDescription().getString(); }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHappenedBlow(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getAmount() <= 0 || !(victim.level() instanceof ServerLevel sl) || !(event.getSource().getEntity() instanceof LivingEntity by) || by == victim || !(victim instanceof Player) && !(by instanceof Player)) return;
        writes(sl, by, "struck " + the(victim), victim.position());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHappenedDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return;
        if (event.getSource().getEntity() instanceof LivingEntity by && by != victim) writes(sl, by, "killed " + the(victim), victim.position());
        else if (victim instanceof Player || victim.hasCustomName()) writes(sl, victim, "died", victim.position());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHappenedBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) writes(player.level(), player, "broke " + event.getState().getBlock().getName().getString(), Vec3.atCenterOf(event.getPos()));
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHappenedPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) writes(player.level(), player, "placed " + event.getPlacedBlock().getBlock().getName().getString(), Vec3.atCenterOf(event.getPos()));
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHappenedUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var state = player.level().getBlockState(event.getPos());
        if (state.getMenuProvider(player.level(), event.getPos()) != null || state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN))
            writes(player.level(), player, "opened " + state.getBlock().getName().getString(), Vec3.atCenterOf(event.getPos()));
    }

    @SubscribeEvent
    public static void onHappenedStopped(ServerStoppedEvent event) { DEEDS.clear(); }
}
