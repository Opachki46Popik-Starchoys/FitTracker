package com.example.fittracker.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittracker.R;
import com.example.fittracker.model.User;

import java.util.ArrayList;
import java.util.List;

/** Адаптер списка пользователей для панели администратора. */
public class UserAdapter extends RecyclerView.Adapter<UserAdapter.VH> {

    public interface Listener {
        void onToggleRole(User user);

        void onDelete(User user);
    }

    private final List<User> items = new ArrayList<>();
    private final Listener listener;
    private final long currentUserId;

    public UserAdapter(long currentUserId, Listener listener) {
        this.currentUserId = currentUserId;
        this.listener = listener;
    }

    public void submit(List<User> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        User u = items.get(position);
        Context c = h.itemView.getContext();
        h.name.setText(u.fullName);
        h.meta.setText(c.getString(R.string.user_meta, u.login,
                c.getString(u.isAdmin() ? R.string.role_admin : R.string.role_client), u.workoutsCount));
        h.role.setText(u.isAdmin() ? R.string.action_make_client : R.string.action_make_admin);
        boolean isSelf = u.id == currentUserId;
        // Нельзя лишить прав или удалить самого себя.
        h.role.setEnabled(!isSelf);
        h.delete.setEnabled(!isSelf);
        h.delete.setAlpha(isSelf ? 0.3f : 1f);
        h.role.setOnClickListener(v -> listener.onToggleRole(u));
        h.delete.setOnClickListener(v -> listener.onDelete(u));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView meta;
        final Button role;
        final ImageButton delete;

        VH(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tv_user_name);
            meta = itemView.findViewById(R.id.tv_user_meta);
            role = itemView.findViewById(R.id.btn_user_role);
            delete = itemView.findViewById(R.id.btn_user_delete);
        }
    }
}
