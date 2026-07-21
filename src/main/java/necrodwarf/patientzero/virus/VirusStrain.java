package necrodwarf.patientzero.virus;

import necrodwarf.patientzero.genetics.GeneModule;
import necrodwarf.patientzero.genetics.GenomeDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public record VirusStrain(
        String id,
        String name,
        List<String> targetSpecies,
        List<String> targetMarkers,
        List<GeneModule> modules
) {
    public VirusStrain {
        targetSpecies = List.copyOf(targetSpecies);
        targetMarkers = List.copyOf(targetMarkers);
        modules = modules.stream().distinct().toList();
    }

    public static VirusStrain create(Collection<String> species, Collection<String> markers, Collection<GeneModule> modules) {
        String id = UUID.randomUUID().toString();
        String shortId = id.substring(0, 4).toUpperCase(Locale.ROOT);
        return new VirusStrain(id, "PZ-" + shortId, List.copyOf(species), List.copyOf(markers), List.copyOf(modules));
    }

    public int capacityUsed() {
        return modules.stream().mapToInt(GeneModule::capacity).sum();
    }

    public int organicCost() {
        return calculateOrganicCost(targetSpecies.size(), modules);
    }

    public static int calculateOrganicCost(int targetCount, Collection<GeneModule> modules) {
        int geneCost = modules.stream().mapToInt(GeneModule::organicCost).sum();
        return Math.max(4, 4 + targetCount * 3 + geneCost / 5);
    }

    public int lethality() {
        return calculateLethality(modules);
    }

    public int transmissibility() {
        return calculateTransmissibility(modules);
    }

    public int stability() {
        return calculateStability(modules);
    }

    public int heatResistance() {
        return calculateHeatResistance(modules);
    }

    public int immuneEvasion() {
        return calculateImmuneEvasion(modules);
    }

    public int incubationTicks() {
        return calculateIncubationTicks(modules);
    }

    public static int calculateLethality(Collection<GeneModule> modules) {
        return clamp(8 + modules.stream().mapToInt(GeneModule::lethality).sum());
    }

    public static int calculateTransmissibility(Collection<GeneModule> modules) {
        return clamp(12 + modules.stream().mapToInt(GeneModule::transmissibility).sum());
    }

    public static int calculateStability(Collection<GeneModule> modules) {
        return clamp(22 + modules.stream().mapToInt(GeneModule::stability).sum());
    }

    public static int calculateHeatResistance(Collection<GeneModule> modules) {
        return clamp(8 + modules.stream().mapToInt(GeneModule::heatResistance).sum());
    }

    public static int calculateImmuneEvasion(Collection<GeneModule> modules) {
        return clamp(6 + modules.stream().mapToInt(GeneModule::immuneEvasion).sum());
    }

    public static int calculateIncubationTicks(Collection<GeneModule> modules) {
        int value = 1800 + modules.stream().mapToInt(GeneModule::incubationDelta).sum();
        return Mth.clamp(value, 400, 7200);
    }

    public boolean has(GeneModule module) {
        return modules.contains(module);
    }

    public double targetScore(String species, GenomeDefinition genome) {
        if (targetSpecies.contains(species)) {
            return 1.0;
        }
        if (targetMarkers.isEmpty()) {
            return 0.0;
        }
        Set<String> candidate = Set.copyOf(genome.markers());
        long matches = targetMarkers.stream().filter(candidate::contains).count();
        double ratio = matches / (double) targetMarkers.size();
        return ratio == 1.0 ? 0.58 : ratio >= 0.67 ? 0.22 : 0.0;
    }

    public double conflictWith(VirusStrain other) {
        Set<String> union = new LinkedHashSet<>(targetMarkers);
        union.addAll(other.targetMarkers);
        if (union.isEmpty()) return 1.0;
        Set<String> intersection = new LinkedHashSet<>(targetMarkers);
        intersection.retainAll(other.targetMarkers);
        double targetOverlap = intersection.size() / (double) union.size();

        long moduleOverlap = modules.stream().filter(other.modules::contains).count();
        double geneOverlap = moduleOverlap / (double) Math.max(1, Math.min(modules.size(), other.modules.size()));
        return Mth.clamp(targetOverlap * 0.7 + geneOverlap * 0.3, 0.0, 1.0);
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("name", name);
        tag.put("targets", strings(targetSpecies));
        tag.put("markers", strings(targetMarkers));
        tag.put("modules", strings(modules.stream().map(GeneModule::id).toList()));
        return tag;
    }

    public static VirusStrain fromTag(CompoundTag tag) {
        String id = tag.getString("id");
        if (id.isBlank()) id = UUID.randomUUID().toString();
        String name = tag.getString("name");
        if (name.isBlank()) name = "PZ-" + id.substring(0, Math.min(4, id.length())).toUpperCase(Locale.ROOT);
        return new VirusStrain(
                id,
                name,
                readStrings(tag.getList("targets", Tag.TAG_STRING)),
                readStrings(tag.getList("markers", Tag.TAG_STRING)),
                readStrings(tag.getList("modules", Tag.TAG_STRING)).stream().map(GeneModule::byName).toList()
        );
    }

    private static int clamp(int value) {
        return Mth.clamp(value, 0, 100);
    }

    private static ListTag strings(Collection<String> values) {
        ListTag list = new ListTag();
        values.forEach(value -> list.add(StringTag.valueOf(value)));
        return list;
    }

    private static List<String> readStrings(ListTag tag) {
        return tag.stream().map(value -> value.getAsString()).toList();
    }
}
