package com.example.stockify;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

/** Conecta la barra inferior (view_bottom_nav) en cada pantalla. */
public final class NavegacionHelper {

    private NavegacionHelper() {}

    public static void configurar(Activity a, int itemActivoId) {
        int[] items = {R.id.navInicio, R.id.navInventario, R.id.navMovimientos, R.id.navAjustes};
        for (int id : items) {
            TextView t = a.findViewById(id);
            boolean activo = id == itemActivoId;
            int color = ContextCompat.getColor(a,
                    activo ? R.color.stockify_accent_dark : R.color.stockify_text_muted);
            t.setTextColor(color);
            t.setCompoundDrawableTintList(ColorStateList.valueOf(color));
            t.setTypeface(null, activo ? Typeface.BOLD : Typeface.NORMAL);
        }

        a.findViewById(R.id.navInicio).setOnClickListener(v ->
                ir(a, MainActivity.class, itemActivoId == R.id.navInicio));
        a.findViewById(R.id.navInventario).setOnClickListener(v ->
                ir(a, InventarioActivity.class, itemActivoId == R.id.navInventario));
        a.findViewById(R.id.navMovimientos).setOnClickListener(v ->
                ir(a, MovimientosActivity.class, itemActivoId == R.id.navMovimientos));
        a.findViewById(R.id.navAjustes).setOnClickListener(v -> proximamente(a));

        a.findViewById(R.id.btnAgregarProducto).setOnClickListener(v ->
                a.startActivity(new Intent(a, ProductoFormActivity.class)));
    }

    private static void ir(Activity a, Class<?> destino, boolean yaEstoyAqui) {
        if (yaEstoyAqui) return;
        Intent i = new Intent(a, destino);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        a.startActivity(i);
    }

    private static void proximamente(Activity a) {
        Toast.makeText(a, "Próximamente", Toast.LENGTH_SHORT).show();
    }
}
