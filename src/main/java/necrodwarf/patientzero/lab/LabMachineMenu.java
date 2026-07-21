package necrodwarf.patientzero.lab;

import necrodwarf.patientzero.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class LabMachineMenu extends AbstractContainerMenu {
    private static final int MACHINE_SLOTS = LabMachineBlockEntity.SLOT_COUNT;
    private static final int HIDDEN_SLOT = -10_000;
    private final LabMachineBlockEntity machine;
    private final ContainerData data;

    public LabMachineMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, playerInventory, resolveMachine(playerInventory, buffer.readBlockPos()));
    }

    public LabMachineMenu(int containerId, Inventory playerInventory, LabMachineBlockEntity machine) {
        super(ModMenus.LAB_MACHINE.get(), containerId);
        this.machine = machine;
        this.data = machine == null ? new SimpleContainerData(4) : machine.data();
        ItemStackHandler handler = machine == null ? new ItemStackHandler(MACHINE_SLOTS) : machine.inventory();
        MachineKind kind = machine == null ? MachineKind.EXTRACTOR : machine.kind();
        int playerInventoryX = kind == MachineKind.CONSTRUCTOR ? 123 : 43;

        for (int slot = 0; slot < MACHINE_SLOTS; slot++) {
            int x = machineSlotX(kind, slot);
            int y = x == HIDDEN_SLOT ? HIDDEN_SLOT : 114;
            if (slot >= LabMachineBlockEntity.SLOT_OUTPUT_A) {
                addSlot(new SlotItemHandler(handler, slot, x, y) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            } else {
                addSlot(new SlotItemHandler(handler, slot, x, y));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, playerInventoryX + column * 18, 165 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, playerInventoryX + column * 18, 223));
        }
        addDataSlots(data);
    }

    public LabMachineBlockEntity machine() {
        return machine;
    }

    public MachineKind kind() {
        return MachineKind.values()[Math.max(0, Math.min(MachineKind.values().length - 1, data.get(3)))];
    }

    public MachineStatus status() {
        return MachineStatus.byOrdinal(data.get(2));
    }

    public float progress() {
        return data.get(1) <= 0 ? 0.0F : Math.min(1.0F, data.get(0) / (float) data.get(1));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (machine == null) return false;
        machine.handleButton(id);
        return id >= 0 && id <= 7;
    }

    @Override
    public boolean stillValid(Player player) {
        if (machine == null || machine.isRemoved()) return false;
        BlockPos pos = machine.getBlockPos();
        return player.level() == machine.getLevel() && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return result;

        ItemStack stack = slot.getItem();
        result = stack.copy();
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, LabMachineBlockEntity.SLOT_OUTPUT_A, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return result;
    }

    private static LabMachineBlockEntity resolveMachine(Inventory inventory, BlockPos pos) {
        return inventory.player.level().getBlockEntity(pos) instanceof LabMachineBlockEntity machine ? machine : null;
    }

    private static int machineSlotX(MachineKind kind, int slot) {
        return switch (slot) {
            case LabMachineBlockEntity.SLOT_PRIMARY -> 20;
            case LabMachineBlockEntity.SLOT_REAGENT -> 50;
            case LabMachineBlockEntity.SLOT_CONTAINER -> usesContainer(kind) ? 80 : HIDDEN_SLOT;
            case LabMachineBlockEntity.SLOT_EXTRA -> kind == MachineKind.CONSTRUCTOR ? 110 : HIDDEN_SLOT;
            case LabMachineBlockEntity.SLOT_AUXILIARY -> HIDDEN_SLOT;
            case LabMachineBlockEntity.SLOT_OUTPUT_A -> kind == MachineKind.EXTRACTOR ? 164 : HIDDEN_SLOT;
            case LabMachineBlockEntity.SLOT_OUTPUT_B -> kind == MachineKind.EXTRACTOR ? 188 : HIDDEN_SLOT;
            case LabMachineBlockEntity.SLOT_RESULT -> 218;
            default -> HIDDEN_SLOT;
        };
    }

    private static boolean usesContainer(MachineKind kind) {
        return kind != MachineKind.EXTRACTOR;
    }
}
