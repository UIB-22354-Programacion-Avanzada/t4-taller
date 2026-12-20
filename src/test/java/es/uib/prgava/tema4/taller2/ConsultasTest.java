// ConsultasTest.java
package es.uib.prgava.tema4.taller2;

import static es.uib.prgava.tema4.taller2.BaseDeDatos.aceptada;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.consultar;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.ejecutar;
import static es.uib.prgava.tema4.taller2.BaseDeDatos.nueva;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Apartado 3: las consultas de taller/3a-no-asistieron.sql y taller/3b-plazas.sql, sobre las
 * tablas y los datos de los apartados 1 y 2. Las columnas se comparan por posición, no por
 * nombre. Además de con los datos de la hoja, se prueban con algún cambio, para que una consulta
 * que solo acierta con estos datos no pase.
 */
class ConsultasTest {

    private static final String NO_ASISTIERON = "3a-no-asistieron.sql";
    private static final String PLAZAS = "3b-plazas.sql";

    private static Connection conDatos() throws SQLException {
        Connection conexion = nueva(null);
        ejecutar(conexion, "1-centro-tablas.sql");
        ejecutar(conexion, "2-centro-datos.sql");
        return conexion;
    }

    @Test
    void losQueNoAsistieron() throws SQLException {
        try (Connection conexion = conDatos()) {
            List<List<String>> esperado = List.of(
                    List.of("Laia Roig", "Yoga", "10:00:00"),
                    List.of("Pau Ferrer", "Yoga", "10:00:00"),
                    List.of("Pau Ferrer", "Pilates", "19:00:00"));
            assertEquals(esperado, consultar(conexion, NO_ASISTIERON));
        }
    }

    @Test
    void losQueNoAsistieronDependenDeLosDatos() throws SQLException {
        try (Connection conexion = conDatos()) {
            aceptada(conexion, """
                    UPDATE inscripciones SET asistio = FALSE
                    WHERE socio_id = (SELECT id FROM socios WHERE nombre = 'Ana Ruiz')
                      AND sesion_id = (SELECT id FROM sesiones WHERE actividad = 'Ciclo indoor')""",
                    "Ana deja de haber asistido a Ciclo indoor");
            // Una sesión a primera hora, creada la última: Pau falta también a ella.
            aceptada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    SELECT 'Estiramientos', sa.id, e.id, DATE '2026-12-14', TIME '08:00:00'
                    FROM salas sa, entrenadores e
                    WHERE sa.nombre = 'Sala Azul' AND e.nombre = 'Lluís Serra'""",
                    "una sesión a las 8:00");
            aceptada(conexion, """
                    INSERT INTO inscripciones (socio_id, sesion_id, asistio)
                    SELECT so.id, se.id, FALSE FROM socios so, sesiones se
                    WHERE so.nombre = 'Pau Ferrer' AND se.actividad = 'Estiramientos'""",
                    "Pau, inscrito a las 8:00, no asiste");
            List<List<String>> esperado = List.of(
                    List.of("Ana Ruiz", "Ciclo indoor", "18:00:00"),
                    List.of("Laia Roig", "Yoga", "10:00:00"),
                    List.of("Pau Ferrer", "Estiramientos", "08:00:00"),
                    List.of("Pau Ferrer", "Yoga", "10:00:00"),
                    List.of("Pau Ferrer", "Pilates", "19:00:00"));
            assertEquals(esperado, consultar(conexion, NO_ASISTIERON),
                    "la consulta debe filtrar por la asistencia, ordenar por socio y después por hora");
        }
    }

    @Test
    void lasPlazasLibresDeCadaSesion() throws SQLException {
        try (Connection conexion = conDatos()) {
            List<List<String>> esperado = List.of(
                    List.of("Yoga", "10:00:00", "Sala Verde", "Marta Vidal", "3", "9"),
                    List.of("Ciclo indoor", "18:00:00", "Sala Azul", "Lluís Serra", "2", "18"),
                    List.of("Pilates", "19:00:00", "Sala Verde", "Marta Vidal", "2", "10"));
            assertEquals(esperado, consultar(conexion, PLAZAS));
        }
    }

    @Test
    void unaSesionSinInscripcionesTambienSale() throws SQLException {
        try (Connection conexion = conDatos()) {
            aceptada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    SELECT 'Estiramientos', sa.id, e.id, DATE '2026-12-14', TIME '20:00:00'
                    FROM salas sa, entrenadores e
                    WHERE sa.nombre = 'Sala Azul' AND e.nombre = 'Marta Vidal'""",
                    "una sesión a las 20:00 en la que no se ha inscrito nadie");
            List<List<String>> plazas = consultar(conexion, PLAZAS);
            assertEquals(4, plazas.size(), "las tres sesiones de la hoja y la nueva, aunque no tenga inscritos");
            assertEquals(List.of("Estiramientos", "20:00:00", "Sala Azul", "Marta Vidal", "0", "20"), plazas.get(3),
                    "sin inscritos: 0 inscritos y todo el aforo libre (¿COUNT(*) o COUNT de una columna?)");
        }
    }

    @Test
    void cadaSesionVaAparteYSeOrdenanPorDiaYHora() throws SQLException {
        try (Connection conexion = conDatos()) {
            // Dos sesiones del domingo anterior: un Yoga igual que el del lunes, en la misma sala
            // y a la misma hora, y un Pilates a las 21:00.
            aceptada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    SELECT 'Yoga', sa.id, e.id, DATE '2026-12-13', TIME '10:00:00'
                    FROM salas sa, entrenadores e
                    WHERE sa.nombre = 'Sala Verde' AND e.nombre = 'Marta Vidal'""",
                    "un Yoga el domingo a las 10:00");
            aceptada(conexion, """
                    INSERT INTO sesiones (actividad, sala_id, entrenador_id, dia, hora)
                    SELECT 'Pilates', sa.id, e.id, DATE '2026-12-13', TIME '21:00:00'
                    FROM salas sa, entrenadores e
                    WHERE sa.nombre = 'Sala Verde' AND e.nombre = 'Marta Vidal'""",
                    "un Pilates el domingo a las 21:00");
            List<List<String>> plazas = consultar(conexion, PLAZAS);
            assertEquals(5, plazas.size(),
                    "cinco sesiones, cinco filas: el Yoga del domingo y el del lunes son sesiones distintas,"
                            + " aunque coincidan actividad, sala y hora (¿por qué agrupas?)");
            assertEquals(List.of("Yoga", "10:00:00", "Sala Verde", "Marta Vidal", "0", "12"), plazas.get(0),
                    "primero, las sesiones del domingo");
            assertEquals(List.of("Pilates", "21:00:00", "Sala Verde", "Marta Vidal", "0", "12"), plazas.get(1),
                    "el Pilates del domingo va antes que el lunes, aunque su hora sea más tardía");
            assertEquals(List.of("Yoga", "10:00:00", "Sala Verde", "Marta Vidal", "3", "9"), plazas.get(2),
                    "el Yoga del lunes conserva sus 3 inscritos");
        }
    }
}
