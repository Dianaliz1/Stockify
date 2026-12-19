package com.example.stockify.data;

/** Una entrada de stock con costo (un egreso), con el nombre del producto y del proveedor. */
public class Compra {
    public long id;
    public long fecha;
    public String producto;
    public int cantidad;
    public double costo;
    /** Puede ser null si la compra no tiene proveedor. */
    public String proveedor;
}
