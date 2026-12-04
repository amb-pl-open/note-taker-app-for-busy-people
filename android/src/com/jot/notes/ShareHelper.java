package com.jot.notes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.List;

/** Share sheet whose options depend on the note type. */
final class ShareHelper {
    private ShareHelper() { }

    private interface Action { void run(boolean withTime); }

    private static final class Option {
        final String title, hint; final Action action;
        Option(String title, String hint, Action action) { this.title = title; this.hint = hint; this.action = action; }
    }

    static void show(final Activity a, final Note n) {
        final Context c = a;
        Option[] options = optionsFor(a, n);

        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(c, 22);
        root.setPadding(pad, pad, pad, Ui.dp(c, 12));

        TextView head = Fonts.text(c, "Share " + Note.typeName(n.type).toLowerCase(), 21, true, Ui.color(c, R.color.text));
        root.addView(head);
        TextView sub = Fonts.text(c, n.displayTitle(), 15, false, Ui.color(c, R.color.text_dim));
        sub.setMaxLines(2);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        root.addView(sub, Ui.lp(-1, -2, 0, Ui.dp(c, 2), 0, Ui.dp(c, 10)));

        final CheckBox ts = new CheckBox(c);
        ts.setText("Include timestamp");
        Fonts.style(ts, 15.5f, false);
        ts.setTextColor(Ui.color(c, R.color.text));
        ts.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.color(c, R.color.accent)));
        ts.setChecked(Fonts.prefs(c).getBoolean("share_ts", true));
        ts.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                Fonts.prefs(c).edit().putBoolean("share_ts", on).apply();
            }
        });
        root.addView(ts, Ui.lp(-1, -2, -Ui.dp(c, 6), 0, 0, Ui.dp(c, 8)));

        ScrollView sv = new ScrollView(c);
        sv.addView(root);
        final AlertDialog d = new AlertDialog.Builder(a, R.style.DialogTheme).setView(sv).create();

        for (final Option o : options) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.VERTICAL);
            int rp = Ui.dp(c, 14);
            row.setPadding(rp, Ui.dp(c, 12), rp, Ui.dp(c, 12));
            row.setBackground(Ui.ripple(c, Ui.rounded(Ui.color(c, R.color.surface_alt), Ui.dp(c, 14)), Ui.dp(c, 14)));
            row.setClickable(true);
            row.addView(Fonts.text(c, o.title, 16.5f, true, Ui.color(c, R.color.text)));
            TextView h = Fonts.text(c, o.hint, 14, false, Ui.color(c, R.color.text_dim));
            row.addView(h, Ui.lp(-1, -2, 0, Ui.dp(c, 2), 0, 0));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    d.dismiss();
                    o.action.run(ts.isChecked());
                }
            });
            root.addView(row, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, -2, 0, 0, 0, Ui.dp(c, 8)));
        }
        d.show();
    }

    private static Option[] optionsFor(final Activity a, final Note n) {
        final String subject = n.displayTitle();
        switch (n.type) {
            case Note.CHECKLIST:
                return new Option[]{
                        new Option("Share checklist", "☐ / ☑ list — reads well in WhatsApp, SMS, email",
                                new Action() { public void run(boolean t) { shareText(a, subject, checklistText(a, n, t, false)); } }),
                        new Option("Share only what's left", "Just the unchecked items — handy for errands",
                                new Action() { public void run(boolean t) { shareText(a, subject, checklistText(a, n, t, true)); } }),
                        new Option("Share as Markdown file (.md)", "Opens as a real checklist in Notion, Obsidian, GitHub",
                                new Action() { public void run(boolean t) { shareFile(a, subject, fileName(n, ".md"), checklistMarkdown(a, n, t)); } }),
                        new Option("Copy to clipboard", "Paste anywhere",
                                new Action() { public void run(boolean t) { copy(a, checklistText(a, n, t, false)); } }),
                };
            case Note.LINK:
                return new Option[]{
                        new Option("Share link", "Only the URL — chat apps show a rich preview",
                                new Action() { public void run(boolean t) { shareText(a, subject, normalizeUrl(n.url)); } }),
                        new Option("Share link with notes", "Title, URL and your notes together",
                                new Action() { public void run(boolean t) { shareText(a, subject, linkText(a, n, t)); } }),
                        new Option("Open in browser", Note.hostOf(n.url),
                                new Action() { public void run(boolean t) { openUrl(a, n.url); } }),
                        new Option("Copy link", "Paste anywhere",
                                new Action() { public void run(boolean t) { copy(a, normalizeUrl(n.url)); } }),
                };
            case Note.CODE:
                return new Option[]{
                        new Option("Share as formatted message", "Wrapped in ``` — shows monospace in WhatsApp, Slack, Telegram, Discord",
                                new Action() { public void run(boolean t) { shareText(a, subject, codeText(a, n, t)); } }),
                        new Option("Share as text file", "Keeps indentation exact — for email, Drive, chat attachments",
                                new Action() { public void run(boolean t) { shareFile(a, subject, fileName(n, ".txt"), n.body); } }),
                        new Option("Copy code", "Raw code only, no title or timestamp",
                                new Action() { public void run(boolean t) { copy(a, n.body); } }),
                };
            default:
                return new Option[]{
                        new Option("Share as message", "Plain text — WhatsApp, Telegram, SMS, email",
                                new Action() { public void run(boolean t) { shareText(a, subject, plainText(a, n, t)); } }),
                        new Option("Share as text file (.txt)", "An attachment — for email, Drive, Slack",
                                new Action() { public void run(boolean t) { shareFile(a, subject, fileName(n, ".txt"), plainText(a, n, t)); } }),
                        new Option("Copy to clipboard", "Paste anywhere",
                                new Action() { public void run(boolean t) { copy(a, plainText(a, n, t)); } }),
                };
        }
    }

    // ---- text builders (package-private so they can be unit tested) ----

    private static String header(Context c, Note n, boolean withTime) {
        StringBuilder sb = new StringBuilder();
        if (!n.title.trim().isEmpty()) sb.append(n.title.trim()).append('\n');
        if (withTime) sb.append("🕒 ").append(TimeFmt.stamp(c, n.created)).append('\n');
        if (sb.length() > 0) sb.append('\n');
        return sb.toString();
    }

    static String plainText(Context c, Note n, boolean withTime) {
        return (header(c, n, withTime) + n.body.trim()).trim();
    }

    static String checklistText(Context c, Note n, boolean withTime, boolean onlyOpen) {
        StringBuilder sb = new StringBuilder(header(c, n, withTime));
        List<Note.Item> items = n.items();
        int shown = 0;
        for (Note.Item it : items) {
            if (onlyOpen && it.done) continue;
            sb.append(it.done ? "☑ " : "☐ ").append(it.text).append('\n');
            shown++;
        }
        if (onlyOpen && shown == 0 && !items.isEmpty()) sb.append("All done ✅\n");
        if (!onlyOpen && !items.isEmpty()) {
            sb.append('\n').append(n.doneCount()).append(" of ").append(items.size()).append(" done");
        }
        return sb.toString().trim();
    }

    static String checklistMarkdown(Context c, Note n, boolean withTime) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(n.displayTitle()).append("\n\n");
        if (withTime) sb.append("_").append(TimeFmt.stamp(c, n.created)).append("_\n\n");
        for (Note.Item it : n.items()) sb.append(it.done ? "- [x] " : "- [ ] ").append(it.text).append('\n');
        return sb.toString();
    }

    static String linkText(Context c, Note n, boolean withTime) {
        StringBuilder sb = new StringBuilder();
        if (!n.title.trim().isEmpty()) sb.append(n.title.trim()).append('\n');
        sb.append(normalizeUrl(n.url)).append('\n');
        if (!n.body.trim().isEmpty()) sb.append('\n').append(n.body.trim()).append('\n');
        if (withTime) sb.append("\n🕒 Saved ").append(TimeFmt.stamp(c, n.created));
        return sb.toString().trim();
    }

    static String codeText(Context c, Note n, boolean withTime) {
        return (header(c, n, withTime) + "```\n" + n.body.replaceAll("\\s+$", "") + "\n```").trim();
    }

    static String normalizeUrl(String url) {
        String u = url.trim();
        if (u.isEmpty()) return u;
        if (!u.matches("(?i)^[a-z][a-z0-9+.-]*:.*")) u = "https://" + u;
        return u;
    }

    static String fileName(Note n, String ext) {
        String base = n.displayTitle().replaceAll("[^A-Za-z0-9 _-]", "").trim().replaceAll("\\s+", "_");
        if (base.length() > 40) base = base.substring(0, 40);
        if (base.isEmpty()) base = "note";
        return base + ext;
    }

    // ---- intents ----

    static void shareText(Activity a, String subject, String text) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        if (subject != null && !subject.isEmpty()) i.putExtra(Intent.EXTRA_SUBJECT, subject);
        try {
            a.startActivity(Intent.createChooser(i, "Share via"));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(a, "No app available to share with", Toast.LENGTH_SHORT).show();
        }
    }

    static void shareFile(Activity a, String subject, String name, String content) {
        try {
            File dir = new File(a.getCacheDir(), "shared");
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("mkdir failed");
            File[] old = dir.listFiles();
            if (old != null) for (File f : old) {
                if (System.currentTimeMillis() - f.lastModified() > 3600_000L) f.delete();
            }
            File f = new File(dir, name);
            Writer w = new OutputStreamWriter(new FileOutputStream(f), "UTF-8");
            try { w.write(content); } finally { w.close(); }

            Uri uri = NoteFileProvider.uriFor(name);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            if (subject != null) i.putExtra(Intent.EXTRA_SUBJECT, subject);
            i.setClipData(ClipData.newRawUri(name, uri));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent chooser = Intent.createChooser(i, "Share file via");
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(chooser);
        } catch (IOException e) {
            Toast.makeText(a, "Couldn't prepare file: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } catch (ActivityNotFoundException e) {
            Toast.makeText(a, "No app available to share with", Toast.LENGTH_SHORT).show();
        }
    }

    static void copy(Context c, String text) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Jot note", text));
            Toast.makeText(c, "Copied", Toast.LENGTH_SHORT).show();
        }
    }

    static void openUrl(Context c, String url) {
        String u = normalizeUrl(url);
        if (u.isEmpty()) {
            Toast.makeText(c, "Add a URL first", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(c, "No browser found", Toast.LENGTH_SHORT).show();
        }
    }
}
