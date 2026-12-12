package com.example.stockify;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.stockify.data.InventarioRepository;
import com.example.stockify.data.Movimiento;
import com.example.stockify.data.ProductoMovido;
import com.example.stockify.data.ValorCategoria;

import java.util.Calendar;
import java.util.List;

public class ReportesViewModel extends AndroidViewModel {

    private static final int TOP_PRODUCTOS = 5;

    private final long inicioMes;
    private final LiveData<Double> valorInventario;
    private final LiveData<List<ValorCategoria>> valorPorCategoria;
    private final LiveData<Integer> entradasMes;
    private final LiveData<Integer> salidasMes;
    private final LiveData<List<ProductoMovido>> masMovidosMes;

    public ReportesViewModel(@NonNull Application application) {
        super(application);
        InventarioRepository repo = new InventarioRepository(application);
        inicioMes = inicioDelMes();
        valorInventario = repo.valorInventario();
        valorPorCategoria = repo.valorPorCategoria();
        entradasMes = repo.unidadesDesde(Movimiento.TIPO_ENTRADA, inicioMes);
        salidasMes = repo.unidadesDesde(Movimiento.TIPO_SALIDA, inicioMes);
        masMovidosMes = repo.masMovidosDesde(inicioMes, TOP_PRODUCTOS);
    }

    private static long inicioDelMes() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public long getInicioMes() { return inicioMes; }

    public LiveData<Double> getValorInventario() { return valorInventario; }

    public LiveData<List<ValorCategoria>> getValorPorCategoria() { return valorPorCategoria; }

    public LiveData<Integer> getEntradasMes() { return entradasMes; }

    public LiveData<Integer> getSalidasMes() { return salidasMes; }

    public LiveData<List<ProductoMovido>> getMasMovidosMes() { return masMovidosMes; }
}
