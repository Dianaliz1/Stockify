package com.example.stockify.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Una venta cobrada en el punto de venta. Sus renglones están en VentaItem. */
@Entity(tableName = "ventas")
public class Venta {

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** Milisegundos desde 1970. */
    public long fecha;

    /** Total cobrado: suma de precio de venta por cantidad, menos el descuento. */
    public double total;

    /** Descuento aplicado al cobrar, en dinero (0 si no hubo). Subtotal = total + descuento. */
    @ColumnInfo(defaultValue = "0")
    public double descuento;

    /** Total menos el costo de lo vendido. */
    public double ganancia;

    public Venta(long fecha, double total, double ganancia) {
        this.fecha = fecha;
        this.total = total;
        this.ganancia = ganancia;
    }
}
