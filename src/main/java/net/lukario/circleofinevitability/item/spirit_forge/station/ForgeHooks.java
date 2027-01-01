package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.spirit_forge.Blueprints;
import net.lukario.circleofinevitability.item.spirit_forge.Craftsman;
import net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon;
import net.lukario.circleofinevitability.item.spirit_forge.Hilt;
import net.lukario.circleofinevitability.item.spirit_forge.IngotTier;
import net.lukario.circleofinevitability.item.spirit_forge.Quality;
import net.lukario.circleofinevitability.item.spirit_forge.SmithHelp;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritMaterials;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons;
import net.lukario.circleofinevitability.item.spirit_forge.Tempers;
import net.lukario.circleofinevitability.item.spirit_forge.WeaponType;
import net.lukario.circleofinevitability.ritual.RitualAltar;
import net.lukario.circleofinevitability.ritual.RitualTableBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Everything the stations ask of the rest of the Spirit Forge and of the mod, in one place. */
final class ForgeHooks {

    private ForgeHooks() {}

    // ---- materials

    /** Its Sequence, or -1 if it is no spirit ingot. */
    static int ingotSequence(ItemStack stack) { return stack.isEmpty() ? -1 : SpiritMaterials.ingotSequence(stack); }
    /** Ticks outside the band that an unfinished smelt left on this ingot, 0 for a clean one. */
    static int spoiled(ItemStack ingot) { return Math.max(0, ingot.getOrDefault(ModDataComponents.SPIRIT_SMELT_SPOILED.get(), 0)); }
    /** Marks an ingot that comes out of an unfinished smelt, and says so in its tooltip. */
    static void spoil(ItemStack ingot, int ticks) {
        if (ingot.isEmpty() || ticks <= 0) return;
        if (!ingot.has(ModDataComponents.SPIRIT_SMELT_SPOILED.get())) {
            List<Component> lines = new ArrayList<>(ingot.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
            lines.add(Component.translatable("tooltip.circle_of_inevitability.spirit_ingot.spoiled").withStyle(style -> style.withItalic(false).withColor(ChatFormatting.RED)));
            ingot.set(DataComponents.LORE, new ItemLore(lines));
        }
        ingot.set(ModDataComponents.SPIRIT_SMELT_SPOILED.get(), ticks);
    }
    /** "iron", "diamond" or "netherite": what an ingot of that Sequence is smelted with. */
    static String metalOf(int sequence) {
        return switch (IngotTier.of(sequence).metal()) {
            case IRON -> "iron";
            case DIAMOND -> "diamond";
            case NETHERITE -> "netherite";
        };
    }
    /** What metal this is, or "". */
    static String metal(ItemStack stack) {
        for (int sequence = 0; sequence <= 9; sequence++) if (stack.is(SpiritMaterials.row(sequence).metal())) return metalOf(sequence);
        return "";
    }
    /** How much of a metal one weapon takes. */
    static int metalCount(String metal) { return metal.equals("iron") ? 3 : metal.equals("diamond") ? 2 : 1; }

    /** Ticks it burns in the crucible, 0 for what is no fuel. */
    static int fuel(ItemStack stack) {
        return stack.is(Items.COAL) || stack.is(Items.CHARCOAL) ? ForgeTuning.FUEL_COAL : stack.is(Items.COAL_BLOCK) ? ForgeTuning.FUEL_COAL_BLOCK
                : stack.is(Items.BLAZE_ROD) ? ForgeTuning.FUEL_BLAZE_ROD : 0;
    }

    static @Nullable Hilt hilt(ItemStack stack) {
        return stack.is(Items.LEATHER) ? Hilt.LEATHER : stack.is(Items.BONE) ? Hilt.BONE : stack.is(Items.BLAZE_ROD) ? Hilt.BLAZE : null;
    }

    static boolean isCharacteristic(ItemStack stack) { return stack.has(ModDataComponents.CHARACTERISTIC.get()); }
    /** The temper a Characteristic gives, or null when its Pathway gives none. */
    static ForgedWeapon.@Nullable Temper temper(ItemStack stack) { return stack.isEmpty() ? null : Tempers.of(stack); }

    // ---- the smith

    /** The weapons this player may forge, by item id. Server only. */
    static List<String> known(ServerPlayer player) {
        List<String> all = new ArrayList<>();
        for (WeaponType type : WeaponType.values()) if (Blueprints.knows(player, type)) all.add(type.itemId());
        return all;
    }
    /** What this smith's pathway is worth on an ingot of that Sequence, for SmithHelp. 0 for none. */
    static float help(@Nullable Player player, int sequence) { return Craftsman.help(player, sequence); }
    /** Whatever goes wrong, this smith loses nothing of that Sequence. */
    static boolean protects(@Nullable Player player, int sequence) { return Craftsman.protects(player, sequence); }
    /** Only they know how to quench with a Characteristic. */
    static boolean isParagon(@Nullable Player player) { return Craftsman.isParagon(player); }
    static boolean mayTemper(@Nullable Player player, int characteristic, int sequence) { return Craftsman.mayTemper(player, characteristic, sequence); }
    /** The half life of heat in this smith's hands, for a piece of that Sequence. */
    static float halfLife(@Nullable Player player, int sequence, float plain) { return plain / Math.max(.05f, SmithHelp.cooling(help(player, sequence))); }

    static int sequenceOf(ServerPlayer player) { return SoulCore.getSequence(player); }
    static boolean isBeyonder(ServerPlayer player) { return Beyonders.isBeyonder(player); }
    /** What each rune of an awakening takes. */
    static float runeCost(ServerPlayer player, int sequence, int runes) {
        float bar = Math.min(Beyonder.maxSpirituality(player), Beyonder.maxSpirituality(sequence));
        return bar * ForgeTuning.SPIRITUALITY_SHARE * SmithHelp.spirituality(help(player, sequence)) / runes;
    }
    static boolean pays(ServerPlayer player, float cost) {
        float has = SoulCore.getSpirituality(player);
        if (has < cost) return false;
        SoulCore.setSpirituality(player, has - cost);
        return true;
    }

    /** A Ritual Table near enough, or the gift to need none under an open sky. Weaker ingots do without. */
    static boolean mayAwaken(ServerPlayer player, BlockPos altar, int sequence) {
        if (sequence > ForgeTuning.TABLE_FROM) return true;
        int near = ForgeTuning.TABLE_NEAR;
        for (BlockPos pos : BlockPos.betweenClosed(altar.offset(-near, -2, -near), altar.offset(near, 2, near)))
            if (player.level().getBlockState(pos).is(RitualTableBlock.TABLE.get())) return true;
        return RitualAltar.rank(player, null) > 0;
    }

    // ---- the weapon

    static Quality quality(Player player, Billet billet, float awakening) {
        float average = (billet.smelt() + billet.hammer() + billet.quench() + awakening) / 4;
        Quality made = average >= ForgeTuning.MASTERWORK ? Quality.MASTERWORK : average >= ForgeTuning.FINE ? Quality.FINE
                : average >= ForgeTuning.SOUND ? Quality.SOUND : Quality.CRUDE;
        return Craftsman.atLeast(player, billet.sequence(), made);
    }

    /** The finished weapon, or an empty stack when its kind is no longer there. */
    static ItemStack finish(ServerPlayer player, Billet billet, float awakening, ItemStack wrap) {
        WeaponType type = null;
        for (WeaponType one : WeaponType.values()) if (one.itemId().equals(billet.type())) type = one;
        if (type == null) return ItemStack.EMPTY;
        Hilt hilt = hilt(wrap);
        Quality quality = quality(player, billet, awakening);
        ForgedWeapon.Temper temper = billet.temperPathway().isEmpty() ? null : new ForgedWeapon.Temper(billet.temperPathway(), billet.temperSequence());
        ItemStack weapon = SpiritWeapons.make(type, billet.sequence(), quality, temper, hilt == null ? Hilt.LEATHER : hilt, player.getName().getString());
        ForgedWeapon made = SpiritWeapons.of(weapon);
        if (quality == Quality.MASTERWORK && made != null && made.name().isEmpty())
            SpiritWeapons.set(weapon, made.withName(name(player.getRandom())));
        return weapon;
    }
    static String qualityOf(ItemStack weapon) {
        ForgedWeapon made = SpiritWeapons.of(weapon);
        return made == null ? Quality.SOUND.id() : made.quality().id();
    }

    private static final String[] FIRST = {"Ashen", "Silent", "Pale", "Crimson", "Hollow", "Last", "Gray", "Sleepless", "Gilded", "Drowned", "Burning", "Nameless", "Cold", "Weeping", "Starless"},
            SECOND = {"Oath", "Tide", "Vigil", "Whisper", "Verdict", "Hour", "Thorn", "Requiem", "Dawn", "Mercy", "Lantern", "Winter", "Promise", "Echo", "Covenant"};
    private static String name(RandomSource random) { return FIRST[random.nextInt(FIRST.length)] + " " + SECOND[random.nextInt(SECOND.length)]; }
}
