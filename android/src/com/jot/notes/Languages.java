package com.jot.notes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * Voice languages. "" means phone default (no language is forced on the recogniser).
 * The list comes from the phone's speech service when it reports one, else a broad built-in list.
 */
final class Languages {
    private Languages() { }

    static final String[] BUILT_IN = {
            "af-ZA", "am-ET", "ar-AE", "ar-EG", "ar-SA", "as-IN", "az-AZ", "bg-BG", "bn-BD", "bn-IN", "ca-ES",
            "cs-CZ", "da-DK", "de-AT", "de-CH", "de-DE", "el-GR", "en-AU", "en-CA", "en-GB", "en-IE", "en-IN",
            "en-NZ", "en-PH", "en-SG", "en-US", "en-ZA", "es-AR", "es-CO", "es-ES", "es-MX", "es-US", "et-EE",
            "eu-ES", "fa-IR", "fi-FI", "fil-PH", "fr-BE", "fr-CA", "fr-CH", "fr-FR", "gl-ES", "gu-IN", "he-IL",
            "hi-IN", "hr-HR", "hu-HU", "hy-AM", "id-ID", "is-IS", "it-IT", "ja-JP", "jv-ID", "ka-GE", "kk-KZ",
            "km-KH", "kn-IN", "ko-KR", "lo-LA", "lt-LT", "lv-LV", "mk-MK", "ml-IN", "mn-MN", "mr-IN", "ms-MY",
            "my-MM", "nb-NO", "ne-NP", "nl-BE", "nl-NL", "or-IN", "pa-IN", "pl-PL", "pt-BR", "pt-PT", "ro-RO",
            "ru-RU", "si-LK", "sk-SK", "sl-SI", "sq-AL", "sr-RS", "su-ID", "sv-SE", "sw-KE", "sw-TZ", "ta-IN",
            "ta-LK", "ta-SG", "te-IN", "th-TH", "tr-TR", "uk-UA", "ur-IN", "ur-PK", "uz-UZ", "vi-VN", "zh-CN",
            "zh-HK", "zh-TW", "zu-ZA"
    };

    interface Chosen { void onChosen(String tag); }

    private static SharedPreferences p(Context c) { return Fonts.prefs(c); }

    static String current(Context c) { return p(c).getString("voice_lang", ""); }

    static String deviceTag() { return Locale.getDefault().toLanguageTag(); }

    /** The language actually being spoken: the chosen one, or the phone's own. */
    static String effective(Context c) {
        String t = current(c);
        return t.isEmpty() ? deviceTag() : t;
    }

    static void choose(Context c, String tag) {
        SharedPreferences.Editor e = p(c).edit().putString("voice_lang", tag);
        if (!tag.isEmpty()) {
            ArrayList<String> recent = new ArrayList<String>();
            recent.add(tag);
            for (String r : recent(c)) if (!r.equals(tag) && recent.size() < 4) recent.add(r);
            e.putString("voice_recent", join(recent));
        }
        e.apply();
    }

    static List<String> recent(Context c) { return split(p(c).getString("voice_recent", "")); }

    private static String join(List<String> l) {
        StringBuilder sb = new StringBuilder();
        for (String s : l) { if (sb.length() > 0) sb.append(','); sb.append(s); }
        return sb.toString();
    }

    private static List<String> split(String s) {
        ArrayList<String> out = new ArrayList<String>();
        if (s == null || s.isEmpty()) return out;
        for (String t : s.split(",")) if (!t.trim().isEmpty()) out.add(t.trim());
        return out;
    }

    /** Languages the phone's speech service reported earlier, or the built-in list. */
    static List<String> available(Context c) {
        List<String> cached = split(p(c).getString("voice_langs", ""));
        ArrayList<String> out = new ArrayList<String>();
        LinkedHashSet<String> seen = new LinkedHashSet<String>();
        for (String t : cached.isEmpty() ? java.util.Arrays.asList(BUILT_IN) : cached) {
            if (seen.add(t.toLowerCase(Locale.ROOT))) out.add(t);
        }
        return out;
    }

    static boolean fromDevice(Context c) { return !p(c).getString("voice_langs", "").isEmpty(); }

    /** Ask the speech service which languages it supports (answers asynchronously, may never answer). */
    static void refresh(final Context c, final Runnable onUpdate) {
        Intent i = RecognizerIntent.getVoiceDetailsIntent(c);
        if (i == null) {
            i = new Intent(RecognizerIntent.ACTION_GET_LANGUAGE_DETAILS);
            i.setPackage("com.google.android.googlequicksearchbox");
        }
        try {
            c.sendOrderedBroadcast(i, null, new BroadcastReceiver() {
                @Override public void onReceive(Context ctx, Intent intent) {
                    Bundle b = getResultExtras(true);
                    ArrayList<String> l = b == null ? null : b.getStringArrayList(RecognizerIntent.EXTRA_SUPPORTED_LANGUAGES);
                    if (l != null && l.size() > 3) {
                        p(c).edit().putString("voice_langs", join(l)).apply();
                        if (onUpdate != null) onUpdate.run();
                    }
                }
            }, null, Activity.RESULT_OK, null, null);
        } catch (RuntimeException ignored) { }
    }

    // ---- names ----

    private static Locale locale(String tag) {
        String t = tag.replace('_', '-');
        if (t.startsWith("cmn-")) t = "zh-" + t.substring(4);
        if (t.startsWith("yue-")) t = "zh-" + t.substring(4);
        return Locale.forLanguageTag(t);
    }

    private static String cap(String s, Locale l) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(l) + s.substring(1);
    }

    static String englishName(String tag) {
        if (tag.isEmpty()) return "Phone default";
        if (tag.startsWith("yue")) return "Cantonese (Hong Kong)";
        Locale l = locale(tag);
        String n = l.getDisplayName(Locale.ENGLISH);
        return n.isEmpty() ? tag : n;
    }

    static String nativeName(String tag) {
        if (tag.startsWith("yue")) return "粵語 (香港)";
        Locale l = locale(tag);
        String n = l.getDisplayName(l);
        return n.isEmpty() ? tag : cap(n, l);
    }

    /** Short label for buttons: "Phone default (English, India)" or "తెలుగు (భారతదేశం)". */
    static String label(Context c) {
        String t = current(c);
        if (t.isEmpty()) return "Phone default · " + nativeName(deviceTag());
        return nativeName(t);
    }

    // ---- punctuation that suits the language's script ----

    private static String lang(String tag) {
        int i = tag.indexOf('-');
        return (i < 0 ? tag : tag.substring(0, i)).toLowerCase(Locale.ROOT);
    }

    static boolean noSpaces(String tag) {
        String l = lang(tag);
        return l.equals("zh") || l.equals("ja") || l.equals("cmn") || l.equals("yue");
    }

    static String sentenceEnd(String tag) {
        String l = lang(tag);
        if (noSpaces(tag)) return "。";
        if (l.equals("th") || l.equals("lo") || l.equals("km") || l.equals("my")) return "";
        if (l.equals("hi") || l.equals("mr") || l.equals("ne") || l.equals("sa") || l.equals("bn")
                || l.equals("as") || l.equals("pa")) return "।";
        if (l.equals("ur")) return "۔";
        return ".";
    }

    static boolean isTerminal(char ch) { return ".!?।॥。！？۔؟…".indexOf(ch) >= 0; }

    // ---- picker ----

    static void showPicker(final Activity a, final Chosen chosen) {
        final Context c = a;
        final int cText = Ui.color(c, R.color.text), cDim = Ui.color(c, R.color.text_dim), cAccent = Ui.color(c, R.color.accent);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(c, 20);
        root.setPadding(pad, pad, pad, 0);
        root.addView(Fonts.text(c, "Voice language", 21, true, cText));
        final TextView sourceTv = Fonts.text(c, "", 13.5f, false, cDim);
        root.addView(sourceTv, Ui.lp(-1, -2, 0, Ui.dp(c, 2), 0, Ui.dp(c, 10)));

        final EditText search = new EditText(c);
        Fonts.style(search, 16, false);
        search.setLineSpacing(0f, 1f);
        search.setHint("Search languages");
        search.setHintTextColor(cDim);
        search.setTextColor(cText);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setBackground(Ui.rounded(Ui.color(c, R.color.surface_alt), Ui.dp(c, 12)));
        search.setPadding(Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 14), Ui.dp(c, 10));
        root.addView(search, Ui.lp(-1, -2));

        final ListView list = new ListView(c);
        list.setDivider(null);
        root.addView(list, Ui.lp(-1, Ui.dp(c, 400), 0, Ui.dp(c, 8), 0, 0));

        final AlertDialog d = new AlertDialog.Builder(a, R.style.DialogTheme).setView(root)
                .setNegativeButton("Cancel", null).create();

        // rows: header rows have tag == null
        final ArrayList<String[]> rows = new ArrayList<String[]>();
        final String selected = current(c);
        final BaseAdapter adapter = new BaseAdapter() {
            public int getCount() { return rows.size(); }
            public Object getItem(int i) { return rows.get(i); }
            public long getItemId(int i) { return i; }
            public boolean isEnabled(int i) { return rows.get(i)[0] != null; }
            public int getViewTypeCount() { return 2; }
            public int getItemViewType(int i) { return rows.get(i)[0] == null ? 0 : 1; }
            public View getView(int i, View v, ViewGroup parent) {
                String[] r = rows.get(i);
                if (r[0] == null) {
                    TextView h = v instanceof TextView ? (TextView) v : Fonts.text(c, "", 12.5f, true, cDim);
                    h.setText(r[1]);
                    h.setLetterSpacing(0.08f);
                    h.setPadding(Ui.dp(c, 4), Ui.dp(c, 14), 0, Ui.dp(c, 4));
                    return h;
                }
                LinearLayout row;
                TextView t1, t2;
                if (v instanceof LinearLayout) {
                    row = (LinearLayout) v;
                    t1 = (TextView) row.getChildAt(0);
                    t2 = (TextView) row.getChildAt(1);
                } else {
                    row = new LinearLayout(c);
                    row.setOrientation(LinearLayout.VERTICAL);
                    row.setPadding(Ui.dp(c, 12), Ui.dp(c, 10), Ui.dp(c, 12), Ui.dp(c, 10));
                    t1 = Fonts.text(c, "", 16.5f, true, cText);
                    t2 = Fonts.text(c, "", 13.5f, false, cDim);
                    row.addView(t1);
                    row.addView(t2);
                }
                boolean sel = r[0].equals(selected);
                t1.setText(r[1] + (sel ? "  ✓" : ""));
                t1.setTextColor(sel ? cAccent : cText);
                t2.setText(r[2]);
                row.setBackground(sel ? Ui.rounded(Ui.alpha(cAccent, 0x1F), Ui.dp(c, 12)) : Ui.ripple(c, null, Ui.dp(c, 12)));
                return row;
            }
        };
        list.setAdapter(adapter);

        final Runnable rebuild = new Runnable() {
            public void run() {
                String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
                rows.clear();
                List<String> all = available(c);
                sourceTv.setText(fromDevice(c)
                        ? all.size() + " languages supported by your phone's speech service"
                        : "Common languages — availability depends on your phone's speech service");
                if (q.isEmpty()) {
                    rows.add(new String[]{"", "Phone default", "Follows your phone: " + nativeName(deviceTag())
                            + " · " + englishName(deviceTag())});
                    List<String> rec = recent(c);
                    if (!rec.isEmpty()) {
                        rows.add(new String[]{null, "RECENT"});
                        for (String t : rec) rows.add(row(t));
                    }
                    rows.add(new String[]{null, "ALL LANGUAGES"});
                }
                ArrayList<String[]> matches = new ArrayList<String[]>();
                for (String t : all) {
                    String[] r = row(t);
                    if (q.isEmpty() || r[1].toLowerCase(Locale.ROOT).contains(q) || r[2].toLowerCase(Locale.ROOT).contains(q)) {
                        matches.add(r);
                    }
                }
                Collections.sort(matches, new Comparator<String[]>() {
                    public int compare(String[] x, String[] y) { return x[2].compareToIgnoreCase(y[2]); }
                });
                rows.addAll(matches);
                if (!q.isEmpty() && matches.isEmpty()) {
                    // Allow any BCP-47 tag typed directly, e.g. "sw-KE".
                    if (q.matches("[a-z]{2,3}(-[a-z0-9]{2,8})*")) rows.add(row(q));
                    else rows.add(new String[]{null, "NO MATCH"});
                }
                adapter.notifyDataSetChanged();
            }
        };
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
            public void onTextChanged(CharSequence s, int x, int y, int z) { }
            public void afterTextChanged(Editable s) { rebuild.run(); }
        });
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View view, int pos, long id) {
                String tag = rows.get(pos)[0];
                if (tag == null) return;
                choose(c, tag);
                d.dismiss();
                chosen.onChosen(tag);
            }
        });
        rebuild.run();
        refresh(c, new Runnable() { public void run() { if (d.isShowing()) rebuild.run(); } });
        d.show();
    }

    private static String[] row(String tag) {
        String en = englishName(tag);
        String nat = nativeName(tag);
        return new String[]{tag, nat, (nat.equalsIgnoreCase(en) ? "" : en + " · ") + tag};
    }
}
