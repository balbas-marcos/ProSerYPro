import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

/**
 * Programa para gestionar las notas de un alumno en distintas asignaturas,
 * persistiendo los datos en un archivo de texto (.txt).
 */
public class GestorNotasAlumno {

    // Nombre por defecto del archivo donde se guardan las asignaturas y sus notas
    private static final String ARCHIVO_POR_DEFECTO = "notas_alumno.txt";
    private static final double NOTA_MINIMA = 0.0;
    private static final double NOTA_MAXIMA = 10.0;

    private final Path rutaArchivo;
    // Mantiene el orden en que se registran las asignaturas
    private final Map<String, List<Double>> notasPorAsignatura;

    /**
     * Constructor que inicializa el gestor con la ruta del archivo indicada.
     *
     * @param nombreArchivo Nombre o ruta del archivo .txt de notas.
     */
    public GestorNotasAlumno(String nombreArchivo) {
        this.rutaArchivo = Paths.get(nombreArchivo);
        this.notasPorAsignatura = new LinkedHashMap<>();
    }

    /**
     * Lee y carga las asignaturas y notas desde el archivo .txt.
     * Si el archivo no existe todavía, lo crea automáticamente sin lanzar error.
     */
    public void cargarNotas() {
        notasPorAsignatura.clear();

        try {
            // Si el archivo no existe, se crea vacío automáticamente
            if (Files.notExists(rutaArchivo)) {
                if (rutaArchivo.getParent() != null) {
                    Files.createDirectories(rutaArchivo.getParent());
                }
                Files.createFile(rutaArchivo);
                return;
            }

            try (BufferedReader lector = Files.newBufferedReader(rutaArchivo, StandardCharsets.UTF_8)) {
                String linea;
                int numeroLinea = 0;

                while ((linea = lector.readLine()) != null) {
                    numeroLinea++;
                    String lineaLimpia = linea.trim();
                    if (lineaLimpia.isEmpty()) {
                        continue; // Ignorar líneas en blanco
                    }

                    // Formato esperado: "Asignatura: 8.5, 7.0"
                    int indiceDosPuntos = lineaLimpia.indexOf(':');
                    if (indiceDosPuntos <= 0) {
                        System.out.println("Aviso: formato inválido en la línea " + numeroLinea + " del archivo.");
                        continue;
                    }

                    String asignatura = lineaLimpia.substring(0, indiceDosPuntos).trim();
                    String textoNotas = lineaLimpia.substring(indiceDosPuntos + 1).trim();

                    List<Double> listaNotas = obtenerOCrearListaAsignatura(asignatura);

                    if (!textoNotas.isEmpty()) {
                        String[] partesNotas = textoNotas.split(",");
                        for (String parte : partesNotas) {
                            String notaStr = parte.trim().replace(',', '.');
                            if (notaStr.isEmpty()) {
                                continue;
                            }
                            try {
                                double nota = Double.parseDouble(notaStr);
                                if (esNotaValida(nota)) {
                                    listaNotas.add(nota);
                                } else {
                                    System.out.println("Aviso: nota fuera de rango (" + nota + ") en línea " + numeroLinea + ".");
                                }
                            } catch (NumberFormatException e) {
                                System.out.println("Aviso: valor numérico inválido '" + notaStr + "' en línea " + numeroLinea + ".");
                            }
                        }
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Error al leer o crear el archivo '" + rutaArchivo + "': " + e.getMessage());
        }
    }

    /**
     * Añade una nueva nota a una asignatura (si no existe, la crea) y actualiza el archivo .txt.
     *
     * @param asignatura Nombre de la asignatura.
     * @param nota       Calificación numérica entre 0 y 10.
     * @return true si la nota se añadió y guardó correctamente; false en caso contrario.
     */
    public boolean anadirNota(String asignatura, double nota) {
        if (asignatura == null || asignatura.trim().isEmpty()) {
            System.out.println("Error: el nombre de la asignatura no puede estar vacío.");
            return false;
        }

        String asignaturaLimpia = asignatura.trim();
        if (asignaturaLimpia.contains(":")) {
            System.out.println("Error: el nombre de la asignatura no puede contener el carácter ':'.");
            return false;
        }

        if (!esNotaValida(nota)) {
            System.out.printf(Locale.US, "Error: la nota debe estar entre %.1f y %.1f.%n", NOTA_MINIMA, NOTA_MAXIMA);
            return false;
        }

        // Recargamos antes de modificar para no perder cambios externos en el .txt
        cargarNotas();

        List<Double> listaNotas = obtenerOCrearListaAsignatura(asignaturaLimpia);
        listaNotas.add(nota);

        return guardarNotas();
    }

    /**
     * Guarda todas las asignaturas y sus notas en el archivo .txt con un formato legible.
     *
     * @return true si el guardado fue exitoso; false si ocurrió un error de escritura.
     */
    private boolean guardarNotas() {
        try (BufferedWriter escritor = Files.newBufferedWriter(rutaArchivo, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, List<Double>> entrada : notasPorAsignatura.entrySet()) {
                StringBuilder sb = new StringBuilder();
                sb.append(entrada.getKey()).append(": ");

                List<Double> notas = entrada.getValue();
                for (int i = 0; i < notas.size(); i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    // Se usa Locale.US para guardar siempre con punto decimal
                    sb.append(formatearNota(notas.get(i)));
                }

                escritor.write(sb.toString());
                escritor.newLine();
            }
            return true;
        } catch (IOException e) {
            System.err.println("Error al guardar las notas en el archivo '" + rutaArchivo + "': " + e.getMessage());
            return false;
        }
    }

    /**
     * Calcula y devuelve la nota media general de todas las notas registradas.
     * Además, muestra por consola la media de cada asignatura.
     *
     * @return La media general de todas las notas, o 0.0 si no hay notas registradas.
     */
    public double calcularMedia() {
        cargarNotas();

        double sumaTotal = 0.0;
        int cantidadTotal = 0;

        System.out.println("\n--- Medias por asignatura ---");
        if (notasPorAsignatura.isEmpty()) {
            System.out.println("No hay asignaturas ni notas registradas.");
            return 0.0;
        }

        for (Map.Entry<String, List<Double>> entrada : notasPorAsignatura.entrySet()) {
            List<Double> notas = entrada.getValue();
            if (notas.isEmpty()) {
                System.out.println("- " + entrada.getKey() + ": sin notas");
                continue;
            }

            double sumaAsignatura = 0.0;
            for (double nota : notas) {
                sumaAsignatura += nota;
            }
            double mediaAsignatura = sumaAsignatura / notas.size();
            System.out.printf(Locale.US, "- %s: %.2f (%d %s)%n",
                    entrada.getKey(),
                    mediaAsignatura,
                    notas.size(),
                    notas.size() == 1 ? "nota" : "notas");

            sumaTotal += sumaAsignatura;
            cantidadTotal += notas.size();
        }

        if (cantidadTotal == 0) {
            return 0.0;
        }

        return sumaTotal / cantidadTotal;
    }

    /**
     * Lee el archivo .txt y muestra por consola todas las asignaturas y sus notas.
     */
    public void mostrarNotas() {
        cargarNotas();

        System.out.println("\n--- Notas guardadas (" + rutaArchivo.getFileName() + ") ---");
        if (notasPorAsignatura.isEmpty()) {
            System.out.println("El archivo está vacío. Todavía no hay notas registradas.");
            return;
        }

        for (Map.Entry<String, List<Double>> entrada : notasPorAsignatura.entrySet()) {
            List<Double> notas = entrada.getValue();
            if (notas.isEmpty()) {
                System.out.println("- " + entrada.getKey() + ": (sin notas)");
            } else {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < notas.size(); i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append(formatearNota(notas.get(i)));
                }
                System.out.println("- " + entrada.getKey() + ": " + sb);
            }
        }
    }

    /**
     * Busca la asignatura ignorando mayúsculas/minúsculas para evitar duplicados
     * (por ejemplo, "Matemáticas" y "matemáticas"). Si no existe, la crea.
     */
    private List<Double> obtenerOCrearListaAsignatura(String asignatura) {
        for (Map.Entry<String, List<Double>> entrada : notasPorAsignatura.entrySet()) {
            if (entrada.getKey().equalsIgnoreCase(asignatura)) {
                return entrada.getValue();
            }
        }
        List<Double> nuevaLista = new ArrayList<>();
        notasPorAsignatura.put(asignatura, nuevaLista);
        return nuevaLista;
    }

    /**
     * Comprueba si una nota está dentro del rango permitido [0, 10].
     */
    private boolean esNotaValida(double nota) {
        return !Double.isNaN(nota) && !Double.isInfinite(nota) && nota >= NOTA_MINIMA && nota <= NOTA_MAXIMA;
    }

    /**
     * Formatea una nota con un máximo de dos decimales limpios (ej. 8.5, 7.0, 9.25).
     */
    private String formatearNota(double nota) {
        if (Math.abs(nota * 10 - Math.round(nota * 10)) < 1e-9) {
            return String.format(Locale.US, "%.1f", nota);
        }
        return String.format(Locale.US, "%.2f", nota);
    }

    /**
     * Punto de entrada con el menú interactivo por consola.
     */
    public static void main(String[] args) {
        GestorNotasAlumno gestor = new GestorNotasAlumno(ARCHIVO_POR_DEFECTO);
        // Al iniciar, se asegura de leer/crear el archivo .txt
        gestor.cargarNotas();

        try (Scanner scanner = new Scanner(System.in)) {
            boolean salir = false;

            while (!salir) {
                mostrarMenu();
                String opcionTexto = scanner.nextLine().trim();

                int opcion;
                try {
                    opcion = Integer.parseInt(opcionTexto);
                } catch (NumberFormatException e) {
                    System.out.println("Entrada no válida. Por favor, introduce un número del 1 al 4.");
                    continue;
                }

                switch (opcion) {
                    case 1:
                        gestor.mostrarNotas();
                        break;

                    case 2:
                        anadirNotaDesdeConsola(scanner, gestor);
                        break;

                    case 3:
                        double mediaGeneral = gestor.calcularMedia();
                        System.out.printf(Locale.US, "Media general del alumno: %.2f%n", mediaGeneral);
                        break;

                    case 4:
                        salir = true;
                        System.out.println("Saliendo del gestor de notas. ¡Hasta pronto!");
                        break;

                    default:
                        System.out.println("Opción no válida. Elige una opción entre 1 y 4.");
                        break;
                }
            }
        }
    }

    /**
     * Muestra las opciones del menú principal por consola.
     */
    private static void mostrarMenu() {
        System.out.println("\n=== GESTOR DE NOTAS DEL ALUMNO ===");
        System.out.println("1) Ver notas guardadas");
        System.out.println("2) Añadir una nota a una asignatura");
        System.out.println("3) Calcular y mostrar la media");
        System.out.println("4) Salir");
        System.out.print("Elige una opción: ");
    }

    /**
     * Solicita al usuario la asignatura y la nota, validando los datos introducidos.
     */
    private static void anadirNotaDesdeConsola(Scanner scanner, GestorNotasAlumno gestor) {
        System.out.print("Introduce el nombre de la asignatura: ");
        String asignatura = scanner.nextLine().trim();

        if (asignatura.isEmpty()) {
            System.out.println("Error: el nombre de la asignatura no puede estar vacío.");
            return;
        }
        if (asignatura.contains(":")) {
            System.out.println("Error: el nombre de la asignatura no puede contener ':'.");
            return;
        }

        System.out.print("Introduce la nota (0 a 10): ");
        // Se acepta tanto punto como coma decimal (ej. 8.5 u 8,5)
        String notaTexto = scanner.nextLine().trim().replace(',', '.');

        try {
            double nota = Double.parseDouble(notaTexto);
            if (gestor.anadirNota(asignatura, nota)) {
                System.out.println("Nota guardada correctamente en '" + ARCHIVO_POR_DEFECTO + "'.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: debes introducir un número válido para la nota (por ejemplo, 7.5).");
        }
    }
}
