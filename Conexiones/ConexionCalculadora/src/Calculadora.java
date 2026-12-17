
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
 * Programa para gestionar las notas de distintos alumnos, persistiendo los
 * datos en un archivo de texto (.txt). Formato por línea: "Nombre del Alumno:
 * 8.5, 7.0"
 */
public class Calculadora implements Runnable {
    @Override
    public void run() {

    }
    public static String mostrarMenu() {
        return "\n=== GESTOR DE NOTAS DE ALUMNOS ===\n"
                + "1) Sumar\n"
                + "2) Restar\n"
                + "3) Multiplicar\n"
                + "4) Dividir\n"
                + "5) Salir\n"
                + "Elige una opción: ";
    }
    
    
    /**
     * Realiza la operación indicada sobre los dos números recibidos.
     *
     * @param opcion 1) Sumar, 2) Restar, 3) Multiplicar, 4) Dividir.
     * @param num1 Primer operando.
     * @param num2 Segundo operando.
     * @return El resultado de la operación.
     * @throws IllegalArgumentException Si la opción no es válida.
     */
    public static double operar(int opcion, double num1, double num2) {
        switch (opcion) {
            case 1:
                return num1 + num2;
            case 2:
                return num1 - num2;
            case 3:
                return num1 * num2;
            case 4:
                return num1 / num2;
            default:
                throw new IllegalArgumentException("Opción no válida: " + opcion);
        }
    }
}
