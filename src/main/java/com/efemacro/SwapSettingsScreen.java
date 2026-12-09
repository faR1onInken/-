package com.efemacro;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class SwapSettingsScreen extends Screen {

    private static class DelaySlider extends SliderWidget {
        DelaySlider(int x, int y, int w, int h) {
            super(x, y, w, h, Text.empty(),
                    (SwapConfig.delayMs - SwapConfig.MIN_MS) / (double) (SwapConfig.MAX_MS - SwapConfig.MIN_MS));
            updateMessage();
        }

        private int ms() {
            return SwapConfig.MIN_MS + (int) Math.round(this.value * (SwapConfig.MAX_MS - SwapConfig.MIN_MS));
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal("Задержка между шагами: " + ms() + " мс"));
        }

        @Override
        protected void applyValue() {
            SwapConfig.delayMs = ms();
        }
    }

    public SwapSettingsScreen() {
        super(Text.literal("EFE Macro"));
    }

    @Override
    protected void init() {
        int w = 200;
        int x = this.width / 2 - w / 2;
        int y = this.height / 2 - 20;
        addDrawableChild(new DelaySlider(x, y, w, 20));
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(x, y + 28, w, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 45, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("E → F → E, пауза между каждым шагом"), this.width / 2, this.height / 2 - 33, 0xAAAAAA);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        SwapConfig.save();
    }
}
