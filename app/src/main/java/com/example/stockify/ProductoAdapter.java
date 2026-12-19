package com.example.stockify;

import android.content.Context;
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

import com.example.stockify.data.Producto;

import java.util.Objects;

public class ProductoAdapter extends ListAdapter<Producto, ProductoAdapter.VH> {

    public interface OnProductoClick {
        void onClick(Producto producto);
    }

    private final OnProductoClick listener;

    public ProductoAdapter(OnProductoClick listener) {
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
                        && a.stockMinimo == b.stockMinimo
                        && a.precio == b.precio;
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_producto, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Producto p = getItem(position);
        Context ctx = h.itemView.getContext();
        boolean bajo = p.cantidad <= p.stockMinimo;

        String categoria = (p.categoria == null || p.categoria.trim().isEmpty())
                ? "Sin categoría" : p.categoria;

        h.nombre.setText(p.nombre);
        h.sub.setText(categoria + " · " + Ajustes.dinero(ctx, p.precio, 2));
        h.cantidad.setText(String.valueOf(p.cantidad));
        h.cantidad.setTextColor(ContextCompat.getColor(ctx,
                bajo ? R.color.stockify_warning_dark : R.color.stockify_text));
        h.badge.setText(bajo ? "Bajo stock" : "En stock");
        h.badge.setBackgroundResource(bajo ? R.drawable.bg_badge_low : R.drawable.bg_badge_ok);
        h.badge.setTextColor(ContextCompat.getColor(ctx,
                bajo ? R.color.stockify_warning_dark : R.color.stockify_accent_dark));

        // Bajo stock: borde e ícono ámbar para que resalte en la lista
        h.itemView.setBackgroundResource(bajo ? R.drawable.bg_card_bajo : R.drawable.bg_card);
        h.icono.setImageResource(bajo ? R.drawable.ic_alert : R.drawable.ic_box);
        h.icono.setBackgroundResource(bajo ? R.drawable.bg_tile_amber : R.drawable.bg_tile_teal);

        h.itemView.setOnClickListener(v -> listener.onClick(p));
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView nombre, sub, cantidad, badge;
        final ImageView icono;

        VH(@NonNull View v) {
            super(v);
            nombre = v.findViewById(R.id.tvNombre);
            sub = v.findViewById(R.id.tvSub);
            cantidad = v.findViewById(R.id.tvCantidad);
            badge = v.findViewById(R.id.tvBadge);
            icono = v.findViewById(R.id.ivIcono);
        }
    }
}
