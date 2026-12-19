package com.example.stockify;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.stockify.data.InventarioRepository;
import com.example.stockify.data.Producto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Estado del punto de venta: búsqueda de productos y carrito (producto id -> cantidad). */
public class VentaViewModel extends AndroidViewModel {

    private final InventarioRepository repo;
    private final MutableLiveData<String> texto = new MutableLiveData<>("");
    private final LiveData<List<Producto>> productos;
    private final MutableLiveData<Map<Long, Integer>> carrito = new MutableLiveData<>(new HashMap<>());
    /** Últimos datos vistos de cada producto, también de los que la búsqueda ocultó. */
    private final Map<Long, Producto> conocidos = new HashMap<>();

    public VentaViewModel(@NonNull Application application) {
        super(application);
        repo = new InventarioRepository(application);
        productos = Transformations.map(
                Transformations.switchMap(texto, t -> repo.buscar(t, false)),
                lista -> {
                    recordar(lista);
                    return lista;
                });
    }

    public LiveData<List<Producto>> getProductos() { return productos; }

    public LiveData<Map<Long, Integer>> getCarrito() { return carrito; }

    public void setTexto(String t) { texto.setValue(t); }

    /** Guarda los datos de los productos y ajusta el carrito si el stock bajó o el producto se borró. */
    private void recordar(List<Producto> lista) {
        if (lista == null) return;
        for (Producto p : lista) conocidos.put(p.id, p);
        Map<Long, Integer> actual = new HashMap<>(carrito.getValue());
        boolean cambio = false;
        for (Long id : new ArrayList<>(actual.keySet())) {
            Producto p = conocidos.get(id);
            int max = p == null ? 0 : p.cantidad;
            if (actual.get(id) > max) {
                if (max <= 0) actual.remove(id); else actual.put(id, max);
                cambio = true;
            }
        }
        if (cambio) carrito.setValue(actual);
    }

    public void sumar(Producto p) {
        conocidos.put(p.id, p); // puede venir del escáner aunque la búsqueda lo oculte
        Map<Long, Integer> actual = new HashMap<>(carrito.getValue());
        int n = actual.containsKey(p.id) ? actual.get(p.id) : 0;
        if (n >= p.cantidad) return;
        actual.put(p.id, n + 1);
        carrito.setValue(actual);
    }

    public void restar(Producto p) {
        Map<Long, Integer> actual = new HashMap<>(carrito.getValue());
        Integer n = actual.get(p.id);
        if (n == null) return;
        if (n <= 1) actual.remove(p.id); else actual.put(p.id, n - 1);
        carrito.setValue(actual);
    }

    public int totalArticulos() {
        int total = 0;
        for (int n : carrito.getValue().values()) total += n;
        return total;
    }

    public double totalDinero() {
        double total = 0;
        for (Map.Entry<Long, Integer> e : carrito.getValue().entrySet()) {
            Producto p = conocidos.get(e.getKey());
            if (p != null) total += p.precio * e.getValue();
        }
        return total;
    }

    public List<InventarioRepository.LineaVenta> lineas() {
        List<InventarioRepository.LineaVenta> lineas = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : carrito.getValue().entrySet()) {
            lineas.add(new InventarioRepository.LineaVenta(e.getKey(), e.getValue()));
        }
        return lineas;
    }

    public void vaciar() { carrito.setValue(new HashMap<>()); }

    public void cobrar(double descuento, InventarioRepository.Resultado resultado) {
        repo.registrarVenta(lineas(), descuento, resultado);
    }
}
