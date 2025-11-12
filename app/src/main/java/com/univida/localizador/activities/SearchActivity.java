package com.univida.localizador.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.univida.localizador.databinding.ActivitySearchBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.Archive;
import com.univida.localizador.models.Location;
import com.univida.localizador.models.User;
import com.univida.localizador.models.UserManager;

/**
 * SearchActivity - Search for archives by code reference
 */
public class SearchActivity extends AppCompatActivity {
    private ActivitySearchBinding binding;
    private DatabaseHelper dbHelper;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySearchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = DatabaseHelper.getInstance(this);
        currentUser = UserManager.getInstance().getCurrentUser();

        // Show "Ver Historial" button only for 'super' user
        if (currentUser != null && "super".equals(currentUser.getRol())) {
            binding.buttonViewHistory.setVisibility(View.VISIBLE);
        } else {
            binding.buttonViewHistory.setVisibility(View.GONE);
        }

        binding.buttonSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performSearch();
            }
        });

        binding.buttonViewHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String codRef = binding.editTextSearchCode.getText().toString().trim();
                if (TextUtils.isEmpty(codRef)) {
                    Toast.makeText(SearchActivity.this, "Ingrese un código para ver el historial", 
                                 Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(SearchActivity.this, HistoryAuditActivity.class);
                intent.putExtra("filter_code", codRef);
                startActivity(intent);
            }
        });
    }

    private void performSearch() {
        String codRef = binding.editTextSearchCode.getText().toString().trim();
        
        if (TextUtils.isEmpty(codRef)) {
            Toast.makeText(this, "Ingrese un código de referencia", Toast.LENGTH_SHORT).show();
            return;
        }

        Archive archive = dbHelper.searchArchiveByCode(codRef);
        if (archive == null) {
            binding.textViewResult.setText("Archivo no encontrado");
            binding.textViewLocation.setText("");
            binding.textViewDate.setText("");
            binding.textViewUser.setText("");
            Toast.makeText(this, "No se encontró el archivo", Toast.LENGTH_SHORT).show();
            return;
        }

        // Display archive information
        binding.textViewResult.setText("Código: " + archive.getCodReferencia() + "\nSerie: " + archive.getSerie());
        
        Location location = dbHelper.getLocationById(archive.getIdUbicacionFk());
        if (location != null) {
            binding.textViewLocation.setText("Ubicación: " + location.toString());
        } else {
            binding.textViewLocation.setText("Ubicación: No disponible");
        }
        
        binding.textViewDate.setText("Fecha de registro: " + archive.getFechaRegistro());
        binding.textViewUser.setText("Usuario: " + archive.getUsuarioRegistro());
    }
}

