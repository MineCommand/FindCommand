package com.example.client;

import com.example.FindCommandConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.text.NumberFormat;
import java.util.Locale;

public class FindCommandConfigScreen extends Screen {
    private final Screen parent;

    public FindCommandConfigScreen(Screen parent) {
        super(Component.translatable("findcommand.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        FindCommandConfig cfg = FindCommandConfig.get();

        int btnWidth = 155;
        int btnHeight = 20;
        int leftX = this.width / 2 - btnWidth - 5;
        int rightX = this.width / 2 + 5;
        int startY = 42;
        int stepY = 25;

        // 1. Ползунок символов ДО совпадения (0..50)
        this.addRenderableWidget(new IntSlider(
            leftX, startY, btnWidth, btnHeight,
            "findcommand.config.prefix_chars", 0, 50, cfg.prefixChars,
            val -> cfg.prefixChars = val
        ));

        // 2. Ползунок символов ПОСЛЕ совпадения (0..50)
        this.addRenderableWidget(new IntSlider(
            rightX, startY, btnWidth, btnHeight,
            "findcommand.config.suffix_chars", 0, 50, cfg.suffixChars,
            val -> cfg.suffixChars = val
        ));

        // 3. Цвет шапки и счётчика
        this.addRenderableWidget(
            CycleButton.<ChatFormatting>builder(color -> Component.literal(color.getName().toUpperCase(Locale.ROOT)).withStyle(color))
                .withValues(FindCommandConfig.ALLOWED_COLORS)
                .withInitialValue(cfg.getHeaderFormatting())
                .create(leftX, startY + stepY, btnWidth, btnHeight,
                    Component.translatable("findcommand.config.header_color"),
                    (btn, color) -> cfg.headerColor = color.getName())
        );

        // 4. Цвет координат
        this.addRenderableWidget(
            CycleButton.<ChatFormatting>builder(color -> Component.literal(color.getName().toUpperCase(Locale.ROOT)).withStyle(color))
                .withValues(FindCommandConfig.ALLOWED_COLORS)
                .withInitialValue(cfg.getCoordFormatting())
                .create(rightX, startY + stepY, btnWidth, btnHeight,
                    Component.translatable("findcommand.config.coord_color"),
                    (btn, color) -> cfg.coordColor = color.getName())
        );

        // 5. Цвет подсветки найденного слова
        this.addRenderableWidget(
            CycleButton.<ChatFormatting>builder(color -> Component.literal(color.getName().toUpperCase(Locale.ROOT)).withStyle(color))
                .withValues(FindCommandConfig.ALLOWED_COLORS)
                .withInitialValue(cfg.getMatchFormatting())
                .create(leftX, startY + stepY * 2, btnWidth, btnHeight,
                    Component.translatable("findcommand.config.match_color"),
                    (btn, color) -> cfg.matchColor = color.getName())
        );

        // 6. Цвет окружающего текста команды
        this.addRenderableWidget(
            CycleButton.<ChatFormatting>builder(color -> Component.literal(color.getName().toUpperCase(Locale.ROOT)).withStyle(color))
                .withValues(FindCommandConfig.ALLOWED_COLORS)
                .withInitialValue(cfg.getSnippetFormatting())
                .create(rightX, startY + stepY * 2, btnWidth, btnHeight,
                    Component.translatable("findcommand.config.snippet_color"),
                    (btn, color) -> cfg.snippetColor = color.getName())
        );

        // 7. Учёт регистра
        this.addRenderableWidget(
            CycleButton.onOffBuilder(cfg.caseSensitive)
                .create(leftX, startY + stepY * 3, btnWidth, btnHeight,
                    Component.translatable("findcommand.config.case_sensitive"),
                    (btn, val) -> cfg.caseSensitive = val)
        );

        // 8. Макс. объём поиска
        int currentMax = FindCommandConfig.MAX_BLOCK_PRESETS.contains(cfg.maxBlocks) ? cfg.maxBlocks : 50_000_000;
        this.addRenderableWidget(
            CycleButton.<Integer>builder(val -> val == 0
                    ? Component.translatable("findcommand.config.unlimited")
                    : Component.literal(NumberFormat.getInstance(Locale.US).format(val)))
                .withValues(FindCommandConfig.MAX_BLOCK_PRESETS)
                .withInitialValue(currentMax)
                .create(rightX, startY + stepY * 3, btnWidth, btnHeight,
                    Component.translatable("findcommand.config.max_blocks"),
                    (btn, val) -> cfg.maxBlocks = val)
        );

        // Кнопки Сброс и Готово внизу
        this.addRenderableWidget(
            Button.builder(Component.translatable("findcommand.config.reset"), btn -> {
                cfg.resetToDefaults();
                this.rebuildWidgets();
            }).bounds(leftX, this.height - 28, btnWidth, btnHeight).build()
        );

        this.addRenderableWidget(
            Button.builder(CommonComponents.GUI_DONE, btn -> this.onClose())
                .bounds(rightX, this.height - 28, btnWidth, btnHeight).build()
        );
    }

    @Override
    public void onClose() {
        FindCommandConfig.save();
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        super.render(guiGraphics, mouseX, mouseY, delta);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFFFF);
    }

    private static class IntSlider extends AbstractSliderButton {
        private final String translationKey;
        private final int min;
        private final int max;
        private final java.util.function.IntConsumer onChange;

        public IntSlider(int x, int y, int width, int height, String translationKey, int min, int max, int initial, java.util.function.IntConsumer onChange) {
            super(x, y, width, height, Component.empty(), (double) (initial - min) / (max - min));
            this.translationKey = translationKey;
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            updateMessage();
        }

        private int getIntValue() {
            return (int) Math.round(min + this.value * (max - min));
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.translatable(translationKey, getIntValue()));
        }

        @Override
        protected void applyValue() {
            onChange.accept(getIntValue());
        }
    }
}
