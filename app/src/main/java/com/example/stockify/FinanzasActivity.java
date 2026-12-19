package com.example.stockify;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Dinero que entra (ventas) y sale (compras de stock), con balance y ganancia. */
public class FinanzasActivity extends AppCompatActivity {

    private FinanzasViewModel vm;
    private TextView tvBalance, tvIngresos, tvEgresos, tvGanancia, tvPeriodo, chipMes, chipTodo;
    private double ingresos, egresos, ganancia;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_finanzas);
        NavegacionHelper.iconosDeEstadoClaros(this);
        vm = new ViewModelProvider(this).get(FinanzasViewModel.class);

        tvBalance = findViewById(R.id.tvBalance);
        tvIngresos = findViewById(R.id.tvIngresos);
        tvEgresos = findViewById(R.id.tvEgresos);
        tvGanancia = findViewById(R.id.tvGananciaVentas);
        tvPeriodo = findViewById(R.id.tvPeriodo);
        chipMes = findViewById(R.id.chipMes);
        chipTodo = findViewById(R.id.chipTodo);
        View vacio = findViewById(R.id.tvVacio);

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
        chipMes.setOnClickListener(v -> elegirPeriodo(true));
        chipTodo.setOnClickListener(v -> elegirPeriodo(false));
        elegirPeriodo(true);

        Adaptador adapter = new Adaptador();
        RecyclerView rv = findViewById(R.id.rvAsientos);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        vm.getAsientos().observe(this, lista -> {
            adapter.submitList(lista);
            vacio.setVisibility(lista == null || lista.isEmpty() ? View.VISIBLE : View.GONE);
        });
        vm.getIngresos().observe(this, d -> { ingresos = d == null ? 0 : d; mostrarResumen(); });
        vm.getEgresos().observe(this, d -> { egresos = d == null ? 0 : d; mostrarResumen(); });
        vm.getGananciaVentas().observe(this, d -> { ganancia = d == null ? 0 : d; mostrarResumen(); });
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarResumen(); // por si cambió la moneda
    }

    private void elegirPeriodo(boolean mes) {
        vm.setSoloMes(mes);
        estilizar(chipMes, mes);
        estilizar(chipTodo, !mes);
        tvPeriodo.setText(mes ? new SimpleDateFormat("MMMM yyyy", new Locale("es")).format(new Date())
                : "Desde el inicio");
    }

    private void estilizar(TextView chip, boolean activo) {
        chip.setBackgroundResource(activo ? R.drawable.bg_filtro_on : R.drawable.bg_filtro_off);
        chip.setTextColor(getColor(activo ? R.color.stockify_on_primary : R.color.stockify_text_muted));
    }

    private void mostrarResumen() {
        double balance = ingresos - egresos;
        tvBalance.setText((balance < 0 ? "-" : "") + Ajustes.dinero(this, Math.abs(balance), 2));
        tvBalance.setTextColor(getColor(balance < 0 ? R.color.stockify_danger_dark : R.color.stockify_text));
        tvIngresos.setText("+" + Ajustes.dinero(this, ingresos, 2));
        tvEgresos.setText("-" + Ajustes.dinero(this, egresos, 2));
        tvGanancia.setText("Ganancia de las ventas: " + Ajustes.dinero(this, ganancia, 2));
    }

    private class Adaptador extends ListAdapter<FinanzasViewModel.Asiento, Adaptador.VH> {
        private final SimpleDateFormat formato = new SimpleDateFormat("d MMM · HH:mm", new Locale("es"));

        Adaptador() {
            super(new DiffUtil.ItemCallback<FinanzasViewModel.Asiento>() {
                @Override
                public boolean areItemsTheSame(@NonNull FinanzasViewModel.Asiento a, @NonNull FinanzasViewModel.Asiento b) {
                    return a.fecha == b.fecha && a.ingreso == b.ingreso && a.titulo.equals(b.titulo)
                            && a.detalle.equals(b.detalle);
                }

                @Override
                public boolean areContentsTheSame(@NonNull FinanzasViewModel.Asiento a, @NonNull FinanzasViewModel.Asiento b) {
                    return a.monto == b.monto;
                }
            });
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_asiento, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            FinanzasViewModel.Asiento a = getItem(position);
            int color = getColor(a.ingreso ? R.color.stockify_accent_dark : R.color.stockify_warning_dark);
            h.icono.setImageResource(a.ingreso ? R.drawable.ic_cart : R.drawable.ic_box);
            h.icono.setImageTintList(android.content.res.ColorStateList.valueOf(color));
            h.icono.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    getColor(a.ingreso ? R.color.stockify_accent_soft : R.color.stockify_warning_soft)));
            h.titulo.setText(a.titulo);
            h.detalle.setText(formato.format(new Date(a.fecha)) + " · " + a.detalle);
            h.monto.setText((a.ingreso ? "+" : "-") + Ajustes.dinero(FinanzasActivity.this, a.monto, 2));
            h.monto.setTextColor(color);
        }

        class VH extends RecyclerView.ViewHolder {
            final ImageView icono;
            final TextView titulo, detalle, monto;

            VH(@NonNull View v) {
                super(v);
                icono = v.findViewById(R.id.ivIcono);
                titulo = v.findViewById(R.id.tvTitulo);
                detalle = v.findViewById(R.id.tvDetalle);
                monto = v.findViewById(R.id.tvMonto);
            }
        }
    }
}
