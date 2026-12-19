package com.example.stockify;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.stockify.data.InventarioRepository;

/** Conecta la barra inferior (view_bottom_nav) en cada pantalla. */
public final class NavegacionHelper {

    private NavegacionHelper() {}

    public static void configurar(Activity a, int itemActivoId) {
        int[] items = {R.id.navInicio, R.id.navInventario, R.id.navMovimientos, R.id.navVender};
        for (int id : items) {
            TextView t = a.findViewById(id);
            boolean activo = id == itemActivoId;
            int color = ContextCompat.getColor(a,
                    activo ? R.color.stockify_nav_active : R.color.stockify_nav_inactive);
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
        // Vender abre el punto de venta encima de la pantalla actual (con flecha para volver)
        a.findViewById(R.id.navVender).setOnClickListener(v ->
                a.startActivity(new Intent(a, VentaActivity.class)));

        a.findViewById(R.id.btnAgregarProducto).setOnClickListener(v ->
                a.startActivity(new Intent(a, ProductoFormActivity.class)));

        ajustarABordes(a);
        mostrarContadorBajoStock(a);
    }

    /**
     * La app se dibuja de borde a borde (obligatorio con targetSdk 35+). La barra se sube lo que mida
     * la barra de gestos del sistema para que no la tape, y los íconos del estado van en blanco
     * porque estas pantallas tienen el encabezado oscuro arriba.
     */
    /** Contador ámbar sobre Inventario con los productos en o bajo su mínimo (oculto si son 0). */
    private static void mostrarContadorBajoStock(Activity a) {
        if (!(a instanceof LifecycleOwner)) return;
        TextView badge = a.findViewById(R.id.navBadgeInventario);
        new InventarioRepository(a.getApplication()).totalBajoStock().observe((LifecycleOwner) a, n -> {
            int total = n == null ? 0 : n;
            badge.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
            badge.setText(total > 99 ? "99+" : String.valueOf(total));
        });
    }

    private static void ajustarABordes(Activity a) {
        View nav = a.findViewById(R.id.bottomNav);
        int altoBase = nav.getLayoutParams().height;
        ViewCompat.setOnApplyWindowInsetsListener(nav, (v, insets) -> {
            int abajo = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            v.setPadding(0, 0, 0, abajo);
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            lp.height = altoBase + abajo;
            v.setLayoutParams(lp);
            return insets;
        });
        // El inicio no tiene encabezado de color: sobre el fondo claro los íconos van oscuros.
        if (a instanceof MainActivity) iconosDeEstadoSegunTema(a);
        else iconosDeEstadoClaros(a);
    }

    /** Íconos de la barra de estado en blanco (para pantallas con encabezado oscuro). */
    public static void iconosDeEstadoClaros(Activity a) {
        new WindowInsetsControllerCompat(a.getWindow(), a.getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
    }

    /** Íconos oscuros en tema claro y blancos en modo noche (para pantallas sin encabezado de color). */
    public static void iconosDeEstadoSegunTema(Activity a) {
        int modo = a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        new WindowInsetsControllerCompat(a.getWindow(), a.getWindow().getDecorView())
                .setAppearanceLightStatusBars(modo != Configuration.UI_MODE_NIGHT_YES);
    }

    private static void ir(Activity a, Class<?> destino, boolean yaEstoyAqui) {
        if (yaEstoyAqui) return;
        Intent i = new Intent(a, destino);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        a.startActivity(i);
    }

}
