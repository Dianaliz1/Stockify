package com.example.stockify;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import androidx.annotation.Nullable;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.stockify.data.AppDatabase;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Respaldo en la nube (Firestore). La base local (Room) sigue siendo la principal: cada cambio se
 * compara con lo último subido y solo se suben las filas nuevas, modificadas o borradas.
 * Al entrar en un teléfono sin datos (y sin respaldo previo en él) se restaura todo desde la nube.
 *
 * Estructura: usuarios/{uid} (negocio, nombre y foto) y usuarios/{uid}/{tabla}/{id} para productos,
 * proveedores, movimientos, ventas y venta_items. Pensado para usar la cuenta en un teléfono a la
 * vez: si dos teléfonos editan lo mismo, gana el último en subir.
 */
public final class NubeSync {

    /** Orden de inserción al restaurar (por las llaves foráneas). */
    private static final String[] TABLAS = {"productos", "proveedores", "movimientos", "ventas", "venta_items"};
    private static final long ESPERA_MS = 3000;

    private static final ExecutorService io = Executors.newSingleThreadExecutor();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static boolean enVuelo;
    private static boolean repetir;
    private static Runnable pendiente;

    private NubeSync() {}

    // ---------------------------------------------------------------- Subir

    /** Sube los cambios poco después del último (así varias ediciones seguidas hacen una sola subida). */
    public static void programar(Context c) {
        Context app = c.getApplicationContext();
        if (SesionHelper.uid(app) == null) return;
        if (pendiente != null) main.removeCallbacks(pendiente);
        pendiente = () -> subirAhora(app, null);
        main.postDelayed(pendiente, ESPERA_MS);
    }

    /** Sube ya los cambios pendientes; alTerminar (opcional) se llama en el hilo principal. */
    public static void subirAhora(Context c, @Nullable Runnable alTerminar) {
        Context app = c.getApplicationContext();
        String uid = SesionHelper.uid(app);
        if (uid == null) { terminar(alTerminar); return; }
        io.execute(() -> {
            synchronized (NubeSync.class) {
                if (enVuelo) { repetir = true; terminar(alTerminar); return; }
                enVuelo = true;
            }
            try {
                subir(app, uid, alTerminar);
            } catch (Exception e) {
                fallo(app, uid, e);
                liberar(app, alTerminar);
            }
        });
    }

    private static void subir(Context app, String uid, @Nullable Runnable alTerminar) throws Exception {
        SupportSQLiteDatabase db = AppDatabase.getInstance(app).getOpenHelper().getWritableDatabase();
        Map<String, Map<String, Map<String, Object>>> actual = leerTablas(db);
        Map<String, Map<String, String>> anterior = leerSnapshot(app, uid);

        FirebaseFirestore fs = FirebaseFirestore.getInstance();
        DocumentReference raiz = fs.collection("usuarios").document(uid);
        List<Object[]> ops = new ArrayList<>(); // {referencia, datos o null para borrar}
        Map<String, Map<String, String>> nuevo = new HashMap<>();
        for (String tabla : TABLAS) {
            Map<String, String> jsonNuevo = new HashMap<>();
            Map<String, String> jsonViejo = anterior.containsKey(tabla) ? anterior.get(tabla) : new HashMap<>();
            for (Map.Entry<String, Map<String, Object>> e : actual.get(tabla).entrySet()) {
                String json = new JSONObject(e.getValue()).toString();
                jsonNuevo.put(e.getKey(), json);
                if (!json.equals(jsonViejo.get(e.getKey()))) {
                    ops.add(new Object[]{raiz.collection(tabla).document(e.getKey()), e.getValue()});
                }
            }
            for (String id : jsonViejo.keySet()) {
                if (!jsonNuevo.containsKey(id)) ops.add(new Object[]{raiz.collection(tabla).document(id), null});
            }
            nuevo.put(tabla, jsonNuevo);
        }
        Map<String, Object> perfil = perfilActual(app);
        String hashPerfil = String.valueOf(new JSONObject(perfil).toString().hashCode());
        SharedPreferences p = prefs(app);
        boolean subirPerfil = !hashPerfil.equals(p.getString("perfil_" + uid, ""));

        if (ops.isEmpty() && !subirPerfil) {
            exito(app, uid);
            liberar(app, alTerminar);
            return;
        }

        // Firestore reintenta sin avisar si no hay internet o falta activarlo: se anota cuándo empezó.
        if (p.getLong("inicio_" + uid, 0) == 0) p.edit().putLong("inicio_" + uid, System.currentTimeMillis()).apply();
        List<com.google.android.gms.tasks.Task<Void>> tareas = new ArrayList<>();
        WriteBatch lote = fs.batch();
        int n = 0;
        for (Object[] op : ops) {
            DocumentReference ref = (DocumentReference) op[0];
            if (op[1] == null) lote.delete(ref); else lote.set(ref, op[1]);
            if (++n == 400) { tareas.add(lote.commit()); lote = fs.batch(); n = 0; }
        }
        if (subirPerfil) {
            lote.set(raiz, perfil, com.google.firebase.firestore.SetOptions.merge());
            n++;
        }
        if (n > 0) tareas.add(lote.commit());

        // Sin internet las tareas quedan en espera y se completan al reconectar.
        Tasks.whenAllComplete(tareas).addOnCompleteListener(io, t -> {
            boolean ok = true;
            Exception causa = null;
            for (com.google.android.gms.tasks.Task<Void> x : tareas) {
                if (!x.isSuccessful()) { ok = false; causa = x.getException(); }
            }
            if (ok) {
                guardarSnapshot(app, uid, nuevo);
                p.edit().putString("perfil_" + uid, hashPerfil).apply();
                exito(app, uid);
            } else {
                fallo(app, uid, causa == null ? new Exception("No se pudo subir") : causa);
            }
            liberar(app, alTerminar);
        });
    }

    private static void liberar(Context app, @Nullable Runnable alTerminar) {
        boolean otraVez;
        synchronized (NubeSync.class) {
            enVuelo = false;
            otraVez = repetir;
            repetir = false;
        }
        terminar(alTerminar);
        if (otraVez) programar(app);
    }

    // ------------------------------------------------------------ Restaurar

    /**
     * Si esta cuenta aún no se ha respaldado desde este teléfono y no tiene datos aquí, baja todo de la
     * nube. alTerminar se llama en el hilo principal (true si se restauró algo).
     */
    public static void restaurarSiVacio(Context c, @Nullable java.util.function.Consumer<Boolean> alTerminar) {
        Context app = c.getApplicationContext();
        String uid = SesionHelper.uid(app);
        if (uid == null) { main.post(() -> { if (alTerminar != null) alTerminar.accept(false); }); return; }
        io.execute(() -> {
            boolean restaurado = false;
            try {
                AppDatabase room = AppDatabase.getInstance(app);
                SupportSQLiteDatabase db = room.getOpenHelper().getWritableDatabase();
                boolean sinRespaldoLocal = !archivoSnapshot(app, uid).exists();
                if (sinRespaldoLocal && estaVacia(db)) {
                    restaurado = bajar(app, uid, db);
                    if (restaurado) room.getInvalidationTracker().refreshVersionsAsync();
                }
            } catch (Exception e) {
                fallo(app, uid, e);
            }
            boolean r = restaurado;
            main.post(() -> {
                if (alTerminar != null) alTerminar.accept(r);
                programar(app);
            });
        });
    }

    private static boolean bajar(Context app, String uid, SupportSQLiteDatabase db) throws Exception {
        FirebaseFirestore fs = FirebaseFirestore.getInstance();
        DocumentReference raiz = fs.collection("usuarios").document(uid);
        Map<String, List<Map<String, Object>>> datos = new HashMap<>();
        boolean hayDatos = false;
        for (String tabla : TABLAS) {
            QuerySnapshot q = Tasks.await(raiz.collection(tabla).get(), 20, TimeUnit.SECONDS);
            List<Map<String, Object>> filas = new ArrayList<>();
            for (QueryDocumentSnapshot d : q) filas.add(d.getData());
            datos.put(tabla, filas);
            if (!filas.isEmpty()) hayDatos = true;
        }
        DocumentSnapshot perfil = Tasks.await(raiz.get(), 20, TimeUnit.SECONDS);
        if (!hayDatos && !perfil.exists()) return false;

        db.beginTransaction();
        try {
            for (String tabla : TABLAS) {
                for (Map<String, Object> fila : datos.get(tabla)) {
                    ContentValues cv = new ContentValues();
                    for (Map.Entry<String, Object> e : fila.entrySet()) {
                        Object v = e.getValue();
                        if (v == null) cv.putNull(e.getKey());
                        else if (v instanceof Long || v instanceof Integer) cv.put(e.getKey(), ((Number) v).longValue());
                        else if (v instanceof Number) cv.put(e.getKey(), ((Number) v).doubleValue());
                        else cv.put(e.getKey(), String.valueOf(v));
                    }
                    db.insert(tabla, SQLiteDatabase.CONFLICT_REPLACE, cv);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        // Lo restaurado ya está en la nube: el siguiente "subir" no debe volver a mandarlo.
        Map<String, Map<String, String>> snap = new HashMap<>();
        Map<String, Map<String, Map<String, Object>>> leidas = leerTablas(db);
        for (String tabla : TABLAS) {
            Map<String, String> m = new HashMap<>();
            for (Map.Entry<String, Map<String, Object>> e : leidas.get(tabla).entrySet()) {
                m.put(e.getKey(), new JSONObject(e.getValue()).toString());
            }
            snap.put(tabla, m);
        }
        guardarSnapshot(app, uid, snap);

        if (perfil.exists()) {
            String negocio = perfil.getString("negocio");
            if (negocio != null && !negocio.isEmpty()) Ajustes.setNegocio(app, negocio);
            String foto = perfil.getString("foto");
            if (foto != null && !foto.isEmpty()) {
                SesionHelper.guardarFotoBytes(app, Base64.decode(foto, Base64.DEFAULT));
            }
        }
        exito(app, uid);
        return true;
    }

    private static boolean estaVacia(SupportSQLiteDatabase db) {
        for (String tabla : TABLAS) {
            try (Cursor c = db.query("SELECT COUNT(*) FROM " + tabla)) {
                if (c.moveToFirst() && c.getLong(0) > 0) return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------- Auxiliares

    private static Map<String, Map<String, Map<String, Object>>> leerTablas(SupportSQLiteDatabase db) {
        Map<String, Map<String, Map<String, Object>>> todo = new HashMap<>();
        for (String tabla : TABLAS) {
            Map<String, Map<String, Object>> filas = new HashMap<>();
            try (Cursor c = db.query("SELECT * FROM " + tabla)) {
                String[] cols = c.getColumnNames();
                int idIdx = c.getColumnIndexOrThrow("id");
                while (c.moveToNext()) {
                    Map<String, Object> fila = new TreeMap<>();
                    for (int i = 0; i < cols.length; i++) {
                        switch (c.getType(i)) {
                            case Cursor.FIELD_TYPE_INTEGER: fila.put(cols[i], c.getLong(i)); break;
                            case Cursor.FIELD_TYPE_FLOAT: fila.put(cols[i], c.getDouble(i)); break;
                            case Cursor.FIELD_TYPE_STRING: fila.put(cols[i], c.getString(i)); break;
                            default: fila.put(cols[i], null);
                        }
                    }
                    filas.put(String.valueOf(c.getLong(idIdx)), fila);
                }
            }
            todo.put(tabla, filas);
        }
        return todo;
    }

    private static Map<String, Object> perfilActual(Context app) {
        Map<String, Object> perfil = new TreeMap<>();
        perfil.put("negocio", Ajustes.negocio(app));
        com.google.firebase.auth.FirebaseUser u = SesionHelper.usuario(app);
        perfil.put("nombre", u == null || u.getDisplayName() == null ? "" : u.getDisplayName());
        File foto = SesionHelper.fotoLocal(app);
        perfil.put("foto", foto == null ? "" : fotoBase64(foto));
        return perfil;
    }

    /** Miniatura de 256 px en base64 (cabe de sobra en un documento de Firestore). */
    private static String fotoBase64(File f) {
        try (FileInputStream in = new FileInputStream(f)) {
            Bitmap b = BitmapFactory.decodeStream(in);
            if (b == null) return "";
            Bitmap peque = Bitmap.createScaledBitmap(b, 256, 256, true);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            peque.compress(Bitmap.CompressFormat.JPEG, 85, out);
            return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return "";
        }
    }

    private static File archivoSnapshot(Context app, String uid) {
        return new File(app.getFilesDir(), "nube_estado_" + uid + ".json");
    }

    private static Map<String, Map<String, String>> leerSnapshot(Context app, String uid) {
        Map<String, Map<String, String>> res = new HashMap<>();
        File f = archivoSnapshot(app, uid);
        if (!f.exists()) return res;
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] bytes = new byte[(int) f.length()];
            int leido = 0;
            while (leido < bytes.length) {
                int r = in.read(bytes, leido, bytes.length - leido);
                if (r < 0) break;
                leido += r;
            }
            JSONObject raiz = new JSONObject(new String(bytes, "UTF-8"));
            for (Iterator<String> it = raiz.keys(); it.hasNext(); ) {
                String tabla = it.next();
                JSONObject o = raiz.getJSONObject(tabla);
                Map<String, String> m = new HashMap<>();
                for (Iterator<String> ids = o.keys(); ids.hasNext(); ) {
                    String id = ids.next();
                    m.put(id, o.getString(id));
                }
                res.put(tabla, m);
            }
        } catch (Exception e) {
            res.clear(); // archivo dañado: se vuelve a comparar contra vacío (re-sube todo)
        }
        return res;
    }

    private static void guardarSnapshot(Context app, String uid, Map<String, Map<String, String>> snap) {
        try {
            JSONObject raiz = new JSONObject();
            for (Map.Entry<String, Map<String, String>> t : snap.entrySet()) {
                raiz.put(t.getKey(), new JSONObject(t.getValue()));
            }
            File tmp = new File(app.getFilesDir(), "nube_estado_" + uid + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(raiz.toString().getBytes("UTF-8"));
            }
            tmp.renameTo(archivoSnapshot(app, uid));
        } catch (Exception ignorada) {
            // si no se pudo guardar, la próxima vez se vuelve a comparar y a subir (es idempotente)
        }
    }

    // ----------------------------------------------------------------- Estado

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("nube", Context.MODE_PRIVATE);
    }

    private static void exito(Context app, String uid) {
        prefs(app).edit().putLong("ok_" + uid, System.currentTimeMillis()).remove("error_" + uid)
                .remove("inicio_" + uid).apply();
    }

    private static void fallo(Context app, String uid, Exception e) {
        prefs(app).edit().putString("error_" + uid, String.valueOf(e.getMessage())).apply();
    }

    /** Texto para Ajustes: cuándo fue la última copia o por qué falló. */
    public static String estado(Context c) {
        String uid = SesionHelper.uid(c);
        if (uid == null) return "";
        SharedPreferences p = prefs(c);
        String error = p.getString("error_" + uid, null);
        if (error != null) {
            if (error.contains("PERMISSION_DENIED") || error.contains("NOT_FOUND")) {
                return "Falta activar Firestore y sus reglas en Firebase";
            }
            return "No se pudo respaldar: " + error;
        }
        long inicio = p.getLong("inicio_" + uid, 0);
        if (inicio != 0 && System.currentTimeMillis() - inicio > 15000) {
            return "Pendiente: revisa tu internet y que Firestore esté activado en Firebase";
        }
        long ok = p.getLong("ok_" + uid, 0);
        if (ok == 0) return "Aún sin respaldar";
        return "Respaldado " + new java.text.SimpleDateFormat("d MMM, HH:mm", new java.util.Locale("es"))
                .format(new java.util.Date(ok));
    }

    private static void terminar(@Nullable Runnable r) {
        if (r != null) main.post(r);
    }
}
