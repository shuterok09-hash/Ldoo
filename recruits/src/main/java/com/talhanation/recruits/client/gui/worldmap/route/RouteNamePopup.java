package com.talhanation.recruits.client.gui.worldmap.route;




import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import com.talhanation.recruits.client.ClientManager;
import com.talhanation.recruits.client.gui.worldmap.WorldMapScreen;
import com.talhanation.recruits.world.RecruitsRoute;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class RouteNamePopup {

    private static final Component TITLE = Component.translatable("gui.recruits.map.route.name");
    private static final Component OK = Component.translatable("gui.recruits.map.route.ok");
    private static final Component CANCEL = Component.translatable("gui.recruits.map.route.cancel");

    private static final int WIDTH = 200;
    private static final int HEIGHT = 64;
    private static final int BG_COLOR = 0x80000000;
    private static final int OUTLINE_COLOR = 0x40FFFFFF;
    private static final int BTN_COLOR = 0x80222222;
    private static final int BTN_HOVERED_COLOR = 0x80444444;
    private static final int TEXT_COLOR = 0xFFFFFF;

    private final WorldMapScreen parent;

    private boolean visible = false;
    private EditBox nameField;

    public RouteNamePopup(WorldMapScreen parent) {
        this.parent = parent;
    }

    public boolean isVisible() {
        return visible;
    }

    public void open() {
        int px = (parent.width - WIDTH) / 2;
        int py = (parent.height - HEIGHT) / 2;
        int fieldX = px + 8;
        int fieldY = py + 20;
        int fieldW = WIDTH - 16;

        nameField = new EditBox(Minecraft.getInstance().font, fieldX, fieldY + 3, fieldW, 8, Component.empty());
        nameField.setMaxLength(32);
        nameField.setValue("");
        nameField.setFocused(true);
        nameField.setBordered(false);
        nameField.setTextColor(TEXT_COLOR);
        this.visible = true;
    }

    public void close() {
        this.visible = false;
        this.nameField = null;
    }

    private void confirm() {
        if (nameField == null || nameField.getValue().isBlank()) {
            close();
            return;
        }

        RecruitsRoute newRoute = new RecruitsRoute(nameField.getValue().trim());
        ClientManager.saveRoute(newRoute);
        parent.selectedRoute = newRoute;
        parent.refreshRouteUI();
        close();
    }

    public void tick() {
    }

    public void render(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        if (!visible) return;

        int px = (parent.width - WIDTH) / 2;
        int py = (parent.height - HEIGHT) / 2;

        guiGraphics.fill(0, 0, parent.width, parent.height, 0x88000000);
        guiGraphics.fill(px, py, px + WIDTH, py + HEIGHT, BG_COLOR);
        drawOutline(guiGraphics, px, py, WIDTH, HEIGHT, OUTLINE_COLOR);

        guiGraphics.centeredText(Minecraft.getInstance().font, TITLE, px + WIDTH / 2, py + 6, TEXT_COLOR);

        int fieldX = px + 8;
        int fieldY = py + 20;
        int fieldW = WIDTH - 16;
        guiGraphics.fill(fieldX - 1, fieldY - 1, fieldX + fieldW + 1, fieldY + 15, 0x80303030);
        guiGraphics.renderOutline(fieldX - 1, fieldY - 1, fieldW + 2, 16, OUTLINE_COLOR);

        if (nameField != null) nameField.extractWidgetRenderState(guiGraphics, mouseX, mouseY, 0);

        int btnY = py + HEIGHT - 18;
        renderButton(guiGraphics, mouseX, mouseY, OK, px + 8, btnY, 80, 14);
        renderButton(guiGraphics, mouseX, mouseY, CANCEL, px + WIDTH - 88, btnY, 80, 14);
    }

    private static void drawOutline(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    private void renderButton(
            GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, Component label, int x, int y, int w, int h) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        guiGraphics.fill(x, y, x + w, y + h, hovered ? BTN_HOVERED_COLOR : BTN_COLOR);
        guiGraphics.renderOutline(x, y, w, h, OUTLINE_COLOR);
        guiGraphics.centeredText(
                Minecraft.getInstance().font, label, x + w / 2, y + (h - 8) / 2, TEXT_COLOR);
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!visible) return false;
        double mouseX = event.x();
        double mouseY = event.y();

        int px = (parent.width - WIDTH) / 2;
        int py = (parent.height - HEIGHT) / 2;

        // Click outside - close
        if (mouseX < px || mouseX > px + WIDTH || mouseY < py || mouseY > py + HEIGHT) {
            close();
            return true;
        }

        // Forward to EditBox so cursor repositions on click
        if (nameField != null) nameField.mouseClicked(event, doubleClick);

        int btnY = py + HEIGHT - 18;

        if (mouseX >= px + 8 && mouseX <= px + 88 && mouseY >= btnY && mouseY <= btnY + 14) {
            confirm();
            return true;
        }
        if (mouseX >= px + WIDTH - 88
                && mouseX <= px + WIDTH - 8
                && mouseY >= btnY
                && mouseY <= btnY + 14) {
            close();
            return true;
        }

        return true;
    }

    public boolean keyPressed(KeyEvent event) {
        if (!visible) return false;

        if (event.isConfirmation()) {
            confirm();
            return true;
        }
        if (event.isEscape()) {
            close();
            return true;
        }

        // Forward all other keys to EditBox (arrows, home, end, backspace, delete, ctrl+a, etc.)
        if (nameField != null) nameField.keyPressed(event);
        return true;
    }

    public boolean charTyped(CharacterEvent event) {
        if (!visible) return false;
        if (nameField != null) nameField.charTyped(event);
        return true;
    }
}
