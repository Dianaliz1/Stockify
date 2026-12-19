package com.example.stockify;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.stockify.data.InventarioRepository;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

/** Moneda, exportar inventario y movimientos a CSV, y borrar todos los datos. */
public class AjustesActivity extends AppCompatActivity {

    private InventarioRepository repo;
    private TextView tvMoneda, tvTema;
    private boolean exportandoMovimientos;

    /** Abre el selector de "Guardar como" del sistema; no necesita permisos de almacenamiento. */
    private final ActivityResultLauncher<String> crearArchivo = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("text/csv"), this::guardarCsv);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ajustes);

        NavegacionHelper.configurar(this, 0); // Ajustes se abre desde el avatar del inicio
        repo = new InventarioRepository(getApplication());

        tvMoneda = findViewById(R.id.tvMonedaActual);
        tvMoneda.setText(Ajustes.nombreMoneda(this));

        findViewById(R.id.rowMoneda).setOnClickListener(v -> elegirMoneda());

        tvTema = findViewById(R.id.tvTemaActual);
        tvTema.setText(Ajustes.nombreTema(this));
        findViewById(R.id.rowProveedores).setOnClickListener(v ->
                startActivity(new android.content.Intent(this, ProveedoresActivity.class)));
        findViewById(R.id.rowTema).setOnClickListener(v -> elegirTema());
        findViewById(R.id.rowExportarInventario).setOnClickListener(v -> exportar(false));
        findViewById(R.id.rowExportarMovimientos).setOnClickListener(v -> exportar(true));
        findViewById(R.id.rowBorrarTodo).setOnClickListener(v -> confirmarBorrarTodo());

        mostrarCuenta();

        ((TextView) findViewById(R.id.tvVersion)).setText("Stockify · versión " + version());
    }

    /** Nombre, correo o teléfono y foto de la cuenta; "Cerrar sesión" vuelve al login. */
    @Override
    protected void onResume() {
        super.onResume();
        if (SesionHelper.usuario(this) != null) mostrarCuenta(); // por si cambió la foto
    }

    private void mostrarCuenta() {
        FirebaseUser u = SesionHelper.usuario(this);
        if (u == null) return; // sin cuenta (Firebase sin configurar): la sección queda oculta
        findViewById(R.id.seccionCuenta).setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.tvCuentaNombre)).setText(SesionHelper.nombreMostrar(u));
        String detalle = u.getEmail() != null ? u.getEmail()
                : u.getPhoneNumber() != null ? u.getPhoneNumber() : "";
        String negocio = Ajustes.negocio(this);
        if (!negocio.isEmpty()) detalle = detalle.isEmpty() ? negocio : negocio + " · " + detalle;
        ((TextView) findViewById(R.id.tvCuentaDetalle)).setText(detalle);
        TextView inicial = findViewById(R.id.tvCuentaInicial);
        inicial.setText(SesionHelper.inicial(u));
        ImageView img = findViewById(R.id.imgCuenta);
        img.setVisibility(SesionHelper.cargarFoto(this, img, u) ? View.VISIBLE : View.GONE);
        // Tocar la foto abre la pantalla para cambiarla
        findViewById(R.id.frameFotoCuenta).setOnClickListener(v ->
                startActivity(new Intent(this, FotoPerfilActivity.class)));
        TextView tvNube = findViewById(R.id.tvNubeEstado);
        tvNube.setText(NubeSync.estado(this));
        findViewById(R.id.rowNube).setOnClickListener(v -> {
            tvNube.setText("Respaldando…");
            NubeSync.subirAhora(this, () -> tvNube.setText(NubeSync.estado(this)));
            tvNube.postDelayed(() -> tvNube.setText(NubeSync.estado(this)), 17000); // si quedó en espera
        });
        findViewById(R.id.rowCerrarSesion).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("¿Cerrar sesión?")
                .setMessage("Tu inventario se queda guardado en este teléfono.")
                .setPositiveButton("Cerrar sesión", (d, w) -> cerrarSesion())
                .setNegativeButton("Cancelar", null)
                .show());
    }

    private void cerrarSesion() {
        FirebaseAuth.getInstance().signOut();
        // También sale de la cuenta de Google para que pregunte cuál usar la próxima vez
        GoogleSignIn.getClient(this, new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build())
                .signOut()
                .addOnCompleteListener(t -> {
                    Intent i = new Intent(this, LoginActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                });
    }

    private void elegirMoneda() {
        int actual = Math.max(0, Arrays.asList(Ajustes.SIMBOLOS).indexOf(Ajustes.moneda(this)));
        new AlertDialog.Builder(this)
                .setTitle("Moneda")
                .setSingleChoiceItems(Ajustes.NOMBRES, actual, (dialogo, i) -> {
                    Ajustes.setMoneda(this, Ajustes.SIMBOLOS[i]);
                    tvMoneda.setText(Ajustes.NOMBRES[i]);
                    dialogo.dismiss();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void elegirTema() {
        int actual = 0;
        for (int i = 0; i < Ajustes.MODOS_TEMA.length; i++) {
            if (Ajustes.MODOS_TEMA[i] == Ajustes.modoTema(this)) actual = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("Tema")
                .setSingleChoiceItems(Ajustes.NOMBRES_TEMA, actual, (dialogo, i) -> {
                    dialogo.dismiss();
                    tvTema.setText(Ajustes.NOMBRES_TEMA[i]);
                    // Al cambiar el modo, Android vuelve a crear las pantallas abiertas con los nuevos colores.
                    Ajustes.setModoTema(this, Ajustes.MODOS_TEMA[i]);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void exportar(boolean movimientos) {
        exportandoMovimientos = movimientos;
        String hoy = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        crearArchivo.launch("stockify-" + (movimientos ? "movimientos" : "inventario") + "-" + hoy + ".csv");
    }

    private void guardarCsv(Uri destino) {
        if (destino == null) return; // La persona canceló el selector.
        boolean movimientos = exportandoMovimientos;
        repo.exportarCsv(destino, movimientos, new InventarioRepository.Resultado() {
            @Override
            public void onExito() {
                Toast.makeText(AjustesActivity.this,
                        movimientos ? "Movimientos exportados" : "Inventario exportado",
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String mensaje) {
                Toast.makeText(AjustesActivity.this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmarBorrarTodo() {
        new AlertDialog.Builder(this)
                .setTitle("¿Borrar todos los datos?")
                .setMessage("Se eliminarán todos los productos, movimientos, ventas y proveedores. Esta acción no se puede deshacer. "
                        + "Si quieres conservar una copia, primero exporta el inventario y los movimientos.")
                .setPositiveButton("Borrar todo", (d, w) -> repo.borrarTodo(new InventarioRepository.Resultado() {
                    @Override
                    public void onExito() {
                        Toast.makeText(AjustesActivity.this, "Datos borrados", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String mensaje) {
                        Toast.makeText(AjustesActivity.this, mensaje, Toast.LENGTH_LONG).show();
                    }
                }))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private String version() {
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return v == null ? "" : v;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }
}
