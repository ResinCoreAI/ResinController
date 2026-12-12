// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;

/** A slider for a number setting: drag it with the mouse, or step it with the D-pad when it is selected. */
final class ResinSlider extends GuiButton {
    interface Setting {
        float get();

        void set(float v);

        String label(float v);
    }

    private final float min, max, step;
    private final Setting setting;
    private boolean dragging;

    ResinSlider(int id, int x, int y, int width, float min, float max, float step, Setting setting) {
        super(id, x, y, width, 20, "");
        this.min = min;
        this.max = max;
        this.step = step;
        this.setting = setting;
        update();
    }

    /** The value as a share of the range, 0..1. */
    float value() {
        return (setting.get() - min) / (max - min);
    }

    void step(int by) {
        set(setting.get() + by * step);
    }

    private void set(float v) {
        float snapped = Math.round(v / step) * step;
        setting.set(Math.max(min, Math.min(max, snapped)));
        update();
    }

    private void update() {
        displayString = setting.label(setting.get());
    }

    private void setFromMouse(int mouseX) {
        float share = (mouseX - (Versioned.x(this) + 4)) / (float) (width - 8);
        set(min + Math.max(0f, Math.min(1f, share)) * (max - min));
    }

    @Override
    protected int getHoverState(boolean mouseOver) {
        return 0;
    }

    @Override
    protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;
        if (dragging) setFromMouse(mouseX);
        mc.getTextureManager().bindTexture(Versioned.BUTTON_TEXTURES);
        GlStateManager.color(1f, 1f, 1f, 1f);
        int hx = Versioned.x(this) + (int) (value() * (width - 8));
        drawTexturedModalRect(hx, Versioned.y(this), 0, 66, 4, 20);
        drawTexturedModalRect(hx + 4, Versioned.y(this), 196, 66, 4, 20);
    }

    @Override
    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
        if (super.mousePressed(mc, mouseX, mouseY)) {
            setFromMouse(mouseX);
            dragging = true;
            return true;
        }
        return false;
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        dragging = false;
    }
}
