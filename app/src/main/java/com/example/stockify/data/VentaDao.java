package com.example.stockify.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface VentaDao {

    @Insert
    long insertar(Venta venta);

    @Insert
    void insertarItems(List<VentaItem> items);

    @Query("SELECT COALESCE(SUM(total), 0) FROM ventas WHERE fecha >= :desde")
    LiveData<Double> ingresosDesde(long desde);

    @Query("SELECT COALESCE(SUM(ganancia), 0) FROM ventas WHERE fecha >= :desde")
    LiveData<Double> gananciaDesde(long desde);

    @Query("SELECT v.id AS id, v.fecha AS fecha, v.total AS total, v.descuento AS descuento, "
            + "COALESCE(SUM(i.cantidad), 0) AS articulos "
            + "FROM ventas v LEFT JOIN venta_items i ON i.venta_id = v.id "
            + "WHERE v.fecha >= :desde GROUP BY v.id ORDER BY v.fecha DESC LIMIT 200")
    LiveData<List<VentaResumen>> ventasDesde(long desde);

    @Query("DELETE FROM ventas")
    void borrarTodas();
}
