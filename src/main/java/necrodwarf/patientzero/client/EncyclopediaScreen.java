package necrodwarf.patientzero.client;

import necrodwarf.patientzero.genetics.GeneModule;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class EncyclopediaScreen extends Screen {
    private static final int PANEL_BACKGROUND = 0xFF12191D;
    private static final int HEADER_BACKGROUND = 0xFF1D292D;
    private static final int SIDEBAR_BACKGROUND = 0xFF172226;
    private static final int CARD_BACKGROUND = 0xFF202D31;
    private static final int BORDER = 0xFF37525A;
    private static final int TEXT = 0xFFDCEEEF;
    private static final int MUTED = 0xFF93AAB0;
    private static final int ACCENT = 0xFF69E0B6;
    private static final int CYAN = 0xFF58C7E8;
    private static final int NEGATIVE = 0xFFF08B78;
    private static final int ZERO = 0xFF72878D;
    private static final int COST = 0xFFE7C36A;

    private final @Nullable Screen parent;
    private Section section;
    private GeneModule selectedGene;
    private final List<NavEntry> navigation = new ArrayList<>();
    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int closeLeft;
    private int closeTop;

    public EncyclopediaScreen(@Nullable Screen parent, @Nullable GeneModule selectedGene) {
        super(Component.translatable("encyclopedia.patientzero.title"));
        this.parent = parent;
        this.selectedGene = selectedGene == null ? GeneModule.AIRBORNE_CAPSID : selectedGene;
        this.section = selectedGene == null ? Section.OVERVIEW : Section.GENES;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        updateGeometry();

        graphics.fill(panelLeft - 2, panelTop - 2, panelLeft + panelWidth + 2, panelTop + panelHeight + 2, 0xFF071011);
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, PANEL_BACKGROUND);
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 42, HEADER_BACKGROUND);
        graphics.fill(panelLeft, panelTop + 41, panelLeft + panelWidth, panelTop + 42, BORDER);

        int sidebarWidth = sidebarWidth();
        graphics.fill(panelLeft, panelTop + 42, panelLeft + sidebarWidth, panelTop + panelHeight, SIDEBAR_BACKGROUND);
        graphics.fill(panelLeft + sidebarWidth, panelTop + 42, panelLeft + sidebarWidth + 1,
                panelTop + panelHeight, BORDER);

        graphics.drawString(font, title, panelLeft + 12, panelTop + 9, TEXT, false);
        if (panelWidth >= 520) {
            graphics.drawString(font, Component.translatable("encyclopedia.patientzero.subtitle"),
                    panelLeft + 12, panelTop + 23, MUTED, false);
        }

        closeLeft = panelLeft + panelWidth - 26;
        closeTop = panelTop + 8;
        boolean closeHovered = inside(mouseX, mouseY, closeLeft, closeTop, 18, 18);
        graphics.fill(closeLeft, closeTop, closeLeft + 18, closeTop + 18,
                closeHovered ? 0xFF8A4545 : 0xFF3A4A4E);
        graphics.drawCenteredString(font, "×", closeLeft + 9, closeTop + 5, 0xFFFFFFFF);

        renderNavigation(graphics, mouseX, mouseY, sidebarWidth);
        renderContent(graphics, sidebarWidth);
    }

    private void renderNavigation(GuiGraphics graphics, int mouseX, int mouseY, int sidebarWidth) {
        navigation.clear();
        int x = panelLeft + 7;
        int width = sidebarWidth - 14;
        int y = panelTop + 50;
        int available = panelHeight - 70;
        int entryHeight = Math.max(15, Math.min(19, (available - 15) / 16));

        y = addSectionEntry(graphics, mouseX, mouseY, x, y, width, entryHeight,
                Section.OVERVIEW, "encyclopedia.patientzero.nav.overview");
        y = addSectionEntry(graphics, mouseX, mouseY, x, y, width, entryHeight,
                Section.DISEASE, "encyclopedia.patientzero.nav.disease");
        y = addSectionEntry(graphics, mouseX, mouseY, x, y, width, entryHeight,
                Section.PROTECTION, "encyclopedia.patientzero.nav.protection");
        y = addSectionEntry(graphics, mouseX, mouseY, x, y, width, entryHeight,
                Section.DEVICES, "encyclopedia.patientzero.nav.devices");
        y = addSectionEntry(graphics, mouseX, mouseY, x, y, width, entryHeight,
                Section.WORKFLOW, "encyclopedia.patientzero.nav.workflow");

        graphics.drawString(font, Component.translatable("encyclopedia.patientzero.nav.genes"),
                x + 4, y + 4, MUTED, false);
        y += 15;
        for (GeneModule gene : GeneModule.values()) {
            boolean active = section == Section.GENES && selectedGene == gene;
            boolean hovered = inside(mouseX, mouseY, x, y, width, entryHeight - 1);
            drawNavigationBackground(graphics, x, y, width, entryHeight - 1, active, hovered);
            graphics.drawString(font, fit(Component.translatable(gene.translationKey()), width - 13),
                    x + 9, y + Math.max(3, (entryHeight - 9) / 2),
                    active ? ACCENT : TEXT, false);
            navigation.add(new NavEntry(x, y, width, entryHeight - 1, Section.GENES, gene));
            y += entryHeight;
        }
    }

    private int addSectionEntry(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int width,
            int height,
            Section target,
            String key
    ) {
        boolean active = section == target;
        boolean hovered = inside(mouseX, mouseY, x, y, width, height - 1);
        drawNavigationBackground(graphics, x, y, width, height - 1, active, hovered);
        graphics.drawString(font, fit(Component.translatable(key), width - 10),
                x + 6, y + Math.max(3, (height - 9) / 2), active ? ACCENT : TEXT, false);
        navigation.add(new NavEntry(x, y, width, height - 1, target, null));
        return y + height;
    }

    private void drawNavigationBackground(
            GuiGraphics graphics,
            int x,
            int y,
            int width,
            int height,
            boolean active,
            boolean hovered
    ) {
        if (active) {
            graphics.fill(x, y, x + width, y + height, 0xFF29443F);
            graphics.fill(x, y, x + 3, y + height, ACCENT);
        } else if (hovered) {
            graphics.fill(x, y, x + width, y + height, 0xFF253338);
        }
    }

    private void renderContent(GuiGraphics graphics, int sidebarWidth) {
        int x = panelLeft + sidebarWidth + 13;
        int y = panelTop + 52;
        int width = panelWidth - sidebarWidth - 26;
        int bottom = panelTop + panelHeight - 12;
        if (section == Section.GENES) {
            renderGene(graphics, selectedGene, x, y, width, bottom);
            return;
        }

        String titleKey = switch (section) {
            case OVERVIEW -> "encyclopedia.patientzero.section.overview";
            case DISEASE -> "encyclopedia.patientzero.nav.disease";
            case PROTECTION -> "encyclopedia.patientzero.nav.protection";
            case DEVICES -> "encyclopedia.patientzero.nav.devices";
            case WORKFLOW -> "encyclopedia.patientzero.nav.workflow";
            case GENES -> throw new IllegalStateException();
        };
        String bodyKey = switch (section) {
            case OVERVIEW -> "encyclopedia.patientzero.screen.overview";
            case DISEASE -> "encyclopedia.patientzero.screen.disease";
            case PROTECTION -> "encyclopedia.patientzero.screen.protection";
            case DEVICES -> "encyclopedia.patientzero.screen.devices";
            case WORKFLOW -> "encyclopedia.patientzero.screen.workflow";
            case GENES -> throw new IllegalStateException();
        };
        graphics.drawString(font, fit(Component.translatable(titleKey), width), x, y, ACCENT, false);
        graphics.fill(x, y + 14, x + width, y + 15, BORDER);
        drawWrapped(graphics, Component.translatable(bodyKey), x, y + 25, width, TEXT, bottom, 11);
    }

    private void renderGene(
            GuiGraphics graphics,
            GeneModule gene,
            int x,
            int y,
            int width,
            int bottom
    ) {
        graphics.drawString(font, fit(Component.translatable(gene.translationKey()), width), x, y, ACCENT, false);
        graphics.drawString(font, Component.translatable("encyclopedia.patientzero.gene.card_subtitle"),
                x, y + 13, MUTED, false);

        int cardGap = 6;
        int cardWidth = (width - cardGap) / 2;
        drawCostCard(graphics, x, y + 30, cardWidth,
                Component.translatable("encyclopedia.patientzero.stat.capacity"), gene.capacity());
        drawCostCard(graphics, x + cardWidth + cardGap, y + 30, width - cardWidth - cardGap,
                Component.translatable("encyclopedia.patientzero.stat.organic"), gene.organicCost());

        int descriptionY = y + 60;
        int afterDescription = drawWrapped(graphics, Component.translatable(gene.descriptionKey()),
                x, descriptionY, width, TEXT, bottom - 142, 10);
        int statsY = Math.max(descriptionY + 42, afterDescription + 8);
        graphics.drawString(font, Component.translatable("encyclopedia.patientzero.gene.changes"),
                x, statsY, MUTED, false);
        statsY += 13;

        int rowHeight = Math.max(18, Math.min(22, (bottom - statsY) / 6));
        drawDeltaRow(graphics, x, statsY, width, rowHeight,
                "encyclopedia.patientzero.stat.lethality", gene.lethality(), 50, signed(gene.lethality()));
        statsY += rowHeight;
        drawDeltaRow(graphics, x, statsY, width, rowHeight,
                "encyclopedia.patientzero.stat.transmission", gene.transmissibility(), 50,
                signed(gene.transmissibility()));
        statsY += rowHeight;
        drawDeltaRow(graphics, x, statsY, width, rowHeight,
                "encyclopedia.patientzero.stat.stability", gene.stability(), 50, signed(gene.stability()));
        statsY += rowHeight;
        drawDeltaRow(graphics, x, statsY, width, rowHeight,
                "encyclopedia.patientzero.stat.heat", gene.heatResistance(), 70,
                signed(gene.heatResistance()));
        statsY += rowHeight;
        drawDeltaRow(graphics, x, statsY, width, rowHeight,
                "encyclopedia.patientzero.stat.evasion", gene.immuneEvasion(), 40,
                signed(gene.immuneEvasion()));
        statsY += rowHeight;
        drawDeltaRow(graphics, x, statsY, width, rowHeight,
                "encyclopedia.patientzero.stat.incubation", gene.incubationDelta(), 700,
                signedSeconds(gene.incubationDelta()));
    }

    private void drawCostCard(GuiGraphics graphics, int x, int y, int width, Component label, int value) {
        graphics.fill(x, y, x + width, y + 24, CARD_BACKGROUND);
        graphics.fill(x, y, x + width, y + 1, BORDER);
        graphics.drawString(font, fit(label, width - 26), x + 6, y + 5, MUTED, false);
        String text = Integer.toString(value);
        graphics.drawString(font, text, x + width - 6 - font.width(text), y + 5, COST, false);
    }

    private void drawDeltaRow(
            GuiGraphics graphics,
            int x,
            int y,
            int width,
            int height,
            String labelKey,
            int value,
            int maximum,
            String displayValue
    ) {
        graphics.fill(x, y, x + width, y + height - 2, CARD_BACKGROUND);
        graphics.drawString(font, fit(Component.translatable(labelKey), width - 70),
                x + 6, y + 4, TEXT, false);
        int color = value > 0 ? CYAN : value < 0 ? NEGATIVE : ZERO;
        graphics.drawString(font, displayValue, x + width - 6 - font.width(displayValue), y + 4, color, false);

        int barLeft = x + 6;
        int barRight = x + width - 6;
        int center = (barLeft + barRight) / 2;
        int barY = y + height - 6;
        graphics.fill(barLeft, barY, barRight, barY + 2, 0xFF314045);
        graphics.fill(center, barY - 1, center + 1, barY + 3, ZERO);
        int length = Math.round((barRight - barLeft) * 0.5F
                * Math.min(1.0F, Math.abs(value) / (float) Math.max(1, maximum)));
        if (value > 0) {
            graphics.fill(center + 1, barY, center + 1 + length, barY + 2, color);
        } else if (value < 0) {
            graphics.fill(center - length, barY, center, barY + 2, color);
        }
    }

    private int drawWrapped(
            GuiGraphics graphics,
            Component text,
            int x,
            int y,
            int width,
            int color,
            int bottom,
            int lineHeight
    ) {
        for (FormattedCharSequence line : font.split(text, width)) {
            if (y + 9 > bottom) break;
            graphics.drawString(font, line, x, y, color, false);
            y += lineHeight;
        }
        return y;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (inside(mouseX, mouseY, closeLeft, closeTop, 18, 18)) {
                onClose();
                return true;
            }
            for (NavEntry entry : navigation) {
                if (inside(mouseX, mouseY, entry.x(), entry.y(), entry.width(), entry.height())) {
                    section = entry.section();
                    if (entry.gene() != null) selectedGene = entry.gene();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (section == Section.GENES && (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN)) {
            int direction = keyCode == GLFW.GLFW_KEY_UP ? -1 : 1;
            GeneModule[] values = GeneModule.values();
            selectedGene = values[Math.floorMod(selectedGene.ordinal() + direction, values.length)];
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void updateGeometry() {
        panelWidth = Math.min(720, Math.max(340, width - 24));
        panelHeight = Math.min(420, Math.max(300, height - 24));
        panelWidth = Math.min(panelWidth, width - 8);
        panelHeight = Math.min(panelHeight, height - 8);
        panelLeft = (width - panelWidth) / 2;
        panelTop = (height - panelHeight) / 2;
    }

    private int sidebarWidth() {
        return panelWidth < 520 ? 128 : 194;
    }

    private Component fit(Component text, int maxWidth) {
        String value = text.getString();
        if (font.width(value) <= maxWidth) return text;
        String ellipsis = "...";
        return Component.literal(font.plainSubstrByWidth(value, Math.max(0, maxWidth - font.width(ellipsis))) + ellipsis);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }

    private static String signedSeconds(int ticks) {
        if (ticks == 0) return "0";
        double seconds = ticks / 20.0;
        String value = (ticks > 0 ? "+" : "") + String.format(Locale.ROOT, "%.1f", seconds);
        return Component.translatable("encyclopedia.patientzero.seconds", value).getString();
    }

    private enum Section {
        OVERVIEW,
        GENES,
        DISEASE,
        PROTECTION,
        DEVICES,
        WORKFLOW
    }

    private record NavEntry(int x, int y, int width, int height, Section section, @Nullable GeneModule gene) {
    }
}
