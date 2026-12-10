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

/**
 * Programa para gestionar las notas de distintos alumnos,
 * persistiendo los datos en un archivo de texto (.txt).
 * Formato por línea: "Nombre del Alumno: 8.5, 7.0"
 */
public class GestorNotasAlumno implements Runnable{

    private static final String ARCHIVO_POR_DEFECTO = "notas_alumno.txt";
    private static final double NOTA_MINIMA = 0.0;
    private static final double NOTA_MAXIMA = 10.0;

    private final Path rutaArchivo;
    // Mantiene el orden en que se registran los alumnos
    private final Map<String, List<Double>> notasPorAlumno;

    public GestorNotasAlumno() {
        this(ARCHIVO_POR_DEFECTO);
    }

    public GestorNotasAlumno(String nombreArchivo) {
        this.rutaArchivo = Paths.get(nombreArchivo);
        this.notasPorAlumno = new LinkedHashMap<>();
    }

    
     @Override
    public void run() {
        
    }
    public void cargarNotas() {
        notasPorAlumno.clear();

        try {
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
                        continue;
                    }

                    int indiceDosPuntos = lineaLimpia.indexOf(':');
                    if (indiceDosPuntos <= 0) {
                        System.out.println("Aviso: formato inválido en la línea " + numeroLinea + " del archivo.");
                        continue;
                    }

                    String alumno = lineaLimpia.substring(0, indiceDosPuntos).trim();
                    String textoNotas = lineaLimpia.substring(indiceDosPuntos + 1).trim();

                    List<Double> listaNotas = obtenerOCrearListaAlumno(alumno);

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
     * Añade una nueva nota a un alumno (si no existe, lo crea) y actualiza el archivo .txt.
     */
    public boolean anadirNota(String alumno, double nota) {
        if (alumno == null || alumno.trim().isEmpty()) {
            System.out.println("Error: el nombre del alumno no puede estar vacío.");
            return false;
        }

        String alumnoLimpio = alumno.trim();
        if (alumnoLimpio.contains(":")) {
            System.out.println("Error: el nombre del alumno no puede contener el carácter ':'.");
            return false;
        }

        if (!esNotaValida(nota)) {
            System.out.printf(Locale.US, "Error: la nota debe estar entre %.1f y %.1f.%n", NOTA_MINIMA, NOTA_MAXIMA);
            return false;
        }

        cargarNotas();

        List<Double> listaNotas = obtenerOCrearListaAlumno(alumnoLimpio);
        listaNotas.add(nota);

        return guardarNotas();
    }

    private boolean guardarNotas() {
        try (BufferedWriter escritor = Files.newBufferedWriter(rutaArchivo, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, List<Double>> entrada : notasPorAlumno.entrySet()) {
                StringBuilder sb = new StringBuilder();
                sb.append(entrada.getKey()).append(": ");

                List<Double> notas = entrada.getValue();
                for (int i = 0; i < notas.size(); i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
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
     * Calcula y muestra la media de cada alumno y devuelve la media global.
     */
    public double calcularMedia() {
        cargarNotas();

        double sumaTotal = 0.0;
        int cantidadTotal = 0;

        System.out.println("\n--- Medias por alumno ---");
        if (notasPorAlumno.isEmpty()) {
            System.out.println("No hay alumnos ni notas registradas.");
            return 0.0;
        }

        for (Map.Entry<String, List<Double>> entrada : notasPorAlumno.entrySet()) {
            List<Double> notas = entrada.getValue();
            if (notas.isEmpty()) {
                System.out.println("- " + entrada.getKey() + ": sin notas");
                continue;
            }

            double sumaAlumno = 0.0;
            for (double nota : notas) {
                sumaAlumno += nota;
            }
            double mediaAlumno = sumaAlumno / notas.size();
            System.out.printf(Locale.US, "- %s: %.2f (%d %s)%n",
                    entrada.getKey(),
                    mediaAlumno,
                    notas.size(),
                    notas.size() == 1 ? "nota" : "notas");

            sumaTotal += sumaAlumno;
            cantidadTotal += notas.size();
        }

        if (cantidadTotal == 0) {
            return 0.0;
        }

        return sumaTotal / cantidadTotal;
    }

    /**
     * Lee el archivo .txt y devuelve un texto con todos los alumnos y sus notas.
     */
    public String mostrarNotas() {
        cargarNotas();

        StringBuilder salida = new StringBuilder();
        salida.append("\n--- Notas guardadas (").append(rutaArchivo.getFileName()).append(") ---\n");

        if (notasPorAlumno.isEmpty()) {
            salida.append("El archivo está vacío. Todavía no hay notas registradas.\n");
            return salida.toString();
        }

        for (Map.Entry<String, List<Double>> entrada : notasPorAlumno.entrySet()) {
            List<Double> notas = entrada.getValue();
            salida.append("- ").append(entrada.getKey()).append(": ");

            if (notas.isEmpty()) {
                salida.append("(sin notas)\n");
            } else {
                for (int i = 0; i < notas.size(); i++) {
                    if (i > 0) {
                        salida.append(", ");
                    }
                    salida.append(formatearNota(notas.get(i)));
                }
                salida.append("\n");
            }
        }

        return salida.toString();
    }

    private List<Double> obtenerOCrearListaAlumno(String alumno) {
        for (Map.Entry<String, List<Double>> entrada : notasPorAlumno.entrySet()) {
            if (entrada.getKey().equalsIgnoreCase(alumno)) {
                return entrada.getValue();
            }
        }
        List<Double> nuevaLista = new ArrayList<>();
        notasPorAlumno.put(alumno, nuevaLista);
        return nuevaLista;
    }

    private boolean esNotaValida(double nota) {
        return !Double.isNaN(nota) && !Double.isInfinite(nota) && nota >= NOTA_MINIMA && nota <= NOTA_MAXIMA;
    }

    private String formatearNota(double nota) {
        if (Math.abs(nota * 10 - Math.round(nota * 10)) < 1e-9) {
            return String.format(Locale.US, "%.1f", nota);
        }
        return String.format(Locale.US, "%.2f", nota);
    }

    public static String mostrarMenu() {
        return "\n=== GESTOR DE NOTAS DE ALUMNOS ===\n"
                + "1) Ver notas guardadas\n"
                + "2) Añadir una nota a un alumno\n"
                + "3) Calcular y mostrar la media\n"
                + "4) Salir\n"
                + "Elige una opción: ";
    }
}