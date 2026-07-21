package necrodwarf.patientzero.registry;

import necrodwarf.patientzero.PatientZeroMod;
import necrodwarf.patientzero.disease.DiseaseCarrier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, PatientZeroMod.MOD_ID);

    public static final Supplier<AttachmentType<DiseaseCarrier>> DISEASES = REGISTER.register(
            "diseases", () -> AttachmentType.serializable(DiseaseCarrier::new).build()
    );

    private ModAttachments() {
    }

    public static void register(IEventBus bus) {
        REGISTER.register(bus);
    }
}
