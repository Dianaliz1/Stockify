package com.example.stockify;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseUser;

/**
 * Paso de foto de perfil. Después de crear la cuenta (EXTRA_ONBOARDING) lleva al inicio al terminar
 * u omitir; desde Ajustes solo regresa. La foto se guarda en este teléfono (SesionHelper.guardarFoto).
 */
public class FotoPerfilActivity extends AppCompatActivity {

    public static final String EXTRA_ONBOARDING = "onboarding";

    private boolean onboarding;
    private boolean hayFoto;
    private ImageView imgFoto;
    private TextView tvInicial, btnPrincipal, btnSecundario;

    private final ActivityResultLauncher<String> selector = registerForActivityResult(
            new ActivityResultContracts.GetContent(), this::fotoElegida);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_foto_perfil);
        NavegacionHelper.iconosDeEstadoSegunTema(this);
        onboarding = getIntent().getBooleanExtra(EXTRA_ONBOARDING, false);

        imgFoto = findViewById(R.id.imgFoto);
        tvInicial = findViewById(R.id.tvInicialFoto);
        btnPrincipal = findViewById(R.id.btnPrincipalFoto);
        btnSecundario = findViewById(R.id.btnSecundarioFoto);

        FirebaseUser u = SesionHelper.usuario(this);
        tvInicial.setText(SesionHelper.inicial(u));
        if (!onboarding) ((TextView) findViewById(R.id.tvTituloFoto)).setText("Tu foto de perfil");
        findViewById(R.id.btnVolverFoto).setVisibility(onboarding ? View.INVISIBLE : View.VISIBLE);
        findViewById(R.id.btnVolverFoto).setOnClickListener(v -> finish());
        findViewById(R.id.frameFoto).setOnClickListener(v -> selector.launch("image/*"));

        actualizar();
    }

    /** Sin foto: "Elegir foto" / "Omitir". Con foto: "Continuar" / "Cambiar foto". */
    private void actualizar() {
        FirebaseUser u = SesionHelper.usuario(this);
        hayFoto = SesionHelper.cargarFoto(this, imgFoto, u);
        imgFoto.setVisibility(hayFoto ? View.VISIBLE : View.GONE);
        if (hayFoto) {
            btnPrincipal.setText(onboarding ? "Continuar" : "Listo");
            btnPrincipal.setOnClickListener(v -> terminar());
            btnSecundario.setText("Cambiar foto");
            btnSecundario.setOnClickListener(v -> selector.launch("image/*"));
        } else {
            btnPrincipal.setText("Elegir foto");
            btnPrincipal.setOnClickListener(v -> selector.launch("image/*"));
            btnSecundario.setText(onboarding ? "Omitir por ahora" : "Cancelar");
            btnSecundario.setOnClickListener(v -> terminar());
        }
    }

    private void fotoElegida(Uri uri) {
        if (uri == null) return; // cerró el selector sin elegir
        btnPrincipal.setEnabled(false);
        new Thread(() -> {
            boolean ok = SesionHelper.guardarFoto(getApplicationContext(), uri);
            runOnUiThread(() -> {
                btnPrincipal.setEnabled(true);
                if (ok) actualizar();
                else Toast.makeText(this, "No se pudo leer esa imagen", Toast.LENGTH_SHORT).show();
            });
        }).start();
    }

    private void terminar() {
        if (onboarding) {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        }
        finish();
    }
}
