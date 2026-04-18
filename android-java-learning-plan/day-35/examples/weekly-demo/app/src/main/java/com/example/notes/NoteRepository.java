package com.example.notes;

import android.content.Context;
import android.os.AsyncTask;

import java.util.List;

public class NoteRepository {
    private final NoteDao noteDao;

    public NoteRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.noteDao = db.noteDao();
    }

    public List<Note> getAllNotes() {
        return noteDao.getAll();
    }

    public void insert(Note note, Runnable onComplete) {
        new AsyncTask<Void, Void, Void>() {
            @Override
            protected Void doInBackground(Void... voids) {
                noteDao.insert(note);
                return null;
            }

            @Override
            protected void onPostExecute(Void aVoid) {
                if (onComplete != null) onComplete.run();
            }
        }.execute();
    }

    public void update(Note note, Runnable onComplete) {
        new AsyncTask<Void, Void, Void>() {
            @Override
            protected Void doInBackground(Void... voids) {
                noteDao.update(note);
                return null;
            }

            @Override
            protected void onPostExecute(Void aVoid) {
                if (onComplete != null) onComplete.run();
            }
        }.execute();
    }

    public void delete(Note note, Runnable onComplete) {
        new AsyncTask<Void, Void, Void>() {
            @Override
            protected Void doInBackground(Void... voids) {
                noteDao.delete(note);
                return null;
            }

            @Override
            protected void onPostExecute(Void aVoid) {
                if (onComplete != null) onComplete.run();
            }
        }.execute();
    }
}
