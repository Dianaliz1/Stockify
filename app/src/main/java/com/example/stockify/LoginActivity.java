package com.example.stockify;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;

public class LoginActivity extends AppCompatActivity {

    private boolean configurado;
    private FirebaseAuth auth;
    private GoogleSignInClient googleClient;

    private EditText etEmail, etPassword;
    private TextView tvError;

    private final ActivityResultLauncher<Intent> googleLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                try {
                    GoogleSignInAccount cuenta = GoogleSignIn
                            .getSignedInAccountFromIntent(result.getData())
                            .getResult(ApiException.class);
                    iniciarCon(GoogleAuthProvider.getCredential(cuenta.getIdToken(), null));
                } catch (ApiException e) {
                    mostrarError("No se pudo iniciar con Google");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        NavegacionHelper.iconosDeEstadoSegunTema(this);

        configurado = SesionHelper.disponible(this);
        if (configurado) {
            auth = FirebaseAuth.getInstance();
            // default_web_client_id lo genera el plugin de Firebase a partir de google-services.json
            int idRes = getResources().getIdentifier("default_web_client_id", "string", getPackageName());
            GoogleSignInOptions.Builder opciones = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail();
            if (idRes != 0) opciones.requestIdToken(getString(idRes));
            googleClient = GoogleSignIn.getClient(this, opciones.build());
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        tvError = findViewById(R.id.tvErrorLogin);

        findViewById(R.id.btnGoogle).setOnClickListener(v -> {
            if (configurado) googleLauncher.launch(googleClient.getSignInIntent()); else avisarSinFirebase();
        });
        findViewById(R.id.btnEntrar).setOnClickListener(v -> {
            if (configurado) entrarConCorreo(); else avisarSinFirebase();
        });
        findViewById(R.id.btnCrearCuenta).setOnClickListener(v ->
                startActivity(new Intent(this, RegistroActivity.class)));
        findViewById(R.id.btnOlvide).setOnClickListener(v -> {
            if (configurado) restablecerContrasena(); else avisarSinFirebase();
        });
        findViewById(R.id.btnTelefono).setOnClickListener(v -> {
            if (configurado) TelefonoDialog.mostrar(this, u -> irAMain()); else avisarSinFirebase();
        });

        // Mientras Firebase no esté configurado se puede seguir usando la app sin cuenta.
        View sinCuenta = findViewById(R.id.btnSinCuenta);
        sinCuenta.setVisibility(configurado ? View.GONE : View.VISIBLE);
        sinCuenta.setOnClickListener(v -> irAMain());
        if (!configurado) avisarSinFirebase();
    }

    /** Manda un correo para elegir una contraseña nueva a la dirección escrita arriba. */
    private void restablecerContrasena() {
        String correo = etEmail.getText().toString().trim();
        if (correo.isEmpty()) {
            etEmail.setError("Escribe tu correo y vuelve a tocar aquí");
            etEmail.requestFocus();
            return;
        }
        auth.sendPasswordResetEmail(correo)
                .addOnSuccessListener(r -> mostrarMensaje(
                        "Te enviamos un correo para restablecer tu contraseña.", false))
                .addOnFailureListener(e -> mostrarError(e.getMessage()));
    }

    private void avisarSinFirebase() {
        mostrarError("Firebase aún no está configurado: falta el archivo app/google-services.json.");
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Si la sesión ya estaba guardada, entra directo.
        if (configurado && auth.getCurrentUser() != null) irAMain();
    }

    private void entrarConCorreo() {
        String correo = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString();
        if (correo.isEmpty()) {
            etEmail.setError("Escribe tu correo");
            return;
        }
        if (pass.length() < 6) {
            etPassword.setError("Mínimo 6 caracteres");
            return;
        }
        auth.signInWithEmailAndPassword(correo, pass)
                .addOnSuccessListener(r -> irAMain())
                .addOnFailureListener(e -> mostrarError(e.getMessage()));
    }

    private void iniciarCon(AuthCredential credencial) {
        auth.signInWithCredential(credencial)
                .addOnSuccessListener(r -> irAMain())
                .addOnFailureListener(e -> mostrarError(e.getMessage()));
    }

    private void mostrarError(String mensaje) {
        mostrarMensaje(mensaje, true);
    }

    /** Aviso bajo el formulario: rojo si es un error, turquesa si es informativo. */
    private void mostrarMensaje(String mensaje, boolean error) {
        tvError.setTextColor(getColor(error ? R.color.stockify_danger_dark : R.color.stockify_accent_dark));
        tvError.setText(mensaje);
        tvError.setVisibility(mensaje == null ? View.GONE : View.VISIBLE);
    }

    private void irAMain() {
        SesionHelper.reclamarDatosAnteriores(this);
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
