package com.example.stockify.data;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Arma el texto CSV del inventario y de los movimientos (separado por comas, se abre en Excel). */
public final class ExportadorCsv {

    /** Marca UTF-8 al inicio para que Excel muestre bien los acentos. */
    public static final String BOM = "﻿";

    private ExportadorCsv() {}

    public static String productos(List<Producto> productos) {
        StringBuilder sb = new StringBuilder(BOM);
        sb.append("Nombre,Categoría,Cantidad,Stock mínimo,Precio de venta,Precio de compra,Valor total,Estado\r\n");
        for (Producto p : productos) {
            boolean bajo = p.cantidad <= p.stockMinimo;
            sb.append(campo(p.nombre)).append(',')
                    .append(campo(p.categoria)).append(',')
                    .append(p.cantidad).append(',')
                    .append(p.stockMinimo).append(',')
                    .append(numero(p.precio)).append(',')
                    .append(numero(p.costo)).append(',')
                    .append(numero(p.cantidad * p.precio)).append(',')
                    .append(bajo ? "Bajo stock" : "En stock")
                    .append("\r\n");
        }
        return sb.toString();
    }

    public static String movimientos(List<MovimientoConProducto> movimientos) {
        SimpleDateFormat fecha = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        StringBuilder sb = new StringBuilder(BOM);
        sb.append("Fecha,Tipo,Producto,Cantidad\r\n");
        for (MovimientoConProducto m : movimientos) {
            boolean entrada = Movimiento.TIPO_ENTRADA.equals(m.tipo);
            sb.append(fecha.format(new Date(m.fecha))).append(',')
                    .append(entrada ? "Entrada" : "Salida").append(',')
                    .append(campo(m.nombreProducto)).append(',')
                    .append(entrada ? m.cantidad : -m.cantidad)
                    .append("\r\n");
        }
        return sb.toString();
    }

    private static String numero(double valor) {
        return String.format(Locale.US, "%.2f", valor);
    }

    /** Entre comillas si trae comas, comillas o saltos de línea (regla CSV). */
    private static String campo(String texto) {
        if (texto == null) return "";
        if (texto.contains(",") || texto.contains("\"") || texto.contains("\n") || texto.contains("\r")) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }
}
