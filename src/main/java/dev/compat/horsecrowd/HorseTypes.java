package dev.compat.horsecrowd;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/** Entity type ids a rider can be mounted on. Better Horses breeds are picked up from the registry. */
final class HorseTypes {

    static final String VANILLA = "minecraft:horse";
    static final String RANDOM_BREED = "random-breed";

    private static final String BETTER_HORSES_NAMESPACE = "icys-better-horses";

    private HorseTypes() {}

    /** Breed entity ids from Icy's Better Horses (carts and similar are left out). */
    static List<String> breeds() {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (!id.getNamespace().equals(BETTER_HORSES_NAMESPACE)) {
                continue;
            }
            String path = id.getPath();
            if (path.contains("cart") || path.contains("wagon") || path.contains("carriage")) {
                continue;
            }
            out.add(id.toString());
        }
        out.sort(String::compareTo);
        return out;
    }

    /** Choices for the menu: vanilla horse, a random breed (if the mod is present), then every breed. */
    static List<String> choices() {
        List<String> out = new ArrayList<>();
        out.add(VANILLA);
        List<String> breeds = breeds();
        if (!breeds.isEmpty()) {
            out.add(RANDOM_BREED);
            out.addAll(breeds);
        }
        return out;
    }

    static String label(String id) {
        if (id.equals(RANDOM_BREED)) {
            return "Random breed";
        }
        if (id.equals(VANILLA)) {
            return "Vanilla horse";
        }
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1).replace('_', ' ') : id;
    }
}
