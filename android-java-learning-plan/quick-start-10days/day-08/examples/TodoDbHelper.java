package com.example.day08;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class TodoDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "todo.db";
    private static final int DB_VERSION = 1;

    public TodoDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE todos (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, completed INTEGER DEFAULT 0)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { }

    public long addTodo(String title) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("completed", 0);
        return db.insert("todos", null, cv);
    }

    public Cursor getAllTodos() {
        return getReadableDatabase().query("todos", null, null, null, null, null, null);
    }

    public int updateTodo(int id, String title, int completed) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("completed", completed);
        return db.update("todos", cv, "id=?", new String[]{String.valueOf(id)});
    }

    public int deleteTodo(int id) {
        return getWritableDatabase().delete("todos", "id=?", new String[]{String.valueOf(id)});
    }
}
