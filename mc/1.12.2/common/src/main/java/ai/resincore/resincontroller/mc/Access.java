// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
package ai.resincore.resincontroller.mc;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.inventory.Slot;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.creativetab.CreativeTabs;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * The game's private and protected members this mod reaches. Legacy Forge has no Mixin, so it uses {@link Reflected}
 * (MCP names in dev, SRG names in the game); Legacy Fabric installs accessor mixins instead.
 */
public abstract class Access {
    private static Access impl;

    public static void install(Access a) {
        impl = a;
    }

    static Access get() {
        if (impl == null) impl = new Reflected();
        return impl;
    }

    public abstract void setPressed(KeyBinding k, boolean down);

    public abstract void press(KeyBinding k);

    public abstract List<GuiButton> buttons(GuiScreen s);

    public abstract int guiLeft(GuiContainer s);

    public abstract int guiTop(GuiContainer s);

    public abstract void setCreativeTab(GuiContainerCreative s, CreativeTabs tab);

    public abstract int size(GuiSlot list);

    /** {left, width, top, bottom, slotHeight, headerPadding} of a list. */
    public abstract int[] bounds(GuiSlot list);

    public abstract int width(GuiButton b);

    public abstract int height(GuiButton b);

    public abstract int width(GuiTextField f);

    public abstract int height(GuiTextField f);

    public abstract Slot hoveredSlot(GuiContainer s);

    /** Reflection by name: the MCP name works in dev, the SRG name in a Forge game. */
    public static final class Reflected extends Access {
        private final Field pressed = field(KeyBinding.class, "pressed", "field_74513_e");
        private final Field pressTime = field(KeyBinding.class, "pressTime", "field_151474_i");
        private final Field buttonList = field(GuiScreen.class, "buttonList", "field_146292_n");
        private final Field guiLeft = field(GuiContainer.class, "guiLeft", "field_147003_i");
        private final Field guiTop = field(GuiContainer.class, "guiTop", "field_147009_r");
        private final Field headerPadding = field(GuiSlot.class, "headerPadding", "field_148160_j");
        private final Field slotLeft = field(GuiSlot.class, "left", "field_148152_e");
        private final Field slotWidth = field(GuiSlot.class, "width", "field_148155_a");
        private final Field slotTop = field(GuiSlot.class, "top", "field_148153_b");
        private final Field slotBottom = field(GuiSlot.class, "bottom", "field_148154_c");
        private final Field slotHeight = field(GuiSlot.class, "slotHeight", "field_148149_f");
        private final Field buttonWidth = field(GuiButton.class, "width", "field_146120_f");
        private final Field buttonHeight = field(GuiButton.class, "height", "field_146121_g");
        private final Field fieldWidth = field(GuiTextField.class, "width", "field_146218_h");
        private final Field fieldHeight = field(GuiTextField.class, "height", "field_146219_i");
        private final Field hoveredSlot = field(GuiContainer.class, "hoveredSlot", "field_147006_u");
        private final Method setCurrentCreativeTab = method(GuiContainerCreative.class, new Class<?>[]{CreativeTabs.class}, "setCurrentCreativeTab", "func_147050_b");
        private final Method getSize = method(GuiSlot.class, new Class<?>[0], "getSize", "func_148127_b");

        private static Field field(Class<?> owner, String... names) {
            for (String n : names) {
                try {
                    Field f = owner.getDeclaredField(n);
                    f.setAccessible(true);
                    return f;
                } catch (NoSuchFieldException ignored) {
                }
            }
            throw new IllegalStateException("No field " + names[0] + " in " + owner.getName());
        }

        private static Method method(Class<?> owner, Class<?>[] args, String... names) {
            for (String n : names) {
                try {
                    Method m = owner.getDeclaredMethod(n, args);
                    m.setAccessible(true);
                    return m;
                } catch (NoSuchMethodException ignored) {
                }
            }
            throw new IllegalStateException("No method " + names[0] + " in " + owner.getName());
        }

        private static RuntimeException wrap(Exception e) {
            return e instanceof RuntimeException ? (RuntimeException) e : new IllegalStateException(e);
        }

        @Override
        public void setPressed(KeyBinding k, boolean down) {
            try {
                pressed.setBoolean(k, down);
            } catch (IllegalAccessException e) {
                throw wrap(e);
            }
        }

        @Override
        public void press(KeyBinding k) {
            try {
                pressTime.setInt(k, pressTime.getInt(k) + 1);
            } catch (IllegalAccessException e) {
                throw wrap(e);
            }
        }

        @Override
        @SuppressWarnings("unchecked")
        public List<GuiButton> buttons(GuiScreen s) {
            try {
                return (List<GuiButton>) buttonList.get(s);
            } catch (IllegalAccessException e) {
                throw wrap(e);
            }
        }

        @Override
        public int guiLeft(GuiContainer s) {
            try {
                return guiLeft.getInt(s);
            } catch (IllegalAccessException e) {
                throw wrap(e);
            }
        }

        @Override
        public int guiTop(GuiContainer s) {
            try {
                return guiTop.getInt(s);
            } catch (IllegalAccessException e) {
                throw wrap(e);
            }
        }

        @Override
        public void setCreativeTab(GuiContainerCreative s, CreativeTabs tab) {
            try {
                setCurrentCreativeTab.invoke(s, tab);
            } catch (Exception e) {
                throw wrap(e);
            }
        }

        @Override
        public int size(GuiSlot list) {
            try {
                return (Integer) getSize.invoke(list);
            } catch (Exception e) {
                throw wrap(e);
            }
        }

        private static int i(Field f, Object o) {
            try {
                return f.getInt(o);
            } catch (IllegalAccessException e) {
                throw wrap(e);
            }
        }

        @Override
        public int[] bounds(GuiSlot list) {
            return new int[]{i(slotLeft, list), i(slotWidth, list), i(slotTop, list), i(slotBottom, list), i(slotHeight, list), i(headerPadding, list)};
        }

        @Override
        public int width(GuiButton b) {
            return i(buttonWidth, b);
        }

        @Override
        public int height(GuiButton b) {
            return i(buttonHeight, b);
        }

        @Override
        public int width(GuiTextField f) {
            return i(fieldWidth, f);
        }

        @Override
        public int height(GuiTextField f) {
            return i(fieldHeight, f);
        }

        @Override
        public Slot hoveredSlot(GuiContainer s) {
            try {
                return (Slot) hoveredSlot.get(s);
            } catch (IllegalAccessException e) {
                throw wrap(e);
            }
        }
    }
}
