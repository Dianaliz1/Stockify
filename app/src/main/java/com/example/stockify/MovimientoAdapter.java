package com.example.stockify;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stockify.data.Movimiento;
import com.example.stockify.data.MovimientoConProducto;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MovimientoAdapter extends ListAdapter<MovimientoConProducto, MovimientoAdapter.VH> {

    private static final SimpleDateFormat FORMATO_FECHA =
            new SimpleDateFormat("d MMM yyyy, HH:mm", Locale.forLanguageTag("es"));

    private final boolean mostrarFecha;

    public MovimientoAdapter() {
        this(false);
    }

    /** mostrarFecha: agrega la fecha junto al nombre del producto (historial completo). */
    public MovimientoAdapter(boolean mostrarFecha) {
        super(new DiffUtil.ItemCallback<MovimientoConProducto>() {
            @Override
            public boolean areItemsTheSame(@NonNull MovimientoConProducto a, @NonNull MovimientoConProducto b) {
                return a.id == b.id;
            }

            @Override
            public boolean areContentsTheSame(@NonNull MovimientoConProducto a, @NonNull MovimientoConProducto b) {
                return a.cantidad == b.cantidad && a.fecha == b.fecha && a.tipo.equals(b.tipo)
                        && a.nombreProducto.equals(b.nombreProducto);
            }
        });
        this.mostrarFecha = mostrarFecha;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_movimiento, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        MovimientoConProducto m = getItem(position);
        Context ctx = h.itemView.getContext();
        boolean entrada = Movimiento.TIPO_ENTRADA.equals(m.tipo);

        int color = ContextCompat.getColor(ctx,
                entrada ? R.color.stockify_accent_dark : R.color.stockify_warning_dark);
        int fondo = ContextCompat.getColor(ctx,
                entrada ? R.color.stockify_accent_soft : R.color.stockify_warning_soft);

        h.divider.setVisibility(position == 0 ? View.GONE : View.VISIBLE);
        h.icono.setImageResource(entrada ? R.drawable.ic_arrow_up : R.drawable.ic_arrow_down);
        h.icono.setImageTintList(ColorStateList.valueOf(color));
        h.icono.setBackgroundTintList(ColorStateList.valueOf(fondo));
        h.titulo.setText(entrada ? "Entrada de productos" : "Salida de productos");
        h.subtitulo.setText(mostrarFecha
                ? m.nombreProducto + " · " + FORMATO_FECHA.format(new Date(m.fecha))
                : m.nombreProducto);
        h.cantidad.setText((entrada ? "+" : "-") + m.cantidad);
        h.cantidad.setTextColor(color);
    }

    static class VH extends RecyclerView.ViewHolder {
        final View divider;
        final ImageView icono;
        final TextView titulo, subtitulo, cantidad;

        VH(@NonNull View v) {
            super(v);
            divider = v.findViewById(R.id.divider);
            icono = v.findViewById(R.id.ivIcono);
            titulo = v.findViewById(R.id.tvTitulo);
            subtitulo = v.findViewById(R.id.tvSubtitulo);
            cantidad = v.findViewById(R.id.tvCantidad);
        }
    }
}
