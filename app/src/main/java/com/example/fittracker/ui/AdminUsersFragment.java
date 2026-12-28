package com.example.fittracker.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittracker.R;
import com.example.fittracker.adapter.UserAdapter;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.User;
import com.example.fittracker.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/** Админ: список пользователей, смена роли и удаление (с каскадным удалением их данных). */
public class AdminUsersFragment extends Fragment implements UserAdapter.Listener {
    private UserAdapter adapter;
    private Repository repo;
    private AlertDialog dialog;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_users, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = Repository.get(requireContext());
        long me = new SessionManager(requireContext()).getUserId();
        RecyclerView rv = view.findViewById(R.id.rv_users);
        adapter = new UserAdapter(me, this);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);
        load();
    }

    @Override
    public void onDestroyView() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
        super.onDestroyView();
    }

    private void load() {
        repo.getUsers(new Repository.Callback<List<User>>() {
            @Override
            public void onSuccess(List<User> result) {
                if (isAdded() && getView() != null) {
                    adapter.submit(result);
                }
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    @Override
    public void onToggleRole(User user) {
        String newRole = user.isAdmin() ? User.ROLE_CLIENT : User.ROLE_ADMIN;
        repo.setUserRole(user.id, newRole, new Repository.Callback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                toast(getString(R.string.msg_role_changed));
                if (isAdded()) {
                    load();
                }
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    @Override
    public void onDelete(User user) {
        dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_user_title)
                .setMessage(getString(R.string.dialog_delete_user_message, user.fullName))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, which) ->
                        repo.deleteUser(user.id, new Repository.Callback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                toast(getString(R.string.msg_user_deleted));
                                if (isAdded()) {
                                    load();
                                }
                            }

                            @Override
                            public void onError(String message) {
                                toast(message);
                            }
                        }))
                .show();
    }

    private void toast(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
        }
    }
}
