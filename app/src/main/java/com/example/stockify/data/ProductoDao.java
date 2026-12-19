package com.example.stockify.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ProductoDao {

    @Insert
    long insertar(Producto producto);

    @Update
    void actualizar(Producto producto);

    @Delete
    void eliminar(Producto producto);

    @Query("SELECT * FROM productos ORDER BY nombre")
    LiveData<List<Producto>> obtenerTodos();

    /** Búsqueda por nombre o categoría; soloBajo = 1 muestra solo los que están en o bajo el mínimo. */
    @Query("SELECT * FROM productos "
            + "WHERE (nombre LIKE '%' || :texto || '%' OR categoria LIKE '%' || :texto || '%') "
            + "AND (:soloBajo = 0 OR cantidad <= stock_minimo) "
            + "ORDER BY nombre")
    LiveData<List<Producto>> buscar(String texto, int soloBajo);

    /** Producto con ese código de barras, o null. Llamar fuera del hilo principal. */
    @Query("SELECT * FROM productos WHERE codigo = :codigo LIMIT 1")
    Producto obtenerPorCodigo(String codigo);

    @Query("SELECT * FROM productos WHERE id = :id")
    Producto obtenerPorId(long id);

    // ---- Datos de la pantalla de inicio ----
    @Query("SELECT COUNT(*) FROM productos")
    LiveData<Integer> contarProductos();

    @Query("SELECT COUNT(*) FROM productos WHERE cantidad <= stock_minimo")
    LiveData<Integer> contarBajoStock();

    /** Productos en o bajo su mínimo, los más urgentes primero. */
    @Query("SELECT * FROM productos WHERE cantidad <= stock_minimo ORDER BY cantidad, nombre")
    LiveData<List<Producto>> bajoStock();

    @Query("SELECT IFNULL(SUM(cantidad * precio), 0) FROM productos")
    LiveData<Double> valorInventario();

    @Query("SELECT CASE WHEN categoria IS NULL OR TRIM(categoria) = '' THEN 'Sin categoría' "
            + "ELSE categoria END AS categoria, "
            + "IFNULL(SUM(cantidad * precio), 0) AS valor, COUNT(*) AS productos "
            + "FROM productos GROUP BY 1 ORDER BY valor DESC")
    LiveData<List<ValorCategoria>> valorPorCategoria();

    /** Lectura directa (no LiveData) para exportar; llamar fuera del hilo principal. */
    @Query("SELECT * FROM productos ORDER BY nombre")
    List<Producto> listaParaExportar();

    @Query("DELETE FROM productos")
    void borrarTodos();

    @Query("UPDATE productos SET cantidad = cantidad + :delta WHERE id = :id")
    void ajustarCantidad(long id, int delta);
}
