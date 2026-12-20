// CentroTablasTest.java
package es.uib.prgava.tema4.taller2;

import static es.uib.prgava.tema4.taller2.BaseDeDatos.aceptada;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.ejecutar;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.nueva;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.rechazada;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.tieneColumna;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.tieneTabla;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;

import org.junit.jupiter.api.Test;

/** Apartado 1: las tablas del centro deportivo, en taller/1-centro-tablas.sql. */
class CentroTablasTest {

    private static final String FICHERO = "1-centro-tablas.sql";

    /** Una base de datos con las tablas del apartado y nada más. */
    private static Connection conTablas() throws SQLException {
        Connection conexion = nueva(null);
        ejecutar(conexion, FICHERO);
        return conexion;
    }

    /** Una sala, dos entrenadores, una sesión y dos socios, para probar las restricciones. */
    private static Connection conAlgo() throws SQLException {
        Connection conexion = conTablas();
        aceptada(conexion, "INSERT INTO salas (nombre, aforo) VALUES ('Sala Azul', 20)", "una sala");
        aceptada(conexion, "INSERT INTO salas (nombre, aforo) VALUES ('Sala Verde', 12)", "otra sala");
        aceptada(conexion, "INSERT INTO entrenadores (nombre, especialidad) VALUES ('Marta Vidal', 'yoga')",
                "un entrenador");
        aceptada(conexion, "INSERT INTO entrenadores (nombre, especialidad) VALUES ('Lluís Serra', 'ciclo')",
                "otro entrenador");
        aceptada(conexion, """
                INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                VALUES ('Yoga', 1, 1, DATE '2026-12-14', TIME '10:00:00')""", "una sesión");
        aceptada(conexion, """
                INSERT INTO socios (nombre, email, alta)
                VALUES ('Ana Ruiz', 'ana@example.org', DATE '2026-09-01')""", "un socio");
        aceptada(conexion, """
                INSERT INTO socios (nombre, email, alta)
                VALUES ('Pau Ferrer', 'pau@example.org', DATE '2026-10-15')""", "otro socio");
        return conexion;
    }

    @Test
    void creaLasCincoTablas() throws SQLException {
        try (Connection conexion = conTablas()) {
            for (String tabla : new String[] {"socios", "salas", "entrenadores", "sesiones", "inscripciones"}) {
                assertTrue(tieneTabla(conexion, tabla), "falta la tabla " + tabla);
            }
        }
    }

    @Test
    void lasEntidadesTienenSusDatos() throws SQLException {
        try (Connection conexion = conTablas()) {
            String[][] columnas = {
                {"socios", "nombre"}, {"socios", "email"}, {"socios", "alta"},
                {"salas", "nombre"}, {"salas", "aforo"},
                {"entrenadores", "nombre"}, {"entrenadores", "especialidad"},
                {"sesiones", "actividad"}, {"sesiones", "dia"}, {"sesiones", "hora"},
            };
            for (String[] c : columnas) {
                assertTrue(tieneColumna(conexion, c[0], c[1]), "falta la columna " + c[1] + " en " + c[0]);
            }
            assertFalse(tieneColumna(conexion, "sesiones", "aforo"),
                    "el aforo es de la sala, no de cada sesión que se da en ella");
        }
    }

    @Test
    void lasSesionesApuntanASuSalaYASuEntrenador() throws SQLException {
        try (Connection conexion = conTablas()) {
            assertTrue(tieneColumna(conexion, "sesiones", "sala_id"),
                    "sala-sesión es 1:N: la clave ajena sala_id va en el lado N, sesiones");
            assertTrue(tieneColumna(conexion, "sesiones", "entrenador_id"),
                    "entrenador-sesión es 1:N: la clave ajena entrenador_id va en el lado N, sesiones");
            assertFalse(tieneColumna(conexion, "salas", "sesion_id"), "salas no apunta a sesiones");
            assertFalse(tieneColumna(conexion, "entrenadores", "sesion_id"), "entrenadores no apunta a sesiones");
        }
    }

    @Test
    void laInscripcionEsLaTablaIntermediaYGuardaLaAsistencia() throws SQLException {
        try (Connection conexion = conTablas()) {
            assertTrue(tieneColumna(conexion, "inscripciones", "socio_id"), "falta inscripciones.socio_id");
            assertTrue(tieneColumna(conexion, "inscripciones", "sesion_id"), "falta inscripciones.sesion_id");
            assertTrue(tieneColumna(conexion, "inscripciones", "asistio"),
                    "asistio es un hecho de la pareja socio-sesión: va en inscripciones");
            assertFalse(tieneColumna(conexion, "socios", "asistio"), "asistio no es un dato del socio");
            assertFalse(tieneColumna(conexion, "sesiones", "asistio"), "asistio no es un dato de la sesión");
            assertFalse(tieneColumna(conexion, "socios", "sesion_id"),
                    "con sesion_id en socios, cada socio solo podría ir a una sesión");
            assertFalse(tieneColumna(conexion, "sesiones", "socio_id"),
                    "con socio_id en sesiones, cada sesión solo podría tener un socio");
        }
    }

    @Test
    void unSocioVaAVariasSesionesYUnaSesionTieneVariosSocios() throws SQLException {
        try (Connection conexion = conAlgo()) {
            aceptada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    VALUES ('Ciclo indoor', 2, 2, DATE '2026-12-14', TIME '18:00:00')""", "otra sesión");
            aceptada(conexion, "INSERT INTO inscripciones (socio_id, sesion_id, asistio) VALUES (1, 1, TRUE)",
                    "Ana en Yoga");
            aceptada(conexion, "INSERT INTO inscripciones (socio_id, sesion_id, asistio) VALUES (2, 1, FALSE)",
                    "Pau también en Yoga");
            aceptada(conexion, "INSERT INTO inscripciones (socio_id, sesion_id, asistio) VALUES (1, 2, TRUE)",
                    "Ana también en Ciclo indoor");
        }
    }

    @Test
    void lasClavesAjenasSeComprueban() throws SQLException {
        try (Connection conexion = conAlgo()) {
            rechazada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    VALUES ('Pilates', 99, 1, DATE '2026-12-15', TIME '10:00:00')""", "no hay sala 99");
            rechazada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    VALUES ('Pilates', 1, 99, DATE '2026-12-15', TIME '10:00:00')""", "no hay entrenador 99");
            rechazada(conexion, "INSERT INTO inscripciones (socio_id, sesion_id, asistio) VALUES (99, 1, TRUE)",
                    "no hay socio 99");
            rechazada(conexion, "INSERT INTO inscripciones (socio_id, sesion_id, asistio) VALUES (1, 99, TRUE)",
                    "no hay sesión 99");
        }
    }

    @Test
    void elCorreoYElNombreDeLaSalaNoSeRepiten() throws SQLException {
        try (Connection conexion = conAlgo()) {
            rechazada(conexion, """
                    INSERT INTO socios (nombre, email, alta)
                    VALUES ('Otra Ana', 'ana@example.org', DATE '2026-12-01')""", "correo repetido");
            rechazada(conexion, "INSERT INTO salas (nombre, aforo) VALUES ('Sala Azul', 30)", "sala repetida");
        }
    }

    @Test
    void elAforoEsPositivo() throws SQLException {
        try (Connection conexion = conTablas()) {
            rechazada(conexion, "INSERT INTO salas (nombre, aforo) VALUES ('Sala Cero', 0)", "aforo 0");
            rechazada(conexion, "INSERT INTO salas (nombre, aforo) VALUES ('Sala Negativa', -5)", "aforo negativo");
            aceptada(conexion, "INSERT INTO salas (nombre, aforo) VALUES ('Sala Mínima', 1)", "aforo 1");
        }
    }

    @Test
    void enUnaSalaNoHayDosSesionesALaVez() throws SQLException {
        try (Connection conexion = conAlgo()) {
            rechazada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    VALUES ('Pilates', 1, 2, DATE '2026-12-14', TIME '10:00:00')""",
                    "la Sala Azul ya tiene sesión ese día a esa hora");
            aceptada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    VALUES ('Pilates', 1, 2, DATE '2026-12-14', TIME '11:00:00')""",
                    "la misma sala a otra hora");
            aceptada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    VALUES ('Pilates', 1, 2, DATE '2026-12-15', TIME '10:00:00')""",
                    "la misma sala a la misma hora, otro día");
        }
    }

    @Test
    void unEntrenadorNoDirigeDosSesionesALaVez() throws SQLException {
        try (Connection conexion = conAlgo()) {
            rechazada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    VALUES ('Estiramientos', 2, 1, DATE '2026-12-14', TIME '10:00:00')""",
                    "Marta ya dirige una sesión ese día a esa hora, aunque sea en otra sala");
            aceptada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    VALUES ('Ciclo indoor', 2, 2, DATE '2026-12-14', TIME '10:00:00')""",
                    "otra sala y otro entrenador a la misma hora");
        }
    }

    @Test
    void unSocioNoSeInscribeDosVecesEnLaMismaSesion() throws SQLException {
        try (Connection conexion = conAlgo()) {
            aceptada(conexion, "INSERT INTO inscripciones (socio_id, sesion_id, asistio) VALUES (1, 1, FALSE)",
                    "la primera inscripción");
            rechazada(conexion, "INSERT INTO inscripciones (socio_id, sesion_id, asistio) VALUES (1, 1, TRUE)",
                    "Ana ya está inscrita en esa sesión");
        }
    }

    @Test
    void losDatosObligatoriosNoPuedenFaltarYLaEspecialidadSi() throws SQLException {
        try (Connection conexion = conAlgo()) {
            rechazada(conexion, "INSERT INTO socios (nombre, alta) VALUES ('Sin Correo', DATE '2026-12-01')",
                    "socio sin correo");
            rechazada(conexion, "INSERT INTO socios (nombre, email) VALUES ('Sin Alta', 'sin@example.org')",
                    "socio sin fecha de alta");
            rechazada(conexion, "INSERT INTO salas (nombre) VALUES ('Sala Sin Aforo')", "sala sin aforo");
            rechazada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, hora)
                    VALUES ('Pilates', 1, 2, TIME '12:00:00')""", "sesión sin día");
            rechazada(conexion, """
                    INSERT INTO sesiones (actividad, entrenador_id, dia, hora)
                    VALUES ('Pilates', 2, DATE '2026-12-14', TIME '12:00:00')""", "sesión sin sala");
            rechazada(conexion, "INSERT INTO inscripciones (socio_id, sesion_id) VALUES (2, 1)",
                    "inscripción sin decir si asistió");
            aceptada(conexion, "INSERT INTO entrenadores (nombre) VALUES ('Recién Llegado')",
                    "un entrenador sin especialidad: el enunciado dice que puede faltar");
        }
    }
}
