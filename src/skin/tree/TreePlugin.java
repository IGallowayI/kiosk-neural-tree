// SPDX-License-Identifier: Apache-2.0
package skin.tree;

import java.util.Map;
import me.jxl.kiosk.plugins.KioskPlugin;
import me.jxl.kiosk.plugins.PluginHost;

/** A voice skin: a tree of light on one side, the conversation on the other. */
public final class TreePlugin implements KioskPlugin {
    private final SkinController skin = new SkinController();

    @Override
    public synchronized void start(PluginHost host, Map<String, Object> settings) {
        skin.start(host);
        skin.configure(settings);
    }

    @Override
    public synchronized void configure(Map<String, Object> settings) {
        skin.configure(settings);
    }

    @Override
    public void execute(String command, Map<String, Object> arguments) {
        throw new IllegalArgumentException("Unknown command: " + command);
    }

    @Override
    public synchronized void onEvent(String event, Map<String, Object> payload) {
        skin.onEvent(event, payload);
    }

    @Override
    public synchronized void stop() {
        skin.stop();
    }
}
