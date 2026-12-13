package com.example.stockify;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stockify.data.Movimiento;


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

        // Botones de acción
        findViewById(R.id.btnAgregarRapido).setOnClickListener(v ->
                startActivity(new Intent(this, ProductoFormActivity.class)));
        findViewById(R.id.btnEntradaStock).setOnClickListener(v -> abrirMovimiento(Movimiento.TIPO_ENTRADA));
        findViewById(R.id.btnSalidaStock).setOnClickListener(v -> abrirMovimiento(Movimiento.TIPO_SALIDA));
        findViewById(R.id.btnReportes).setOnClickListener(v ->
                startActivity(new Intent(this, ReportesActivity.class)));
        findViewById(R.id.btnVerTodoMovimientos).setOnClickListener(v ->
                startActivity(new Intent(this, MovimientosActivity.class)));
        findViewById(R.id.cardProductos).setOnClickListener(v -> abrirInventario(false));
        findViewById(R.id.cardBajoStock).setOnClickListener(v -> abrirInventario(true));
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
