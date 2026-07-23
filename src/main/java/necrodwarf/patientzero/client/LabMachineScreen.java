package necrodwarf.patientzero.client;

import necrodwarf.patientzero.Config;
import necrodwarf.patientzero.genetics.GeneModule;
import necrodwarf.patientzero.item.LabEncyclopediaItem;
import necrodwarf.patientzero.lab.LabMachineBlockEntity;
import necrodwarf.patientzero.lab.LabMachineMenu;
import necrodwarf.patientzero.lab.MachineKind;
import necrodwarf.patientzero.lab.MachineStatus;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class LabMachineScreen extends AbstractContainerScreen<LabMachineMenu> {
    private Button targetToggle;
    private Button moduleToggle;

    public LabMachineScreen(LabMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = menu.kind() == MachineKind.CONSTRUCTOR ? 432 : 248;
        imageHeight = 244;
        inventoryLabelX = menu.kind() == MachineKind.CONSTRUCTOR ? 135 : 43;
        inventoryLabelY = 153;
    }

    @Override
    protected void init() {
        super.init();
        targetToggle = null;
        moduleToggle = null;
        if (menu.kind() != MachineKind.CONSTRUCTOR) return;

        addRenderableWidget(button("<", 134, 31, 20, () -> send(0)));
        targetToggle = addRenderableWidget(button(Component.translatable("gui.patientzero.add"), 157, 31, 61, () -> send(2)));
        addRenderableWidget(button(">", 221, 31, 20, () -> send(1)));

        addRenderableWidget(button("<", 134, 53, 20, () -> send(3)));
        moduleToggle = addRenderableWidget(button(Component.translatable("gui.patientzero.add"), 157, 53, 61, () -> send(5)));
        addRenderableWidget(button(">", 221, 53, 20, () -> send(4)));

        addRenderableWidget(button(Component.translatable("gui.patientzero.start"), 8, 87, 112, () -> send(6)));
        addRenderableWidget(button(Component.translatable("gui.patientzero.clear"), 128, 87, 112, () -> send(7)));
        addRenderableWidget(button(Component.translatable("gui.patientzero.open_encyclopedia"), 256, 132, 164,
                this::openEncyclopedia));
        refreshSelectionButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshSelectionButtons();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderSlotHelpLine(graphics, mouseX, mouseY);
        renderTooltip(graphics, mouseX, mouseY);
        renderEmptySlotHint(graphics, mouseX, mouseY);
        renderVirusPreviewTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int left = leftPos;
        int top = topPos;
        graphics.fill(left, top, left + imageWidth, top + imageHeight, 0xFF12181C);
        int editorRight = menu.kind() == MachineKind.CONSTRUCTOR ? 244 : imageWidth - 4;
        graphics.fill(left + 4, top + 4, left + editorRight, top + 106, 0xFF1D292D);
        graphics.fill(left + 4, top + 108, left + editorRight, top + 155, 0xFF26363A);
        if (menu.kind() == MachineKind.CONSTRUCTOR) {
            graphics.fill(left + 248, top + 4, left + 428, top + 155, 0xFF172226);
            graphics.fill(left + 247, top + 4, left + 248, top + 155, 0xFF37525A);
        }
        graphics.fill(left + 4, top + 157, left + imageWidth - 4, top + imageHeight - 4, 0xFF20272A);

        graphics.fill(left + 140, top + 121, left + 207, top + 124, 0xFF31545B);
        graphics.fill(left + 204, top + 117, left + 207, top + 128, 0xFF31545B);
        graphics.fill(left + 207, top + 119, left + 210, top + 126, 0xFF31545B);

        for (int index = 0; index < LabMachineBlockEntity.SLOT_COUNT; index++) {
            Slot slot = menu.getSlot(index);
            if (!isVisible(slot)) continue;
            int x = left + slot.x - 1;
            int y = top + slot.y - 1;
            int border = slotBorder(index, slot);
            graphics.fill(x, y, x + 18, y + 18, border);
            graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF39484D);
        }

        int progressWidth = Math.round(232 * menu.progress());
        graphics.fill(left + 8, top + 137, left + 240, top + 141, 0xFF071011);
        graphics.fill(left + 8, top + 137, left + 8 + progressWidth, top + 141, 0xFF45D4A4);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, fit(title, 232), titleLabelX, 7, 0xDCEEEF, false);
        graphics.drawString(font, fit(Component.translatable(menu.status().translationKey()), 232), 8, 19,
                statusColor(menu.status()), false);

        if (menu.kind() == MachineKind.CONSTRUCTOR && menu.machine() != null) {
            renderConstructorDesign(graphics);
            renderVirusPreview(graphics);
        } else {
            renderInstructions(graphics);
        }

        graphics.drawString(font, Component.translatable(menu.kind() == MachineKind.CONSTRUCTOR
                ? "gui.patientzero.constructor.components" : "gui.patientzero.inputs"), 18, 104, 0x93C7D1, false);
        Component outputs = Component.translatable("gui.patientzero.outputs");
        graphics.drawString(font, outputs, 240 - font.width(outputs), 104, 0x93C7D1, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xA8B5B8, false);
    }

    private void renderConstructorDesign(GuiGraphics graphics) {
        LabMachineBlockEntity machine = menu.machine();
        String target = machine.currentTarget();
        Component targetName = target.isBlank()
                ? Component.translatable("gui.patientzero.no_research")
                : Component.translatable("entity.minecraft." + target.substring(target.indexOf(':') + 1));
        GeneModule module = machine.currentModule();
        Component moduleName = module == null
                ? Component.translatable("gui.patientzero.no_genes")
                : Component.translatable(module.translationKey());

        boolean targetSelected = !target.isBlank() && machine.selectedTargets().contains(target);
        boolean moduleSelected = module != null && machine.selectedModules().contains(module);
        Component targetLine = Component.translatable("gui.patientzero.target", targetName)
                .append(targetSelected ? Component.literal(" [X]") : Component.empty());
        Component moduleLine = Component.translatable("gui.patientzero.gene", moduleName)
                .append(moduleSelected ? Component.literal(" [X]") : Component.empty());

        graphics.drawString(font, fit(targetLine, 122), 8, 36, targetSelected ? 0x69E0B6 : 0xBFD9DE, false);
        graphics.drawString(font, fit(moduleLine, 122), 8, 58, moduleSelected ? 0x69E0B6 : 0xBFD9DE, false);
        graphics.drawString(font, fit(Component.translatable("gui.patientzero.design_summary",
                machine.selectedTargets().size(), machine.capacityUsed(), machine.organicCost()), 232),
                8, 76, 0xA8B5B8, false);
    }

    private void renderVirusPreview(GuiGraphics graphics) {
        LabMachineBlockEntity machine = menu.machine();
        int x = 256;
        int width = 164;
        GeneModule module = machine.currentModule();
        Component moduleName = module == null
                ? Component.translatable("gui.patientzero.no_genes")
                : Component.translatable(module.translationKey());
        graphics.drawString(font, fit(Component.translatable("gui.patientzero.gene_panel.title"), width), x, 8,
                0x8EDBC6, false);
        graphics.drawString(font, fit(moduleName, width), x, 20, 0x69E0B6, false);
        drawWrapped(graphics, Component.translatable("gui.patientzero.gene_panel.source",
                formattedSources(machine.currentModuleSources())), x, 32, width, 0x93C7D1, 49);
        graphics.fill(x, 53, x + width, 54, 0xFF37525A);

        drawPreviewStat(graphics, Component.translatable("gui.patientzero.preview.lethality",
                machine.previewLethality()), machine.previewLethality(), x, 57, width, 0xFFE98575);
        drawPreviewStat(graphics, Component.translatable("gui.patientzero.preview.transmissibility",
                machine.previewTransmissibility()), machine.previewTransmissibility(), x, 69, width, 0xFFE7C36A);
        drawPreviewStat(graphics, Component.translatable("gui.patientzero.preview.stability",
                machine.previewStability()), machine.previewStability(), x, 81, width, 0xFF80C9D8);
        drawPreviewStat(graphics, Component.translatable("gui.patientzero.preview.heat",
                machine.previewHeatResistance()), machine.previewHeatResistance(), x, 93, width, 0xFFE59A58);
        drawPreviewStat(graphics, Component.translatable("gui.patientzero.preview.immunity",
                machine.previewImmuneEvasion()), machine.previewImmuneEvasion(), x, 105, width, 0xFFB9A4DF);

        int incubation = machine.previewIncubationTicks();
        double maximumDelay = 1.0 + Config.MAX_INNATE_IMMUNITY.get() / 200.0;
        int delayedIncubation = (int) Math.ceil(incubation * maximumDelay);
        graphics.drawString(font, fit(Component.translatable("gui.patientzero.preview.incubation",
                duration(incubation), duration(delayedIncubation)), width), x, 120, 0xD5DFE1, false);
    }

    private void drawPreviewStat(GuiGraphics graphics, Component label, int value, int x, int y, int width, int color) {
        graphics.fill(x, y + 9, x + width, y + 11, 0xFF26363A);
        graphics.fill(x, y + 9, x + Math.round(width * value / 100.0F), y + 11, color);
        graphics.drawString(font, fit(label, width), x, y, color, false);
    }

    private List<String> previewSymptoms(LabMachineBlockEntity machine) {
        List<String> symptoms = new ArrayList<>();
        symptoms.add(Component.translatable("gui.patientzero.symptom.weakness").getString());
        symptoms.add(Component.translatable("gui.patientzero.symptom.slowness").getString());
        if (machine.selectedModules().contains(GeneModule.ENTERIC_TROPISM)) {
            symptoms.add(Component.translatable("gui.patientzero.symptom.hunger").getString());
        }
        if (machine.selectedModules().contains(GeneModule.NEUROTROPISM)) {
            symptoms.add(Component.translatable("gui.patientzero.symptom.nausea").getString());
        }
        if (machine.selectedModules().contains(GeneModule.RESPIRATORY_TROPISM)
                || machine.selectedModules().contains(GeneModule.AIRBORNE_CAPSID)) {
            symptoms.add(Component.translatable("gui.patientzero.symptom.cough").getString());
        }
        if (machine.previewLethality() > 42) {
            symptoms.add(Component.translatable("gui.patientzero.symptom.damage").getString());
        }
        return symptoms;
    }

    private void renderVirusPreviewTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (menu.kind() != MachineKind.CONSTRUCTOR || menu.machine() == null) return;
        int panelLeft = leftPos + 248;
        int panelTop = topPos + 4;
        int panelRight = leftPos + 428;
        int panelBottom = topPos + 155;
        if (mouseX < panelLeft || mouseX >= panelRight || mouseY < panelTop || mouseY >= panelBottom) return;

        LabMachineBlockEntity machine = menu.machine();
        GeneModule currentModule = machine.currentModule();
        if (mouseY < panelTop + 52 && currentModule != null) {
            List<FormattedCharSequence> geneLines = new ArrayList<>();
            LabEncyclopediaItem.geneTooltip(currentModule)
                    .forEach(component -> geneLines.addAll(font.split(component, 230)));
            graphics.renderTooltip(font, geneLines, mouseX, mouseY);
            return;
        }
        int incubation = machine.previewIncubationTicks();
        double maximumDelay = 1.0 + Config.MAX_INNATE_IMMUNITY.get() / 200.0;
        int delayedIncubation = (int) Math.ceil(incubation * maximumDelay);

        List<Component> components = new ArrayList<>();
        components.add(Component.translatable("gui.patientzero.preview.title").withStyle(ChatFormatting.AQUA));
        components.add(Component.translatable("gui.patientzero.gene_panel.source",
                formattedSources(machine.currentModuleSources())).withStyle(ChatFormatting.DARK_AQUA));
        components.add(Component.translatable("gui.patientzero.preview.lethality", machine.previewLethality())
                .withStyle(ChatFormatting.RED));
        components.add(Component.translatable("gui.patientzero.preview.transmissibility", machine.previewTransmissibility())
                .withStyle(ChatFormatting.GOLD));
        components.add(Component.translatable("gui.patientzero.preview.stability", machine.previewStability())
                .withStyle(ChatFormatting.BLUE));
        components.add(Component.translatable("gui.patientzero.preview.heat", machine.previewHeatResistance())
                .withStyle(ChatFormatting.GOLD));
        components.add(Component.translatable("gui.patientzero.preview.immunity", machine.previewImmuneEvasion())
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        components.add(Component.translatable("gui.patientzero.preview.incubation",
                duration(incubation), duration(delayedIncubation)).withStyle(ChatFormatting.WHITE));
        components.add(Component.translatable("gui.patientzero.preview.contagious",
                duration(incubation / 2), duration(delayedIncubation / 2)).withStyle(ChatFormatting.WHITE));
        components.add(Component.translatable("gui.patientzero.preview.spread").withStyle(ChatFormatting.AQUA));
        components.add(Component.translatable("gui.patientzero.preview.symptoms",
                String.join(", ", previewSymptoms(machine))).withStyle(ChatFormatting.GRAY));

        if (!machine.selectedModules().isEmpty()) {
            String genes = machine.selectedModules().stream()
                    .map(module -> Component.translatable(module.translationKey()).getString())
                    .sorted()
                    .collect(java.util.stream.Collectors.joining(", "));
            components.add(Component.translatable("gui.patientzero.preview.genes", genes).withStyle(ChatFormatting.DARK_AQUA));
        }

        List<FormattedCharSequence> lines = new ArrayList<>();
        components.forEach(component -> lines.addAll(font.split(component, 230)));
        graphics.renderTooltip(font, lines, mouseX, mouseY);
    }

    private int drawWrapped(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        return drawWrapped(graphics, text, x, y, width, color, 145);
    }

    private int drawWrapped(GuiGraphics graphics, Component text, int x, int y, int width, int color, int maxY) {
        for (FormattedCharSequence line : font.split(text, width)) {
            if (y > maxY) return y;
            graphics.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private void renderInstructions(GuiGraphics graphics) {
        int y = 36;
        String baseKey = "gui.patientzero.instructions." + menu.kind().id();
        for (String suffix : new String[]{".a", ".b"}) {
            for (FormattedCharSequence line : font.split(Component.translatable(baseKey + suffix), 232)) {
                if (y > 91) return;
                graphics.drawString(font, line, 8, y, suffix.equals(".a") ? 0xBFD9DE : 0x93C7D1, false);
                y += 11;
            }
            y += 3;
        }
    }

    private Button button(String text, int x, int y, int width, Runnable action) {
        return button(Component.literal(text), x, y, width, action);
    }

    private Button button(Component text, int x, int y, int width, Runnable action) {
        return Button.builder(text, ignored -> action.run()).bounds(leftPos + x, topPos + y, width, 18).build();
    }

    private void refreshSelectionButtons() {
        if (menu.kind() != MachineKind.CONSTRUCTOR || menu.machine() == null) return;
        LabMachineBlockEntity machine = menu.machine();
        String target = machine.currentTarget();
        GeneModule module = machine.currentModule();
        if (targetToggle != null) {
            boolean selected = !target.isBlank() && machine.selectedTargets().contains(target);
            targetToggle.setMessage(Component.translatable(selected ? "gui.patientzero.remove" : "gui.patientzero.add"));
            targetToggle.active = !target.isBlank();
        }
        if (moduleToggle != null) {
            boolean selected = module != null && machine.selectedModules().contains(module);
            moduleToggle.setMessage(Component.translatable(selected ? "gui.patientzero.remove" : "gui.patientzero.add"));
            moduleToggle.active = module != null;
        }
    }

    private void send(int id) {
        if (Minecraft.getInstance().gameMode != null) {
            Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private void openEncyclopedia() {
        GeneModule module = menu.machine() == null ? null : menu.machine().currentModule();
        Minecraft.getInstance().setScreen(new EncyclopediaScreen(this, module));
    }

    private void renderSlotHelpLine(GuiGraphics graphics, int mouseX, int mouseY) {
        Component text = Component.translatable(menu.kind() == MachineKind.CONSTRUCTOR
                ? "gui.patientzero.constructor.workflow" : "gui.patientzero.hover_hint");
        for (int index = 0; index < LabMachineBlockEntity.SLOT_COUNT; index++) {
            Slot slot = menu.getSlot(index);
            if (isHovered(slot, mouseX, mouseY)) {
                text = slotHint(index);
                break;
            }
        }
        graphics.fill(leftPos + 7, topPos + 144, leftPos + 241, topPos + 154, 0xFF20272A);
        graphics.drawString(font, fit(text, 232), leftPos + 8, topPos + 145, 0xA8B5B8, false);
    }

    private void renderEmptySlotHint(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int index = 0; index < LabMachineBlockEntity.SLOT_COUNT; index++) {
            Slot slot = menu.getSlot(index);
            if (!slot.hasItem() && isHovered(slot, mouseX, mouseY)) {
                graphics.renderTooltip(font, slotHint(index), mouseX, mouseY);
                return;
            }
        }
    }

    private Component slotHint(int slot) {
        String machine = menu.kind().id();
        String role = switch (slot) {
            case LabMachineBlockEntity.SLOT_PRIMARY -> "primary";
            case LabMachineBlockEntity.SLOT_REAGENT -> "reagent";
            case LabMachineBlockEntity.SLOT_CONTAINER -> "container";
            case LabMachineBlockEntity.SLOT_EXTRA -> "memory";
            case LabMachineBlockEntity.SLOT_OUTPUT_A -> "output_a";
            case LabMachineBlockEntity.SLOT_OUTPUT_B -> "output_b";
            default -> "result";
        };
        String key = "gui.patientzero.slot." + machine + "." + role;
        if (menu.kind() == MachineKind.CONSTRUCTOR && slot == LabMachineBlockEntity.SLOT_REAGENT) {
            int cost = menu.machine() == null ? 0 : menu.machine().organicCost();
            return Component.translatable(key, cost);
        }
        return Component.translatable(key);
    }

    private int slotBorder(int index, Slot slot) {
        if (index >= LabMachineBlockEntity.SLOT_OUTPUT_A) return 0xFF39758A;
        if (slot.hasItem()) return 0xFF3F9B78;
        return isRequiredInput(index) ? 0xFF9A4B4B : 0xFF65767C;
    }

    private boolean isRequiredInput(int slot) {
        return switch (menu.kind()) {
            case EXTRACTOR -> slot == LabMachineBlockEntity.SLOT_PRIMARY || slot == LabMachineBlockEntity.SLOT_REAGENT;
            case SEQUENCER -> slot == LabMachineBlockEntity.SLOT_PRIMARY
                    || slot == LabMachineBlockEntity.SLOT_REAGENT
                    || slot == LabMachineBlockEntity.SLOT_CONTAINER;
            case CONSTRUCTOR, INCUBATOR, ANALYZER -> slot == LabMachineBlockEntity.SLOT_PRIMARY
                    || slot == LabMachineBlockEntity.SLOT_REAGENT
                    || slot == LabMachineBlockEntity.SLOT_CONTAINER;
        };
    }

    private int statusColor(MachineStatus status) {
        return switch (status) {
            case READY -> 0x69E0B6;
            case RUNNING -> 0x58C7E8;
            case MISSING_INPUTS, OUTPUT_BLOCKED, CAPACITY_EXCEEDED, INCOMPATIBLE_TARGETS -> 0xF08B78;
            default -> 0xA8B5B8;
        };
    }

    private Component fit(Component text, int maxWidth) {
        String value = text.getString();
        if (font.width(value) <= maxWidth) return text;
        String ellipsis = "...";
        return Component.literal(font.plainSubstrByWidth(value, Math.max(0, maxWidth - font.width(ellipsis))) + ellipsis);
    }

    private static String duration(int ticks) {
        int seconds = Math.max(1, Math.round(ticks / 20.0F));
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    private String formattedSources(List<String> sources) {
        if (sources.isEmpty()) return Component.translatable("gui.patientzero.gene_panel.no_source").getString();
        List<String> names = sources.stream().limit(3).map(this::translatedEntityName).toList();
        String result = String.join(", ", names);
        return sources.size() > 3 ? result + " +" + (sources.size() - 3) : result;
    }

    private String translatedEntityName(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        return Component.translatable("entity.minecraft." + path).getString();
    }

    private boolean isHovered(Slot slot, int mouseX, int mouseY) {
        if (!isVisible(slot)) return false;
        int x = leftPos + slot.x - 1;
        int y = topPos + slot.y - 1;
        return mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
    }

    private static boolean isVisible(Slot slot) {
        return slot.x >= 0 && slot.y >= 0;
    }
}
