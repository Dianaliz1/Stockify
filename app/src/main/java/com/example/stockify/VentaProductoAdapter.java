package com.example.stockify;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stockify.data.Producto;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/** Lista del punto de venta: cada producto con su control de cantidad (− y +). */
public class VentaProductoAdapter extends ListAdapter<Producto, VentaProductoAdapter.VH> {

    public interface Cambio {
        void onMas(Producto producto);

        void onMenos(Producto producto);
    }

    private final Cambio cambio;
    private Map<Long, Integer> cantidades = Collections.emptyMap();

    public VentaProductoAdapter(Cambio cambio) {
        super(new DiffUtil.ItemCallback<Producto>() {
            @Override
            public boolean areItemsTheSame(@NonNull Producto a, @NonNull Producto b) {
                return a.id == b.id;
            }

            @Override
            public boolean areContentsTheSame(@NonNull Producto a, @NonNull Producto b) {
                return a.nombre.equals(b.nombre)
                        && Objects.equals(a.categoria, b.categoria)
                        && a.cantidad == b.cantidad
                        && a.precio == b.precio;
            }
        });
        this.cambio = cambio;
    }

    /** Actualiza las cantidades del carrito y vuelve a pintar las filas. */
    public void setCantidades(Map<Long, Integer> cantidades) {
        this.cantidades = cantidades;
        notifyItemRangeChanged(0, getItemCount());
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_venta_producto, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Producto p = getItem(position);
        Context ctx = h.itemView.getContext();
        Integer enCarrito = cantidades.get(p.id);
        int n = enCarrito == null ? 0 : enCarrito;

        h.nombre.setText(p.nombre);
        String precio = Ajustes.dinero(ctx, p.precio, 2);
        h.detalle.setText(p.cantidad > 0 ? "Disponible: " + p.cantidad + " · " + precio
                : "Sin stock · " + precio);
        h.cantidad.setText(String.valueOf(n));

        activar(h.menos, n > 0);
        activar(h.mas, n < p.cantidad);
        h.menos.setOnClickListener(v -> cambio.onMenos(p));
        h.mas.setOnClickListener(v -> cambio.onMas(p));
    }

    private static void activar(View v, boolean activo) {
        v.setEnabled(activo);
        v.setAlpha(activo ? 1f : 0.4f);
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView nombre, detalle, cantidad, menos, mas;

        VH(@NonNull View v) {
            super(v);
            nombre = v.findViewById(R.id.tvNombre);
            detalle = v.findViewById(R.id.tvDetalle);
            cantidad = v.findViewById(R.id.tvCantidad);
            menos = v.findViewById(R.id.btnMenos);
            mas = v.findViewById(R.id.btnMas);
        }
    }
}
