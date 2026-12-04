package com.jot.notes;

import java.util.ArrayList;
import java.util.List;

/** A single note. Checklist items are stored in the body as "[ ] text" / "[x] text" lines. */
final class Note {
    static final int TEXT = 0, CHECKLIST = 1, LINK = 2, CODE = 3, VOICE = 4;
    static final int TYPE_COUNT = 5;
    static final String[] TYPE_NAMES = {"Note", "Checklist", "Link", "Code", "Voice"};
    static final String[] TYPE_PLURALS = {"Notes", "Checklists", "Links", "Code", "Voice"};
    static final String[] TYPE_HINTS = {
            "Free-form writing, ideas, meeting notes",
            "To-dos, shopping, packing — tick items off",
            "Save a web address with your own notes",
            "Snippets & commands in a monospace font",
            "Speak — your words are typed out for you"
    };

    long id = -1;
    int type = TEXT;
    String title = "";
    String body = "";
    String url = "";
    boolean pinned;
    long created;
    long updated;

    static final class Item {
        boolean done;
        String text;
        Item(boolean done, String text) { this.done = done; this.text = text; }
    }

    static String typeName(int t) { return t >= 0 && t < TYPE_NAMES.length ? TYPE_NAMES[t] : "Note"; }

    List<Item> items() {
        ArrayList<Item> list = new ArrayList<Item>();
        if (body == null || body.isEmpty()) return list;
        for (String line : body.split("\n", -1)) {
            if (line.startsWith("[x] ") || line.startsWith("[X] ")) list.add(new Item(true, line.substring(4)));
            else if (line.startsWith("[ ] ")) list.add(new Item(false, line.substring(4)));
            else if (!line.trim().isEmpty()) list.add(new Item(false, line.trim()));
        }
        return list;
    }

    static String itemsToBody(List<Item> items) {
        StringBuilder sb = new StringBuilder();
        for (Item it : items) {
            String t = it.text == null ? "" : it.text.replace('\n', ' ').trim();
            if (t.isEmpty()) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(it.done ? "[x] " : "[ ] ").append(t);
        }
        return sb.toString();
    }

    int doneCount() {
        int n = 0;
        for (Item it : items()) if (it.done) n++;
        return n;
    }

    boolean isBlank() {
        return title.trim().isEmpty() && body.trim().isEmpty() && url.trim().isEmpty();
    }

    static String hostOf(String url) {
        String u = url.trim();
        int s = u.indexOf("://");
        if (s >= 0) u = u.substring(s + 3);
        int slash = u.indexOf('/');
        if (slash >= 0) u = u.substring(0, slash);
        if (u.startsWith("www.")) u = u.substring(4);
        return u;
    }

    private String firstLine() {
        String src = body;
        for (String line : src.split("\n")) {
            String l = line.trim();
            if (l.startsWith("[ ] ") || l.startsWith("[x] ") || l.startsWith("[X] ")) l = l.substring(4).trim();
            if (!l.isEmpty()) return l;
        }
        return "";
    }

    /** Title for lists and share subjects; falls back to the first line / link host. */
    String displayTitle() {
        String t = title.trim();
        if (!t.isEmpty()) return t;
        if (type == LINK && !url.trim().isEmpty()) return hostOf(url);
        String f = firstLine();
        if (!f.isEmpty()) return f.length() > 80 ? f.substring(0, 80).trim() + "…" : f;
        return "Untitled " + typeName(type).toLowerCase();
    }

    /** Body text for list preview (skips the first line when it is already used as the title). */
    String previewBody() {
        String b = body.trim();
        if (title.trim().isEmpty() && type != LINK) {
            int nl = b.indexOf('\n');
            b = nl < 0 ? "" : b.substring(nl + 1).trim();
        }
        return b;
    }
}
