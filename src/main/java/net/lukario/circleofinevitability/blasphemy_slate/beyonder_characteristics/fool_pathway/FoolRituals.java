package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.advancing.Milestones;
import net.lukario.circleofinevitability.advancing.RitualCondition;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Song;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.dolphin.Dolphin;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** What the rituals of this Pathway ask for that the files cannot say by themselves. The files: data/.../advancement_ritual/fool_&lt;n&gt;.json. */
final class FoolRituals {

    static final double NEAR = 16, BESIDE = 6, TOWN = 48, EGG = 2.5;
    static final int DOLPHINS = 3, TEN_MINUTES = 12000, SINGS = 200, EGGS = 16;
    /** Abilities that are sung, by a word in their name. */
    private static final Set<String> SONGS = Set.of("song", "requiem", "dirge");
    private static final String DUG = "fool_eggs_dug", LAID = "fool_eggs_laid", BACK = "fool_brought_back";
    private static final Until SINGING = new Until();

    private FoolRituals() {}

    static void init() {
        RitualCondition.Now.register("song_by_the_sea", (player, table) -> sings(player), () -> Component.literal("By the sea, with three dolphins within 16 blocks, or somebody of the Tyrant Pathway within 16 blocks who sings"));
        RitualCondition.Now.register("grand_performance", (player, table) -> performed(player), () -> Component.literal("In the last ten minutes a boss or a Beyonder of Sequence 4 or above has died by one of your puppets or Lies, and at least 8 villagers or players were watching"));
        RitualCondition.Now.register("brought_back", (player, table) -> broughtBack(player), () -> Component.literal("Beside you stands a Sniffer that you dug up as an egg and hatched yourself"));
        RitualCondition.Now.register("puppet_town", (player, table) -> why(player, table == null ? player.blockPosition() : table) == null, () -> Component.literal("You stand in a village (a bell, and a bed for each) where nobody lives but your puppets: at least 12, each with a name and the order to work"));
        Casts.addAnyCasterListener((caster, sl, cast) -> { if (cast.entry() != null && isSong(cast.entry().key())) SINGING.set(caster, SINGS); });
        Milestones.addDugListener((player, stack) -> { if (stack.is(Items.SNIFFER_EGG)) Kept.of(player).putInt(DUG, Kept.of(player).getIntOr(DUG, 0) + stack.getCount()); });
    }

    private static boolean isSong(String name) { return SONGS.stream().anyMatch(name.toLowerCase(Locale.ROOT)::contains); }

    // ---------- 5: drink it while mermaids sing ----------

    static boolean bySea(ServerPlayer player) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            var biome = player.level().getBiome(player.blockPosition().offset(x * 24, 0, z * 24));
            if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH)) return true;
        }
        return false;
    }

    static boolean sings(ServerPlayer player) {
        AABB around = player.getBoundingBox().inflate(NEAR);
        for (LivingEntity one : player.level().getEntitiesOfClass(LivingEntity.class, around, one -> one != player && one.isAlive() && "Tyrant".equals(Beyonders.pathwayOf(one)))) if (SINGING.is(one) || Song.of(one) != null) return true;
        return player.level().getEntitiesOfClass(Dolphin.class, around, LivingEntity::isAlive).size() >= DOLPHINS && bySea(player);
    }

    // ---------- 4: a demigod dies before an audience (FoolDeeds.performs) ----------

    static boolean performed(ServerPlayer player) {
        long then = Kept.of(player).getLongOr(FoolDeeds.PERFORMED, Long.MIN_VALUE), now = player.level().getServer().overworld().getGameTime();
        return then != Long.MIN_VALUE && now >= then && now - then <= TEN_MINUTES;
    }

    // ---------- 2: a piece of history that was left behind ----------

    /** They set down an egg. Only one they dug up themselves counts. */
    static void lays(@Nullable Entity by, ServerLevel sl, BlockPos pos) {
        if (!(by instanceof ServerPlayer player) || !sl.getBlockState(pos).is(Blocks.SNIFFER_EGG)) return;
        var kept = Kept.of(player);
        int dug = kept.getIntOr(DUG, 0);
        if (dug <= 0) return;
        kept.putInt(DUG, dug - 1);
        String all = kept.getStringOr(LAID, "");
        List<String> eggs = new ArrayList<>(all.isEmpty() ? List.of() : List.of(all.split(";")));
        eggs.add(place(sl, pos));
        while (eggs.size() > EGGS) eggs.removeFirst();
        kept.putString(LAID, String.join(";", eggs));
    }

    private static String place(ServerLevel sl, BlockPos pos) { return sl.dimension().identifier() + "@" + pos.asLong(); }

    /** A young Sniffer comes into the world: out of an egg of theirs? Its finder may be far away, but has to be on the server. */
    static void hatches(Entity one, ServerLevel sl) {
        if (!(one instanceof Sniffer sniffer) || !sniffer.isBaby() || sniffer.getPersistentData().contains(BACK)) return;
        for (ServerPlayer player : sl.getServer().getPlayerList().getPlayers()) {
            String all = Kept.of(player).getStringOr(LAID, "");
            if (all.isEmpty()) continue;
            List<String> eggs = new ArrayList<>(List.of(all.split(";")));
            for (String egg : eggs) if (egg.startsWith(sl.dimension().identifier() + "@") && BlockPos.of(Long.parseLong(egg.substring(egg.indexOf('@') + 1))).distToCenterSqr(sniffer.position()) <= EGG * EGG) {
                eggs.remove(egg);
                Kept.of(player).putString(LAID, String.join(";", eggs));
                sniffer.getPersistentData().putString(BACK, player.getStringUUID());
                sniffer.setPersistenceRequired();
                if (FoolPathway.isFool(player, 9)) player.sendSystemMessage(Component.literal("Something that has not walked the earth for a very long time is back, because of you."));
                return;
            }
        }
    }

    static boolean broughtBack(ServerPlayer player) {
        return !player.level().getEntitiesOfClass(Sniffer.class, player.getBoundingBox().inflate(BESIDE), one -> one.isAlive() && player.getStringUUID().equals(one.getPersistentData().getStringOr(BACK, ""))).isEmpty();
    }

    // ---------- 1: a town of nothing but puppets ----------

    /** What is still missing, or null. */
    static @Nullable String why(ServerPlayer player, BlockPos middle) {
        ServerLevel sl = player.level();
        AABB around = new AABB(middle).inflate(TOWN);
        if (!sl.getEntitiesOfClass(AbstractVillager.class, around, one -> one.isAlive() && !Puppets.isOf(one, player)).isEmpty()) return "Somebody still lives here";
        int all = sl.getEntitiesOfClass(Mob.class, around, one -> Puppets.isOf(one, player) && Orders.of(one) == ThreadsFx.Order.WORK && named(one)).size();
        if (all < FoolDeeds.TOWN) return "Only " + all + " of " + FoolDeeds.TOWN + " puppets have a name and a trade";
        if (sl.getPoiManager().getCountInRange(type -> type.is(PoiTypes.HOME), middle, (int) TOWN, PoiManager.Occupancy.ANY) < all) return "Not every one of them has a bed";
        return sl.getPoiManager().getCountInRange(type -> type.is(PoiTypes.MEETING), middle, (int) TOWN, PoiManager.Occupancy.ANY) < 1 ? "There is no bell" : null;
    }

    /** A name tag, or a face that has a name. */
    private static boolean named(Mob one) { return one.hasCustomName() || net.lukario.circleofinevitability.combat.Guise.of(one) != null; }

    static void stops() { SINGING.clear(); }
}
