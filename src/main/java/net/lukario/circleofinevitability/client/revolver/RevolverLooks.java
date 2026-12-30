package net.lukario.circleofinevitability.client.revolver;

import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * The looks of a shot by tier and by bullet, and what the drawing code reads off a revolver's stack.
 *
 * A new tier: a line in LOOKS (and see RevolverClient). A new special bullet: a line in BULLETS under its item's name, and its colours in BULLETS of
 * tools/model_gen/gear/revolver.py (then run it), so that it can be seen in the drum too. A bullet that is not listed looks like the tier's own.
 */
public final class RevolverLooks {
    private RevolverLooks() {}

    /**
     * Colours are ARGB. 'fire': the glare at the muzzle and at the target; 'spark', 'ember': sparks at first and as they die; 'smoke': the powder;
     * 'tint': multiplies the strip that is the shot's line; 'tracer', 'hole': which painted strip and hole (tools/model_gen/gear/fx.py); 'size': of it all;
     * 'lingers': ticks the line stays in the air; 'ghosts': how many small ghosts come out.
     */
    public record Look(int fire, int spark, int ember, int smoke, int tint, int tracer, int hole, float size, int lingers, int ghosts) {
        /** This look in the colours of a special bullet: size, ghosts and hole stay the tier's. */
        Look with(Bullet b) {
            return new Look(b.fire, b.spark, b.ember, b.smoke, b.tint, b.tracer, hole, size, lingers + 3, ghosts);
        }
    }

    /** A special bullet: 'skin' is its name in the drum (skin_round_..., skin_tip_...), the rest its colours as in Look. */
    public record Bullet(String skin, int fire, int spark, int ember, int smoke, int tint, int tracer) {}

    private static final Look[] LOOKS = {
            new Look(0xFFFFC766, 0xFFFFE9A8, 0x40FF6A1E, 0xFFD8D3CB, 0xFFFFFFFF, 1, 1, 1.0f, 5, 0),
            new Look(0xFFFFD9DC, 0xFFFFFFFF, 0x40D42A3C, 0xFFC3C6D2, 0xFFFFFFFF, 2, 2, 1.12f, 7, 0),
            new Look(0xFF8DF0C8, 0xFFE4FFF4, 0x402F8F72, 0xFFA9C9BC, 0xFFFFFFFF, 3, 3, 1.35f, 13, 5)};

    private static final Map<String, Bullet> BULLETS = Map.of(
            "life_drinking_bullet", new Bullet("life", 0xFFFF4A54, 0xFFFFB0A8, 0x60A81A2C, 0xFFB98C8C, 0xFFFF6A6A, 2),
            "implosion_bullet", new Bullet("implosion", 0xFF9DB4FF, 0xFFFFFFFF, 0x6035459A, 0xFF7A86B4, 0xFFB4C6FF, 2),
            "impregnating_bullet", new Bullet("impregnating", 0xFFE3C58A, 0xFFF4E6BE, 0x605D7A36, 0xFF94815F, 0xFFC9AE74, 1),
            "poison_bullet", new Bullet("poison", 0xFFC8EE3C, 0xFFF6FFB0, 0x604F7312, 0xFF93A857, 0xFFCDF23E, 3),
            "putrid_bullet", new Bullet("putrid", 0xFFB6AA46, 0xFFE4DC90, 0x60453F16, 0xFF6F6A34, 0xFFA89C3C, 3),
            "weakening_bullet", new Bullet("weakening", 0xFF2FA868, 0xFF9CF0BC, 0x600C3F25, 0xFF3E5A4A, 0xFF2C9A5C, 3),
            "deprivation_bullet", new Bullet("deprivation", 0xFFB9B9C0, 0xFFE8E8EC, 0x603D3D46, 0xFF6E6D74, 0xFF9A9AA2, 2));

    static Look look(int tier, Item round) {
        Look look = LOOKS[Math.max(0, Math.min(LOOKS.length, tier) - 1)];
        Bullet bullet = bullet(round);
        return bullet == null ? look : look.with(bullet);
    }

    /** The special bullet this item is, or null. */
    static Bullet bullet(Item round) {
        if (round == null) return null;
        Identifier id = BuiltInRegistries.ITEM.getKey(round);
        return id == null ? null : BULLETS.get(id.getPath());
    }

    // ---- off the stack

    /** 1, 2, 3...: which revolver this is; 0 for anything else. */
    static int tier(ItemStack stack) {
        return stack != null && stack.getItem() instanceof RevolverItem gun ? gun.tier : 0;
    }

    /** The round that a reload puts in next, as far as this client can know: what it takes first is in the off hand, then in the inventory. */
    static Item next(Player holder) {
        if (RevolverItem.isAmmo(holder.getOffhandItem())) return holder.getOffhandItem().getItem();
        if (holder == Minecraft.getInstance().player)
            for (ItemStack stack : holder.getInventory()) if (RevolverItem.isAmmo(stack)) return stack.getItem();
        return null;
    }
}
