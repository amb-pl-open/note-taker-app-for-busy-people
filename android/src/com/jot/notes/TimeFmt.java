package com.jot.notes;

import android.content.Context;
import android.text.format.DateFormat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

final class TimeFmt {
    private TimeFmt() { }

    private static String f(String pattern, long t) {
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date(t));
    }

    static String time(Context c, long t) {
        return f(DateFormat.is24HourFormat(c) ? "HH:mm" : "h:mm a", t);
    }

    /** "Today, 6:12 PM" / "Yesterday, 9:01 AM" / "Fri, 27 Nov, 4:00 PM" / "3 Mar 2025, 4:00 PM" */
    static String relative(Context c, long t) {
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(t);
        String time = time(c, t);
        if (sameDay(now, then)) return "Today, " + time;
        Calendar y = (Calendar) now.clone();
        y.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(y, then)) return "Yesterday, " + time;
        if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR)) return f("EEE, d MMM", t) + ", " + time;
        return f("d MMM yyyy", t) + ", " + time;
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    /** "Sun, 29 Nov 2026 · 6:12 PM" */
    static String full(Context c, long t) { return f("EEE, d MMM yyyy", t) + " · " + time(c, t); }

    /** "29 Nov 2026, 6:12 PM" — used in shared text and inserted stamps. */
    static String stamp(Context c, long t) { return f("d MMM yyyy", t) + ", " + time(c, t); }
}
