package com.jot.notes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;

public class MainActivity extends Activity {
    private NoteDb db;
    private ListView list;
    private EditText search, jot;
    private ImageView clearSearch, micBtn, sendBtn;
    private LinearLayout chipRow;
    private TextView emptyView, countView;
    private int filter = -1;
    private final ArrayList<Note> notes = new ArrayList<Note>();
    private NotesAdapter adapter;

    private int cText, cDim, cSurface, cBorder, cAccent, cOnAccent, cBg;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Fonts.load(this);
        Ui.styleWindow(this);
        db = NoteDb.get(this);
        cText = Ui.color(this, R.color.text);
        cDim = Ui.color(this, R.color.text_dim);
        cSurface = Ui.color(this, R.color.surface);
        cBorder = Ui.color(this, R.color.border);
        cAccent = Ui.color(this, R.color.accent);
        cOnAccent = Ui.color(this, R.color.on_accent);
        cBg = Ui.color(this, R.color.bg);
        if (state != null) filter = state.getInt("filter", -1);
        buildUi();
        if (state == null) handleIncoming(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIncoming(intent);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("filter", filter);
    }

    @Override protected void onResume() {
        super.onResume();
        reload();
    }

    // ---------------------------------------------------------------- UI

    private void buildUi() {
        final Context c = this;
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(cBg);

        // Header
        LinearLayout header = new LinearLayout(c);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(c, 22), Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 4));
        LinearLayout titles = new LinearLayout(c);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.addView(Fonts.text(c, "Notes", 31, true, cText));
        countView = Fonts.text(c, "", 14.5f, false, cDim);
        titles.addView(countView);
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView settings = Ui.iconButton(c, R.drawable.ic_text, cText, "Reading settings");
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSettings(); }
        });
        header.addView(settings);
        root.addView(header);

        // Search
        LinearLayout searchBox = new LinearLayout(c);
        searchBox.setGravity(Gravity.CENTER_VERTICAL);
        searchBox.setBackground(Ui.rounded(cSurface, Ui.dp(c, 16), cBorder, Ui.dp(c, 1)));
        searchBox.setPadding(Ui.dp(c, 14), 0, Ui.dp(c, 4), 0);
        ImageView sIcon = new ImageView(c);
        sIcon.setImageResource(R.drawable.ic_search);
        Ui.tint(sIcon, cDim);
        searchBox.addView(sIcon, Ui.lp(Ui.dp(c, 22), Ui.dp(c, 22)));
        search = new EditText(c);
        Fonts.style(search, 16.5f, false);
        search.setLineSpacing(0f, 1f);
        search.setHint("Search notes");
        search.setHintTextColor(cDim);
        search.setTextColor(cText);
        search.setBackground(null);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setPadding(Ui.dp(c, 10), Ui.dp(c, 12), Ui.dp(c, 4), Ui.dp(c, 12));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
            public void onTextChanged(CharSequence s, int a, int b, int d) { }
            public void afterTextChanged(Editable s) {
                clearSearch.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                reload();
            }
        });
        searchBox.addView(search, new LinearLayout.LayoutParams(0, -2, 1f));
        clearSearch = Ui.iconButton(c, R.drawable.ic_close, cDim, "Clear search");
        clearSearch.setVisibility(View.GONE);
        clearSearch.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { search.setText(""); }
        });
        searchBox.addView(clearSearch);
        root.addView(searchBox, Ui.lp(-1, -2, Ui.dp(c, 16), Ui.dp(c, 10), Ui.dp(c, 16), Ui.dp(c, 4)));

        // Filter chips
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        chipRow = new LinearLayout(c);
        chipRow.setPadding(Ui.dp(c, 16), Ui.dp(c, 8), Ui.dp(c, 16), Ui.dp(c, 8));
        hs.addView(chipRow);
        root.addView(hs);
        buildChips();

        // List + empty state
        FrameLayout frame = new FrameLayout(c);
        list = new ListView(c);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setSelector(new ColorDrawable(0));
        list.setClipToPadding(false);
        list.setPadding(Ui.dp(c, 14), Ui.dp(c, 4), Ui.dp(c, 14), Ui.dp(c, 12));
        list.setVerticalScrollBarEnabled(false);
        adapter = new NotesAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) { openEditor(notes.get(pos).id); }
        });
        list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> p, View v, int pos, long id) {
                showNoteMenu(notes.get(pos));
                return true;
            }
        });
        frame.addView(list, new FrameLayout.LayoutParams(-1, -1));
        emptyView = Fonts.text(c, "", 16.5f, false, cDim);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(Ui.dp(c, 40), 0, Ui.dp(c, 40), Ui.dp(c, 60));
        frame.addView(emptyView, new FrameLayout.LayoutParams(-1, -1));
        root.addView(frame, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Bottom quick-jot bar
        View hair = new View(c);
        hair.setBackgroundColor(cBorder);
        root.addView(hair, Ui.lp(-1, Math.max(1, Ui.dp(c, 1) / 2 + 1)));
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.BOTTOM);
        bar.setPadding(Ui.dp(c, 12), Ui.dp(c, 10), Ui.dp(c, 8), Ui.dp(c, 10));
        ImageView add = new ImageView(c);
        add.setImageResource(R.drawable.ic_add);
        Ui.tint(add, cOnAccent);
        int ap = Ui.dp(c, 12);
        add.setPadding(ap, ap, ap, ap);
        add.setBackground(Ui.ripple(c, Ui.rounded(cAccent, Ui.dp(c, 16)), Ui.dp(c, 16)));
        add.setContentDescription("New note");
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showNewPicker(); }
        });
        bar.addView(add, Ui.lp(Ui.dp(c, 50), Ui.dp(c, 50)));
        jot = new EditText(c);
        Fonts.style(jot, 16.5f, false);
        jot.setHint("Jot something down…");
        jot.setHintTextColor(cDim);
        jot.setTextColor(cText);
        jot.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);
        jot.setMaxLines(5);
        jot.setMinHeight(Ui.dp(c, 50));
        jot.setGravity(Gravity.CENTER_VERTICAL);
        jot.setBackground(Ui.rounded(cSurface, Ui.dp(c, 16), cBorder, Ui.dp(c, 1)));
        jot.setPadding(Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 14), Ui.dp(c, 10));
        LinearLayout.LayoutParams jotLp = new LinearLayout.LayoutParams(0, -2, 1f);
        jotLp.setMargins(Ui.dp(c, 10), 0, Ui.dp(c, 2), 0);
        bar.addView(jot, jotLp);
        micBtn = Ui.iconButton(c, R.drawable.ic_mic, Ui.typeColor(c, Note.VOICE), "Voice note (speech to text)");
        micBtn.setLayoutParams(Ui.lp(Ui.dp(c, 50), Ui.dp(c, 50)));
        micBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startVoiceNote(); }
        });
        bar.addView(micBtn);
        sendBtn = Ui.iconButton(c, R.drawable.ic_send, cAccent, "Save jot");
        sendBtn.setLayoutParams(Ui.lp(Ui.dp(c, 50), Ui.dp(c, 50)));
        sendBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { quickJot(); }
        });
        sendBtn.setVisibility(View.GONE);
        bar.addView(sendBtn);
        // Like a chat app: mic when the box is empty, send once you've typed something.
        jot.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
            public void onTextChanged(CharSequence s, int a, int b, int d) { }
            public void afterTextChanged(Editable s) {
                boolean has = s.toString().trim().length() > 0;
                sendBtn.setVisibility(has ? View.VISIBLE : View.GONE);
                micBtn.setVisibility(has ? View.GONE : View.VISIBLE);
            }
        });
        root.addView(bar);

        setContentView(root);
    }

    private void buildChips() {
        chipRow.removeAllViews();
        String[] labels = {"All", Note.TYPE_PLURALS[0], Note.TYPE_PLURALS[1], Note.TYPE_PLURALS[2], Note.TYPE_PLURALS[3], Note.TYPE_PLURALS[4]};
        for (int i = 0; i < labels.length; i++) {
            final int type = i - 1;
            boolean sel = filter == type;
            int col = type < 0 ? cAccent : Ui.typeColor(this, type);
            TextView chip = Fonts.text(this, labels[i], 15, sel, sel ? (type < 0 ? cOnAccent : cBg) : cText);
            chip.setLineSpacing(0f, 1f);
            chip.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
            chip.setBackground(Ui.ripple(this, sel ? Ui.rounded(col, Ui.dp(this, 20))
                    : Ui.rounded(cSurface, Ui.dp(this, 20), cBorder, Ui.dp(this, 1)), Ui.dp(this, 20)));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    filter = type;
                    buildChips();
                    reload();
                }
            });
            chipRow.addView(chip, Ui.lp(-2, -2, 0, 0, Ui.dp(this, 8), 0));
        }
    }

    private boolean sortByUpdated() { return "updated".equals(Fonts.prefs(this).getString("sort", "created")); }

    private void reload() {
        String q = search.getText().toString();
        List<Note> l = db.list(filter, q, sortByUpdated());
        notes.clear();
        notes.addAll(l);
        adapter.notifyDataSetChanged();
        int total = db.count();
        countView.setText(total == 0 ? "No notes yet" : total + (total == 1 ? " note" : " notes"));
        if (notes.isEmpty()) {
            if (!q.trim().isEmpty()) emptyView.setText("No notes match “" + q.trim() + "”");
            else if (filter >= 0) emptyView.setText("No " + Note.TYPE_PLURALS[filter].toLowerCase() + " yet.\nTap + to create one.");
            else emptyView.setText("Nothing here yet.\n\nType in the box below to jot a quick timestamped note, tap the mic to speak one, or tap + to pick a note type.");
            emptyView.setVisibility(View.VISIBLE);
        } else {
            emptyView.setVisibility(View.GONE);
        }
    }

    // ---------------------------------------------------------------- actions

    private void quickJot() {
        String t = jot.getText().toString().trim();
        if (t.isEmpty()) {
            Ui.showKeyboard(jot);
            return;
        }
        Note n = new Note();
        n.created = n.updated = System.currentTimeMillis();
        if (!t.contains(" ") && !t.contains("\n") && Patterns.WEB_URL.matcher(t).matches()) {
            n.type = Note.LINK;
            n.url = t;
        } else {
            n.type = Note.TEXT;
            n.body = t;
        }
        db.save(n);
        jot.setText("");
        reload();
        list.setSelection(0);
        Toast.makeText(this, "Jotted at " + TimeFmt.time(this, n.created), Toast.LENGTH_SHORT).show();
    }

    private void startVoiceNote() {
        VoiceUi.dictate(this, "Voice note", new VoiceUi.Result() {
            @Override public void onText(List<String> phrases) {
                Note n = new Note();
                n.type = Note.VOICE;
                n.created = n.updated = System.currentTimeMillis();
                n.body = VoiceUi.joinPhrases(phrases, Languages.effective(MainActivity.this));
                db.save(n);
                if (filter >= 0 && filter != Note.VOICE) { filter = -1; buildChips(); }
                reload();
                list.setSelection(0);
                Toast.makeText(MainActivity.this, "Voice note saved · " + TimeFmt.time(MainActivity.this, n.created),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        VoiceUi.onPermissionResult(this, code, results);
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        VoiceUi.onActivityResult(code, result, data);
    }

    private void openEditor(long id) {
        Intent i = new Intent(this, EditorActivity.class);
        i.putExtra(EditorActivity.EXTRA_ID, id);
        startActivity(i);
    }

    private void newNote(int type, String text, String subject, String url) {
        Intent i = new Intent(this, EditorActivity.class);
        i.putExtra(EditorActivity.EXTRA_TYPE, type);
        if (text != null) i.putExtra(EditorActivity.EXTRA_TEXT, text);
        if (subject != null) i.putExtra(EditorActivity.EXTRA_SUBJECT, subject);
        if (url != null) i.putExtra(EditorActivity.EXTRA_URL, url);
        startActivity(i);
    }

    private void showNewPicker() {
        final Context c = this;
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(c, 22);
        root.setPadding(pad, pad, pad, Ui.dp(c, 12));
        root.addView(Fonts.text(c, "New", 21, true, cText), Ui.lp(-1, -2, 0, 0, 0, Ui.dp(c, 12)));
        final AlertDialog d = new AlertDialog.Builder(c, R.style.DialogTheme).setView(root).create();
        for (int t = 0; t < Note.TYPE_COUNT; t++) {
            final int type = t;
            int col = Ui.typeColor(c, t);
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
            row.setBackground(Ui.ripple(c, Ui.rounded(Ui.color(c, R.color.surface_alt), Ui.dp(c, 14)), Ui.dp(c, 14)));
            View dot = new View(c);
            dot.setBackground(Ui.rounded(col, Ui.dp(c, 7)));
            row.addView(dot, Ui.lp(Ui.dp(c, 14), Ui.dp(c, 14), 0, 0, Ui.dp(c, 14), 0));
            LinearLayout texts = new LinearLayout(c);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(Fonts.text(c, Note.TYPE_NAMES[t], 17, true, cText));
            texts.addView(Fonts.text(c, Note.TYPE_HINTS[t], 14, false, cDim));
            row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    d.dismiss();
                    if (type == Note.VOICE) { startVoiceNote(); return; }
                    String pre = jot.getText().toString().trim();
                    jot.setText("");
                    if (pre.isEmpty()) newNote(type, null, null, null);
                    else if (type == Note.LINK) newNote(type, null, null, pre);
                    else newNote(type, pre, null, null);
                }
            });
            root.addView(row, Ui.lp(-1, -2, 0, 0, 0, Ui.dp(c, 8)));
        }
        d.show();
    }

    private void showNoteMenu(final Note n) {
        final String[] items = {"Open", "Share…", n.pinned ? "Unpin" : "Pin to top", "Delete"};
        new AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle(n.displayTitle())
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dlg, int which) {
                        switch (which) {
                            case 0: openEditor(n.id); break;
                            case 1: ShareHelper.show(MainActivity.this, n); break;
                            case 2: db.setPinned(n.id, !n.pinned); reload(); break;
                            case 3: confirmDelete(n); break;
                        }
                    }
                }).show();
    }

    private void confirmDelete(final Note n) {
        new AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle("Delete note?")
                .setMessage("“" + n.displayTitle() + "” will be permanently deleted.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        db.delete(n.id);
                        reload();
                    }
                }).show();
    }

    private void showSettings() {
        final Context c = this;
        final android.content.SharedPreferences p = Fonts.prefs(c);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(c, 22);
        root.setPadding(pad, pad, pad, Ui.dp(c, 8));
        final AlertDialog d = new AlertDialog.Builder(c, R.style.DialogTheme).setView(wrapScroll(root))
                .setPositiveButton("Done", null).create();
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface dialog) { recreate(); }
        });
        fillSettings(root, p);
        d.show();
    }

    private View wrapScroll(View v) {
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(v);
        return sv;
    }

    private void fillSettings(final LinearLayout root, final android.content.SharedPreferences p) {
        final Context c = this;
        root.removeAllViews();
        root.addView(Fonts.text(c, "Reading settings", 21, true, cText));

        TextView preview = Fonts.text(c, "Clear, comfortable text.\nBe sure: 0O · 1lI · rn m · 6:12 PM", 17, false, cText);
        preview.setBackground(Ui.rounded(Ui.color(c, R.color.surface_alt), Ui.dp(c, 12)));
        preview.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        root.addView(preview, Ui.lp(-1, -2, 0, Ui.dp(c, 12), 0, Ui.dp(c, 6)));

        section(root, "Text size");
        int size = p.getInt("size", 1);
        LinearLayout sizes = segmented(root);
        for (int i = 0; i < Fonts.SIZE_NAMES.length; i++) {
            final int idx = i;
            pill(sizes, Fonts.SIZE_NAMES[i], size == i, new Runnable() {
                public void run() { p.edit().putInt("size", idx).apply(); Fonts.reload(c); fillSettings(root, p); }
            });
        }

        section(root, "Font");
        boolean hyper = !"system".equals(p.getString("font", "hyper"));
        LinearLayout fonts = segmented(root);
        pill(fonts, "Hyperlegible", hyper, new Runnable() {
            public void run() { p.edit().putString("font", "hyper").apply(); Fonts.reload(c); fillSettings(root, p); }
        });
        pill(fonts, "System", !hyper, new Runnable() {
            public void run() { p.edit().putString("font", "system").apply(); Fonts.reload(c); fillSettings(root, p); }
        });
        TextView note = Fonts.text(c, "Atkinson Hyperlegible was designed by the Braille Institute so every letter is easy to tell apart.", 13.5f, false, cDim);
        root.addView(note, Ui.lp(-1, -2, 0, Ui.dp(c, 6), 0, 0));

        section(root, "Voice language");
        LinearLayout langs = segmented(root);
        pill(langs, "🌐  " + Languages.label(c) + "  ›", true, new Runnable() {
            public void run() {
                Languages.showPicker(MainActivity.this, new Languages.Chosen() {
                    public void onChosen(String tag) { fillSettings(root, p); }
                });
            }
        });
        root.addView(Fonts.text(c, "Phone default follows your phone's language. You can also switch language while dictating.",
                13.5f, false, cDim), Ui.lp(-1, -2, 0, Ui.dp(c, 6), 0, 0));

        section(root, "Sort notes by");
        boolean upd = "updated".equals(p.getString("sort", "created"));
        LinearLayout sort = segmented(root);
        pill(sort, "Time created", !upd, new Runnable() {
            public void run() { p.edit().putString("sort", "created").apply(); fillSettings(root, p); }
        });
        pill(sort, "Last edited", upd, new Runnable() {
            public void run() { p.edit().putString("sort", "updated").apply(); fillSettings(root, p); }
        });
    }

    private void section(LinearLayout root, String title) {
        TextView t = Fonts.text(this, title, 14.5f, true, cDim);
        root.addView(t, Ui.lp(-1, -2, 0, Ui.dp(this, 16), 0, Ui.dp(this, 8)));
    }

    private LinearLayout segmented(LinearLayout root) {
        LinearLayout row = new LinearLayout(this);
        root.addView(row, Ui.lp(-1, -2));
        return row;
    }

    private void pill(LinearLayout row, String label, boolean sel, final Runnable onClick) {
        TextView t = Fonts.text(this, label, 14.5f, sel, sel ? cOnAccent : cText);
        t.setLineSpacing(0f, 1f);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10));
        t.setBackground(Ui.ripple(this, sel ? Ui.rounded(cAccent, Ui.dp(this, 12))
                : Ui.rounded(cSurface, Ui.dp(this, 12), cBorder, Ui.dp(this, 1)), Ui.dp(this, 12)));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onClick.run(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMargins(0, 0, Ui.dp(this, 6), 0);
        row.addView(t, lp);
    }

    /** Text shared from other apps ("Share → Jot Notes") becomes a new note. */
    private void handleIncoming(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
        String text = intent.getStringExtra(Intent.EXTRA_TEXT);
        String subject = intent.getStringExtra(Intent.EXTRA_SUBJECT);
        setIntent(new Intent(this, MainActivity.class));
        if (text == null || text.trim().isEmpty()) return;
        text = text.trim();
        Matcher m = Patterns.WEB_URL.matcher(text);
        if (text.length() < 400 && m.find() && (m.group().startsWith("http") || m.group().equals(text))) {
            String url = m.group();
            String rest = (text.substring(0, m.start()) + text.substring(m.end())).trim();
            newNote(Note.LINK, rest.isEmpty() ? null : rest, subject, url);
        } else {
            newNote(Note.TEXT, text, subject, null);
        }
    }

    // ---------------------------------------------------------------- adapter

    private static final class Holder {
        LinearLayout card;
        TextView badge, time, title, url, preview;
        ImageView pin;
    }

    private final class NotesAdapter extends BaseAdapter {
        @Override public int getCount() { return notes.size(); }
        @Override public Object getItem(int i) { return notes.get(i); }
        @Override public long getItemId(int i) { return notes.get(i).id; }

        @Override public View getView(int pos, View convert, ViewGroup parent) {
            Holder h;
            if (convert == null) {
                convert = makeRow();
            }
            h = (Holder) convert.getTag();
            bind(h, notes.get(pos));
            return convert;
        }

        private View makeRow() {
            Context c = MainActivity.this;
            FrameLayout wrap = new FrameLayout(c);
            wrap.setPadding(0, 0, 0, Ui.dp(c, 10));
            Holder h = new Holder();
            h.card = new LinearLayout(c);
            h.card.setOrientation(LinearLayout.VERTICAL);
            h.card.setPadding(Ui.dp(c, 16), Ui.dp(c, 14), Ui.dp(c, 16), Ui.dp(c, 15));

            LinearLayout top = new LinearLayout(c);
            top.setGravity(Gravity.CENTER_VERTICAL);
            h.badge = Ui.badge(c, Note.TEXT, "Note");
            top.addView(h.badge);
            h.pin = new ImageView(c);
            h.pin.setImageResource(R.drawable.ic_pin);
            Ui.tint(h.pin, cAccent);
            top.addView(h.pin, Ui.lp(Ui.dp(c, 16), Ui.dp(c, 16), Ui.dp(c, 8), 0, 0, 0));
            top.addView(Ui.spacer(c));
            h.time = Fonts.text(c, "", 13.5f, false, cDim);
            top.addView(h.time);
            h.card.addView(top);

            h.title = Fonts.text(c, "", 19, true, cText);
            h.title.setMaxLines(2);
            h.title.setEllipsize(TextUtils.TruncateAt.END);
            h.card.addView(h.title, Ui.lp(-1, -2, 0, Ui.dp(c, 10), 0, 0));

            h.url = Fonts.text(c, "", 14.5f, false, Ui.typeColor(c, Note.LINK));
            h.url.setSingleLine(true);
            h.url.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            h.card.addView(h.url, Ui.lp(-1, -2, 0, Ui.dp(c, 3), 0, 0));

            h.preview = Fonts.text(c, "", 15.5f, false, cDim);
            h.preview.setEllipsize(TextUtils.TruncateAt.END);
            h.card.addView(h.preview, Ui.lp(-1, -2, 0, Ui.dp(c, 5), 0, 0));

            wrap.addView(h.card, new FrameLayout.LayoutParams(-1, -2));
            wrap.setTag(h);
            return wrap;
        }

        private void bind(Holder h, Note n) {
            Context c = MainActivity.this;
            int col = Ui.typeColor(c, n.type);
            String label = Note.typeName(n.type);
            if (n.type == Note.CHECKLIST) {
                int total = n.items().size();
                if (total > 0) label += " · " + n.doneCount() + "/" + total;
            }
            h.badge.setText(label.toUpperCase());
            h.badge.setTextColor(col);
            h.badge.setBackground(Ui.rounded(Ui.alpha(col, 0x26), Ui.dp(c, 8)));
            h.pin.setVisibility(n.pinned ? View.VISIBLE : View.GONE);
            h.time.setText(TimeFmt.relative(c, sortByUpdated() ? n.updated : n.created));
            h.card.setBackground(Ui.ripple(c, Ui.rounded(cSurface, Ui.dp(c, 18), cBorder, Ui.dp(c, 1)), Ui.dp(c, 18)));
            h.title.setText(n.displayTitle());

            h.url.setVisibility(View.GONE);
            Fonts.style(h.preview, 15.5f, false);
            h.preview.setMaxLines(3);
            String prev;
            switch (n.type) {
                case Note.CHECKLIST: {
                    StringBuilder sb = new StringBuilder();
                    int shown = 0;
                    List<Note.Item> items = n.items();
                    boolean skipFirst = n.title.trim().isEmpty();
                    for (int i = skipFirst ? 1 : 0; i < items.size() && shown < 3; i++, shown++) {
                        if (sb.length() > 0) sb.append('\n');
                        sb.append(items.get(i).done ? "☑  " : "☐  ").append(items.get(i).text);
                    }
                    int remaining = items.size() - (skipFirst ? 1 : 0) - shown;
                    if (remaining > 0) sb.append("\n+ ").append(remaining).append(" more");
                    prev = sb.toString();
                    h.preview.setMaxLines(4);
                    break;
                }
                case Note.LINK:
                    if (!n.url.trim().isEmpty()) {
                        h.url.setText(n.url.trim());
                        h.url.setVisibility(View.VISIBLE);
                    }
                    prev = n.body.trim();
                    break;
                case Note.CODE:
                    prev = n.previewBody();
                    Fonts.styleMono(h.preview, 13.5f);
                    h.preview.setMaxLines(4);
                    break;
                default:
                    prev = n.previewBody();
            }
            h.preview.setText(prev);
            h.preview.setVisibility(prev.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }
}
