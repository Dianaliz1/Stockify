package com.example.stockify;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stockify.data.InventarioRepository;
import com.example.stockify.data.Movimiento;
import com.example.stockify.data.Producto;

import java.util.ArrayList;
import java.util.List;

/** Registra una entrada o una salida de stock. Recibe EXTRA_TIPO (y opcionalmente EXTRA_PRODUCTO_ID). */
public class MovimientoFormActivity extends AppCompatActivity {

    public static final String EXTRA_TIPO = "tipo";
    public static final String EXTRA_PRODUCTO_ID = "producto_id";

    private InventarioRepository repo;
    private boolean esSalida;
    private long productoSeleccionadoId = -1;
    private final List<Producto> productos = new ArrayList<>();

    private Spinner spProducto;
    private EditText etCantidad;
    private TextView tvStockActual, tvNuevoStock;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movimiento_form);

        repo = new InventarioRepository(getApplication());
        esSalida = Movimiento.TIPO_SALIDA.equals(getIntent().getStringExtra(EXTRA_TIPO));
        productoSeleccionadoId = getIntent().getLongExtra(EXTRA_PRODUCTO_ID, -1);

        TextView tvTitulo = findViewById(R.id.tvTituloMov);
        TextView btnGuardar = findViewById(R.id.btnGuardarMov);
        spProducto = findViewById(R.id.spProducto);
        etCantidad = findViewById(R.id.etCantidadMov);
        tvStockActual = findViewById(R.id.tvStockActual);
        tvNuevoStock = findViewById(R.id.tvNuevoStock);

        // Aspecto según el tipo: entrada (turquesa) o salida (ámbar)
        tvTitulo.setText(esSalida ? "Salida de stock" : "Entrada de stock");
        btnGuardar.setText(esSalida ? "Registrar salida" : "Registrar entrada");
        btnGuardar.setBackgroundResource(esSalida ? R.drawable.bg_pill_warning : R.drawable.bg_pill_accent);
        btnGuardar.setTextColor(getColor(esSalida ? R.color.stockify_text : R.color.stockify_on_accent));

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
        btnGuardar.setOnClickListener(v -> guardar());

        spProducto.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < productos.size()) {
                    productoSeleccionadoId = productos.get(position).id;
                }
                actualizarResumen();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        etCantidad.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }

            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                actualizarResumen();
            }
        });

        repo.productos().observe(this, lista -> {
            productos.clear();
            if (lista != null) productos.addAll(lista);

            List<String> nombres = new ArrayList<>();
            int indice = 0;
            for (int i = 0; i < productos.size(); i++) {
                nombres.add(productos.get(i).nombre);
                if (productos.get(i).id == productoSeleccionadoId) indice = i;
            }
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_spinner, nombres);
            adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
            spProducto.setAdapter(adapter);
            if (!productos.isEmpty()) spProducto.setSelection(indice);
            actualizarResumen();
        });
    }

    private Producto productoActual() {
        for (Producto p : productos) {
            if (p.id == productoSeleccionadoId) return p;
        }
        return productos.isEmpty() ? null : productos.get(0);
    }

    private int cantidadEscrita() {
        try {
            return Integer.parseInt(etCantidad.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Muestra el stock actual y cómo quedará después del movimiento. */
    private void actualizarResumen() {
        Producto p = productoActual();
        if (p == null) {
            tvStockActual.setText("Aún no hay productos");
            tvNuevoStock.setText("Agrega un producto desde Inventario.");
            return;
        }
        tvStockActual.setText("Stock actual: " + p.cantidad);

        int c = cantidadEscrita();
        if (c <= 0) {
            tvNuevoStock.setText("");
            return;
        }
        int nuevo = esSalida ? p.cantidad - c : p.cantidad + c;
        if (nuevo < 0) {
            tvNuevoStock.setText("Stock insuficiente (disponible: " + p.cantidad + ")");
            tvNuevoStock.setTextColor(getColor(R.color.stockify_danger_dark));
        } else if (nuevo <= p.stockMinimo) {
            tvNuevoStock.setText("Quedará en: " + nuevo + " (bajo stock)");
            tvNuevoStock.setTextColor(getColor(R.color.stockify_warning_dark));
        } else {
            tvNuevoStock.setText("Quedará en: " + nuevo);
            tvNuevoStock.setTextColor(getColor(R.color.stockify_accent_dark));
        }
    }

    private void guardar() {
        Producto p = productoActual();
        if (p == null) {
            Toast.makeText(this, "Primero agrega un producto en Inventario", Toast.LENGTH_LONG).show();
            return;
        }
        int cantidad = cantidadEscrita();
        if (cantidad <= 0) {
            etCantidad.setError("Escribe una cantidad mayor a 0");
            etCantidad.requestFocus();
            return;
        }
        if (esSalida && cantidad > p.cantidad) {
            etCantidad.setError("Solo hay " + p.cantidad + " en stock");
            etCantidad.requestFocus();
            return;
        }

        String tipo = esSalida ? Movimiento.TIPO_SALIDA : Movimiento.TIPO_ENTRADA;
        repo.registrarMovimiento(p.id, tipo, cantidad, new InventarioRepository.Resultado() {
            @Override
            public void onExito() {
                Toast.makeText(MovimientoFormActivity.this,
                        esSalida ? "Salida registrada" : "Entrada registrada", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String mensaje) {
                Toast.makeText(MovimientoFormActivity.this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
    }
}
