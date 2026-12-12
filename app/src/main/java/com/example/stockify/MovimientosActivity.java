package com.example.stockify;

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

import com.example.stockify.data.Movimiento;
import com.example.stockify.data.MovimientoConProducto;

/** Historial completo de entradas y salidas, con búsqueda por producto y filtro por tipo. */
public class MovimientosActivity extends AppCompatActivity {

    private TextView chipTodos, chipEntradas, chipSalidas;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movimientos);

        NavegacionHelper.configurar(this, R.id.navMovimientos);

        MovimientosViewModel vm = new ViewModelProvider(this).get(MovimientosViewModel.class);

        TextView tvResumen = findViewById(R.id.tvResumenMov);
        View vacio = findViewById(R.id.tvVacioMov);
        View tarjeta = findViewById(R.id.cardMovimientos);
        EditText etBuscar = findViewById(R.id.etBuscarMov);
        chipTodos = findViewById(R.id.chipMovTodos);
        chipEntradas = findViewById(R.id.chipMovEntradas);
        chipSalidas = findViewById(R.id.chipMovSalidas);

        MovimientoAdapter adapter = new MovimientoAdapter(true);
        RecyclerView rv = findViewById(R.id.rvTodosMovimientos);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        vm.getMovimientos().observe(this, lista -> {
            adapter.submitList(lista);
            int total = 0, entradas = 0;
            if (lista != null) {
                total = lista.size();
                for (MovimientoConProducto m : lista) {
                    if (Movimiento.TIPO_ENTRADA.equals(m.tipo)) entradas++;
                }
            }
            tvResumen.setText((total == 1 ? "1 movimiento" : total + " movimientos")
                    + " · " + entradas + " entradas · " + (total - entradas) + " salidas");
            vacio.setVisibility(total == 0 ? View.VISIBLE : View.GONE);
            tarjeta.setVisibility(total == 0 ? View.GONE : View.VISIBLE);
        });

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }

            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                vm.setTexto(s.toString().trim());
            }
        });

        chipTodos.setOnClickListener(v -> filtrar(vm, ""));
        chipEntradas.setOnClickListener(v -> filtrar(vm, Movimiento.TIPO_ENTRADA));
        chipSalidas.setOnClickListener(v -> filtrar(vm, Movimiento.TIPO_SALIDA));
        marcarFiltro("");
    }

    private void filtrar(MovimientosViewModel vm, String tipo) {
        vm.setTipo(tipo);
        marcarFiltro(tipo);
    }

    private void marcarFiltro(String tipo) {
        estilizarChip(chipTodos, tipo.isEmpty());
        estilizarChip(chipEntradas, Movimiento.TIPO_ENTRADA.equals(tipo));
        estilizarChip(chipSalidas, Movimiento.TIPO_SALIDA.equals(tipo));
    }

    private void estilizarChip(TextView chip, boolean activo) {
        chip.setBackgroundResource(activo ? R.drawable.bg_filtro_on : R.drawable.bg_filtro_off);
        chip.setTextColor(getColor(activo ? R.color.stockify_on_primary : R.color.stockify_text_muted));
    }
}
