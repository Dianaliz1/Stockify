package com.example.stockify;

import android.content.Context;

import androidx.annotation.Nullable;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Locale;

/** Saca el nombre y la inicial del usuario que inició sesión. */
public final class SesionHelper {

    private SesionHelper() {}

    /** Firebase solo está listo si se agregó app/google-services.json al compilar. */
    public static boolean disponible(Context c) {
        return !FirebaseApp.getApps(c).isEmpty();
    }

    /** Usuario con sesión iniciada, o null si no hay sesión o Firebase no está configurado. */
    @Nullable
    public static FirebaseUser usuario(Context c) {
        return disponible(c) ? FirebaseAuth.getInstance().getCurrentUser() : null;
    }

    public static String nombreMostrar(@Nullable FirebaseUser u) {
        if (u == null) return "Usuario";
        String nombre = u.getDisplayName();
        if (nombre != null && !nombre.trim().isEmpty()) return nombre.trim();
        String correo = u.getEmail();
        if (correo != null && correo.contains("@")) return correo.substring(0, correo.indexOf('@'));
        return "Usuario"; // cuenta por teléfono: no trae nombre
    }

    public static String primerNombre(@Nullable FirebaseUser u) {
        return nombreMostrar(u).split(" ")[0];
    }

    public static String inicial(@Nullable FirebaseUser u) {
        String n = nombreMostrar(u);
        return n.isEmpty() ? "U" : n.substring(0, 1).toUpperCase(Locale.getDefault());
    }
}
