package com.jot.notes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class EditorActivity extends Activity {
    static final String EXTRA_ID = "id", EXTRA_TYPE = "type", EXTRA_TEXT = "text",
            EXTRA_SUBJECT = "subject", EXTRA_URL = "url";

    private NoteDb db;
    private Note note;
    private EditText titleEt, bodyEt, urlEt;
    private LinearLayout itemsBox;
    private TextView metaTv, progressTv;
    private ImageView pinBtn;
    private String snapshot = "";
    private boolean deleted;

    private int cText, cDim, cAccent, cSurface, cSurfaceAlt, cBorder;

    private static final class RowRefs {
        CheckBox cb;
        EditText et;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Fonts.load(this);
        Ui.styleWindow(this);
        db = NoteDb.get(this);
        cText = Ui.color(this, R.color.text);
        cDim = Ui.color(this, R.color.text_dim);
        cAccent = Ui.color(this, R.color.accent);
        cSurface = Ui.color(this, R.color.surface);
        cSurfaceAlt = Ui.color(this, R.color.surface_alt);
        cBorder = Ui.color(this, R.color.border);

        long id = getIntent().getLongExtra(EXTRA_ID, -1);
        if (state != null) id = state.getLong("id", id);
        if (id >= 0) note = db.get(id);
        boolean fresh = false;
        boolean prefilled = false;
        if (note == null) {
            fresh = true;
            note = new Note();
            note.type = getIntent().getIntExtra(EXTRA_TYPE, Note.TEXT);
            note.created = note.updated = System.currentTimeMillis();
            if (state == null) {
                String text = getIntent().getStringExtra(EXTRA_TEXT);
                String subject = getIntent().getStringExtra(EXTRA_SUBJECT);
                String url = getIntent().getStringExtra(EXTRA_URL);
                if (subject != null) note.title = subject.trim();
                if (url != null) note.url = url.trim();
                if (text != null) {
                    if (note.type == Note.CHECKLIST) {
                        List<Note.Item> items = new ArrayList<Note.Item>();
                        for (String line : text.split("\n")) items.add(new Note.Item(false, line.trim()));
                        note.body = Note.itemsToBody(items);
                    } else {
                        note.body = text;
                    }
                }
                prefilled = !note.isBlank();
            }
        }
        buildUi();
        snapshot = prefilled ? "" : serialize();
        if (fresh && !prefilled) focusFirstField();
    }

    @Override protected void onPause() {
        super.onPause();
        save();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        save();
        out.putLong("id", note.id);
    }

    // ---------------------------------------------------------------- UI

    private void buildUi() {
        final Context c = this;
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.color(c, R.color.bg));

        // Top bar
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(c, 6), Ui.dp(c, 6), Ui.dp(c, 6), Ui.dp(c, 2));
        ImageView back = Ui.iconButton(c, R.drawable.ic_back, cText, "Back");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        bar.addView(back);
        bar.addView(Ui.spacer(c));
        ImageView mic = Ui.iconButton(c, R.drawable.ic_mic, Ui.typeColor(c, Note.VOICE), "Dictate (speech to text)");
        mic.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dictate(); }
        });
        bar.addView(mic);
        ImageView stamp = Ui.iconButton(c, R.drawable.ic_clock, cText, "Insert timestamp");
        stamp.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { insertTimestamp(); }
        });
        bar.addView(stamp);
        pinBtn = Ui.iconButton(c, R.drawable.ic_pin, note.pinned ? cAccent : cDim, "Pin");
        pinBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { togglePin(); }
        });
        bar.addView(pinBtn);
        ImageView share = Ui.iconButton(c, R.drawable.ic_share, cText, "Share");
        share.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { share(); }
        });
        bar.addView(share);
        ImageView del = Ui.iconButton(c, R.drawable.ic_delete, cText, "Delete");
        del.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { confirmDelete(); }
        });
        bar.addView(del);
        root.addView(bar);

        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        final LinearLayout content = new LinearLayout(c);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(c, 22), Ui.dp(c, 6), Ui.dp(c, 22), Ui.dp(c, 48));
        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Meta: badge + timestamps
        LinearLayout metaRow = new LinearLayout(c);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        metaRow.addView(Ui.badge(c, note.type, Note.typeName(note.type)));
        metaTv = Fonts.text(c, "", 13.5f, false, cDim);
        metaRow.addView(metaTv, Ui.lp(-2, -2, Ui.dp(c, 10), 0, 0, 0));
        content.addView(metaRow);
        updateMeta();

        // Title
        titleEt = new EditText(c);
        Fonts.style(titleEt, 25, true);
        titleEt.setTextColor(cText);
        titleEt.setHint(note.type == Note.CHECKLIST ? "List name" : "Title");
        titleEt.setHintTextColor(Ui.alpha(cDim, 0xAA));
        titleEt.setBackground(null);
        titleEt.setPadding(0, 0, 0, 0);
        titleEt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        titleEt.setHorizontallyScrolling(false);
        titleEt.setMaxLines(4);
        titleEt.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        titleEt.setText(note.title);
        content.addView(titleEt, Ui.lp(-1, -2, 0, Ui.dp(c, 16), 0, Ui.dp(c, 6)));

        switch (note.type) {
            case Note.CHECKLIST: buildChecklist(content); break;
            case Note.LINK: buildLink(content); break;
            case Note.CODE: buildCode(content); break;
            default: buildText(content);
        }

        setContentView(root);
    }

    private EditText makeBody(String hint) {
        EditText et = new EditText(this);
        Fonts.style(et, 18, false);
        et.setTextColor(cText);
        et.setHint(hint);
        et.setHintTextColor(Ui.alpha(cDim, 0xAA));
        et.setBackground(null);
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);
        et.setText(note.body);
        return et;
    }

    private void buildText(LinearLayout content) {
        bodyEt = makeBody(note.type == Note.VOICE ? "Tap the mic above to dictate more…" : "Start writing… or tap the mic to speak");
        bodyEt.setMinHeight(Ui.dp(this, 320));
        content.addView(bodyEt, Ui.lp(-1, -2));
    }

    private void buildCode(LinearLayout content) {
        bodyEt = makeBody("Paste or type code…");
        Fonts.styleMono(bodyEt, 15);
        bodyEt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        bodyEt.setBackground(Ui.rounded(cSurfaceAlt, Ui.dp(this, 14), cBorder, Ui.dp(this, 1)));
        int p = Ui.dp(this, 14);
        bodyEt.setPadding(p, p, p, p);
        bodyEt.setMinHeight(Ui.dp(this, 260));
        content.addView(bodyEt, Ui.lp(-1, -2, 0, Ui.dp(this, 8), 0, 0));
    }

    private void buildLink(LinearLayout content) {
        content.addView(label("Web address"), Ui.lp(-1, -2, 0, Ui.dp(this, 10), 0, Ui.dp(this, 6)));
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(Ui.rounded(cSurface, Ui.dp(this, 14), cBorder, Ui.dp(this, 1)));
        box.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 2), 0);
        urlEt = new EditText(this);
        Fonts.style(urlEt, 16.5f, false);
        urlEt.setTextColor(Ui.typeColor(this, Note.LINK));
        urlEt.setHint("https://…");
        urlEt.setHintTextColor(Ui.alpha(cDim, 0xAA));
        urlEt.setBackground(null);
        urlEt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlEt.setHorizontallyScrolling(false);
        urlEt.setMaxLines(3);
        urlEt.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        urlEt.setText(note.url);
        box.addView(urlEt, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView open = Ui.iconButton(this, R.drawable.ic_open, Ui.typeColor(this, Note.LINK), "Open link");
        open.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { ShareHelper.openUrl(EditorActivity.this, urlEt.getText().toString()); }
        });
        box.addView(open);
        content.addView(box, Ui.lp(-1, -2));
        content.addView(label("Notes"), Ui.lp(-1, -2, 0, Ui.dp(this, 18), 0, 0));
        bodyEt = makeBody("Why you saved this, what to remember…");
        bodyEt.setMinHeight(Ui.dp(this, 200));
        content.addView(bodyEt, Ui.lp(-1, -2));
    }

    private TextView label(String s) {
        TextView t = Fonts.text(this, s, 13.5f, true, cDim);
        t.setLetterSpacing(0.04f);
        return t;
    }

    private void buildChecklist(LinearLayout content) {
        progressTv = Fonts.text(this, "", 14, false, cDim);
        content.addView(progressTv, Ui.lp(-1, -2, 0, Ui.dp(this, 4), 0, Ui.dp(this, 6)));
        itemsBox = new LinearLayout(this);
        itemsBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(itemsBox, Ui.lp(-1, -2));
        List<Note.Item> items = note.items();
        for (Note.Item it : items) addRow(itemsBox.getChildCount(), it, false);
        if (items.isEmpty()) addRow(0, new Note.Item(false, ""), false);

        LinearLayout add = new LinearLayout(this);
        add.setGravity(Gravity.CENTER_VERTICAL);
        add.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        add.setBackground(Ui.ripple(this, null, Ui.dp(this, 12)));
        add.setClickable(true);
        ImageView plus = new ImageView(this);
        plus.setImageResource(R.drawable.ic_add);
        Ui.tint(plus, cAccent);
        add.addView(plus, Ui.lp(Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 4), 0, Ui.dp(this, 12), 0));
        add.addView(Fonts.text(this, "Add item", 17, true, cAccent));
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { addRow(itemsBox.getChildCount(), new Note.Item(false, ""), true); }
        });
        content.addView(add, Ui.lp(-2, -2, 0, Ui.dp(this, 4), 0, 0));
        updateProgress();
    }

    private void addRow(int index, Note.Item item, boolean focus) {
        final LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.TOP);
        final RowRefs r = new RowRefs();

        r.cb = new CheckBox(this);
        r.cb.setButtonTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{cAccent, cDim}));
        r.cb.setChecked(item.done);
        row.addView(r.cb, Ui.lp(-2, -2, -Ui.dp(this, 6), Ui.dp(this, 2), 0, 0));

        r.et = new EditText(this);
        Fonts.style(r.et, 17.5f, false);
        r.et.setTextColor(cText);
        r.et.setHint("Item");
        r.et.setHintTextColor(Ui.alpha(cDim, 0x88));
        r.et.setBackground(null);
        r.et.setPadding(Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 2), Ui.dp(this, 10));
        r.et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);
        r.et.setHorizontallyScrolling(false);
        r.et.setMaxLines(20);
        r.et.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        r.et.setText(item.text);
        row.addView(r.et, new LinearLayout.LayoutParams(0, -2, 1f));

        ImageView remove = Ui.iconButton(this, R.drawable.ic_close, Ui.alpha(cDim, 0xAA), "Remove item");
        remove.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        row.addView(remove);
        row.setTag(r);
        applyDone(r.et, item.done);

        r.cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                applyDone(r.et, on);
                updateProgress();
            }
        });
        r.et.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int actionId, KeyEvent e) {
                boolean enter = actionId == EditorInfo.IME_ACTION_NEXT || actionId == EditorInfo.IME_ACTION_DONE
                        || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER && e.getAction() == KeyEvent.ACTION_DOWN);
                if (!enter) return false;
                addRow(itemsBox.indexOfChild(row) + 1, new Note.Item(false, ""), true);
                return true;
            }
        });
        r.et.setOnKeyListener(new View.OnKeyListener() {
            @Override public boolean onKey(View v, int code, KeyEvent e) {
                if (code == KeyEvent.KEYCODE_DEL && e.getAction() == KeyEvent.ACTION_DOWN
                        && r.et.getText().length() == 0 && itemsBox.getChildCount() > 1) {
                    removeRow(row, true);
                    return true;
                }
                return false;
            }
        });
        remove.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { removeRow(row, false); }
        });
        r.et.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
            public void onTextChanged(CharSequence s, int a, int b, int d) { }
            public void afterTextChanged(android.text.Editable s) {
                if (s.length() <= 1) updateProgress();
            }
        });

        itemsBox.addView(row, Math.min(index, itemsBox.getChildCount()), Ui.lp(-1, -2));
        if (focus) Ui.showKeyboard(r.et);
        updateProgress();
    }

    private void removeRow(LinearLayout row, boolean focusPrevious) {
        int idx = itemsBox.indexOfChild(row);
        itemsBox.removeView(row);
        if (itemsBox.getChildCount() == 0) {
            addRow(0, new Note.Item(false, ""), true);
        } else if (focusPrevious) {
            RowRefs prev = (RowRefs) itemsBox.getChildAt(Math.max(0, idx - 1)).getTag();
            prev.et.requestFocus();
            prev.et.setSelection(prev.et.getText().length());
        }
        updateProgress();
    }

    private void applyDone(EditText et, boolean done) {
        int flags = et.getPaintFlags();
        et.setPaintFlags(done ? flags | Paint.STRIKE_THRU_TEXT_FLAG : flags & ~Paint.STRIKE_THRU_TEXT_FLAG);
        et.setAlpha(done ? 0.5f : 1f);
    }

    private List<Note.Item> readItems() {
        ArrayList<Note.Item> out = new ArrayList<Note.Item>();
        if (itemsBox == null) return out;
        for (int i = 0; i < itemsBox.getChildCount(); i++) {
            RowRefs r = (RowRefs) itemsBox.getChildAt(i).getTag();
            out.add(new Note.Item(r.cb.isChecked(), r.et.getText().toString()));
        }
        return out;
    }

    private void updateProgress() {
        if (progressTv == null || itemsBox == null) return;
        int total = 0, done = 0;
        for (Note.Item it : readItems()) {
            if (it.text.trim().isEmpty()) continue;
            total++;
            if (it.done) done++;
        }
        progressTv.setText(total == 0 ? "Press Enter after each item to add the next"
                : done + " of " + total + " done" + (done == total ? "  ✓" : ""));
    }

    private void updateMeta() {
        String s = "Created " + TimeFmt.full(this, note.created);
        if (note.updated - note.created > 60_000L) s += "\nEdited " + TimeFmt.relative(this, note.updated);
        metaTv.setText(s);
    }

    private void focusFirstField() {
        View target;
        if (note.type == Note.CHECKLIST && itemsBox != null && itemsBox.getChildCount() > 0) {
            target = ((RowRefs) itemsBox.getChildAt(0).getTag()).et;
        } else if (note.type == Note.LINK) {
            target = urlEt;
        } else {
            target = bodyEt;
        }
        if (target != null) Ui.showKeyboard(target);
    }

    // ---------------------------------------------------------------- persistence

    private void collect() {
        note.title = titleEt.getText().toString().trim();
        if (note.type == Note.CHECKLIST) {
            note.body = Note.itemsToBody(readItems());
        } else {
            note.body = bodyEt.getText().toString();
            if (note.body.trim().isEmpty()) note.body = "";
        }
        if (urlEt != null) note.url = urlEt.getText().toString().trim();
    }

    private String serialize() {
        collect();
        return note.type + "\u0001" + note.title + "\u0001" + note.body + "\u0001" + note.url;
    }

    private void save() {
        if (deleted || titleEt == null) return;
        String state = serialize();
        if (note.isBlank()) {
            if (note.id >= 0) {
                db.delete(note.id);
                note.id = -1;
            }
            snapshot = state;
            return;
        }
        if (!state.equals(snapshot)) {
            note.updated = System.currentTimeMillis();
            db.save(note);
            snapshot = state;
            updateMeta();
        }
    }

    // ---------------------------------------------------------------- actions

    private void insertTimestamp() {
        String stamp = "[" + TimeFmt.stamp(this, System.currentTimeMillis()) + "] ";
        View f = getCurrentFocus();
        EditText target = f instanceof EditText && f != titleEt && f != urlEt ? (EditText) f : null;
        if (target == null && note.type == Note.CHECKLIST) {
            addRow(itemsBox.getChildCount(), new Note.Item(false, stamp), true);
            RowRefs r = (RowRefs) itemsBox.getChildAt(itemsBox.getChildCount() - 1).getTag();
            r.et.setSelection(r.et.getText().length());
            return;
        }
        if (target == null) target = bodyEt;
        if (target == null) return;
        int start = Math.max(0, target.getSelectionStart());
        int end = Math.max(0, target.getSelectionEnd());
        if (target.getText().length() == 0) { start = end = 0; }
        if (!target.hasFocus()) start = end = target.getText().length();
        String text = target.getText().toString();
        boolean multiLine = target == bodyEt;
        String insert = stamp;
        if (multiLine && start > 0 && text.charAt(start - 1) != '\n') insert = "\n" + stamp;
        target.getText().replace(Math.min(start, end), Math.max(start, end), insert);
        Ui.showKeyboard(target);
    }

    private void dictate() {
        // Remember where the cursor is before the listening sheet takes focus.
        View f = getCurrentFocus();
        final EditText target = f instanceof EditText ? (EditText) f : null;
        final int selStart = target != null ? Math.max(0, target.getSelectionStart()) : -1;
        final int selEnd = target != null ? Math.max(0, target.getSelectionEnd()) : -1;
        VoiceUi.dictate(this, note.type == Note.CHECKLIST ? "Speak your items" : "Dictate", new VoiceUi.Result() {
            @Override public void onText(List<String> phrases) { insertDictation(target, selStart, selEnd, phrases); }
        });
    }

    private void insertDictation(EditText target, int selStart, int selEnd, List<String> phrases) {
        if (note.type == Note.CHECKLIST) {
            // Each spoken phrase becomes its own item.
            int at = itemsBox.getChildCount();
            int first = 0;
            if (target != null && target != titleEt) {
                for (int i = 0; i < itemsBox.getChildCount(); i++) {
                    RowRefs r = (RowRefs) itemsBox.getChildAt(i).getTag();
                    if (r.et == target) {
                        at = i + 1;
                        if (r.et.getText().toString().trim().isEmpty()) {
                            r.et.setText(VoiceUi.capitalise(phrases.get(0)));
                            first = 1;
                        }
                        break;
                    }
                }
            } else {
                // Fill a trailing empty row first instead of leaving it blank.
                RowRefs last = (RowRefs) itemsBox.getChildAt(itemsBox.getChildCount() - 1).getTag();
                if (last.et.getText().toString().trim().isEmpty()) {
                    last.et.setText(VoiceUi.capitalise(phrases.get(0)));
                    first = 1;
                }
            }
            for (int i = first; i < phrases.size(); i++) {
                addRow(at++, new Note.Item(false, VoiceUi.capitalise(phrases.get(i))), false);
            }
            updateProgress();
            save();
            return;
        }
        String lang = Languages.effective(this);
        String text = VoiceUi.joinPhrases(phrases, lang);
        EditText et = target != null && target != urlEt ? target : bodyEt;
        if (et == null) return;
        int len = et.getText().length();
        int s0 = et == target ? Math.min(Math.min(selStart, selEnd), len) : len;
        int s1 = et == target ? Math.min(Math.max(selStart, selEnd), len) : len;
        String before = et.getText().toString().substring(0, s0);
        String insert = VoiceUi.glue(before, lang, et == titleEt) + text;
        et.getText().replace(s0, s1, insert);
        et.requestFocus();
        et.setSelection(Math.min(et.getText().length(), s0 + insert.length()));
        save();
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        VoiceUi.onPermissionResult(this, code, results);
    }

    @Override protected void onActivityResult(int code, int result, android.content.Intent data) {
        super.onActivityResult(code, result, data);
        VoiceUi.onActivityResult(code, result, data);
    }

    private void togglePin() {
        note.pinned = !note.pinned;
        Ui.tint(pinBtn, note.pinned ? cAccent : cDim);
        if (note.id >= 0) db.setPinned(note.id, note.pinned);
        Toast.makeText(this, note.pinned ? "Pinned to top" : "Unpinned", Toast.LENGTH_SHORT).show();
    }

    private void share() {
        save();
        if (note.isBlank()) {
            Toast.makeText(this, "Nothing to share yet", Toast.LENGTH_SHORT).show();
            return;
        }
        ShareHelper.show(this, note);
    }

    private void confirmDelete() {
        collect();
        if (note.id < 0 && note.isBlank()) {
            deleted = true;
            finish();
            return;
        }
        new AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle("Delete note?")
                .setMessage("This can't be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        if (note.id >= 0) db.delete(note.id);
                        deleted = true;
                        finish();
                    }
                }).show();
    }
}
