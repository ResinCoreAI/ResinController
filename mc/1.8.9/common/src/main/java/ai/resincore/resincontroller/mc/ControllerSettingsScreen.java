// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import ai.resincore.resincontroller.core.config.Config;
import ai.resincore.resincontroller.core.config.GlyphStyle;
import ai.resincore.resincontroller.core.input.Axis;
import ai.resincore.resincontroller.core.input.Button;
import ai.resincore.resincontroller.core.input.GamepadState;
import ai.resincore.resincontroller.core.input.PadInfo;
import ai.resincore.resincontroller.core.ui.KeyboardLayout;
import ai.resincore.resincontroller.core.ui.Theme;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The mod's settings: a controller card at the top (status, pad name, live sticks and triggers), then the options on
 * two pages, "Playing" and "Menus" (the bumpers switch them), then Buttons... and Done.
 */
public final class ControllerSettingsScreen extends GuiScreen implements ScreenInput.Paged {
    private static final int DONE = 1, BINDINGS = 2, PAGE_PLAYING = 3, PAGE_MENUS = 4, FIRST_OPTION = 100;

    private final GuiScreen parent;
    private final ResinControllerClient client = ResinControllerClient.get();
    private int page;
    private final List<Runnable> toggles = new ArrayList<Runnable>();

    public ControllerSettingsScreen(GuiScreen parent) {
        this.parent = parent;
    }

    int page() {
        return page;
    }

    @Override
    public void switchPage(int by) {
        page = ((page + by) % 2 + 2) % 2;
        initGui();
    }

    @Override
    public void initGui() {
        buttonList.clear();
        toggles.clear();
        Config c = client.config;
        int colW = 150, left = width / 2 - colW - 5, right = width / 2 + 5;
        int top = 70;
        buttonList.add(tab(PAGE_PLAYING, width / 2 - 102, 46, "resincontroller.context.game", page == 0));
        buttonList.add(tab(PAGE_MENUS, width / 2 + 2, 46, "resincontroller.context.screen", page == 1));
        List<GuiButton> options = new ArrayList<GuiButton>();
        if (page == 0) {
            options.add(slider(0.1f, 3f, 0.05f, new Num() {
                public float get() { return client.config.lookSensitivity; }
                public void set(float v) { client.config.lookSensitivity = v; }
                public String label(float v) { return Text.tr("resincontroller.option.look_sensitivity", percent(v)); }
            }));
            options.add(toggle("resincontroller.option.invert_y", new Flag() {
                public boolean get() { return client.config.invertY; }
                public void set(boolean v) { client.config.invertY = v; }
            }));
            options.add(toggle("resincontroller.option.swap_sticks", new Flag() {
                public boolean get() { return client.config.swapSticks; }
                public void set(boolean v) { client.config.swapSticks = v; }
            }));
            options.add(slider(0f, 0.6f, 0.01f, new Num() {
                public float get() { return client.config.deadzone; }
                public void set(float v) { client.config.deadzone = v; }
                public String label(float v) { return Text.tr("resincontroller.option.deadzone", percent(v)); }
            }));
            options.add(mode("resincontroller.option.sneak_mode", new Flag() {
                public boolean get() { return client.config.sneakToggle; }
                public void set(boolean v) { client.config.sneakToggle = v; }
            }));
            options.add(mode("resincontroller.option.sprint_mode", new Flag() {
                public boolean get() { return client.config.sprintToggle; }
                public void set(boolean v) { client.config.sprintToggle = v; }
            }));
            options.add(toggle("resincontroller.option.rumble", new Flag() {
                public boolean get() { return client.config.rumble; }
                public void set(boolean v) { client.config.rumble = v; }
            }));
            options.add(slider(0f, 1f, 0.05f, new Num() {
                public float get() { return client.config.rumbleStrength; }
                public void set(float v) { client.config.rumbleStrength = v; }
                public String label(float v) { return Text.tr("resincontroller.option.rumble_strength", percent(v)); }
            }));
        } else {
            options.add(cycle(new Cycle() {
                public String label() {
                    return Text.tr("resincontroller.option.menu_control") + ": "
                            + Text.tr(client.config.pointer ? "resincontroller.menu_control.pointer" : "resincontroller.menu_control.focus");
                }
                public void next() { client.config.pointer = !client.config.pointer; }
            }));
            options.add(slider(0.2f, 3f, 0.05f, new Num() {
                public float get() { return client.config.cursorSpeed; }
                public void set(float v) { client.config.cursorSpeed = v; }
                public String label(float v) { return Text.tr("resincontroller.option.cursor_speed", percent(v)); }
            }));
            options.add(cycle(new Cycle() {
                public String label() {
                    return Text.tr("resincontroller.option.glyphs") + ": "
                            + Text.tr("resincontroller.glyphs." + client.config.glyphs.name().toLowerCase(Locale.ROOT));
                }
                public void next() {
                    GlyphStyle[] all = GlyphStyle.values();
                    client.config.glyphs = all[(client.config.glyphs.ordinal() + 1) % all.length];
                }
            }));
            options.add(toggle("resincontroller.option.hints", new Flag() {
                public boolean get() { return client.config.hints; }
                public void set(boolean v) { client.config.hints = v; }
            }));
            options.add(toggle("resincontroller.option.keyboard_auto", new Flag() {
                public boolean get() { return client.config.keyboardAuto; }
                public void set(boolean v) { client.config.keyboardAuto = v; }
            }));
            options.add(cycle(new Cycle() {
                public String label() {
                    KeyboardLayout l = KeyboardLayout.byId(client.config.keyboardLanguage);
                    return Text.tr("resincontroller.option.keyboard_language") + ": "
                            + (l == null ? Text.tr("resincontroller.keyboard_language.auto") : l.name);
                }
                public void next() {
                    List<KeyboardLayout> all = KeyboardLayout.ALL;
                    KeyboardLayout l = KeyboardLayout.byId(client.config.keyboardLanguage);
                    int i = l == null ? -1 : all.indexOf(l);
                    client.config.keyboardLanguage = i + 1 >= all.size() ? "auto" : all.get(i + 1).id;
                }
            }));
        }
        for (int i = 0; i < options.size(); i++) {
            GuiButton b = options.get(i);
            Versioned.place(b, i % 2 == 0 ? left : right, top + (i / 2) * 24);
            buttonList.add(b);
        }
        int bottom = Math.min(height - 28, top + ((options.size() + 1) / 2) * 24 + 8);
        buttonList.add(new GuiButton(BINDINGS, left, bottom, colW, 20, Text.tr("resincontroller.settings.buttons")));
        buttonList.add(new GuiButton(DONE, right, bottom, colW, 20, net.minecraft.client.resources.I18n.format("gui.done")));
    }

    private GuiButton tab(int id, int x, int y, String key, boolean on) {
        GuiButton b = new GuiButton(id, x, y, 100, 20, Text.tr(key));
        b.enabled = !on;
        return b;
    }

    private interface Flag {
        boolean get();

        void set(boolean v);
    }

    private interface Num extends ResinSlider.Setting {
    }

    private interface Cycle {
        String label();

        void next();
    }

    private static String percent(float v) {
        return Math.round(v * 100f) + "%";
    }

    private GuiButton slider(float min, float max, float step, Num n) {
        return new ResinSlider(FIRST_OPTION + toggles.size() + 50, 0, 0, 150, min, max, step, n);
    }

    private GuiButton toggle(final String key, final Flag f) {
        final GuiButton b = new GuiButton(FIRST_OPTION + toggles.size(), 0, 0, 150, 20, "");
        final Runnable update = new Runnable() {
            public void run() {
                b.displayString = Text.tr(key) + ": " + net.minecraft.client.resources.I18n.format(f.get() ? "options.on" : "options.off");
            }
        };
        update.run();
        toggles.add(new Runnable() {
            public void run() {
                f.set(!f.get());
                update.run();
            }
        });
        return b;
    }

    private GuiButton mode(final String key, final Flag f) {
        final GuiButton b = new GuiButton(FIRST_OPTION + toggles.size(), 0, 0, 150, 20, "");
        final Runnable update = new Runnable() {
            public void run() {
                b.displayString = Text.tr(key) + ": " + Text.tr(f.get() ? "resincontroller.press.toggle" : "resincontroller.press.hold");
            }
        };
        update.run();
        toggles.add(new Runnable() {
            public void run() {
                f.set(!f.get());
                update.run();
            }
        });
        return b;
    }

    private GuiButton cycle(final Cycle c) {
        final GuiButton b = new GuiButton(FIRST_OPTION + toggles.size(), 0, 0, 150, 20, c.label());
        toggles.add(new Runnable() {
            public void run() {
                c.next();
                b.displayString = c.label();
            }
        });
        return b;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == DONE) {
            mc.displayGuiScreen(parent);
        } else if (button.id == BINDINGS) {
            mc.displayGuiScreen(new BindingsScreen(this));
        } else if (button.id == PAGE_PLAYING) {
            page = 0;
            initGui();
        } else if (button.id == PAGE_MENUS) {
            page = 1;
            initGui();
        } else if (button.id >= FIRST_OPTION && button.id - FIRST_OPTION < toggles.size()) {
            toggles.get(button.id - FIRST_OPTION).run();
        }
    }

    @Override
    public void onGuiClosed() {
        client.saveConfig();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, Text.tr("resincontroller.settings.title"), width / 2, 8, 0xFFFFFF);
        card(width / 2 - 155, 20, 310, 22);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /** The controller card: a status dot, the pad's name and layout, and its sticks and triggers live. */
    private void card(int x, int y, int w, int h) {
        Ui.panel(x, y, w, h);
        PadInfo pad = client.controllers.active();
        Ui.fill(x + 7, y + h / 2 - 2, x + 11, y + h / 2 + 2, pad != null ? Theme.GOOD : Theme.BAD);
        String name = pad != null ? Text.tr("resincontroller.settings.pad", pad.name) : Text.tr("resincontroller.settings.no_pad");
        String detail = pad != null
                ? Text.tr(client.controllers.canRumble() ? "resincontroller.settings.pad_rumble" : "resincontroller.settings.pad_detail",
                Text.tr("resincontroller.glyphs." + client.padType().name().toLowerCase(Locale.ROOT)))
                : Text.tr("resincontroller.settings.no_pad_hint");
        Ui.text(Ui.font().trimStringToWidth(name + "  " + detail, w - 110), x + 16, y + (h - 8) / 2 + 1, Theme.TEXT);
        if (pad == null) return;
        GamepadState s = client.controllers.state();
        float cy = y + h / 2f;
        client.glyphs.drawStick(x + w - 80, cy, 16, s.axis(Axis.LEFT_X), s.axis(Axis.LEFT_Y), s.buttons[Button.LEFT_STICK.glfw]);
        client.glyphs.drawStick(x + w - 60, cy, 16, s.axis(Axis.RIGHT_X), s.axis(Axis.RIGHT_Y), s.buttons[Button.RIGHT_STICK.glfw]);
        bar(x + w - 46, y + 5, s.trigger(Axis.LEFT_TRIGGER), h - 10);
        bar(x + w - 40, y + 5, s.trigger(Axis.RIGHT_TRIGGER), h - 10);
        int fx = x + w - 30;
        Button[] face = {Button.A, Button.B, Button.X, Button.Y};
        for (int i = 0; i < face.length; i++) client.glyphs.draw(face[i], fx + (i % 2) * 12, y + 1 + (i / 2) * 10, 10);
    }

    private static void bar(int x, int y, float v, int h) {
        Ui.fill(x, y, x + 4, y + h, Theme.KEY);
        int filled = Math.round(v * h);
        Ui.fill(x, y + h - filled, x + 4, y + h, Theme.ACCENT);
    }
}
