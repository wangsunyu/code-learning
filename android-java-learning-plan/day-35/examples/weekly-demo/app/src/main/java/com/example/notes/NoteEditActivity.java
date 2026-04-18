package com.example.notes;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.notes.databinding.ActivityNoteEditBinding;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NoteEditActivity extends AppCompatActivity {

    private ActivityNoteEditBinding binding;

    private NoteRepository repository;
    private int noteId = -1;
    private String currentImagePath = null;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        String copiedPath = copyImageToAppDir(uri);
                        if (copiedPath != null) {
                            currentImagePath = copiedPath;
                            showImage(currentImagePath);
                        }
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNoteEditBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        repository = new NoteRepository(this);

        noteId = getIntent().getIntExtra("note_id", -1);
        if (noteId != -1) {
            setTitle("Edit Note");
            loadNote(noteId);
        } else {
            setTitle("New Note");
        }

        binding.btnPickImage.setOnClickListener(v -> pickImage());
        binding.btnSave.setOnClickListener(v -> saveNote());
    }

    private void loadNote(int id) {
        executor.execute(() -> {
            Note note = AppDatabase.getInstance(NoteEditActivity.this).noteDao().getById(id);
            mainHandler.post(() -> {
                if (note != null) {
                    binding.etTitle.setText(note.getTitle());
                    binding.etContent.setText(note.getContent());
                    currentImagePath = note.getImagePath();
                    showImage(currentImagePath);
                }
            });
        });
    }

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        pickImageLauncher.launch(Intent.createChooser(intent, "Select Image"));
    }

    private String copyImageToAppDir(Uri uri) {
        try {
            File dir = new File(getFilesDir(), "images");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String fileName = "img_" + System.currentTimeMillis() + ".jpg";
            File destFile = new File(dir, fileName);

            InputStream in = getContentResolver().openInputStream(uri);
            OutputStream out = new FileOutputStream(destFile);

            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            in.close();
            out.close();

            return destFile.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to save image", Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private void showImage(String path) {
        if (path != null && !path.isEmpty()) {
            File file = new File(path);
            if (file.exists()) {
                binding.ivImage.setImageURI(Uri.fromFile(file));
            }
        }
    }

    private void saveNote() {
        String title = binding.etTitle.getText().toString().trim();
        String content = binding.etContent.getText().toString().trim();

        if (title.isEmpty()) {
            Toast.makeText(this, "Title is required", Toast.LENGTH_SHORT).show();
            return;
        }

        Note note = new Note();
        note.setId(noteId);
        note.setTitle(title);
        note.setContent(content);
        note.setImagePath(currentImagePath);
        note.setUpdateTime(new Date().getTime());

        if (noteId == -1) {
            repository.insert(note, () -> {
                runOnUiThread(() -> {
                    setResult(RESULT_OK);
                    finish();
                });
            });
        } else {
            repository.update(note, () -> {
                runOnUiThread(() -> {
                    setResult(RESULT_OK);
                    finish();
                });
            });
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
    }
}
