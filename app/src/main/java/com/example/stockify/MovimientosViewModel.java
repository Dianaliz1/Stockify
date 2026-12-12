package com.example.stockify;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.stockify.data.InventarioRepository;
import com.example.stockify.data.MovimientoConProducto;

import java.util.List;

public class MovimientosViewModel extends AndroidViewModel {

    private static class Filtro {
        final String tipo;
        final String texto;

        Filtro(String tipo, String texto) {
            this.tipo = tipo;
            this.texto = texto;
        }
    }

    private final MutableLiveData<Filtro> filtro = new MutableLiveData<>(new Filtro("", ""));
    private final LiveData<List<MovimientoConProducto>> movimientos;

    public MovimientosViewModel(@NonNull Application application) {
        super(application);
        InventarioRepository repo = new InventarioRepository(application);
        movimientos = Transformations.switchMap(filtro, f -> repo.buscarMovimientos(f.tipo, f.texto));
    }

    public LiveData<List<MovimientoConProducto>> getMovimientos() { return movimientos; }

    /** "" = todos, Movimiento.TIPO_ENTRADA o Movimiento.TIPO_SALIDA. */
    public void setTipo(String tipo) {
        filtro.setValue(new Filtro(tipo, filtro.getValue().texto));
    }

    public void setTexto(String texto) {
        filtro.setValue(new Filtro(filtro.getValue().tipo, texto));
    }
}
