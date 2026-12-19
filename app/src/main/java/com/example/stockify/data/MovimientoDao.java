package com.example.stockify.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface MovimientoDao {

    @Insert
    long insertar(Movimiento movimiento);

    @Query("SELECT m.id AS id, m.tipo AS tipo, m.cantidad AS cantidad, m.fecha AS fecha, "
            + "p.nombre AS nombre_producto "
            + "FROM movimientos m INNER JOIN productos p ON p.id = m.producto_id "
            + "ORDER BY m.fecha DESC, m.id DESC LIMIT :limite")
    LiveData<List<MovimientoConProducto>> ultimos(int limite);

    /** Historial completo. tipo vacío = todos; texto filtra por nombre de producto. */
    @Query("SELECT m.id AS id, m.tipo AS tipo, m.cantidad AS cantidad, m.fecha AS fecha, "
            + "p.nombre AS nombre_producto "
            + "FROM movimientos m INNER JOIN productos p ON p.id = m.producto_id "
            + "WHERE (:tipo = '' OR m.tipo = :tipo) "
            + "AND p.nombre LIKE '%' || :texto || '%' "
            + "ORDER BY m.fecha DESC, m.id DESC")
    LiveData<List<MovimientoConProducto>> buscar(String tipo, String texto);

    /** Lectura directa (no LiveData) para exportar; llamar fuera del hilo principal. */
    @Query("SELECT m.id AS id, m.tipo AS tipo, m.cantidad AS cantidad, m.fecha AS fecha, "
            + "p.nombre AS nombre_producto "
            + "FROM movimientos m INNER JOIN productos p ON p.id = m.producto_id "
            + "ORDER BY m.fecha DESC, m.id DESC")
    List<MovimientoConProducto> listaParaExportar();

    @Query("DELETE FROM movimientos")
    void borrarTodos();

    /** Unidades movidas de un tipo desde una fecha (milisegundos). */
    @Query("SELECT IFNULL(SUM(cantidad), 0) FROM movimientos WHERE tipo = :tipo AND fecha >= :desde")
    LiveData<Integer> unidadesDesde(String tipo, long desde);

    @Query("SELECT p.nombre AS nombre, "
            + "SUM(CASE WHEN m.tipo = 'ENTRADA' THEN m.cantidad ELSE 0 END) AS entradas, "
            + "SUM(CASE WHEN m.tipo = 'SALIDA' THEN m.cantidad ELSE 0 END) AS salidas, "
            + "SUM(m.cantidad) AS total "
            + "FROM movimientos m INNER JOIN productos p ON p.id = m.producto_id "
            + "WHERE m.fecha >= :desde "
            + "GROUP BY m.producto_id ORDER BY total DESC LIMIT :limite")
    LiveData<List<ProductoMovido>> masMovidosDesde(long desde, int limite);

    /** Total gastado en compras (entradas con costo) desde una fecha. */
    @Query("SELECT COALESCE(SUM(cantidad * costo_unitario), 0) FROM movimientos "
            + "WHERE tipo = 'ENTRADA' AND fecha >= :desde")
    LiveData<Double> egresosDesde(long desde);

    @Query("SELECT m.id AS id, m.fecha AS fecha, p.nombre AS producto, m.cantidad AS cantidad, "
            + "m.costo_unitario AS costo, pr.nombre AS proveedor "
            + "FROM movimientos m JOIN productos p ON p.id = m.producto_id "
            + "LEFT JOIN proveedores pr ON pr.id = m.proveedor_id "
            + "WHERE m.tipo = 'ENTRADA' AND m.costo_unitario > 0 AND m.fecha >= :desde "
            + "ORDER BY m.fecha DESC LIMIT 200")
    LiveData<List<Compra>> comprasDesde(long desde);

    @Query("UPDATE movimientos SET proveedor_id = NULL WHERE proveedor_id = :proveedorId")
    void desvincularProveedor(long proveedorId);
}
