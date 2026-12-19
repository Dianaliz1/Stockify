package com.example.stockify.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {Producto.class, Movimiento.class, Venta.class, VentaItem.class, Proveedor.class},
        version = 5, exportSchema = true)
public abstract class AppDatabase extends RoomDatabase {

    public abstract ProductoDao productoDao();

    public abstract MovimientoDao movimientoDao();

    public abstract VentaDao ventaDao();

    public abstract ProveedorDao proveedorDao();

    private static AppDatabase INSTANCE;
    private static String nombreActual;

    /**
     * Cada cuenta tiene su propia base (stockify_<uid>.db); sin cuenta se usa stockify.db.
     * Si cambia la cuenta con sesión iniciada, se cierra la base anterior y se abre la nueva.
     */
    public static synchronized AppDatabase getInstance(Context context) {
        String uid = com.example.stockify.SesionHelper.uid(context);
        String nombre = uid == null ? "stockify.db" : "stockify_" + uid + ".db";
        if (INSTANCE == null || !nombre.equals(nombreActual)) {
            if (INSTANCE != null) INSTANCE.close();
            INSTANCE = Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, nombre)
                    .addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5)
                    .build();
            nombreActual = nombre;
            if (uid != null) {
                // Cada cambio en las tablas programa la subida a la nube (con espera, para juntar cambios).
                final Context app = context.getApplicationContext();
                INSTANCE.getInvalidationTracker().addObserver(new androidx.room.InvalidationTracker.Observer(
                        "productos", "proveedores", "movimientos", "ventas", "venta_items") {
                    @Override
                    public void onInvalidated(@NonNull java.util.Set<String> tables) {
                        com.example.stockify.NubeSync.programar(app);
                    }
                });
            }
        }
        return INSTANCE;
    }

    /**
     * Versión 2: costo de cada producto y tablas de ventas (punto de venta).
     * Los datos existentes se conservan; el costo de los productos actuales queda en 0.
     * Cada cambio de estructura futuro lleva su migración (y se sube la versión).
     */
    static final Migration MIGRACION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE productos ADD COLUMN costo REAL NOT NULL DEFAULT 0");
            db.execSQL("CREATE TABLE IF NOT EXISTS ventas ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "fecha INTEGER NOT NULL, total REAL NOT NULL, ganancia REAL NOT NULL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS venta_items ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "venta_id INTEGER NOT NULL, producto_id INTEGER NOT NULL, "
                    + "nombre TEXT NOT NULL, cantidad INTEGER NOT NULL, "
                    + "precio_unitario REAL NOT NULL, costo_unitario REAL NOT NULL, "
                    + "FOREIGN KEY(venta_id) REFERENCES ventas(id) ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_venta_items_venta_id ON venta_items (venta_id)");
        }
    };

    /** Versión 3: proveedores, y proveedor y costo en cada entrada de stock (egresos). */
    static final Migration MIGRACION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS proveedores ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "nombre TEXT NOT NULL, telefono TEXT, notas TEXT)");
            db.execSQL("ALTER TABLE movimientos ADD COLUMN proveedor_id INTEGER");
            db.execSQL("ALTER TABLE movimientos ADD COLUMN costo_unitario REAL NOT NULL DEFAULT 0");
        }
    };

    /** Versión 5: código de barras en los productos. */
    static final Migration MIGRACION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE productos ADD COLUMN codigo TEXT");
        }
    };

    /** Versión 4: descuento en las ventas. */
    static final Migration MIGRACION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE ventas ADD COLUMN descuento REAL NOT NULL DEFAULT 0");
        }
    };
}
