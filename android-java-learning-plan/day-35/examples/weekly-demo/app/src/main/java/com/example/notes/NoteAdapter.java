package com.example.notes;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.notes.databinding.ItemNoteBinding;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    private List<Note> notes = new ArrayList<>();
    private List<Note> notesFull = new ArrayList<>();
    private final OnNoteClickListener listener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    public interface OnNoteClickListener {
        void onNoteClick(Note note);
        void onNoteLongClick(Note note);
    }

    public NoteAdapter(OnNoteClickListener listener) {
        this.listener = listener;
    }

    public void setNotes(List<Note> notes) {
        this.notes = new ArrayList<>(notes);
        this.notesFull = new ArrayList<>(notes);
        notifyDataSetChanged();
    }

    public void filter(String query) {
        List<Note> filtered = new ArrayList<>();
        if (query == null || query.trim().isEmpty()) {
            filtered.addAll(notesFull);
        } else {
            String lower = query.toLowerCase(Locale.getDefault());
            for (Note note : notesFull) {
                if ((note.getTitle() != null && note.getTitle().toLowerCase(Locale.getDefault()).contains(lower))
                        || (note.getContent() != null && note.getContent().toLowerCase(Locale.getDefault()).contains(lower))) {
                    filtered.add(note);
                }
            }
        }
        this.notes = filtered;
        notifyDataSetChanged();
    }

    public Note removeItem(int position) {
        Note note = notes.remove(position);
        notesFull.remove(note);
        notifyItemRemoved(position);
        return note;
    }

    public void restoreItem(Note note, int position) {
        notes.add(position, note);
        notesFull.add(note);
        notifyItemInserted(position);
    }

    public List<Note> getNotes() {
        return notes;
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNoteBinding binding = ItemNoteBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new NoteViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = notes.get(position);
        holder.binding.tvTitle.setText(note.getTitle());
        holder.binding.tvContent.setText(note.getContent());
        holder.binding.tvDate.setText(dateFormat.format(new Date(note.getUpdateTime())));

        if (note.getImagePath() != null && !note.getImagePath().isEmpty()) {
            File imgFile = new File(note.getImagePath());
            if (imgFile.exists()) {
                holder.binding.ivThumbnail.setImageURI(android.net.Uri.fromFile(imgFile));
                holder.binding.ivThumbnail.setVisibility(android.view.View.VISIBLE);
            } else {
                holder.binding.ivThumbnail.setVisibility(android.view.View.GONE);
            }
        } else {
            holder.binding.ivThumbnail.setVisibility(android.view.View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onNoteClick(note));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onNoteLongClick(note);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {
        final ItemNoteBinding binding;

        NoteViewHolder(@NonNull ItemNoteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
