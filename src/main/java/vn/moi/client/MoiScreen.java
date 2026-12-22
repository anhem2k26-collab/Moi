package vn.moi.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import vn.moi.client.xay.XayScreen;

public final class MoiScreen extends Screen {
    private static final int CAO = 196;

    private boolean autoDao;
    private boolean daoNhanh;

    public MoiScreen() {
        super(Text.literal("Moi"));
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(320, this.width - 16);
        int left = (this.width - panelWidth) / 2;
        int top = Math.max(4, (this.height - CAO) / 2);
        int buttonWidth = panelWidth - 48;
        int buttonX = left + 24;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Auto xây  >"), b -> {
            playClick();
            if (this.client != null) this.client.setScreen(new XayScreen(this));
        }).dimensions(buttonX, top + 40, buttonWidth, 24).build());
        this.addDrawableChild(makeToggle(buttonX, top + 70, buttonWidth, "Auto đào", 1));
        this.addDrawableChild(makeToggle(buttonX, top + 100, buttonWidth, "Đào nhanh", 2));
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Đóng menu"), button -> close())
                .dimensions(buttonX, top + 164, buttonWidth, 20).build());
    }

    private ButtonWidget makeToggle(int x, int y, int width, String name, int index) {
        return ButtonWidget.builder(toggleText(name, index), button -> {
            if (index == 1) autoDao = !autoDao;
            else daoNhanh = !daoNhanh;
            button.setMessage(toggleText(name, index));
            playClick();
        }).dimensions(x, y, width, 24).build();
    }

    private Text toggleText(String name, int index) {
        boolean enabled = index == 1 ? autoDao : daoNhanh;
        return Text.literal(name + "   •   " + (enabled ? "ĐANG BẬT" : "ĐANG TẮT"));
    }

    private void playClick() {
        if (this.client != null && this.client.player != null) {
            this.client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.55F, 1.0F);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Nền kính mờ giả lập bằng các lớp phủ trong suốt.
        context.fill(0, 0, this.width, this.height, 0x99040A06);

        int panelWidth = Math.min(320, this.width - 16);
        int left = (this.width - panelWidth) / 2;
        int top = Math.max(4, (this.height - CAO) / 2);

        context.fill(left - 2, top - 2, left + panelWidth + 2, top + CAO + 2, 0xAA43D66E);
        context.fill(left, top, left + panelWidth, top + CAO, 0xE6101B15);
        context.fill(left + 1, top + 1, left + panelWidth - 1, top + 34, 0xCC173D25);

        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("MOI"), this.width / 2, top + 13, 0xFF9CFFAE);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Auto đào và Đào nhanh chưa hoạt động."), this.width / 2, top + 140, 0xFFB7DCC0);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(null);
        }
    }
}
