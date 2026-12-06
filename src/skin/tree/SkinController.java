// SPDX-License-Identifier: Apache-2.0
package skin.tree;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import me.jxl.kiosk.plugins.KsTheme;
import me.jxl.kiosk.plugins.OverlayFactory;
import me.jxl.kiosk.plugins.OverlaySpec;
import me.jxl.kiosk.plugins.PluginHost;

/**
 * Follows Kiosk Satellite's voice turn and shows the skin while it is picked. Only the skin choice is followed
 * from the start. The turn's events are followed once the skin is picked, so the plugin costs nothing while
 * another skin draws the turn. Everything the view reads is volatile, because events arrive on a worker thread
 * and the view draws on the main thread.
 */
final class SkinController {
    static final String KEY = "neuraltree";
    private static final String[] EVENTS = {"voice.overlay", "voice.state", "voice.level", "voice.text", "voice.appearance"};
    private static final int DOCK_INSET = 24;

    private PluginHost host;
    private int generation;
    private boolean selected;
    private boolean skinHeard;
    private boolean stateHeard;
    private boolean appearanceHeard;
    private boolean following;
    private String overlay = "hidden";
    private String drawn;
    private String speakerEntity = "";
    private String followedEntity = "";

    /** Read by the views. */
    volatile String state = "idle";
    volatile float level;
    volatile String command = "";
    volatile String answer = "";
    volatile List<String> tools = Collections.emptyList();
    volatile String theme = "auto";
    volatile Float background;
    volatile float textScale = 1;
    volatile boolean reactive = true;
    /** The recognised speaker's name as Home Assistant reports it, or empty for nobody known. */
    volatile String speaker = "";
    volatile String guestLabel = "Guest";
    /** The speakers an owl and a raven come to the tree for. */
    volatile String owlFor = "";
    volatile String ravenFor = "";
    volatile boolean showSpeaker = true;
    volatile boolean showTools = true;
    volatile boolean solidBackdrop = true;
    /** Every strand of the tree its own colour, rather than shades of the speaker's. */
    volatile boolean spectrum;
    /** Seasonal touches are showing: snowfall, coloured lights and a star. */
    volatile boolean festive;
    private String season = "Auto";

    /** The showing view. Touched on the main thread only. */
    private SkinView view;

    synchronized void start(PluginHost host) {
        this.host = host;
        final int current = ++generation;
        try {
            host.subscribe("voice.skin");
        } catch (IllegalArgumentException | UnsupportedOperationException olderHost) {
            return;     // a Kiosk Satellite without voice skins never lists this one
        }
        try {
            host.executeCommand("getVoiceState", Collections.<String, Object>emptyMap(), (ok, data, error) -> {
                synchronized (SkinController.this) {
                    if (current != generation || !ok || !(data instanceof Map)) return;
                    Map<?, ?> read = (Map<?, ?>) data;
                    if (!skinHeard) selected = Boolean.TRUE.equals(read.get("skinSelected"));
                    if ("hidden".equals(overlay) && read.get("overlay") instanceof String) overlay = (String) read.get("overlay");
                    if (!stateHeard && read.get("state") instanceof String) state = (String) read.get("state");
                    follow();
                    update();
                }
            });
        } catch (UnsupportedOperationException olderHost) {
            // the voice.skin event alone still brings the skin up
        }
    }

    synchronized void configure(Map<String, Object> settings) {
        if (settings == null) return;
        speakerEntity = text(settings.get("speakerEntity"), "");
        guestLabel = text(settings.get("guestLabel"), "Guest");
        owlFor = text(settings.get("owlFor"), "");
        ravenFor = text(settings.get("ravenFor"), "");
        showSpeaker = !Boolean.FALSE.equals(settings.get("showSpeaker"));
        showTools = !Boolean.FALSE.equals(settings.get("showTools"));
        solidBackdrop = !Boolean.FALSE.equals(settings.get("solidBackdrop"));
        spectrum = "Spectrum".equals(text(settings.get("colours"), "Speaker"));
        season = text(settings.get("season"), "Auto");
        festive = inSeason();
        followSpeaker();
        refreshView();
        final SkinView current = view;
        if (current != null) current.post(current::restyleSafely);
    }

    /** Christmas runs from the 25th of November to the 1st of January when left on Auto. */
    private boolean inSeason() {
        if ("Christmas".equals(season)) return true;
        if (!"Auto".equals(season)) return false;
        Calendar today = Calendar.getInstance();
        int month = today.get(Calendar.MONTH), day = today.get(Calendar.DAY_OF_MONTH);
        return month == Calendar.DECEMBER || (month == Calendar.NOVEMBER && day >= 25) || (month == Calendar.JANUARY && day == 1);
    }

    private static String text(Object value, String fallback) {
        return value instanceof String ? ((String) value).trim() : fallback;
    }

    /** Follow the turn while the skin is picked, and let it go when another skin is. */
    private void follow() {
        if (host == null || selected == following) return;
        following = selected;
        final int current = generation;
        for (String event : EVENTS) {
            try {
                if (following) host.subscribe(event);
                else host.unsubscribe(event);
            } catch (IllegalArgumentException | UnsupportedOperationException olderHost) {
                // an event this Kiosk Satellite does not have
            }
        }
        followSpeaker();
        if (!following) return;
        try {
            host.executeCommand("getVoiceAppearance", Collections.<String, Object>emptyMap(), (ok, data, error) -> {
                synchronized (SkinController.this) {
                    if (current == generation && ok && data instanceof Map && !appearanceHeard) appearance((Map<?, ?>) data);
                }
            });
            host.executeCommand("getVoiceText", Collections.<String, Object>emptyMap(), (ok, data, error) -> {
                synchronized (SkinController.this) {
                    if (current == generation && ok && data instanceof Map && command.isEmpty() && answer.isEmpty()) words((Map<?, ?>) data);
                }
            });
        } catch (UnsupportedOperationException olderHost) {
            // events alone still bring the skin up
        }
    }

    /** The sensor that names the recognised speaker is followed only while the skin is picked. */
    private void followSpeaker() {
        if (host == null) return;
        String want = following && speakerEntity.matches("[a-z0-9_]+\\.[a-z0-9_]+") ? speakerEntity : "";
        if (want.equals(followedEntity)) return;
        try {
            if (!followedEntity.isEmpty()) host.unsubscribe("ha.entity." + followedEntity);
            if (!want.isEmpty()) host.subscribe("ha.entity." + want);
            followedEntity = want;
        } catch (IllegalArgumentException | UnsupportedOperationException unavailable) {
            followedEntity = "";
        }
        if (want.isEmpty()) speaker = "";
    }

    synchronized void onEvent(String event, Map<String, Object> payload) {
        if (host == null || event == null || payload == null) return;
        if ("ks.voice.skin".equals(event)) {
            selected = Boolean.TRUE.equals(payload.get("selected"));
            skinHeard = true;
            follow();
        } else if ("ks.voice.overlay".equals(event)) {
            overlay = String.valueOf(payload.get("overlay"));
        } else if ("ks.voice.state".equals(event)) {
            stateHeard = true;
            state = payload.get("state") instanceof String ? (String) payload.get("state") : "idle";
            refreshView();      // the docked card names what the assistant is doing
            return;
        } else if ("ks.voice.level".equals(event)) {
            Object value = payload.get("level");
            level = value instanceof Number ? ((Number) value).floatValue() : 0;
            return;
        } else if ("ks.voice.text".equals(event)) {
            words(payload);
            return;
        } else if ("ks.voice.appearance".equals(event)) {
            appearanceHeard = true;
            appearance(payload);
            return;
        } else if (!followedEntity.isEmpty() && ("ks.ha.entity." + followedEntity).equals(event)) {
            speaker = speakerName(payload.get("state"));
            refreshView();
            return;
        } else {
            return;
        }
        update();
        note();
    }

    /** A sensor that reads unknown, unavailable, none or guest means nobody was recognised. */
    private static String speakerName(Object value) {
        if (!(value instanceof String)) return "";
        String name = ((String) value).trim();
        String lower = name.toLowerCase(Locale.ROOT);
        if (name.isEmpty() || name.length() > 40 || lower.equals("unknown") || lower.equals("unavailable")
                || lower.equals("none") || lower.equals("guest") || lower.equals("unrecognised") || lower.equals("unrecognized")) return "";
        return name;
    }

    private void appearance(Map<?, ?> settings) {
        theme = settings.get("theme") instanceof String ? (String) settings.get("theme") : "auto";
        background = settings.get("background") instanceof Number ? Float.valueOf(((Number) settings.get("background")).floatValue()) : null;
        textScale = settings.get("textScale") instanceof Number ? ((Number) settings.get("textScale")).floatValue() : 1;
        reactive = !Boolean.FALSE.equals(settings.get("reactive"));
        final SkinView current = view;
        if (current != null) current.post(current::restyleSafely);
    }

    private void words(Map<?, ?> text) {
        command = text.get("command") instanceof String ? (String) text.get("command") : "";
        answer = text.get("answer") instanceof String ? (String) text.get("answer") : "";
        List<String> lines = new ArrayList<>();
        if (text.get("tools") instanceof List) {
            for (Object line : (List<?>) text.get("tools")) {
                if (line != null && lines.size() < 4) lines.add(String.valueOf(line));
            }
        }
        tools = lines;
        refreshView();
    }

    private void refreshView() {
        final SkinView current = view;
        if (current != null) current.post(current::refreshSafely);
    }

    /** Shows the skin while it is picked and the overlay is up, in the look that matches it. */
    private void update() {
        String want = selected && ("full".equals(overlay) || "docked".equals(overlay)) ? overlay : null;
        if (want == null ? drawn == null : want.equals(drawn)) return;
        drawn = want;
        festive = inSeason();
        if (want == null) {
            host.hideOverlay(KEY);
            level = 0;
        } else if ("full".equals(want)) {
            OverlaySpec spec = OverlaySpec.fullScreen().onTop(true).touchable(false).closeOnBack(false);
            host.showOverlay(KEY, animated(spec, OverlaySpec.FADE, 300), new Factory(false));
        } else {
            OverlaySpec spec = OverlaySpec.at(OverlaySpec.BOTTOM).inset(DOCK_INSET).onTop(true).touchable(false).closeOnBack(false);
            host.showOverlay(KEY, animated(spec, OverlaySpec.SLIDE, 250), new Factory(true));
        }
        note();
    }

    /** OverlaySpec comes from Kiosk Satellite at runtime, and an older one has no transitions. */
    private static OverlaySpec animated(OverlaySpec spec, String transition, int ms) {
        try {
            return spec.enter(transition).exit(transition).transitionDuration(ms);
        } catch (LinkageError olderHost) {
            return spec;
        }
    }

    /** One line on the plugin's page saying what the skin believes, so a problem can be read off the kiosk. */
    private void note() {
        if (host == null) return;
        try {
            host.status("Picked for the assistant on screen: " + (selected ? "yes" : "no") + ". Overlay: " + overlay
                    + ". Drawing: " + (drawn == null ? "nothing" : drawn) + ". Voice: " + state + ".", false);
        } catch (RuntimeException | LinkageError unavailable) {
            // a status line is only a convenience
        }
    }

    /** A drawing or layout fault, reported on the plugin's page. The view stops drawing and the app carries on. */
    void fault(String where, Throwable problem) {
        final PluginHost current;
        synchronized (this) { current = host; }
        if (current == null) return;
        try {
            StackTraceElement[] trace = problem.getStackTrace();
            String at = trace != null && trace.length > 0 ? " at " + trace[0].getFileName() + ":" + trace[0].getLineNumber() : "";
            current.status("Fault in " + where + ": " + problem + at, true);
            current.log("Neural Tree skin fault in " + where + ": " + problem + at);
        } catch (RuntimeException | LinkageError unavailable) {
            // nothing more can be done
        }
    }

    synchronized void stop() {
        host = null;
        generation++;
        selected = skinHeard = stateHeard = appearanceHeard = following = false;
        overlay = "hidden";
        drawn = null;
        followedEntity = "";
        state = "idle";
        level = 0;
        command = answer = speaker = "";
        tools = Collections.emptyList();
        theme = "auto";
        background = null;
        textScale = 1;
        reactive = true;
    }

    private final class Factory implements OverlayFactory {
        private final boolean docked;

        Factory(boolean docked) { this.docked = docked; }

        @Override public View create(Context context, KsTheme ksTheme) {
            try {
                SkinView skin = new SkinView(context, ksTheme, SkinController.this, docked);
                view = skin;
                return skin;
            } catch (RuntimeException | LinkageError problem) {
                fault("building the " + (docked ? "docked" : "full screen") + " look", problem);
                return new View(context);       // an empty view, so the plugin is not switched off
            }
        }

        @Override public void onThemeChanged(View changed, KsTheme ksTheme) {
            if (!(changed instanceof SkinView)) return;
            try {
                ((SkinView) changed).restyle(ksTheme);
            } catch (RuntimeException | LinkageError problem) {
                fault("restyling", problem);
            }
        }

        @Override public void onDestroy(View destroyed) {
            if (view == destroyed) view = null;
        }
    }
}
