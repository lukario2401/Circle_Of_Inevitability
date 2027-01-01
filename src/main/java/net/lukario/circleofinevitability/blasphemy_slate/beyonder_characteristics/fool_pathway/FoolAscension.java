package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.lukario.circleofinevitability.combat.Later;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Somebody becomes the Fool: for one second the whole world forgets what it was doing. Every creature stops, every hand is empty, and something stands in the chat that nobody wanted to write. */
final class FoolAscension {

    static double around = 64;
    static final List<String> TELEGRAMS = List.of(
            "MY DEAREST STOP THE MOON IS VERY RED TONIGHT AND SO AM I STOP PLEASE WRITE BACK STOP",
            "I HAVE THOUGHT OF YOU ALL DAY STOP I DON'T KNOW WHO YOU ARE STOP",
            "WILL YOU DANCE WITH ME ON FRIDAY STOP I HAVE LEARNT IT FROM A BOOK STOP");

    private FoolAscension() {}

    static void init() { Digestion.addListener((player, sequence) -> { if (sequence == 0 && FoolPathway.PATHWAY.equals(FoolPathway.pathwayOf(player))) begins(player); }); }

    static void begins(ServerPlayer player) { begins(player, player.level().getServer().getPlayerList().getPlayers()); }

    static void begins(ServerPlayer player, List<ServerPlayer> everybody) {
        for (ServerPlayer one : everybody) {
            ServerLevel sl = one.level();
            List<LivingEntity> all = new ArrayList<>(sl.getEntitiesOfClass(Mob.class, one.getBoundingBox().inflate(around), LivingEntity::isAlive));
            all.add(one);
            for (LivingEntity who : all) {
                if (who != player) Root.applyOwned(who, "fool_world_forgets", FormsFx.FORGOTTEN, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES));
                WipeTheFace.emptyHands(who, FormsFx.FORGOTTEN);
                if (who instanceof Mob mob) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }
            }
            FormsFx.worldForgets(Eyes.only(one), all);
        }
        Later.run(player.level(), FormsFx.FORGOTTEN, () -> {
            FormsFx.telegram(Eyes.all(player.level()), player);
            Component telegram = Component.literal("Telegram: " + TELEGRAMS.get(player.getRandom().nextInt(TELEGRAMS.size()))).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY);
            for (ServerPlayer one : everybody) one.sendSystemMessage(telegram);
        });
    }
}
