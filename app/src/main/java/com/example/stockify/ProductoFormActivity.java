package com.example.stockify;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.stockify.data.InventarioRepository;
import com.example.stockify.data.Producto;

import java.util.Locale;

/** Sirve para crear un producto (sin extra) o editarlo (con EXTRA_PRODUCTO_ID). */
public class ProductoFormActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCTO_ID = "producto_id";

    private InventarioRepository repo;
    private Producto actual;          // null cuando es un producto nuevo
    private boolean editando;

    private EditText etNombre, etCategoria, etCantidad, etStockMinimo, etPrecio;

    private final InventarioRepository.Resultado alTerminar = new InventarioRepository.Resultado() {
        @Override
        public void onExito() {
            finish();
        }

        @Override
        public void onError(String mensaje) {
            Toast.makeText(ProductoFormActivity.this, mensaje, Toast.LENGTH_LONG).show();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_producto_form);

        repo = new InventarioRepository(getApplication());

        etNombre = findViewById(R.id.etNombre);
        etCategoria = findViewById(R.id.etCategoria);
        etCantidad = findViewById(R.id.etCantidad);
        etStockMinimo = findViewById(R.id.etStockMinimo);
        etPrecio = findViewById(R.id.etPrecio);
        TextView tvTitulo = findViewById(R.id.tvTituloForm);
        View btnEliminar = findViewById(R.id.btnEliminar);

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
        findViewById(R.id.btnGuardar).setOnClickListener(v -> guardar());
        btnEliminar.setOnClickListener(v -> confirmarEliminar());

        long id = getIntent().getLongExtra(EXTRA_PRODUCTO_ID, -1);
        editando = id != -1;

        if (editando) {
            tvTitulo.setText("Editar producto");
            btnEliminar.setVisibility(View.VISIBLE);
            // La cantidad solo cambia con entradas/salidas para que el historial sea coherente.
            etCantidad.setEnabled(false);
            findViewById(R.id.tvAyudaCantidad).setVisibility(View.VISIBLE);

            repo.cargarProducto(id, p -> {
                if (p == null) {
                    finish();
                    return;
                }
                actual = p;
                etNombre.setText(p.nombre);
                etCategoria.setText(p.categoria);
                etCantidad.setText(String.valueOf(p.cantidad));
                etStockMinimo.setText(String.valueOf(p.stockMinimo));
                etPrecio.setText(String.format(Locale.US, "%.2f", p.precio));
            });
        } else {
            etCantidad.setText("0");
        }
    }

    private void guardar() {
        if (editando && actual == null) return; // todavía cargando

        String nombre = etNombre.getText().toString().trim();
        if (nombre.isEmpty()) {
            etNombre.setError("Escribe el nombre del producto");
            etNombre.requestFocus();
            return;
        }
        String categoria = etCategoria.getText().toString().trim();
        int stockMinimo = leerEntero(etStockMinimo);
        double precio = leerDecimal(etPrecio);

        if (editando) {
            actual.nombre = nombre;
            actual.categoria = categoria;
            actual.stockMinimo = stockMinimo;
            actual.precio = precio;
            repo.actualizarProducto(actual, alTerminar);
        } else {
            repo.agregarProducto(
                    new Producto(nombre, categoria, leerEntero(etCantidad), stockMinimo, precio),
                    alTerminar);
        }
    }

    private void confirmarEliminar() {
        if (actual == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Eliminar producto")
                .setMessage("Se borrará \"" + actual.nombre + "\" junto con su historial de movimientos. ¿Continuar?")
                .setPositiveButton("Eliminar", (d, w) -> repo.eliminarProducto(actual, alTerminar))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private int leerEntero(EditText campo) {
        try {
            return Integer.parseInt(campo.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private double leerDecimal(EditText campo) {
        try {
            return Double.parseDouble(campo.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
