package com.example.stockify.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {Producto.class, Movimiento.class, Venta.class, VentaItem.class},
        version = 2, exportSchema = true)
public abstract class AppDatabase extends RoomDatabase {

    public abstract ProductoDao productoDao();

    public abstract MovimientoDao movimientoDao();

    public abstract VentaDao ventaDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "stockify.db")
                            .addMigrations(MIGRACION_1_2)
                            .build();
                }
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
}
