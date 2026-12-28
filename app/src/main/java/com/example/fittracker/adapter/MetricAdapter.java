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
import com.example.fittracker.model.HealthMetric;
import com.example.fittracker.util.DateFmt;

import java.util.ArrayList;
import java.util.List;

/** Адаптер истории ежедневных показателей здоровья. */
public class MetricAdapter extends RecyclerView.Adapter<MetricAdapter.VH> {

    public interface Listener {
        void onDelete(HealthMetric metric);
    }

    private final List<HealthMetric> items = new ArrayList<>();
    private final Listener listener;

    public MetricAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<HealthMetric> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_metric, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        HealthMetric m = items.get(position);
        Context c = h.itemView.getContext();
        h.date.setText(DateFmt.toDisplay(m.date));
        h.weight.setText(c.getString(R.string.weight_value, m.weight));
        h.details.setText(c.getString(R.string.metric_details, m.pulse, m.steps, m.sleepHours, m.waterMl));
        h.delete.setOnClickListener(v -> listener.onDelete(m));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView date;
        final TextView weight;
        final TextView details;
        final ImageButton delete;

        VH(@NonNull View itemView) {
            super(itemView);
            date = itemView.findViewById(R.id.tv_metric_date);
            weight = itemView.findViewById(R.id.tv_metric_weight);
            details = itemView.findViewById(R.id.tv_metric_details);
            delete = itemView.findViewById(R.id.btn_metric_delete);
        }
    }
}
