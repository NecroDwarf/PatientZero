package necrodwarf.patientzero.item;

import necrodwarf.patientzero.genetics.GeneModule;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class LabEncyclopediaItem extends WrittenBookItem {
    private static Runnable clientOpener = () -> {
    };

    public LabEncyclopediaItem(Properties properties) {
        super(properties.stacksTo(1).component(DataComponents.WRITTEN_BOOK_CONTENT, createBook()));
    }

    public static void setClientOpener(Runnable opener) {
        clientOpener = opener;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            clientOpener.run();
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.patientzero.lab_encyclopedia");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.patientzero.encyclopedia")
                .withStyle(ChatFormatting.AQUA));
    }

    public static List<Component> pages() {
        List<Component> pages = new ArrayList<>();
        pages.add(Component.translatable("encyclopedia.patientzero.page.intro"));
        pages.add(Component.translatable("encyclopedia.patientzero.page.stats"));
        for (GeneModule module : GeneModule.values()) {
            pages.add(geneDescriptionPage(module));
            pages.add(geneStatsPage(module));
        }
        pages.add(Component.translatable("encyclopedia.patientzero.page.disease"));
        pages.add(Component.translatable("encyclopedia.patientzero.page.protection"));
        pages.add(Component.translatable("encyclopedia.patientzero.page.devices"));
        pages.add(Component.translatable("encyclopedia.patientzero.page.workflow"));
        return List.copyOf(pages);
    }

    public static List<Component> geneTooltip(GeneModule module) {
        return List.of(
                Component.translatable(module.translationKey()).withStyle(ChatFormatting.AQUA),
                Component.translatable(module.descriptionKey()).withStyle(ChatFormatting.GRAY),
                Component.translatable("encyclopedia.patientzero.gene.cost",
                        module.capacity(), module.organicCost()).withStyle(ChatFormatting.YELLOW),
                Component.translatable("encyclopedia.patientzero.gene.effects.primary",
                        signed(module.lethality()),
                        signed(module.transmissibility()),
                        signed(module.stability())).withStyle(ChatFormatting.WHITE),
                Component.translatable("encyclopedia.patientzero.gene.effects.secondary",
                        signed(module.heatResistance()),
                        signed(module.immuneEvasion()),
                        signedSeconds(module.incubationDelta())).withStyle(ChatFormatting.WHITE)
        );
    }

    private static Component geneDescriptionPage(GeneModule module) {
        return Component.empty()
                .append(Component.translatable(module.translationKey())
                        .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD))
                .append(Component.literal("\n\n"))
                .append(Component.translatable(module.descriptionKey()));
    }

    private static Component geneStatsPage(GeneModule module) {
        MutableComponent page = Component.empty()
                .append(Component.translatable("encyclopedia.patientzero.gene.stats_title",
                        Component.translatable(module.translationKey()))
                        .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD))
                .append(Component.literal("\n\n"));
        List<Component> stats = geneTooltip(module);
        for (int index = 2; index < stats.size(); index++) {
            page.append(stats.get(index));
            if (index + 1 < stats.size()) page.append(Component.literal("\n"));
        }
        return page;
    }

    private static WrittenBookContent createBook() {
        List<Filterable<Component>> pages = pages().stream()
                .map(Filterable::passThrough)
                .toList();
        return new WrittenBookContent(
                Filterable.passThrough("PatientZero Encyclopedia"),
                "PatientZero Laboratory",
                0,
                pages,
                true
        );
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }

    private static String signedSeconds(int ticks) {
        if (ticks == 0) return "0";
        double seconds = ticks / 20.0;
        return (ticks > 0 ? "+" : "") + String.format(Locale.ROOT, "%.1f", seconds) + "s";
    }
}
