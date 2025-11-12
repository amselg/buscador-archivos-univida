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
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Singleton DatabaseHelper for SQLite operations
 * Manages all database tables and provides CRUD methods
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "localizador_univida.db";
    private static final int DATABASE_VERSION = 1;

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
        // Create tables
        createTables(db);
        // Populate initial data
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

    /**
     * Creates all database tables
     */
    private void createTables(SQLiteDatabase db) {
        // Table: usuario
        db.execSQL("CREATE TABLE " + TABLE_USUARIO + " (" +
                "id TEXT PRIMARY KEY, " +
                "login TEXT UNIQUE NOT NULL, " +
                "pass TEXT NOT NULL, " +
                "nombre TEXT NOT NULL, " +
                "rol TEXT NOT NULL, " +
                "expiracion TEXT" +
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
                "cod_referencia TEXT NOT NULL, " +
                "serie TEXT NOT NULL" +
                ")");

        // Table: archivos_registrados (inventory)
        db.execSQL("CREATE TABLE " + TABLE_ARCHIVOS_REGISTRADOS + " (" +
                "id TEXT PRIMARY KEY, " +
                "cod_referencia TEXT NOT NULL, " +
                "serie TEXT NOT NULL, " +
                "id_ubicacion_fk TEXT NOT NULL, " +
                "fecha_registro TEXT NOT NULL, " +
                "usuario_registro TEXT NOT NULL, " +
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

    /**
     * Populates database with initial data
     */
    private void populateInitialData(SQLiteDatabase db) {
        // Insert users
        insertUser(db, "u1", "jcamacho", "123", "Lic. Juan Carlos Camacho", "super", null);
        insertUser(db, "u2", "mrojas", "123", "Marisol Rojas (Jefe)", "admin", null);
        insertUser(db, " u3", "eaguilar", "123", "Erick Aguilar (Siniestros)", "admin", null);
        insertUser(db, "u4", "lsilva", "123", "Luis Gustavo Silva Huanca", "pasante", "2025-12-31");
        insertUser(db, "u5", "airusta", "123", "Andrea Irusta Garcia", "pasante", "2025-11-10");

        // Insert locations (6 locations)
        insertLocation(db, "UBI-001", "Siniestros", "Estante 04", "Nivel A");
        insertLocation(db, "UBI-002", "Legal", "Estante 01", "Nivel B");
        insertLocation(db, "UBI-003", "Siniestros", "Estante 05", "Nivel B");
        insertLocation(db, "UBI-004", "Legal", "Estante 02", "Nivel A");
        insertLocation(db, "UBI-005", "Siniestros", "Estante 03", "Nivel C");
        insertLocation(db, "UBI-006", "Legal", "Estante 06", "Nivel C");

        // Insert master archives (5 QR codes)
        insertArchiveMaster(db, "AM-001", "QR-SIN-9001", "SIN-9001", "Serie A");
        insertArchiveMaster(db, "AM-002", "QR-SIN-9002", "SIN-9002", "Serie A");
        insertArchiveMaster(db, "AM-003", "QR-LEG-8001", "LEG-8001", "Serie B");
        insertArchiveMaster(db, "AM-004", "QR-SIN-9003", "SIN-9003", "Serie A");
        insertArchiveMaster(db, "AM-005", "QR-LEG-8002", "LEG-8002", "Serie B");

        // Insert registered archives (15 inventory files)
        // Calculate dates for historical movements (going back in time)
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        
        // Archive 1: SIN-4567 - 4 movements
        cal.set(2024, 0, 15, 10, 30, 0); // Jan 15, 2024
        String date1_1 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-001", "SIN-4567", "Serie A", "UBI-001", date1_1, "jcamacho");
        insertHistoryEntry(db, "H-001", "SIN-4567", "Creación", date1_1, "jcamacho", null, "UBI-001", "Archivo registrado inicialmente");
        
        cal.add(Calendar.DAY_OF_MONTH, 5); // Jan 20
        String date1_2 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-002", "SIN-4567", "Movimiento", date1_2, "mrojas", "UBI-001", "UBI-003", "Movido para revisión");
        
        cal.add(Calendar.DAY_OF_MONTH, 3); // Jan 23
        String date1_3 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-003", "SIN-4567", "Movimiento", date1_3, "eaguilar", "UBI-003", "UBI-005", "Reubicado por reorganización");
        
        cal.add(Calendar.DAY_OF_MONTH, 7); // Jan 30
        String date1_4 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-004", "SIN-4567", "Movimiento", date1_4, "jcamacho", "UBI-005", "UBI-001", "Retornado a ubicación original");
        // Update final location
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-001' WHERE id = 'AR-001'");
        
        // Archive 2: SIN-4568 - 3 movements
        cal.set(2024, 1, 10, 14, 20, 0); // Feb 10, 2024
        String date2_1 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-002", "SIN-4568", "Serie A", "UBI-001", date2_1, "mrojas");
        insertHistoryEntry(db, "H-005", "SIN-4568", "Creación", date2_1, "mrojas", null, "UBI-001", "Archivo registrado");
        
        cal.add(Calendar.DAY_OF_MONTH, 10); // Feb 20
        String date2_2 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-006", "SIN-4568", "Movimiento", date2_2, "jcamacho", "UBI-001", "UBI-002", "Transferido a depósito Legal");
        
        cal.add(Calendar.DAY_OF_MONTH, 15); // Mar 7
        String date2_3 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-007", "SIN-4568", "Movimiento", date2_3, "eaguilar", "UBI-002", "UBI-001", "Retornado a Siniestros");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-001' WHERE id = 'AR-002'");
        
        // Archive 3: SIN-4569 - 4 movements
        cal.set(2024, 2, 5, 9, 15, 0); // Mar 5, 2024
        String date3_1 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-003", "SIN-4569", "Serie A", "UBI-003", date3_1, "mrojas");
        insertHistoryEntry(db, "H-008", "SIN-4569", "Creación", date3_1, "mrojas", null, "UBI-003", "Registro inicial");
        
        cal.add(Calendar.DAY_OF_MONTH, 8); // Mar 13
        String date3_2 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-009", "SIN-4569", "Movimiento", date3_2, "jcamacho", "UBI-003", "UBI-001", "Movido para consulta");
        
        cal.add(Calendar.DAY_OF_MONTH, 5); // Mar 18
        String date3_3 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-010", "SIN-4569", "Movimiento", date3_3, "mrojas", "UBI-001", "UBI-005", "Reubicado en almacén");
        
        cal.add(Calendar.DAY_OF_MONTH, 12); // Mar 30
        String date3_4 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-011", "SIN-4569", "Movimiento", date3_4, "eaguilar", "UBI-005", "UBI-001", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-001' WHERE id = 'AR-003'");
        
        // Archive 4: LEG-1234 - 3 movements
        cal.set(2024, 0, 20, 11, 0, 0); // Jan 20, 2024
        String date4_1 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-004", "LEG-1234", "Serie B", "UBI-002", date4_1, "eaguilar");
        insertHistoryEntry(db, "H-012", "LEG-1234", "Creación", date4_1, "eaguilar", null, "UBI-002", "Archivo legal registrado");
        
        cal.add(Calendar.DAY_OF_MONTH, 20); // Feb 9
        String date4_2 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-013", "LEG-1234", "Movimiento", date4_2, "jcamacho", "UBI-002", "UBI-004", "Movido para archivo");
        
        cal.add(Calendar.DAY_OF_MONTH, 25); // Mar 6
        String date4_3 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-014", "LEG-1234", "Movimiento", date4_3, "eaguilar", "UBI-004", "UBI-002", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-002' WHERE id = 'AR-004'");
        
        // Archive 5: LEG-1235 - 4 movements
        cal.set(2024, 1, 15, 15, 45, 0); // Feb 15, 2024
        String date5_1 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-005", "LEG-1235", "Serie B", "UBI-002", date5_1, "eaguilar");
        insertHistoryEntry(db, "H-015", "LEG-1235", "Creación", date5_1, "eaguilar", null, "UBI-002", "Registro inicial");
        
        cal.add(Calendar.DAY_OF_MONTH, 12); // Feb 27
        String date5_2 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-016", "LEG-1235", "Movimiento", date5_2, "jcamacho", "UBI-002", "UBI-006", "Transferido");
        
        cal.add(Calendar.DAY_OF_MONTH, 18); // Mar 17
        String date5_3 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-017", "LEG-1235", "Movimiento", date5_3, "mrojas", "UBI-006", "UBI-004", "Reubicado");
        
        cal.add(Calendar.DAY_OF_MONTH, 10); // Mar 27
        String date5_4 = dateFormat.format(cal.getTime());
        insertHistoryEntry(db, "H-018", "LEG-1235", "Movimiento", date5_4, "eaguilar", "UBI-004", "UBI-002", "Retornado a Legal");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-002' WHERE id = 'AR-005'");
        
        // Continue with remaining archives (simplified for space)
        cal.set(2024, 2, 1, 10, 0, 0);
        String date6 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-006", "SIN-4570", "Serie A", "UBI-003", date6, "mrojas");
        insertHistoryEntry(db, "H-019", "SIN-4570", "Creación", date6, "mrojas", null, "UBI-003", "Registro inicial");
        cal.add(Calendar.DAY_OF_MONTH, 7);
        insertHistoryEntry(db, "H-020", "SIN-4570", "Movimiento", dateFormat.format(cal.getTime()), "jcamacho", "UBI-003", "UBI-001", "Movido");
        cal.add(Calendar.DAY_OF_MONTH, 10);
        insertHistoryEntry(db, "H-021", "SIN-4570", "Movimiento", dateFormat.format(cal.getTime()), "mrojas", "UBI-001", "UBI-003", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-003' WHERE id = 'AR-006'");
        
        cal.set(2024, 2, 8, 13, 30, 0);
        String date7 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-007", "SIN-4571", "Serie A", "UBI-003", date7, "mrojas");
        insertHistoryEntry(db, "H-022", "SIN-4571", "Creación", date7, "mrojas", null, "UBI-003", "Registro");
        cal.add(Calendar.DAY_OF_MONTH, 5);
        insertHistoryEntry(db, "H-023", "SIN-4571", "Movimiento", dateFormat.format(cal.getTime()), "eaguilar", "UBI-003", "UBI-005", "Movido");
        cal.add(Calendar.DAY_OF_MONTH, 8);
        insertHistoryEntry(db, "H-024", "SIN-4571", "Movimiento", dateFormat.format(cal.getTime()), "jcamacho", "UBI-005", "UBI-001", "Reubicado");
        cal.add(Calendar.DAY_OF_MONTH, 6);
        insertHistoryEntry(db, "H-025", "SIN-4571", "Movimiento", dateFormat.format(cal.getTime()), "mrojas", "UBI-001", "UBI-003", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-003' WHERE id = 'AR-007'");
        
        cal.set(2024, 1, 25, 16, 0, 0);
        String date8 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-008", "LEG-1236", "Serie B", "UBI-004", date8, "eaguilar");
        insertHistoryEntry(db, "H-026", "LEG-1236", "Creación", date8, "eaguilar", null, "UBI-004", "Registro");
        cal.add(Calendar.DAY_OF_MONTH, 15);
        insertHistoryEntry(db, "H-027", "LEG-1236", "Movimiento", dateFormat.format(cal.getTime()), "jcamacho", "UBI-004", "UBI-002", "Movido");
        cal.add(Calendar.DAY_OF_MONTH, 20);
        insertHistoryEntry(db, "H-028", "LEG-1236", "Movimiento", dateFormat.format(cal.getTime()), "eaguilar", "UBI-002", "UBI-004", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-004' WHERE id = 'AR-008'");
        
        cal.set(2024, 2, 12, 9, 30, 0);
        String date9 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-009", "SIN-4572", "Serie A", "UBI-005", date9, "mrojas");
        insertHistoryEntry(db, "H-029", "SIN-4572", "Creación", date9, "mrojas", null, "UBI-005", "Registro");
        cal.add(Calendar.DAY_OF_MONTH, 6);
        insertHistoryEntry(db, "H-030", "SIN-4572", "Movimiento", dateFormat.format(cal.getTime()), "jcamacho", "UBI-005", "UBI-001", "Movido");
        cal.add(Calendar.DAY_OF_MONTH, 9);
        insertHistoryEntry(db, "H-031", "SIN-4572", "Movimiento", dateFormat.format(cal.getTime()), "mrojas", "UBI-001", "UBI-003", "Reubicado");
        cal.add(Calendar.DAY_OF_MONTH, 7);
        insertHistoryEntry(db, "H-032", "SIN-4572", "Movimiento", dateFormat.format(cal.getTime()), "eaguilar", "UBI-003", "UBI-005", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-005' WHERE id = 'AR-009'");
        
        cal.set(2024, 1, 28, 14, 15, 0);
        String date10 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-010", "LEG-1237", "Serie B", "UBI-004", date10, "eaguilar");
        insertHistoryEntry(db, "H-033", "LEG-1237", "Creación", date10, "eaguilar", null, "UBI-004", "Registro");
        cal.add(Calendar.DAY_OF_MONTH, 12);
        insertHistoryEntry(db, "H-034", "LEG-1237", "Movimiento", dateFormat.format(cal.getTime()), "jcamacho", "UBI-004", "UBI-006", "Movido");
        cal.add(Calendar.DAY_OF_MONTH, 18);
        insertHistoryEntry(db, "H-035", "LEG-1237", "Movimiento", dateFormat.format(cal.getTime()), "eaguilar", "UBI-006", "UBI-004", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-004' WHERE id = 'AR-010'");
        
        cal.set(2024, 2, 15, 11, 0, 0);
        String date11 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-011", "SIN-4573", "Serie A", "UBI-005", date11, "mrojas");
        insertHistoryEntry(db, "H-036", "SIN-4573", "Creación", date11, "mrojas", null, "UBI-005", "Registro");
        cal.add(Calendar.DAY_OF_MONTH, 8);
        insertHistoryEntry(db, "H-037", "SIN-4573", "Movimiento", dateFormat.format(cal.getTime()), "jcamacho", "UBI-005", "UBI-001", "Movido");
        cal.add(Calendar.DAY_OF_MONTH, 5);
        insertHistoryEntry(db, "H-038", "SIN-4573", "Movimiento", dateFormat.format(cal.getTime()), "mrojas", "UBI-001", "UBI-003", "Reubicado");
        cal.add(Calendar.DAY_OF_MONTH, 10);
        insertHistoryEntry(db, "H-039", "SIN-4573", "Movimiento", dateFormat.format(cal.getTime()), "eaguilar", "UBI-003", "UBI-005", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-005' WHERE id = 'AR-011'");
        
        cal.set(2024, 2, 20, 15, 30, 0);
        String date12 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-012", "LEG-1238", "Serie B", "UBI-006", date12, "eaguilar");
        insertHistoryEntry(db, "H-040", "LEG-1238", "Creación", date12, "eaguilar", null, "UBI-006", "Registro");
        cal.add(Calendar.DAY_OF_MONTH, 10);
        insertHistoryEntry(db, "H-041", "LEG-1238", "Movimiento", dateFormat.format(cal.getTime()), "jcamacho", "UBI-006", "UBI-002", "Movido");
        cal.add(Calendar.DAY_OF_MONTH, 15);
        insertHistoryEntry(db, "H-042", "LEG-1238", "Movimiento", dateFormat.format(cal.getTime()), "eaguilar", "UBI-002", "UBI-006", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-006' WHERE id = 'AR-012'");
        
        cal.set(2024, 2, 25, 10, 45, 0);
        String date13 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-013", "SIN-4574", "Serie A", "UBI-005", date13, "mrojas");
        insertHistoryEntry(db, "H-043", "SIN-4574", "Creación", date13, "mrojas", null, "UBI-005", "Registro");
        cal.add(Calendar.DAY_OF_MONTH, 7);
        insertHistoryEntry(db, "H-044", "SIN-4574", "Movimiento", dateFormat.format(cal.getTime()), "jcamacho", "UBI-005", "UBI-001", "Movido");
        cal.add(Calendar.DAY_OF_MONTH, 8);
        insertHistoryEntry(db, "H-045", "SIN-4574", "Movimiento", dateFormat.format(cal.getTime()), "mrojas", "UBI-001", "UBI-003", "Reubicado");
        cal.add(Calendar.DAY_OF_MONTH, 6);
        insertHistoryEntry(db, "H-046", "SIN-4574", "Movimiento", dateFormat.format(cal.getTime()), "eaguilar", "UBI-003", "UBI-005", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-005' WHERE id = 'AR-013'");
        
        cal.set(2024, 3, 1, 13, 20, 0);
        String date14 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-014", "LEG-1239", "Serie B", "UBI-006", date14, "eaguilar");
        insertHistoryEntry(db, "H-047", "LEG-1239", "Creación", date14, "eaguilar", null, "UBI-006", "Registro");
        cal.add(Calendar.DAY_OF_MONTH, 12);
        insertHistoryEntry(db, "H-048", "LEG-1239", "Movimiento", dateFormat.format(cal.getTime()), "jcamacho", "UBI-006", "UBI-004", "Movido");
        cal.add(Calendar.DAY_OF_MONTH, 20);
        insertHistoryEntry(db, "H-049", "LEG-1239", "Movimiento", dateFormat.format(cal.getTime()), "eaguilar", "UBI-004", "UBI-006", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-006' WHERE id = 'AR-014'");
        
        cal.set(2024, 3, 5, 9, 0, 0);
        String date15 = dateFormat.format(cal.getTime());
        insertRegisteredArchive(db, "AR-015", "SIN-4575", "Serie A", "UBI-003", date15, "mrojas");
        insertHistoryEntry(db, "H-050", "SIN-4575", "Creación", date15, "mrojas", null, "UBI-003", "Registro");
        cal.add(Calendar.DAY_OF_MONTH, 5);
        insertHistoryEntry(db, "H-051", "SIN-4575", "Movimiento", dateFormat.format(cal.getTime()), "jcamacho", "UBI-003", "UBI-001", "Movido");
        cal.add(Calendar.DAY_OF_MONTH, 9);
        insertHistoryEntry(db, "H-052", "SIN-4575", "Movimiento", dateFormat.format(cal.getTime()), "mrojas", "UBI-001", "UBI-005", "Reubicado");
        cal.add(Calendar.DAY_OF_MONTH, 7);
        insertHistoryEntry(db, "H-053", "SIN-4575", "Movimiento", dateFormat.format(cal.getTime()), "eaguilar", "UBI-005", "UBI-003", "Retornado");
        db.execSQL("UPDATE " + TABLE_ARCHIVOS_REGISTRADOS + " SET id_ubicacion_fk = 'UBI-003' WHERE id = 'AR-015'");
    }
    
    private void insertHistoryEntry(SQLiteDatabase db, String id, String codArchivo, String tipoEvento,
                                   String fechaEvento, String usuario, String idUbicacionAnterior,
                                   String idUbicacionNueva, String descripcion) {
        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("cod_archivo", codArchivo);
        values.put("tipo_evento", tipoEvento);
        values.put("fecha_evento", fechaEvento);
        values.put("usuario", usuario);
        values.put("id_ubicacion_anterior", idUbicacionAnterior);
        values.put("id_ubicacion_nueva", idUbicacionNueva);
        values.put("descripcion", descripcion);
        db.insert(TABLE_HISTORIAL, null, values);
    }

    private void insertUser(SQLiteDatabase db, String id, String login, String pass, 
                           String nombre, String rol, String expiracion) {
        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("login", login);
        values.put("pass", pass);
        values.put("nombre", nombre);
        values.put("rol", rol);
        values.put("expiracion", expiracion);
        db.insert(TABLE_USUARIO, null, values);
    }

    private void insertLocation(SQLiteDatabase db, String id, String deposito, 
                               String estante, String seccion) {
        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("deposito", deposito);
        values.put("estante", estante);
        values.put("seccion", seccion);
        db.insert(TABLE_UBICACION, null, values);
    }

    private void insertArchiveMaster(SQLiteDatabase db, String id, String qrData, 
                                    String codReferencia, String serie) {
        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("qr_data", qrData);
        values.put("cod_referencia", codReferencia);
        values.put("serie", serie);
        db.insert(TABLE_ARCHIVOS_MAESTRA, null, values);
    }

    private void insertRegisteredArchive(SQLiteDatabase db, String id, String codReferencia, 
                                         String serie, String idUbicacion, String fechaRegistro, 
                                         String usuarioRegistro) {
        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("cod_referencia", codReferencia);
        values.put("serie", serie);
        values.put("id_ubicacion_fk", idUbicacion);
        values.put("fecha_registro", fechaRegistro);
        values.put("usuario_registro", usuarioRegistro);
        db.insert(TABLE_ARCHIVOS_REGISTRADOS, null, values);
    }

    // CRUD Methods

    /**
     * Checks if user credentials are valid
     */
    public User checkUser(String login, String pass) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USUARIO,
                new String[]{"id", "login", "pass", "nombre", "rol", "expiracion"},
                "login = ? AND pass = ?",
                new String[]{login, pass},
                null, null, null);

        User user = null;
        if (cursor.moveToFirst()) {
            user = new User(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3),
                    cursor.getString(4),
                    cursor.getString(5)
            );
        }
        cursor.close();
        return user;
    }

    /**
     * Searches for an archive by code reference
     */
    public Archive searchArchiveByCode(String codRef) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_ARCHIVOS_REGISTRADOS,
                new String[]{"id", "cod_referencia", "serie", "id_ubicacion_fk", "fecha_registro", "usuario_registro"},
                "cod_referencia = ?",
                new String[]{codRef},
                null, null, null);

        Archive archive = null;
        if (cursor.moveToFirst()) {
            archive = new Archive(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3),
                    cursor.getString(4),
                    cursor.getString(5)
            );
        }
        cursor.close();
        return archive;
    }

    /**
     * Gets location by ID
     */
    public Location getLocationById(String id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_UBICACION,
                new String[]{"id", "deposito", "estante", "seccion"},
                "id = ?",
                new String[]{id},
                null, null, null);

        Location location = null;
        if (cursor.moveToFirst()) {
            location = new Location(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3)
            );
        }
        cursor.close();
        return location;
    }

    /**
     * Gets all locations
     */
    public List<Location> getAllLocations() {
        List<Location> locations = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_UBICACION,
                new String[]{"id", "deposito", "estante", "seccion"},
                null, null, null, null, "deposito, estante, seccion");

        if (cursor.moveToFirst()) {
            do {
                locations.add(new Location(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3)
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return locations;
    }

    /**
     * Gets archive master by QR data
     */
    public ArchiveMaster getArchiveMasterByQr(String qrData) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_ARCHIVOS_MAESTRA,
                new String[]{"id", "qr_data", "cod_referencia", "serie"},
                "qr_data = ?",
                new String[]{qrData},
                null, null, null);

        ArchiveMaster archiveMaster = null;
        if (cursor.moveToFirst()) {
            archiveMaster = new ArchiveMaster(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3)
            );
        }
        cursor.close();
        return archiveMaster;
    }

    /**
     * Registers a new archive
     */
    public boolean registerNewArchive(String codReferencia, String serie, String idUbicacion, 
                                     String usuarioRegistro) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        try {
            db.beginTransaction();
            
            // Generate ID for new archive
            String archiveId = "AR-" + System.currentTimeMillis();
            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
            
            // Insert into archivos_registrados
            ContentValues archiveValues = new ContentValues();
            archiveValues.put("id", archiveId);
            archiveValues.put("cod_referencia", codReferencia);
            archiveValues.put("serie", serie);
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
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Moves an archive to a new location
     */
    public boolean moveArchive(String codArchivo, String idUbicacionNueva, String usuario) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        try {
            db.beginTransaction();
            
            // Get current location
            Archive archive = searchArchiveByCode(codArchivo);
            if (archive == null) {
                return false;
            }
            String idUbicacionAnterior = archive.getIdUbicacionFk();
            
            // Update archive location
            ContentValues values = new ContentValues();
            values.put("id_ubicacion_fk", idUbicacionNueva);
            db.update(TABLE_ARCHIVOS_REGISTRADOS, values, "cod_referencia = ?", 
                     new String[]{codArchivo});
            
            // Insert history entry
            String historyId = "H-" + System.currentTimeMillis();
            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
            ContentValues historyValues = new ContentValues();
            historyValues.put("id", historyId);
            historyValues.put("cod_archivo", codArchivo);
            historyValues.put("tipo_evento", "Movimiento");
            historyValues.put("fecha_evento", currentDate);
            historyValues.put("usuario", usuario);
            historyValues.put("id_ubicacion_anterior", idUbicacionAnterior);
            historyValues.put("id_ubicacion_nueva", idUbicacionNueva);
            historyValues.put("descripcion", "Archivo movido de " + idUbicacionAnterior + " a " + idUbicacionNueva);
            db.insert(TABLE_HISTORIAL, null, historyValues);
            
            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Gets all users
     */
    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USUARIO,
                new String[]{"id", "login", "pass", "nombre", "rol", "expiracion"},
                null, null, null, null, "nombre");

        if (cursor.moveToFirst()) {
            do {
                users.add(new User(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getString(5)
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return users;
    }

    /**
     * Gets all history entries
     */
    public List<HistoryEntry> getAllHistory() {
        return getHistoryWithFilters(null, null, null);
    }

    /**
     * Gets filtered history by archive code and optional date range
     */
    public List<HistoryEntry> getHistoryWithFilters(String codRef, String startDateTime, String endDateTime) {
        List<HistoryEntry> history = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        StringBuilder selection = new StringBuilder();
        List<String> selectionArgs = new ArrayList<>();

        if (!TextUtils.isEmpty(codRef)) {
            selection.append("cod_archivo LIKE ?");
            selectionArgs.add("%" + codRef + "%");
        }

        if (!TextUtils.isEmpty(startDateTime)) {
            if (selection.length() > 0) {
                selection.append(" AND ");
            }
            selection.append("fecha_evento >= ?");
            selectionArgs.add(startDateTime);
        }

        if (!TextUtils.isEmpty(endDateTime)) {
            if (selection.length() > 0) {
                selection.append(" AND ");
            }
            selection.append("fecha_evento <= ?");
            selectionArgs.add(endDateTime);
        }

        Cursor cursor = db.query(TABLE_HISTORIAL,
                new String[]{"id", "cod_archivo", "tipo_evento", "fecha_evento", "usuario",
                        "id_ubicacion_anterior", "id_ubicacion_nueva", "descripcion"},
                selection.length() > 0 ? selection.toString() : null,
                selectionArgs.isEmpty() ? null : selectionArgs.toArray(new String[0]),
                null, null, "fecha_evento DESC");

        if (cursor.moveToFirst()) {
            do {
                history.add(new HistoryEntry(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getString(5),
                        cursor.getString(6),
                        cursor.getString(7)
                ));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return history;
    }

    /**
     * Adds a new user
     */
    public boolean addUser(String login, String pass, String nombre, String rol, String expiracion) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        String id = "u" + System.currentTimeMillis();
        values.put("id", id);
        values.put("login", login);
        values.put("pass", pass);
        values.put("nombre", nombre);
        values.put("rol", rol);
        values.put("expiracion", expiracion);
        return db.insert(TABLE_USUARIO, null, values) != -1;
    }

    /**
     * Deletes a user
     */
    public boolean deleteUser(String userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_USUARIO, "id = ?", new String[]{userId}) > 0;
    }

    /**
     * Updates user expiration date
     */
    public boolean updateUserExpiration(String userId, String newExpiration) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("expiracion", newExpiration);
        return db.update(TABLE_USUARIO, values, "id = ?", new String[]{userId}) > 0;
    }
}

