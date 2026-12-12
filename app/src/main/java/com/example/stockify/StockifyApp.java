package com.example.stockify;

import android.app.Application;

/** Punto de arranque de la app: aplica el tema (claro, oscuro o del sistema) antes de abrir pantallas. */
public class StockifyApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Ajustes.aplicarTemaGuardado(this);
    }
}
