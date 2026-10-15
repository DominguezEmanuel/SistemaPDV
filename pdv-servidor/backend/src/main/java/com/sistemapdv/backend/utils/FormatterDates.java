package com.sistemapdv.backend.utils;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class FormatterDates {

    private FormatterDates(){
        throw new UnsupportedOperationException("Clase utilitaria, no debe ser instanciada");
    }

    public static String formatearFechaRegistro(OffsetDateTime fechaOriginal){

        if(fechaOriginal == null){
            return null;
        }

        OffsetDateTime fechaLocal = fechaOriginal
                .atZoneSameInstant(ZoneId.systemDefault())
                .toOffsetDateTime();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM - hh:mm a", new Locale("es", "ES"));

        return fechaLocal.format(formatter);
    }

    public static String formatearFechaCaja(OffsetDateTime fechaOriginal) {

        if (fechaOriginal == null) {
            return null;
        }

        OffsetDateTime fechaLocal = fechaOriginal
                .atZoneSameInstant(ZoneId.systemDefault())
                .toOffsetDateTime();

        // d/M/yyyy para día y mes sin ceros iniciales, hh:mm para 12 horas,
        // y Locale español para obtener "a. m." / "p. m." con puntos.
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d/M/yyyy hh:mm a", new Locale("es", "ES"));

        return fechaLocal.format(formatter);
    }

    public static String obtenerSoloHora(OffsetDateTime fechaOriginal){
        if (fechaOriginal == null) {
            return null;
        }

        OffsetDateTime fechaLocal = fechaOriginal
                .atZoneSameInstant(ZoneId.systemDefault())
                .toOffsetDateTime();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("hh:mm a", new Locale("es", "ES"));

        return fechaLocal.format(formatter);
    }
}
