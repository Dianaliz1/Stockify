package com.example.stockify;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stockify.data.InventarioRepository;
import com.example.stockify.data.Proveedor;

import java.util.Objects;

/** Lista de proveedores: se agregan, editan y eliminan. Se eligen al registrar una entrada de stock. */
public class ProveedoresActivity extends AppCompatActivity {

    private InventarioRepository repo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_proveedores);
        repo = new InventarioRepository(getApplication());

        TextView tvResumen = findViewById(R.id.tvResumenProv);
        View vacio = findViewById(R.id.tvVacio);

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
        findViewById(R.id.btnNuevoProveedor).setOnClickListener(v -> mostrarDialogo(null));

        View barra = findViewById(R.id.barraNuevo);
        int base = barra.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(barra, (v, insets) -> {
            Insets i = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), base + i.bottom);
            return insets;
        });

        Adaptador adapter = new Adaptador();
        RecyclerView rv = findViewById(R.id.rvProveedores);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        repo.proveedores().observe(this, lista -> {
            adapter.submitList(lista);
            int n = lista == null ? 0 : lista.size();
            tvResumen.setText(n == 1 ? "1 proveedor" : n + " proveedores");
            vacio.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
        });
    }

    /** Alta (proveedor == null) o edición de un proveedor. */
    private void mostrarDialogo(Proveedor proveedor) {
        View vista = LayoutInflater.from(this).inflate(R.layout.dialog_proveedor, null);
        EditText etNombre = vista.findViewById(R.id.etNombreProv);
        EditText etTelefono = vista.findViewById(R.id.etTelefonoProv);
        EditText etNotas = vista.findViewById(R.id.etNotasProv);
        if (proveedor != null) {
            etNombre.setText(proveedor.nombre);
            etTelefono.setText(proveedor.telefono);
            etNotas.setText(proveedor.notas);
        }

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(proveedor == null ? "Nuevo proveedor" : "Editar proveedor")
                .setView(vista)
                .setPositiveButton("Guardar", null)
                .setNegativeButton("Cancelar", null);
        if (proveedor != null) {
            b.setNeutralButton("Eliminar", (d, w) -> confirmarEliminar(proveedor));
        }
        AlertDialog dialogo = b.create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nombre = etNombre.getText().toString().trim();
            if (nombre.isEmpty()) {
                etNombre.setError("Escribe el nombre");
                return;
            }
            String tel = etTelefono.getText().toString().trim();
            String notas = etNotas.getText().toString().trim();
            Proveedor p = proveedor != null ? proveedor : new Proveedor(nombre, null, null);
            p.nombre = nombre;
            p.telefono = tel.isEmpty() ? null : tel;
            p.notas = notas.isEmpty() ? null : notas;
            repo.guardarProveedor(p, resultado("Proveedor guardado"));
            dialogo.dismiss();
        }));
        dialogo.show();
    }

    private void confirmarEliminar(Proveedor proveedor) {
        new AlertDialog.Builder(this)
                .setTitle("¿Eliminar a " + proveedor.nombre + "?")
                .setMessage("Las compras ya registradas se conservan, pero dejarán de mostrar este proveedor.")
                .setPositiveButton("Eliminar", (d, w) ->
                        repo.eliminarProveedor(proveedor, resultado("Proveedor eliminado")))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private InventarioRepository.Resultado resultado(String exito) {
        return new InventarioRepository.Resultado() {
            @Override
            public void onExito() {
                Toast.makeText(ProveedoresActivity.this, exito, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String mensaje) {
                Toast.makeText(ProveedoresActivity.this, mensaje, Toast.LENGTH_LONG).show();
            }
        };
    }

    private class Adaptador extends ListAdapter<Proveedor, Adaptador.VH> {
        Adaptador() {
            super(new DiffUtil.ItemCallback<Proveedor>() {
                @Override
                public boolean areItemsTheSame(@NonNull Proveedor a, @NonNull Proveedor b) {
                    return a.id == b.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull Proveedor a, @NonNull Proveedor b) {
                    return a.nombre.equals(b.nombre) && Objects.equals(a.telefono, b.telefono)
                            && Objects.equals(a.notas, b.notas);
                }
            });
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_proveedor, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Proveedor p = getItem(position);
            h.nombre.setText(p.nombre);
            String detalle = p.telefono != null ? p.telefono : "";
            if (p.notas != null) detalle += (detalle.isEmpty() ? "" : " · ") + p.notas;
            h.detalle.setText(detalle.isEmpty() ? "Sin teléfono ni notas" : detalle);
            h.itemView.setOnClickListener(v -> mostrarDialogo(p));
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView nombre, detalle;

            VH(@NonNull View v) {
                super(v);
                nombre = v.findViewById(R.id.tvNombre);
                detalle = v.findViewById(R.id.tvDetalle);
            }
        }
    }
}
