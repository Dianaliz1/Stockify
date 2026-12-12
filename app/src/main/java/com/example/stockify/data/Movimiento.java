package com.example.stockify.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "movimientos",
        foreignKeys = @ForeignKey(
                entity = Producto.class,
                parentColumns = "id",
                childColumns = "producto_id",
                onDelete = ForeignKey.CASCADE),
        indices = @Index("producto_id"))
public class Movimiento {

    public static final String TIPO_ENTRADA = "ENTRADA";
    public static final String TIPO_SALIDA = "SALIDA";

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "producto_id")
    public long productoId;

    @NonNull
    public String tipo;

    public int cantidad;

    /** Milisegundos desde 1970 (System.currentTimeMillis()). */
    public long fecha;

    public Movimiento(long productoId, @NonNull String tipo, int cantidad, long fecha) {
        this.productoId = productoId;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.fecha = fecha;
    }
}
