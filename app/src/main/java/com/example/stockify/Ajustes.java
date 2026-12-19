package com.example.stockify;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import java.util.Locale;

/** Preferencias de la app (guardadas en SharedPreferences) y formato de dinero según la moneda elegida. */
public final class Ajustes {

    private static final String ARCHIVO = "ajustes";
    private static final String CLAVE_MONEDA = "moneda";

    /** Símbolos disponibles y su nombre para mostrar (mismo orden). */
    public static final String[] SIMBOLOS = {"$", "€", "S/", "Q", "£"};
    public static final String[] NOMBRES = {
            "$ · Peso o dólar", "€ · Euro", "S/ · Sol", "Q · Quetzal", "£ · Libra"};

    private static final String CLAVE_TEMA = "tema";

    /** Opciones de tema, en el mismo orden que NOMBRES_TEMA. */
    public static final int[] MODOS_TEMA = {
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO,
            AppCompatDelegate.MODE_NIGHT_YES};
    public static final String[] NOMBRES_TEMA = {"Igual que el sistema", "Claro", "Oscuro (modo noche)"};

    private Ajustes() {}

    public static int modoTema(Context c) {
        return prefs(c).getInt(CLAVE_TEMA, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public static String nombreTema(Context c) {
        int modo = modoTema(c);
        for (int i = 0; i < MODOS_TEMA.length; i++) {
            if (MODOS_TEMA[i] == modo) return NOMBRES_TEMA[i];
        }
        return NOMBRES_TEMA[0];
    }

    /** Guarda el tema y lo aplica; las pantallas abiertas se vuelven a dibujar solas. */
    public static void setModoTema(Context c, int modo) {
        prefs(c).edit().putInt(CLAVE_TEMA, modo).apply();
        AppCompatDelegate.setDefaultNightMode(modo);
    }

    /** Se llama al iniciar la app (StockifyApp) para aplicar el tema guardado. */
    public static void aplicarTemaGuardado(Context c) {
        AppCompatDelegate.setDefaultNightMode(modoTema(c));
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    /** Cada cuenta guarda su propio negocio; sin cuenta se usa la clave general. */
    private static String claveNegocio(Context c) {
        String uid = SesionHelper.uid(c);
        return uid == null ? "negocio" : "negocio_" + uid;
    }

    /** Nombre de la tienda o negocio que se captura al crear la cuenta (queda en este teléfono). */
    public static String negocio(Context c) {
        return prefs(c).getString(claveNegocio(c), "");
    }

    public static void setNegocio(Context c, String nombre) {
        prefs(c).edit().putString(claveNegocio(c), nombre == null ? "" : nombre.trim()).apply();
        NubeSync.programar(c); // el negocio también se respalda en la nube
    }

    public static String moneda(Context c) {
        return prefs(c).getString(CLAVE_MONEDA, SIMBOLOS[0]);
    }

    public static void setMoneda(Context c, String simbolo) {
        prefs(c).edit().putString(CLAVE_MONEDA, simbolo).apply();
    }

    public static String nombreMoneda(Context c) {
        String actual = moneda(c);
        for (int i = 0; i < SIMBOLOS.length; i++) {
            if (SIMBOLOS[i].equals(actual)) return NOMBRES[i];
        }
        return actual;
    }

    /** Ej. "$45,250" o "S/ 45,250". decimales: 0 para totales, 2 para precios. */
    public static String dinero(Context c, double valor, int decimales) {
        String simbolo = moneda(c);
        String separador = simbolo.length() > 1 ? " " : "";
        return simbolo + separador + String.format(Locale.US, "%,." + decimales + "f", valor);
    }
}
