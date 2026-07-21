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
        }

        var research = StackData.readResearch(stack);
        if (!research.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.patientzero.research_count", research.size()).withStyle(ChatFormatting.AQUA));
        }

        StackData.readStrain(stack).ifPresent(strain -> addStrain(tooltip, strain));

        String analysisSpecies = StackData.readAnalysisSpecies(stack);
        if (!analysisSpecies.isBlank()) {
            tooltip.add(Component.translatable("tooltip.patientzero.analysis_subject", translatedEntity(analysisSpecies)).withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.translatable("tooltip.patientzero.blood_type",
                    Component.translatable(StackData.readAnalysisBloodType(stack).translationKey())).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.patientzero.immunity", StackData.readAnalysisImmunity(stack))
                    .withStyle(ChatFormatting.AQUA));
            List<VirusStrain> strains = StackData.readAnalysis(stack);
            if (strains.isEmpty()) {
                tooltip.add(Component.translatable("tooltip.patientzero.analysis_clear").withStyle(ChatFormatting.GREEN));
            } else {
                strains.forEach(strain -> tooltip.add(Component.translatable("tooltip.patientzero.analysis_infection", strain.name())
                        .withStyle(ChatFormatting.RED)));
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
}
