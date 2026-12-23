package net.lukario.circleofinevitability.combat;
import java.util.*;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
/** Stable IDs for native key variants and individual wheel entries, usable by any learning/inspection power. */
public final class AbilityCatalog {
    private AbilityCatalog() {}
    public record Power(String id, String name, String icon, int sequence, Casts.Cast cast) {}
    public static String id(Casts.Cast cast) {
        if (cast.combo() != null) return cast.combo().id();
        return cast.entry()!=null ? "wheel/"+cast.wheel().id()+"/"+cast.entry().key()
                : "key/"+cast.pathway()+"/"+cast.key()+"/"+cast.sneak();
    }
    public static Map<String,Power> all() {
        AbilityCatalogBootstrap.initialize();
        Map<String,Power> result=new LinkedHashMap<>();
        UUID nobody=new UUID(0,0);
        for (var a:PathwayAbilities.ALL) if (a.stealable()) {
            for (boolean sneak:new boolean[]{false,true}) {
                if (sneak && !a.sneakForm()) continue;
                var cast=new Casts.Cast(nobody,"",a.pathway(),a.key(),sneak,null,null,a,"",Vec3.ZERO,0);
                String slug=net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames.slug(a.pathway());
                String icon="ability_menus/"+slug+"/"+cast.name().replace(" (sneak)","").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","_");
                result.put(id(cast),new Power(id(cast),a.pathway()+": "+cast.name(),icon,a.sequence(),cast));
            }
        }
        for (var wheel:AbilityWheel.registered()) for (var e:wheel.entries()) if (e.copyable()) {
            var cast=new Casts.Cast(nobody,"",wheel.pathway(),0,false,wheel,e,null,"",Vec3.ZERO,0);
            String owner=wheel.pathway();
            String label=(owner.equals("none")?wheel.title():owner)+": "+e.name();
            result.put(id(cast),new Power(id(cast),label,e.icon(),e.sequence(),cast));
        }
        return result;
    }
    /** Resolve an actual mob wheel pick before it is reported to observers. */
    public static AbilityWheel wheelFor(String pathway, String entry) {
        AbilityCatalogBootstrap.initialize();
        for (AbilityWheel wheel : AbilityWheel.registered()) {
            if (wheel.entry(entry) != null && pathway.equals(wheel.pathway())) return wheel;
        }
        return null;
    }

    /**
     * What a whole soul of 'pathway' at 'sequence' can lend, as Grazing takes it (ProfanePresbyterGrazing.soulOf):
     * every copyable key form and wheel entry it reaches, a key that only opens a wheel listed by its entries instead,
     * weakest Sequence first. The Hanged Man's glove uses it too.
     */
    public static List<Power> soulPowers(String pathway, int sequence) {
        // built once per Pathway and Sequence: all() rebuilds the whole catalog, far too slow to run per list row
        return SOUL_POWERS.computeIfAbsent(pathway + "|" + sequence, k -> buildSoulPowers(pathway, sequence));
    }

    private static final Map<String, List<Power>> SOUL_POWERS = new java.util.concurrent.ConcurrentHashMap<>();

    private static List<Power> buildSoulPowers(String pathway, int sequence) {
        Set<String> wheelKeys = new HashSet<>();
        for (AbilityWheel wheel : AbilityWheel.registered()) wheelKeys.add(wheel.pathway() + "|" + wheel.title());
        return all().values().stream()
                .filter(p -> p.sequence() >= sequence && p.cast().pathway().equals(pathway) && p.cast().copyable())
                .filter(p -> p.cast().ability() == null || p.cast().entry() != null
                        || !wheelKeys.contains(p.cast().pathway() + "|" + p.cast().ability().name()))
                .sorted(Comparator.comparingInt(Power::sequence).reversed().thenComparing(Power::name))
                .toList();
    }

    /** "Door Opening" for "Door: Door Opening": a Power's name without its Pathway. */
    public static String shortName(Power power) {
        String name = power.name();
        int colon = name.indexOf(": ");
        return colon >= 0 ? name.substring(colon + 2) : name;
    }

    public static List<Power> of(LivingEntity entity) {
        String pathway=Beyonders.pathwayOf(entity);int sequence=Beyonders.sequenceOf(entity);
        return all().values().stream().filter(p->p.sequence()>=sequence && p.cast().pathway().equals(pathway)).toList();
    }
}
