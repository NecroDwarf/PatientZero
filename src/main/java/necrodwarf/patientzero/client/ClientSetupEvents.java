package necrodwarf.patientzero.client;

import necrodwarf.patientzero.PatientZeroMod;
import necrodwarf.patientzero.item.LabEncyclopediaItem;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@SuppressWarnings("removal")
@EventBusSubscriber(modid = PatientZeroMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientSetupEvents {
    private ClientSetupEvents() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        LabEncyclopediaItem.setClientOpener(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.setScreen(new EncyclopediaScreen(minecraft.screen, null));
        });
    }
}
