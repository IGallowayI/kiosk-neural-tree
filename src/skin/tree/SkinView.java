// SPDX-License-Identifier: Apache-2.0
package skin.tree;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;
import me.jxl.kiosk.plugins.KsTheme;

/**
 * Full screen: the tree on the left with who is speaking under it, the conversation on the right.
 * Docked: a card with a small tree beside the conversation. On a portrait screen the full look stacks.
 */
final class SkinView extends FrameLayout {
    private static final float DEFAULT_BACKGROUND = 0.94f;

    private final SkinController c;
    private final boolean docked;
    private final Tree emblem;
    private final TextView who;
    private final TextView caption;
    private final TextView said;
    private final TextView answered;
    private final TextView did;
    private final View rule;
    /** Snowfall behind everything in the full screen look. Null when docked. */
    private final Snow snow;
    private final LinearLayout card;
    /** The conversation's panel in the full screen look. Null when docked. */
    private final LinearLayout content;
    private KsTheme ksTheme;

    private static final int NOBODY = 0, OWL = 1, RAVEN = 2;
    private boolean darkNow = true;

    /** The palette in use, read by the tree. */
    private int ink, muted, steel, accent, second, ground;

    SkinView(Context context, KsTheme theme, SkinController controller, boolean docked) {
        super(context);
        this.c = controller;
        this.ksTheme = theme;
        this.docked = docked;
        emblem = new Tree(context);
        who = new TextView(context);
        caption = new TextView(context);
        said = new TextView(context);
        answered = new TextView(context);
        did = new TextView(context);
        rule = new View(context);
        int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
        int screenHeight = context.getResources().getDisplayMetrics().heightPixels;

        if (docked) {
            card = new LinearLayout(context);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            int size = theme.px(76);
            card.addView(emblem, new LinearLayout.LayoutParams(size, size));
            LinearLayout words = new LinearLayout(context);
            words.setOrientation(LinearLayout.VERTICAL);
            said.setMaxLines(1);
            said.setEllipsize(TextUtils.TruncateAt.END);
            answered.setMaxLines(3);
            answered.setEllipsize(TextUtils.TruncateAt.END);
            words.addView(said);
            words.addView(answered);
            LinearLayout.LayoutParams wordsParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            wordsParams.leftMargin = theme.px(16);
            card.addView(words, wordsParams);
            content = null;
            snow = null;
            int width = Math.min(theme.px(600), screenWidth - theme.px(48));
            addView(card, new FrameLayout.LayoutParams(width, FrameLayout.LayoutParams.WRAP_CONTENT));
        } else {
            card = null;
            snow = new Snow(context);
            addView(snow, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            boolean portrait = screenHeight > screenWidth;
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(portrait ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);

            // The character: the tree, then who is speaking and what it is doing.
            LinearLayout character = new LinearLayout(context);
            character.setOrientation(LinearLayout.VERTICAL);
            character.setGravity(Gravity.CENTER);
            int side = portrait ? Math.min(screenWidth, screenHeight) / 2 : Math.min(screenWidth * 36 / 100, screenHeight * 70 / 100);
            character.addView(emblem, new LinearLayout.LayoutParams(side, side));
            who.setGravity(Gravity.CENTER);
            caption.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams whoLine = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            whoLine.topMargin = theme.px(10);
            character.addView(who, whoLine);
            LinearLayout.LayoutParams captionLine = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            captionLine.topMargin = theme.px(4);
            character.addView(caption, captionLine);

            // The content: what was said, the answer as it arrives, and what was done.
            content = new LinearLayout(context);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setGravity(portrait ? Gravity.CENTER_HORIZONTAL : Gravity.CENTER_VERTICAL);
            answered.setMaxLines(portrait ? 7 : 7);
            answered.setEllipsize(TextUtils.TruncateAt.END);
            said.setMaxLines(3);
            said.setEllipsize(TextUtils.TruncateAt.END);
            did.setMaxLines(4);
            did.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams wide = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            content.addView(said, wide);
            LinearLayout.LayoutParams answerLine = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            answerLine.topMargin = theme.px(14);
            content.addView(answered, answerLine);
            LinearLayout.LayoutParams didLine = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            didLine.topMargin = theme.px(18);
            content.addView(did, didLine);

            if (portrait) {
                row.addView(character, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 5));
                LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 6);
                row.addView(content, contentParams);
                rule.setVisibility(GONE);
            } else {
                row.addView(character, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 42));
                LinearLayout.LayoutParams ruleParams = new LinearLayout.LayoutParams(Math.max(1, theme.px(1)), screenHeight * 44 / 100);
                row.addView(rule, ruleParams);
                LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 58);
                contentParams.leftMargin = theme.px(28);
                row.addView(content, contentParams);
            }
            int inside = theme.px(28);
            content.setPadding(inside, inside, inside, inside);
            int pad = theme.px(24);
            row.setPadding(pad, pad, theme.px(36), pad);
            addView(row, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }
        restyle();
        refresh();
    }

    void restyle(KsTheme next) {
        ksTheme = next;
        restyle();
    }

    /** Posted from the worker thread. A fault here would end the app, so it is caught and reported. */
    void restyleSafely() {
        try {
            restyle();
        } catch (RuntimeException | LinkageError problem) {
            c.fault("restyling", problem);
        }
    }

    void refreshSafely() {
        try {
            refresh();
        } catch (RuntimeException | LinkageError problem) {
            c.fault("showing the words", problem);
        }
    }

    /** Which bird comes for the speaker. Nobody is known until the request has been heard. */
    private int birdFor() {
        String name = c.speaker;
        if (name.isEmpty() || c.command.isEmpty()) return NOBODY;
        if (!c.owlFor.isEmpty() && name.equalsIgnoreCase(c.owlFor)) return OWL;
        if (!c.ravenFor.isEmpty() && name.equalsIgnoreCase(c.ravenFor)) return RAVEN;
        return NOBODY;
    }

    /** Warm for the owl's person, cool cyan for anyone else recognised and grey for a guest. */
    private int accentFor(boolean dark) {
        String name = c.speaker;
        if (name.isEmpty()) return dark ? 0xFF9AA6B6 : 0xFF6E7A8C;
        if (!c.owlFor.isEmpty() && name.equalsIgnoreCase(c.owlFor)) return dark ? 0xFFE6B98A : 0xFFB5733A;
        return dark ? 0xFF4FD1E8 : 0xFF0E86A8;
    }

    /** Theme picks the palette, Background the backdrop's opacity, Text size scales every line. */
    void restyle() {
        boolean dark = "dark".equals(c.theme) || (!"light".equals(c.theme) && ksTheme.isDark());
        darkNow = dark;
        int backdrop = dark ? 0xFF0A111E : 0xFFF2F5F9;
        ground = backdrop;
        ink = dark ? 0xFFE9EEF5 : 0xFF17202E;
        muted = dark ? 0xFF9AA8BC : 0xFF465164;
        steel = dark ? 0xFF6F8FB8 : 0xFF3F648F;
        accent = accentFor(dark);
        second = dark ? 0xFFB388F5 : 0xFF7A4FD0;
        float scale = c.textScale;
        if (docked) {
            GradientDrawable bubble = new GradientDrawable();
            bubble.setColor(dark ? 0xFF121B2B : 0xFFFFFFFF);
            bubble.setCornerRadius(ksTheme.px(ksTheme.radiusCard()));
            bubble.setStroke(Math.max(1, ksTheme.px(1)), dark ? 0x33FFFFFF : 0x1F000000);
            card.setBackground(bubble);
            int pad = ksTheme.px(14);
            card.setPadding(pad, pad, ksTheme.px(20), pad);
            ksTheme.styleText(said, 14 * scale, 400, "onSurfaceVariant");
            ksTheme.styleText(answered, 18 * scale, 500, "onSurface");
        } else {
            float opacity = c.background != null ? c.background.floatValue() : DEFAULT_BACKGROUND;
            if (c.solidBackdrop) opacity = Math.max(opacity, DEFAULT_BACKGROUND);
            setBackgroundColor(alpha(backdrop, opacity));
            ksTheme.styleText(who, 28 * scale, 500, "onSurface");
            ksTheme.styleText(caption, 16 * scale, 500, "onSurfaceVariant");
            ksTheme.styleText(said, 22 * scale, 400, "onSurfaceVariant");
            ksTheme.styleText(answered, 38 * scale, 500, "onSurface");
            ksTheme.styleText(did, 17 * scale, 400, "onSurfaceVariant");
            who.setTextColor(accent);
            caption.setTextColor(muted);
            caption.setTypeface(Typeface.MONOSPACE);
            caption.setLetterSpacing(0.22f);
            did.setTextColor(muted);
            did.setLineSpacing(ksTheme.px(4), 1f);
            answered.setLineSpacing(ksTheme.px(4), 1f);
            rule.setBackgroundColor(dark ? 0x26FFFFFF : 0x1F000000);
            // A panel of the skin's own ground behind the words, so they read whatever shows through the backdrop.
            GradientDrawable panel = new GradientDrawable();
            panel.setColor(alpha(backdrop, 0.86f));
            panel.setCornerRadius(ksTheme.px(ksTheme.radiusCard()));
            content.setBackground(panel);
        }
        said.setTextColor(muted);
        answered.setTextColor(ink);
        emblem.invalidate();
        if (snow != null) snow.invalidate();
    }

    /** New words, a new speaker or a changed setting. */
    void refresh() {
        String command = c.command;
        String answer = c.answer;
        List<String> tools = c.tools;
        String lastTool = tools.isEmpty() ? "" : tools.get(tools.size() - 1);
        said.setText(command.isEmpty() ? "" : "“" + command + "”");
        said.setVisibility(command.isEmpty() ? GONE : VISIBLE);
        emblem.call(birdFor());
        int before = accent;
        accent = accentFor(darkNow);
        if (docked) {
            // Before there are words, the card says what the assistant is doing, so it is never an empty box.
            String state = c.state;
            String doing = "listening".equals(state) ? "Listening…" : "processing".equals(state) ? "One moment…" : "";
            boolean words = !answer.isEmpty() || !lastTool.isEmpty();
            answered.setText(!answer.isEmpty() ? answer : !lastTool.isEmpty() ? lastTool : doing);
            answered.setTextColor(words ? ink : muted);
            answered.setVisibility(words || !doing.isEmpty() ? VISIBLE : GONE);
            return;
        }
        answered.setText(answer);
        answered.setVisibility(answer.isEmpty() ? GONE : VISIBLE);
        StringBuilder lines = new StringBuilder();
        if (c.showTools) {
            for (String line : tools) {
                if (lines.length() > 0) lines.append('\n');
                lines.append("•  ").append(line);
            }
        }
        did.setText(lines.toString());
        did.setVisibility(lines.length() == 0 ? GONE : VISIBLE);
        // Who is speaking is only known once the request has been heard, so the name waits for words.
        boolean known = c.showSpeaker && !command.isEmpty();
        who.setText(known ? (c.speaker.isEmpty() ? c.guestLabel : c.speaker) : "");
        who.setVisibility(known ? VISIBLE : INVISIBLE);
        if (accent != before) who.setTextColor(accent);
    }

    /** The Christmas colours: a red, a green and a gold that sit well on both grounds. */
    private static final int[] FESTIVE = {0xFFE2574C, 0xFF4CAF7A, 0xFFE8B94A};
    private static final int GOLD = 0xFFE8B94A;

    private static int alpha(int color, float a) {
        return Color.argb(Math.round(255 * Math.max(0, Math.min(1, a))), Color.red(color), Color.green(color), Color.blue(color));
    }

    /** A colour part of the way from one to another. */
    private static int mix(int from, int to, float t) {
        float k = Math.max(0, Math.min(1, t));
        return Color.argb(255, Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * k),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * k),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * k));
    }

    /**
     * The tree: a trunk and branches of links and nodes, grown once from a fixed seed so it is the same tree every
     * time. A strand of light hangs from every leaf and motes drift up around it. Synapses fire along its branches, a few at rest and a storm of them while the assistant thinks. Your
     * voice lights it from the leaves down and the answer from the roots up. A bird can fly in and
     * perch on the low branch for a speaker you choose. Nothing jumps: every value eases toward its target.
     */
    private final class Tree extends View {
        private static final int MAX = 160;
        /** Lengths are in units of the tree's reach. The base of the trunk is the origin and up is negative. */
        private static final float TRUNK = 0.44f, CROWN_FROM = -0.44f, NEAR = 0.187f, TALL = 1.40f;
        private static final float PERCH_Y = -0.253f, PERCH_TO_X = 0.528f, PERCH_TO_Y = -0.330f, SEAT_X = 0.338f, SEAT_Y = -0.318f;

        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final Path shape = new Path();
        private final float[] fromX = new float[MAX], fromY = new float[MAX], toX = new float[MAX], toY = new float[MAX];
        private final int[] depth = new int[MAX], parent = new int[MAX], leaves = new int[MAX], chain = new int[8];
        private final float[] span = new float[MAX];
        private int leafCount;
        /** How far the firing has run. It only ever moves forward, faster while thinking, so nothing skips. */
        private float flow;
        private float atX, atY;
        private final float[] nodeX = new float[MAX], nodeY = new float[MAX], tipX = new float[MAX], tipY = new float[MAX];
        private final int[] nodeDepth = new int[MAX], webFrom = new int[MAX * 2], webTo = new int[MAX * 2];
        private int links, nodes, tips, webs, top;
        private int seed = 20261129;

        private float lv, listen, think, speak, landed, talk;
        /** The loudest recent level, so a quiet microphone or a quiet voice still lights the tree. */
        private float peak = 0.15f;
        /** The level over the last second or so, newest first. The light in the branches is drawn from it. */
        private final float[] heard = new float[72];
        private float sinceSample;
        private long last;
        private int wanted, bird;
        private String lastCaption = "";
        private boolean broken;
        /** Where the tree stands this frame, and its scale. */
        private float ox, oy, r, thin;
        private long now;

        Tree(Context context) {
            super(context);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            fill.setStyle(Paint.Style.FILL);
            grow(0, 0, (float) (-Math.PI / 2), TRUNK, 5, -1);
            // Roots: a few short links spreading under the trunk.
            float[] roots = {20, 0.154f, 160, 0.154f, 50, 0.11f, 130, 0.11f};
            for (int i = 0; i < roots.length && links < MAX; i += 2) {
                double a = Math.toRadians(roots[i]);
                link(0, 0, roots[i + 1] * (float) Math.cos(a), roots[i + 1] * 0.45f * (float) Math.sin(a), 6, -1);
            }
            // Fine links between neighbouring leaves, so the crown reads as a net.
            for (int i = 0; i < tips; i++) {
                if (tipY[i] > CROWN_FROM) continue;
                int first = -1, next = -1;
                float firstFar = Float.MAX_VALUE, nextFar = Float.MAX_VALUE;
                for (int j = 0; j < tips; j++) {
                    if (j == i || tipY[j] > CROWN_FROM) continue;
                    float far = (float) Math.hypot(tipX[i] - tipX[j], tipY[i] - tipY[j]);
                    if (far < firstFar) {
                        next = first;
                        nextFar = firstFar;
                        first = j;
                        firstFar = far;
                    } else if (far < nextFar) {
                        next = j;
                        nextFar = far;
                    }
                }
                if (first >= 0 && firstFar < NEAR && webs < webFrom.length) { webFrom[webs] = i; webTo[webs++] = first; }
                if (next >= 0 && nextFar < NEAR && webs < webFrom.length) { webFrom[webs] = i; webTo[webs++] = next; }
                if (tipY[i] < tipY[top]) top = i;
            }
        }

        private float chance() {
            seed = (seed * 1103515245 + 12345) & 0x7fffffff;
            return seed / 2147483648f;
        }

        private float between(float low, float high) {
            return low + (high - low) * chance();
        }

        private void link(float x, float y, float x2, float y2, int d, int from) {
            parent[links] = from;
            span[links] = (float) Math.hypot(x2 - x, y2 - y);
            if (d == 0) leaves[leafCount++] = links;
            fromX[links] = x;
            fromY[links] = y;
            toX[links] = x2;
            toY[links] = y2;
            depth[links++] = d;
            if (d == 0 || d == 6) {
                tipX[tips] = x2;
                tipY[tips++] = y2;
            } else {
                nodeX[nodes] = x2;
                nodeY[nodes] = y2;
                nodeDepth[nodes++] = d;
            }
        }

        /** One branch, then two more from its end, and sometimes a short third. */
        private void grow(float x, float y, float angle, float length, int d, int from) {
            if (links >= MAX - 8) return;
            float x2 = x + length * (float) Math.cos(angle), y2 = y + length * (float) Math.sin(angle);
            int self = links;
            link(x, y, x2, y2, d, from);
            if (d == 0) return;
            float spread = (float) Math.toRadians(between(20, 32));
            grow(x2, y2, angle - spread + (float) Math.toRadians(between(-6, 6)), length * between(0.70f, 0.80f), d - 1, self);
            grow(x2, y2, angle + spread + (float) Math.toRadians(between(-6, 6)), length * between(0.70f, 0.80f), d - 1, self);
            if (d >= 3 && chance() < 0.5f) grow(x2, y2, angle + (float) Math.toRadians(between(-8, 8)), length * 0.62f, d - 2, self);
        }

        /** Which bird should be on the branch. Called on the main thread. */
        void call(int which) {
            wanted = which;
        }

        @Override protected void onDraw(Canvas canvas) {
            if (broken) return;
            try {
                paint(canvas);
            } catch (RuntimeException | LinkageError problem) {
                broken = true;          // stop drawing instead of ending the app
                c.fault("drawing the tree", problem);
                return;
            }
            postInvalidateOnAnimation();
        }

        /** The level heard a while ago: 0 is now, 1 is the oldest kept. */
        private float heardAt(float age) {
            float at = Math.max(0, Math.min(1, age)) * (heard.length - 1);
            int low = (int) at;
            int high = Math.min(heard.length - 1, low + 1);
            return heard[low] + (heard[high] - heard[low]) * (at - low);
        }

        /** How far up the tree a point is: 0 at the roots, 1 at the top of the crown. */
        private float height(float y) {
            return Math.max(0, Math.min(1, -y / TALL));
        }

        /** Screen position of a point on the tree. The crown sways a little, the trunk hardly at all. */
        private float sx(float x, float y) {
            float h = height(y);
            return ox + (x + (float) Math.sin(now / 2600.0 + y * 2.0) * 0.022f * h * h) * r;
        }

        private float sy(float y) {
            return oy + y * r;
        }

        /** The voice in the tree at a height. Your voice comes in at the leaves, the answer rises from the roots. */
        private float voiceAt(float h) {
            float in = listen * heardAt((1f - h) * 0.55f), out = speak * heardAt(h * 0.55f);
            return Math.max(in, out);
        }

        private void paint(Canvas canvas) {
            now = SystemClock.uptimeMillis();
            boolean festive = c.festive;
            float dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1000f);
            last = now;
            String state = c.state;
            float ease = Math.min(1, dt * 9);
            // Follow the level closely, measured against the loudest it has recently been.
            float raw = c.reactive ? Math.max(0, Math.min(1, c.level)) : 0;
            peak = Math.max(0.06f, Math.max(raw, peak - dt * 0.10f * peak));
            float loud = raw < 0.015f ? 0 : (float) Math.pow(Math.min(1, raw / peak), 0.8);
            lv += (loud - lv) * Math.min(1, dt * (loud > lv ? 40 : 18));
            // Sixty samples a second, whatever the screen's frame rate, so the light always travels at one speed.
            sinceSample += dt;
            while (sinceSample >= 1f / 60f) {
                sinceSample -= 1f / 60f;
                System.arraycopy(heard, 0, heard, 1, heard.length - 1);
                heard[0] = lv;
            }
            listen += (("listening".equals(state) ? 1 : 0) - listen) * ease;
            think += (("processing".equals(state) ? 1 : 0) - think) * ease;
            speak += (("responding".equals(state) ? 1 : 0) - speak) * ease;
            talk += (speak * lv - talk) * Math.min(1, dt * 20);
            float breath = (float) (0.5 - 0.5 * Math.cos((now % 4200) / 4200.0 * Math.PI * 2));
            float active = Math.max(listen, speak);

            float cx = getWidth() / 2f, mid = getHeight() / 2f;
            r = Math.min(cx, mid) * 0.94f;
            thin = docked ? Math.max(1.5f, ksTheme.px(1.7f)) : ksTheme.px(1.5f);
            ox = docked ? cx : cx - r * 0.12f;
            oy = mid + r * (docked ? 0.80f : 0.84f);

            // A soft light in the crown, brighter with either voice.
            for (int i = 5; i >= 1; i--) {
                fill.setColor(alpha(accent, 0.016f + 0.026f * active * lv + 0.008f * breath + 0.012f * think));
                canvas.drawCircle(ox, oy - r * 0.92f, r * 0.80f * i / 5f, fill);
            }

            if (!docked) {
                // A pool of light at the roots, and motes drifting slowly up through the air around the tree.
                for (int i = 3; i >= 1; i--) {
                    fill.setColor(alpha(accent, 0.035f + 0.02f * breath));
                    box.set(ox - r * 0.22f * i, oy - r * 0.035f * i, ox + r * 0.22f * i, oy + r * 0.05f * i);
                    canvas.drawOval(box, fill);
                }
                for (int i = 0; i < 22; i++) {
                    float rise = (float) ((now / (11000.0 + i * 830.0) + i * 0.618) % 1.0);
                    float mx = ox + r * (((i * 53) % 37) / 18f - 1f) * 0.92f + (float) Math.sin(now / 2100.0 + i * 1.9) * r * 0.035f;
                    float my = oy + r * 0.05f - rise * r * 1.75f;
                    float glim = (float) (0.5 + 0.5 * Math.sin(now / 700.0 + i * 2.7));
                    float seen = (float) Math.sin(Math.PI * rise) * (0.25f + 0.45f * glim + 0.3f * active * lv);
                    fill.setColor(alpha(i % 3 == 0 ? second : accent, seen * 0.35f));
                    canvas.drawCircle(mx, my, thin * 2.4f, fill);
                    fill.setColor(alpha(ink, seen));
                    canvas.drawCircle(mx, my, thin * 0.8f, fill);
                }

                // The net between the leaves. It pulses while thinking.
                stroke.setStrokeWidth(thin * 0.8f);
                for (int i = 0; i < webs; i++) {
                    int a = webFrom[i], b = webTo[i];
                    float pulse = (float) (0.5 + 0.5 * Math.sin(now / 240.0 + i * 1.3));
                    stroke.setColor(alpha(second, 0.18f + 0.40f * think * pulse + 0.22f * voiceAt(1f)));
                    canvas.drawLine(sx(tipX[a], tipY[a]), sy(tipY[a]), sx(tipX[b], tipY[b]), sy(tipY[b]), stroke);
                }
            }

            // Trunk and branches, thick at the root and fine at the leaves, each lit by the voice passing through it.
            for (int i = 0; i < links; i++) {
                int d = Math.min(depth[i], 5);
                if (docked && d < 2) continue;      // too fine to read on a small card
                float h = height((fromY[i] + toY[i]) / 2);
                float voice = voiceAt(h);
                float x1 = sx(fromX[i], fromY[i]), y1 = sy(fromY[i]), x2 = sx(toX[i], toY[i]), y2 = sy(toY[i]);
                stroke.setStrokeWidth(thin * (0.55f + 0.52f * d) * (docked ? 0.8f : 1f) * (1f + 0.35f * voice));
                stroke.setColor(alpha(mix(steel, accent, 0.25f + 0.12f * (5 - d) + 0.45f * voice), 0.55f + 0.07f * d + 0.3f * voice));
                canvas.drawLine(x1, y1, x2, y2, stroke);
            }

            // From every leaf hangs a fine strand of light, swaying, brightest at the leaf and fading as it falls.
            if (!docked) {
                for (int i = 0; i < leafCount; i++) {
                    int at = leaves[i];
                    float voice = voiceAt(height(toY[at]));
                    int tone = i % 3 == 0 ? second : accent;
                    float px = 0, py = 0;
                    for (int step = 0; step <= 5; step++) {
                        hang(at, step / 5f);
                        if (step > 0) {
                            float fade = 1f - (step - 0.5f) / 5f;
                            stroke.setStrokeWidth(thin * (0.55f + 0.5f * voice));
                            stroke.setColor(alpha(tone, (0.10f + 0.42f * fade) * (0.75f + 0.6f * voice)));
                            canvas.drawLine(px, py, atX, atY, stroke);
                        }
                        px = atX;
                        py = atY;
                    }
                    // A bead of light at the end of the strand, glimmering on its own beat.
                    float glim = (float) (0.5 + 0.5 * Math.sin(now / 900.0 + i * 2.1));
                    fill.setColor(alpha(tone, 0.10f + 0.16f * glim + 0.25f * voice));
                    canvas.drawCircle(px, py, thin * 2.6f, fill);
                    fill.setColor(alpha(ink, 0.30f + 0.45f * glim + 0.25f * voice));
                    canvas.drawCircle(px, py, thin * 0.9f, fill);
                }
            }

            // Where branches meet.
            for (int i = 0; i < nodes && !docked; i++) {
                int tone = nodeDepth[i] % 2 == 1 ? second : accent;
                float size = thin * (1.3f + 0.42f * nodeDepth[i]) * (1f + 0.5f * voiceAt(height(nodeY[i])));
                float x = sx(nodeX[i], nodeY[i]), y = sy(nodeY[i]);
                fill.setColor(alpha(tone, 0.14f));
                canvas.drawCircle(x, y, size * 2.2f, fill);
                fill.setColor(alpha(tone, 0.85f));
                canvas.drawCircle(x, y, size * 0.85f, fill);
            }

            // The leaves: small and quiet until the voice or a firing reaches them.
            for (int i = 0; i < tips; i++) {
                if (docked && i % 2 == 1) continue;
                float voice = voiceAt(height(tipY[i]));
                int tone = i % 3 == 0 ? second : accent;
                float size = thin * (docked ? 1.4f : 1.25f) * (1f + 0.9f * voice);
                float x = sx(tipX[i], tipY[i]), y = sy(tipY[i]);
                if (festive && i == top && !docked) {
                    star(canvas, x, y - size * 2, thin * 7f);
                    continue;
                }
                if (voice > 0.05f) {
                    fill.setColor(alpha(tone, 0.28f * voice));
                    canvas.drawCircle(x, y, size * 2.6f, fill);
                }
                fill.setColor(alpha(tone, 0.45f + 0.5f * voice));
                canvas.drawCircle(x, y, size, fill);
            }

            // Synapses firing: each pulse picks a leaf and runs the whole way between it and the root with a
            // fading tail, and the leaf flares as it arrives. A few at rest, many and fast while thinking, more
            // with the voice. They run down from the leaves while listening and up from the root otherwise.
            if (!docked && leafCount > 0) {
                flow += dt * (0.34f + 1.05f * think + 0.55f * active * lv);
                float firing = 4f + 13f * think + 7f * active * lv;
                boolean inward = listen > 0.5f;
                for (int k = 0; k < 24; k++) {
                    float weight = Math.max(0, Math.min(1, firing - k));
                    if (weight <= 0) break;
                    float phase = flow * (0.80f + 0.045f * k) + k * 0.371f;
                    int cycle = (int) phase;
                    float p = phase - cycle;
                    int leaf = leaves[((k * 7919 + cycle * 104729) & 0x7fffffff) % leafCount];
                    int count = 0;
                    float total = 0;
                    for (int at = leaf; at >= 0 && count < chain.length; at = parent[at]) {
                        chain[count++] = at;
                        total += span[at];
                    }
                    float head = (inward ? 1f - p : p) * total, tail = total * 0.20f * (inward ? -1 : 1);
                    int lit = festive ? FESTIVE[k % 3] : k % 4 == 0 ? second : accent;
                    for (int j = 7; j >= 0; j--) {
                        float along = head - tail * j / 8f;
                        if (along < 0 || along > total) continue;
                        place(count, along);
                        float fade = (1f - j / 8f) * (1f - j / 8f);
                        fill.setColor(alpha(j == 0 ? ink : lit, weight * fade));
                        canvas.drawCircle(atX, atY, thin * (j == 0 ? 1.7f : 1.5f - 0.12f * j), fill);
                    }
                    // The leaf flares as the pulse reaches it, or as it leaves on the way in.
                    float arrive = inward ? 1f - p / 0.18f : (p - 0.82f) / 0.18f;
                    if (arrive > 0) {
                        float lx = sx(toX[leaf], toY[leaf]), ly = sy(toY[leaf]);
                        float bright = (float) Math.sin(Math.PI * Math.min(1, arrive));
                        fill.setColor(alpha(lit, weight * bright * 0.30f));
                        canvas.drawCircle(lx, ly, thin * 5f, fill);
                        // Then it runs on down the strand as a falling drop, or up it on the way in.
                        hang(leaf, Math.min(1, arrive));
                        fill.setColor(alpha(lit, weight * bright * 0.40f));
                        canvas.drawCircle(atX, atY, thin * 3.6f, fill);
                        fill.setColor(alpha(ink, weight * bright));
                        canvas.drawCircle(atX, atY, thin * 1.6f, fill);
                    }
                }
            }

            if (!docked) {
                // The low branch, and whoever has come to sit on it.
                float px = sx(0, PERCH_Y), py = sy(PERCH_Y), qx = sx(PERCH_TO_X, PERCH_TO_Y), qy = sy(PERCH_TO_Y);
                shape.rewind();
                shape.moveTo(px, py);
                shape.quadTo((px + qx) / 2, py - r * 0.026f, qx, qy);
                stroke.setStrokeWidth(thin * 2.6f);
                stroke.setColor(alpha(mix(steel, accent, 0.4f), 0.9f));
                canvas.drawPath(shape, stroke);
                fill.setColor(alpha(accent, 0.22f));
                canvas.drawCircle(qx, qy, thin * 5.5f, fill);
                fill.setColor(accent);
                canvas.drawCircle(qx, qy, thin * 2.3f, fill);

                // A bird flies in when its person is recognised and leaves when the turn is over.
                if (wanted != NOBODY && (bird == wanted || landed <= 0.01f)) bird = wanted;
                boolean stay = wanted != NOBODY && bird == wanted;
                landed = Math.max(0, Math.min(1, landed + (stay ? dt / 1.5f : -dt / 1.1f)));
                if (bird != NOBODY && landed > 0.01f) {
                    float glide = 1f - (1f - landed) * (1f - landed) * (1f - landed);
                    float seatX = sx(SEAT_X, SEAT_Y), seatY = sy(SEAT_Y);
                    float fromX0 = cx + r * 1.02f, fromY0 = mid - r * 1.02f;
                    float bx = fromX0 + (seatX - fromX0) * glide;
                    float by = fromY0 + (seatY - fromY0) * glide - (float) Math.sin(Math.PI * glide) * r * 0.10f;
                    float open = landed >= 1f ? 0 : Math.min(1, (1f - landed) * 6f);
                    float flap = (float) Math.sin(now / 75.0);
                    float bob = talk * 0.05f;
                    if (bird == OWL) owl(canvas, bx, by, r * 0.114f, open, flap, bob);
                    else raven(canvas, bx, by, r * 0.128f, open, flap, bob);
                }

                String want = "listening".equals(state) ? "LISTENING" : "processing".equals(state) ? "ONE MOMENT" : "";
                if (!want.equals(lastCaption)) {
                    lastCaption = want;
                    final String text = want;
                    caption.post(() -> caption.setText(text));      // never change a layout while drawing
                }
            }
        }

        /** Where a pulse is, a distance along the chain of branches from the root. The chain is held leaf first. */
        private void place(int count, float along) {
            float left = along;
            for (int i = count - 1; i >= 0; i--) {
                int at = chain[i];
                if (left <= span[at] || i == 0) {
                    float t = span[at] <= 0 ? 0 : Math.min(1, left / span[at]);
                    float x = fromX[at] + (toX[at] - fromX[at]) * t, y = fromY[at] + (toY[at] - fromY[at]) * t;
                    atX = sx(x, y);
                    atY = sy(y);
                    return;
                }
                left -= span[at];
            }
        }

        /**
         * A point on the strand hanging from a leaf: 0 is the leaf and 1 its end. Each strand has its own length,
         * none reaches the ground, and the lower part swings further than the top.
         */
        private void hang(int leaf, float t) {
            float own = ((leaf * 0x9E3779B1) >>> 24) / 255f;
            float room = Math.max(0.08f, -0.14f - toY[leaf]);
            float length = Math.min(room, 0.20f + 0.34f * own) * r;
            float swing = ((float) Math.sin(now / 1900.0 + leaf * 1.3) * 0.030f + (float) Math.sin(now / 5300.0 + leaf * 0.4) * 0.022f) * r;
            atX = sx(toX[leaf], toY[leaf]) + swing * t * t;
            atY = sy(toY[leaf]) + length * t;
        }

        private void star(Canvas canvas, float x, float y, float big) {
            shape.rewind();
            for (int k = 0; k < 10; k++) {
                double turnBy = -Math.PI / 2 + k * Math.PI / 5;
                float reach = k % 2 == 0 ? big : big * 0.42f;
                float px = x + reach * (float) Math.cos(turnBy), py = y + reach * (float) Math.sin(turnBy);
                if (k == 0) shape.moveTo(px, py);
                else shape.lineTo(px, py);
            }
            shape.close();
            fill.setColor(alpha(GOLD, 0.25f));
            canvas.drawCircle(x, y, big * 1.5f, fill);
            fill.setColor(GOLD);
            canvas.drawPath(shape, fill);
        }

        /** An ellipse turned about its own centre. */
        private void oval(Canvas canvas, float x, float y, float a, float b, float degrees, Paint paint) {
            canvas.save();
            canvas.rotate(degrees, x, y);
            box.set(x - a, y - b, x + a, y + b);
            canvas.drawOval(box, paint);
            canvas.restore();
        }

        private void triangle(Canvas canvas, float x1, float y1, float x2, float y2, float x3, float y3) {
            shape.rewind();
            shape.moveTo(x1, y1);
            shape.lineTo(x2, y2);
            shape.lineTo(x3, y3);
            shape.close();
            canvas.drawPath(shape, fill);
        }

        /**
         * A small round owl, seen from the front, with her feet at x, fy. Open is how far her wings are spread,
         * for flying in. She blinks, tilts her head while the assistant thinks and bobs with the answer.
         */
        private void owl(Canvas canvas, float x, float fy, float u, float open, float flap, float bob) {
            final int BODY = 0xFFC08A52, WING = 0xFF9C6B3A, BELLY = 0xFFF3DDBB, EYE = 0xFFFFF6E6, DARK = 0xFF2A1B14;
            float cy = fy - 1.12f * u - bob * u;
            // Feet on the branch.
            stroke.setStrokeWidth(0.05f * u);
            stroke.setColor(alpha(GOLD, 1f - open));
            for (int side = -1; side <= 1; side += 2) {
                for (int toe = -1; toe <= 1; toe++) {
                    canvas.drawLine(x + side * 0.26f * u + toe * 0.09f * u, fy - 0.10f * u, x + side * 0.26f * u + toe * 0.13f * u, fy + 0.05f * u, stroke);
                }
            }
            // Wings: folded at her sides, or spread and beating.
            fill.setColor(WING);
            for (int side = -1; side <= 1; side += 2) {
                float lift = open * (72f + 26f * flap);
                canvas.save();
                canvas.rotate(side * (-10f - lift), x + side * 0.62f * u, cy - 0.45f * u);
                box.set(x + side * 0.80f * u - 0.34f * u, cy - 0.76f * u, x + side * 0.80f * u + 0.34f * u, cy + (0.96f + 0.5f * open) * u);
                canvas.drawOval(box, fill);
                canvas.restore();
            }
            fill.setColor(BODY);
            oval(canvas, x, cy, 0.98f * u, 1.14f * u, 0, fill);
            fill.setColor(BELLY);
            oval(canvas, x, cy + 0.22f * u, 0.58f * u, 0.80f * u, 0, fill);
            stroke.setStrokeWidth(0.035f * u);
            stroke.setColor(alpha(WING, 0.8f));
            for (int row = 0; row < 3; row++) {
                int count = row == 1 ? 2 : 3;
                for (int k = 0; k < count; k++) {
                    float fx = x + (k - (count - 1) / 2f) * 0.26f * u, fy2 = cy + (-0.10f + 0.32f * row) * u;
                    canvas.drawLine(fx - 0.07f * u, fy2, fx, fy2 + 0.07f * u, stroke);
                    canvas.drawLine(fx, fy2 + 0.07f * u, fx + 0.07f * u, fy2, stroke);
                }
            }
            // Her head, which tilts while the assistant thinks.
            canvas.save();
            canvas.rotate(think * 13f + (float) Math.sin(now / 1900.0) * 2.5f, x, cy - 0.45f * u);
            fill.setColor(WING);
            for (int side = -1; side <= 1; side += 2) {
                triangle(canvas, x + side * 0.62f * u, cy - 1.72f * u, x + side * 0.20f * u, cy - 1.34f * u, x + side * 0.60f * u, cy - 1.10f * u);
            }
            fill.setColor(BODY);
            oval(canvas, x, cy - 0.92f * u, 0.80f * u, 0.66f * u, 0, fill);
            boolean blink = (now % 3900) < 140 || (now % 6100) < 140;
            for (int side = -1; side <= 1; side += 2) {
                float ex = x + side * 0.33f * u, ey = cy - 0.95f * u;
                fill.setColor(EYE);
                canvas.drawCircle(ex, ey, 0.33f * u, fill);
                stroke.setStrokeWidth(0.035f * u);
                stroke.setColor(alpha(WING, 0.7f));
                canvas.drawCircle(ex, ey, 0.33f * u, stroke);
                if (blink) {
                    stroke.setStrokeWidth(0.06f * u);
                    stroke.setColor(DARK);
                    canvas.drawLine(ex - 0.17f * u, ey, ex + 0.17f * u, ey, stroke);
                } else {
                    fill.setColor(DARK);
                    canvas.drawCircle(ex, ey, (0.17f + 0.03f * listen) * u, fill);
                    fill.setColor(0xFFFFFFFF);
                    canvas.drawCircle(ex - 0.06f * u, ey - 0.07f * u, 0.06f * u, fill);
                }
            }
            fill.setColor(GOLD);
            triangle(canvas, x - 0.10f * u, cy - 0.78f * u, x + 0.10f * u, cy - 0.78f * u, x, cy - 0.56f * u);
            canvas.restore();
        }

        /**
         * A raven in profile, facing the conversation, with his feet at x, fy: upright, heavy in the beak, shaggy
         * at the throat, with a long wedge of a tail and a blue sheen on the wing. He cocks his head while the
         * assistant thinks.
         */
        private void raven(Canvas canvas, float x, float fy, float u, float open, float flap, float bob) {
            final int BLACK = darkNow ? 0xFF0B0F1A : 0xFF10141F, WING = darkNow ? 0xFF151B2D : 0xFF1B2236, SHEEN = 0xFF6C7CFF, RIM = 0xFF4FD1E8, BEAK = 0xFF2E3649;
            float cx = x - 0.10f * u, cy = fy - 1.02f * u - bob * u;
            float hx = cx + 0.86f * u, hy = cy - 0.86f * u;
            // Legs first: sturdy, with long toes.
            stroke.setColor(alpha(BEAK, 1f - open));
            for (int leg = 0; leg < 2; leg++) {
                float lx = cx + (0.02f + 0.32f * leg) * u;
                stroke.setStrokeWidth(0.09f * u);
                canvas.drawLine(lx - 0.06f * u, cy + 0.50f * u, lx + 0.10f * u, fy, stroke);
                stroke.setStrokeWidth(0.055f * u);
                for (int toe = -1; toe <= 1; toe++) canvas.drawLine(lx + 0.10f * u, fy - 0.02f * u, lx + (0.10f + 0.21f * toe) * u, fy + 0.07f * u, stroke);
            }
            // The far wing, only seen while he flies.
            if (open > 0.02f) {
                fill.setColor(BLACK);
                canvas.save();
                canvas.rotate(open * (70f - 34f * flap), cx + 0.25f * u, cy - 0.30f * u);
                oval(canvas, cx - 0.55f * u, cy - 0.20f * u, 1.25f * u, 0.42f * u, -20, fill);
                canvas.restore();
            }
            // A long wedge of a tail.
            fill.setColor(BLACK);
            shape.rewind();
            shape.moveTo(cx - 0.70f * u, cy + 0.30f * u);
            shape.lineTo(cx - 2.05f * u, cy + 1.22f * u);
            shape.lineTo(cx - 1.92f * u, cy + 1.40f * u);
            shape.lineTo(cx - 1.62f * u, cy + 1.42f * u);
            shape.lineTo(cx - 0.30f * u, cy + 0.72f * u);
            shape.close();
            canvas.drawPath(shape, fill);
            oval(canvas, cx, cy, 1.22f * u, 0.74f * u, -32, fill);                       // the body, held upright

            // Head and neck turn together: a slow look about, and a cocked head while the assistant thinks.
            canvas.save();
            canvas.rotate(-think * 14f + (float) Math.sin(now / 2300.0) * 3f, cx + 0.45f * u, cy - 0.45f * u);
            fill.setColor(BLACK);
            oval(canvas, cx + 0.52f * u, cy - 0.50f * u, 0.62f * u, 0.50f * u, -48, fill);   // a thick neck
            oval(canvas, hx, hy, 0.50f * u, 0.42f * u, -8, fill);                        // a flat crowned head
            for (int k = 0; k < 3; k++) {                                                 // a shaggy throat
                float tx = hx + (0.10f - 0.18f * k) * u, ty = hy + (0.30f + 0.10f * k) * u;
                triangle(canvas, tx - 0.12f * u, ty - 0.06f * u, tx + 0.14f * u, ty - 0.02f * u, tx + 0.16f * u, ty + 0.34f * u);
            }
            // A heavy beak with a curved top and a hooked tip.
            fill.setColor(BEAK);
            shape.rewind();
            shape.moveTo(hx + 0.30f * u, hy - 0.26f * u);
            shape.quadTo(hx + 1.02f * u, hy - 0.34f * u, hx + 1.34f * u, hy + 0.14f * u);
            shape.quadTo(hx + 0.90f * u, hy + 0.22f * u, hx + 0.28f * u, hy + 0.20f * u);
            shape.close();
            canvas.drawPath(shape, fill);
            shape.rewind();
            shape.moveTo(hx + 0.40f * u, hy + 0.02f * u);
            shape.quadTo(hx + 0.90f * u, hy, hx + 1.22f * u, hy + 0.10f * u);
            stroke.setStrokeWidth(0.03f * u);
            stroke.setColor(alpha(BLACK, 0.8f));
            canvas.drawPath(shape, stroke);
            fill.setColor(BLACK);
            oval(canvas, hx + 0.42f * u, hy - 0.10f * u, 0.26f * u, 0.17f * u, -6, fill);   // bristles over the base of the beak
            // A line of light along the crown, so he reads on a dark ground.
            canvas.save();
            canvas.rotate(-8, hx, hy);
            box.set(hx - 0.50f * u, hy - 0.42f * u, hx + 0.50f * u, hy + 0.42f * u);
            stroke.setStrokeWidth(0.035f * u);
            stroke.setColor(alpha(RIM, 0.50f));
            canvas.drawArc(box, 185, 127, false, stroke);
            canvas.restore();
            fill.setColor(0xFF1B2438);
            canvas.drawCircle(hx + 0.12f * u, hy - 0.08f * u, 0.085f * u, fill);
            fill.setColor(0xFFDFF6FF);
            canvas.drawCircle(hx + 0.15f * u, hy - 0.11f * u, 0.03f * u, fill);
            canvas.restore();

            // The near wing: folded along his back with long feathers over the tail, or lifted and beating.
            canvas.save();
            canvas.rotate(open * (78f + 30f * flap), cx + 0.35f * u, cy - 0.25f * u);
            stroke.setStrokeWidth(0.15f * u);
            stroke.setColor(WING);
            for (int k = 0; k < 3; k++) {
                canvas.drawLine(cx - 0.50f * u, cy + (0.34f + 0.06f * k) * u, cx + (-1.62f + 0.21f * k) * u, cy + (1.02f + 0.07f * k) * u, stroke);
            }
            fill.setColor(WING);
            oval(canvas, cx - 0.22f * u, cy + 0.10f * u, 1.02f * u, 0.44f * u, -36, fill);
            stroke.setStrokeWidth(0.04f * u);
            for (int k = 0; k < 3; k++) {
                float off = 0.15f * k * u;
                shape.rewind();
                shape.moveTo(cx - 1.05f * u, cy + 0.74f * u + off * 0.25f);
                shape.quadTo(cx - 0.15f * u + off, cy + 0.22f * u + off, cx + 0.50f * u, cy - 0.40f * u + off);
                stroke.setColor(alpha(k == 0 ? RIM : SHEEN, 0.60f - 0.15f * k));
                canvas.drawPath(shape, stroke);
            }
            canvas.restore();
            // A line of light along his back.
            canvas.save();
            canvas.rotate(-32, cx, cy);
            box.set(cx - 1.22f * u, cy - 0.74f * u, cx + 1.22f * u, cy + 0.74f * u);
            stroke.setStrokeWidth(0.035f * u);
            stroke.setColor(alpha(RIM, 0.40f * (1f - open)));
            canvas.drawArc(box, 190, 80, false, stroke);
            canvas.restore();
        }
    }

    /**
     * Snow falling behind the tree and the words. Slow and sparse, a little brighter with the voice. It
     * only draws, and only keeps itself animating, while seasonal touches are on.
     */
    private final class Snow extends View {
        private static final int FLAKES = 64;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] x = new float[FLAKES], y = new float[FLAKES], size = new float[FLAKES], fall = new float[FLAKES], sway = new float[FLAKES];
        private boolean placed, broken;
        private long last;

        Snow(Context context) {
            super(context);
            paint.setStyle(Paint.Style.FILL);
        }

        @Override protected void onDraw(Canvas canvas) {
            if (broken || !c.festive) {
                last = 0;
                return;
            }
            try {
                fall(canvas);
            } catch (RuntimeException | LinkageError problem) {
                broken = true;
                c.fault("drawing the snow", problem);
                return;
            }
            postInvalidateOnAnimation();
        }

        private void fall(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) return;
            if (!placed) {
                placed = true;
                long seed = 20261225L;
                for (int i = 0; i < FLAKES; i++) {
                    seed = seed * 6364136223846793005L + 1442695040888963407L;
                    x[i] = ((seed >>> 33) % 10000) / 10000f;
                    seed = seed * 6364136223846793005L + 1442695040888963407L;
                    y[i] = ((seed >>> 33) % 10000) / 10000f;
                    seed = seed * 6364136223846793005L + 1442695040888963407L;
                    float depth = ((seed >>> 33) % 1000) / 1000f;      // near flakes are larger, brighter and faster
                    size[i] = 0.9f + 2.3f * depth;
                    fall[i] = 0.035f + 0.075f * depth;
                    sway[i] = i * 2.399f;
                }
            }
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1000f);
            last = now;
            boolean dark = "dark".equals(c.theme) || (!"light".equals(c.theme) && ksTheme.isDark());
            int flake = dark ? 0xFFFFFFFF : 0xFF7F93AD;
            float lift = c.reactive ? Math.max(0, Math.min(1, c.level)) : 0;
            for (int i = 0; i < FLAKES; i++) {
                y[i] += fall[i] * dt;
                if (y[i] > 1.03f) y[i] -= 1.06f;
                float drift = (float) Math.sin(now / 2300.0 + sway[i]) * 0.012f;
                float depth = (size[i] - 0.9f) / 2.3f;
                paint.setColor(alpha(flake, 0.16f + 0.42f * depth + 0.15f * lift));
                canvas.drawCircle((x[i] + drift) * w, y[i] * h, ksTheme.px(size[i]), paint);
            }
        }
    }
}
