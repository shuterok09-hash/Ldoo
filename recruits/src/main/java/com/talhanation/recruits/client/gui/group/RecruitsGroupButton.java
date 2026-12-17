package com.talhanation.recruits.client.gui.group;


import net.minecraft.client.renderer.RenderPipelines;
import com.talhanation.recruits.client.ClientManager;
import com.talhanation.recruits.world.RecruitsGroup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.gui.widget.ExtendedButton;
@OnlyIn(Dist.CLIENT)
public class RecruitsGroupButton extends ExtendedButton {

    private RecruitsGroup group;
    private Identifier image;

    public RecruitsGroupButton(RecruitsGroup group, int xPos, int yPos, int width, int height, Component displayString, OnPress handler) {
        super(xPos, yPos, width, height, displayString, handler);
        this.group = group;
        this.image = RecruitsGroup.IMAGES.get(group.getImage());
    }

    private static Component createDisplayString(RecruitsGroup group) {
        return Component.literal(group.getName() + " (" + group.getCount() + ")");
    }

    public RecruitsGroup getGroup() {
        return group;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        int k = !this.active ? 0 : (this.isHoveredOrFocused() ? 2 : 1);
        // 1.20.2+: widgets.png (rows 46/66/86) was replaced by the vanilla button sprites
        guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, SPRITES.get(this.active, this.isHoveredOrFocused()), this.getX(), this.getY(), this.width, this.height);

        if(this.image != null){
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, this.image, this.getX() + 10, this.getY() + 8, 0, 0, 21, 21, 21, 21);
        }

        // Get the group name and count
        String groupName = group.getName();

        String groupCount = "";
        if(group.getCount() == group.getSize()){
            groupCount = "[" +group.getSize() + "]";
        }
        else{
            groupCount = "[" + group.getCount() + "/" + group.getSize() + "]";
        }
        // Set the scale for the text
        float scale = 0.65f;

        // Calculate positions for the texts
        int nameWidth = (int)(mc.font.width(groupName) * scale);
        int countWidth = (int)(mc.font.width(groupCount) * scale);

        // Calculate x positions to center the text
        int nameX = this.getX() + (this.width - nameWidth) / 2;
        int countX = this.getX() + (this.width - countWidth) / 2 + 3;

        // Calculate y positions for the texts
        int nameY = this.getY() + 3;
        int countY = this.getY() + (int)(mc.font.lineHeight * scale) + 24; // Below the group name with some padding

        // Draw the texts with scaling
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(nameX, nameY);
        guiGraphics.pose().scale(scale, scale);
        guiGraphics.text(mc.font, Language.getInstance().getVisualOrder(FormattedText.of(groupName)), 0, 0, getFGColor(), false);
        guiGraphics.pose().popMatrix();

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(countX, countY);
        guiGraphics.pose().scale(scale, scale);
        guiGraphics.text(mc.font, Language.getInstance().getVisualOrder(FormattedText.of(groupCount)), 0, 0, getFGColor(), false);
        guiGraphics.pose().popMatrix();

        Component aggroState = ClientManager.getGroupAggroState(group.getUUID());
        Component moveState = ClientManager.getGroupMoveState(group.getUUID());
        java.util.Set<String> specialStates = ClientManager.getGroupSpecialStates(group.getUUID());

        float infoScale = 0.5f;
        int lineY = this.getY() + this.height + 1;

        if (aggroState != null) {
            lineY = drawStateLine(guiGraphics, mc, aggroState, infoScale, lineY, 0xFFB0B0B0);
        }
        if (moveState != null) {
            lineY = drawStateLine(guiGraphics, mc, moveState, infoScale, lineY, 0xFF9AC0E0);
        }
        for (String key : specialStates) {
            Component label = specialStateLabel(key);
            if (label != null) {
                lineY = drawStateLine(guiGraphics, mc, label, infoScale, lineY, 0xFFE0534A);
            }
        }
    }

    private static Component specialStateLabel(String key) {
        return switch (key) {
            case "hold_fire" -> Component.translatableWithFallback("gui.recruits.command.state.holding_fire", "Holding Fire");
            case "strategic_fire" -> Component.translatableWithFallback("gui.recruits.command.state.strategic_fire", "Strategic Fire");
            case "shields_up" -> Component.translatableWithFallback("gui.recruits.command.state.shields_up", "Shields Up");
            default -> null;
        };
    }

    private int drawStateLine(GuiGraphicsExtractor guiGraphics, Minecraft mc, Component text, float scale, int y, int color) {
        int textWidth = (int)(mc.font.width(text) * scale);
        int textX = this.getX() + (this.width - textWidth) / 2;

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(textX, y);
        guiGraphics.pose().scale(scale, scale);
        guiGraphics.text(mc.font, text.getVisualOrderText(), 0, 0, color, false);
        guiGraphics.pose().popMatrix();

        return y + (int)(mc.font.lineHeight * scale) + 1;
    }
}