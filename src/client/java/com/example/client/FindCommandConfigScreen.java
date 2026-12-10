package com.example.client;

import com.example.FindCommandConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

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
        int startY = 44;
        int stepY = 25;

        Button titleBanner = Button.builder(this.title, btn -> {})
            .bounds(leftX, 14, btnWidth * 2 + 10, btnHeight)
            .build();
        titleBanner.active = false;
        this.addRenderableWidget(titleBanner);

        IntSlider prefixSlider = new IntSlider(
            leftX, startY, btnWidth, btnHeight,
            "findcommand.config.prefix_chars", 0, 50, cfg.prefixChars,
            val -> cfg.prefixChars = val
        );
        this.addRenderableWidget(prefixSlider);

        IntSlider suffixSlider = new IntSlider(
            rightX, startY, btnWidth, btnHeight,
            "findcommand.config.suffix_chars", 0, 50, cfg.suffixChars,
            val -> cfg.suffixChars = val
        );
        this.addRenderableWidget(suffixSlider);

        Button headerBtn = Button.builder(makeColorLabel("findcommand.config.header_color", cfg.getHeaderFormatting()), btn -> {
            ChatFormatting next = nextColor(cfg.getHeaderFormatting());
            cfg.headerColor = next.name();
            btn.setMessage(makeColorLabel("findcommand.config.header_color", next));
        }).bounds(leftX, startY + stepY, btnWidth, btnHeight).build();
        this.addRenderableWidget(headerBtn);

        Button coordBtn = Button.builder(makeColorLabel("findcommand.config.coord_color", cfg.getCoordFormatting()), btn -> {
            ChatFormatting next = nextColor(cfg.getCoordFormatting());
            cfg.coordColor = next.name();
            btn.setMessage(makeColorLabel("findcommand.config.coord_color", next));
        }).bounds(rightX, startY + stepY, btnWidth, btnHeight).build();
        this.addRenderableWidget(coordBtn);

        Button matchBtn = Button.builder(makeColorLabel("findcommand.config.match_color", cfg.getMatchFormatting()), btn -> {
            ChatFormatting next = nextColor(cfg.getMatchFormatting());
            cfg.matchColor = next.name();
            btn.setMessage(makeColorLabel("findcommand.config.match_color", next));
        }).bounds(leftX, startY + stepY * 2, btnWidth, btnHeight).build();
        this.addRenderableWidget(matchBtn);

        Button snippetBtn = Button.builder(makeColorLabel("findcommand.config.snippet_color", cfg.getSnippetFormatting()), btn -> {
            ChatFormatting next = nextColor(cfg.getSnippetFormatting());
            cfg.snippetColor = next.name();
            btn.setMessage(makeColorLabel("findcommand.config.snippet_color", next));
        }).bounds(rightX, startY + stepY * 2, btnWidth, btnHeight).build();
        this.addRenderableWidget(snippetBtn);

        Button caseBtn = Button.builder(makeBoolLabel("findcommand.config.case_sensitive", cfg.caseSensitive), btn -> {
            cfg.caseSensitive = !cfg.caseSensitive;
            btn.setMessage(makeBoolLabel("findcommand.config.case_sensitive", cfg.caseSensitive));
        }).bounds(leftX, startY + stepY * 3, btnWidth, btnHeight).build();
        this.addRenderableWidget(caseBtn);

        if (!FindCommandConfig.MAX_BLOCK_PRESETS.contains(cfg.maxBlocks)) {
            cfg.maxBlocks = 50_000_000;
        }
        Button maxBlocksBtn = Button.builder(makeMaxBlocksLabel(cfg.maxBlocks), btn -> {
            cfg.maxBlocks = nextMaxBlocks(cfg.maxBlocks);
            btn.setMessage(makeMaxBlocksLabel(cfg.maxBlocks));
        }).bounds(rightX, startY + stepY * 3, btnWidth, btnHeight).build();
        this.addRenderableWidget(maxBlocksBtn);

        this.addRenderableWidget(
            Button.builder(Component.translatable("findcommand.config.reset"), btn -> {
                cfg.resetToDefaults();
                prefixSlider.setIntValue(cfg.prefixChars);
                suffixSlider.setIntValue(cfg.suffixChars);
                headerBtn.setMessage(makeColorLabel("findcommand.config.header_color", cfg.getHeaderFormatting()));
                coordBtn.setMessage(makeColorLabel("findcommand.config.coord_color", cfg.getCoordFormatting()));
                matchBtn.setMessage(makeColorLabel("findcommand.config.match_color", cfg.getMatchFormatting()));
                snippetBtn.setMessage(makeColorLabel("findcommand.config.snippet_color", cfg.getSnippetFormatting()));
                caseBtn.setMessage(makeBoolLabel("findcommand.config.case_sensitive", cfg.caseSensitive));
                maxBlocksBtn.setMessage(makeMaxBlocksLabel(cfg.maxBlocks));
            }).bounds(leftX, this.height - 28, btnWidth, btnHeight).build()
        );

        this.addRenderableWidget(
            Button.builder(CommonComponents.GUI_DONE, btn -> this.onClose())
                .bounds(rightX, this.height - 28, btnWidth, btnHeight).build()
        );
    }

    private static ChatFormatting nextColor(ChatFormatting current) {
        List<ChatFormatting> list = FindCommandConfig.ALLOWED_COLORS;
        int idx = list.indexOf(current);
        return list.get((idx + 1) % list.size());
    }

    private static Component makeColorLabel(String key, ChatFormatting color) {
        return Component.translatable(key)
            .append(": ")
            .append(Component.literal(color.name()).withStyle(color));
    }

    private static Component makeBoolLabel(String key, boolean value) {
        return Component.translatable(key)
            .append(": ")
            .append(value ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    private static int nextMaxBlocks(int current) {
        List<Integer> list = FindCommandConfig.MAX_BLOCK_PRESETS;
        int idx = list.indexOf(current);
        return list.get((idx + 1) % list.size());
    }

    private static Component makeMaxBlocksLabel(int val) {
        Component valueText = val == 0
            ? Component.translatable("findcommand.config.unlimited")
            : Component.literal(NumberFormat.getInstance(Locale.US).format(val));
        return Component.translatable("findcommand.config.max_blocks")
            .append(": ")
            .append(valueText);
    }

    @Override
    public void onClose() {
        FindCommandConfig.save();
        super.onClose();
    }

    private static class IntSlider extends AbstractSliderButton {
        private final String translationKey;
        private final int min;
        private final int max;
        private final IntConsumer onChange;

        public IntSlider(int x, int y, int width, int height, String translationKey, int min, int max, int initial, IntConsumer onChange) {
            super(x, y, width, height, Component.empty(), (double) (initial - min) / (max - min));
            this.translationKey = translationKey;
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            updateMessage();
        }

        public void setIntValue(int val) {
            this.value = (double) (val - min) / (max - min);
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
