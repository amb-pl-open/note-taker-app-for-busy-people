package com.jot.notes;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** The "Listening…" sheet plus microphone-permission handling. */
final class VoiceUi {
    interface Result { void onText(List<String> phrases); }

    static final int REQ_MIC = 4101, REQ_SPEECH = 4102;
    private static Runnable pendingAfterPermission;
    private static Result pendingIntentResult;

    private VoiceUi() { }

    /** Entry point: checks availability + permission, then shows the live dictation sheet. */
    static void dictate(final Activity a, final String heading, final Result r) {
        if (!SpeechRecognizer.isRecognitionAvailable(a)) {
            fallbackIntent(a, r);
            return;
        }
        if (a.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            open(a, heading, r);
        } else {
            pendingAfterPermission = new Runnable() {
                @Override public void run() { open(a, heading, r); }
            };
            a.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
        }
    }

    /** Call from Activity.onRequestPermissionsResult. */
    static void onPermissionResult(final Activity a, int code, int[] results) {
        if (code != REQ_MIC) return;
        Runnable p = pendingAfterPermission;
        pendingAfterPermission = null;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            if (p != null) p.run();
        } else if (!a.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
            new AlertDialog.Builder(a, R.style.DialogTheme)
                    .setTitle("Microphone is off")
                    .setMessage("To turn speech into text, allow Jot Notes to use the microphone:\n\nSettings → Permissions → Microphone → Allow")
                    .setNegativeButton("Not now", null)
                    .setPositiveButton("Open settings", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", a.getPackageName(), null));
                            a.startActivity(i);
                        }
                    }).show();
        } else {
            Toast.makeText(a, "Microphone permission is needed for voice notes", Toast.LENGTH_LONG).show();
        }
    }

    /** Phones without an in-app speech service: use the system "Speak now" screen instead. */
    private static void fallbackIntent(Activity a, Result r) {
        try {
            pendingIntentResult = r;
            Intent i = Dictation.recognizerIntent(a);
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your note");
            a.startActivityForResult(i, REQ_SPEECH);
        } catch (ActivityNotFoundException e) {
            pendingIntentResult = null;
            new AlertDialog.Builder(a, R.style.DialogTheme)
                    .setTitle("No speech service")
                    .setMessage("This phone has no speech-to-text service. Install or enable the Google app "
                            + "(or \"Speech Recognition & Synthesis\") from the Play Store, then try again.")
                    .setPositiveButton("OK", null).show();
        }
    }

    /** Call from Activity.onActivityResult. */
    static void onActivityResult(int code, int resultCode, Intent data) {
        if (code != REQ_SPEECH) return;
        Result r = pendingIntentResult;
        pendingIntentResult = null;
        if (r == null || resultCode != Activity.RESULT_OK || data == null) return;
        ArrayList<String> list = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (list != null && !list.isEmpty() && list.get(0) != null && !list.get(0).trim().isEmpty()) {
            ArrayList<String> one = new ArrayList<String>();
            one.add(list.get(0).trim());
            r.onText(one);
        }
    }

    private static void open(final Activity a, String heading, final Result r) {
        final Context c = a;
        final int cText = Ui.color(c, R.color.text), cDim = Ui.color(c, R.color.text_dim),
                cAccent = Ui.color(c, R.color.accent), cVoice = Ui.typeColor(c, Note.VOICE);

        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = Ui.dp(c, 22);
        root.setPadding(pad, pad, pad, Ui.dp(c, 6));

        TextView head = Fonts.text(c, heading, 21, true, cText);
        head.setGravity(Gravity.CENTER);
        root.addView(head, Ui.lp(-1, -2));
        final TextView status = Fonts.text(c, "Starting microphone…", 14.5f, false, cDim);
        status.setGravity(Gravity.CENTER);
        root.addView(status, Ui.lp(-1, -2, 0, Ui.dp(c, 4), 0, 0));

        // Mic with a halo that pulses with your voice level
        FrameLayout micBox = new FrameLayout(c);
        final View halo = new View(c);
        halo.setBackground(Ui.rounded(Ui.alpha(cVoice, 0x30), Ui.dp(c, 60)));
        micBox.addView(halo, new FrameLayout.LayoutParams(Ui.dp(c, 120), Ui.dp(c, 120), Gravity.CENTER));
        final ImageView mic = new ImageView(c);
        mic.setImageResource(R.drawable.ic_mic);
        Ui.tint(mic, 0xFFFFFFFF);
        int mp = Ui.dp(c, 20);
        mic.setPadding(mp, mp, mp, mp);
        mic.setBackground(Ui.rounded(cVoice, Ui.dp(c, 38)));
        micBox.addView(mic, new FrameLayout.LayoutParams(Ui.dp(c, 76), Ui.dp(c, 76), Gravity.CENTER));
        root.addView(micBox, Ui.lp(Ui.dp(c, 140), Ui.dp(c, 140), 0, Ui.dp(c, 8), 0, Ui.dp(c, 8)));

        // Live transcript
        final ScrollView sv = new ScrollView(c);
        final TextView transcript = Fonts.text(c, "", 18, false, cText);
        transcript.setHint("Your words will appear here…");
        transcript.setHintTextColor(Ui.alpha(cDim, 0x99));
        sv.addView(transcript);
        sv.setBackground(Ui.rounded(Ui.color(c, R.color.surface_alt), Ui.dp(c, 14)));
        int tp = Ui.dp(c, 14);
        sv.setPadding(tp, tp, tp, tp);
        root.addView(sv, Ui.lp(-1, Ui.dp(c, 170)));

        TextView hint = Fonts.text(c, "Pauses are fine — it keeps listening until you tap Done.", 13.5f, false, cDim);
        hint.setGravity(Gravity.CENTER);
        root.addView(hint, Ui.lp(-1, -2, 0, Ui.dp(c, 10), 0, 0));
        // Language chip — tap to switch mid-dictation (e.g. English then Telugu).
        final TextView langChip = Fonts.text(c, "🌐  " + Languages.label(c) + "  ▾", 14.5f, true, cAccent);
        langChip.setLineSpacing(0f, 1f);
        langChip.setGravity(Gravity.CENTER);
        langChip.setPadding(Ui.dp(c, 14), Ui.dp(c, 8), Ui.dp(c, 14), Ui.dp(c, 8));
        langChip.setBackground(Ui.ripple(c, Ui.rounded(Ui.alpha(cAccent, 0x1F), Ui.dp(c, 18)), Ui.dp(c, 18)));
        root.addView(langChip, Ui.lp(-2, -2, 0, Ui.dp(c, 12), 0, 0));

        final ArrayList<String> phrases = new ArrayList<String>();
        final String[] partial = {""};
        final boolean[] finishing = {false};
        final boolean[] delivered = {false};

        final Runnable render = new Runnable() {
            @Override public void run() {
                SpannableStringBuilder sb = new SpannableStringBuilder(joinPhrases(phrases, Languages.effective(c)));
                if (!partial[0].isEmpty()) {
                    if (sb.length() > 0) sb.append(' ');
                    int s = sb.length();
                    sb.append(partial[0]);
                    sb.setSpan(new ForegroundColorSpan(cDim), s, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                transcript.setText(sb);
                sv.post(new Runnable() { public void run() { sv.fullScroll(View.FOCUS_DOWN); } });
            }
        };

        final AlertDialog d = new AlertDialog.Builder(a, R.style.DialogTheme)
                .setView(root)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Done", null)
                .create();
        d.setCanceledOnTouchOutside(false);

        final Dictation[] holder = new Dictation[1];
        final Runnable deliver = new Runnable() {
            @Override public void run() {
                if (delivered[0]) return;
                delivered[0] = true;
                if (!partial[0].isEmpty()) phrases.add(partial[0]);
                partial[0] = "";
                if (d.isShowing()) d.dismiss();
                if (!phrases.isEmpty()) r.onText(new ArrayList<String>(phrases));
                else Toast.makeText(a, "Didn't catch anything", Toast.LENGTH_SHORT).show();
            }
        };

        holder[0] = new Dictation(c, new Dictation.Callback() {
            @Override public void onPartial(String text) { partial[0] = text; render.run(); }
            @Override public void onPhrase(String text) {
                partial[0] = "";
                phrases.add(text);
                render.run();
                if (finishing[0]) deliver.run();
            }
            @Override public void onLevel(float rms) {
                float s = 1f + Math.max(0f, Math.min(10f, rms)) / 10f * 0.45f;
                halo.animate().scaleX(s).scaleY(s).setDuration(90).start();
            }
            @Override public void onStatus(String s) { if (!finishing[0]) status.setText(s); }
            @Override public void onFatal(String message) {
                status.setText(message);
                status.setTextColor(Ui.color(c, R.color.danger));
                halo.animate().scaleX(1f).scaleY(1f).start();
                mic.setAlpha(0.4f);
                if (finishing[0]) deliver.run();
            }
        });

        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface di) { holder[0].destroy(); }
        });
        d.show();
        // Done: let the recogniser finish the phrase in progress (max ~1.5s), then hand back the text.
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (finishing[0]) return;
                finishing[0] = true;
                status.setText("Finishing…");
                holder[0].stop();
                transcript.postDelayed(new Runnable() {
                    @Override public void run() { if (d.isShowing()) deliver.run(); }
                }, 1500);
            }
        });
        langChip.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Languages.showPicker(a, new Languages.Chosen() {
                    @Override public void onChosen(String tag) {
                        if (!partial[0].isEmpty()) { phrases.add(partial[0]); partial[0] = ""; render.run(); }
                        langChip.setText("🌐  " + Languages.label(c) + "  ▾");
                        holder[0].switchLanguage();
                    }
                });
            }
        });
        holder[0].start();
    }

    // ---- text tidy-up ----

    /**
     * Joins recognised phrases into sentences in a way that suits the language: capitalises cased scripts,
     * ends sentences with . / । / 。 / ۔ as appropriate, and adds no spaces for Chinese & Japanese.
     */
    static String joinPhrases(List<String> phrases, String langTag) {
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (String raw : phrases) {
            String p = raw == null ? "" : raw.trim();
            if (p.isEmpty()) continue;
            count++;
            p = capitalise(p);
            if (sb.length() > 0) sb.append(glue(sb.toString(), langTag, false));
            sb.append(p);
        }
        if (count > 1 && sb.length() > 0 && !Languages.isTerminal(sb.charAt(sb.length() - 1))) {
            sb.append(Languages.sentenceEnd(langTag));
        }
        return sb.toString();
    }

    /** What to put between existing text and newly dictated text. */
    static String glue(String before, String langTag, boolean isTitle) {
        if (before.isEmpty()) return "";
        char last = before.charAt(before.length() - 1);
        if (Character.isWhitespace(last)) return "";
        String end = Languages.sentenceEnd(langTag);
        String sep = Languages.noSpaces(langTag) ? "" : " ";
        if (isTitle || Languages.isTerminal(last) || !isWordChar(last)) return sep;
        return end + sep;
    }

    /** Letters, digits and combining vowel signs (Devanagari, Telugu, Tamil… words often end in one). */
    static boolean isWordChar(char ch) {
        if (Character.isLetterOrDigit(ch)) return true;
        int t = Character.getType(ch);
        return t == Character.NON_SPACING_MARK || t == Character.COMBINING_SPACING_MARK;
    }

    static String capitalise(String s) {
        String t = s.trim();
        if (t.isEmpty()) return t;
        int cp = t.codePointAt(0);
        return new String(Character.toChars(Character.toUpperCase(cp))) + t.substring(Character.charCount(cp));
    }
}
