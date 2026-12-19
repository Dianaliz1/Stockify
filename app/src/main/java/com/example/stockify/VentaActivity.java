package com.example.stockify;

import android.content.Intent;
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

    /** Texto con el que se abre la búsqueda (por ejemplo, el producto de la ficha). */
    public static final String EXTRA_BUSCAR = "buscar";

    private VentaViewModel vm;
    private InventarioRepository repo;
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

        String inicial = getIntent().getStringExtra(EXTRA_BUSCAR);
        if (inicial != null) etBuscar.setText(inicial);

        findViewById(R.id.btnCobrar).setOnClickListener(v -> confirmarCobro());
        repo = new InventarioRepository(getApplication());
        findViewById(R.id.btnEscanearVenta).setOnClickListener(v -> EscanerHelper.escanear(this, this::codigoLeido));
    }

    /** Producto escaneado: se agrega a la venta; si el código no existe, se ofrece crearlo. */
    private void codigoLeido(String codigo) {
        repo.cargarPorCodigo(codigo, p -> {
            if (p == null) {
                new AlertDialog.Builder(this)
                        .setTitle("Código no registrado")
                        .setMessage("No hay ningún producto con el código " + codigo + ". ¿Quieres crearlo?")
                        .setPositiveButton("Crear producto", (d, w) -> {
                            Intent i = new Intent(this, ProductoFormActivity.class);
                            i.putExtra(ProductoFormActivity.EXTRA_CODIGO, codigo);
                            startActivity(i);
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
                return;
            }
            if (p.cantidad <= 0) {
                Toast.makeText(this, p.nombre + " no tiene stock", Toast.LENGTH_LONG).show();
                return;
            }
            ((EditText) findViewById(R.id.etBuscar)).setText(""); // que se vea en la lista
            vm.sumar(p);
            Toast.makeText(this, p.nombre + " agregado", Toast.LENGTH_SHORT).show();
        });
    }

    private void mostrarResumen() {
        int n = vm.totalArticulos();
        tvArticulos.setText(n == 1 ? "1 artículo" : n + " artículos");
        tvTotal.setText(Ajustes.dinero(this, vm.totalDinero(), 2));
    }

    /** Modal de cobro: permite aplicar un descuento por porcentaje o por monto antes de cobrar. */
    private void confirmarCobro() {
        if (vm.totalArticulos() == 0) {
            Toast.makeText(this, "Agrega productos para cobrar", Toast.LENGTH_SHORT).show();
            return;
        }
        double subtotal = vm.totalDinero();
        int n = vm.totalArticulos();

        View vista = getLayoutInflater().inflate(R.layout.dialog_cobro, null);
        TextView tvSubtotal = vista.findViewById(R.id.tvCobroSubtotal);
        TextView chipPorc = vista.findViewById(R.id.chipDescPorcentaje);
        TextView chipMonto = vista.findViewById(R.id.chipDescMonto);
        EditText etDesc = vista.findViewById(R.id.etDescuento);
        TextView tvDesc = vista.findViewById(R.id.tvCobroDescuento);
        TextView tvTotal = vista.findViewById(R.id.tvCobroTotal);
        tvSubtotal.setText((n == 1 ? "1 artículo" : n + " artículos") + " · Subtotal "
                + Ajustes.dinero(this, subtotal, 2));

        boolean[] porPorcentaje = {true};
        Runnable actualizar = () -> {
            double desc = descuentoEscrito(etDesc, porPorcentaje[0], subtotal);
            tvDesc.setText(desc > 0 ? "Descuento: -" + Ajustes.dinero(this, desc, 2) : "");
            tvTotal.setText(Ajustes.dinero(this, Math.max(subtotal - desc, 0), 2));
        };
        Runnable estilos = () -> {
            estilizarChip(chipPorc, porPorcentaje[0]);
            estilizarChip(chipMonto, !porPorcentaje[0]);
            etDesc.setHint(porPorcentaje[0] ? "Ej. 10 (%)" : "Ej. 5.00");
            etDesc.setError(null);
            actualizar.run();
        };
        chipPorc.setOnClickListener(v -> { porPorcentaje[0] = true; etDesc.setText(""); estilos.run(); });
        chipMonto.setOnClickListener(v -> { porPorcentaje[0] = false; etDesc.setText(""); estilos.run(); });
        etDesc.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }

            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                actualizar.run();
            }
        });
        estilos.run();

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle("Cobrar venta")
                .setView(vista)
                .setPositiveButton("Cobrar", null)
                .setNegativeButton("Cancelar", null)
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            double escrito = leer(etDesc);
            double limite = porPorcentaje[0] ? 100 : subtotal;
            if (escrito > limite) {
                etDesc.setError(porPorcentaje[0] ? "No puede pasar de 100%" : "No puede ser mayor al subtotal");
                return;
            }
            double desc = descuentoEscrito(etDesc, porPorcentaje[0], subtotal);
            double total = subtotal - desc;
            dialogo.dismiss();
            vm.cobrar(desc, new InventarioRepository.Resultado() {
                @Override
                public void onExito() {
                    vm.vaciar();
                    Toast.makeText(VentaActivity.this, "Venta registrada · "
                            + Ajustes.dinero(VentaActivity.this, total, 2), Toast.LENGTH_LONG).show();
                }

                @Override
                public void onError(String mensaje) {
                    Toast.makeText(VentaActivity.this, mensaje, Toast.LENGTH_LONG).show();
                }
            });
        }));
        dialogo.show();
    }

    private static double leer(EditText et) {
        try {
            return Double.parseDouble(et.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Descuento en dinero, ya acotado entre 0 y el subtotal y redondeado a centavos. */
    private static double descuentoEscrito(EditText et, boolean porcentaje, double subtotal) {
        double v = Math.max(leer(et), 0);
        double desc = porcentaje ? subtotal * Math.min(v, 100) / 100 : Math.min(v, subtotal);
        return Math.round(desc * 100) / 100.0;
    }

    private void estilizarChip(TextView chip, boolean activo) {
        chip.setBackgroundResource(activo ? R.drawable.bg_filtro_on : R.drawable.bg_filtro_off);
        chip.setTextColor(getColor(activo ? R.color.stockify_on_primary : R.color.stockify_text_muted));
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
