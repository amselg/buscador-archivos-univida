package com.univida.localizador.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.univida.localizador.R;
import com.univida.localizador.models.Location;

import java.util.List;

public class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.LocationViewHolder> {

    private List<Location> locations;
    private Context context;
    private OnLocationActionListener listener;

    public interface OnLocationActionListener {
        void onEdit(Location location);

        void onDelete(Location location);
    }

    public LocationAdapter(List<Location> locations, Context context, OnLocationActionListener listener) {
        this.locations = locations;
        this.context = context;
        this.listener = listener;
    }

    @NonNull
    @Override
    public LocationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_user_card, parent, false); // Reusing
                                                                                                  // item_user_card
                                                                                                  // layout structure
        return new LocationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LocationViewHolder holder, int position) {
        Location location = locations.get(position);

        // Customize for Location data
        holder.textName.setText(location.getDeposito());
        holder.textRole.setText("Estante: " + location.getEstante() + " - Sección: " + location.getSeccion());
        holder.textLogin.setVisibility(View.GONE); // Not needed for location

        // Icon
        holder.iconUser.setImageResource(R.drawable.ic_map_24dp);

        holder.btnDelete.setOnClickListener(v -> listener.onDelete(location));

        // We can repurpose the "Extend" button or just use the card click for edit
        holder.btnExtend.setVisibility(View.GONE); // Hide extend button

        holder.itemView.setOnClickListener(v -> listener.onEdit(location));

        // Animation
        android.view.animation.Animation animation = android.view.animation.AnimationUtils.loadAnimation(context,
                R.anim.item_fall_down);
        holder.itemView.startAnimation(animation);
    }

    @Override
    public int getItemCount() {
        return locations.size();
    }

    public static class LocationViewHolder extends RecyclerView.ViewHolder {
        TextView textName, textLogin, textRole;
        ImageButton btnDelete, btnExtend;
        android.widget.ImageView iconUser;

        public LocationViewHolder(@NonNull View itemView) {
            super(itemView);
            textName = itemView.findViewById(R.id.textName);
            textLogin = itemView.findViewById(R.id.textLogin);
            textRole = itemView.findViewById(R.id.textRole);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            btnExtend = itemView.findViewById(R.id.btnExtend);
            iconUser = itemView.findViewById(R.id.iconUser);
        }
    }
}
