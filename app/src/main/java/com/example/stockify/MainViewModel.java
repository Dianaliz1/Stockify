package com.example.stockify;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.stockify.data.InventarioRepository;
import com.example.stockify.data.Producto;
import com.example.stockify.data.MovimientoConProducto;

import java.util.List;

public class MainViewModel extends AndroidViewModel {

    private final InventarioRepository repo;

    public MainViewModel(@NonNull Application application) {
        super(application);
        repo = new InventarioRepository(application);
    }

    public LiveData<Integer> getTotalProductos() { return repo.totalProductos(); }

    public LiveData<Integer> getTotalBajoStock() { return repo.totalBajoStock(); }

    public LiveData<List<Producto>> getProductosBajoStock() { return repo.productosBajoStock(); }

    public LiveData<Double> getValorInventario() { return repo.valorInventario(); }

    public LiveData<List<MovimientoConProducto>> getUltimosMovimientos() {
        return repo.ultimosMovimientos(5);
    }
}
