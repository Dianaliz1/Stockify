package com.example.stockify.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "productos")
public class Producto {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String nombre;

    public String categoria;

    public int cantidad;

    @ColumnInfo(name = "stock_minimo")
    public int stockMinimo;

    /** Precio de venta al público. */
    public double precio;

    /** Precio al que se compró (costo por unidad). La ganancia por unidad es precio - costo. */
    @ColumnInfo(defaultValue = "0")
    public double costo;

    /** Código de barras del producto (opcional); sirve para encontrarlo al escanear. */
    public String codigo;

    public Producto(@NonNull String nombre, String categoria, int cantidad, int stockMinimo, double precio) {
        this.nombre = nombre;
        this.categoria = categoria;
        this.cantidad = cantidad;
        this.stockMinimo = stockMinimo;
        this.precio = precio;
    }
}
