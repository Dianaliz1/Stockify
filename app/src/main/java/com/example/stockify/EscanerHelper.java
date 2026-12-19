package com.example.stockify;

import android.app.Activity;
import android.widget.Toast;

import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

/** Abre el escáner de códigos de barras de Google (usa la cámara) y entrega el código leído. */
final class EscanerHelper {

    interface Lectura {
        void alLeer(String codigo);
    }

    private EscanerHelper() {}

    static void escanear(Activity activity, Lectura lectura) {
        GmsBarcodeScannerOptions opciones = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E, Barcode.FORMAT_CODE_128, Barcode.FORMAT_CODE_39,
                        Barcode.FORMAT_QR_CODE)
                .build();
        GmsBarcodeScanner escaner = GmsBarcodeScanning.getClient(activity, opciones);
        escaner.startScan()
                .addOnSuccessListener(b -> {
                    String valor = b.getRawValue();
                    if (valor != null && !valor.trim().isEmpty()) lectura.alLeer(valor.trim());
                })
                .addOnFailureListener(e -> Toast.makeText(activity,
                        "No se pudo abrir el escáner: " + e.getMessage(), Toast.LENGTH_LONG).show());
        // Si cierran el escáner sin leer nada no se hace nada.
    }
}
