package necrodwarf.patientzero.registry;

import necrodwarf.patientzero.PatientZeroMod;
import necrodwarf.patientzero.item.AntiviralItem;
import necrodwarf.patientzero.item.BloodSyringeItem;
import necrodwarf.patientzero.item.DataTooltipItem;
import necrodwarf.patientzero.item.EmptySyringeItem;
import necrodwarf.patientzero.item.VaccineSyringeItem;
import necrodwarf.patientzero.item.VirusDoseItem;
import necrodwarf.patientzero.lab.LabMachineBlock;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(PatientZeroMod.MOD_ID);

    public static final DeferredItem<EmptySyringeItem> EMPTY_SYRINGE = REGISTER.register("empty_syringe",
            () -> new EmptySyringeItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<BloodSyringeItem> BLOOD_SYRINGE = REGISTER.register("blood_syringe",
            () -> new BloodSyringeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> EMPTY_VIAL = simple("empty_vial", 32);
    public static final DeferredItem<DataTooltipItem> CELL_CULTURE = dataItem("cell_culture", 16);
    public static final DeferredItem<Item> VIRAL_BASE = simple("viral_base", 16);
    public static final DeferredItem<DataTooltipItem> GENOME_SAMPLE = dataItem("genome_sample", 1);
    public static final DeferredItem<Item> ANALYSIS_REAGENT = simple("analysis_reagent", 32);
    public static final DeferredItem<Item> ORGANIC_COMPOUND = simple("organic_compound", 64);
    public static final DeferredItem<Item> NUTRIENT_AGAR = simple("nutrient_agar", 32);
    public static final DeferredItem<Item> BLANK_DATA_CARTRIDGE = simple("blank_data_cartridge", 16);
    public static final DeferredItem<DataTooltipItem> RESEARCH_CARTRIDGE = dataItem("research_cartridge", 1);
    public static final DeferredItem<DataTooltipItem> VIRUS_PROTOTYPE = dataItem("virus_prototype", 1);
    public static final DeferredItem<VirusDoseItem> VIRUS_DOSE = REGISTER.register("virus_dose",
            () -> new VirusDoseItem(new Item.Properties().stacksTo(64)));
    public static final DeferredItem<DataTooltipItem> BLOOD_ANALYSIS = dataItem("blood_analysis", 1);
    public static final DeferredItem<VaccineSyringeItem> VACCINE_SYRINGE = REGISTER.register("vaccine_syringe",
            () -> new VaccineSyringeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<AntiviralItem> ANTIVIRAL = REGISTER.register("antiviral",
            () -> new AntiviralItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<ArmorItem> LAB_MASK = REGISTER.register("lab_mask",
            () -> new ArmorItem(ModArmorMaterials.RESPIRATOR, ArmorItem.Type.HELMET, new Item.Properties().durability(110)));
    public static final DeferredItem<ArmorItem> HAZMAT_HOOD = REGISTER.register("hazmat_hood",
            () -> new ArmorItem(ModArmorMaterials.HAZMAT, ArmorItem.Type.HELMET, new Item.Properties().durability(220)));
    public static final DeferredItem<ArmorItem> HAZMAT_JACKET = REGISTER.register("hazmat_jacket",
            () -> new ArmorItem(ModArmorMaterials.HAZMAT, ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(320)));
    public static final DeferredItem<ArmorItem> HAZMAT_LEGGINGS = REGISTER.register("hazmat_leggings",
            () -> new ArmorItem(ModArmorMaterials.HAZMAT, ArmorItem.Type.LEGGINGS, new Item.Properties().durability(300)));
    public static final DeferredItem<ArmorItem> HAZMAT_BOOTS = REGISTER.register("hazmat_boots",
            () -> new ArmorItem(ModArmorMaterials.HAZMAT, ArmorItem.Type.BOOTS, new Item.Properties().durability(240)));

    public static final DeferredItem<BlockItem> BLOOD_EXTRACTOR = blockItem("blood_extractor", ModBlocks.BLOOD_EXTRACTOR);
    public static final DeferredItem<BlockItem> GENOME_SEQUENCER = blockItem("genome_sequencer", ModBlocks.GENOME_SEQUENCER);
    public static final DeferredItem<BlockItem> VIRUS_CONSTRUCTOR = blockItem("virus_constructor", ModBlocks.VIRUS_CONSTRUCTOR);
    public static final DeferredItem<BlockItem> PETRI_INCUBATOR = blockItem("petri_incubator", ModBlocks.PETRI_INCUBATOR);
    public static final DeferredItem<BlockItem> MEDICAL_ANALYZER = blockItem("medical_analyzer", ModBlocks.MEDICAL_ANALYZER);

    private ModItems() {
    }

    public static void register(IEventBus bus) {
        REGISTER.register(bus);
    }

    private static DeferredItem<Item> simple(String name, int stackSize) {
        return REGISTER.register(name, () -> new Item(new Item.Properties().stacksTo(stackSize)));
    }

    private static DeferredItem<DataTooltipItem> dataItem(String name, int stackSize) {
        return REGISTER.register(name, () -> new DataTooltipItem(new Item.Properties().stacksTo(stackSize)));
    }

    private static DeferredItem<BlockItem> blockItem(String name, DeferredBlock<? extends LabMachineBlock> block) {
        return REGISTER.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }
}
