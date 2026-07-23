package necrodwarf.patientzero.item;

import necrodwarf.patientzero.data.InfectionSnapshot;
import necrodwarf.patientzero.data.StackData;
import necrodwarf.patientzero.disease.DiseaseManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

public final class BloodAnalysisItem extends DataTooltipItem {
    public BloodAnalysisItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        String subjectId = StackData.readAnalysisSubjectId(stack);
        boolean legacySelfReport = subjectId.isBlank()
                && "minecraft:player".equals(StackData.readAnalysisSpecies(stack));
        if (!legacySelfReport && !player.getUUID().toString().equals(subjectId)) {
            player.displayClientMessage(Component.translatable("message.patientzero.monitor.not_owner")
                    .withStyle(ChatFormatting.YELLOW), true);
            return InteractionResultHolder.fail(stack);
        }

        List<InfectionSnapshot> diagnostics = DiseaseManager.diagnostics(player);
        StackData.refreshAnalysisDiagnostics(stack, diagnostics);
        player.displayClientMessage(Component.translatable("message.patientzero.monitor.header")
                .withStyle(ChatFormatting.AQUA), false);

        if (diagnostics.isEmpty()) {
            Component clear = Component.translatable("message.patientzero.monitor.clear").withStyle(ChatFormatting.GREEN);
            player.displayClientMessage(clear, false);
            player.displayClientMessage(clear, true);
        } else {
            for (InfectionSnapshot diagnostic : diagnostics) {
                Component stage = Component.translatable(diagnostic.stageTranslationKey());
                player.displayClientMessage(Component.translatable("message.patientzero.monitor.line",
                        diagnostic.strain().name(), stage, diagnostic.progressPercent()).withStyle(ChatFormatting.RED), false);
                if (diagnostic.ticksUntilSymptoms() > 0) {
                    player.displayClientMessage(Component.translatable("message.patientzero.monitor.symptoms_in",
                            duration(diagnostic.ticksUntilSymptoms())).withStyle(ChatFormatting.GRAY), false);
                }
            }
            InfectionSnapshot first = diagnostics.getFirst();
            player.displayClientMessage(Component.translatable("message.patientzero.monitor.actionbar",
                    first.strain().name(), Component.translatable(first.stageTranslationKey()), first.progressPercent()), true);
        }

        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.consume(stack);
    }

    private static String duration(long ticks) {
        long seconds = Math.max(1L, Math.round(ticks / 20.0));
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L);
    }
}
