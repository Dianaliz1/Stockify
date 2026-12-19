package com.example.stockify;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stockify.data.InventarioRepository;

/** Punto de venta: se eligen productos con − y +, y al cobrar se descuenta el stock. */
public class VentaActivity extends AppCompatActivity {

    private VentaViewModel vm;
    private TextView tvArticulos, tvTotal;

    @Override
    protected void onResume() {
        super.onResume();
        // Por si cambió la moneda en Ajustes.
        mostrarResumen();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_venta);
        NavegacionHelper.iconosDeEstadoClaros(this);

        vm = new ViewModelProvider(this).get(VentaViewModel.class);

        tvArticulos = findViewById(R.id.tvArticulos);
        tvTotal = findViewById(R.id.tvTotal);
        View vacio = findViewById(R.id.tvVacio);
        EditText etBuscar = findViewById(R.id.etBuscar);

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
        ajustarABordes(findViewById(R.id.barraCobro));

        VentaProductoAdapter adapter = new VentaProductoAdapter(new VentaProductoAdapter.Cambio() {
            @Override
            public void onMas(com.example.stockify.data.Producto p) { vm.sumar(p); }

            @Override
            public void onMenos(com.example.stockify.data.Producto p) { vm.restar(p); }
        });
        RecyclerView rv = findViewById(R.id.rvProductos);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);
        rv.setItemAnimator(null); // los botones − y + cambian seguido; sin parpadeo

        vm.getProductos().observe(this, lista -> {
            adapter.submitList(lista);
            vacio.setVisibility(lista == null || lista.isEmpty() ? View.VISIBLE : View.GONE);
        });
        vm.getCarrito().observe(this, carrito -> {
            adapter.setCantidades(carrito);
            mostrarResumen();
        });

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }

            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                vm.setTexto(s.toString().trim());
            }
        });

        findViewById(R.id.btnCobrar).setOnClickListener(v -> confirmarCobro());
    }

    private void mostrarResumen() {
        int n = vm.totalArticulos();
        tvArticulos.setText(n == 1 ? "1 artículo" : n + " artículos");
        tvTotal.setText(Ajustes.dinero(this, vm.totalDinero(), 2));
    }

    private void confirmarCobro() {
        if (vm.totalArticulos() == 0) {
            Toast.makeText(this, "Agrega productos para cobrar", Toast.LENGTH_SHORT).show();
            return;
        }
        String total = Ajustes.dinero(this, vm.totalDinero(), 2);
        int n = vm.totalArticulos();
        new AlertDialog.Builder(this)
                .setTitle("Cobrar venta")
                .setMessage((n == 1 ? "1 artículo" : n + " artículos") + " · Total " + total)
                .setPositiveButton("Cobrar", (d, w) -> vm.cobrar(new InventarioRepository.Resultado() {
                    @Override
                    public void onExito() {
                        vm.vaciar();
                        Toast.makeText(VentaActivity.this, "Venta registrada · " + total,
                                Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onError(String mensaje) {
                        Toast.makeText(VentaActivity.this, mensaje, Toast.LENGTH_LONG).show();
                    }
                }))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** La app es de borde a borde: la barra de cobro sube sobre la barra de gestos y el teclado. */
    private static void ajustarABordes(View barra) {
        int base = barra.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(barra, (v, insets) -> {
            Insets i = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), base + i.bottom);
            return insets;
        });
    }
}
