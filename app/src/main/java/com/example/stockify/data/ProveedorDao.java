package com.example.stockify.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ProveedorDao {

    @Insert
    long insertar(Proveedor proveedor);

    @Update
    void actualizar(Proveedor proveedor);

    @Delete
    void eliminar(Proveedor proveedor);

    @Query("SELECT * FROM proveedores ORDER BY nombre COLLATE NOCASE")
    LiveData<List<Proveedor>> obtenerTodos();

    @Query("DELETE FROM proveedores")
    void borrarTodos();
}
