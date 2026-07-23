package necrodwarf.patientzero.item;

import necrodwarf.patientzero.data.StackData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public final class CellCultureItem extends Item {
    public CellCultureItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        StackData.clearLegacyCellSpecies(stack);
        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.patientzero.cell_culture.usage")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.patientzero.cell_culture.recipe")
                .withStyle(ChatFormatting.GRAY));
    }
}
