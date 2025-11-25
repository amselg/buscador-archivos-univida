
package com.univida.localizador.data;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.univida.localizador.models.Archive;
import com.univida.localizador.models.Location;
import com.univida.localizador.models.User;
import com.google.android.gms.tasks.Task;
import com.univida.localizador.models.HistoryEntry;

public class FirebaseHelper {
    private static FirebaseHelper instance;
    private FirebaseDatabase database;
    private DatabaseReference usersRef;
    private DatabaseReference archivesRef;
    private DatabaseReference locationsRef;
    private DatabaseReference historyRef;

    private FirebaseHelper() {
        database = FirebaseDatabase.getInstance();
        usersRef = database.getReference("usuarios");
        archivesRef = database.getReference("archivos_registrados");
        locationsRef = database.getReference("ubicaciones");
        historyRef = database.getReference("historial");
    }

    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseHelper();
        }
        return instance;
    }

    // Users
    public Task<Void> saveUser(User user) {
        return usersRef.child(user.getId()).setValue(user);
    }

    public Task<Void> updateUser(User user) {
        return usersRef.child(user.getId()).setValue(user);
    }

    public Task<Void> deleteUser(String userId) {
        return usersRef.child(userId).removeValue();
    }

    public DatabaseReference getUsersRef() {
        return usersRef;
    }

    // Archives
    public Task<Void> saveArchive(Archive archive) {
        return archivesRef.child(archive.getId()).setValue(archive);
    }

    public Task<Void> updateArchive(Archive archive) {
        return archivesRef.child(archive.getId()).setValue(archive);
    }

    public Task<Void> deleteArchive(String archiveId) {
        return archivesRef.child(archiveId).removeValue();
    }

    public DatabaseReference getArchivesRef() {
        return archivesRef;
    }

    // Locations
    public Task<Void> saveLocation(Location location) {
        return locationsRef.child(location.getId()).setValue(location);
    }

    public Task<Void> updateLocation(Location location) {
        return locationsRef.child(location.getId()).setValue(location);
    }

    public Task<Void> deleteLocation(String locationId) {
        return locationsRef.child(locationId).removeValue();
    }

    public DatabaseReference getLocationsRef() {
        return locationsRef;
    }

    // History
    public Task<Void> saveHistory(com.univida.localizador.models.HistoryEntry historyEntry) {
        return historyRef.child(historyEntry.getId()).setValue(historyEntry);
    }

    public Task<Void> updateArchiveLocation(String archiveId, String locationId) {
        return archivesRef.child(archiveId).child("idUbicacionFk").setValue(locationId);
    }

    public void startSync(android.content.Context context) {
        com.univida.localizador.db.DatabaseHelper dbHelper = com.univida.localizador.db.DatabaseHelper
                .getInstance(context);

        // Sync Users
        usersRef.addChildEventListener(new com.google.firebase.database.ChildEventListener() {
            @Override
            public void onChildAdded(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
                User user = snapshot.getValue(User.class);
                if (user != null)
                    dbHelper.upsertUser(user);
            }

            @Override
            public void onChildChanged(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
                User user = snapshot.getValue(User.class);
                if (user != null)
                    dbHelper.upsertUser(user);
            }

            @Override
            public void onChildRemoved(com.google.firebase.database.DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null)
                    dbHelper.deleteUser(user.getId());
            }

            @Override
            public void onChildMoved(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
            }

            @Override
            public void onCancelled(com.google.firebase.database.DatabaseError error) {
            }
        });

        // Sync Archives
        archivesRef.addChildEventListener(new com.google.firebase.database.ChildEventListener() {
            @Override
            public void onChildAdded(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
                Archive archive = snapshot.getValue(Archive.class);
                if (archive != null)
                    dbHelper.upsertArchive(archive);
            }

            @Override
            public void onChildChanged(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
                Archive archive = snapshot.getValue(Archive.class);
                if (archive != null)
                    dbHelper.upsertArchive(archive);
            }

            @Override
            public void onChildRemoved(com.google.firebase.database.DataSnapshot snapshot) {
                Archive archive = snapshot.getValue(Archive.class);
                if (archive != null) {
                    dbHelper.deleteArchive(archive.getId());
                } else {
                    // Fallback if model parsing fails, try using key
                    dbHelper.deleteArchive(snapshot.getKey());
                }
            }

            @Override
            public void onChildMoved(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
            }

            @Override
            public void onCancelled(com.google.firebase.database.DatabaseError error) {
            }
        });

        // Sync Locations
        locationsRef.addChildEventListener(new com.google.firebase.database.ChildEventListener() {
            @Override
            public void onChildAdded(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
                Location location = snapshot.getValue(Location.class);
                if (location != null)
                    dbHelper.upsertLocation(location);
            }

            @Override
            public void onChildChanged(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
                Location location = snapshot.getValue(Location.class);
                if (location != null)
                    dbHelper.upsertLocation(location);
            }

            @Override
            public void onChildRemoved(com.google.firebase.database.DataSnapshot snapshot) {
                Location location = snapshot.getValue(Location.class);
                if (location != null)
                    dbHelper.deleteLocation(location.getId());
            }

            @Override
            public void onChildMoved(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
            }

            @Override
            public void onCancelled(com.google.firebase.database.DatabaseError error) {
            }
        });

        // Sync History
        historyRef.addChildEventListener(new com.google.firebase.database.ChildEventListener() {
            @Override
            public void onChildAdded(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
                HistoryEntry entry = snapshot.getValue(HistoryEntry.class);
                if (entry != null)
                    dbHelper.upsertHistory(entry);
            }

            @Override
            public void onChildChanged(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
                HistoryEntry entry = snapshot.getValue(HistoryEntry.class);
                if (entry != null)
                    dbHelper.upsertHistory(entry);
            }

            @Override
            public void onChildRemoved(com.google.firebase.database.DataSnapshot snapshot) {
            }

            @Override
            public void onChildMoved(com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
            }

            @Override
            public void onCancelled(com.google.firebase.database.DatabaseError error) {
            }
        });
    }
}
