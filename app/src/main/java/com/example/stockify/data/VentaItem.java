package com.example.stockify.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Renglón de una venta. Guarda el nombre y los precios del momento de la venta,
 * así el historial no cambia aunque después se edite o se borre el producto.
 */
@Entity(
        tableName = "venta_items",
        foreignKeys = @ForeignKey(
                entity = Venta.class,
                parentColumns = "id",
                childColumns = "venta_id",
                onDelete = ForeignKey.CASCADE),
        indices = @Index("venta_id"))
public class VentaItem {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "venta_id")
    public long ventaId;

    @ColumnInfo(name = "producto_id")
    public long productoId;

    @NonNull
    public String nombre;

    public int cantidad;

    @ColumnInfo(name = "precio_unitario")
    public double precioUnitario;

    @ColumnInfo(name = "costo_unitario")
    public double costoUnitario;

    public VentaItem(long ventaId, long productoId, @NonNull String nombre, int cantidad,
                     double precioUnitario, double costoUnitario) {
        this.ventaId = ventaId;
        this.productoId = productoId;
        this.nombre = nombre;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.costoUnitario = costoUnitario;
    }
}
