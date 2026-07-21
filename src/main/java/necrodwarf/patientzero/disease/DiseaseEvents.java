package necrodwarf.patientzero.disease;

import necrodwarf.patientzero.PatientZeroMod;
import necrodwarf.patientzero.data.StackData;
import necrodwarf.patientzero.genetics.GenomeCatalog;
import necrodwarf.patientzero.registry.ModAttachments;
import necrodwarf.patientzero.virus.VirusStrain;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Set;

@EventBusSubscriber(modid = PatientZeroMod.MOD_ID)
public final class DiseaseEvents {
    private static final Set<Item> RAW_MEAT = Set.of(
            Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT,
            Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH
    );

    private DiseaseEvents() {
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        GenomeCatalog.loadAndCreateTemplate();
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity living) {
            DiseaseManager.tick(living);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !event.getOriginal().hasData(ModAttachments.DISEASES)) return;
        event.getEntity().setData(ModAttachments.DISEASES, event.getOriginal().getData(ModAttachments.DISEASES).copyForRespawn());
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        VirusStrain strain = DiseaseManager.dominantStrain(event.getEntity());
        if (strain == null) return;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (RAW_MEAT.contains(stack.getItem())) {
                StackData.writeContamination(stack, strain);
            }
        }
    }

    @SubscribeEvent
    public static void onFoodFinished(LivingEntityUseItemEvent.Finish event) {
        StackData.readContamination(event.getItem()).ifPresent(strain ->
                DiseaseManager.tryInfect(event.getEntity(), strain, ExposureRoute.FOOD));
    }
}
