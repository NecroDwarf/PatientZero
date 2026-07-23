package necrodwarf.patientzero.item;

import necrodwarf.patientzero.data.StackData;
import necrodwarf.patientzero.genetics.GenomeCatalog;
import necrodwarf.patientzero.virus.VirusStrain;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.Locale;

public class DataTooltipItem extends Item {
    public DataTooltipItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);

        String genomeSpecies = StackData.readSpecies(stack, "genome_species");
        if (!genomeSpecies.isBlank()) {
            tooltip.add(Component.translatable("tooltip.patientzero.species", translatedEntity(genomeSpecies)).withStyle(ChatFormatting.AQUA));
            GenomeCatalog.get(genomeSpecies).genes().forEach(gene -> tooltip.add(
                    Component.translatable("tooltip.patientzero.genome_unlock", Component.translatable(gene.translationKey()))
                            .withStyle(ChatFormatting.DARK_AQUA)));
        }

        var research = StackData.readResearch(stack);
        if (!research.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.patientzero.research_count", research.size()).withStyle(ChatFormatting.AQUA));
            long geneCount = research.stream().flatMap(species -> GenomeCatalog.get(species).genes().stream()).distinct().count();
            tooltip.add(Component.translatable("tooltip.patientzero.research_gene_count", geneCount)
                    .withStyle(ChatFormatting.DARK_AQUA));
            research.stream().limit(4).forEach(species -> tooltip.add(
                    Component.translatable("tooltip.patientzero.research_species", translatedEntity(species))
                            .withStyle(ChatFormatting.GRAY)));
            if (research.size() > 4) {
                tooltip.add(Component.translatable("tooltip.patientzero.research_more", research.size() - 4)
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }

        StackData.readStrain(stack).ifPresent(strain -> addStrain(tooltip, strain));

        String analysisSpecies = StackData.readAnalysisSpecies(stack);
        if (!analysisSpecies.isBlank()) {
            tooltip.add(Component.translatable("tooltip.patientzero.analysis_subject", translatedEntity(analysisSpecies)).withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.translatable("tooltip.patientzero.blood_type",
                    Component.translatable(StackData.readAnalysisBloodType(stack).translationKey())).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.patientzero.immunity", StackData.readAnalysisImmunity(stack))
                    .withStyle(ChatFormatting.AQUA));
            var diagnostics = StackData.readAnalysisDiagnostics(stack);
            if (diagnostics.isEmpty()) {
                tooltip.add(Component.translatable("tooltip.patientzero.analysis_clear").withStyle(ChatFormatting.GREEN));
            } else {
                diagnostics.forEach(diagnostic -> {
                    tooltip.add(Component.translatable("tooltip.patientzero.analysis_infection", diagnostic.strain().name())
                            .withStyle(ChatFormatting.RED));
                    tooltip.add(Component.translatable("tooltip.patientzero.analysis_stage",
                            Component.translatable(diagnostic.stageTranslationKey()), diagnostic.progressPercent())
                            .withStyle(ChatFormatting.YELLOW));
                    if (diagnostic.ticksUntilSymptoms() > 0) {
                        tooltip.add(Component.translatable("tooltip.patientzero.analysis_symptoms_in",
                                duration(diagnostic.ticksUntilSymptoms())).withStyle(ChatFormatting.GRAY));
                    }
                });
            }
            if ("minecraft:player".equals(analysisSpecies)) {
                tooltip.add(Component.translatable("tooltip.patientzero.monitor_hint").withStyle(ChatFormatting.AQUA));
            }
        }
    }

    private static void addStrain(List<Component> tooltip, VirusStrain strain) {
        tooltip.add(Component.literal(strain.name()).withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.patientzero.strain_stats",
                strain.lethality(), strain.transmissibility(), strain.stability(), strain.heatResistance())
                .withStyle(ChatFormatting.GRAY));
    }

    private static Component translatedEntity(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        return Component.translatable("entity.minecraft." + path);
    }

    private static String duration(long ticks) {
        long seconds = Math.max(1L, Math.round(ticks / 20.0));
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L);
    }
}
