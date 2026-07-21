package necrodwarf.patientzero.genetics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import necrodwarf.patientzero.PatientZeroMod;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class GenomeCatalog {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Map<String, GenomeDefinition> DEFINITIONS = new LinkedHashMap<>();

    private static final List<String> VANILLA_LIVING_ENTITIES = List.of(
            "allay", "armadillo", "armor_stand", "axolotl", "bat", "bee", "blaze", "bogged", "breeze",
            "camel", "cat", "cave_spider", "chicken", "cod", "cow", "creeper", "dolphin", "donkey",
            "drowned", "elder_guardian", "ender_dragon", "enderman", "endermite", "evoker", "fox", "frog",
            "ghast", "giant", "glow_squid", "goat", "guardian", "hoglin", "horse", "husk", "illusioner",
            "iron_golem", "llama", "magma_cube", "mooshroom", "mule", "ocelot", "panda", "parrot", "phantom",
            "pig", "piglin", "piglin_brute", "pillager", "player", "polar_bear", "pufferfish", "rabbit",
            "ravager", "salmon", "sheep", "shulker", "silverfish", "skeleton", "skeleton_horse", "slime",
            "sniffer", "snow_golem", "spider", "squid", "stray", "strider", "tadpole", "trader_llama",
            "tropical_fish", "turtle", "vex", "villager", "vindicator", "wandering_trader", "warden", "witch",
            "wither", "wither_skeleton", "wolf", "zoglin", "zombie", "zombie_horse", "zombie_villager",
            "zombified_piglin"
    );

    private static final Set<String> UNDEAD = set(
            "bogged", "drowned", "giant", "husk", "phantom", "skeleton", "skeleton_horse", "stray", "wither",
            "wither_skeleton", "zoglin", "zombie", "zombie_horse", "zombie_villager", "zombified_piglin"
    );
    private static final Set<String> ARTHROPODS = set("bee", "cave_spider", "endermite", "silverfish", "spider");
    private static final Set<String> ELEMENTALS = set("allay", "blaze", "breeze", "ghast", "magma_cube", "slime", "vex");
    private static final Set<String> CONSTRUCTS = set("armor_stand", "iron_golem", "shulker", "snow_golem");
    private static final Set<String> BOSSES = set("elder_guardian", "ender_dragon", "warden", "wither");
    private static final Set<String> AQUATIC = set(
            "axolotl", "cod", "dolphin", "drowned", "elder_guardian", "glow_squid", "guardian", "pufferfish",
            "salmon", "squid", "tadpole", "tropical_fish", "turtle"
    );
    private static final Set<String> AVIAN = set("allay", "bat", "chicken", "parrot", "phantom", "vex");
    private static final Set<String> HUMANOID = set(
            "drowned", "evoker", "giant", "husk", "illusioner", "piglin", "piglin_brute", "pillager", "player",
            "skeleton", "stray", "villager", "vindicator", "wandering_trader", "witch", "wither_skeleton",
            "zombie", "zombie_villager", "zombified_piglin"
    );

    private GenomeCatalog() {
    }

    public static synchronized void loadAndCreateTemplate() {
        Path directory = FMLPaths.CONFIGDIR.get().resolve(PatientZeroMod.MOD_ID);
        Path file = directory.resolve("entity_genomes.json");
        Map<String, GenomeDefinition> loaded = new LinkedHashMap<>();

        try {
            Files.createDirectories(directory);
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    Template template = GSON.fromJson(reader, Template.class);
                    if (template != null && template.entities != null) {
                        loaded.putAll(template.entities);
                    }
                }
            }

            for (String id : VANILLA_LIVING_ENTITIES) {
                loaded.putIfAbsent("minecraft:" + id, defaultFor(id));
            }

            Template output = new Template();
            output.comment = "Generated template. Edit bloodType, immunityBias, markers and genes, then restart the game.";
            output.entities = loaded;
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(output, writer);
            }
        } catch (IOException | RuntimeException exception) {
            PatientZeroMod.LOGGER.error("Unable to load genome config {}. Built-in defaults will be used.", file, exception);
        }

        DEFINITIONS.clear();
        for (String id : VANILLA_LIVING_ENTITIES) {
            String key = "minecraft:" + id;
            DEFINITIONS.put(key, loaded.getOrDefault(key, defaultFor(id)));
        }
    }

    public static GenomeDefinition get(String entityId) {
        String normalized = entityId.toLowerCase(Locale.ROOT);
        GenomeDefinition configured = DEFINITIONS.get(normalized);
        if (configured != null) {
            return configured;
        }
        int separator = normalized.indexOf(':');
        return defaultFor(separator >= 0 ? normalized.substring(separator + 1) : normalized);
    }

    public static List<String> vanillaEntityIds() {
        return VANILLA_LIVING_ENTITIES.stream().map(id -> "minecraft:" + id).toList();
    }

    private static GenomeDefinition defaultFor(String id) {
        BloodType bloodType = BOSSES.contains(id) ? BloodType.UNSTABLE_BIOMASS
                : UNDEAD.contains(id) ? BloodType.ICHOR
                : ARTHROPODS.contains(id) ? BloodType.HEMOLYMPH
                : ELEMENTALS.contains(id) ? BloodType.ELEMENTAL_PLASMA
                : CONSTRUCTS.contains(id) ? BloodType.CONSTRUCT_ESSENCE
                : BloodType.BLOOD;

        LinkedHashSet<String> markers = new LinkedHashSet<>();
        markers.add("cellular");
        if (UNDEAD.contains(id)) markers.add("undead");
        if (ARTHROPODS.contains(id)) markers.add("arthropod");
        if (ELEMENTALS.contains(id)) markers.add("elemental");
        if (CONSTRUCTS.contains(id)) markers.add("construct");
        if (AQUATIC.contains(id)) markers.add("aquatic");
        if (AVIAN.contains(id)) markers.add("airborne_vertebrate");
        if (HUMANOID.contains(id)) markers.add("humanoid");
        if (BOSSES.contains(id)) markers.add("apex");
        if (id.equals("player")) markers.add("player");
        if (markers.size() == 1) markers.add("mammalian");

        LinkedHashSet<GeneModule> genes = new LinkedHashSet<>();
        genes.add(GeneModule.LATENCY);
        if (AVIAN.contains(id) || id.equals("ghast")) genes.add(GeneModule.AIRBORNE_CAPSID);
        if (set("bat", "ghast", "phantom", "pufferfish").contains(id)) genes.add(GeneModule.RESPIRATORY_TROPISM);
        if (set("rabbit", "silverfish", "slime", "magma_cube", "zombie").contains(id)) genes.add(GeneModule.RAPID_REPLICATION);
        if (set("blaze", "magma_cube", "strider").contains(id)) genes.add(GeneModule.THERMAL_TOLERANCE);
        if (set("armadillo", "shulker", "slime", "turtle").contains(id)) genes.add(GeneModule.ENVIRONMENTAL_SHELL);
        if (set("cave_spider", "pufferfish", "spider", "witch").contains(id)) genes.add(GeneModule.NEUROTROPISM);
        if (set("cow", "hoglin", "pig", "mooshroom", "sheep").contains(id)) genes.add(GeneModule.ENTERIC_TROPISM);
        if (UNDEAD.contains(id) || set("enderman", "witch").contains(id)) genes.add(GeneModule.IMMUNE_EVASION);
        if (set("creeper", "elder_guardian", "ravager", "warden", "wither", "wolf").contains(id)) genes.add(GeneModule.CYTOTOXIN);
        if (BOSSES.contains(id)) genes.add(GeneModule.HEMORRHAGIC_FACTOR);

        int immunityBias = CONSTRUCTS.contains(id) ? 12 : UNDEAD.contains(id) ? 7 : BOSSES.contains(id) ? 15 : 0;
        return new GenomeDefinition(
                bloodType.id(),
                immunityBias,
                new ArrayList<>(markers),
                genes.stream().map(GeneModule::id).toList()
        );
    }

    private static Set<String> set(String... values) {
        return Set.copyOf(Arrays.asList(values));
    }

    private static final class Template {
        private String comment;
        private Map<String, GenomeDefinition> entities;
    }
}
