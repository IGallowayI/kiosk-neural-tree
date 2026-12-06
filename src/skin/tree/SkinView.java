// SPDX-License-Identifier: Apache-2.0
package skin.tree;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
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
    /** One colour for each strand of the tree, for those who would rather have every colour than the speaker's. */
    private static final int[] SPECTRUM = {0xFFFF6B6B, 0xFFF4B740, 0xFF5FD38D, 0xFF3CC8D8, 0xFFA98BFF};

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
     * The tree. Five strands of light twist together into a trunk; above it each strand becomes a bough that
     * divides again and again into fine twigs, and below it each becomes a root. It is grown once from a fixed
     * seed, so it is the same tree every time, and it is painted once and kept, so only what moves is drawn each
     * frame: pulses that fire from a root tip, up a strand of the trunk and out to a single leaf, a few at rest and
     * a storm of them while the assistant thinks. They run the other way while it listens. Either voice makes the
     * whole tree glow. A bird can fly in and perch on the low branch for a speaker you choose.
     */
    private final class Tree extends View {
        private static final int MAX = 560, STRANDS = 5, POINTS = 13, SEED = 282;
        /** Lengths are in units of the tree's reach. The middle of the view is the origin and up is negative. */
        private static final float BASE = 0.45f, TOP = -0.02f;
        private static final float PERCH_X = 0.01f, PERCH_Y = 0.25f, PERCH_TO_X = 0.56f, PERCH_TO_Y = 0.17f, SEAT_X = 0.37f, SEAT_Y = 0.188f;

        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint lift = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint aura = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final Path shape = new Path();

        /** Every branch and root is a curve from one point to another through a third. */
        private final float[] fromX = new float[MAX], fromY = new float[MAX], bendX = new float[MAX], bendY = new float[MAX];
        private final float[] toX = new float[MAX], toY = new float[MAX], girth = new float[MAX], span = new float[MAX];
        private final int[] depth = new int[MAX], strand = new int[MAX], parent = new int[MAX];
        private final boolean[] below = new boolean[MAX];
        private final int[] leaves = new int[MAX], rootTips = new int[MAX];
        private final int[] leafFrom = new int[STRANDS + 1], rootFrom = new int[STRANDS + 1];
        private final float[][] trunkX = new float[STRANDS][POINTS], trunkY = new float[STRANDS][POINTS];
        private final float[] trunkSpan = new float[STRANDS];
        private final int[] up = new int[8], down = new int[8], tones = new int[STRANDS];
        private int parts, leafCount, rootCount, top;
        private int seed = SEED;

        /** The tree as painted, kept until its size or colours change. */
        private Bitmap kept;
        private Canvas keptCanvas;
        private int keptFor;
        private boolean direct;

        private float lv, listen, think, speak, landed, talk, flow;
        /** The loudest recent level, so a quiet microphone or a quiet voice still lights the tree. */
        private float peak = 0.15f;
        /** The level over the last second or so, newest first. */
        private final float[] heard = new float[72];
        private float sinceSample;
        private long last;
        private int wanted, bird;
        private String lastCaption = "";
        private boolean broken;
        /** Where the tree stands this frame, and its scale. */
        private float ox, oy, r, thin;
        private float atX, atY;
        private long now;

        Tree(Context context) {
            super(context);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            fill.setStyle(Paint.Style.FILL);
            // The trunk: five strands winding round one another, drawn together in the middle and flaring at each end.
            for (int j = 0; j < STRANDS; j++) {
                for (int i = 0; i < POINTS; i++) {
                    float t = i / (float) (POINTS - 1);
                    float wide = 0.016f + 0.060f * (float) Math.pow(Math.abs(2 * t - 1), 3);
                    trunkX[j][i] = 0.030f * (float) Math.sin(2 * Math.PI * 0.9 * t + 0.6) + wide * (float) Math.sin(2 * Math.PI * 1.2 * t + j * 2 * Math.PI / STRANDS);
                    trunkY[j][i] = BASE + (TOP - BASE) * t;
                    if (i > 0) trunkSpan[j] += (float) Math.hypot(trunkX[j][i] - trunkX[j][i - 1], trunkY[j][i] - trunkY[j][i - 1]);
                }
            }
            // Each strand carries on as a bough, fanned left to right in the order the strands leave the trunk.
            int[] order = sorted(POINTS - 1);
            int[] boughOf = new int[STRANDS], rootOf = new int[STRANDS];
            for (int n = 0; n < STRANDS; n++) {
                int j = order[n];
                boughOf[j] = leafCount;
                grow(trunkX[j][POINTS - 1], trunkY[j][POINTS - 1], (float) Math.toRadians(-90 + (-50 + 100f * n / (STRANDS - 1))), 0.25f, 0.026f, 5, j, -1, false);
                leafFrom[j] = boughOf[j];
                leafFrom[j] |= (leafCount - boughOf[j]) << 16;      // where this strand's leaves start, and how many
            }
            // And as a root, spread wide.
            order = sorted(0);
            for (int n = 0; n < STRANDS; n++) {
                int j = order[n];
                rootOf[j] = rootCount;
                grow(trunkX[j][0], trunkY[j][0], (float) Math.toRadians(90 - (-66 + 132f * n / (STRANDS - 1))), 0.20f, 0.022f, 3, j, -1, true);
                rootFrom[j] = rootOf[j] | (rootCount - rootOf[j]) << 16;
            }
            for (int i = 0; i < leafCount; i++) if (toY[leaves[i]] < toY[leaves[top]]) top = i;
        }

        /** The strands in order of where they stand, left to right, at one point of the trunk. */
        private int[] sorted(int point) {
            int[] order = new int[STRANDS];
            for (int i = 0; i < STRANDS; i++) order[i] = i;
            for (int i = 1; i < STRANDS; i++) {
                for (int k = i; k > 0 && trunkX[order[k]][point] < trunkX[order[k - 1]][point]; k--) {
                    int swap = order[k];
                    order[k] = order[k - 1];
                    order[k - 1] = swap;
                }
            }
            return order;
        }

        private float chance() {
            seed = (seed * 1103515245 + 12345) & 0x7fffffff;
            return seed / 2147483648f;
        }

        private float between(float low, float high) {
            return low + (high - low) * chance();
        }

        /** One curved branch, then two more from its end, and sometimes a short third. Roots grow the same way, down. */
        private void grow(float x, float y, float angle, float length, float wide, int d, int of, int from, boolean root) {
            if (parts >= MAX) return;
            float x2 = x + length * (float) Math.cos(angle), y2 = y + length * (float) Math.sin(angle);
            float bow = length * between(-0.22f, 0.22f);
            int me = parts++;
            fromX[me] = x;
            fromY[me] = y;
            bendX[me] = (x + x2) / 2 - (float) Math.sin(angle) * bow;
            bendY[me] = (y + y2) / 2 + (float) Math.cos(angle) * bow;
            toX[me] = x2;
            toY[me] = y2;
            girth[me] = wide;
            span[me] = length;
            depth[me] = d;
            strand[me] = of;
            parent[me] = from;
            below[me] = root;
            if (d == 0) {
                if (root) rootTips[rootCount++] = me;
                else leaves[leafCount++] = me;
                return;
            }
            float onward = (float) Math.atan2(y2 - bendY[me], x2 - bendX[me]);      // carry on the way the curve was heading
            float home = (float) (root ? Math.PI / 2 : -Math.PI / 2);
            float spread = (float) Math.toRadians(between(16, 34));
            for (int sign = -1; sign <= 1; sign += 2) {
                float a = onward + sign * spread + (float) Math.toRadians(between(-7, 7));
                a += (home - a) * (root ? -0.10f : 0.15f);      // boughs reach up, roots spread out
                grow(x2, y2, a, length * between(0.70f, 0.82f), wide * 0.64f, d - 1, of, me, root);
            }
            if (d >= 3 && chance() < 0.35f) {
                grow(x2, y2, onward + (float) Math.toRadians(between(-10, 10)), length * 0.6f, wide * 0.5f, d - 2, of, me, root);
            }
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

        private float sx(float x) {
            return ox + x * r;
        }

        private float sy(float y) {
            return oy + y * r;
        }

        /** A point on a branch: 0 where it leaves its parent, 1 at its end. */
        private void on(int part, float t) {
            float k = Math.max(0, Math.min(1, t)), u = 1 - k;
            atX = sx(u * u * fromX[part] + 2 * u * k * bendX[part] + k * k * toX[part]);
            atY = sy(u * u * fromY[part] + 2 * u * k * bendY[part] + k * k * toY[part]);
        }

        private void curve(Canvas canvas, int part) {
            shape.rewind();
            shape.moveTo(sx(fromX[part]), sy(fromY[part]));
            shape.quadTo(sx(bendX[part]), sy(bendY[part]), sx(toX[part]), sy(toY[part]));
            canvas.drawPath(shape, stroke);
        }

        private void trunk(Canvas canvas, int j) {
            shape.rewind();
            shape.moveTo(sx(trunkX[j][0]), sy(trunkY[j][0]));
            for (int i = 1; i < POINTS; i++) shape.lineTo(sx(trunkX[j][i]), sy(trunkY[j][i]));
            canvas.drawPath(shape, stroke);
        }

        /** The whole tree, still. Painted once into the kept picture: soft halos first, then the bright lines. */
        private void still(Canvas canvas) {
            int hot = darkNow ? 0xFFFFFFFF : ink;
            int least = docked ? 1 : 0;      // the finest twigs are too fine to read on a small card
            for (int i = 0; i < parts; i++) {
                if (depth[i] < 2) continue;
                stroke.setStrokeWidth(girth[i] * r * 4.4f + thin * 1.6f);
                stroke.setColor(alpha(tones[strand[i]], 0.05f));
                curve(canvas, i);
                stroke.setStrokeWidth(girth[i] * r * 2.2f + thin * 0.8f);
                stroke.setColor(alpha(tones[strand[i]], darkNow ? 0.10f : 0.08f));
                curve(canvas, i);
            }
            for (int j = 0; j < STRANDS; j++) {
                stroke.setStrokeWidth(0.070f * r);
                stroke.setColor(alpha(tones[j], darkNow ? 0.16f : 0.12f));
                trunk(canvas, j);
            }
            for (int d = 5; d >= least; d--) {
                for (int i = 0; i < parts; i++) {
                    if (depth[i] != d) continue;
                    float fade = below[i] ? (3 - d) / 3f : (5 - d) / 5f;
                    stroke.setStrokeWidth(Math.max(thin * 0.65f, girth[i] * r));
                    stroke.setColor(alpha(mix(tones[strand[i]], hot, darkNow ? 0.06f + 0.16f * (1 - fade) : 0.10f), 1f - 0.45f * fade));
                    curve(canvas, i);
                }
            }
            for (int j = 0; j < STRANDS; j++) {
                stroke.setStrokeWidth(0.026f * r);
                stroke.setColor(tones[j]);
                trunk(canvas, j);
            }
            for (int j = 0; j < STRANDS && darkNow; j++) {
                stroke.setStrokeWidth(0.007f * r);
                stroke.setColor(alpha(hot, 0.65f));
                trunk(canvas, j);
            }
            if (docked) return;
            for (int i = 0; i < parts; i++) {
                if (depth[i] != 0) continue;
                fill.setColor(alpha(mix(tones[strand[i]], hot, 0.35f), 0.55f));
                canvas.drawCircle(sx(toX[i]), sy(toY[i]), thin * 0.5f, fill);
            }
        }

        /** Where a pulse is, a distance along its way from a root tip, up the trunk and out to a leaf. */
        private void place(float along, int roots, float rootSpan, int j, int boughs) {
            float left = along;
            if (left < rootSpan) {
                for (int i = 0; i < roots; i++) {            // held tip first
                    int at = down[i];
                    if (left <= span[at] || i == roots - 1) {
                        on(at, 1f - left / span[at]);
                        return;
                    }
                    left -= span[at];
                }
            }
            left -= rootSpan;
            if (left < trunkSpan[j]) {
                float at = left / trunkSpan[j] * (POINTS - 1);
                int low = Math.max(0, Math.min(POINTS - 2, (int) at));
                atX = sx(trunkX[j][low] + (trunkX[j][low + 1] - trunkX[j][low]) * (at - low));
                atY = sy(trunkY[j][low] + (trunkY[j][low + 1] - trunkY[j][low]) * (at - low));
                return;
            }
            left -= trunkSpan[j];
            for (int i = boughs - 1; i >= 0; i--) {          // held leaf first
                int at = up[i];
                if (left <= span[at] || i == 0) {
                    on(at, left / span[at]);
                    return;
                }
                left -= span[at];
            }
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

            int w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) return;
            float cx = w / 2f, mid = h / 2f;
            r = Math.min(cx, mid) * 0.94f;
            thin = docked ? Math.max(1.5f, ksTheme.px(1.7f)) : ksTheme.px(1.5f);
            ox = docked ? cx : cx - r * 0.10f;
            oy = mid;

            // The tree is painted again only when its size or its colours change.
            boolean spectrum = c.spectrum;
            int key = ((((w * 31 + h) * 31 + accent) * 31 + second) * 31 + ink) * 31 + (spectrum ? 1 : 0) + (darkNow ? 2 : 0);
            if (key != keptFor || (kept == null && !direct)) {
                keptFor = key;
                for (int j = 0; j < STRANDS; j++) tones[j] = spectrum ? SPECTRUM[j] : j == 0 ? accent : j == 1 ? mix(accent, second, 0.30f)
                        : j == 2 ? mix(accent, darkNow ? 0xFFFFFFFF : 0xFF000000, 0.22f) : j == 3 ? mix(accent, second, 0.55f) : mix(accent, 0xFF3B82F6, 0.45f);
                aura.setShader(new RadialGradient(ox, oy - r * 0.42f, r * 0.80f, alpha(accent, 0.34f), alpha(accent, 0f), Shader.TileMode.CLAMP));
                try {
                    if (kept == null || kept.getWidth() != w || kept.getHeight() != h) {
                        kept = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                        keptCanvas = new Canvas(kept);
                    }
                    kept.eraseColor(0);
                    still(keptCanvas);
                    direct = false;
                } catch (OutOfMemoryError tooBig) {
                    kept = null;        // no room to keep it, so paint it every frame instead
                    direct = true;
                }
            }

            // A soft light in the crown, brighter with either voice.
            aura.setAlpha(Math.round(255 * Math.min(1, 0.30f + 0.50f * active * lv + 0.10f * breath + 0.25f * think)));
            canvas.drawCircle(ox, oy - r * 0.42f, r * 0.80f, aura);
            if (kept != null) {
                canvas.drawBitmap(kept, 0, 0, null);
                // Painted over itself, its halos deepen: the whole tree glows with the voice and while thinking.
                float glow = Math.max(active * lv * 0.70f, think * (0.18f + 0.14f * breath));
                if (glow > 0.02f) {
                    lift.setAlpha(Math.round(255 * Math.min(1, glow)));
                    canvas.drawBitmap(kept, 0, 0, lift);
                }
            } else {
                still(canvas);
            }

            if (!docked && leafCount > 0 && rootCount > 0) {
                // Motes drifting slowly up through the air around the tree.
                for (int i = 0; i < 14; i++) {
                    float rise = (float) ((now / (12000.0 + i * 830.0) + i * 0.618) % 1.0);
                    float mx = ox + r * (((i * 53) % 37) / 18f - 1f) * 0.90f + (float) Math.sin(now / 2100.0 + i * 1.9) * r * 0.03f;
                    float seen = (float) Math.sin(Math.PI * rise) * (0.20f + 0.35f * (float) (0.5 + 0.5 * Math.sin(now / 700.0 + i * 2.7)) + 0.3f * active * lv);
                    fill.setColor(alpha(ink, seen * 0.8f));
                    canvas.drawCircle(mx, oy + r * 0.9f - rise * r * 1.8f, thin * 0.75f, fill);
                }

                // Synapses firing. Each pulse takes one strand: from a root tip, up the trunk and out to a leaf,
                // with a fading tail, and the far end flares as it arrives. While listening they run the other way.
                flow += dt * (0.26f + 0.80f * think + 0.45f * active * lv);
                float firing = 5f + 15f * think + 8f * active * lv;
                boolean inward = listen > 0.5f;
                for (int k = 0; k < 28; k++) {
                    float weight = Math.max(0, Math.min(1, firing - k));
                    if (weight <= 0) break;
                    float phase = flow * (0.80f + 0.04f * k) + k * 0.371f;
                    int cycle = (int) phase;
                    float p = phase - cycle;
                    int pick = (k * 7919 + cycle * 104729) & 0x7fffffff;
                    int j = pick % STRANDS;
                    int leafHas = leafFrom[j] >> 16, rootHas = rootFrom[j] >> 16;
                    if (leafHas == 0 || rootHas == 0) continue;
                    int leaf = leaves[(leafFrom[j] & 0xffff) + (pick / 7) % leafHas];
                    int tip = rootTips[(rootFrom[j] & 0xffff) + (pick / 131) % rootHas];
                    int boughs = 0, roots = 0;
                    float boughSpan = 0, rootSpan = 0;
                    for (int at = leaf; at >= 0 && boughs < up.length; at = parent[at]) {
                        up[boughs++] = at;
                        boughSpan += span[at];
                    }
                    for (int at = tip; at >= 0 && roots < down.length; at = parent[at]) {
                        down[roots++] = at;
                        rootSpan += span[at];
                    }
                    float total = rootSpan + trunkSpan[j] + boughSpan;
                    float head = (inward ? 1f - p : p) * total, tail = total * 0.11f * (inward ? -1 : 1);
                    int lit = festive ? FESTIVE[k % 3] : tones[j];
                    for (int n = 7; n >= 0; n--) {
                        float along = head - tail * n / 8f;
                        if (along < 0 || along > total) continue;
                        place(along, roots, rootSpan, j, boughs);
                        float fade = (1f - n / 8f) * (1f - n / 8f);
                        if (n == 0) {
                            fill.setColor(alpha(lit, weight * 0.28f));
                            canvas.drawCircle(atX, atY, thin * 3.0f, fill);
                        }
                        fill.setColor(alpha(n < 2 ? ink : lit, weight * fade));
                        canvas.drawCircle(atX, atY, thin * (n == 0 ? 1.6f : 1.35f - 0.12f * n), fill);
                    }
                    // The far end flares as the pulse arrives: a leaf on the way out, a root tip on the way in.
                    float arrive = (p - 0.90f) / 0.10f;
                    if (arrive > 0) {
                        on(inward ? tip : leaf, 1f);
                        float bright = (float) Math.sin(Math.PI * Math.min(1, arrive));
                        fill.setColor(alpha(lit, weight * bright * 0.32f));
                        canvas.drawCircle(atX, atY, thin * 4.0f, fill);
                        fill.setColor(alpha(ink, weight * bright));
                        canvas.drawCircle(atX, atY, thin * 1.6f, fill);
                    }
                }

                if (festive) {
                    on(leaves[top], 1f);
                    star(canvas, atX, atY - thin * 4, thin * 7f);
                }

                // The low branch, and whoever has come to sit on it.
                float px = sx(PERCH_X), py = sy(PERCH_Y), qx = sx(PERCH_TO_X), qy = sy(PERCH_TO_Y);
                shape.rewind();
                shape.moveTo(px, py);
                shape.quadTo((px + qx) / 2, py - r * 0.026f, qx, qy);
                stroke.setStrokeWidth(thin * 2.4f);
                stroke.setColor(alpha(mix(steel, accent, 0.5f), 0.95f));
                canvas.drawPath(shape, stroke);
                fill.setColor(alpha(accent, 0.18f));
                canvas.drawCircle(qx, qy, thin * 3.6f, fill);
                fill.setColor(accent);
                canvas.drawCircle(qx, qy, thin * 1.7f, fill);

                // A bird flies in when its person is recognised and leaves when the turn is over.
                if (wanted != NOBODY && (bird == wanted || landed <= 0.01f)) bird = wanted;
                boolean stay = wanted != NOBODY && bird == wanted;
                landed = Math.max(0, Math.min(1, landed + (stay ? dt / 1.5f : -dt / 1.1f)));
                if (bird != NOBODY && landed > 0.01f) {
                    float glide = 1f - (1f - landed) * (1f - landed) * (1f - landed);
                    float seatX = sx(SEAT_X), seatY = sy(SEAT_Y);
                    float startX = cx + r * 1.02f, startY = mid - r * 1.02f;
                    float bx = startX + (seatX - startX) * glide;
                    float by = startY + (seatY - startY) * glide - (float) Math.sin(Math.PI * glide) * r * 0.10f;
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
            fill.setColor(alpha(GOLD, 0.14f));
            canvas.drawCircle(x, y, big * 1.35f, fill);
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
