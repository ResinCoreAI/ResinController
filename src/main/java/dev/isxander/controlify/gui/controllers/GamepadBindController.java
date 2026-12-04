package dev.isxander.controlify.gui.controllers;

import dev.isxander.controlify.bindings.GamepadBind;
import dev.isxander.controlify.bindings.GamepadBinds;
import dev.isxander.controlify.bindings.IBind;
import dev.isxander.controlify.controller.gamepad.GamepadController;
import dev.isxander.controlify.controller.gamepad.GamepadState;
import dev.isxander.controlify.gui.options.Option;

import java.util.Optional;

public class GamepadBindController extends AbstractBindController<GamepadState> {
    public GamepadBindController(Option<IBind<GamepadState>> option, GamepadController controller) {
        super(option, controller);
    }

    @Override
    public Optional<IBind<GamepadState>> getPressedBind() {
        var gamepad = (GamepadController) this.controller;

        for (var bindType : GamepadBinds.values()) {
            GamepadBind bind = bindType.forGamepad(gamepad);
            if (bind.held(gamepad.state()) && !bind.held(gamepad.prevState())) {
                return Optional.of(bind);
            }
        }

        return Optional.empty();
    }
}
