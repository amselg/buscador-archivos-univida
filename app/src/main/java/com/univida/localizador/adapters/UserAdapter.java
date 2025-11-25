package com.univida.localizador.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.univida.localizador.R;
import com.univida.localizador.activities.ManageUsersActivity;
import com.univida.localizador.databinding.ItemUserBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.User;

import java.util.List;

/**
 * UserAdapter for RecyclerView in ManageUsersActivity
 */
public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {
    private List<User> users;
    private ManageUsersActivity activity;

    public UserAdapter(List<User> users, ManageUsersActivity activity) {
        this.users = users;
        this.activity = activity;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemUserBinding binding = ItemUserBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new UserViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = users.get(position);
        holder.bind(user);
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    class UserViewHolder extends RecyclerView.ViewHolder {
        private ItemUserBinding binding;

        UserViewHolder(ItemUserBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(User user) {
            binding.textViewUserName.setText(user.getNombre());
            binding.textViewUserLogin.setText("Usuario: " + user.getLogin());
            binding.textViewUserRole.setText("Rol: " + user.getRol());

            if (user.getExpiracion() != null) {
                binding.textViewUserExpiration.setText("Expira: " + user.getExpiracion());
                binding.textViewUserExpiration.setVisibility(View.VISIBLE);
            } else {
                binding.textViewUserExpiration.setVisibility(View.GONE);
            }

            // Show "Extender Estadía" button only for 'pasante' role
            if ("pasante".equals(user.getRol())) {
                binding.buttonExtendStay.setVisibility(View.VISIBLE);
            } else {
                binding.buttonExtendStay.setVisibility(View.GONE);
            }

            binding.buttonDelete.setOnClickListener(v -> {
                showDeleteConfirmation(user);
            });

            binding.buttonExtendStay.setOnClickListener(v -> {
                activity.onUserExpirationExtended(user.getId());
            });

            binding.buttonSendPassword.setOnClickListener(v -> {
                activity.onUserSendPassword(user);
            });
        }

        private void showDeleteConfirmation(User user) {
            new AlertDialog.Builder(binding.getRoot().getContext())
                    .setTitle("Eliminar Usuario")
                    .setMessage("¿Está seguro de eliminar a " + user.getNombre() + "?")
                    .setPositiveButton("Eliminar", (dialog, which) -> {
                        DatabaseHelper dbHelper = DatabaseHelper.getInstance(binding.getRoot().getContext());
                        boolean success = dbHelper.deleteUser(user.getId());
                        if (success) {
                            // Sincronizar con Firebase
                            com.univida.localizador.data.FirebaseHelper.getInstance()
                                    .deleteUser(user.getId())
                                    .addOnSuccessListener(aVoid -> {
                                        Toast.makeText(binding.getRoot().getContext(),
                                                "Usuario eliminado y sincronizado", Toast.LENGTH_SHORT).show();
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(binding.getRoot().getContext(),
                                                "Usuario eliminado localmente. Error al sincronizar: " + e.getMessage(),
                                                Toast.LENGTH_LONG).show();
                                    });

                            activity.onUserDeleted();
                        } else {
                            Toast.makeText(binding.getRoot().getContext(),
                                    "Error al eliminar usuario", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
        }
    }
}
