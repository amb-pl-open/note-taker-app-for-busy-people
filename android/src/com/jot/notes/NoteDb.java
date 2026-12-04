package com.jot.notes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

final class NoteDb extends SQLiteOpenHelper {
    private static NoteDb instance;

    static synchronized NoteDb get(Context c) {
        if (instance == null) instance = new NoteDb(c.getApplicationContext());
        return instance;
    }

    private NoteDb(Context c) { super(c, "notes.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE notes (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "type INTEGER NOT NULL DEFAULT 0," +
                "title TEXT NOT NULL DEFAULT ''," +
                "body TEXT NOT NULL DEFAULT ''," +
                "url TEXT NOT NULL DEFAULT ''," +
                "pinned INTEGER NOT NULL DEFAULT 0," +
                "created INTEGER NOT NULL," +
                "updated INTEGER NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldV, int newV) { }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    List<Note> list(int typeFilter, String query, boolean byUpdated) {
        StringBuilder where = new StringBuilder();
        ArrayList<String> args = new ArrayList<String>();
        if (typeFilter >= 0) {
            where.append("type=?");
            args.add(String.valueOf(typeFilter));
        }
        if (query != null && !query.trim().isEmpty()) {
            if (where.length() > 0) where.append(" AND ");
            where.append("(title LIKE ? ESCAPE '\\' OR body LIKE ? ESCAPE '\\' OR url LIKE ? ESCAPE '\\')");
            String q = "%" + escapeLike(query.trim()) + "%";
            args.add(q); args.add(q); args.add(q);
        }
        String order = "pinned DESC, " + (byUpdated ? "updated" : "created") + " DESC";
        Cursor c = getReadableDatabase().query("notes", null,
                where.length() == 0 ? null : where.toString(),
                args.isEmpty() ? null : args.toArray(new String[0]), null, null, order);
        ArrayList<Note> out = new ArrayList<Note>();
        try {
            while (c.moveToNext()) out.add(read(c));
        } finally {
            c.close();
        }
        return out;
    }

    int count() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM notes", null);
        try { return c.moveToFirst() ? c.getInt(0) : 0; } finally { c.close(); }
    }

    Note get(long id) {
        Cursor c = getReadableDatabase().query("notes", null, "_id=?",
                new String[]{String.valueOf(id)}, null, null, null);
        try { return c.moveToFirst() ? read(c) : null; } finally { c.close(); }
    }

    long save(Note n) {
        ContentValues v = new ContentValues();
        v.put("type", n.type);
        v.put("title", n.title);
        v.put("body", n.body);
        v.put("url", n.url);
        v.put("pinned", n.pinned ? 1 : 0);
        v.put("created", n.created);
        v.put("updated", n.updated);
        SQLiteDatabase db = getWritableDatabase();
        if (n.id < 0) {
            n.id = db.insert("notes", null, v);
        } else {
            db.update("notes", v, "_id=?", new String[]{String.valueOf(n.id)});
        }
        return n.id;
    }

    void setPinned(long id, boolean pinned) {
        ContentValues v = new ContentValues();
        v.put("pinned", pinned ? 1 : 0);
        getWritableDatabase().update("notes", v, "_id=?", new String[]{String.valueOf(id)});
    }

    void delete(long id) {
        getWritableDatabase().delete("notes", "_id=?", new String[]{String.valueOf(id)});
    }

    private static Note read(Cursor c) {
        Note n = new Note();
        n.id = c.getLong(c.getColumnIndexOrThrow("_id"));
        n.type = c.getInt(c.getColumnIndexOrThrow("type"));
        n.title = c.getString(c.getColumnIndexOrThrow("title"));
        n.body = c.getString(c.getColumnIndexOrThrow("body"));
        n.url = c.getString(c.getColumnIndexOrThrow("url"));
        n.pinned = c.getInt(c.getColumnIndexOrThrow("pinned")) != 0;
        n.created = c.getLong(c.getColumnIndexOrThrow("created"));
        n.updated = c.getLong(c.getColumnIndexOrThrow("updated"));
        return n;
    }
}
