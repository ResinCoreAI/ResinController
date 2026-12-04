package dev.isxander.controlify.gui.options;

import dev.isxander.controlify.bindings.ControlifyBindings;
import dev.isxander.controlify.controller.ControllerEntity;
import dev.isxander.controlify.screenop.ScreenControllerEventListener;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.screens.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Resin Controller's settings screen, built only from vanilla widgets on vanilla's options list.
 * Pages are tabs along the top. Changes are kept as pending values in the options and written
 * when the screen is closed with Done (or Esc / the controller's back button); Cancel drops them.
 */
public class ConfigScreen extends OptionsSubScreen implements ScreenControllerEventListener {
    private static final int ROW_WIDTH = 310;

    private final List<ConfigCategory> categories;
    private final Runnable saveAction;
    private final int page;
    private boolean closing;
    private OptionsList list;

    public ConfigScreen(Screen parent, Component title, List<ConfigCategory> categories, Runnable saveAction, int page) {
        super(parent, Minecraft.getInstance().options, title);
        this.categories = categories;
        this.saveAction = saveAction;
        this.page = Math.max(0, Math.min(page, categories.size() - 1));
    }

    @Override
    protected void addTitle() {
        if (categories.size() <= 1) {
            super.addTitle();
            return;
        }

        LinearLayout header = LinearLayout.vertical().spacing(6);
        header.defaultCellSetting().alignHorizontallyCenter();
        header.addChild(new StringWidget(this.font.width(this.title), 9, this.title, this.font));

        LinearLayout tabs = LinearLayout.horizontal().spacing(4);
        int tabWidth = Math.min(100, (ROW_WIDTH - 4 * (categories.size() - 1)) / categories.size());
        for (int i = 0; i < categories.size(); i++) {
            int target = i;
            Button tab = Button.builder(categories.get(i).name(), b -> openPage(target))
                    .width(tabWidth)
                    .build();
            tab.active = i != page;
            tabs.addChild(tab);
        }
        header.addChild(tabs);

        this.layout.setHeaderHeight(56);
        this.layout.addToHeader(header);
    }

    @Override
    protected void init() {
        // 1.20.6's OptionsSubScreen has no options list of its own; make one like VideoSettingsScreen does
        this.list = this.addRenderableWidget(new OptionsList(this.minecraft, this.width, this.height, this));
        addOptions();
        super.init();
    }

    @Override
    protected void repositionElements() {
        super.repositionElements();
        if (this.list != null) this.list.updateSize(this.width, this.layout);
    }

    private void addOptions() {
        ConfigCategory category = categories.get(page);

        for (OptionEntry entry : category.options()) {
            addEntry(entry);
        }

        for (OptionGroup group : category.groups()) {
            StringWidget header = new StringWidget(ROW_WIDTH, 20,
                    group.name().copy().withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), this.font);
            header.active = false;
            Component tooltip = group.description().asTooltip();
            if (tooltip != null) header.setTooltip(Tooltip.create(tooltip));
            this.list.addSmall(List.of(header));

            for (OptionEntry entry : group.options()) {
                addEntry(entry);
            }
        }
    }

    private void addEntry(OptionEntry entry) {
        for (AbstractWidget widget : entry.createWidgets(this, ROW_WIDTH)) {
            this.list.addSmall(List.of(widget));
        }
    }

    @Override
    protected void addFooter() {
        LinearLayout footer = LinearLayout.horizontal().spacing(8);
        footer.addChild(Button.builder(Component.translatableWithFallback("controlify.gui.reset_page", "Reset Page"), b -> resetPage())
                .width(100)
                .tooltip(Tooltip.create(Component.translatableWithFallback("controlify.gui.reset_page.tooltip", "Puts every setting on this page back to its default. Nothing is saved until you press Done.")))
                .build());
        footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, b -> close(false)).width(100).build());
        footer.addChild(Button.builder(CommonComponents.GUI_DONE, b -> close(true)).width(100).build());
        this.layout.addToFooter(footer);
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

    @Override
    public void onControllerInput(ControllerEntity controller) {
        if (categories.size() <= 1) return;
        if (ControlifyBindings.GUI_NEXT_TAB.on(controller).justPressed()) {
            openPage((page + 1) % categories.size());
        } else if (ControlifyBindings.GUI_PREV_TAB.on(controller).justPressed()) {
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
}
