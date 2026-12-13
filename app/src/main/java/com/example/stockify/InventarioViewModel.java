package com.example.stockify;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.stockify.data.InventarioRepository;
import com.example.stockify.data.Producto;

import java.util.List;

public class InventarioViewModel extends AndroidViewModel {

    private static class Filtro {
        final String texto;
        final boolean soloBajo;

        Filtro(String texto, boolean soloBajo) {
            this.texto = texto;
            this.soloBajo = soloBajo;
        }
    }

    private final MutableLiveData<Filtro> filtro = new MutableLiveData<>(new Filtro("", false));
    private final LiveData<List<Producto>> productos;

    public InventarioViewModel(@NonNull Application application) {
        super(application);
        InventarioRepository repo = new InventarioRepository(application);
        productos = Transformations.switchMap(filtro, f -> repo.buscar(f.texto, f.soloBajo));
    }

    public LiveData<List<Producto>> getProductos() { return productos; }

    public void setTexto(String texto) {
        filtro.setValue(new Filtro(texto, filtro.getValue().soloBajo));
    }

    public boolean isSoloBajo() {
        return filtro.getValue().soloBajo;
    }

    public void setSoloBajo(boolean soloBajo) {
        filtro.setValue(new Filtro(filtro.getValue().texto, soloBajo));
    }
}
