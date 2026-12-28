package ua.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Настройки, которые убирают тряску и искажения экрана. */
final class Clean {
    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.world == null) return;
            if (Extras.flag("noBob")) mc.options.getBobView().setValue(false);
            if (Extras.flag("noNausea")) mc.options.getDistortionEffectScale().setValue(0.0);
        });
    }
}
