package necrodwarf.patientzero.client;

import necrodwarf.patientzero.PatientZeroMod;
import necrodwarf.patientzero.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.world.item.WrittenBookItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@SuppressWarnings("removal")
@EventBusSubscriber(modid = PatientZeroMod.MOD_ID, value = Dist.CLIENT)
public final class ClientScreenEvents {
    private ClientScreenEvents() {
    }

    @SubscribeEvent
    public static void replaceVanillaBook(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof BookViewScreen)) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;

        boolean encyclopediaInMainHand = minecraft.player.getMainHandItem().is(ModItems.LAB_ENCYCLOPEDIA.get());
        boolean encyclopediaInOffhand = minecraft.player.getOffhandItem().is(ModItems.LAB_ENCYCLOPEDIA.get())
                && !(minecraft.player.getMainHandItem().getItem() instanceof WrittenBookItem);
        if (encyclopediaInMainHand || encyclopediaInOffhand) {
            event.setNewScreen(new EncyclopediaScreen(event.getCurrentScreen(), null));
        }
    }
}
