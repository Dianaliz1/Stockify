package com.example.stockify.data;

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

    @Query("DELETE FROM ventas")
    void borrarTodas();
}
