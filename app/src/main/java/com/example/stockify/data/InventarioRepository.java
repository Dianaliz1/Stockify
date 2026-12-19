package com.example.stockify.data;

import android.app.Application;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class InventarioRepository {

    public interface Resultado {
        void onExito();

        void onError(String mensaje);
    }

    public interface Lectura<T> {
        void onResultado(T valor);
    }

    private final Application app;
    private final AppDatabase db;
    private final ProductoDao productoDao;
    private final MovimientoDao movimientoDao;
    private final VentaDao ventaDao;
    private final ProveedorDao proveedorDao;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    public InventarioRepository(Application app) {
        this.app = app;
        db = AppDatabase.getInstance(app);
        productoDao = db.productoDao();
        movimientoDao = db.movimientoDao();
        ventaDao = db.ventaDao();
        proveedorDao = db.proveedorDao();
    }

    // ---------- Lecturas (LiveData: la pantalla se actualiza sola) ----------
    public LiveData<Integer> totalProductos() { return productoDao.contarProductos(); }

    public LiveData<Integer> totalBajoStock() { return productoDao.contarBajoStock(); }

    public LiveData<List<Producto>> productosBajoStock() { return productoDao.bajoStock(); }

    public LiveData<Double> valorInventario() { return productoDao.valorInventario(); }

    public LiveData<List<Producto>> productos() { return productoDao.obtenerTodos(); }

    public LiveData<List<Producto>> buscar(String texto, boolean soloBajo) {
        return productoDao.buscar(texto, soloBajo ? 1 : 0);
    }

    public LiveData<List<MovimientoConProducto>> ultimosMovimientos(int limite) {
        return movimientoDao.ultimos(limite);
    }

    // ---------- Reportes ----------
    public LiveData<List<ValorCategoria>> valorPorCategoria() { return productoDao.valorPorCategoria(); }

    public LiveData<Integer> unidadesDesde(String tipo, long desde) {
        return movimientoDao.unidadesDesde(tipo, desde);
    }

    public LiveData<List<ProductoMovido>> masMovidosDesde(long desde, int limite) {
        return movimientoDao.masMovidosDesde(desde, limite);
    }

    /** tipo: Movimiento.TIPO_ENTRADA, TIPO_SALIDA o "" para todos. */
    public LiveData<List<MovimientoConProducto>> buscarMovimientos(String tipo, String texto) {
        return movimientoDao.buscar(tipo, texto);
    }

    /** Busca un producto por su código de barras; entrega null si no hay ninguno. */
    public void cargarPorCodigo(String codigo, Lectura<Producto> lectura) {
        io.execute(() -> {
            Producto p = productoDao.obtenerPorCodigo(codigo);
            main.post(() -> lectura.onResultado(p));
        });
    }

    /** Carga un producto una sola vez (por ejemplo, para editarlo). Devuelve null si no existe. */
    public void cargarProducto(long id, Lectura<Producto> lectura) {
        io.execute(() -> {
            Producto p = productoDao.obtenerPorId(id);
            main.post(() -> lectura.onResultado(p));
        });
    }

    // ---------- Escrituras (siempre fuera del hilo principal) ----------
    public void agregarProducto(Producto producto, Resultado resultado) {
        io.execute(() -> {
            try {
                productoDao.insertar(producto);
                main.post(resultado::onExito);
            } catch (RuntimeException e) {
                main.post(() -> resultado.onError("No se pudo guardar el producto"));
            }
        });
    }

    public void actualizarProducto(Producto producto, Resultado resultado) {
        io.execute(() -> {
            try {
                productoDao.actualizar(producto);
                main.post(resultado::onExito);
            } catch (RuntimeException e) {
                main.post(() -> resultado.onError("No se pudo actualizar el producto"));
            }
        });
    }

    /** Borra el producto y, por la clave foránea, también sus movimientos. */
    public void eliminarProducto(Producto producto, Resultado resultado) {
        io.execute(() -> {
            try {
                productoDao.eliminar(producto);
                main.post(resultado::onExito);
            } catch (RuntimeException e) {
                main.post(() -> resultado.onError("No se pudo eliminar el producto"));
            }
        });
    }

    /** Registra una entrada o salida y actualiza la cantidad del producto en una sola transacción. */
    public void registrarMovimiento(long productoId, String tipo, int cantidad, Resultado resultado) {
        registrarMovimiento(productoId, tipo, cantidad, 0, null, resultado);
    }

    /**
     * Igual que el anterior; en una entrada puede llevar el costo por unidad (genera un egreso) y el
     * proveedor. Si el costo es mayor a 0, también queda como precio de compra actual del producto.
     */
    public void registrarMovimiento(long productoId, String tipo, int cantidad, double costoUnitario,
                                    Long proveedorId, Resultado resultado) {
        io.execute(() -> {
            try {
                db.runInTransaction(() -> {
                    if (cantidad <= 0) {
                        throw new IllegalArgumentException("La cantidad debe ser mayor a 0");
                    }
                    Producto p = productoDao.obtenerPorId(productoId);
                    if (p == null) {
                        throw new IllegalArgumentException("El producto no existe");
                    }
                    boolean esSalida = Movimiento.TIPO_SALIDA.equals(tipo);
                    if (esSalida && p.cantidad < cantidad) {
                        throw new IllegalStateException("Stock insuficiente (disponible: " + p.cantidad + ")");
                    }
                    productoDao.ajustarCantidad(productoId, esSalida ? -cantidad : cantidad);
                    Movimiento m = new Movimiento(productoId, tipo, cantidad, System.currentTimeMillis());
                    if (!esSalida) {
                        m.costoUnitario = Math.max(0, costoUnitario);
                        m.proveedorId = proveedorId;
                        if (costoUnitario > 0) {
                            p.costo = costoUnitario;
                            productoDao.actualizar(p);
                        }
                    }
                    movimientoDao.insertar(m);
                });
                main.post(resultado::onExito);
            } catch (RuntimeException e) {
                main.post(() -> resultado.onError(e.getMessage()));
            }
        });
    }

    // ---------- Proveedores ----------

    public LiveData<List<Proveedor>> proveedores() { return proveedorDao.obtenerTodos(); }

    /** Inserta el proveedor si su id es 0; si no, lo actualiza. */
    public void guardarProveedor(Proveedor proveedor, Resultado resultado) {
        io.execute(() -> {
            try {
                if (proveedor.id == 0) proveedorDao.insertar(proveedor); else proveedorDao.actualizar(proveedor);
                main.post(resultado::onExito);
            } catch (RuntimeException e) {
                main.post(() -> resultado.onError(e.getMessage()));
            }
        });
    }

    /** Las compras ya registradas se conservan, solo pierden el nombre del proveedor. */
    public void eliminarProveedor(Proveedor proveedor, Resultado resultado) {
        io.execute(() -> {
            try {
                db.runInTransaction(() -> {
                    movimientoDao.desvincularProveedor(proveedor.id);
                    proveedorDao.eliminar(proveedor);
                });
                main.post(resultado::onExito);
            } catch (RuntimeException e) {
                main.post(() -> resultado.onError(e.getMessage()));
            }
        });
    }

    // ---------- Ingresos (ventas) y egresos (compras) ----------

    public LiveData<Double> ingresosDesde(long desde) { return ventaDao.ingresosDesde(desde); }

    public LiveData<Double> gananciaVentasDesde(long desde) { return ventaDao.gananciaDesde(desde); }

    public LiveData<Double> egresosDesde(long desde) { return movimientoDao.egresosDesde(desde); }

    public LiveData<List<VentaResumen>> ventasDesde(long desde) { return ventaDao.ventasDesde(desde); }

    public LiveData<List<Compra>> comprasDesde(long desde) { return movimientoDao.comprasDesde(desde); }

    /** Un renglón del carrito del punto de venta. */
    public static class LineaVenta {
        public final long productoId;
        public final int cantidad;

        public LineaVenta(long productoId, int cantidad) {
            this.productoId = productoId;
            this.cantidad = cantidad;
        }
    }

    /**
     * Cobra una venta en una sola transacción: descuenta el stock, deja una salida en el historial
     * por cada producto y guarda la venta con los precios y costos de ese momento. El descuento (en dinero) se resta del total
     * y de la ganancia.
     * Si algo falla (por ejemplo, falta stock) no se guarda nada.
     */
    public void registrarVenta(List<LineaVenta> lineas, double descuento, Resultado resultado) {
        io.execute(() -> {
            try {
                db.runInTransaction(() -> {
                    if (lineas.isEmpty()) {
                        throw new IllegalArgumentException("Agrega productos a la venta");
                    }
                    long ahora = System.currentTimeMillis();
                    double total = 0;
                    double costoTotal = 0;
                    List<Producto> productos = new java.util.ArrayList<>();
                    for (LineaVenta l : lineas) {
                        Producto p = productoDao.obtenerPorId(l.productoId);
                        if (p == null) {
                            throw new IllegalStateException("Un producto de la venta ya no existe");
                        }
                        if (l.cantidad <= 0 || p.cantidad < l.cantidad) {
                            throw new IllegalStateException("Stock insuficiente de " + p.nombre
                                    + " (disponible: " + p.cantidad + ")");
                        }
                        total += p.precio * l.cantidad;
                        costoTotal += p.costo * l.cantidad;
                        productos.add(p);
                    }
                    // El descuento nunca puede ser negativo ni mayor que la venta
                    double desc = Math.round(Math.min(Math.max(descuento, 0), total) * 100) / 100.0;
                    double cobrado = total - desc;
                    Venta venta = new Venta(ahora, cobrado, cobrado - costoTotal);
                    venta.descuento = desc;
                    long ventaId = ventaDao.insertar(venta);
                    List<VentaItem> items = new java.util.ArrayList<>();
                    for (int i = 0; i < lineas.size(); i++) {
                        LineaVenta l = lineas.get(i);
                        Producto p = productos.get(i);
                        productoDao.ajustarCantidad(p.id, -l.cantidad);
                        movimientoDao.insertar(new Movimiento(p.id, Movimiento.TIPO_SALIDA, l.cantidad, ahora));
                        items.add(new VentaItem(ventaId, p.id, p.nombre, l.cantidad, p.precio, p.costo));
                    }
                    ventaDao.insertarItems(items);
                });
                main.post(resultado::onExito);
            } catch (RuntimeException e) {
                main.post(() -> resultado.onError(e.getMessage()));
            }
        });
    }

    // ---------- Ajustes: exportar y borrar ----------

    /** Escribe el inventario (o los movimientos) en CSV en el archivo que eligió la persona. */
    public void exportarCsv(Uri destino, boolean movimientos, Resultado resultado) {
        io.execute(() -> {
            String csv = movimientos
                    ? ExportadorCsv.movimientos(movimientoDao.listaParaExportar())
                    : ExportadorCsv.productos(productoDao.listaParaExportar());
            try (OutputStream out = app.getContentResolver().openOutputStream(destino, "wt")) {
                if (out == null) throw new IOException("Sin acceso al archivo");
                out.write(csv.getBytes(StandardCharsets.UTF_8));
                main.post(resultado::onExito);
            } catch (IOException | RuntimeException e) {
                main.post(() -> resultado.onError("No se pudo guardar el archivo"));
            }
        });
    }

    /** Borra todos los productos y movimientos. No se puede deshacer. */
    public void borrarTodo(Resultado resultado) {
        io.execute(() -> {
            try {
                db.runInTransaction(() -> {
                    ventaDao.borrarTodas();
                    movimientoDao.borrarTodos();
                    productoDao.borrarTodos();
                    proveedorDao.borrarTodos();
                });
                main.post(resultado::onExito);
            } catch (RuntimeException e) {
                main.post(() -> resultado.onError("No se pudieron borrar los datos"));
            }
        });
    }
}
