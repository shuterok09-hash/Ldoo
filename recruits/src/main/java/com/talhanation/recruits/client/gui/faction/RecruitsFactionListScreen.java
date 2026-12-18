package com.talhanation.recruits.client.gui.faction;

import com.talhanation.recruits.Main;
import com.talhanation.recruits.client.ClientManager;
import com.talhanation.recruits.client.events.RecruitsToastManager;
import com.talhanation.recruits.client.gui.widgets.ListScreenBase;
import com.talhanation.recruits.client.gui.widgets.ListScreenListBase;
import com.talhanation.recruits.network.MessageSendJoinRequestTeam;
import com.talhanation.recruits.world.RecruitsFaction;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.gui.widget.ExtendedButton;

import java.util.Locale;
import static com.talhanation.recruits.client.events.RecruitsToastManager.*;


@OnlyIn(Dist.CLIENT)
public class RecruitsFactionListScreen extends ListScreenBase implements IFactionSelection{

    protected static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/select_player.png");
    protected static final Component TITLE = Component.translatable("gui.recruits.team_creation.teams_list");
    protected static final Component JOIN_BUTTON = Component.translatable("gui.recruits.button.join");
    protected static final Component BACK_BUTTON = Component.translatable("gui.recruits.button.back");
    protected static final int HEADER_SIZE = 16;
    protected static final int FOOTER_SIZE = 32;
    protected static final int SEARCH_HEIGHT = 16;
    protected static final int UNIT_SIZE = 18;
    protected static final int CELL_HEIGHT = 36;

    protected RecruitsFactionList teamList;
    protected EditBox searchBox;
    protected String lastSearch;
    protected int units;

    protected Screen parent;
    private RecruitsFaction selected;
    private Button backButton;
    private Button sendJoinRequestButton;

    private int gapTop;
    private int gapBottom;

    public RecruitsFactionListScreen(Screen parent){
        super(TITLE,236,0);
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        gapTop = (int) (this.height * 0.1);
        gapBottom = (int) (this.height * 0.1);

        guiLeft = guiLeft + 2;
        guiTop = gapTop;

        int minUnits = Mth.ceil((float) (CELL_HEIGHT + SEARCH_HEIGHT + 4) / (float) UNIT_SIZE);
        units = Math.max(minUnits, (height - HEADER_SIZE - FOOTER_SIZE - gapTop - gapBottom - SEARCH_HEIGHT) / UNIT_SIZE);

        if (teamList != null) {
            teamList.updateSizeAndPosition(width, units * UNIT_SIZE - SEARCH_HEIGHT, guiTop + HEADER_SIZE + SEARCH_HEIGHT);
        } else {
            teamList = new RecruitsFactionList(width, height, guiTop + HEADER_SIZE + SEARCH_HEIGHT, guiTop + HEADER_SIZE + units * UNIT_SIZE, CELL_HEIGHT, this, true, true);
        }
        String string = searchBox != null ? searchBox.getValue() : "";
        searchBox = new EditBox(font, guiLeft + 8, guiTop + HEADER_SIZE, 220, SEARCH_HEIGHT, Component.literal(""));
        searchBox.setMaxLength(16);
        searchBox.setTextColor(0xFFFFFF);
        searchBox.setValue(string);
        searchBox.setResponder(this::checkSearchStringUpdate);
        addWidget(searchBox);
        addWidget(teamList);

        this.setInitialFocus(searchBox);

        int buttonY = guiTop + HEADER_SIZE + 5 + units * UNIT_SIZE;

        backButton = new ExtendedButton(guiLeft + 129, buttonY, 100, 20, BACK_BUTTON,
                button -> {
                    minecraft.setScreenAndShow(parent);
                });

        addRenderableWidget(backButton);

        sendJoinRequestButton = new ExtendedButton(guiLeft + 7, buttonY, 100, 20, JOIN_BUTTON,
                button -> {
                    RecruitsToastManager.setTeamToastForPlayer(RecruitsToastManager.Images.LETTER, TOAST_SENT_JOIN_REQUEST_TITLE, TOAST_TO(selected.getTeamDisplayName()), selected);

                    Main.SIMPLE_CHANNEL.sendToServer(new MessageSendJoinRequestTeam(parent.getMinecraft().player.getUUID(), selected.getStringID()));
                });
        sendJoinRequestButton.active = false;

        addRenderableWidget(sendJoinRequestButton);
    }

    @Override
    public void tick() {
        super.tick();
        if(searchBox != null){
        }
        if(teamList != null){
            teamList.tick();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean flag = super.keyPressed(event);
        this.selected = null;
        this.teamList.setFocused(null);
        this.sendJoinRequestButton.active = false;

        return flag;
    }

    @Override
    public void onClose() {
        super.onClose();
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float delta) {
        RenderSystem.setShaderTexture(0, TEXTURE);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, guiLeft, guiTop, 0, 0, xSize, HEADER_SIZE, 256, 256);
        for (int i = 0; i < units; i++) {
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, guiLeft, guiTop + HEADER_SIZE + UNIT_SIZE * i, 0, HEADER_SIZE, xSize, UNIT_SIZE, 256, 256);
        }
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, guiLeft, guiTop + HEADER_SIZE + UNIT_SIZE * units, 0, HEADER_SIZE + UNIT_SIZE, xSize, FOOTER_SIZE, 256, 256);
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, guiLeft + 10, guiTop + HEADER_SIZE + 6 - 2, xSize, 0, 12, 12, 256, 256);
    }

    @Override
    public void renderForeground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float delta) {
        guiGraphics.text(font, this.getTitle(), width / 2 - font.width(TITLE) / 2, guiTop + 5, 4210752, false);

        if (!teamList.isEmpty()) {
            teamList.extractRenderState(guiGraphics, mouseX, mouseY, delta);
        } else if (!searchBox.getValue().isEmpty()) {
            guiGraphics.centeredText(font, "EMPTY_SEARCH", width / 2, guiTop + HEADER_SIZE + (units * UNIT_SIZE) / 2 - font.lineHeight / 2, -1);
        }
        if (!searchBox.isFocused() && searchBox.getValue().isEmpty()) {
            guiGraphics.text(font, "", searchBox.getX(), searchBox.getY(), -1, false);
        }
        searchBox.extractRenderState(guiGraphics, mouseX, mouseY, delta);
    }

    private void checkSearchStringUpdate(String string) {
        if (!(string = string.toLowerCase(Locale.ROOT)).equals(lastSearch)) {
            teamList.setFilter(string);
            lastSearch = string;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if(teamList != null) teamList.mouseClicked(event, doubleClick);
        boolean flag = super.mouseClicked(event, doubleClick);
        if(this.teamList.getFocused() != null){
            this.selected = this.teamList.getFocused().getTeamInfo();
            this.sendJoinRequestButton.active = getJoinRequestButtonState();
        }

        return flag;
    }

    private boolean getJoinRequestButtonState() {
        if(ClientManager.ownFaction != null) return false;
        int max = selected.getMaxPlayers();
        if(max == 0) return true;

        int current = selected.getPlayers();

        return max > current;
    }


    @Override
    public Component getTitle() {
        return TITLE;
    }

    @Override
    public RecruitsFaction getSelected() {
        return selected;
    }
    @Override
    public ListScreenListBase<RecruitsFactionEntry> getFactionList() {
        return teamList;
    }
}

