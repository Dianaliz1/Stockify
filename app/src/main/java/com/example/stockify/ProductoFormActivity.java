package com.example.stockify;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.stockify.data.InventarioRepository;
import com.example.stockify.data.Movimiento;
import com.example.stockify.data.Producto;

import java.util.Locale;

/** Sirve para crear un producto (sin extra) o editarlo (con EXTRA_PRODUCTO_ID). */
public class ProductoFormActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCTO_ID = "producto_id";
    /** Código de barras con el que se abre un producto nuevo (viene del escáner de la venta). */
    public static final String EXTRA_CODIGO = "codigo";

    private InventarioRepository repo;
    private Producto actual;          // null cuando es un producto nuevo
    private boolean editando;

    private EditText etCodigo, etNombre, etCategoria, etCantidad, etStockMinimo, etPrecio, etCosto;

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

        etCodigo = findViewById(R.id.etCodigo);
        etNombre = findViewById(R.id.etNombre);
        findViewById(R.id.btnEscanear).setOnClickListener(v -> EscanerHelper.escanear(this, this::codigoLeido));
        etCategoria = findViewById(R.id.etCategoria);
        etCantidad = findViewById(R.id.etCantidad);
        etStockMinimo = findViewById(R.id.etStockMinimo);
        etPrecio = findViewById(R.id.etPrecio);
        etCosto = findViewById(R.id.etCosto);
        TextView tvGanancia = findViewById(R.id.tvGanancia);
        // Ganancia por unidad en vivo: precio de venta menos precio de compra
        android.text.TextWatcher calcularGanancia = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }

            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                double venta = leerDecimal(etPrecio);
                double costo = leerDecimal(etCosto);
                if (venta <= 0 || costo <= 0) {
                    tvGanancia.setVisibility(View.GONE);
                    return;
                }
                double ganancia = venta - costo;
                tvGanancia.setVisibility(View.VISIBLE);
                tvGanancia.setText("Ganancia por unidad: " + Ajustes.dinero(ProductoFormActivity.this, ganancia, 2)
                        + " (" + Math.round(ganancia * 100 / costo) + "% sobre el costo)");
            }
        };
        etPrecio.addTextChangedListener(calcularGanancia);
        etCosto.addTextChangedListener(calcularGanancia);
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
            // La cantidad solo cambia con entradas y ventas para que el historial sea coherente.
            etCantidad.setEnabled(false);
            findViewById(R.id.tvAyudaCantidad).setVisibility(View.VISIBLE);
            findViewById(R.id.filaMovimientos).setVisibility(View.VISIBLE);
            findViewById(R.id.btnEntradaProducto).setOnClickListener(v -> abrirMovimiento(Movimiento.TIPO_ENTRADA));
            findViewById(R.id.btnSalidaProducto).setOnClickListener(v -> venderEste());

            repo.cargarProducto(id, p -> {
                if (p == null) {
                    finish();
                    return;
                }
                actual = p;
                etCodigo.setText(p.codigo);
                etNombre.setText(p.nombre);
                etCategoria.setText(p.categoria);
                etCantidad.setText(String.valueOf(p.cantidad));
                etStockMinimo.setText(String.valueOf(p.stockMinimo));
                etPrecio.setText(String.format(Locale.US, "%.2f", p.precio));
                etCosto.setText(String.format(Locale.US, "%.2f", p.costo));
            });
        } else {
            etCantidad.setText("0");
            String codigo = getIntent().getStringExtra(EXTRA_CODIGO);
            if (codigo != null) {
                etCodigo.setText(codigo);
                etNombre.requestFocus();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Al volver de una entrada o salida, refresca solo la cantidad (sin pisar lo que se esté editando).
        if (actual == null) return;
        repo.cargarProducto(actual.id, p -> {
            if (p == null) {
                finish();
                return;
            }
            actual.cantidad = p.cantidad;
            etCantidad.setText(String.valueOf(p.cantidad));
        });
    }

    private void venderEste() {
        if (actual == null) return; // todavía cargando
        Intent i = new Intent(this, VentaActivity.class);
        i.putExtra(VentaActivity.EXTRA_BUSCAR, actual.nombre);
        startActivity(i);
    }

    private void abrirMovimiento(String tipo) {
        if (actual == null) return; // todavía cargando
        Intent i = new Intent(this, MovimientoFormActivity.class);
        i.putExtra(MovimientoFormActivity.EXTRA_TIPO, tipo);
        i.putExtra(MovimientoFormActivity.EXTRA_PRODUCTO_ID, actual.id);
        startActivity(i);
    }

    /** Pone el código leído; si ya es de otro producto, ofrece abrir ese en lugar de duplicarlo. */
    private void codigoLeido(String codigo) {
        etCodigo.setText(codigo);
        repo.cargarPorCodigo(codigo, p -> {
            if (p != null && (actual == null || p.id != actual.id)) {
                new AlertDialog.Builder(this)
                        .setTitle("Ese código ya existe")
                        .setMessage("Es el código de \"" + p.nombre + "\". ¿Quieres abrir ese producto?")
                        .setPositiveButton("Abrir", (d, w) -> {
                            Intent i = new Intent(this, ProductoFormActivity.class);
                            i.putExtra(EXTRA_PRODUCTO_ID, p.id);
                            startActivity(i);
                            finish();
                        })
                        .setNegativeButton("Cancelar", (d, w) -> etCodigo.setText(actual == null || actual.codigo == null ? "" : actual.codigo))
                        .show();
            } else {
                Toast.makeText(this, "Código leído", Toast.LENGTH_SHORT).show();
                etNombre.requestFocus();
            }
        });
    }

    private void guardar() {
        if (editando && actual == null) return; // todavía cargando
        String codigo = etCodigo.getText().toString().trim();
        if (codigo.isEmpty()) {
            guardarConCodigo(null);
            return;
        }
        // No se permiten dos productos con el mismo código
        repo.cargarPorCodigo(codigo, p -> {
            if (p != null && (actual == null || p.id != actual.id)) {
                etCodigo.setError("Ya lo usa \"" + p.nombre + "\"");
                etCodigo.requestFocus();
            } else {
                guardarConCodigo(codigo);
            }
        });
    }

    private void guardarConCodigo(String codigo) {

        String nombre = etNombre.getText().toString().trim();
        if (nombre.isEmpty()) {
            etNombre.setError("Escribe el nombre del producto");
            etNombre.requestFocus();
            return;
        }
        String categoria = etCategoria.getText().toString().trim();
        int stockMinimo = leerEntero(etStockMinimo);
        double precio = leerDecimal(etPrecio);
        double costo = leerDecimal(etCosto);

        if (editando) {
            actual.nombre = nombre;
            actual.categoria = categoria;
            actual.stockMinimo = stockMinimo;
            actual.precio = precio;
            actual.costo = costo;
            actual.codigo = codigo;
            repo.actualizarProducto(actual, alTerminar);
        } else {
            Producto nuevo = new Producto(nombre, categoria, leerEntero(etCantidad), stockMinimo, precio);
            nuevo.costo = costo;
            nuevo.codigo = codigo;
            repo.agregarProducto(nuevo, alTerminar);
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
