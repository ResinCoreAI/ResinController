package dev.isxander.controlify.gui.options;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.isxander.controlify.controller.Controller;
import dev.isxander.controlify.screenop.ScreenProcessor;
import dev.isxander.controlify.screenop.ScreenProcessorProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Resin Controller's settings screen, built only from vanilla widgets in a scrolling list.
 * Pages are tabs along the top. Changes are kept as pending values in the options and written
 * when the screen is closed with Done (or Esc / the controller's back button); Cancel drops them.
 */
public class ConfigScreen extends Screen implements ScreenProcessorProvider {
    private static final int ROW_WIDTH = 310;
    private static final int FOOTER_HEIGHT = 32;

    private final Screen lastScreen;
    private final List<ConfigCategory> categories;
    private final Runnable saveAction;
    private final int page;
    private boolean closing;
    private final ScreenProcessor<ConfigScreen> screenProcessor = new ScreenProcessor<>(this) {
        @Override
        protected void handleTabNavigation(Controller<?, ?> controller) {
            onTabInput(controller);
        }
    };

    public ConfigScreen(Screen parent, Component title, List<ConfigCategory> categories, Runnable saveAction, int page) {
        super(title);
        this.lastScreen = parent;
        this.categories = categories;
        this.saveAction = saveAction;
        this.page = Math.max(0, Math.min(page, categories.size() - 1));
    }

    private boolean hasTabs() {
        return categories.size() > 1;
    }

    @Override
    protected void init() {
        int top = hasTabs() ? 48 : 32;
        OptionRowList list = new OptionRowList(this.minecraft, this.width, this.height, top, this.height - FOOTER_HEIGHT);
        addOptions(list);
        this.addRenderableWidget(list);

        if (hasTabs()) {
            int tabWidth = Math.min(100, (ROW_WIDTH - 4 * (categories.size() - 1)) / categories.size());
            int rowWidth = tabWidth * categories.size() + 4 * (categories.size() - 1);
            int x = this.width / 2 - rowWidth / 2;
            for (int i = 0; i < categories.size(); i++) {
                int target = i;
                Button tab = Button.builder(categories.get(i).name(), b -> openPage(target))
                        .bounds(x + i * (tabWidth + 4), 22, tabWidth, 20)
                        .build();
                tab.active = i != page;
                this.addRenderableWidget(tab);
            }
        }

        int footerY = this.height - 27;
        int footerX = this.width / 2 - (3 * 100 + 2 * 8) / 2;
        this.addRenderableWidget(Button.builder(Component.translatableWithFallback("controlify.gui.reset_page", "Reset Page"), b -> resetPage())
                .bounds(footerX, footerY, 100, 20)
                .tooltip(Tooltip.create(Component.translatableWithFallback("controlify.gui.reset_page.tooltip", "Puts every setting on this page back to its default. Nothing is saved until you press Done.")))
                .build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> close(false))
                .bounds(footerX + 108, footerY, 100, 20)
                .build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> close(true))
                .bounds(footerX + 216, footerY, 100, 20)
                .build());
    }

    private void addOptions(OptionRowList list) {
        ConfigCategory category = categories.get(page);

        for (OptionEntry entry : category.options()) {
            addEntry(list, entry);
        }

        for (OptionGroup group : category.groups()) {
            StringWidget header = new StringWidget(ROW_WIDTH, 20,
                    group.name().copy().withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), this.font);
            header.active = false;
            Component tooltip = group.description().asTooltip();
            if (tooltip != null) header.setTooltip(Tooltip.create(tooltip));
            list.addRow(header);

            for (OptionEntry entry : group.options()) {
                addEntry(list, entry);
            }
        }
    }

    private void addEntry(OptionRowList list, OptionEntry entry) {
        for (AbstractWidget widget : entry.createWidgets(this, ROW_WIDTH)) {
            list.addRow(widget);
        }
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float delta) {
        this.renderDirtBackground(poseStack);
        super.render(poseStack, mouseX, mouseY, delta);
        drawCenteredString(poseStack, this.font, this.title, this.width / 2, hasTabs() ? 8 : 12, 0xFFFFFF);
    }

    @Override
    public ScreenProcessor<?> screenProcessor() {
        return screenProcessor;
    }

    private void resetPage() {
        for (OptionEntry entry : categories.get(page).allEntries()) {
            entry.requestSetDefault();
        }
    }

    private void openPage(int target) {
        if (target == page || target < 0 || target >= categories.size()) return;
        closing = true; // switching pages keeps the pending values; nothing is saved yet
        this.minecraft.setScreen(new ConfigScreen(this.lastScreen, this.title, categories, saveAction, target));
    }

    private void onTabInput(Controller<?, ?> controller) {
        if (!hasTabs()) return;
        if (controller.bindings().GUI_NEXT_TAB.justPressed()) {
            openPage((page + 1) % categories.size());
        } else if (controller.bindings().GUI_PREV_TAB.justPressed()) {
            openPage((page - 1 + categories.size()) % categories.size());
        }
    }

    @Override
    public void onClose() {
        close(true);
    }

    private void close(boolean save) {
        if (closing) return;
        closing = true;
        if (save) {
            boolean changed = false;
            for (ConfigCategory category : categories) {
                for (OptionEntry entry : category.allEntries()) {
                    changed |= entry.applyValue();
                }
            }
            if (changed) saveAction.run();
        }
        this.minecraft.setScreen(this.lastScreen);
    }

    /** A scrolling list where every row holds one widget, centred. */
    private static class OptionRowList extends ContainerObjectSelectionList<OptionRowList.Row> {
        OptionRowList(Minecraft minecraft, int width, int screenHeight, int top, int bottom) {
            super(minecraft, width, screenHeight, top, bottom, 25);
        }

        void addRow(AbstractWidget widget) {
            this.addEntry(new Row(widget));
        }

        @Override
        public int getRowWidth() {
            return ROW_WIDTH + 10;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.width / 2 + ROW_WIDTH / 2 + 14;
        }

        static class Row extends ContainerObjectSelectionList.Entry<Row> {
            private final AbstractWidget widget;

            Row(AbstractWidget widget) {
                this.widget = widget;
            }

            @Override
            public void render(PoseStack poseStack, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float delta) {
                widget.setX(left + (width - widget.getWidth()) / 2);
                widget.setY(top);
                widget.render(poseStack, mouseX, mouseY, delta);
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of(widget);
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of(widget);
            }
        }
    }
}
