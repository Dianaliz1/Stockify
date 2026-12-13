package com.example.stockify;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class InventarioActivity extends AppCompatActivity {

    /** Si es true, el Inventario abre con el filtro "Bajo stock" activo. */
    public static final String EXTRA_SOLO_BAJO = "solo_bajo";

    private TextView chipTodos, chipBajoStock;
    private ProductoAdapter adapter;
    private InventarioViewModel vm;

    @Override
    protected void onResume() {
        super.onResume();
        // Vuelve a pintar los precios por si cambió la moneda en Ajustes.
        if (adapter != null) adapter.notifyItemRangeChanged(0, adapter.getItemCount());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inventario);

        NavegacionHelper.configurar(this, R.id.navInventario);

        vm = new ViewModelProvider(this).get(InventarioViewModel.class);

        TextView tvResumen = findViewById(R.id.tvResumen);
        View vacio = findViewById(R.id.tvVacio);
        EditText etBuscar = findViewById(R.id.etBuscar);
        chipTodos = findViewById(R.id.chipTodos);
        chipBajoStock = findViewById(R.id.chipBajoStock);

        adapter = new ProductoAdapter(producto -> {
            Intent i = new Intent(this, ProductoFormActivity.class);
            i.putExtra(ProductoFormActivity.EXTRA_PRODUCTO_ID, producto.id);
            startActivity(i);
        });
        RecyclerView rv = findViewById(R.id.rvProductos);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        vm.getProductos().observe(this, lista -> {
            adapter.submitList(lista);
            int n = lista == null ? 0 : lista.size();
            tvResumen.setText(n == 1 ? "1 producto" : n + " productos");
            vacio.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
        });

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }

            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                vm.setTexto(s.toString().trim());
            }
        });

        chipTodos.setOnClickListener(v -> aplicarFiltro(false));
        chipBajoStock.setOnClickListener(v -> aplicarFiltro(true));
        if (savedInstanceState == null) {
            aplicarFiltro(getIntent().getBooleanExtra(EXTRA_SOLO_BAJO, false));
        } else {
            marcarFiltro(vm.isSoloBajo());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.hasExtra(EXTRA_SOLO_BAJO)) {
            aplicarFiltro(intent.getBooleanExtra(EXTRA_SOLO_BAJO, false));
        }
    }

    private void aplicarFiltro(boolean soloBajo) {
        vm.setSoloBajo(soloBajo);
        marcarFiltro(soloBajo);
    }

    private void marcarFiltro(boolean soloBajo) {
        estilizarChip(chipTodos, !soloBajo);
        estilizarChip(chipBajoStock, soloBajo);
    }

    private void estilizarChip(TextView chip, boolean activo) {
        chip.setBackgroundResource(activo ? R.drawable.bg_filtro_on : R.drawable.bg_filtro_off);
        chip.setTextColor(getColor(activo ? R.color.stockify_on_primary : R.color.stockify_text_muted));
    }
}
