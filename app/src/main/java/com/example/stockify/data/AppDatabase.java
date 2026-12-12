package com.example.stockify.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {Producto.class, Movimiento.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract ProductoDao productoDao();

    public abstract MovimientoDao movimientoDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "stockify.db")
                            .addCallback(DATOS_DE_EJEMPLO)
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    /**
     * Solo se ejecuta la primera vez que se crea la base de datos.
     * Sirve para ver la pantalla con datos; bórralo cuando ya tengas el formulario de productos.
     */
    private static final RoomDatabase.Callback DATOS_DE_EJEMPLO = new RoomDatabase.Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);
            long ahora = System.currentTimeMillis();
            db.execSQL("INSERT INTO productos (nombre, categoria, cantidad, stock_minimo, precio) "
                    + "VALUES ('Teclados mecánicos', 'Periféricos', 40, 10, 45.0)");
            db.execSQL("INSERT INTO productos (nombre, categoria, cantidad, stock_minimo, precio) "
                    + "VALUES ('Mouse inalámbricos', 'Periféricos', 6, 10, 15.0)");
            db.execSQL("INSERT INTO productos (nombre, categoria, cantidad, stock_minimo, precio) "
                    + "VALUES ('Monitores de 24 pulgadas', 'Pantallas', 15, 5, 120.0)");
            db.execSQL("INSERT INTO movimientos (producto_id, tipo, cantidad, fecha) "
                    + "VALUES (1, 'ENTRADA', 25, " + (ahora - 3_000) + ")");
            db.execSQL("INSERT INTO movimientos (producto_id, tipo, cantidad, fecha) "
                    + "VALUES (2, 'SALIDA', 8, " + (ahora - 2_000) + ")");
            db.execSQL("INSERT INTO movimientos (producto_id, tipo, cantidad, fecha) "
                    + "VALUES (3, 'ENTRADA', 15, " + (ahora - 1_000) + ")");
        }
    };
}
