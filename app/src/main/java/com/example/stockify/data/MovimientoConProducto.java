package com.example.stockify.data;

import androidx.room.ColumnInfo;

/** Resultado del JOIN movimientos + productos, listo para mostrar en la lista. */
public class MovimientoConProducto {
    public long id;
    public String tipo;
    public int cantidad;
    public long fecha;

    @ColumnInfo(name = "nombre_producto")
    public String nombreProducto;
}
