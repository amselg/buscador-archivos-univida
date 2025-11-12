package com.univida.localizador.activities;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.univida.localizador.databinding.ActivityManageLocationsBinding;
import com.univida.localizador.db.DatabaseHelper;
import com.univida.localizador.models.Location;

import java.util.List;

/**
 * ManageLocationsActivity - View all locations
 */
public class ManageLocationsActivity extends AppCompatActivity {
    private ActivityManageLocationsBinding binding;
    private DatabaseHelper dbHelper;
    private List<Location> locations;
    private ArrayAdapter<Location> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManageLocationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbHelper = DatabaseHelper.getInstance(this);
        loadLocations();
    }

    private void loadLocations() {
        locations = dbHelper.getAllLocations();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, locations);
        binding.listViewLocations.setAdapter(adapter);
        
        if (locations.isEmpty()) {
            Toast.makeText(this, "No hay ubicaciones registradas", Toast.LENGTH_SHORT).show();
        }
    }
}

