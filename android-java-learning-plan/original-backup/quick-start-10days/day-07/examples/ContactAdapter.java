package com.example.day07;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.VH> {

    private final List<Contact> data;

    public ContactAdapter(List<Contact> data) {
        this.data = data;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(android.R.layout.simple_list_item_2, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Contact c = data.get(position);
        holder.tvName.setText(c.name);
        holder.tvPhone.setText(c.phone);
        holder.itemView.setOnClickListener(v ->
            Toast.makeText(v.getContext(), c.name, Toast.LENGTH_SHORT).show()
        );
        holder.itemView.setOnLongClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                data.remove(pos);
                notifyItemRemoved(pos);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvPhone;
        VH(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(android.R.id.text1);
            tvPhone = itemView.findViewById(android.R.id.text2);
        }
    }

    public static class Contact {
        public String name;
        public String phone;
        public Contact(String name, String phone) {
            this.name = name; this.phone = phone;
        }
    }
}
