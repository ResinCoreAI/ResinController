package dev.isxander.controlify.config.gui;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Iterables;
import dev.isxander.controlify.Controlify;
import dev.isxander.controlify.ControllerManager;
import dev.isxander.controlify.api.bind.ControllerBinding;
import dev.isxander.controlify.bindings.BindContext;
import dev.isxander.controlify.bindings.EmptyBind;
import dev.isxander.controlify.config.GlobalSettings;
import dev.isxander.controlify.controller.BatteryLevel;
import dev.isxander.controlify.controller.Controller;
import dev.isxander.controlify.controller.ControllerConfig;
import dev.isxander.controlify.controller.ControllerState;
import dev.isxander.controlify.controller.gamepad.GamepadController;
import dev.isxander.controlify.controller.gamepad.BuiltinGamepadTheme;
import dev.isxander.controlify.controller.joystick.SingleJoystickController;
import dev.isxander.controlify.controller.joystick.mapping.JoystickMapping;
import dev.isxander.controlify.controller.sdl2.SDL2NativesManager;
import dev.isxander.controlify.gui.screen.ControllerDeadzoneCalibrationScreen;
import dev.isxander.controlify.gui.screen.SDLOnboardingScreen;
import dev.isxander.controlify.reacharound.ReachAroundMode;
import dev.isxander.controlify.rumble.BasicRumbleEffect;
import dev.isxander.controlify.rumble.RumbleSource;
import dev.isxander.controlify.rumble.RumbleState;
import dev.isxander.controlify.gui.options.*;
import dev.isxander.controlify.gui.options.controller.*;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Resin Controller's settings screen: a global page, then one page per connected controller. */
public class SettingsScreenFactory {
    private static final ValueFormatter<Float> percentFormatter = v -> Component.literal(String.format("%.0f%%", v*100));
    private static final ValueFormatter<Float> percentOrOffFormatter = v -> v == 0 ? CommonComponents.OPTION_OFF : percentFormatter.format(v);

    public static Screen openConfigScreen(Screen parent) {
        var controlify = Controlify.instance();

        if (!controlify.config().globalSettings().vibrationOnboarded) {
            return new SDLOnboardingScreen(() -> generateConfigScreen(parent), yes -> {
                if (yes) {
                    SDL2NativesManager.initialise();

                    if (controlify.config().globalSettings().delegateSetup) {
                        controlify.discoverControllers();
                        controlify.config().globalSettings().delegateSetup = false;
                        controlify.config().save();
                    }
                }
            });
        } else if (Controlify.instance().config().globalSettings().delegateSetup) {
            controlify.discoverControllers();
            controlify.config().globalSettings().delegateSetup = false;
            controlify.config().save();
        }
        return generateConfigScreen(parent);
    }

    private static Screen generateConfigScreen(Screen parent) {
        var controlify = Controlify.instance();

        var screen = ConfigScreenBuilder.create()
                .title(Component.literal("Resin Controller"))
                .save(() -> controlify.config().save());

        Option<Boolean> globalVibrationOption;

        var globalSettings = Controlify.instance().config().globalSettings();
        var globalCategory = ConfigCategory.createBuilder()
                .name(Component.translatable("controlify.gui.category.global"))
                .option(Option.<Controller<?, ?>>createBuilder()
                        .name(Component.translatable("controlify.gui.current_controller"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.current_controller.tooltip")))
                        .binding(Controlify.instance().getCurrentController().orElse(Controller.DUMMY), () -> Controlify.instance().getCurrentController().orElse(Controller.DUMMY), v -> Controlify.instance().setCurrentController(v))
                        .controller(opt -> CyclingListControllerBuilder.create(opt)
                                .values(ImmutableList.copyOf(Iterables.concat(List.of(Controller.DUMMY), ControllerManager.getConnectedControllers().stream().filter(Controller::canBeUsed).toList())))
                                .formatValue(c -> Component.literal(c == Controller.DUMMY ? "Disabled" : c.name())))
                        .build())
                .option(globalVibrationOption = Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.load_vibration_natives"))
                        .description(OptionDescription.createBuilder()
                                .text(Component.translatable("controlify.gui.load_vibration_natives.tooltip"))
                                .text(Component.translatable("controlify.gui.load_vibration_natives.tooltip.warning").withStyle(ChatFormatting.RED))
                                .build())
                        .binding(true, () -> globalSettings.loadVibrationNatives, v -> globalSettings.loadVibrationNatives = v)
                        .controller(opt -> BooleanControllerBuilder.create(opt).yesNoFormatter())
                        .flag(OptionFlag.GAME_RESTART)
                        .build())
                .option(Option.<ReachAroundMode>createBuilder()
                        .name(Component.translatable("controlify.gui.reach_around"))
                        .description(state -> OptionDescription.createBuilder()
                                .text(Component.translatable("controlify.gui.reach_around.tooltip"))
                                .text(Component.translatable("controlify.gui.reach_around.tooltip.parity").withStyle(ChatFormatting.GRAY))
                                .text(state == ReachAroundMode.EVERYWHERE ? Component.translatable("controlify.gui.reach_around.tooltip.warning").withStyle(ChatFormatting.RED) : Component.empty())
                                .build())
                        .binding(GlobalSettings.DEFAULT.reachAround, () -> globalSettings.reachAround, v -> globalSettings.reachAround = v)
                        .controller(opt -> EnumControllerBuilder.create(opt).enumClass(ReachAroundMode.class))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.ui_sounds"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.ui_sounds.tooltip")))
                        .binding(GlobalSettings.DEFAULT.uiSounds, () -> globalSettings.uiSounds, v -> globalSettings.uiSounds = v)
                        .controller(TickBoxControllerBuilder::create)
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.notify_low_battery"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.notify_low_battery.tooltip")))
                        .binding(GlobalSettings.DEFAULT.notifyLowBattery, () -> globalSettings.notifyLowBattery, v -> globalSettings.notifyLowBattery = v)
                        .controller(TickBoxControllerBuilder::create)
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.out_of_focus_input"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.out_of_focus_input.tooltip")))
                        .binding(GlobalSettings.DEFAULT.outOfFocusInput, () -> globalSettings.outOfFocusInput, v -> globalSettings.outOfFocusInput = v)
                        .controller(TickBoxControllerBuilder::create)
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.keyboard_movement"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.keyboard_movement.tooltip")))
                        .binding(GlobalSettings.DEFAULT.keyboardMovement, () -> globalSettings.keyboardMovement, v -> globalSettings.keyboardMovement = v)
                        .controller(TickBoxControllerBuilder::create)
                        .build())
                .option(ButtonOption.createBuilder()
                        .name(Component.translatable("controlify.gui.open_issue_tracker"))
                        .action((s, button) -> Util.getPlatform().openUri("https://github.com/isxander/controlify/issues"))
                        .build());

        screen.category(globalCategory.build());

        for (var controller : ControllerManager.getConnectedControllers()) {
            screen.category(createControllerCategory(controller, globalVibrationOption));
        }

        return screen.generateScreen(parent);
    }

    private static <S extends ControllerState, C extends ControllerConfig> ConfigCategory createControllerCategory(Controller<S, C> controller, Option<Boolean> globalVibrationOption) {
        if (!controller.canBeUsed()) {
            return ConfigCategory.createBuilder()
                    .name(Component.literal(controller.name()))
                    .option(LabelOption.create(Component.translatable("controlify.gui.controller_unavailable")))
                    .build();
        }

        var category = ConfigCategory.createBuilder();

        category.name(Component.literal(controller.name()));

        if (controller.batteryLevel() != BatteryLevel.UNKNOWN) {
            category.option(LabelOption.create(Component.translatable("controlify.gui.battery_level", controller.batteryLevel().getFriendlyName())));
        }

        var config = controller.config();
        var def = controller.defaultConfig();

        var basicGroup = OptionGroup.createBuilder()
                .name(Component.translatable("controlify.gui.group.basic"))
                .description(OptionDescription.of(Component.translatable("controlify.gui.group.basic.tooltip")))
                .option(Option.<Float>createBuilder()
                        .name(Component.translatable("controlify.gui.horizontal_look_sensitivity"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.horizontal_look_sensitivity.tooltip")))
                        .binding(def.horizontalLookSensitivity, () -> config.horizontalLookSensitivity, v -> config.horizontalLookSensitivity = v)
                        .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0.1f, 2f).step(0.05f).formatValue(percentFormatter))
                        .build())
                .option(Option.<Float>createBuilder()
                        .name(Component.translatable("controlify.gui.vertical_look_sensitivity"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.vertical_look_sensitivity.tooltip")))
                        .binding(def.verticalLookSensitivity, () -> config.verticalLookSensitivity, v -> config.verticalLookSensitivity = v)
                        .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0.1f, 2f).step(0.05f).formatValue(percentFormatter))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.toggle_sprint"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.toggle_sprint.tooltip")))
                        .binding(def.toggleSprint, () -> config.toggleSprint, v -> config.toggleSprint = v)
                        .controller(opt -> BooleanControllerBuilder.create(opt).formatValue(v -> Component.translatable("controlify.gui.format.hold_toggle." + (v ? "toggle" : "hold"))))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.toggle_sneak"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.toggle_sneak.tooltip")))
                        .binding(def.toggleSneak, () -> config.toggleSneak, v -> config.toggleSneak = v)
                        .controller(opt -> BooleanControllerBuilder.create(opt).formatValue(v -> Component.translatable("controlify.gui.format.hold_toggle." + (v ? "toggle" : "hold"))))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.auto_jump"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.auto_jump.tooltip")))
                        .binding(def.autoJump, () -> config.autoJump, v -> config.autoJump = v)
                        .controller(BooleanControllerBuilder::create)
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.show_ingame_guide"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.show_ingame_guide.tooltip")))
                        .binding(def.showIngameGuide, () -> config.showIngameGuide, v -> config.showIngameGuide = v)
                        .controller(TickBoxControllerBuilder::create)
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.show_screen_guide"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.show_screen_guide.tooltip")))
                        .binding(def.showScreenGuide, () -> config.showScreenGuide, v -> config.showScreenGuide = v)
                        .controller(TickBoxControllerBuilder::create)
                        .build())
                .option(Option.<Float>createBuilder()
                        .name(Component.translatable("controlify.gui.vmouse_sensitivity"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.vmouse_sensitivity.tooltip")))
                        .binding(def.virtualMouseSensitivity, () -> config.virtualMouseSensitivity, v -> config.virtualMouseSensitivity = v)
                        .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0.1f, 2f).step(0.05f).formatValue(percentFormatter))
                        .build())
                .option(Option.<Float>createBuilder()
                        .name(Component.translatable("controlify.gui.chat_screen_offset"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.chat_screen_offset.tooltip")))
                        .binding(def.chatKeyboardHeight, () -> config.chatKeyboardHeight, v -> config.chatKeyboardHeight = v)
                        .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0f, 0.8f).step(0.1f).formatValue(percentFormatter))
                        .build())
                .option(Option.<Boolean>createBuilder()
                        .name(Component.translatable("controlify.gui.reduce_aiming_sensitivity"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.reduce_aiming_sensitivity.tooltip")))
                        .binding(def.reduceAimingSensitivity, () -> config.reduceAimingSensitivity, v -> config.reduceAimingSensitivity = v)
                        .controller(TickBoxControllerBuilder::create)
                        .build());

        if (controller instanceof GamepadController gamepad) {
            var gamepadConfig = gamepad.config();
            var defaultGamepadConfig = gamepad.defaultConfig();

            basicGroup.option(Option.<BuiltinGamepadTheme>createBuilder()
                    .name(Component.translatable("controlify.gui.controller_theme"))
                    .description(OptionDescription.of(Component.translatable("controlify.gui.controller_theme.tooltip")))
                    .binding(defaultGamepadConfig.theme, () -> gamepadConfig.theme, v -> gamepadConfig.theme = v)
                    .controller(opt -> EnumControllerBuilder.create(opt).enumClass(BuiltinGamepadTheme.class))
                    .build());
        }

        basicGroup
                .option(Option.<String>createBuilder()
                        .name(Component.translatable("controlify.gui.custom_name"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.custom_name.tooltip")))
                        .binding(def.customName == null ? "" : def.customName, () -> config.customName == null ? "" : config.customName, v -> config.customName = (v.equals("") ? null : v))
                        .controller(StringControllerBuilder::create)
                        .build());
        category.group(basicGroup.build());

        category.group(makeVibrationGroup(globalVibrationOption, controller));

        category.group(makeGyroGroup(controller));

        var advancedGroup = OptionGroup.createBuilder()
                .name(Component.translatable("controlify.gui.group.advanced"))
                .description(OptionDescription.of(Component.translatable("controlify.gui.group.advanced.tooltip")));

        addDeadzoneOptions(controller, advancedGroup);

        advancedGroup
                .option(ButtonOption.createBuilder()
                        .name(Component.translatable("controlify.gui.auto_calibration"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.auto_calibration.tooltip")))
                        .action((screen, button) -> Minecraft.getInstance().setScreen(new ControllerDeadzoneCalibrationScreen(controller, screen)))
                        .build())
                .option(Option.<Float>createBuilder()
                        .name(Component.translatable("controlify.gui.button_activation_threshold"))
                        .description(OptionDescription.of(Component.translatable("controlify.gui.button_activation_threshold.tooltip")))
                        .binding(def.buttonActivationThreshold, () -> config.buttonActivationThreshold, v -> config.buttonActivationThreshold = v)
                        .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0, 1).step(0.05f).formatValue(v -> Component.literal(String.format("%.0f%%", v*100))))
                        .build());

        category.group(advancedGroup.build());

        var controlsGroup = OptionGroup.createBuilder()
                .name(Component.translatable("controlify.gui.group.controls"));
        List<OptionBindPair> optionBinds = new ArrayList<>();
        groupBindings(controller.bindings().registry().values()).forEach((categoryName, bindGroup) -> {
            controlsGroup.option(LabelOption.create(categoryName));
            controlsGroup.options(bindGroup.stream().map(binding -> {
                Option.Builder<?> option = binding.startYACLOption()
                        .listener((opt, val) -> updateConflictingBinds(optionBinds));

                Option<?> built = option.build();
                optionBinds.add(new OptionBindPair(built, binding));
                return built;
            }).toList());
        });
        updateConflictingBinds(optionBinds);

        category.group(controlsGroup.build());

        return category.build();
    }

    private static void updateConflictingBinds(List<OptionBindPair> all) {
        all.forEach(pair -> ((AbstractBindController<?>) pair.option().controller()).setConflicting(false));

        for (OptionBindPair opt : all) {
            var ctxs = BindContext.flatten(opt.binding().contexts());

            List<OptionBindPair> conflicting = all.stream()
                    .filter(pair -> pair.binding() != opt.binding())
                    .filter(pair -> {
                        boolean contextsMatch = BindContext.flatten(pair.binding().contexts())
                                .stream()
                                .anyMatch(ctxs::contains);
                        boolean bindMatches = pair.option().pendingValue().equals(opt.option().pendingValue());
                        boolean bindIsNotEmpty = !(pair.option().pendingValue() instanceof EmptyBind<?>);
                        return contextsMatch && bindMatches && bindIsNotEmpty;
                    }).toList();

            conflicting.forEach(conflict -> ((AbstractBindController<?>) conflict.option().controller()).setConflicting(true));
        }
    }

    private static OptionGroup makeVibrationGroup(Option<Boolean> globalVibrationOption, Controller<?, ?> controller) {
        boolean canRumble = controller.supportsRumble();
        var config = controller.config();
        var def = controller.defaultConfig();

        var vibrationGroup = OptionGroup.createBuilder()
                .name(Component.translatable("controlify.gui.group.vibration"))
                .description(OptionDescription.createBuilder()
                        .text(Component.translatable("controlify.gui.group.vibration.tooltip"))
                        .text(canRumble ? Component.empty() : Component.translatable("controlify.gui.allow_vibrations.not_available").withStyle(ChatFormatting.RED))
                        .build());
        List<Option<Float>> strengthOptions = new ArrayList<>();
        Option<Boolean> allowVibrationOption;
        vibrationGroup.option(allowVibrationOption = Option.<Boolean>createBuilder()
                .name(Component.translatable("controlify.gui.allow_vibrations"))
                .description(OptionDescription.createBuilder()
                        .text(Component.translatable("controlify.gui.allow_vibrations.tooltip"))
                        .text(canRumble ? Component.empty() : Component.translatable("controlify.gui.allow_vibrations.not_available").withStyle(ChatFormatting.RED))
                        .build())
                .binding(globalVibrationOption.pendingValue(), () -> config.allowVibrations && globalVibrationOption.pendingValue(), v -> config.allowVibrations = v)
                .available(globalVibrationOption.pendingValue() && canRumble)
                .listener((opt, allowVibration) -> strengthOptions.forEach(so -> so.setAvailable(allowVibration)))
                .controller(TickBoxControllerBuilder::create)
                .build());
        for (RumbleSource source : RumbleSource.values()) {
            var option = Option.<Float>createBuilder()
                    .name(Component.translatable("controlify.vibration_strength." + source.id().getNamespace() + "." + source.id().getPath()))
                    .description(OptionDescription.createBuilder()
                            .text(Component.translatable("controlify.vibration_strength." + source.id().getNamespace() + "." + source.id().getPath() + ".tooltip"))
                            .text(canRumble ? Component.empty() : Component.translatable("controlify.gui.allow_vibrations.not_available").withStyle(ChatFormatting.RED))
                            .build())
                    .binding(
                            def.getRumbleStrength(source),
                            () -> config.getRumbleStrength(source),
                            v -> config.setRumbleStrength(source, v)
                    )
                    .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0f, 2f).step(0.05f).formatValue(percentOrOffFormatter))
                    .available(allowVibrationOption.pendingValue() && canRumble)
                    .build();
            strengthOptions.add(option);
            vibrationGroup.option(option);
        }
        vibrationGroup.option(ButtonOption.createBuilder()
                .name(Component.translatable("controlify.gui.test_vibration"))
                .description(OptionDescription.of(Component.translatable("controlify.gui.test_vibration.tooltip")))
                .action((s, btn) -> {
                    controller.rumbleManager().play(
                            RumbleSource.MASTER,
                            BasicRumbleEffect.byTime(t -> new RumbleState(0f, t), 20)
                                    .join(BasicRumbleEffect.byTime(t -> new RumbleState(0f, 1 - t), 20))
                                    .repeat(3)
                                    .join(BasicRumbleEffect.constant(1f, 0f, 5)
                                            .join(BasicRumbleEffect.constant(0f, 1f, 5))
                                            .repeat(10)
                                    )
                                    .earlyFinish(BasicRumbleEffect.finishOnScreenChange())
                    );
                })
                .build());

        return vibrationGroup.build();
    }

    private static OptionGroup makeGyroGroup(Controller<?, ?> controller) {
        GamepadController gamepad = (controller instanceof GamepadController) ? (GamepadController) controller : null;
        boolean hasGyro = gamepad != null && gamepad.hasGyro();

        var gpCfg = gamepad != null ? gamepad.config() : null;
        var gpCfgDef = gamepad != null ? gamepad.defaultConfig() : null;

        Component noGyroTooltip = Component.translatable("controlify.gui.group.gyro.no_gyro.tooltip").withStyle(ChatFormatting.RED);

        Option<Float> gyroSensitivity;
        List<Option<?>> gyroOptions = new ArrayList<>();
        var gyroGroup = OptionGroup.createBuilder()
                .name(Component.translatable("controlify.gui.group.gyro"))
                .description(OptionDescription.createBuilder()
                        .text(Component.translatable("controlify.gui.group.gyro.tooltip"))
                        .text(hasGyro ? Component.empty() : noGyroTooltip)
                        .build())
                .option(gyroSensitivity = Option.<Float>createBuilder()
                        .name(Component.translatable("controlify.gui.gyro_look_sensitivity"))
                        .description(OptionDescription.createBuilder()
                                .text(Component.translatable("controlify.gui.gyro_look_sensitivity.tooltip"))
                                .text(hasGyro ? Component.empty() : noGyroTooltip)
                                .build())
                        .available(hasGyro)
                        .binding(hasGyro ? gpCfgDef.gyroLookSensitivity : 0, () -> hasGyro ? gpCfg.gyroLookSensitivity : 0, v -> gpCfg.gyroLookSensitivity = v)
                        .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0f, 1f).step(0.05f).formatValue(percentOrOffFormatter))
                        .listener((opt, sensitivity) -> gyroOptions.forEach(o -> {
                            o.setAvailable(sensitivity > 0);
                            o.requestSetDefault();
                        }))
                        .build())
                .option(Util.make(() -> {
                    var opt = Option.<Boolean>createBuilder()
                            .name(Component.translatable("controlify.gui.gyro_requires_button"))
                            .description(OptionDescription.createBuilder()
                                    .text(Component.translatable("controlify.gui.gyro_requires_button.tooltip"))
                                    .text(hasGyro ? Component.empty() : noGyroTooltip)
                                    .build())
                            .available(hasGyro)
                            .binding(hasGyro ? gpCfgDef.gyroRequiresButton : false, () -> hasGyro ? gpCfg.gyroRequiresButton : false, v -> gpCfg.gyroRequiresButton = v)
                            .controller(TickBoxControllerBuilder::create)
                            .available(gyroSensitivity.pendingValue() > 0)
                            .build();
                    gyroOptions.add(opt);
                    return opt;
                }))
                .option(Util.make(() -> {
                    var opt = Option.<Boolean>createBuilder()
                            .name(Component.translatable("controlify.gui.flick_stick"))
                            .description(OptionDescription.createBuilder()
                                    .text(Component.translatable("controlify.gui.flick_stick.tooltip"))
                                    .text(hasGyro ? Component.empty() : noGyroTooltip)
                                    .build())
                            .available(hasGyro)
                            .binding(hasGyro ? gpCfgDef.flickStick : false, () -> hasGyro ? gpCfg.flickStick : false, v -> gpCfg.flickStick = v)
                            .controller(TickBoxControllerBuilder::create)
                            .available(gyroSensitivity.pendingValue() > 0)
                            .build();
                    gyroOptions.add(opt);
                    return opt;
                }));

        return gyroGroup.build();
    }

    private static void addDeadzoneOptions(Controller<?, ?> controller, OptionGroup.Builder group) {
        if (controller instanceof GamepadController gamepad) {
            var gpCfg = gamepad.config();
            var gpCfgDef = gamepad.defaultConfig();
            group
                    .option(Option.<Float>createBuilder()
                            .name(Component.translatable("controlify.gui.axis_deadzone", Component.translatable("controlify.gui.left_stick")))
                            .description(OptionDescription.createBuilder()
                                    .text(Component.translatable("controlify.gui.axis_deadzone.tooltip", Component.translatable("controlify.gui.left_stick")))
                                    .text(Component.translatable("controlify.gui.stickdrift_warning").withStyle(ChatFormatting.RED))
                                    .build())
                            .binding(
                                    Math.max(gpCfgDef.leftStickDeadzoneX, gpCfgDef.leftStickDeadzoneY),
                                    () -> Math.max(gpCfg.leftStickDeadzoneX, gpCfgDef.leftStickDeadzoneY),
                                    v -> gpCfg.leftStickDeadzoneX = gpCfg.leftStickDeadzoneY = v
                            )
                            .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0, 1).step(0.01f).formatValue(v -> Component.literal(String.format("%.0f%%", v*100))))
                            .build())
                    .option(Option.<Float>createBuilder()
                            .name(Component.translatable("controlify.gui.axis_deadzone", Component.translatable("controlify.gui.right_stick")))
                            .description(OptionDescription.createBuilder()
                                    .text(Component.translatable("controlify.gui.axis_deadzone.tooltip", Component.translatable("controlify.gui.right_stick")))
                                    .text(Component.translatable("controlify.gui.stickdrift_warning").withStyle(ChatFormatting.RED))
                                    .build())
                            .binding(
                                    Math.max(gpCfgDef.rightStickDeadzoneX, gpCfgDef.rightStickDeadzoneY),
                                    () -> Math.max(gpCfg.rightStickDeadzoneX, gpCfgDef.rightStickDeadzoneY),
                                    v -> gpCfg.rightStickDeadzoneX = gpCfg.rightStickDeadzoneY = v
                            )
                            .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0, 1).step(0.01f).formatValue(v -> Component.literal(String.format("%.0f%%", v*100))))
                            .build());
        } else if (controller instanceof SingleJoystickController joystick) {
            JoystickMapping.Axis[] axes = joystick.mapping().axes();
            Collection<Integer> deadzoneAxes = IntStream.range(0, axes.length)
                    .filter(i -> axes[i].requiresDeadzone())
                    .boxed()
                    .collect(Collectors.toMap(
                            i -> axes[i].identifier(),
                            i -> i,
                            (x, y) -> x,
                            LinkedHashMap::new
                    ))
                    .values();
            var jsCfg = joystick.config();
            var jsCfgDef = joystick.defaultConfig();

            for (int i : deadzoneAxes) {
                var axis = axes[i];

                group.option(Option.<Float>createBuilder()
                        .name(Component.translatable("controlify.gui.joystick_axis_deadzone", axis.name()))
                        .description(OptionDescription.createBuilder()
                                .text(Component.translatable("controlify.gui.joystick_axis_deadzone.tooltip", axis.name()))
                                .text(Component.translatable("controlify.gui.stickdrift_warning").withStyle(ChatFormatting.RED))
                                .build())
                        .binding(jsCfgDef.getDeadzone(i), () -> jsCfg.getDeadzone(i), v -> jsCfg.setDeadzone(i, v))
                        .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0, 1).step(0.01f).formatValue(v -> Component.literal(String.format("%.0f%%", v*100))))
                        .build());
            }
        }
    }

    private static Map<Component, List<ControllerBinding>> groupBindings(Collection<ControllerBinding> bindings) {
        return bindings.stream()
                .collect(Collectors.groupingBy(ControllerBinding::category, LinkedHashMap::new, Collectors.toList()));
    }

    private record OptionBindPair(Option<?> option, ControllerBinding binding) {
    }
}
