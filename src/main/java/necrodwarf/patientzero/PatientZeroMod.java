package necrodwarf.patientzero;

import com.mojang.logging.LogUtils;
import necrodwarf.patientzero.compat.CcTweakedCompat;
import necrodwarf.patientzero.registry.ModArmorMaterials;
import necrodwarf.patientzero.registry.ModAttachments;
import necrodwarf.patientzero.registry.ModBlockEntities;
import necrodwarf.patientzero.registry.ModBlocks;
import necrodwarf.patientzero.registry.ModCapabilities;
import necrodwarf.patientzero.registry.ModCreativeTabs;
import necrodwarf.patientzero.registry.ModItems;
import necrodwarf.patientzero.registry.ModMenus;
import necrodwarf.patientzero.registry.ModSounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

@Mod(PatientZeroMod.MOD_ID)
public final class PatientZeroMod {
    public static final String MOD_ID = "patientzero";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PatientZeroMod(IEventBus modBus, ModContainer container) {
        ModBlocks.register(modBus);
        ModArmorMaterials.register(modBus);
        ModItems.register(modBus);
        ModBlockEntities.register(modBus);
        ModMenus.register(modBus);
        ModAttachments.register(modBus);
        ModSounds.register(modBus);
        ModCreativeTabs.register(modBus);

        modBus.addListener(this::commonSetup);
        modBus.addListener(ModCapabilities::register);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        if (ModList.get().isLoaded("computercraft")) {
            event.enqueueWork(CcTweakedCompat::register);
        }
    }
}
