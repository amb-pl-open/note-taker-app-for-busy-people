package com.jot.notes;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.TextView;

/** Typefaces + reading-size preference. Atkinson Hyperlegible is the default reading font. */
final class Fonts {
    static final String PREFS = "jot_prefs";
    static final float[] SCALES = {0.9f, 1.0f, 1.15f, 1.3f};
    static final String[] SIZE_NAMES = {"Small", "Medium", "Large", "X-Large"};

    private static Typeface regular, bold, mono;
    private static float scale = 1f;

    private Fonts() { }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    static void reload(Context c) { regular = null; load(c); }

    static void load(Context c) {
        if (regular != null) return;
        SharedPreferences p = prefs(c);
        boolean hyper = !"system".equals(p.getString("font", "hyper"));
        try {
            mono = Typeface.createFromAsset(c.getAssets(), "fonts/mono_regular.ttf");
        } catch (RuntimeException e) {
            mono = Typeface.MONOSPACE;
        }
        regular = null;
        if (hyper) {
            try {
                regular = Typeface.createFromAsset(c.getAssets(), "fonts/reading_regular.ttf");
                bold = Typeface.createFromAsset(c.getAssets(), "fonts/reading_bold.ttf");
            } catch (RuntimeException e) {
                regular = null;
            }
        }
        if (regular == null) {
            regular = Typeface.create("sans-serif", Typeface.NORMAL);
            bold = Typeface.create("sans-serif", Typeface.BOLD);
        }
        int size = p.getInt("size", 1);
        scale = SCALES[Math.max(0, Math.min(SCALES.length - 1, size))];
    }

    static Typeface regular(Context c) { load(c); return regular; }
    static Typeface bold(Context c) { load(c); return bold; }
    static Typeface mono(Context c) { load(c); return mono; }

    static float sp(Context c, float base) { load(c); return base * scale; }

    static TextView text(Context c, CharSequence s, float sizeSp, boolean isBold, int color) {
        TextView tv = new TextView(c);
        tv.setText(s);
        style(tv, sizeSp, isBold);
        tv.setTextColor(color);
        return tv;
    }

    static void style(TextView tv, float sizeSp, boolean isBold) {
        Context c = tv.getContext();
        tv.setTypeface(isBold ? bold(c) : regular(c));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(c, sizeSp));
        tv.setLineSpacing(0f, 1.22f);
    }

    static void styleMono(TextView tv, float sizeSp) {
        Context c = tv.getContext();
        tv.setTypeface(mono(c));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(c, sizeSp));
        tv.setLineSpacing(0f, 1.3f);
    }
}
