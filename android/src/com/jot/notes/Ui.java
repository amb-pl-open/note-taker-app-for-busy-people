package com.jot.notes;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    private Ui() { }

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    static int color(Context c, int res) { return c.getColor(res); }

    static boolean isDark(Context c) {
        return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    static int alpha(int color, int a) { return (color & 0x00FFFFFF) | (a << 24); }

    static GradientDrawable rounded(int fill, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radiusPx);
        return g;
    }

    static GradientDrawable rounded(int fill, float radiusPx, int stroke, int strokeW) {
        GradientDrawable g = rounded(fill, radiusPx);
        g.setStroke(strokeW, stroke);
        return g;
    }

    static Drawable ripple(Context c, Drawable content, float radiusPx) {
        return new RippleDrawable(ColorStateList.valueOf(color(c, R.color.ripple)), content,
                rounded(0xFFFFFFFF, radiusPx));
    }

    static int typeColor(Context c, int type) {
        switch (type) {
            case Note.CHECKLIST: return color(c, R.color.type_checklist);
            case Note.LINK: return color(c, R.color.type_link);
            case Note.CODE: return color(c, R.color.type_code);
            case Note.VOICE: return color(c, R.color.type_voice);
            default: return color(c, R.color.type_text);
        }
    }

    static TextView badge(Context c, int type, String label) {
        int col = typeColor(c, type);
        TextView b = Fonts.text(c, label.toUpperCase(), 11.5f, true, col);
        b.setLetterSpacing(0.06f);
        b.setBackground(rounded(alpha(col, 0x26), dp(c, 8)));
        b.setPadding(dp(c, 9), dp(c, 3), dp(c, 9), dp(c, 3));
        b.setLineSpacing(0f, 1f);
        return b;
    }

    static ImageView iconButton(Context c, int drawable, int tint, String desc) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(drawable);
        iv.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        int pad = dp(c, 11);
        iv.setPadding(pad, pad, pad, pad);
        iv.setContentDescription(desc);
        iv.setBackground(ripple(c, null, dp(c, 24)));
        iv.setClickable(true);
        int size = dp(c, 48);
        iv.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        return iv;
    }

    static void tint(ImageView iv, int color) { iv.setColorFilter(color, PorterDuff.Mode.SRC_IN); }

    static View spacer(Context c) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        return v;
    }

    static void styleWindow(Activity a) {
        Window w = a.getWindow();
        int bg = color(a, R.color.bg);
        w.setStatusBarColor(bg);
        w.setNavigationBarColor(bg);
        if (!isDark(a)) {
            int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) flags |= 0x00000010; // SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            w.getDecorView().setSystemUiVisibility(flags);
        }
    }

    static void showKeyboard(final View v) {
        v.requestFocus();
        v.postDelayed(new Runnable() {
            @Override public void run() {
                InputMethodManager imm = (InputMethodManager) v.getContext()
                        .getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 120);
    }

    static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }

    static LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(l, t, r, b);
        return p;
    }
}
