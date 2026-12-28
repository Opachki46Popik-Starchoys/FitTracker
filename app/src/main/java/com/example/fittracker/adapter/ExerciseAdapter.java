package com.example.fittracker.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittracker.R;
import com.example.fittracker.model.Exercise;

import java.util.ArrayList;
import java.util.List;

/** Адаптер справочника упражнений для панели администратора. */
public class ExerciseAdapter extends RecyclerView.Adapter<ExerciseAdapter.VH> {

    public interface Listener {
        void onEdit(Exercise exercise);

        void onDelete(Exercise exercise);
    }

    private final List<Exercise> items = new ArrayList<>();
    private final Listener listener;

    public ExerciseAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Exercise> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_exercise, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Exercise e = items.get(position);
        Context c = h.itemView.getContext();
        h.name.setText(e.name);
        h.meta.setText(c.getString(R.string.exercise_meta, e.category, e.muscleGroup, e.kcalPerMin));
        h.edit.setOnClickListener(v -> listener.onEdit(e));
        h.delete.setOnClickListener(v -> listener.onDelete(e));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView meta;
        final ImageButton edit;
        final ImageButton delete;

        VH(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tv_ex_name);
            meta = itemView.findViewById(R.id.tv_ex_meta);
            edit = itemView.findViewById(R.id.btn_ex_edit);
            delete = itemView.findViewById(R.id.btn_ex_delete);
        }
    }
}
