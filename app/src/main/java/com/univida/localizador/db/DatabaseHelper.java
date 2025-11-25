package com.univida.localizador.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;

import com.univida.localizador.models.Archive;
import com.univida.localizador.models.ArchiveMaster;
import com.univida.localizador.models.HistoryEntry;
import com.univida.localizador.models.Location;
import com.univida.localizador.models.User;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Singleton DatabaseHelper for SQLite operations
 * Manages all database tables and provides CRUD methods
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "localizador_univida.db";
    private static final int DATABASE_VERSION = 6;

    // Table names
    private static final String TABLE_USUARIO = "usuario";
    private static final String TABLE_UBICACION = "ubicacion";
    private static final String TABLE_ARCHIVOS_REGISTRADOS = "archivos_registrados";
    private static final String TABLE_ARCHIVOS_MAESTRA = "archivos_maestra";
    private static final String TABLE_HISTORIAL = "historial";

    // Singleton instance
    private static DatabaseHelper instance;

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createTables(db);
        populateInitialData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_HISTORIAL);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ARCHIVOS_REGISTRADOS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ARCHIVOS_MAESTRA);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_UBICACION);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USUARIO);
        onCreate(db);
    }

    private void createTables(SQLiteDatabase db) {
        // Table: usuario
        db.execSQL("CREATE TABLE " + TABLE_USUARIO + " (" +
                "id TEXT PRIMARY KEY, " +
                "login TEXT UNIQUE NOT NULL, " +
                "pass TEXT NOT NULL, " +
                "nombre TEXT NOT NULL, " +
                "rol TEXT NOT NULL, " +
                "expiracion TEXT, " +
                "email TEXT" +
                ")");

        // Table: ubicacion
        db.execSQL("CREATE TABLE " + TABLE_UBICACION + " (" +
                "id TEXT PRIMARY KEY, " +
                "deposito TEXT NOT NULL, " +
                "estante TEXT NOT NULL, " +
                "seccion TEXT NOT NULL" +
                ")");

        // Table: archivos_maestra (QR codes)
        db.execSQL("CREATE TABLE " + TABLE_ARCHIVOS_MAESTRA + " (" +
                "id TEXT PRIMARY KEY, " +
                "qr_data TEXT UNIQUE NOT NULL, " +
                "cod_referencia TEXT NOT NULL" +
                ")");

        // Table: archivos_registrados (inventory) - SIN CAMPO SERIE
        db.execSQL("CREATE TABLE " + TABLE_ARCHIVOS_REGISTRADOS + " (" +
                "id TEXT PRIMARY KEY, " +
                "cod_referencia TEXT NOT NULL, " +
                "id_ubicacion_fk TEXT NOT NULL, " +
                "fecha_registro TEXT NOT NULL, " +
                "usuario_registro TEXT NOT NULL, " +
                "nombre_completo TEXT, " +
                "FOREIGN KEY(id_ubicacion_fk) REFERENCES " + TABLE_UBICACION + "(id)" +
                ")");

        // Table: historial (audit history)
        db.execSQL("CREATE TABLE " + TABLE_HISTORIAL + " (" +
                "id TEXT PRIMARY KEY, " +
                "cod_archivo TEXT NOT NULL, " +
                "tipo_evento TEXT NOT NULL, " +
                "fecha_evento TEXT NOT NULL, " +
                "usuario TEXT NOT NULL, " +
                "id_ubicacion_anterior TEXT, " +
                "id_ubicacion_nueva TEXT, " +
                "descripcion TEXT" +
                ")");
    }

    private void populateInitialData(SQLiteDatabase db) {
        // Insert only 2 users: camacho and silva
        insertUser(db, "u1", "jcamacho", "123", "Lic. Juan Carlos Camacho", "super", null,
                "jcamacho@univida.com");
        insertUser(db, "u4", "lsilva", "123", "Luis Gustavo Silva Huanca", "pasante", "2025-12-31",
                "lsilva@univida.com");

        // No sample data for locations, archives, or history
    }

    private void insertUser(SQLiteDatabase db, String id, String login, String pass,
            String nombre, String rol, String expiracion, String email) {
        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("login", login);
        values.put("pass", pass);
        values.put("nombre", nombre);
        values.put("rol", rol);
        values.put("expiracion", expiracion);
        values.put("email", email);
        db.insert(TABLE_USUARIO, null, values);
    }

    // CRUD Methods

    public User checkUser(String login, String pass) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USUARIO,
                new String[] { "id", "login", "pass", "nombre", "rol", "expiracion", "email" },
                "login = ? AND pass = ?",
                new String[] { login, pass },
                null, null, null);

        User user = null;
        if (cursor.moveToFirst()) {
            user = new User(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3),
                    cursor.getString(4),
                    cursor.getString(5),
                    cursor.getString(6));
        }
        cursor.close();
        return user;
    }

    public List<Archive> searchArchives(String query) {
        List<Archive> archives = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String searchTerm = "%" + query + "%";

        // SIN CAMPO SERIE
        Cursor cursor = db.query(TABLE_ARCHIVOS_REGISTRADOS,
                new String[] { "id", "cod_referencia", "id_ubicacion_fk", "fecha_registro",
                        "usuario_registro", "nombre_completo" },
                "cod_referencia LIKE ? OR nombre_completo LIKE ?",
                new String[] { searchTerm, searchTerm },
                null, null, "fecha_registro DESC");

        if (cursor.moveToFirst()) {
            do {
                // Constructor: id, codReferencia, idUbicacionFk, fechaRegistro,
                // usuarioRegistro, nombreCompleto
                archives.add(new Archive(
                        cursor.getString(0), // id
                        cursor.getString(1), // cod_referencia
                        cursor.getString(2), // id_ubicacion_fk
                        cursor.getString(3), // fecha_registro
                        cursor.getString(4), // usuario_registro
                        cursor.getString(5) // nombre_completo
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return archives;
    }

    public Archive searchArchiveByCode(String codRef) {
        List<Archive> results = searchArchives(codRef);
        for (Archive archive : results) {
            if (archive.getCodReferencia().equalsIgnoreCase(codRef)) {
                return archive;
            }
        }
        return results.isEmpty() ? null : results.get(0);
    }

    public Location getLocationById(String id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_UBICACION,
                new String[] { "id", "deposito", "estante", "seccion" },
                "id = ?",
                new String[] { id },
                null, null, null);

        Location location = null;
        if (cursor.moveToFirst()) {
            location = new Location(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3));
        }
        cursor.close();
        return location;
    }

    public List<Location> getAllLocations() {
        List<Location> locations = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_UBICACION,
                new String[] { "id", "deposito", "estante", "seccion" },
                null, null, null, null, "deposito, estante, seccion");

        if (cursor.moveToFirst()) {
            do {
                locations.add(new Location(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3)));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return locations;
    }

    public ArchiveMaster getArchiveMasterByQr(String qrData) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_ARCHIVOS_MAESTRA,
                new String[] { "id", "qr_data", "cod_referencia", "serie" },
                "qr_data = ?",
                new String[] { qrData },
                null, null, null);

        ArchiveMaster archiveMaster = null;
        if (cursor.moveToFirst()) {
            archiveMaster = new ArchiveMaster(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3));
        }
        cursor.close();
        return archiveMaster;
    }

    // SIN PARAMETRO SERIE
    // SIN PARAMETRO SERIE
    public String registerNewArchive(String codReferencia, String idUbicacion,
            String usuarioRegistro, String nombreCompleto) {
        SQLiteDatabase db = this.getWritableDatabase();

        try {
            db.beginTransaction();

            String archiveId = "AR-" + System.currentTimeMillis();
            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    .format(new Date());

            // SIN CAMPO SERIE
            ContentValues archiveValues = new ContentValues();
            archiveValues.put("id", archiveId);
            archiveValues.put("cod_referencia", codReferencia);
            archiveValues.put("nombre_completo", nombreCompleto);
            archiveValues.put("id_ubicacion_fk", idUbicacion);
            archiveValues.put("fecha_registro", currentDate);
            archiveValues.put("usuario_registro", usuarioRegistro);
            db.insert(TABLE_ARCHIVOS_REGISTRADOS, null, archiveValues);

            // Insert history entry
            String historyId = "H-" + System.currentTimeMillis();
            ContentValues historyValues = new ContentValues();
            historyValues.put("id", historyId);
            historyValues.put("cod_archivo", codReferencia);
            historyValues.put("tipo_evento", "Creación");
            historyValues.put("fecha_evento", currentDate);
            historyValues.put("usuario", usuarioRegistro);
            historyValues.putNull("id_ubicacion_anterior");
            historyValues.put("id_ubicacion_nueva", idUbicacion);
            historyValues.put("descripcion", "Archivo registrado en " + idUbicacion);
            db.insert(TABLE_HISTORIAL, null, historyValues);

            db.setTransactionSuccessful();
            return archiveId;
        } catch (Exception e) {
            return null;
        } finally {
            db.endTransaction();
        }
    }

    public boolean moveArchive(String codArchivo, String idUbicacionNueva, String usuario) {
        SQLiteDatabase db = this.getWritableDatabase();

        try {
            db.beginTransaction();

            Archive archive = searchArchiveByCode(codArchivo);
            if (archive == null) {
                return false;
            }
            String idUbicacionAnterior = archive.getIdUbicacionFk();

            ContentValues values = new ContentValues();
            values.put("id_ubicacion_fk", idUbicacionNueva);
            db.update(TABLE_ARCHIVOS_REGISTRADOS, values, "cod_referencia = ?",
                    new String[] { codArchivo });

            String historyId = "H-" + System.currentTimeMillis();
            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    .format(new Date());
            ContentValues historyValues = new ContentValues();
            historyValues.put("id", historyId);
            historyValues.put("cod_archivo", codArchivo);
            historyValues.put("tipo_evento", "Movimiento");
            historyValues.put("fecha_evento", currentDate);
            historyValues.put("usuario", usuario);
            historyValues.put("id_ubicacion_anterior", idUbicacionAnterior);
            historyValues.put("id_ubicacion_nueva", idUbicacionNueva);
            historyValues.put("descripcion",
                    "Archivo movido de " + idUbicacionAnterior + " a " + idUbicacionNueva);
            db.insert(TABLE_HISTORIAL, null, historyValues);

            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USUARIO,
                new String[] { "id", "login", "pass", "nombre", "rol", "expiracion", "email" },
                null, null, null, null, "nombre");

        if (cursor.moveToFirst()) {
            do {
                users.add(new User(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getString(5),
                        cursor.getString(6)));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return users;
    }

    public List<HistoryEntry> getAllHistory() {
        return getHistoryWithFilters(null, null, null);
    }

    public List<HistoryEntry> getHistoryByArchiveCode(String codArchivo) {
        return getHistoryWithFilters(codArchivo, null, null);
    }

    public List<HistoryEntry> getHistoryWithFilters(String codRef, String startDateTime, String endDateTime) {
        List<HistoryEntry> history = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("SELECT h.id, h.cod_archivo, h.tipo_evento, h.fecha_evento, h.usuario, ");
        queryBuilder.append("h.id_ubicacion_anterior, h.id_ubicacion_nueva, h.descripcion, ");
        queryBuilder.append("u.nombre, ");
        queryBuilder.append("ua.deposito, ua.estante, ua.seccion, ");
        queryBuilder.append("un.deposito, un.estante, un.seccion ");
        queryBuilder.append("FROM ").append(TABLE_HISTORIAL).append(" h ");
        queryBuilder.append("LEFT JOIN ").append(TABLE_USUARIO).append(" u ON h.usuario = u.login ");
        queryBuilder.append("LEFT JOIN ").append(TABLE_UBICACION).append(" ua ON h.id_ubicacion_anterior = ua.id ");
        queryBuilder.append("LEFT JOIN ").append(TABLE_UBICACION).append(" un ON h.id_ubicacion_nueva = un.id ");
        queryBuilder.append("WHERE 1=1 ");

        List<String> args = new ArrayList<>();

        if (!TextUtils.isEmpty(codRef)) {
            queryBuilder.append("AND UPPER(h.cod_archivo) LIKE UPPER(?) ");
            args.add("%" + codRef + "%");
        }

        if (!TextUtils.isEmpty(startDateTime)) {
            queryBuilder.append("AND h.fecha_evento >= ? ");
            args.add(startDateTime);
        }

        if (!TextUtils.isEmpty(endDateTime)) {
            queryBuilder.append("AND h.fecha_evento <= ? ");
            args.add(endDateTime);
        }

        queryBuilder.append("ORDER BY h.fecha_evento DESC");

        Cursor cursor = db.rawQuery(queryBuilder.toString(), args.toArray(new String[0]));

        if (cursor.moveToFirst()) {
            do {
                HistoryEntry entry = new HistoryEntry(
                        cursor.getString(0), // id
                        cursor.getString(1), // cod_archivo
                        cursor.getString(2), // tipo_evento
                        cursor.getString(3), // fecha_evento
                        cursor.getString(4), // usuario
                        cursor.getString(5), // id_ubicacion_anterior
                        cursor.getString(6), // id_ubicacion_nueva
                        cursor.getString(7) // descripcion
                );

                // Set friendly names
                entry.setNombreUsuario(cursor.getString(8));

                // Build old location string if components exist
                String oldDep = cursor.getString(9);
                if (oldDep != null) {
                    entry.setNombreUbicacionAnterior(
                            oldDep + " - " + cursor.getString(10) + " - " + cursor.getString(11));
                }

                // Build new location string if components exist
                String newDep = cursor.getString(12);
                if (newDep != null) {
                    entry.setNombreUbicacionNueva(newDep + " - " + cursor.getString(13) + " - " + cursor.getString(14));
                }

                history.add(entry);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return history;
    }

    public String addUser(String login, String pass, String nombre, String rol, String expiracion, String email) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        String id = "u" + System.currentTimeMillis();
        values.put("id", id);
        values.put("login", login);
        values.put("pass", pass);
        values.put("nombre", nombre);
        values.put("rol", rol);
        values.put("expiracion", expiracion);
        values.put("email", email);
        long result = db.insert(TABLE_USUARIO, null, values);
        return result != -1 ? id : null;
    }

    public boolean deleteUser(String userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_USUARIO, "id = ?", new String[] { userId }) > 0;
    }

    public boolean updateUserExpiration(String userId, String newExpiration) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("expiracion", newExpiration);
        return db.update(TABLE_USUARIO, values, "id = ?", new String[] { userId }) > 0;
    }

    public boolean addLocation(String deposito, String estante, String seccion) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        String id = "UB-" + System.currentTimeMillis();
        values.put("id", id);
        values.put("deposito", deposito);
        values.put("estante", estante);
        values.put("seccion", seccion);
        return db.insert(TABLE_UBICACION, null, values) != -1;
    }

    public boolean updateLocation(String id, String deposito, String estante, String seccion) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("deposito", deposito);
        values.put("estante", estante);
        values.put("seccion", seccion);
        return db.update(TABLE_UBICACION, values, "id = ?", new String[] { id }) > 0;
    }

    public boolean isLocationUsed(String locationId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_ARCHIVOS_REGISTRADOS,
                new String[] { "id" },
                "id_ubicacion_fk = ?",
                new String[] { locationId },
                null, null, null);
        boolean used = cursor.getCount() > 0;
        cursor.close();
        return used;
    }

    public boolean deleteLocation(String id) {
        if (isLocationUsed(id)) {
            return false;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_UBICACION, "id = ?", new String[] { id }) > 0;
    }

    public void upsertUser(User user) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", user.getId());
        values.put("login", user.getLogin());
        values.put("pass", user.getPass());
        values.put("nombre", user.getNombre());
        values.put("rol", user.getRol());
        values.put("expiracion", user.getExpiracion());
        values.put("email", user.getEmail());

        int rows = db.update(TABLE_USUARIO, values, "id = ?", new String[] { user.getId() });
        if (rows == 0) {
            db.insert(TABLE_USUARIO, null, values);
        }
    }

    // SIN CAMPO SERIE
    public void upsertArchive(Archive archive) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", archive.getId());
        values.put("cod_referencia", archive.getCodReferencia());
        values.put("nombre_completo", archive.getNombreCompleto());
        values.put("id_ubicacion_fk", archive.getIdUbicacionFk());
        values.put("fecha_registro", archive.getFechaRegistro());
        values.put("usuario_registro", archive.getUsuarioRegistro());

        int rows = db.update(TABLE_ARCHIVOS_REGISTRADOS, values, "id = ?", new String[] { archive.getId() });
        if (rows == 0) {
            db.insert(TABLE_ARCHIVOS_REGISTRADOS, null, values);
        }
    }

    public void upsertLocation(Location location) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", location.getId());
        values.put("deposito", location.getDeposito());
        values.put("estante", location.getEstante());
        values.put("seccion", location.getSeccion());

        int rows = db.update(TABLE_UBICACION, values, "id = ?", new String[] { location.getId() });
        if (rows == 0) {
            db.insert(TABLE_UBICACION, null, values);
        }
    }

    public void upsertHistory(HistoryEntry entry) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", entry.getId());
        values.put("cod_archivo", entry.getCodArchivo());
        values.put("tipo_evento", entry.getTipoEvento());
        values.put("fecha_evento", entry.getFechaEvento());
        values.put("usuario", entry.getUsuario());
        values.put("id_ubicacion_anterior", entry.getIdUbicacionAnterior());
        values.put("id_ubicacion_nueva", entry.getIdUbicacionNueva());
        values.put("descripcion", entry.getDescripcion());

        int rows = db.update(TABLE_HISTORIAL, values, "id = ?", new String[] { entry.getId() });
        if (rows == 0) {
            db.insert(TABLE_HISTORIAL, null, values);
        }
    }

    public boolean deleteArchive(String archiveId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_ARCHIVOS_REGISTRADOS, "id = ?", new String[] { archiveId }) > 0;
    }

    public boolean updateLastHistoryEventType(String codArchivo, String newEventType) {
        SQLiteDatabase db = this.getWritableDatabase();

        // Find the last history entry for this archive
        Cursor cursor = db.query(TABLE_HISTORIAL,
                new String[] { "id" },
                "cod_archivo = ?",
                new String[] { codArchivo },
                null, null, "fecha_evento DESC", "1");

        if (cursor.moveToFirst()) {
            String historyId = cursor.getString(0);
            cursor.close();

            ContentValues values = new ContentValues();
            values.put("tipo_evento", newEventType);

            // Also update description if it starts with "Archivo movido"
            // This is optional but good for consistency
            // We won't update description here to avoid complexity, just the event type

            return db.update(TABLE_HISTORIAL, values, "id = ?", new String[] { historyId }) > 0;
        }

        cursor.close();
        return false;
    }
}
