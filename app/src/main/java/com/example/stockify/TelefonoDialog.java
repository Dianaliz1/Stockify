package com.example.stockify;

import android.app.Activity;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;

import java.util.concurrent.TimeUnit;

/** Modal para entrar con el teléfono: pide el número, manda el SMS y pide el código que llega. */
final class TelefonoDialog {

    interface Listo {
        void alVerificar(FirebaseUser usuario);
    }

    private final Activity activity;
    private final Listo listo;
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private AlertDialog dialogo;
    private EditText etTelefono, etCodigo;
    private TextView btnEnviar, tvEstado, tvAyuda;
    private View layoutCodigo;
    private String verificationId;
    private PhoneAuthProvider.ForceResendingToken token;

    private TelefonoDialog(Activity activity, Listo listo) {
        this.activity = activity;
        this.listo = listo;
    }

    static void mostrar(Activity activity, Listo listo) {
        new TelefonoDialog(activity, listo).abrir();
    }

    private void abrir() {
        View v = activity.getLayoutInflater().inflate(R.layout.dialog_telefono, null);
        etTelefono = v.findViewById(R.id.etTelefono);
        etCodigo = v.findViewById(R.id.etCodigo);
        btnEnviar = v.findViewById(R.id.btnEnviarCodigo);
        tvEstado = v.findViewById(R.id.tvEstadoTelefono);
        tvAyuda = v.findViewById(R.id.tvAyudaTelefono);
        layoutCodigo = v.findViewById(R.id.layoutCodigo);

        dialogo = new AlertDialog.Builder(activity).setView(v).create();
        btnEnviar.setOnClickListener(x -> enviarCodigo());
        v.findViewById(R.id.btnVerificar).setOnClickListener(x -> verificar());
        v.findViewById(R.id.btnCancelarTelefono).setOnClickListener(x -> dialogo.dismiss());
        dialogo.show();
    }

    private void enviarCodigo() {
        String tel = etTelefono.getText().toString().replace(" ", "").trim();
        if (!tel.startsWith("+") || tel.length() < 10) {
            etTelefono.setError("Incluye la lada del país, por ejemplo +5215512345678");
            return;
        }
        mostrar("Enviando el código…", false);
        PhoneAuthOptions.Builder b = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(tel)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks);
        if (token != null) b.setForceResendingToken(token);
        PhoneAuthProvider.verifyPhoneNumber(b.build());
    }

    private void verificar() {
        if (verificationId == null) return;
        String codigo = etCodigo.getText().toString().trim();
        if (codigo.length() != 6) {
            etCodigo.setError("El código tiene 6 dígitos");
            return;
        }
        entrar(PhoneAuthProvider.getCredential(verificationId, codigo));
    }

    private void entrar(AuthCredential credencial) {
        mostrar("Verificando…", false);
        auth.signInWithCredential(credencial)
                .addOnSuccessListener(r -> {
                    dialogo.dismiss();
                    listo.alVerificar(r.getUser());
                })
                .addOnFailureListener(e -> mostrar("Código incorrecto o vencido. " + e.getMessage(), true));
    }

    private void mostrar(String texto, boolean error) {
        tvEstado.setTextColor(activity.getColor(error ? R.color.stockify_danger_dark : R.color.stockify_accent_dark));
        tvEstado.setText(texto);
        tvEstado.setVisibility(View.VISIBLE);
    }

    private final PhoneAuthProvider.OnVerificationStateChangedCallbacks callbacks =
            new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                @Override
                public void onVerificationCompleted(@NonNull PhoneAuthCredential credencial) {
                    entrar(credencial); // el teléfono pudo leer el SMS solo
                }

                @Override
                public void onVerificationFailed(@NonNull FirebaseException e) {
                    mostrar("No se pudo enviar el código: " + e.getMessage(), true);
                }

                @Override
                public void onCodeSent(@NonNull String id, @NonNull PhoneAuthProvider.ForceResendingToken t) {
                    verificationId = id;
                    token = t;
                    layoutCodigo.setVisibility(View.VISIBLE);
                    tvAyuda.setText("Escribe el código de 6 dígitos que te llegó por SMS.");
                    btnEnviar.setText("Reenviar código");
                    mostrar("Código enviado.", false);
                    etCodigo.requestFocus();
                }
            };
}
