package com.lavanderiapro;

import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.text.*;
import java.util.*;

public class MainActivity extends Activity {
    static final String[] ESTADOS = {"PENDIENTE", "LISTA", "ENTREGADA", "CANCELADA"};
    Db helper;
    LinearLayout box;
    boolean enInicio;
    String nombre = "", tel = "", detalle = "";
    double total;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        helper = new Db(this);
        inicio();
    }
    @Override public void onBackPressed() {
        if (enInicio) super.onBackPressed(); else inicio();
    }

    void pantalla(String titulo) {
        enInicio = false;
        ScrollView s = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(32, 32, 32, 32);
        s.addView(box);
        s.setBackgroundColor(0xFFF4F6FA);
        setContentView(s);
        texto(titulo).setTextSize(28);
    }
    TextView texto(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextColor(0xFF202534);
        v.setTextSize(18);
        v.setPadding(0, 12, 0, 12);
        box.addView(v);
        return v;
    }
    Button boton(String t, Runnable r) {
        Button v = new Button(this);
        v.setText(t);
        v.setTextSize(20);
        v.setAllCaps(false);
        v.setMinHeight(150);
        v.setOnClickListener(x -> r.run());
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(t.startsWith("Cancelar") || t.startsWith("Borrar") ? 0xFFDF5B63 : 0xFF4778E8);
        g.setCornerRadius(16 * getResources().getDisplayMetrics().density);
        v.setBackground(g);
        v.setTextColor(0xFFFFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 12, 0, 12);
        box.addView(v, lp);
        return v;
    }
    EditText campo(String pista, String valor, int tipo) {
        EditText e = new EditText(this);
        e.setHint(pista);
        e.setText(valor);
        e.setInputType(tipo);
        e.setTextSize(20);
        box.addView(e);
        return e;
    }
    void aviso(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }
    void confirmar(String m, Runnable si) {
        new AlertDialog.Builder(this).setMessage(m)
                .setPositiveButton("Sí", (d, w) -> si.run())
                .setNegativeButton("No", null).show();
    }
    static double num(EditText e) {
        try { return Double.parseDouble(e.getText().toString().trim().replace(',', '.')); }
        catch (NumberFormatException x) { return -1; }
    }
    static double red(double v) { return Math.round(v * 100) / 100.0; }
    static String $(double v) { return String.format(Locale.US, "$%.2f", v); }
    static final int TXT = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS;
    static final int DEC = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
    static final int TEL = InputType.TYPE_CLASS_PHONE;

    void inicio() {
        pantalla("Lavandería Pro");
        enInicio = true;
        boton("➕ Nueva orden", () -> { nombre = tel = detalle = ""; total = 0; nueva(); });
        boton("🧺 Pendientes", () -> lista(0, ""));
        boton("✅ Listas para entregar", () -> lista(1, ""));
        boton("🔍 Buscar / historial", () -> lista(-1, ""));
        boton("💵 Caja de hoy", this::caja);
        boton("⚙️ Precios y ajustes", this::ajustes);
    }

    void nueva() {
        pantalla("Nueva orden");
        EditText n = campo("Nombre del cliente", nombre, TXT);
        EditText t = campo("Teléfono (10 dígitos)", tel, TEL);
        Runnable guardarCliente = () -> {
            nombre = n.getText().toString().trim();
            tel = t.getText().toString().replaceAll("\\D", "");
        };
        texto("Toca un servicio para agregarlo:");
        try (Cursor c = helper.getReadableDatabase().rawQuery("SELECT nombre,kilo,precio FROM precio", null)) {
            while (c.moveToNext()) {
                String s = c.getString(0);
                boolean kilo = c.getInt(1) == 1;
                double p = c.getDouble(2);
                boton(s + "  " + $(p) + (kilo ? " /kg" : " c/u"), () -> {
                    guardarCliente.run();
                    cantidad(s, kilo, p);
                });
            }
        }
        texto(detalle + "TOTAL: " + $(total)).setTextSize(24);
        EditText a = campo("Anticipo (0 si no deja)", "", DEC);
        boton("Quitar servicios", () -> { guardarCliente.run(); detalle = ""; total = 0; nueva(); });
        boton("💾 GUARDAR ORDEN", () -> {
            guardarCliente.run();
            double ant = a.getText().length() == 0 ? 0 : num(a);
            if (nombre.isEmpty() || total <= 0) { aviso("Falta el nombre o un servicio"); return; }
            if (ant < 0 || ant > total) { aviso("Anticipo no válido"); return; }
            ContentValues v = new ContentValues();
            v.put("nombre", nombre);
            v.put("tel", tel);
            v.put("detalle", detalle);
            v.put("total", total);
            v.put("pagado", ant);
            v.put("estado", 0);
            v.put("fecha", System.currentTimeMillis());
            long id = helper.getWritableDatabase().insertOrThrow("orden", null, v);
            pago(ant);
            ver(id);
        });
    }
    void cantidad(String s, boolean kilo, double p) {
        EditText e = new EditText(this);
        e.setInputType(kilo ? DEC : InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(this).setTitle(kilo ? "¿Cuántos kilos?" : "¿Cuántas piezas?").setView(e)
                .setPositiveButton("Agregar", (d, w) -> {
                    double q = num(e);
                    if (q <= 0) { aviso("Cantidad no válida"); return; }
                    double imp = red(q * p);
                    detalle += e.getText() + (kilo ? " kg " : " x ") + s + "  " + $(imp) + "\n";
                    total = red(total + imp);
                    nueva();
                }).setNegativeButton("Cancelar", null).show();
    }
    void pago(double m) {
        if (m != 0) helper.getWritableDatabase().execSQL("INSERT INTO pago VALUES(?,?)",
                new Object[]{m, System.currentTimeMillis()});
    }

    void lista(int estado, String q) {
        pantalla(estado < 0 ? "Historial" : estado == 0 ? "Pendientes" : "Listas");
        EditText b = campo("Nombre, teléfono o folio", q, InputType.TYPE_CLASS_TEXT);
        boton("Buscar", () -> lista(estado, b.getText().toString().trim()));
        String like = "%" + q + "%";
        String sql = "SELECT id,nombre,total-pagado,estado FROM orden WHERE (nombre LIKE ? OR tel LIKE ? OR id=?)"
                + (estado >= 0 ? " AND estado=" + estado : "") + " ORDER BY id DESC LIMIT 100";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{like, like, q})) {
            if (c.getCount() == 0) texto("No hay órdenes.");
            while (c.moveToNext()) {
                long id = c.getLong(0);
                int e = c.getInt(3);
                double debe = e == 3 ? 0 : c.getDouble(2);
                boton("#" + id + "  " + c.getString(1) + "\n" + ESTADOS[e]
                        + (debe > 0 ? " · Debe " + $(debe) : ""), () -> ver(id));
            }
        }
    }

    void ver(long id) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT nombre,tel,detalle,total,pagado,estado,fecha FROM orden WHERE id=" + id, null)) {
            if (!c.moveToFirst()) return;
            String cli = c.getString(0), fono = c.getString(1);
            double tot = c.getDouble(3), pag = c.getDouble(4), debe = red(tot - pag);
            int e = c.getInt(5);
            String ticket = encabezado() + "\nFolio #" + id + "\n"
                    + new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date(c.getLong(6)))
                    + "\nCliente: " + cli + "\n\n" + c.getString(2) + "\nTotal: " + $(tot)
                    + "\nPagado: " + $(pag) + "\nResta: " + $(e == 3 ? 0 : debe) + "\n" + cfg("pie") + "\n";
            pantalla("Orden #" + id);
            texto(ESTADOS[e] + "\n\n" + ticket);
            if (e == 0) boton("✅ Marcar como LISTA", () -> { estado(id, 1); ver(id); });
            if (e < 2) boton("📦 Cobrar y ENTREGAR", () -> confirmar("¿Recibiste " + $(debe) + " y entregas la ropa?", () -> {
                pago(debe);
                helper.getWritableDatabase().execSQL("UPDATE orden SET pagado=total, estado=2 WHERE id=" + id);
                ver(id);
            }));
            boton("🟢 Enviar por WhatsApp", () -> whatsapp(fono,
                    ticket + (e == 1 ? "\n¡Tu ropa ya está lista!" : "")));
            boton("🖨️ Imprimir ticket", () -> imprimir(ticket));
            if (e < 2) boton("Cancelar orden", () -> confirmar("¿Cancelar? Se devuelve " + $(pag), () -> {
                pago(-pag);
                estado(id, 3);
                ver(id);
            }));
            boton("Volver al inicio", this::inicio);
        }
    }
    void estado(long id, int e) {
        helper.getWritableDatabase().execSQL("UPDATE orden SET estado=" + e + " WHERE id=" + id);
    }
    void whatsapp(String fono, String msg) {
        if (fono.length() < 10) { aviso("Esta orden no tiene teléfono válido"); return; }
        if (fono.length() == 10) fono = "52" + fono;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/" + fono + "?text=" + Uri.encode(msg))));
        } catch (ActivityNotFoundException x) { aviso("No se pudo abrir WhatsApp"); }
    }

    SharedPreferences prefs() { return getSharedPreferences("cfg", MODE_PRIVATE); }

    boolean permisoBt() {
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 1);
            aviso("Acepta el permiso y vuelve a tocar el botón");
            return false;
        }
        BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
        if (a == null || !a.isEnabled()) { aviso("Enciende el Bluetooth"); return false; }
        return true;
    }
    void imprimir(String ticket) {
        if (!permisoBt()) return;
        String mac = prefs().getString("mac", "");
        if (mac.isEmpty()) { aviso("Elige la impresora en Ajustes"); return; }
        int ancho = prefs().getInt("ancho", 32);
        String linea = new String(new char[ancho]).replace('\0', '-');
        String plano = Normalizer.normalize(linea + "\n" + ajustar(ticket, ancho) + linea + "\n\n\n\n", Normalizer.Form.NFD)
                .replaceAll("[^\\x00-\\x7F]", "");
        aviso("Imprimiendo...");
        new Thread(() -> {
            try (BluetoothSocket s = BluetoothAdapter.getDefaultAdapter().getRemoteDevice(mac)
                    .createRfcommSocketToServiceRecord(UUID.fromString("00001101-0000-1000-8000-00805F9B34FB"))) {
                s.connect();
                OutputStream o = s.getOutputStream();
                o.write(new byte[]{27, 64});
                for (int i = 0; i < prefs().getInt("copias", 1); i++) o.write(plano.getBytes("US-ASCII"));
                o.flush();
                Thread.sleep(1500);
            } catch (Exception x) {
                runOnUiThread(() -> aviso("No se pudo imprimir. Revisa la impresora."));
            }
        }).start();
    }
    void elegirImpresora() {
        if (!permisoBt()) return;
        List<BluetoothDevice> l = new ArrayList<>(BluetoothAdapter.getDefaultAdapter().getBondedDevices());
        if (l.isEmpty()) { aviso("Primero vincula la impresora en el Bluetooth del equipo"); return; }
        String[] n = new String[l.size()];
        for (int i = 0; i < n.length; i++) n[i] = l.get(i).getName();
        new AlertDialog.Builder(this).setTitle("Impresora").setItems(n, (d, i) ->
                prefs().edit().putString("mac", l.get(i).getAddress()).apply()).show();
    }

    String cfg(String k) { return prefs().getString(k, ""); }
    String encabezado() {
        String h = prefs().getString("negocio", "Lavandería");
        if (!cfg("dir").isEmpty()) h += "\n" + cfg("dir");
        if (!cfg("fono").isEmpty()) h += "\nTel: " + cfg("fono");
        return h;
    }
    static String ajustar(String t, int ancho) {
        StringBuilder r = new StringBuilder();
        for (String l : t.split("\n", -1)) {
            while (l.length() > ancho) {
                int c = l.lastIndexOf(' ', ancho);
                if (c <= 0) c = ancho;
                r.append(l, 0, c).append('\n');
                l = l.substring(c).trim();
            }
            r.append(l).append('\n');
        }
        return r.toString();
    }
    void impresora() {
        pantalla("Impresora y tickets");
        int ancho = prefs().getInt("ancho", 32), copias = prefs().getInt("copias", 1);
        EditText n = campo("Nombre del negocio", cfg("negocio"), TXT);
        EditText d = campo("Dirección", cfg("dir"), TXT);
        EditText f = campo("Teléfono del negocio", cfg("fono"), TEL);
        EditText p = campo("Mensaje al final del ticket", cfg("pie"), InputType.TYPE_CLASS_TEXT);
        Runnable guardar = () -> prefs().edit()
                .putString("negocio", n.getText().toString().trim())
                .putString("dir", d.getText().toString().trim())
                .putString("fono", f.getText().toString().trim())
                .putString("pie", p.getText().toString().trim()).apply();
        boton("Guardar y ver vista previa", () -> { guardar.run(); impresora(); });
        boton("Elegir impresora", () -> { guardar.run(); elegirImpresora(); });
        boton("Papel: " + (ancho == 32 ? "58 mm" : "80 mm") + " (cambiar)", () -> {
            guardar.run();
            prefs().edit().putInt("ancho", ancho == 32 ? 48 : 32).apply();
            impresora();
        });
        boton("Copias: " + copias + " (cambiar)", () -> {
            guardar.run();
            prefs().edit().putInt("copias", copias % 3 + 1).apply();
            impresora();
        });
        String demo = encabezado() + "\nFolio #0 (PRUEBA)\n2 x Cobija  $120.00\nTotal: $120.00\n" + cfg("pie") + "\n";
        texto("Vista previa:");
        TextView v = texto(ajustar(demo, ancho));
        v.setTypeface(android.graphics.Typeface.MONOSPACE);
        v.setTextSize(ancho == 32 ? 16 : 11);
        v.setBackgroundColor(0xFFFFFFFF);
        boton("Imprimir prueba", () -> { guardar.run(); imprimir(demo); });
    }

    void caja() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        pantalla("Caja de hoy");
        texto("Dinero cobrado: " + $(suma("SELECT TOTAL(monto) FROM pago WHERE fecha>=" + c.getTimeInMillis())));
        texto("Por cobrar (órdenes abiertas): " + $(suma("SELECT TOTAL(total-pagado) FROM orden WHERE estado<2")));
    }
    double suma(String sql) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, null)) {
            c.moveToFirst();
            return c.getDouble(0);
        }
    }

    void ajustes() {
        pantalla("Ajustes");
        boton("🖨️ Impresora y tickets", this::impresora);
        boton("💾 Guardar respaldo", () -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.setType("application/octet-stream");
            i.putExtra(Intent.EXTRA_TITLE, "respaldo-" + new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date()) + ".db");
            startActivityForResult(i, 2);
        });
        texto("Precios (toca para cambiar):");
        try (Cursor c = helper.getReadableDatabase().rawQuery("SELECT id,nombre,kilo,precio FROM precio", null)) {
            while (c.moveToNext()) {
                long id = c.getLong(0);
                String s = c.getString(1);
                boolean k = c.getInt(2) == 1;
                double p = c.getDouble(3);
                boton(s + "  " + $(p) + (k ? " /kg" : " c/u"), () -> editar(id, s, k, p));
            }
        }
        boton("➕ Nuevo servicio", () -> editar(0, "", false, 0));
    }
    void editar(long id, String s, boolean k, double p) {
        pantalla("Servicio");
        EditText n = campo("Nombre", s, TXT);
        EditText v = campo("Precio", p > 0 ? String.valueOf(p) : "", DEC);
        CheckBox cb = new CheckBox(this);
        cb.setText("Se cobra por kilo");
        cb.setChecked(k);
        box.addView(cb);
        boton("Guardar", () -> {
            String nom = n.getText().toString().trim();
            if (nom.isEmpty() || num(v) <= 0) { aviso("Revisa nombre y precio"); return; }
            ContentValues x = new ContentValues();
            x.put("nombre", nom);
            x.put("precio", num(v));
            x.put("kilo", cb.isChecked() ? 1 : 0);
            if (id == 0) helper.getWritableDatabase().insert("precio", null, x);
            else helper.getWritableDatabase().update("precio", x, "id=" + id, null);
            ajustes();
        });
        if (id != 0) boton("Borrar servicio", () -> confirmar("¿Borrar " + s + "?", () -> {
            helper.getWritableDatabase().delete("precio", "id=" + id, null);
            ajustes();
        }));
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != 2 || res != RESULT_OK || data == null) return;
        try (InputStream in = new FileInputStream(getDatabasePath("lav.db"));
             OutputStream out = getContentResolver().openOutputStream(data.getData())) {
            byte[] b = new byte[8192];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            aviso("Respaldo guardado");
        } catch (Exception x) { aviso("No se pudo guardar el respaldo"); }
    }
}
