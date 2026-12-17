package com.talhanation.recruits.client.gui.worldmap.route;




import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import com.talhanation.recruits.Main;
import com.talhanation.recruits.client.ClientManager;
import com.talhanation.recruits.client.gui.player.PlayersList;
import com.talhanation.recruits.client.gui.player.SelectPlayerScreen;
import com.talhanation.recruits.client.gui.worldmap.WorldMapScreen;
import com.talhanation.recruits.network.MessageTransferRoute;
import com.talhanation.recruits.world.RecruitsRoute;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

public class RouteEditPopup {

    private static final Component TITLE = Component.translatable("gui.recruits.map.route.edit");
    private static final Component SAVE = Component.translatable("gui.recruits.map.route.save");
    private static final Component TRANSFER_ROUTE = Component.translatable("gui.recruits.map.route.transfer_route");
    private static final Component TRANSFER = Component.translatable("gui.recruits.map.route.transfer");
    private static final Component TRANSFER_TO_PLAYER = Component.translatable("gui.recruits.map.route.transfer_to_player");
    private static final Component TRANSFER_TOOLTIP = Component.translatable("gui.recruits.map.route.transfer_tooltip");
    private static final Component DELETE = Component.translatable("gui.recruits.map.route.delete");
    private static final Component BACK = Component.translatable("gui.recruits.map.route.back");

    private static final int WIDTH = 200;
    private static final int HEIGHT = 134;
    private static final int BG_COLOR = 0x80000000;
    private static final int OUTLINE_COLOR = 0x40FFFFFF;
    private static final int BTN_COLOR = 0x80222222;
    private static final int BTN_HOVERED_COLOR = 0x80444444;
    private static final int BTN_DELETE_COLOR = 0x80330000;
    private static final int BTN_DELETE_HOVERED = 0x80660000;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int BTN_H = 16;
    private static final int BTN_W_FULL = WIDTH - 16;

    private final WorldMapScreen parent;
    private final Player player;

    private boolean visible = false;
    private RecruitsRoute route;
    private EditBox nameField;

    public RouteEditPopup(WorldMapScreen parent, Player player) {
        this.parent = parent;
        this.player = player;
    }

    public boolean isVisible() {
        return visible;
    }

    public void open(RecruitsRoute route) {
        this.route = route;

        int px = (parent.width - WIDTH) / 2;
        int py = (parent.height - HEIGHT) / 2;
        int fieldX = px + 8;
        int fieldY = py + 18;
        int fieldW = WIDTH - 16;

        nameField = new EditBox(Minecraft.getInstance().font, fieldX, fieldY + 3, fieldW, 8, Component.empty());
        nameField.setMaxLength(32);
        nameField.setValue(route.getName());
        nameField.setFocused(true);
        nameField.setBordered(false);
        nameField.setTextColor(TEXT_COLOR);
        this.visible = true;
    }

    public void close() {
        this.visible = false;
        this.route = null;
        this.nameField = null;
    }

    private void save() {
        if (nameField == null || nameField.getValue().isBlank()) return;

        String trimmed = nameField.getValue().trim();
        if (!trimmed.equals(route.getName())) {
            ClientManager.renameRoute(route, trimmed);
        }

        parent.refreshRouteUI();
        close();
    }

    private void openTransfer() {
        SelectPlayerScreen transferScreen = new SelectPlayerScreen(
                parent,
                player,
                TRANSFER_ROUTE,
                TRANSFER,
                TRANSFER_TOOLTIP,
                false,
                PlayersList.FilterType.NONE,
                (playerInfo) -> {
                    Main.SIMPLE_CHANNEL.sendToServer(new MessageTransferRoute(playerInfo.getUUID(), route));
                    Minecraft.getInstance().gui.setScreen(parent);
                });
        Minecraft.getInstance().gui.setScreen(transferScreen);
    }

    private void deleteRoute() {
        ClientManager.deleteRoute(route);
        parent.selectedRoute = null;
        parent.refreshRouteUI();
        close();
    }

    public void tick() {
    }

    public void render(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        if (!visible) return;

        int px = (parent.width - WIDTH) / 2;
        int py = (parent.height - HEIGHT) / 2;
        int x = px + 8;

        guiGraphics.fill(0, 0, parent.width, parent.height, 0x88000000);
        guiGraphics.fill(px, py, px + WIDTH, py + HEIGHT, BG_COLOR);
        drawOutline(guiGraphics, px, py, WIDTH, HEIGHT, OUTLINE_COLOR);

        guiGraphics.centeredText(Minecraft.getInstance().font, TITLE, px + WIDTH / 2, py + 6, TEXT_COLOR);

        // Name field
        int fieldY = py + 18;
        guiGraphics.fill(x - 1, fieldY - 1, x + BTN_W_FULL + 1, fieldY + 15, 0x80303030);
        drawOutline(guiGraphics, x - 1, fieldY - 1, BTN_W_FULL + 2, 16, OUTLINE_COLOR);
        if (nameField != null) nameField.extractWidgetRenderState(guiGraphics, mouseX, mouseY, 0);

        int y = fieldY + 18;
        renderButton(guiGraphics, mouseX, mouseY, SAVE, x, y, BTN_W_FULL, BTN_H, false);
        y += BTN_H + 4;
        renderButton(guiGraphics, mouseX, mouseY, TRANSFER_TO_PLAYER, x, y, BTN_W_FULL, BTN_H, false);
        y += BTN_H + 4;
        renderButton(guiGraphics, mouseX, mouseY, DELETE, x, y, BTN_W_FULL, BTN_H, true);
        y += BTN_H + 4;
        renderButton(guiGraphics, mouseX, mouseY, BACK, x, y, BTN_W_FULL, BTN_H, false);
    }

    private static void drawOutline(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    private void renderButton(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, Component label,
                              int x, int y, int w, int h, boolean red) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg =
                red
                        ? (hovered ? BTN_DELETE_HOVERED : BTN_DELETE_COLOR)
                        : (hovered ? BTN_HOVERED_COLOR : BTN_COLOR);
        guiGraphics.fill(x, y, x + w, y + h, bg);
        guiGraphics.renderOutline(x, y, w, h, OUTLINE_COLOR);
        guiGraphics.centeredText(Minecraft.getInstance().font, label, x + w / 2, y + (h - 8) / 2, TEXT_COLOR);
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

        // Forward to EditBox for cursor repositioning
        if (nameField != null) nameField.mouseClicked(event, doubleClick);

        int x = px + 8;
        int y = py + 18 + 18; // after name field

        if (isOver(mouseX, mouseY, x, y, BTN_W_FULL, BTN_H)) {
            save();
            return true;
        }
        y += BTN_H + 4;
        if (isOver(mouseX, mouseY, x, y, BTN_W_FULL, BTN_H)) {
            openTransfer();
            return true;
        }
        y += BTN_H + 4;
        if (isOver(mouseX, mouseY, x, y, BTN_W_FULL, BTN_H)) {
            deleteRoute();
            return true;
        }
        y += BTN_H + 4;
        if (isOver(mouseX, mouseY, x, y, BTN_W_FULL, BTN_H)) {
            close();
            return true;
        }

        return true;
    }

    private boolean isOver(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    public boolean keyPressed(KeyEvent event) {
        if (!visible) return false;

        if (event.isConfirmation()) {
            save();
            return true;
        }
        if (event.isEscape()) {
            close();
            return true;
        }

        if (nameField != null) nameField.keyPressed(event);
        return true;
    }

    public boolean charTyped(CharacterEvent event) {
        if (!visible) return false;
        if (nameField != null) nameField.charTyped(event);
        return true;
    }
}
