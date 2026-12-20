// BaseDeDatos.java
package es.uib.prgava.tema4.taller2;

import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Utilidades de las pruebas para trabajar con bases de datos H2 en memoria y con los ficheros SQL
 * del taller, que están en {@code src/main/resources/taller}.
 *
 * <p>No forma parte del taller: no hace falta leerla para resolverlo.
 */
final class BaseDeDatos {

    private static final AtomicInteger NUMERO = new AtomicInteger();

    private BaseDeDatos() { }

    /** Una URL nueva, que nadie más usa, vacía. */
    static String url(String script) {
        String url = "jdbc:h2:mem:prueba" + NUMERO.incrementAndGet() + ";DB_CLOSE_DELAY=-1";
        return script == null ? url : url + ";INIT=RUNSCRIPT FROM 'classpath:" + script + ".sql'";
    }

    /**
     * La URL para abrir otra conexión a la misma base de datos sin volver a cargar el script: sin la
     * opción INIT, que se ejecuta en cada conexión que la lleva.
     */
    static String sinCarga(String url) {
        int init = url.indexOf(";INIT=");
        return init < 0 ? url : url.substring(0, init);
    }

    /** Una conexión a una base de datos nueva, vacía. */
    static Connection nueva(String script) throws SQLException {
        return DriverManager.getConnection(url(script));
    }

    /** El texto de un fichero de {@code src/main/resources/taller}. */
    static String leer(String fichero) {
        try (InputStream entrada = BaseDeDatos.class.getResourceAsStream("/taller/" + fichero)) {
            if (entrada == null) {
                fail("No se encuentra el fichero src/main/resources/taller/" + fichero);
            }
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Las sentencias de un texto SQL, sin comentarios ni punto y coma. Falla con un mensaje claro si
     * no queda ninguna, que es como llegan los ficheros de la plantilla.
     */
    static List<String> sentencias(String fichero) {
        List<String> sentencias = trocear(leer(fichero));
        if (sentencias.isEmpty()) {
            fail("El fichero taller/" + fichero + " todavía no tiene ninguna sentencia: está por hacer");
        }
        return sentencias;
    }

    /** Ejecuta las sentencias de un fichero una tras otra. Si una falla, falla la prueba. */
    static void ejecutar(Connection conexion, String fichero) {
        for (String sql : sentencias(fichero)) {
            try (Statement sentencia = conexion.createStatement()) {
                sentencia.execute(sql);
            } catch (SQLException e) {
                fail("Falla una sentencia de taller/" + fichero + ":\n    " + sql
                        + "\n  Error de H2: " + e.getMessage());
            }
        }
    }

    /**
     * Ejecuta las sentencias de un fichero una tras otra, como lo haría la consola: si una falla,
     * se informa por la salida de errores y se sigue con la siguiente.
     */
    static void ejecutarComoConsola(Connection conexion, String fichero) {
        for (String sql : sentencias(fichero)) {
            try (Statement sentencia = conexion.createStatement()) {
                sentencia.execute(sql);
            } catch (SQLException e) {
                System.err.println("   (como en la consola, sigue tras el error: " + e.getMessage() + ")");
            }
        }
    }

    /** Las filas de la consulta de un fichero que contiene una sola consulta. */
    static List<List<String>> consultar(Connection conexion, String fichero) {
        List<String> sentencias = sentencias(fichero);
        if (sentencias.size() != 1) {
            fail("El fichero taller/" + fichero + " debe contener una sola consulta, y tiene "
                    + sentencias.size() + " sentencias");
        }
        try {
            return filas(conexion, sentencias.get(0));
        } catch (SQLException e) {
            fail("Falla la consulta de taller/" + fichero + ":\n    " + sentencias.get(0)
                    + "\n  Error de H2: " + e.getMessage());
            return List.of();
        }
    }

    /** Las filas de una consulta, cada una como la lista de sus valores en texto. */
    static List<List<String>> filas(Connection conexion, String sql) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet filas = consulta.executeQuery()) {
            int columnas = filas.getMetaData().getColumnCount();
            List<List<String>> resultado = new ArrayList<>();
            while (filas.next()) {
                List<String> fila = new ArrayList<>();
                for (int c = 1; c <= columnas; c++) {
                    fila.add(String.valueOf(filas.getString(c)));
                }
                resultado.add(fila);
            }
            return resultado;
        }
    }

    /** El número que devuelve una consulta de una fila y una columna. */
    static long numero(Connection conexion, String sql) throws SQLException {
        try (PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet fila = consulta.executeQuery()) {
            fila.next();
            return fila.getLong(1);
        }
    }

    /** Si la tabla tiene esa columna. Los nombres se comparan sin distinguir mayúsculas. */
    static boolean tieneColumna(Connection conexion, String tabla, String columna) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM information_schema.columns
                WHERE table_schema = 'PUBLIC' AND UPPER(table_name) = ? AND UPPER(column_name) = ?
                """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, tabla.toUpperCase());
            consulta.setString(2, columna.toUpperCase());
            try (ResultSet fila = consulta.executeQuery()) {
                fila.next();
                return fila.getInt(1) > 0;
            }
        }
    }

    /** Si existe la tabla. */
    static boolean tieneTabla(Connection conexion, String tabla) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = 'PUBLIC' AND UPPER(table_name) = ?
                """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, tabla.toUpperCase());
            try (ResultSet fila = consulta.executeQuery()) {
                fila.next();
                return fila.getInt(1) > 0;
            }
        }
    }

    /** Ejecuta una sentencia que debe ser rechazada por el gestor; si se acepta, falla la prueba. */
    static void rechazada(Connection conexion, String sql, String porque) {
        try (Statement sentencia = conexion.createStatement()) {
            sentencia.execute(sql);
        } catch (SQLException e) {
            return;
        }
        fail("La base de datos ha aceptado una fila que debía rechazar (" + porque + "):\n    " + sql);
    }

    /** Ejecuta una sentencia que debe ser aceptada; si el gestor la rechaza, falla la prueba. */
    static void aceptada(Connection conexion, String sql, String porque) {
        try (Statement sentencia = conexion.createStatement()) {
            sentencia.execute(sql);
        } catch (SQLException e) {
            fail("La base de datos ha rechazado una sentencia válida (" + porque + "):\n    " + sql
                    + "\n  Error de H2: " + e.getMessage());
        }
    }

    /** Trocea un texto SQL en sentencias: quita los comentarios y corta por los punto y coma. */
    static List<String> trocear(String texto) {
        List<String> sentencias = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean enTexto = false;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (!enTexto && c == '-' && i + 1 < texto.length() && texto.charAt(i + 1) == '-') {
                while (i < texto.length() && texto.charAt(i) != '\n') {
                    i++;
                }
                actual.append('\n');
                continue;
            }
            if (c == '\'') {
                enTexto = !enTexto;
            }
            if (c == ';' && !enTexto) {
                anadir(sentencias, actual);
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }
        anadir(sentencias, actual);
        return sentencias;
    }

    private static void anadir(List<String> sentencias, StringBuilder sentencia) {
        String limpia = sentencia.toString().strip();
        if (!limpia.isEmpty()) {
            sentencias.add(limpia);
        }
    }
}
