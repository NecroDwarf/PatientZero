package necrodwarf.patientzero;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue EXTRACTOR_TIME;
    public static final ModConfigSpec.IntValue SEQUENCER_TIME;
    public static final ModConfigSpec.IntValue CONSTRUCTOR_TIME;
    public static final ModConfigSpec.IntValue INCUBATOR_BASE_TIME;
    public static final ModConfigSpec.IntValue ANALYZER_TIME;
    public static final ModConfigSpec.IntValue TRANSMISSION_INTERVAL;
    public static final ModConfigSpec.DoubleValue TRANSMISSION_RADIUS;
    public static final ModConfigSpec.DoubleValue BASE_TRANSMISSION_CHANCE;
    public static final ModConfigSpec.BooleanValue INFECT_PLAYERS;
    public static final ModConfigSpec.IntValue MAX_INFECTIONS;
    public static final ModConfigSpec.IntValue NATURAL_ANTIBODY_DAYS;
    public static final ModConfigSpec.IntValue VACCINE_DAYS;
    public static final ModConfigSpec.IntValue MAX_INNATE_IMMUNITY;
    public static final ModConfigSpec.IntValue GENE_CAPACITY;

    public static final ModConfigSpec SPEC;

    static {
        BUILDER.push("machines");
        EXTRACTOR_TIME = ticks("extractorTime", 200, "Blood extractor processing time.");
        SEQUENCER_TIME = ticks("sequencerTime", 600, "Genome sequencer processing time.");
        CONSTRUCTOR_TIME = ticks("constructorTime", 900, "Virus constructor base processing time.");
        INCUBATOR_BASE_TIME = ticks("incubatorBaseTime", 1200, "Petri incubator base processing time.");
        ANALYZER_TIME = ticks("analyzerTime", 300, "Medical analyzer processing time.");
        BUILDER.pop();

        BUILDER.push("infection");
        TRANSMISSION_INTERVAL = BUILDER.comment("Ticks between infection and symptom checks.")
                .defineInRange("transmissionInterval", 100, 20, 1200);
        TRANSMISSION_RADIUS = BUILDER.comment("Airborne transmission radius in blocks.")
                .defineInRange("transmissionRadius", 5.0, 1.0, 32.0);
        BASE_TRANSMISSION_CHANCE = BUILDER.comment("Base chance per check before strain and protection modifiers.")
                .defineInRange("baseTransmissionChance", 0.08, 0.0, 1.0);
        INFECT_PLAYERS = BUILDER.comment("Allow viruses to infect players.").define("infectPlayers", true);
        MAX_INFECTIONS = BUILDER.comment("Maximum simultaneous infections per creature.")
                .defineInRange("maxInfections", 2, 1, 8);
        NATURAL_ANTIBODY_DAYS = BUILDER.comment("Duration of weak post-infection antibodies in Minecraft days.")
                .defineInRange("naturalAntibodyDays", 3, 1, 30);
        VACCINE_DAYS = BUILDER.comment("Duration of vaccine protection in Minecraft days.")
                .defineInRange("vaccineDays", 14, 1, 120);
        MAX_INNATE_IMMUNITY = BUILDER.comment("Maximum rolled innate immunity. Never grants complete immunity.")
                .defineInRange("maxInnateImmunity", 70, 0, 90);
        BUILDER.pop();

        BUILDER.push("virusDesign");
        GENE_CAPACITY = BUILDER.comment("Maximum genetic capacity of one strain.")
                .defineInRange("geneCapacity", 10, 4, 32);
        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    private Config() {
    }

    private static ModConfigSpec.IntValue ticks(String name, int value, String comment) {
        return BUILDER.comment(comment).defineInRange(name, value, 20, 72000);
    }
}
