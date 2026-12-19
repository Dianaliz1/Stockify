package com.example.stockify;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.widget.ImageView;

import androidx.annotation.Nullable;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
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

    /** Id de la cuenta con sesión iniciada, o null (sin cuenta o Firebase sin configurar). */
    @Nullable
    public static String uid(Context c) {
        FirebaseUser u = usuario(c);
        return u == null ? null : u.getUid();
    }

    /** Archivo de la foto de perfil de la cuenta actual (cada cuenta tiene la suya). */
    private static File archivoFoto(Context c) {
        String uid = uid(c);
        return new File(c.getFilesDir(), uid == null ? "foto_perfil.jpg" : "foto_perfil_" + uid + ".jpg");
    }

    /** Foto de perfil elegida en este teléfono para la cuenta actual, o null si no hay. */
    @Nullable
    public static File fotoLocal(Context c) {
        File f = archivoFoto(c);
        return f.exists() ? f : null;
    }

    /**
     * Los datos que ya existían antes de separar por cuenta (inventario, foto y negocio) pasan a la
     * primera cuenta que inicia sesión. Se hace una sola vez; las cuentas nuevas empiezan vacías.
     */
    public static void reclamarDatosAnteriores(Context c) {
        android.content.SharedPreferences p = c.getApplicationContext()
                .getSharedPreferences("ajustes", Context.MODE_PRIVATE);
        String uid = uid(c);
        if (uid == null || p.getBoolean("datos_anteriores_reclamados", false)) return;

        File dbs = c.getDatabasePath("stockify.db").getParentFile();
        for (String sufijo : new String[]{"", "-wal", "-shm", "-journal"}) {
            File viejo = new File(dbs, "stockify.db" + sufijo);
            File nuevo = new File(dbs, "stockify_" + uid + ".db" + sufijo);
            if (viejo.exists() && !nuevo.exists()) viejo.renameTo(nuevo);
        }
        File fotoVieja = new File(c.getFilesDir(), "foto_perfil.jpg");
        File fotoNueva = archivoFoto(c);
        if (fotoVieja.exists() && !fotoNueva.exists()) fotoVieja.renameTo(fotoNueva);
        String negocio = p.getString("negocio", "");
        if (!negocio.isEmpty() && p.getString("negocio_" + uid, "").isEmpty()) {
            p.edit().putString("negocio_" + uid, negocio).remove("negocio").apply();
        }
        p.edit().putBoolean("datos_anteriores_reclamados", true).apply();
    }

    /**
     * Copia la foto elegida a la carpeta de la app, recortada a un cuadrado de 512 px y con la
     * orientación corregida. Hacer en un hilo aparte. Devuelve false si no se pudo leer.
     */
    public static boolean guardarFoto(Context c, Uri origen) {
        try {
            int rotacion = 0;
            try (InputStream in = c.getContentResolver().openInputStream(origen)) {
                int o = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
                rotacion = o == ExifInterface.ORIENTATION_ROTATE_90 ? 90
                        : o == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                        : o == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            } catch (Exception ignorada) { /* sin datos EXIF: se deja tal cual */ }

            BitmapFactory.Options limites = new BitmapFactory.Options();
            limites.inJustDecodeBounds = true;
            try (InputStream in = c.getContentResolver().openInputStream(origen)) {
                BitmapFactory.decodeStream(in, null, limites);
            }
            int lado = Math.min(limites.outWidth, limites.outHeight);
            BitmapFactory.Options op = new BitmapFactory.Options();
            op.inSampleSize = Math.max(1, lado / 1024);
            Bitmap b;
            try (InputStream in = c.getContentResolver().openInputStream(origen)) {
                b = BitmapFactory.decodeStream(in, null, op);
            }
            if (b == null) return false;
            Matrix m = new Matrix();
            m.postRotate(rotacion);
            b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            int s = Math.min(b.getWidth(), b.getHeight());
            b = Bitmap.createBitmap(b, (b.getWidth() - s) / 2, (b.getHeight() - s) / 2, s, s);
            b = Bitmap.createScaledBitmap(b, 512, 512, true);
            try (FileOutputStream out = new FileOutputStream(archivoFoto(c))) {
                b.compress(Bitmap.CompressFormat.JPEG, 90, out);
            }
            NubeSync.programar(c);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Guarda una foto ya procesada (por ejemplo, la que se baja de la nube). */
    public static void guardarFotoBytes(Context c, byte[] jpeg) {
        try (FileOutputStream out = new FileOutputStream(archivoFoto(c))) {
            out.write(jpeg);
        } catch (Exception ignorada) {
            // sin foto: se muestra la inicial
        }
    }

    /**
     * Pinta en un círculo la foto elegida en el teléfono o, si no hay, la de la cuenta (Google).
     * Devuelve false cuando no hay ninguna y hay que mostrar la inicial.
     */
    public static boolean cargarFoto(Context c, ImageView destino, @Nullable FirebaseUser u) {
        File local = fotoLocal(c);
        if (local != null) {
            Glide.with(c).load(local).signature(new ObjectKey(local.lastModified())).circleCrop().into(destino);
            return true;
        }
        if (u != null && u.getPhotoUrl() != null) {
            Glide.with(c).load(u.getPhotoUrl()).circleCrop().into(destino);
            return true;
        }
        return false;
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
