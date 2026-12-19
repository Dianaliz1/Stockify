package com.example.stockify;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.stockify.data.Compra;
import com.example.stockify.data.InventarioRepository;
import com.example.stockify.data.VentaResumen;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** Ingresos (ventas) y egresos (compras con precio) de un periodo: este mes o todo. */
public class FinanzasViewModel extends AndroidViewModel {

    /** Una línea de la lista: un ingreso (venta) o un egreso (compra). */
    public static class Asiento {
        public final boolean ingreso;
        public final long fecha;
        public final String titulo;
        public final String detalle;
        public final double monto;

        Asiento(boolean ingreso, long fecha, String titulo, String detalle, double monto) {
            this.ingreso = ingreso;
            this.fecha = fecha;
            this.titulo = titulo;
            this.detalle = detalle;
            this.monto = monto;
        }
    }

    private final long inicioMes = inicioDelMes();
    private final MutableLiveData<Boolean> soloMes = new MutableLiveData<>(true);
    private final LiveData<Double> ingresos, egresos, ganancia;
    private final MediatorLiveData<List<Asiento>> asientos = new MediatorLiveData<>();

    public FinanzasViewModel(@NonNull Application application) {
        super(application);
        InventarioRepository repo = new InventarioRepository(application);
        LiveData<Long> desde = Transformations.map(soloMes, mes -> mes ? inicioMes : 0L);
        ingresos = Transformations.switchMap(desde, repo::ingresosDesde);
        egresos = Transformations.switchMap(desde, repo::egresosDesde);
        ganancia = Transformations.switchMap(desde, repo::gananciaVentasDesde);
        LiveData<List<VentaResumen>> ventas = Transformations.switchMap(desde, repo::ventasDesde);
        LiveData<List<Compra>> compras = Transformations.switchMap(desde, repo::comprasDesde);

        asientos.addSource(ventas, v -> combinar(ventas.getValue(), compras.getValue()));
        asientos.addSource(compras, c -> combinar(ventas.getValue(), compras.getValue()));
    }

    private void combinar(List<VentaResumen> ventas, List<Compra> compras) {
        List<Asiento> lista = new ArrayList<>();
        if (ventas != null) {
            for (VentaResumen v : ventas) {
                String detalle = v.articulos == 1 ? "1 artículo" : v.articulos + " artículos";
                if (v.descuento > 0) {
                    detalle += " · con descuento de "
                            + Ajustes.dinero(getApplication(), v.descuento, 2);
                }
                lista.add(new Asiento(true, v.fecha, "Venta", detalle, v.total));
            }
        }
        if (compras != null) {
            for (Compra c : compras) {
                String detalle = c.cantidad + " x " + c.producto
                        + (c.proveedor != null ? " · " + c.proveedor : "");
                lista.add(new Asiento(false, c.fecha, "Compra", detalle, c.cantidad * c.costo));
            }
        }
        Collections.sort(lista, (a, b) -> Long.compare(b.fecha, a.fecha));
        asientos.setValue(lista);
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

    public void setSoloMes(boolean mes) { soloMes.setValue(mes); }

    public LiveData<Double> getIngresos() { return ingresos; }

    public LiveData<Double> getEgresos() { return egresos; }

    public LiveData<Double> getGananciaVentas() { return ganancia; }

    public LiveData<List<Asiento>> getAsientos() { return asientos; }
}
