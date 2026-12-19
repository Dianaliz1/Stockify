package com.example.stockify;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stockify.data.Movimiento;
import com.example.stockify.data.Producto;

import java.util.List;


public class MainActivity extends AppCompatActivity {

    private TextView tvValor;
    private double ultimoValor = 0.0;

    @Override
    protected void onResume() {
        super.onResume();
        // La moneda pudo cambiar en Ajustes mientras esta pantalla seguía abierta.
        if (tvValor != null) mostrarValor();
    }

    private void mostrarValor() {
        tvValor.setText(Ajustes.dinero(this, ultimoValor, 0));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        NavegacionHelper.configurar(this, R.id.navInicio);

        MainViewModel vm = new ViewModelProvider(this).get(MainViewModel.class);

        TextView tvValor = findViewById(R.id.tvValorInventario);
        TextView tvProductos = findViewById(R.id.tvTotalProductos);
        TextView tvBajoStock = findViewById(R.id.tvBajoStock);

        this.tvValor = tvValor;
        vm.getValorInventario().observe(this, valor -> {
            ultimoValor = valor == null ? 0.0 : valor;
            mostrarValor();
        });
        vm.getTotalProductos().observe(this, n ->
                tvProductos.setText(String.valueOf(n == null ? 0 : n)));
        vm.getTotalBajoStock().observe(this, n ->
                tvBajoStock.setText(String.valueOf(n == null ? 0 : n)));

        MovimientoAdapter adapter = new MovimientoAdapter();
        RecyclerView rv = findViewById(R.id.rvMovimientos);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setNestedScrollingEnabled(false);
        rv.setAdapter(adapter);
        vm.getUltimosMovimientos().observe(this, adapter::submitList);
        vm.getProductosBajoStock().observe(this, this::mostrarAvisoBajoStock);

        // Botones de acción
        findViewById(R.id.btnAgregarRapido).setOnClickListener(v ->
                startActivity(new Intent(this, ProductoFormActivity.class)));
        findViewById(R.id.btnEntradaStock).setOnClickListener(v -> abrirMovimiento(Movimiento.TIPO_ENTRADA));
        findViewById(R.id.btnVentas).setOnClickListener(v ->
                startActivity(new Intent(this, VentaActivity.class)));
        // El avatar abre Ajustes (más adelante será el perfil de la persona)
        findViewById(R.id.btnPerfil).setOnClickListener(v ->
                startActivity(new Intent(this, AjustesActivity.class)));
        findViewById(R.id.btnReportes).setOnClickListener(v ->
                startActivity(new Intent(this, ReportesActivity.class)));
        findViewById(R.id.btnVerTodoMovimientos).setOnClickListener(v ->
                startActivity(new Intent(this, MovimientosActivity.class)));
        findViewById(R.id.cardProductos).setOnClickListener(v -> abrirInventario(false));
        findViewById(R.id.cardBajoStock).setOnClickListener(v -> abrirInventario(true));
        findViewById(R.id.avisoBajoStock).setOnClickListener(v -> abrirInventario(true));
    }

    /** Aviso ámbar del inicio: cuántos productos están por agotarse y cuáles (los 2 más urgentes). */
    private void mostrarAvisoBajoStock(List<Producto> lista) {
        View aviso = findViewById(R.id.avisoBajoStock);
        int n = lista == null ? 0 : lista.size();
        if (n == 0) {
            aviso.setVisibility(View.GONE);
            return;
        }
        aviso.setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.tvAvisoTitulo)).setText(
                n == 1 ? "1 producto por agotarse" : n + " productos por agotarse");

        StringBuilder detalle = new StringBuilder();
        for (int i = 0; i < Math.min(2, n); i++) {
            Producto p = lista.get(i);
            if (i > 0) detalle.append(" · ");
            detalle.append(p.nombre).append(" (").append(p.cantidad).append(")");
        }
        if (n > 2) detalle.append(" y ").append(n - 2).append(" más");
        ((TextView) findViewById(R.id.tvAvisoDetalle)).setText(detalle);
    }

    /** Abre el Inventario con todos los productos o solo los de bajo stock. */
    private void abrirInventario(boolean soloBajo) {
        Intent i = new Intent(this, InventarioActivity.class);
        i.putExtra(InventarioActivity.EXTRA_SOLO_BAJO, soloBajo);
        startActivity(i);
    }

    private void abrirMovimiento(String tipo) {
        Intent i = new Intent(this, MovimientoFormActivity.class);
        i.putExtra(MovimientoFormActivity.EXTRA_TIPO, tipo);
        startActivity(i);
    }
}
