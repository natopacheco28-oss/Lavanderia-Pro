package com.lavanderiapro;

import android.content.*;
import android.database.sqlite.*;

class Db extends SQLiteOpenHelper {
    Db(Context c) {
        super(c, "lav.db", null, 1);
        setWriteAheadLoggingEnabled(false);
    }
    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE orden(id INTEGER PRIMARY KEY AUTOINCREMENT, nombre TEXT, tel TEXT,"
                + "detalle TEXT, total REAL, pagado REAL, estado INTEGER, fecha INTEGER)");
        d.execSQL("CREATE TABLE pago(monto REAL, fecha INTEGER)");
        d.execSQL("CREATE TABLE precio(id INTEGER PRIMARY KEY, nombre TEXT, kilo INTEGER, precio REAL)");
        String[][] base = {{"Ropa por kilo", "1", "25"}, {"Edredón", "0", "90"},
                {"Cobija", "0", "60"}, {"Camisa planchada", "0", "20"}};
        for (String[] p : base)
            d.execSQL("INSERT INTO precio(nombre,kilo,precio) VALUES(?,?,?)", p);
    }
    @Override public void onUpgrade(SQLiteDatabase d, int a, int b) { }
}
