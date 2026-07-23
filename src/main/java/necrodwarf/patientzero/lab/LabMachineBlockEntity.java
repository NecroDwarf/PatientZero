package necrodwarf.patientzero.lab;

import necrodwarf.patientzero.Config;
import necrodwarf.patientzero.data.BloodSample;
import necrodwarf.patientzero.data.StackData;
import necrodwarf.patientzero.disease.DiseaseManager;
import necrodwarf.patientzero.disease.ExposureRoute;
import necrodwarf.patientzero.genetics.GeneModule;
import necrodwarf.patientzero.genetics.GenomeCatalog;
import necrodwarf.patientzero.registry.ModBlockEntities;
import necrodwarf.patientzero.registry.ModItems;
import necrodwarf.patientzero.registry.ModSounds;
import necrodwarf.patientzero.virus.VirusStrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class LabMachineBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_PRIMARY = 0;
    public static final int SLOT_REAGENT = 1;
    public static final int SLOT_CONTAINER = 2;
    public static final int SLOT_EXTRA = 3;
    public static final int SLOT_AUXILIARY = 4;
    public static final int SLOT_OUTPUT_A = 5;
    public static final int SLOT_OUTPUT_B = 6;
    public static final int SLOT_RESULT = 7;
    public static final int SLOT_COUNT = 8;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return LabMachineBlockEntity.this.isItemAllowed(slot, stack);
        }
    };
    private final LinkedHashSet<String> research = new LinkedHashSet<>();
    private final LinkedHashSet<String> selectedTargets = new LinkedHashSet<>();
    private final LinkedHashSet<GeneModule> selectedModules = new LinkedHashSet<>();
    private int targetCursor;
    private int moduleCursor;
    private int progress;
    private int maxProgress;
    private boolean startRequested;
    private MachineStatus status = MachineStatus.IDLE;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> maxProgress;
                case 2 -> status.ordinal();
                case 3 -> kind().ordinal();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> progress = value;
                case 1 -> maxProgress = value;
                case 2 -> status = MachineStatus.byOrdinal(value);
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public LabMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAB_MACHINE.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, LabMachineBlockEntity machine) {
        if (level.isClientSide) return;
        machine.importInsertedResearch();
        machine.sanitizeSelections();

        boolean canProcess = machine.canProcess();
        if (!canProcess) {
            machine.progress = 0;
            machine.maxProgress = machine.processingTime();
            machine.status = machine.determineIdleStatus();
            return;
        }

        machine.maxProgress = machine.processingTime();
        machine.status = MachineStatus.RUNNING;
        machine.progress++;
        if (machine.progress < machine.maxProgress) return;

        machine.progress = 0;
        machine.completeProcess();
        machine.startRequested = false;
        machine.status = MachineStatus.READY;
        machine.setChangedAndSync();
        level.playSound(null, pos, ModSounds.MACHINE_COMPLETE.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    public MachineKind kind() {
        return getBlockState().getBlock() instanceof LabMachineBlock block ? block.kind() : MachineKind.EXTRACTOR;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public ContainerData data() {
        return data;
    }

    public Set<String> research() {
        return Set.copyOf(research);
    }

    public Set<String> selectedTargets() {
        return Set.copyOf(selectedTargets);
    }

    public Set<GeneModule> selectedModules() {
        return Set.copyOf(selectedModules);
    }

    public List<String> researchList() {
        return research.stream().sorted().toList();
    }

    public List<GeneModule> availableModules() {
        return research.stream()
                .flatMap(species -> GenomeCatalog.get(species).genes().stream())
                .distinct()
                .sorted(Comparator.comparing(GeneModule::id))
                .toList();
    }

    public String currentTarget() {
        List<String> list = researchList();
        return list.isEmpty() ? "" : list.get(Math.floorMod(targetCursor, list.size()));
    }

    public GeneModule currentModule() {
        List<GeneModule> list = availableModules();
        return list.isEmpty() ? null : list.get(Math.floorMod(moduleCursor, list.size()));
    }

    public List<String> currentModuleSources() {
        GeneModule module = currentModule();
        if (module == null) return List.of();
        return researchList().stream()
                .filter(species -> GenomeCatalog.get(species).genes().contains(module))
                .toList();
    }

    public int capacityUsed() {
        return selectedModules.stream().mapToInt(GeneModule::capacity).sum();
    }

    public int organicCost() {
        return selectedTargets.isEmpty() || selectedModules.isEmpty() || designMarkers().isEmpty()
                ? 0
                : VirusStrain.calculateOrganicCost(selectedTargets.size(), selectedModules);
    }

    public int previewLethality() {
        return VirusStrain.calculateLethality(selectedModules);
    }

    public int previewTransmissibility() {
        return VirusStrain.calculateTransmissibility(selectedModules);
    }

    public int previewStability() {
        return VirusStrain.calculateStability(selectedModules);
    }

    public int previewHeatResistance() {
        return VirusStrain.calculateHeatResistance(selectedModules);
    }

    public int previewImmuneEvasion() {
        return VirusStrain.calculateImmuneEvasion(selectedModules);
    }

    public int previewIncubationTicks() {
        return VirusStrain.calculateIncubationTicks(selectedModules);
    }

    public boolean setTargetSelected(String species, boolean selected) {
        if (!research.contains(species)) return false;
        if (selected) selectedTargets.add(species); else selectedTargets.remove(species);
        setChangedAndSync();
        return true;
    }

    public boolean setModuleSelected(String moduleId, boolean selected) {
        GeneModule module = GeneModule.byName(moduleId);
        if (!availableModules().contains(module)) return false;
        if (selected) selectedModules.add(module); else selectedModules.remove(module);
        setChangedAndSync();
        return true;
    }

    public boolean requestStart() {
        if (kind() != MachineKind.CONSTRUCTOR || !constructionInputsPresent()) return false;
        startRequested = true;
        setChangedAndSync();
        return true;
    }

    public void importMachineMemory(Collection<String> imported) {
        if (research.addAll(imported)) {
            setChangedAndSync();
        }
    }

    public void handleButton(int buttonId) {
        if (kind() != MachineKind.CONSTRUCTOR) return;
        switch (buttonId) {
            case 0 -> targetCursor--;
            case 1 -> targetCursor++;
            case 2 -> toggleTarget();
            case 3 -> moduleCursor--;
            case 4 -> moduleCursor++;
            case 5 -> toggleModule();
            case 6 -> startRequested = true;
            case 7 -> {
                selectedTargets.clear();
                selectedModules.clear();
                startRequested = false;
            }
            default -> {
                return;
            }
        }
        setChangedAndSync();
    }

    public void dropContents(Level level) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack.copy());
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    public void exposeOnBreak() {
        VirusStrain strain = liveStrainInInventory();
        if (strain != null) exposeNearby(strain);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(kind().translationKey());
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new LabMachineMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.put("research", strings(research));
        tag.put("selected_targets", strings(selectedTargets));
        tag.put("selected_modules", strings(selectedModules.stream().map(GeneModule::id).toList()));
        tag.putInt("target_cursor", targetCursor);
        tag.putInt("module_cursor", moduleCursor);
        tag.putInt("progress", progress);
        tag.putInt("max_progress", maxProgress);
        tag.putBoolean("start_requested", startRequested);
        tag.putInt("status", status.ordinal());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        research.clear();
        research.addAll(readStrings(tag.getList("research", Tag.TAG_STRING)));
        selectedTargets.clear();
        selectedTargets.addAll(readStrings(tag.getList("selected_targets", Tag.TAG_STRING)));
        selectedModules.clear();
        readStrings(tag.getList("selected_modules", Tag.TAG_STRING)).stream().map(GeneModule::byName).forEach(selectedModules::add);
        targetCursor = tag.getInt("target_cursor");
        moduleCursor = tag.getInt("module_cursor");
        progress = tag.getInt("progress");
        maxProgress = tag.getInt("max_progress");
        startRequested = tag.getBoolean("start_requested");
        status = MachineStatus.byOrdinal(tag.getInt("status"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        CompoundTag tag = packet.getTag();
        if (tag != null) loadWithComponents(tag, registries);
    }

    private boolean canProcess() {
        return switch (kind()) {
            case EXTRACTOR -> canExtract();
            case SEQUENCER -> canSequence();
            case CONSTRUCTOR -> startRequested && canConstruct();
            case INCUBATOR -> canIncubate();
            case ANALYZER -> analyzerMode() != AnalyzerMode.NONE && outputEmpty(SLOT_RESULT);
        };
    }

    private int processingTime() {
        return switch (kind()) {
            case EXTRACTOR -> Config.EXTRACTOR_TIME.get();
            case SEQUENCER -> Config.SEQUENCER_TIME.get();
            case CONSTRUCTOR -> Config.CONSTRUCTOR_TIME.get();
            case INCUBATOR -> StackData.readStrain(inventory.getStackInSlot(SLOT_PRIMARY))
                    .map(strain -> Config.INCUBATOR_BASE_TIME.get() + strain.lethality() * 6)
                    .orElse(Config.INCUBATOR_BASE_TIME.get());
            case ANALYZER -> Config.ANALYZER_TIME.get();
        };
    }

    private MachineStatus determineIdleStatus() {
        if (kind() == MachineKind.CONSTRUCTOR && capacityUsed() > Config.GENE_CAPACITY.get()) {
            return MachineStatus.CAPACITY_EXCEEDED;
        }
        if (kind() == MachineKind.CONSTRUCTOR && !selectedTargets.isEmpty() && designMarkers().isEmpty()) {
            return MachineStatus.INCOMPATIBLE_TARGETS;
        }
        if (!outputSlotsAvailable()) return MachineStatus.OUTPUT_BLOCKED;
        if (kind() == MachineKind.CONSTRUCTOR && !startRequested && constructionInputsPresent()) return MachineStatus.READY;
        return allInputsEmpty() ? MachineStatus.IDLE : MachineStatus.MISSING_INPUTS;
    }

    private boolean canExtract() {
        return inventory.getStackInSlot(SLOT_PRIMARY).is(ModItems.BLOOD_SYRINGE.get())
                && StackData.readBloodSample(inventory.getStackInSlot(SLOT_PRIMARY)).isPresent()
                && inventory.getStackInSlot(SLOT_REAGENT).is(ModItems.ANALYSIS_REAGENT.get())
                && outputEmpty(SLOT_OUTPUT_A) && outputEmpty(SLOT_OUTPUT_B) && outputEmpty(SLOT_RESULT);
    }

    private boolean canSequence() {
        boolean hasBlank = inventory.getStackInSlot(SLOT_CONTAINER).is(ModItems.BLANK_DATA_CARTRIDGE.get());
        if (!hasBlank || !outputEmpty(SLOT_RESULT)) return false;
        ItemStack sample = inventory.getStackInSlot(SLOT_PRIMARY);
        return sample.is(ModItems.GENOME_SAMPLE.get())
                && !StackData.readSpecies(sample, "genome_species").isBlank()
                && inventory.getStackInSlot(SLOT_REAGENT).is(ModItems.ANALYSIS_REAGENT.get());
    }

    private boolean canConstruct() {
        if (!constructionInputsPresent() || !outputEmpty(SLOT_RESULT)) return false;
        if (selectedTargets.isEmpty() || selectedModules.isEmpty()) return false;
        if (capacityUsed() > Config.GENE_CAPACITY.get()) return false;
        if (designMarkers().isEmpty()) return false;
        return inventory.getStackInSlot(SLOT_REAGENT).getCount() >= organicCost();
    }

    private boolean constructionInputsPresent() {
        return inventory.getStackInSlot(SLOT_PRIMARY).is(ModItems.VIRAL_BASE.get())
                && inventory.getStackInSlot(SLOT_REAGENT).is(ModItems.ORGANIC_COMPOUND.get())
                && inventory.getStackInSlot(SLOT_CONTAINER).is(ModItems.EMPTY_VIAL.get());
    }

    private boolean canIncubate() {
        VirusStrain strain = StackData.readStrain(inventory.getStackInSlot(SLOT_PRIMARY)).orElse(null);
        return strain != null
                && inventory.getStackInSlot(SLOT_REAGENT).is(ModItems.NUTRIENT_AGAR.get())
                && inventory.getStackInSlot(SLOT_CONTAINER).is(ModItems.EMPTY_VIAL.get())
                && inventory.getStackInSlot(SLOT_CONTAINER).getCount() >= 4
                && incubatorOutputAccepts(strain, 4);
    }

    private AnalyzerMode analyzerMode() {
        ItemStack primary = inventory.getStackInSlot(SLOT_PRIMARY);
        ItemStack reagent = inventory.getStackInSlot(SLOT_REAGENT);
        ItemStack container = inventory.getStackInSlot(SLOT_CONTAINER);
        if (!reagent.is(ModItems.ANALYSIS_REAGENT.get())) return AnalyzerMode.NONE;
        if (primary.is(ModItems.BLOOD_SYRINGE.get()) && container.is(Items.PAPER)) return AnalyzerMode.DIAGNOSIS;
        if (primary.is(ModItems.VIRUS_DOSE.get()) && container.is(ModItems.EMPTY_SYRINGE.get())) return AnalyzerMode.VACCINE;
        if (primary.is(ModItems.CELL_CULTURE.get()) && container.is(Items.HONEY_BOTTLE)) return AnalyzerMode.ANTIVIRAL;
        return AnalyzerMode.NONE;
    }

    private void completeProcess() {
        switch (kind()) {
            case EXTRACTOR -> completeExtraction();
            case SEQUENCER -> completeSequencing();
            case CONSTRUCTOR -> completeConstruction();
            case INCUBATOR -> completeIncubation();
            case ANALYZER -> completeAnalysis();
        }
    }

    private void completeExtraction() {
        BloodSample sample = StackData.readBloodSample(inventory.getStackInSlot(SLOT_PRIMARY)).orElseThrow();
        ItemStack cells = new ItemStack(ModItems.CELL_CULTURE.get());
        ItemStack genome = new ItemStack(ModItems.GENOME_SAMPLE.get());
        StackData.writeSpecies(genome, "genome_species", sample.species());

        consume(SLOT_PRIMARY, 1);
        consume(SLOT_REAGENT, 1);
        inventory.setStackInSlot(SLOT_OUTPUT_A, cells);
        ItemStack viralBase = new ItemStack(ModItems.VIRAL_BASE.get());
        if (!sample.strains().isEmpty()) {
            StackData.writeStrain(viralBase, sample.strains().getFirst());
        }
        inventory.setStackInSlot(SLOT_OUTPUT_B, viralBase);
        inventory.setStackInSlot(SLOT_RESULT, genome);
    }

    private void completeSequencing() {
        ItemStack sample = inventory.getStackInSlot(SLOT_PRIMARY);
        research.add(StackData.readSpecies(sample, "genome_species"));
        consume(SLOT_PRIMARY, 1);
        consume(SLOT_REAGENT, 1);
        consume(SLOT_CONTAINER, 1);
        ItemStack cartridge = new ItemStack(ModItems.RESEARCH_CARTRIDGE.get());
        StackData.writeResearch(cartridge, research);
        inventory.setStackInSlot(SLOT_RESULT, cartridge);
    }

    private void completeConstruction() {
        VirusStrain strain = createStrain();
        if (strain == null) return;
        int cost = strain.organicCost();
        consume(SLOT_PRIMARY, 1);
        consume(SLOT_REAGENT, cost);
        consume(SLOT_CONTAINER, 1);
        ItemStack prototype = new ItemStack(ModItems.VIRUS_PROTOTYPE.get());
        StackData.writeStrain(prototype, strain);
        inventory.setStackInSlot(SLOT_RESULT, prototype);
        exposeNearby(strain);
    }

    private void completeIncubation() {
        VirusStrain strain = StackData.readStrain(inventory.getStackInSlot(SLOT_PRIMARY)).orElseThrow();
        consume(SLOT_PRIMARY, 1);
        consume(SLOT_REAGENT, 1);
        consume(SLOT_CONTAINER, 4);
        ItemStack result = inventory.getStackInSlot(SLOT_RESULT);
        if (result.isEmpty()) {
            ItemStack doses = new ItemStack(ModItems.VIRUS_DOSE.get(), 4);
            StackData.writeStrain(doses, strain);
            inventory.setStackInSlot(SLOT_RESULT, doses);
        } else {
            ItemStack combined = result.copy();
            combined.grow(4);
            inventory.setStackInSlot(SLOT_RESULT, combined);
        }
        exposeNearby(strain);
    }

    private void completeAnalysis() {
        AnalyzerMode mode = analyzerMode();
        ItemStack primary = inventory.getStackInSlot(SLOT_PRIMARY);
        ItemStack result;
        switch (mode) {
            case DIAGNOSIS -> {
                BloodSample sample = StackData.readBloodSample(primary).orElseThrow();
                result = new ItemStack(ModItems.BLOOD_ANALYSIS.get());
                StackData.writeAnalysis(result, sample);
            }
            case VACCINE -> {
                VirusStrain strain = StackData.readStrain(primary).orElseThrow();
                result = new ItemStack(ModItems.VACCINE_SYRINGE.get());
                StackData.writeStrain(result, strain);
            }
            case ANTIVIRAL -> result = new ItemStack(ModItems.ANTIVIRAL.get(), 2);
            default -> {
                return;
            }
        }
        consume(SLOT_PRIMARY, 1);
        consume(SLOT_REAGENT, 1);
        consume(SLOT_CONTAINER, 1);
        inventory.setStackInSlot(SLOT_RESULT, result);
    }

    private void importInsertedResearch() {
        if (kind() != MachineKind.CONSTRUCTOR) return;
        ItemStack cartridge = inventory.getStackInSlot(SLOT_EXTRA);
        if (cartridge.is(ModItems.RESEARCH_CARTRIDGE.get()) && research.addAll(StackData.readResearch(cartridge))) {
            setChangedAndSync();
        }
    }

    private void sanitizeSelections() {
        selectedTargets.retainAll(research);
        selectedModules.retainAll(availableModules());
    }

    private void toggleTarget() {
        String target = currentTarget();
        if (target.isBlank()) return;
        if (!selectedTargets.remove(target)) selectedTargets.add(target);
    }

    private void toggleModule() {
        GeneModule module = currentModule();
        if (module == null) return;
        if (!selectedModules.remove(module)) selectedModules.add(module);
    }

    private @Nullable VirusStrain createStrain() {
        if (selectedTargets.isEmpty() || selectedModules.isEmpty()) return null;
        Set<String> markers = designMarkers();
        if (markers.isEmpty()) return null;
        return VirusStrain.create(selectedTargets, markers, selectedModules);
    }

    private Set<String> designMarkers() {
        Set<String> markers = null;
        for (String species : selectedTargets) {
            if (!research.contains(species)) return Set.of();
            if (markers == null) {
                markers = new LinkedHashSet<>(GenomeCatalog.get(species).markers());
            } else {
                markers.retainAll(GenomeCatalog.get(species).markers());
            }
        }
        if (markers != null) markers.remove("cellular");
        return markers == null ? Set.of() : markers;
    }

    private @Nullable VirusStrain liveStrainInInventory() {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            VirusStrain strain = StackData.readStrain(inventory.getStackInSlot(slot)).orElse(null);
            if (strain != null) return strain;
        }
        return null;
    }

    private void exposeNearby(VirusStrain strain) {
        if (level == null || level.isClientSide) return;
        for (LivingEntity living : level.getEntitiesOfClass(
                LivingEntity.class,
                new net.minecraft.world.phys.AABB(worldPosition).inflate(3.0),
                LivingEntity::isAlive
        )) {
            DiseaseManager.tryInfect(living, strain, ExposureRoute.LABORATORY);
        }
    }

    private boolean outputSlotsAvailable() {
        return switch (kind()) {
            case EXTRACTOR -> outputEmpty(SLOT_OUTPUT_A) && outputEmpty(SLOT_OUTPUT_B) && outputEmpty(SLOT_RESULT);
            case INCUBATOR -> StackData.readStrain(inventory.getStackInSlot(SLOT_PRIMARY))
                    .map(strain -> incubatorOutputAccepts(strain, 4))
                    .orElseGet(() -> outputEmpty(SLOT_RESULT));
            default -> outputEmpty(SLOT_RESULT);
        };
    }

    private boolean incubatorOutputAccepts(VirusStrain strain, int amount) {
        ItemStack output = inventory.getStackInSlot(SLOT_RESULT);
        if (output.isEmpty()) return true;
        if (!output.is(ModItems.VIRUS_DOSE.get()) || output.getCount() + amount > output.getMaxStackSize()) return false;
        return StackData.readStrain(output).map(existing -> existing.id().equals(strain.id())).orElse(false);
    }

    private boolean outputEmpty(int slot) {
        return inventory.getStackInSlot(slot).isEmpty();
    }

    private boolean isItemAllowed(int slot, ItemStack stack) {
        if (slot >= SLOT_OUTPUT_A || slot == SLOT_AUXILIARY) return false;
        if (slot == SLOT_EXTRA) {
            return kind() == MachineKind.CONSTRUCTOR && stack.is(ModItems.RESEARCH_CARTRIDGE.get());
        }

        return switch (kind()) {
            case EXTRACTOR -> switch (slot) {
                case SLOT_PRIMARY -> stack.is(ModItems.BLOOD_SYRINGE.get());
                case SLOT_REAGENT -> stack.is(ModItems.ANALYSIS_REAGENT.get());
                default -> false;
            };
            case SEQUENCER -> switch (slot) {
                case SLOT_PRIMARY -> stack.is(ModItems.GENOME_SAMPLE.get());
                case SLOT_REAGENT -> stack.is(ModItems.ANALYSIS_REAGENT.get());
                case SLOT_CONTAINER -> stack.is(ModItems.BLANK_DATA_CARTRIDGE.get());
                default -> false;
            };
            case CONSTRUCTOR -> switch (slot) {
                case SLOT_PRIMARY -> stack.is(ModItems.VIRAL_BASE.get());
                case SLOT_REAGENT -> stack.is(ModItems.ORGANIC_COMPOUND.get());
                case SLOT_CONTAINER -> stack.is(ModItems.EMPTY_VIAL.get());
                default -> false;
            };
            case INCUBATOR -> switch (slot) {
                case SLOT_PRIMARY -> StackData.readStrain(stack).isPresent();
                case SLOT_REAGENT -> stack.is(ModItems.NUTRIENT_AGAR.get());
                case SLOT_CONTAINER -> stack.is(ModItems.EMPTY_VIAL.get());
                default -> false;
            };
            case ANALYZER -> switch (slot) {
                case SLOT_PRIMARY -> stack.is(ModItems.BLOOD_SYRINGE.get())
                        || stack.is(ModItems.VIRUS_DOSE.get())
                        || stack.is(ModItems.CELL_CULTURE.get());
                case SLOT_REAGENT -> stack.is(ModItems.ANALYSIS_REAGENT.get());
                case SLOT_CONTAINER -> stack.is(Items.PAPER)
                        || stack.is(ModItems.EMPTY_SYRINGE.get())
                        || stack.is(Items.HONEY_BOTTLE);
                default -> false;
            };
        };
    }

    private boolean allInputsEmpty() {
        for (int slot = SLOT_PRIMARY; slot <= SLOT_AUXILIARY; slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) return false;
        }
        return true;
    }

    private void consume(int slot, int amount) {
        inventory.extractItem(slot, amount, false);
    }

    private void setChangedAndSync() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static ListTag strings(Collection<String> values) {
        ListTag tag = new ListTag();
        values.forEach(value -> tag.add(StringTag.valueOf(value)));
        return tag;
    }

    private static List<String> readStrings(ListTag tag) {
        return tag.stream().map(value -> value.getAsString()).toList();
    }

    private enum AnalyzerMode {
        NONE,
        DIAGNOSIS,
        VACCINE,
        ANTIVIRAL
    }
}
