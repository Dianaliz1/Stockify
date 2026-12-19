package com.example.stockify;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

/**
 * Crear cuenta: nombres, apellidos, nombre del negocio y correo (con contraseña) o teléfono (con código SMS).
 * El nombre queda en el perfil de la cuenta; el negocio se guarda en este teléfono (Ajustes.negocio).
 */
public class RegistroActivity extends AppCompatActivity {

    private boolean configurado;
    private boolean porCorreo = true;
    private EditText etNombres, etApellidos, etNegocio, etCorreo, etPassword;
    private TextView chipCorreo, chipTelefono, tvError, btnCrear;
    private View layoutCorreo, tvAyudaTelefono;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro);
        NavegacionHelper.iconosDeEstadoSegunTema(this);
        configurado = SesionHelper.disponible(this);

        etNombres = findViewById(R.id.etNombres);
        etApellidos = findViewById(R.id.etApellidos);
        etNegocio = findViewById(R.id.etNegocio);
        etCorreo = findViewById(R.id.etCorreo);
        etPassword = findViewById(R.id.etPassword);
        chipCorreo = findViewById(R.id.chipCorreo);
        chipTelefono = findViewById(R.id.chipTelefono);
        tvError = findViewById(R.id.tvErrorRegistro);
        btnCrear = findViewById(R.id.btnCrear);
        layoutCorreo = findViewById(R.id.layoutCorreo);
        tvAyudaTelefono = findViewById(R.id.tvAyudaTelefono);

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
        findViewById(R.id.btnYaTengo).setOnClickListener(v -> finish());
        chipCorreo.setOnClickListener(v -> elegirMedio(true));
        chipTelefono.setOnClickListener(v -> elegirMedio(false));
        btnCrear.setOnClickListener(v -> crear());
        elegirMedio(true);
    }

    private void elegirMedio(boolean correo) {
        porCorreo = correo;
        pintarChip(chipCorreo, correo);
        pintarChip(chipTelefono, !correo);
        layoutCorreo.setVisibility(correo ? View.VISIBLE : View.GONE);
        tvAyudaTelefono.setVisibility(correo ? View.GONE : View.VISIBLE);
        btnCrear.setText(correo ? "Crear cuenta" : "Continuar con mi teléfono");
        mostrar(null, true);
    }

    private void pintarChip(TextView chip, boolean activo) {
        chip.setBackgroundResource(activo ? R.drawable.bg_pill_login_accent : R.drawable.bg_pill_login_outline);
        chip.setTextColor(getColor(activo ? R.color.stockify_on_accent : R.color.stockify_text));
    }

    private void crear() {
        if (!configurado) {
            mostrar("Firebase aún no está configurado: falta el archivo app/google-services.json.", true);
            return;
        }
        String nombres = etNombres.getText().toString().trim();
        String apellidos = etApellidos.getText().toString().trim();
        String negocio = etNegocio.getText().toString().trim();
        if (nombres.isEmpty()) { etNombres.setError("Escribe tus nombres"); etNombres.requestFocus(); return; }
        if (apellidos.isEmpty()) { etApellidos.setError("Escribe tus apellidos"); etApellidos.requestFocus(); return; }
        if (negocio.isEmpty()) { etNegocio.setError("Escribe el nombre de tu negocio"); etNegocio.requestFocus(); return; }
        String nombreCompleto = nombres + " " + apellidos;

        if (!porCorreo) {
            TelefonoDialog.mostrar(this, u -> terminar(u, nombreCompleto, negocio));
            return;
        }
        String correo = etCorreo.getText().toString().trim();
        String pass = etPassword.getText().toString();
        if (correo.isEmpty()) { etCorreo.setError("Escribe tu correo"); etCorreo.requestFocus(); return; }
        if (pass.length() < 6) { etPassword.setError("Mínimo 6 caracteres"); etPassword.requestFocus(); return; }

        mostrar("Creando tu cuenta…", false);
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(correo, pass)
                .addOnSuccessListener(r -> terminar(r.getUser(), nombreCompleto, negocio))
                .addOnFailureListener(e -> mostrar(e.getMessage(), true));
    }

    /** Guarda el nombre en el perfil y el negocio en el teléfono, y sigue con la foto de perfil. */
    private void terminar(FirebaseUser usuario, String nombreCompleto, String negocio) {
        Ajustes.setNegocio(this, negocio);
        Runnable entrar = () -> {
            // Siguiente paso: la foto de perfil (de ahí pasa al inicio)
            Intent i = new Intent(this, FotoPerfilActivity.class);
            i.putExtra(FotoPerfilActivity.EXTRA_ONBOARDING, true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        };
        if (usuario == null) { entrar.run(); return; }
        usuario.updateProfile(new UserProfileChangeRequest.Builder().setDisplayName(nombreCompleto).build())
                .addOnCompleteListener(t -> entrar.run());
    }

    private void mostrar(String texto, boolean error) {
        tvError.setTextColor(getColor(error ? R.color.stockify_danger_dark : R.color.stockify_accent_dark));
        tvError.setText(texto);
        tvError.setVisibility(texto == null ? View.GONE : View.VISIBLE);
    }
}
