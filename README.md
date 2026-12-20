# t4-taller — Tema 4, Taller 2: Centro deportivo

Plantilla del **Taller 2** de *Programación Avanzada (22354)*, Grado en Ingeniería Telemática,
UIB-EPS. El enunciado está en la
[página del taller](https://uib-22354-programacion-avanzada.github.io/website/); aquí tienes los
ficheros sobre los que trabajar.

Es un proyecto **Maven** para **Java 25** con pruebas en **JUnit 5** y la base de datos **H2**,
preparado para **GitHub Codespaces**. No escribes Java: cada apartado es un fichero `.sql`, y las
pruebas lo ejecutan sobre una base de datos en memoria y comprueban lo que ha creado. El proyecto
**compila desde el primer momento**, pero las pruebas fallan: tu trabajo consiste en ponerlas en
verde. Son **100 minutos**.

## Cómo empezar

Pulsa **Use this template** → **Create a new repository** y créalo en **tu cuenta personal**. A
partir de ahí tienes dos caminos, y **los dos valen igual**: es un proyecto Maven corriente.

**En el navegador, con Codespaces.** No hay nada que instalar. En tu copia, **Code** →
**Codespaces** → **Create codespace on main**. Se abre VS Code con el JDK 25 y Maven ya puestos.
En el terminal:

```bash
java -version    # debe empezar por: openjdk version "25
mvn test         # verás fallos: es lo esperado al empezar
```

**En tu ordenador, con IntelliJ IDEA o con VS Code.** Clona tu copia y abre el proyecto por su
`pom.xml`: en IntelliJ, **File → Open** y selecciona el `pom.xml` (elige *Open as Project*); en
VS Code, abre la carpeta y deja que la extensión de Java la importe.

## Un apartado, sus ficheros, una clase de prueba

Cada apartado del enunciado se escribe en `src/main/resources/taller/` y se
comprueba con una clase de prueba, y solo con esa. Para trabajar en uno, abre su clase de prueba
y pulsa el botón de ejecutar que aparece junto al nombre de la clase: el ▶ en VS Code, la flecha
verde del margen izquierdo en IntelliJ.

| Apartado | Fichero | Clase de prueba |
|---|---|---|
| 1 | `1-centro-tablas.sql` | `CentroTablasTest` |
| 2 | `2-centro-datos.sql` | `CentroDatosTest` |
| 3 | `3a-no-asistieron.sql` y `3b-plazas.sql` | `ConsultasTest` |

Son **22 pruebas** en total. **Al clonar, fallan todas. Es lo normal**: son la lista de tareas,
no una avería. Las del apartado 2 ejecutan también tu fichero del apartado 1, y las del 3, los
del 1 y el 2: si las del apartado anterior no pasan, empieza por ahí.

Que las pruebas se pongan verdes significa que las tablas hacen lo que se pide, **no que el
diseño sea el mejor posible**: eso se juzga leyendo los ficheros, y es parte de la calificación.
Las preguntas de los apartados 1 y 3 no tienen prueba: se responden en comentarios, en el bloque
`RESPUESTA` del final de `1-centro-tablas.sql` y de `3b-plazas.sql`.

## Ver lo que hacen tus ficheros: `ConsolaTaller`

`ConsolaTaller` abre la consola de H2 sobre una base de datos vacía, después de ejecutar los
ficheros del taller que le indiques. Al cargar cada uno dice cuántas tablas hay, así que si un
fichero no ha creado nada se ve enseguida. Dentro, cada sentencia termina en `;`; `exit` sale.

- **En IntelliJ:** pulsa la flecha verde junto a su `main`. Sin argumentos, te muestra los
  ficheros del taller numerados y te pregunta cuáles cargar: escribe, por ejemplo, `1 2` y pulsa
  Intro. Si siempre cargas los mismos, ponlos en **Program arguments** de su configuración de
  ejecución (**Run → Edit Configurations…**). Se escribe en la ventana *Run*.
- **En un terminal**, en la carpeta del proyecto: `./consola.sh 1-centro-tablas.sql` en el
  Codespace, en Linux o en Mac, y `consola 1-centro-tablas.sql` en Windows. Si no tienes Maven,
  los scripts usan lo que ya compiló IntelliJ.

```sql
SHOW TABLES;
SHOW COLUMNS FROM sesiones;
SELECT * FROM inscripciones;
```

La consola lee tus ficheros directamente de `src/main/resources/taller`: después de cambiar uno,
sal y vuelve a abrirla, y verás el cambio. La base de datos empieza de cero cada vez. Para ver lo
que devuelve una consulta del apartado 3, carga los ficheros 1 y 2 y pégala en la consola.

## Cómo está organizado

```text
t4-taller/
├── pom.xml                       ← proyecto Maven (Java 25, JUnit 5, H2)
├── consola.sh, consola.cmd       ← abren la consola desde un terminal
└── src/
    ├── main/
    │   ├── java/es/uib/prgava/tema4/taller2/
    │   │   └── ConsolaTaller.java    ← ya escrito, no lo toques
    │   └── resources/taller/         ← tus cuatro ficheros .sql
    └── test/java/es/uib/prgava/tema4/taller2/   ← las pruebas
```

## Cómo leer los ficheros de partida

Cada fichero trae un comentario de cabecera que dice qué va en él y una línea `-- TODO`, seguida
del apartado del enunciado. Los dos ficheros del apartado 3 deben contener **una sola consulta**
cada uno. Escribe tus sentencias debajo, cada una terminada en `;`, y
borra la línea `-- TODO` cuando hayas terminado. Los comentarios empiezan por `--` y las pruebas
los ignoran: úsalos para explicar tus decisiones, que también se leen.

## Órdenes útiles

```bash
mvn test                              # todas las pruebas
mvn -Dtest=CentroTablasTest test      # solo una clase
mvn -q compile                        # solo compilar
```

## Integridad académica

El taller se realiza **en el aula y sin asistentes de IA**, según las condiciones de uso de la IA
de la [guía docente](https://uib-22354-programacion-avanzada.github.io/website/es/informaciones/guia-docente.html).
Los ejercicios 4.1.1, 4.1.2 y 4.2.3 del tema son la preparación de este taller; aquí no hay
asistente que valga.

## Licencia

El material de partida se publica bajo licencia [MIT](LICENSE) — copyright © 2026 Alejandro
Mesejo. **Las soluciones que escribas son tuyas.** Los enunciados y el resto del material docente
están en el
[sitio web de la asignatura](https://uib-22354-programacion-avanzada.github.io/website/), bajo
licencia [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/deed.en).
