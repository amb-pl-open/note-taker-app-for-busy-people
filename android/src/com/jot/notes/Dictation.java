package com.jot.notes;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;

/**
 * Continuous speech-to-text on top of Android's SpeechRecognizer. The platform recogniser stops after a
 * pause, so this restarts it until stop() is called, handing back each finished phrase.
 */
final class Dictation implements RecognitionListener {
    interface Callback {
        void onPartial(String text);
        void onPhrase(String text);
        void onLevel(float rms);
        void onStatus(String status);
        void onFatal(String message);
    }

    private final Context ctx;
    private final Callback cb;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private SpeechRecognizer rec;
    private boolean active;
    private int errorsInARow;

    Dictation(Context ctx, Callback cb) {
        this.ctx = ctx;
        this.cb = cb;
    }


    static Intent recognizerIntent(Context c) {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, c.getPackageName());
        i.putExtra("android.speech.extra.SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS", 2500L);
        i.putExtra("android.speech.extra.SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS", 2000L);
        String lang = Languages.current(c);
        if (!lang.isEmpty()) {
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
        }
        return i;
    }

    void start() {
        active = true;
        errorsInARow = 0;
        if (rec == null) {
            rec = SpeechRecognizer.createSpeechRecognizer(ctx);
            rec.setRecognitionListener(this);
        }
        listen();
    }

    private void listen() {
        if (!active || rec == null) return;
        try {
            rec.startListening(recognizerIntent(ctx));
        } catch (RuntimeException e) {
            fatal("Speech recognition couldn't start: " + e.getMessage());
        }
    }

    private void restart(long delay) {
        if (!active) return;
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                if (!active || rec == null) return;
                rec.cancel();
                listen();
            }
        }, delay);
    }

    /** Restart immediately so a newly chosen language takes effect. */
    void switchLanguage() {
        if (!active || rec == null) return;
        handler.removeCallbacksAndMessages(null);
        rec.cancel();
        errorsInARow = 0;
        listen();
    }

    /** Stops listening; a phrase still being spoken is delivered via onPhrase. */
    void stop() {
        active = false;
        handler.removeCallbacksAndMessages(null);
        if (rec != null) rec.stopListening();
    }

    void destroy() {
        active = false;
        handler.removeCallbacksAndMessages(null);
        if (rec != null) {
            rec.cancel();
            rec.destroy();
            rec = null;
        }
    }

    private void fatal(String msg) {
        active = false;
        cb.onFatal(msg);
    }

    private static String first(Bundle b) {
        if (b == null) return "";
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return r == null || r.isEmpty() || r.get(0) == null ? "" : r.get(0).trim();
    }

    // ---- RecognitionListener ----
    @Override public void onReadyForSpeech(Bundle params) { cb.onStatus("Listening… speak naturally"); }
    @Override public void onBeginningOfSpeech() { cb.onStatus("Listening…"); }
    @Override public void onRmsChanged(float rmsdB) { cb.onLevel(rmsdB); }
    @Override public void onBufferReceived(byte[] buffer) { }
    @Override public void onEndOfSpeech() { if (active) cb.onStatus("Got it — keep going, or tap Done"); }
    @Override public void onEvent(int eventType, Bundle params) { }

    @Override public void onPartialResults(Bundle partial) {
        String t = first(partial);
        if (!t.isEmpty()) cb.onPartial(t);
    }

    @Override public void onResults(Bundle results) {
        errorsInARow = 0;
        String t = first(results);
        cb.onPartial("");
        if (!t.isEmpty()) cb.onPhrase(t);
        if (active) restart(80);
    }

    @Override public void onError(int error) {
        switch (error) {
            case SpeechRecognizer.ERROR_NO_MATCH:
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                // Silence or unclear audio — just keep listening.
                if (active) restart(80);
                return;
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                fatal("Microphone permission is off for Jot Notes.");
                return;
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
            case 11: // ERROR_SERVER_DISCONNECTED
                fatal("No connection to the speech service. Connect to the internet, or download an "
                        + "offline speech pack in your phone's Google voice settings.");
                return;
            case 12: // ERROR_LANGUAGE_NOT_SUPPORTED
            case 13: // ERROR_LANGUAGE_UNAVAILABLE
                fatal("This voice language isn't available on your phone. Pick another in Aa → Voice language.");
                return;
            default:
                // CLIENT / BUSY / AUDIO / SERVER: retry a few times before giving up.
                if (!active) return;
                if (++errorsInARow > 6) {
                    fatal("Speech recognition keeps failing (code " + error + "). Try again in a moment.");
                    return;
                }
                restart(error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ? 500 : 250);
        }
    }
}
