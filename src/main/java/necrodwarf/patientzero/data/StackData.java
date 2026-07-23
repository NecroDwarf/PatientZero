package necrodwarf.patientzero.data;

import necrodwarf.patientzero.genetics.BloodType;
import necrodwarf.patientzero.virus.VirusStrain;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class StackData {
    private static final String ROOT = "patientzero";

    private StackData() {
    }

    public static void writeBloodSample(ItemStack stack, BloodSample sample) {
        edit(stack, root -> {
            CompoundTag blood = new CompoundTag();
            blood.putString("species", sample.species());
            blood.putString("subject_id", sample.subjectId());
            blood.putString("blood_type", sample.bloodType().id());
            blood.putInt("innate_immunity", sample.innateImmunity());
            ListTag strains = new ListTag();
            sample.strains().forEach(strain -> strains.add(strain.toTag()));
            blood.put("strains", strains);
            blood.put("infections", infections(sample.infections()));
            root.put("blood", blood);
        });
    }

    public static Optional<BloodSample> readBloodSample(ItemStack stack) {
        CompoundTag root = root(stack);
        if (!root.contains("blood")) return Optional.empty();
        CompoundTag blood = root.getCompound("blood");
        ListTag list = blood.getList("strains", Tag.TAG_COMPOUND);
        List<InfectionSnapshot> diagnostics = readInfections(blood.getList("infections", Tag.TAG_COMPOUND));
        if (diagnostics.isEmpty() && !list.isEmpty()) {
            diagnostics = list.stream()
                    .filter(CompoundTag.class::isInstance)
                    .map(CompoundTag.class::cast)
                    .map(VirusStrain::fromTag)
                    .map(strain -> new InfectionSnapshot(strain, 0L, strain.incubationTicks(), 0))
                    .toList();
        }
        return Optional.of(new BloodSample(
                blood.getString("species"),
                blood.getString("subject_id"),
                BloodType.byName(blood.getString("blood_type")),
                blood.getInt("innate_immunity"),
                diagnostics
        ));
    }

    public static void writeSpecies(ItemStack stack, String key, String species) {
        edit(stack, root -> root.putString(key, species));
    }

    public static String readSpecies(ItemStack stack, String key) {
        return root(stack).getString(key);
    }

    public static void writeResearch(ItemStack stack, Collection<String> species) {
        edit(stack, root -> root.put("research", strings(species)));
    }

    public static Set<String> readResearch(ItemStack stack) {
        return new LinkedHashSet<>(readStrings(root(stack).getList("research", Tag.TAG_STRING)));
    }

    public static void writeStrain(ItemStack stack, VirusStrain strain) {
        edit(stack, root -> root.put("strain", strain.toTag()));
    }

    public static Optional<VirusStrain> readStrain(ItemStack stack) {
        CompoundTag root = root(stack);
        return root.contains("strain") ? Optional.of(VirusStrain.fromTag(root.getCompound("strain"))) : Optional.empty();
    }

    public static void writeAnalysis(ItemStack stack, BloodSample sample) {
        edit(stack, root -> {
            root.putString("analysis_species", sample.species());
            root.putString("analysis_subject_id", sample.subjectId());
            root.putString("analysis_blood_type", sample.bloodType().id());
            root.putInt("analysis_immunity", sample.innateImmunity());
            ListTag strains = new ListTag();
            sample.strains().forEach(strain -> strains.add(strain.toTag()));
            root.put("analysis_strains", strains);
            root.put("analysis_infections", infections(sample.infections()));
        });
    }

    public static List<VirusStrain> readAnalysis(ItemStack stack) {
        ListTag list = root(stack).getList("analysis_strains", Tag.TAG_COMPOUND);
        return list.stream().filter(CompoundTag.class::isInstance).map(CompoundTag.class::cast).map(VirusStrain::fromTag).toList();
    }

    public static String readAnalysisSpecies(ItemStack stack) {
        return root(stack).getString("analysis_species");
    }

    public static BloodType readAnalysisBloodType(ItemStack stack) {
        return BloodType.byName(root(stack).getString("analysis_blood_type"));
    }

    public static int readAnalysisImmunity(ItemStack stack) {
        return root(stack).getInt("analysis_immunity");
    }

    public static String readAnalysisSubjectId(ItemStack stack) {
        return root(stack).getString("analysis_subject_id");
    }

    public static List<InfectionSnapshot> readAnalysisDiagnostics(ItemStack stack) {
        CompoundTag root = root(stack);
        List<InfectionSnapshot> diagnostics = readInfections(root.getList("analysis_infections", Tag.TAG_COMPOUND));
        if (!diagnostics.isEmpty()) return diagnostics;
        return readAnalysis(stack).stream()
                .map(strain -> new InfectionSnapshot(strain, 0L, strain.incubationTicks(), 0))
                .toList();
    }

    public static void refreshAnalysisDiagnostics(ItemStack stack, Collection<InfectionSnapshot> diagnostics) {
        edit(stack, root -> {
            root.put("analysis_infections", infections(diagnostics));
            ListTag strains = new ListTag();
            diagnostics.forEach(diagnostic -> strains.add(diagnostic.strain().toTag()));
            root.put("analysis_strains", strains);
        });
    }

    public static void writeMachineMemory(ItemStack stack, Collection<String> research) {
        edit(stack, root -> root.put("machine_memory", strings(research)));
    }

    public static Set<String> readMachineMemory(ItemStack stack) {
        return new LinkedHashSet<>(readStrings(root(stack).getList("machine_memory", Tag.TAG_STRING)));
    }

    public static void writeContamination(ItemStack stack, VirusStrain strain) {
        edit(stack, root -> root.put("food_contamination", strain.toTag()));
    }

    public static Optional<VirusStrain> readContamination(ItemStack stack) {
        CompoundTag root = root(stack);
        return root.contains("food_contamination")
                ? Optional.of(VirusStrain.fromTag(root.getCompound("food_contamination")))
                : Optional.empty();
    }

    public static void clearContamination(ItemStack stack) {
        edit(stack, root -> root.remove("food_contamination"));
    }

    public static void clearLegacyCellSpecies(ItemStack stack) {
        CompoundTag all = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!all.contains(ROOT)) return;
        CompoundTag root = all.getCompound(ROOT);
        if (!root.contains("cell_species")) return;

        root.remove("cell_species");
        if (root.isEmpty()) {
            all.remove(ROOT);
        } else {
            all.put(ROOT, root);
        }
        if (all.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
        }
    }

    private static CompoundTag root(ItemStack stack) {
        CompoundTag all = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return all.contains(ROOT) ? all.getCompound(ROOT) : new CompoundTag();
    }

    private static void edit(ItemStack stack, java.util.function.Consumer<CompoundTag> editor) {
        CompoundTag all = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag root = all.contains(ROOT) ? all.getCompound(ROOT) : new CompoundTag();
        editor.accept(root);
        all.put(ROOT, root);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
    }

    private static ListTag strings(Collection<String> values) {
        ListTag list = new ListTag();
        values.forEach(value -> list.add(StringTag.valueOf(value)));
        return list;
    }

    private static List<String> readStrings(ListTag tag) {
        return tag.stream().map(value -> value.getAsString()).toList();
    }

    private static ListTag infections(Collection<InfectionSnapshot> diagnostics) {
        ListTag list = new ListTag();
        diagnostics.forEach(diagnostic -> {
            CompoundTag tag = new CompoundTag();
            tag.put("strain", diagnostic.strain().toTag());
            tag.putLong("elapsed", diagnostic.elapsedTicks());
            tag.putInt("phase", diagnostic.phaseTicks());
            tag.putInt("treatment", diagnostic.treatment());
            list.add(tag);
        });
        return list;
    }

    private static List<InfectionSnapshot> readInfections(ListTag list) {
        return list.stream()
                .filter(CompoundTag.class::isInstance)
                .map(CompoundTag.class::cast)
                .filter(tag -> tag.contains("strain"))
                .map(tag -> new InfectionSnapshot(
                        VirusStrain.fromTag(tag.getCompound("strain")),
                        tag.getLong("elapsed"),
                        Math.max(1, tag.getInt("phase")),
                        tag.getInt("treatment")
                ))
                .toList();
    }
}
