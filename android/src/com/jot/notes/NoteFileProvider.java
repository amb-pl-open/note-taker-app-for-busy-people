package com.jot.notes;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;

/** Minimal read-only provider that serves files from cache/shared to the app chosen in the share sheet. */
public class NoteFileProvider extends ContentProvider {
    static final String AUTHORITY = "com.jot.notes.files";

    static Uri uriFor(String name) {
        return new Uri.Builder().scheme("content").authority(AUTHORITY).appendPath(name).build();
    }

    @Override public boolean onCreate() { return true; }

    private File fileFor(Uri uri) throws FileNotFoundException {
        String name = uri.getLastPathSegment();
        if (name == null || name.contains("/") || name.contains("..")) throw new FileNotFoundException("bad name");
        File f = new File(new File(getContext().getCacheDir(), "shared"), name);
        if (!f.isFile()) throw new FileNotFoundException(name);
        return f;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        return ParcelFileDescriptor.open(fileFor(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        File f;
        try { f = fileFor(uri); } catch (FileNotFoundException e) { return null; }
        if (projection == null) projection = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        ArrayList<String> cols = new ArrayList<String>();
        ArrayList<Object> vals = new ArrayList<Object>();
        for (String col : projection) {
            if (OpenableColumns.DISPLAY_NAME.equals(col)) { cols.add(col); vals.add(f.getName()); }
            else if (OpenableColumns.SIZE.equals(col)) { cols.add(col); vals.add(f.length()); }
        }
        MatrixCursor mc = new MatrixCursor(cols.toArray(new String[0]), 1);
        mc.addRow(vals.toArray());
        return mc;
    }

    @Override public String getType(Uri uri) {
        String n = uri.getLastPathSegment();
        return n != null && n.endsWith(".md") ? "text/markdown" : "text/plain";
    }

    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
