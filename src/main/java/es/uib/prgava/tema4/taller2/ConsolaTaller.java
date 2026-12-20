// ConsolaTaller.java
package es.uib.prgava.tema4.taller2;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.h2.tools.Shell;

/**
 * Abre la consola de texto de H2 sobre una base de datos en memoria, vacía, después de ejecutar
 * en orden los ficheros de {@code src/main/resources/taller} que se le indiquen.
 *
 * <p>Los ficheros se pueden pasar como argumentos, por ejemplo en <b>Program arguments</b> de
 * IntelliJ:
 *
 * <pre>
 * mvn -q compile exec:java -Dexec.mainClass=es.uib.prgava.tema4.taller2.ConsolaTaller -Dexec.args="1-centro-tablas.sql 2-centro-datos.sql"
 * </pre>
 *
 * <p>Si no se pasa ninguno, el programa muestra los ficheros del taller numerados y pregunta cuáles
 * cargar: se escriben sus números o sus nombres, separados por espacios, o se pulsa Intro para
 * empezar con la base de datos vacía.
 *
 * <p>Después de cargar cada fichero se dice cuántas tablas hay: si un fichero no ha creado nada,
 * se ve enseguida. Si un fichero falla, se muestra el error y la consola se abre igualmente, con
 * lo que se haya podido crear hasta ese punto. Cada vez que se abre, la base de datos empieza de
 * cero.
 *
 * <p>Ya está escrito: no forma parte del taller.
 */
public final class ConsolaTaller {

    private static final Path CARPETA = Path.of("src", "main", "resources", "taller");

    private ConsolaTaller() { }

    public static void main(String[] args) throws SQLException, IOException {
        List<String> ficheros = args.length > 0 ? List.of(args) : preguntar();

        // DB_CLOSE_DELAY=-1: la base de datos en memoria sigue viva al cerrar la conexión que la
        // prepara, y la consola, que abre otra, la encuentra tal como quedó.
        String url = "jdbc:h2:mem:taller;DB_CLOSE_DELAY=-1";

        try (Connection conexion = DriverManager.getConnection(url);
             Statement sentencia = conexion.createStatement()) {
            for (String fichero : ficheros) {
                cargar(sentencia, fichero);
            }
        }

        System.out.println("Escribe SQL terminado en ';'. Para ver las tablas: SHOW TABLES;");
        System.out.println("Para ver las columnas de una: SHOW COLUMNS FROM sesiones;  Para salir: exit");
        System.out.println("Para cargar otro fichero sin salir: RUNSCRIPT FROM 'src/main/resources/taller/2-centro-datos.sql';");
        Shell.main("-url", url);
    }

    /** Muestra los ficheros del taller numerados y lee cuáles cargar, por número o por nombre. */
    private static List<String> preguntar() throws IOException {
        List<String> disponibles = disponibles();
        if (disponibles.isEmpty()) {
            System.out.println("No encuentro la carpeta " + CARPETA + ": ejecuta desde la carpeta del proyecto.");
            return List.of();
        }
        System.out.println("Ficheros del taller:");
        for (int i = 0; i < disponibles.size(); i++) {
            System.out.println("  " + (i + 1) + ") " + disponibles.get(i));
        }
        System.out.print("¿Cuáles cargo? Números o nombres separados por espacios (Intro: ninguno): ");
        System.out.flush();

        List<String> elegidos = new ArrayList<>();
        for (String palabra : leerLinea().trim().split("\\s+")) {
            if (palabra.isEmpty()) {
                continue;
            }
            if (palabra.matches("\\d+")) {
                int n = Integer.parseInt(palabra);
                if (n >= 1 && n <= disponibles.size()) {
                    elegidos.add(disponibles.get(n - 1));
                } else {
                    System.out.println("No hay fichero " + n + ": se ignora.");
                }
            } else {
                elegidos.add(palabra.endsWith(".sql") ? palabra : palabra + ".sql");
            }
        }
        return elegidos;
    }

    /** Los ficheros .sql de la carpeta del taller, por orden alfabético. */
    private static List<String> disponibles() throws IOException {
        if (!Files.isDirectory(CARPETA)) {
            return List.of();
        }
        try (Stream<Path> ficheros = Files.list(CARPETA)) {
            return ficheros.map(f -> f.getFileName().toString())
                    .filter(nombre -> nombre.endsWith(".sql"))
                    .sorted()
                    .toList();
        }
    }

    /**
     * Lee una línea del teclado byte a byte. No se usa un Scanner ni un BufferedReader porque
     * podrían quedarse con parte de lo que se escriba después, que es para la consola de H2.
     */
    private static String leerLinea() throws IOException {
        ByteArrayOutputStream linea = new ByteArrayOutputStream();
        int b;
        while ((b = System.in.read()) != -1 && b != '\n') {
            if (b != '\r') {
                linea.write(b);
            }
        }
        return linea.toString(StandardCharsets.UTF_8);
    }

    /** Ejecuta un fichero del taller y dice cuántas tablas hay después; si falla, sigue. */
    private static void cargar(Statement sentencia, String fichero) {
        try {
            sentencia.execute("RUNSCRIPT FROM '" + rutaEnH2(fichero) + "' CHARSET 'UTF-8'");
            System.out.println("Cargado " + fichero + ": " + tablas(sentencia) + " tablas en la base de datos");
        } catch (SQLException e) {
            System.out.println("Error en " + fichero + ": " + e.getMessage());
        }
    }

    /**
     * Dónde lee H2 el fichero: el de src/main/resources, que es el que se edita, para no tener que
     * recompilar; si no está (por ejemplo, al ejecutar desde otra carpeta), la copia del classpath.
     */
    private static String rutaEnH2(String fichero) {
        Path enDisco = CARPETA.resolve(fichero);
        return Files.isRegularFile(enDisco)
                ? enDisco.toAbsolutePath().toString().replace('\\', '/')
                : "classpath:taller/" + fichero;
    }

    private static int tablas(Statement sentencia) throws SQLException {
        try (ResultSet fila = sentencia.executeQuery(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC'")) {
            fila.next();
            return fila.getInt(1);
        }
    }
}
