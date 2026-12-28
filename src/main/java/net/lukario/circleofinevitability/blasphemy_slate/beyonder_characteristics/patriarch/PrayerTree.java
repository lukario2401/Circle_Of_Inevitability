package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.List;

/**
 * The trees that answer a prayer. A new tree is one entry in ALL (its trunk blocks, what its answer does, what its treant does) with a
 * model answer_<id> and treant_<id> (tools/model_gen/patriarch/treants.py). A tree nobody has a line for answers like an oak.
 */
public abstract class PrayerTree {

    public final String id, name, description;
    /** What it is known by: trunks, saplings. */
    final List<Block> marks;

    PrayerTree(String id, String name, String description, Block... marks) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.marks = List.of(marks);
    }

    /** Every second while it answers. */
    void second(ServerPlayer caster, ServerLevel sl) {}

    /** Whoever prayed is struck (and 'attacker' may be null). */
    void struck(ServerPlayer caster, LivingEntity attacker, LivingHurtEvent event) {}

    /** Whoever prayed strikes. */
    void strikes(ServerPlayer caster, LivingEntity victim, LivingHurtEvent event) {}

    /** Its treant: health. */
    float treantHealth() { return 120; }

    float treantSpeed() { return 1f; }

    void treantStrikes(Mob treant, LivingEntity victim, LivingHurtEvent event) {}

    void treantStruck(Mob treant, LivingEntity attacker, LivingHurtEvent event) {}

    void treantSecond(Mob treant, LivingEntity owner, ServerLevel sl) {}

    static PrayerTree of(String id) {
        return ALL.stream().filter(one -> one.id.equals(id)).findFirst().orElse(ALL.get(0));
    }

    /** The tree this block belongs to, or null. */
    static PrayerTree by(Block block) {
        return ALL.stream().filter(one -> one.marks.contains(block)).findFirst().orElse(null);
    }

    public static final List<PrayerTree> ALL = List.of(
            new PrayerTree("oak", "Oak", "You and friends within 8 blocks take 25% less.", Blocks.OAK_LOG, Blocks.OAK_SAPLING) {
                @Override void struck(ServerPlayer caster, LivingEntity attacker, LivingHurtEvent event) { event.setAmount(event.getAmount() * 0.75f); }
                @Override float treantHealth() { return 240; }
            },
            new PrayerTree("birch", "Birch", "Nothing foul stays on you longer than a second.", Blocks.BIRCH_LOG, Blocks.BIRCH_SAPLING) {
                @Override void second(ServerPlayer caster, ServerLevel sl) { Spells.harmfulEffects(caster).forEach(effect -> caster.removeEffect(effect.getEffect())); }
                @Override float treantSpeed() { return 1.5f; }
                @Override void treantSecond(Mob treant, LivingEntity owner, ServerLevel sl) {
                    for (LivingEntity one : Spells.alliesAround(owner, sl, treant.position(), 4)) Spells.cleanse(one);
                }
            },
            new PrayerTree("spruce", "Spruce", "Enemies within 8 blocks are 30% slower, and cold does nothing to you.", Blocks.SPRUCE_LOG, Blocks.SPRUCE_SAPLING) {
                @Override void second(ServerPlayer caster, ServerLevel sl) {
                    caster.setTicksFrozen(0);
                    for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), 8)) one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1), caster);
                }
                @Override void treantStrikes(Mob treant, LivingEntity victim, LivingHurtEvent event) {
                    victim.setTicksFrozen(victim.getTicksRequiredToFreeze() + 100);
                    victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2));
                }
            },
            new PrayerTree("jungle", "Jungle", "You reach 3 blocks further, and what you strike is pulled close.", Blocks.JUNGLE_LOG, Blocks.JUNGLE_SAPLING) {
                @Override void strikes(ServerPlayer caster, LivingEntity victim, LivingHurtEvent event) { Spells.pull(victim, caster.position(), 0.7, 0.2); }
                @Override void treantStrikes(Mob treant, LivingEntity victim, LivingHurtEvent event) { Spells.pull(victim, treant.position(), 0.7, 0.2); }
            },
            new PrayerTree("acacia", "Acacia", "Whoever strikes you takes 40% of it back.", Blocks.ACACIA_LOG, Blocks.ACACIA_SAPLING) {
                @Override void struck(ServerPlayer caster, LivingEntity attacker, LivingHurtEvent event) {
                    if (attacker != null) PatriarchPriest.backAt(caster, attacker, event.getAmount() * 0.4f);
                }
                @Override void treantStruck(Mob treant, LivingEntity attacker, LivingHurtEvent event) { PatriarchPriest.backAt(treant, attacker, 5f); }
            },
            new PrayerTree("dark_oak", "Dark Oak", "In the dark nobody sees you, and your first blow out of it does double.", Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_SAPLING) {
                @Override void second(ServerPlayer caster, ServerLevel sl) {
                    if (sl.getMaxLocalRawBrightness(caster.blockPosition()) < 8 && caster.tickCount - caster.getLastHurtMobTimestamp() > 40) Unnoticed.hide(caster, 30);
                }
                @Override void strikes(ServerPlayer caster, LivingEntity victim, LivingHurtEvent event) {
                    if (Unnoticed.isUnnoticed(caster)) event.setAmount(event.getAmount() * 2);
                }
                @Override void treantSecond(Mob treant, LivingEntity owner, ServerLevel sl) {
                    if (sl.getMaxLocalRawBrightness(treant.blockPosition()) < 8) Unnoticed.hide(treant, 30);
                }
            },
            new PrayerTree("mangrove", "Mangrove", "You cannot be pushed, held or moved, and you walk on water.", Blocks.MANGROVE_LOG, Blocks.MANGROVE_PROPAGULE) {
                @Override void treantStrikes(Mob treant, LivingEntity victim, LivingHurtEvent event) {
                    net.lukario.circleofinevitability.status.Statue.hold(victim, "patriarch_mangrove", 20, 0f);
                }
            },
            new PrayerTree("cherry", "Cherry", "One blow in four meets only petals. Friends in your petals heal.", Blocks.CHERRY_LOG, Blocks.CHERRY_SAPLING) {
                @Override void second(ServerPlayer caster, ServerLevel sl) {
                    if (caster.tickCount % 40 < 20) for (LivingEntity one : Spells.alliesAround(caster, sl, caster.position(), 6)) Healing.apply(caster, one, 2f);
                }
                @Override void treantSecond(Mob treant, LivingEntity owner, ServerLevel sl) {
                    LivingEntity worst = null;
                    for (LivingEntity one : Spells.alliesAround(owner, sl, treant.position(), 16))
                        if (one.getHealth() < one.getMaxHealth() && (worst == null || one.getHealth() / one.getMaxHealth() < worst.getHealth() / worst.getMaxHealth())) worst = one;
                    if (worst != null) Healing.apply(owner, worst, 3f);
                }
            },
            new PrayerTree("pale_oak", "Pale Oak", "An enemy that looks at you cannot move its feet, for 1 second in every 4.", Blocks.PALE_OAK_LOG, Blocks.PALE_OAK_SAPLING) {
                @Override void second(ServerPlayer caster, ServerLevel sl) {
                    if (caster.tickCount % 80 >= 20) return;
                    for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), 24))
                        if (PatriarchPriest.looksAt(one, caster)) one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 6), caster);
                }
                @Override float treantHealth() { return 200; }
            },
            new PrayerTree("azalea", "Azalea", "One blow in four is a sure critical hit, and what you kill drops twice as much.", Blocks.AZALEA, Blocks.FLOWERING_AZALEA) {
                @Override void strikes(ServerPlayer caster, LivingEntity victim, LivingHurtEvent event) {
                    if (caster.getRandom().nextFloat() < 0.25f) event.setAmount(event.getAmount() * 1.5f);
                }
                @Override void treantStrikes(Mob treant, LivingEntity victim, LivingHurtEvent event) {
                    if (treant.getRandom().nextFloat() < 0.25f) event.setAmount(event.getAmount() * 3);
                }
            },
            new PrayerTree("crimson", "Crimson Fungus", "30% more damage, and fire does nothing to you.", Blocks.CRIMSON_STEM, Blocks.CRIMSON_FUNGUS) {
                @Override void second(ServerPlayer caster, ServerLevel sl) { Spells.keepEffect(caster, MobEffects.FIRE_RESISTANCE, 0, 40); }
                @Override void strikes(ServerPlayer caster, LivingEntity victim, LivingHurtEvent event) { event.setAmount(event.getAmount() * 1.3f); }
                @Override void treantStrikes(Mob treant, LivingEntity victim, LivingHurtEvent event) {
                    victim.igniteForSeconds(4);
                    if (treant.isOnFire()) event.setAmount(event.getAmount() * 1.5f);
                }
            },
            new PrayerTree("warped", "Warped Fungus", "Press sneak twice, quickly, to step 12 blocks to where you look.", Blocks.WARPED_STEM, Blocks.WARPED_FUNGUS) {
                @Override void treantSecond(Mob treant, LivingEntity owner, ServerLevel sl) {
                    LivingEntity target = treant.getTarget();
                    if (target != null && treant.distanceToSqr(target) > 36) PatriarchPriest.stepTo(treant, sl, target.position());
                }
            },
            new PrayerTree("chorus", "Chorus", "Whoever strikes you is suddenly 12 blocks away.", Blocks.CHORUS_PLANT, Blocks.CHORUS_FLOWER) {
                @Override void struck(ServerPlayer caster, LivingEntity attacker, LivingHurtEvent event) {
                    if (attacker == null || Spells.cannotBeMoved(attacker) || Spells.isBoss(attacker) || !(caster.level() instanceof ServerLevel sl)) return;
                    Vec3 away = attacker.position().subtract(caster.position()).multiply(1, 0, 1).normalize();
                    PatriarchPriest.stepTo(attacker, sl, attacker.position().add(away.scale(12)));
                }
                @Override void treantSecond(Mob treant, LivingEntity owner, ServerLevel sl) {
                    if (treant.distanceToSqr(owner) > 16 * 16) PatriarchPriest.stepTo(treant, sl, owner.position());
                }
            },
            new PrayerTree("mother", "The Mother Tree", "20 seconds: your blows are 40% stronger, and every enemy within 16 blocks wants more and more. So do you.") {
                @Override void second(ServerPlayer caster, ServerLevel sl) {
                    for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), 16)) {
                        Craving.Want most = Craving.strongest(one);
                        Craving.add(caster, one, most != null ? most.desire : Desire.natureOf(one), 5, Patriarch.SUPPLICANT);
                    }
                    Craving.give(caster, caster, Desire.GLUTTONY, 5);              // and so do you
                    if (Craving.of(caster, Desire.GLUTTONY) >= Craving.LOST) {
                        net.lukario.circleofinevitability.status.Silence.apply(caster, 50);
                        Craving.calm(caster, 40);
                    }
                    Spells.sound(sl, caster.position(), net.minecraft.sounds.SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.7f, 0.4f);
                }
                @Override void strikes(ServerPlayer caster, LivingEntity victim, LivingHurtEvent event) { event.setAmount(event.getAmount() * 1.4f); }
            });
}
