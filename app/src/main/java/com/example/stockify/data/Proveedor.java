package com.example.stockify.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Persona o empresa a la que se le compra mercancía. */
@Entity(tableName = "proveedores")
public class Proveedor {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String nombre;

    @Nullable
    public String telefono;

    @Nullable
    public String notas;

    public Proveedor(@NonNull String nombre, @Nullable String telefono, @Nullable String notas) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.notas = notas;
    }
}
