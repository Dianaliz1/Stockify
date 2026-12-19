package com.example.stockify;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.stockify.data.ProductoMovido;
import com.example.stockify.data.ValorCategoria;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Resumen del inventario: entradas y salidas del mes, valor por categoría y productos más movidos. */
public class ReportesActivity extends AppCompatActivity {

    private TextView tvEntradas, tvSalidas, tvBalance;
    private View barraEntradas, barraSalidas;
    private int entradas = 0, salidas = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reportes);
        NavegacionHelper.iconosDeEstadoClaros(this);

        ReportesViewModel vm = new ViewModelProvider(this).get(ReportesViewModel.class);

        findViewById(R.id.btnVolverReportes).setOnClickListener(v -> finish());

        String mes = new SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("es"))
                .format(new Date(vm.getInicioMes()));
        ((TextView) findViewById(R.id.tvMesReportes))
                .setText(mes.substring(0, 1).toUpperCase(Locale.ROOT) + mes.substring(1));

        TextView tvValor = findViewById(R.id.tvValorReportes);
        vm.getValorInventario().observe(this, valor -> tvValor.setText(dinero(valor)));

        tvEntradas = findViewById(R.id.tvEntradasMes);
        findViewById(R.id.btnFinanzas).setOnClickListener(v ->
                startActivity(new android.content.Intent(this, FinanzasActivity.class)));
        tvSalidas = findViewById(R.id.tvSalidasMes);
        tvBalance = findViewById(R.id.tvBalanceMes);
        barraEntradas = findViewById(R.id.barraMesEntradas);
        barraSalidas = findViewById(R.id.barraMesSalidas);
        vm.getEntradasMes().observe(this, n -> {
            entradas = n == null ? 0 : n;
            mostrarMes();
        });
        vm.getSalidasMes().observe(this, n -> {
            salidas = n == null ? 0 : n;
            mostrarMes();
        });

        LinearLayout llCategorias = findViewById(R.id.llCategorias);
        View sinCategorias = findViewById(R.id.tvSinCategorias);
        vm.getValorPorCategoria().observe(this, lista -> mostrarCategorias(lista, llCategorias, sinCategorias));

        LinearLayout llMovidos = findViewById(R.id.llMasMovidos);
        View sinMovidos = findViewById(R.id.tvSinMovidos);
        vm.getMasMovidosMes().observe(this, lista -> mostrarMasMovidos(lista, llMovidos, sinMovidos));
    }

    private void mostrarMes() {
        tvEntradas.setText("+" + entradas);
        tvSalidas.setText("-" + salidas);

        boolean hayDatos = entradas + salidas > 0;
        // Sin datos, la barra queda en gris (las dos mitades vacías).
        ajustarPeso(barraEntradas, hayDatos ? entradas : 0);
        ajustarPeso(barraSalidas, hayDatos ? salidas : 0);
        barraEntradas.setVisibility(hayDatos ? View.VISIBLE : View.INVISIBLE);
        barraSalidas.setVisibility(hayDatos ? View.VISIBLE : View.INVISIBLE);

        if (!hayDatos) {
            tvBalance.setText("Sin movimientos este mes");
            tvBalance.setTextColor(getColor(R.color.stockify_text_muted));
            return;
        }
        int balance = entradas - salidas;
        tvBalance.setText("Balance del mes: " + (balance >= 0 ? "+" : "") + balance + " unidades");
        tvBalance.setTextColor(getColor(balance >= 0 ? R.color.stockify_accent_dark : R.color.stockify_warning_dark));
    }

    private void mostrarCategorias(List<ValorCategoria> lista, LinearLayout contenedor, View vacio) {
        contenedor.removeAllViews();
        boolean sinDatos = lista == null || lista.isEmpty();
        vacio.setVisibility(sinDatos ? View.VISIBLE : View.GONE);
        if (sinDatos) return;

        double maximo = 0;
        for (ValorCategoria c : lista) maximo = Math.max(maximo, c.valor);

        for (int i = 0; i < lista.size(); i++) {
            ValorCategoria c = lista.get(i);
            String detalle = c.productos == 1 ? "1 producto" : c.productos + " productos";
            agregarFila(contenedor, c.categoria, detalle, dinero(c.valor),
                    maximo > 0 ? (float) (c.valor / maximo) : 0f, R.color.stockify_secondary_text, i > 0);
        }
    }

    private void mostrarMasMovidos(List<ProductoMovido> lista, LinearLayout contenedor, View vacio) {
        contenedor.removeAllViews();
        boolean sinDatos = lista == null || lista.isEmpty();
        vacio.setVisibility(sinDatos ? View.VISIBLE : View.GONE);
        if (sinDatos) return;

        int maximo = 0;
        for (ProductoMovido p : lista) maximo = Math.max(maximo, p.total);

        for (int i = 0; i < lista.size(); i++) {
            ProductoMovido p = lista.get(i);
            String detalle = "Entradas +" + p.entradas + " · Ventas -" + p.salidas;
            agregarFila(contenedor, p.nombre, detalle, p.total + " u.",
                    maximo > 0 ? (float) p.total / maximo : 0f, R.color.stockify_accent, i > 0);
        }
    }

    /** Infla item_reporte_fila con una barra proporcional (0..1) del color indicado. */
    private void agregarFila(LinearLayout contenedor, String titulo, String detalle, String valor,
                             float proporcion, int colorBarra, boolean conSeparador) {
        if (conSeparador) {
            View separador = new View(this);
            separador.setBackgroundColor(getColor(R.color.stockify_border));
            contenedor.addView(separador, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.round(getResources().getDisplayMetrics().density)));
        }
        View fila = LayoutInflater.from(this).inflate(R.layout.item_reporte_fila, contenedor, false);
        ((TextView) fila.findViewById(R.id.tvFilaTitulo)).setText(titulo);
        ((TextView) fila.findViewById(R.id.tvFilaDetalle)).setText(detalle);
        ((TextView) fila.findViewById(R.id.tvFilaValor)).setText(valor);

        View relleno = fila.findViewById(R.id.barraRelleno);
        relleno.setBackgroundTintList(ColorStateList.valueOf(getColor(colorBarra)));
        float p = Math.max(0f, Math.min(1f, proporcion));
        ajustarPeso(relleno, p);
        ajustarPeso(fila.findViewById(R.id.barraResto), 1f - p);

        contenedor.addView(fila);
    }

    private static void ajustarPeso(View v, float peso) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        lp.weight = peso;
        v.setLayoutParams(lp);
    }

    private String dinero(Double valor) {
        return Ajustes.dinero(this, valor == null ? 0.0 : valor, 0);
    }
}
