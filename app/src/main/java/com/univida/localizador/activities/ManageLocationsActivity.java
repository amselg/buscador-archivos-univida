package com.univida.localizador.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.univida.localizador.R;
import com.univida.localizador.adapters.LocationAdapter;
import com.univida.localizador.databinding.ActivityManageLocationsBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.Location;

import java.util.List;

public class ManageLocationsActivity extends BaseActivity implements LocationAdapter.OnLocationActionListener {

    private ActivityManageLocationsBinding binding;
    private DatabaseHelper dbHelper;
    private List<Location> locations;
    private LocationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManageLocationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Toolbar back navigation
        setSupportActionBar(binding.toolbarLocations);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        binding.toolbarLocations.setNavigationOnClickListener(v -> onBackPressed());

        dbHelper = DatabaseHelper.getInstance(this);

        binding.recyclerViewLocations.setLayoutManager(new LinearLayoutManager(this));

        binding.fabAddLocation.setOnClickListener(v -> toggleAddLocationCard(true));
        binding.buttonCancelAdd.setOnClickListener(v -> toggleAddLocationCard(false));
        binding.buttonSaveLocation.setOnClickListener(v -> saveLocation());

        loadLocations();
    }

    private void loadLocations() {
        locations = dbHelper.getAllLocations();
        adapter = new LocationAdapter(locations, this, this);
        binding.recyclerViewLocations.setAdapter(adapter);
    }

    private void toggleAddLocationCard(boolean show) {
        if (show) {
            if (binding.cardAddLocation.getVisibility() != View.VISIBLE) {
                binding.cardAddLocation.setVisibility(View.VISIBLE);
                android.view.animation.Animation animation = android.view.animation.AnimationUtils.loadAnimation(this,
                        com.univida.localizador.R.anim.fade_in_slide);
                binding.cardAddLocation.startAnimation(animation);
                binding.fabAddLocation.hide();
            }
        } else {
            if (binding.cardAddLocation.getVisibility() == View.VISIBLE) {
                binding.cardAddLocation.setVisibility(View.GONE);
                binding.fabAddLocation.show();
                // Clear fields
                binding.editTextDeposito.setText("");
                binding.editTextEstante.setText("");
                binding.editTextSeccion.setText("");
            }
        }
    }

    private void saveLocation() {
        String deposito = binding.editTextDeposito.getText().toString().trim();
        String estante = binding.editTextEstante.getText().toString().trim();
        String seccion = binding.editTextSeccion.getText().toString().trim();

        if (deposito.isEmpty() || estante.isEmpty() || seccion.isEmpty()) {
            Toast.makeText(this, "Todos los campos son obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        if (dbHelper.addLocation(deposito, estante, seccion)) {
            Toast.makeText(this, "Ubicación agregada", Toast.LENGTH_SHORT).show();
            loadLocations();
            toggleAddLocationCard(false);
        } else {
            Toast.makeText(this, "Error al agregar ubicación", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onEdit(Location location) {
        showEditLocationDialog(location);
    }

    @Override
    public void onDelete(Location location) {
        showDeleteConfirmationDialog(location);
    }

    private void showEditLocationDialog(Location location) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Editar Ubicación");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_location, null);
        final EditText inputDeposito = view.findViewById(R.id.editTextDeposito);
        final EditText inputEstante = view.findViewById(R.id.editTextEstante);
        final EditText inputSeccion = view.findViewById(R.id.editTextSeccion);

        inputDeposito.setText(location.getDeposito());
        inputEstante.setText(location.getEstante());
        inputSeccion.setText(location.getSeccion());

        builder.setView(view);

        builder.setPositiveButton("Actualizar", (dialog, which) -> {
            String deposito = inputDeposito.getText().toString().trim();
            String estante = inputEstante.getText().toString().trim();
            String seccion = inputSeccion.getText().toString().trim();

            if (deposito.isEmpty() || estante.isEmpty() || seccion.isEmpty()) {
                Toast.makeText(this, "Todos los campos son obligatorios", Toast.LENGTH_SHORT).show();
                return;
            }

            if (dbHelper.updateLocation(location.getId(), deposito, estante, seccion)) {
                Toast.makeText(this, "Ubicación actualizada", Toast.LENGTH_SHORT).show();
                loadLocations();
            } else {
                Toast.makeText(this, "Error al actualizar ubicación", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    private void showDeleteConfirmationDialog(Location location) {
        if (dbHelper.isLocationUsed(location.getId())) {
            new AlertDialog.Builder(this)
                    .setTitle("No se puede eliminar")
                    .setMessage(
                            "Esta ubicación contiene archivos registrados. Debe mover o eliminar los archivos antes de eliminar la ubicación.")
                    .setPositiveButton("Aceptar", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Confirmar Eliminación")
                .setMessage("¿Está seguro de eliminar la ubicación: " + location.toString() + "?")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    if (dbHelper.deleteLocation(location.getId())) {
                        Toast.makeText(this, "Ubicación eliminada", Toast.LENGTH_SHORT).show();
                        loadLocations();
                    } else {
                        Toast.makeText(this, "Error al eliminar ubicación", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
