package com.example.fittracker.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittracker.R;
import com.example.fittracker.model.Workout;
import com.example.fittracker.util.DateFmt;

import java.util.ArrayList;
import java.util.List;

/** Кастомный адаптер списка тренировок (RecyclerView + ViewHolder). */
public class WorkoutAdapter extends RecyclerView.Adapter<WorkoutAdapter.VH> {

    public interface Listener {
        void onClick(Workout workout);

        void onDelete(Workout workout);
    }

    private final List<Workout> items = new ArrayList<>();
    private final Listener listener;

    public WorkoutAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Workout> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_workout, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Workout w = items.get(position);
        h.name.setText(w.exerciseName);
        h.meta.setText(h.itemView.getContext().getString(R.string.workout_meta, w.category, w.durationMin));
        h.date.setText(h.itemView.getContext().getString(R.string.workout_date_time,
                DateFmt.toDisplay(w.date), w.time));
        h.kcal.setText(h.itemView.getContext().getString(R.string.kcal_value, w.calories));
        h.itemView.setOnClickListener(v -> listener.onClick(w));
        h.delete.setOnClickListener(v -> listener.onDelete(w));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView meta;
        final TextView date;
        final TextView kcal;
        final ImageButton delete;

        VH(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tv_item_name);
            meta = itemView.findViewById(R.id.tv_item_meta);
            date = itemView.findViewById(R.id.tv_item_date);
            kcal = itemView.findViewById(R.id.tv_item_kcal);
            delete = itemView.findViewById(R.id.btn_item_delete);
        }
    }
}
