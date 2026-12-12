package com.example.stockify;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        NavegacionHelper.configurar(this, R.id.navInicio);

        MainViewModel vm = new ViewModelProvider(this).get(MainViewModel.class);

        TextView tvValor = findViewById(R.id.tvValorInventario);
        TextView tvProductos = findViewById(R.id.tvTotalProductos);
        TextView tvBajoStock = findViewById(R.id.tvBajoStock);

        vm.getValorInventario().observe(this, valor ->
                tvValor.setText(String.format(Locale.US, "$%,.0f", valor == null ? 0.0 : valor)));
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

        // Siguiente paso: btnEntradaStock, btnSalidaStock, btnReportes y btnVerTodoMovimientos.
    }
}
