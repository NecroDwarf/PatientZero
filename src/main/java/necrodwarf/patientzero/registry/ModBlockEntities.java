package necrodwarf.patientzero.registry;

import necrodwarf.patientzero.PatientZeroMod;
import necrodwarf.patientzero.lab.LabMachineBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTER =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PatientZeroMod.MOD_ID);

    public static final Supplier<BlockEntityType<LabMachineBlockEntity>> LAB_MACHINE = REGISTER.register(
            "lab_machine",
            () -> BlockEntityType.Builder.of(
                    LabMachineBlockEntity::new,
                    ModBlocks.BLOOD_EXTRACTOR.get(),
                    ModBlocks.GENOME_SEQUENCER.get(),
                    ModBlocks.VIRUS_CONSTRUCTOR.get(),
                    ModBlocks.PETRI_INCUBATOR.get(),
                    ModBlocks.MEDICAL_ANALYZER.get()
            ).build(null)
    );

    private ModBlockEntities() {
    }

    public static void register(IEventBus bus) {
        REGISTER.register(bus);
    }
}
