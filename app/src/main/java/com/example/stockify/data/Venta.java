package com.example.stockify.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Una venta cobrada en el punto de venta. Sus renglones están en VentaItem. */
@Entity(tableName = "ventas")
public class Venta {

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** Milisegundos desde 1970. */
    public long fecha;

    /** Total cobrado (suma de precio de venta por cantidad). */
    public double total;

    /** Total menos el costo de lo vendido. */
    public double ganancia;

    public Venta(long fecha, double total, double ganancia) {
        this.fecha = fecha;
        this.total = total;
        this.ganancia = ganancia;
    }
}
