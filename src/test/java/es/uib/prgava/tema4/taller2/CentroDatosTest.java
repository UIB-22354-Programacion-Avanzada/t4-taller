// CentroDatosTest.java
package es.uib.prgava.tema4.taller2;

import static es.uib.prgava.tema4.taller2.BaseDeDatos.ejecutar;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.filas;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.nueva;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.numero;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Apartado 2: los datos de la hoja de cálculo, en taller/2-centro-datos.sql, sobre las tablas del
 * apartado 1. Las consultas buscan por nombres, no por números, así que no dependen de qué id
 * haya recibido cada fila.
 */
class CentroDatosTest {

    private static Connection conDatos() throws SQLException {
        Connection conexion = nueva(null);
        ejecutar(conexion, "1-centro-tablas.sql");
        ejecutar(conexion, "2-centro-datos.sql");
        return conexion;
    }

    @Test
    void cadaCosaEstaUnaSolaVez() throws SQLException {
        try (Connection conexion = conDatos()) {
            assertEquals(2, numero(conexion, "SELECT COUNT(*) FROM salas"),
                    "salas: la Sala Verde sale en cinco filas de la hoja, pero es una sola sala");
            assertEquals(2, numero(conexion, "SELECT COUNT(*) FROM entrenadores"), "entrenadores");
            assertEquals(3, numero(conexion, "SELECT COUNT(*) FROM sesiones"),
                    "sesiones: siete filas de la hoja son tres sesiones");
            assertEquals(4, numero(conexion, "SELECT COUNT(*) FROM socios"),
                    "socios: Ana, Pau y Joan salen dos veces en la hoja, pero cada uno es un solo socio");
            assertEquals(7, numero(conexion, "SELECT COUNT(*) FROM inscripciones"),
                    "inscripciones: una por fila de la hoja");
        }
    }

    @Test
    void lasSalasYLosEntrenadoresTienenSusDatos() throws SQLException {
        try (Connection conexion = conDatos()) {
            assertEquals(List.of(List.of("Sala Azul", "20"), List.of("Sala Verde", "12")),
                    filas(conexion, "SELECT nombre, aforo FROM salas ORDER BY nombre"));
            assertEquals(1, numero(conexion,
                    "SELECT COUNT(*) FROM entrenadores WHERE nombre = 'Lluís Serra' AND especialidad IS NULL"),
                    "la celda vacía de Lluís es NULL, no un texto vacío");
            assertEquals(1, numero(conexion,
                    "SELECT COUNT(*) FROM entrenadores WHERE nombre = 'Marta Vidal' AND especialidad = 'yoga'"),
                    "Marta Vidal, especialista en yoga");
        }
    }

    @Test
    void cadaSesionEstaEnSuSalaConSuEntrenador() throws SQLException {
        try (Connection conexion = conDatos()) {
            List<List<String>> esperado = List.of(
                    List.of("Yoga", "Sala Verde", "Marta Vidal", "2026-12-14", "10:00:00"),
                    List.of("Ciclo indoor", "Sala Azul", "Lluís Serra", "2026-12-14", "18:00:00"),
                    List.of("Pilates", "Sala Verde", "Marta Vidal", "2026-12-14", "19:00:00"));
            assertEquals(esperado, filas(conexion, """
                    SELECT s.actividad, sa.nombre, e.nombre, s.dia, s.hora
                    FROM sesiones s
                    JOIN salas sa ON sa.id = s.sala_id
                    JOIN entrenadores e ON e.id = s.entrenador_id
                    ORDER BY s.hora"""));
        }
    }

    @Test
    void losSociosTienenSuCorreoYSuAlta() throws SQLException {
        try (Connection conexion = conDatos()) {
            List<List<String>> esperado = List.of(
                    List.of("Ana Ruiz", "ana.ruiz@example.org", "2026-09-01"),
                    List.of("Joan Pons", "joan.pons@example.org", "2026-11-03"),
                    List.of("Laia Roig", "laia.roig@example.org", "2026-11-20"),
                    List.of("Pau Ferrer", "pau.ferrer@example.org", "2026-10-15"));
            assertEquals(esperado, filas(conexion, "SELECT nombre, email, alta FROM socios ORDER BY nombre"));
        }
    }

    @Test
    void lasInscripcionesReconstruyenLaHoja() throws SQLException {
        try (Connection conexion = conDatos()) {
            List<List<String>> esperado = List.of(
                    List.of("10:00:00", "Ana Ruiz", "TRUE"),
                    List.of("10:00:00", "Laia Roig", "FALSE"),
                    List.of("10:00:00", "Pau Ferrer", "FALSE"),
                    List.of("18:00:00", "Ana Ruiz", "TRUE"),
                    List.of("18:00:00", "Joan Pons", "TRUE"),
                    List.of("19:00:00", "Joan Pons", "TRUE"),
                    List.of("19:00:00", "Pau Ferrer", "FALSE"));
            assertEquals(esperado, filas(conexion, """
                    SELECT s.hora, so.nombre, i.asistio
                    FROM inscripciones i
                    JOIN sesiones s ON s.id = i.sesion_id
                    JOIN socios so ON so.id = i.socio_id
                    ORDER BY s.hora, so.nombre"""));
        }
    }
}
