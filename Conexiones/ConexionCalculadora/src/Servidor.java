
import java.net.*;
import java.io.*;
import java.util.Locale;
import java.util.Scanner;

public class Servidor {

    private Socket socket;
    private ServerSocket serverSocket;
    private DataInputStream bufferDeEntrada = null;
    private DataOutputStream bufferDeSalida = null;
    Scanner escaner = new Scanner(System.in);
    final String COMANDO_TERMINACION = "salir()";

    public void levantarConexion(int puerto) {
        try {
            serverSocket = new ServerSocket(puerto);
            mostrarTexto("Esperando conexión entrante en el puerto " + String.valueOf(puerto) + "...");
            socket = serverSocket.accept();
            mostrarTexto("Conexión establecida con: " + socket.getInetAddress().getHostName() + "\n\n\n");
        } catch (Exception e) {
            mostrarTexto("Error en levantarConexion(): " + e.getMessage());
            System.exit(0);
        }
    }

    public void flujos() {
        try {
            bufferDeEntrada = new DataInputStream(socket.getInputStream());
            bufferDeSalida = new DataOutputStream(socket.getOutputStream());
            bufferDeSalida.flush();
        } catch (IOException e) {
            mostrarTexto("Error en la apertura de flujos");
        }
    }

    public void recibirDatos() {
        String st = "";
        Calculadora calculadora = new Calculadora();

        try {
            enviar(calculadora.mostrarMenu());

            do {
                st = (String) bufferDeEntrada.readUTF();
                mostrarTexto("\n[Cliente] => " + st);
                System.out.print("\n[Usted] => ");
                boolean salir = false;

                while (!salir) {
                    calculadora.mostrarMenu();
                    String opcionTexto = bufferDeEntrada.readUTF();

                    int opcion;
                    try {
                        opcion = Integer.parseInt(opcionTexto);
                    } catch (NumberFormatException e) {
                        System.out.println("Entrada no válida. Por favor, introduce un número del 1 al 4.");
                        continue;
                    }

                    switch (opcion) {
                        case 1:
                            enviar(calculadora.mostrarNotas());
                            break;

                        case 2:
                            enviar("Introduce el nombre del calculadora:");
                            String asignatura = bufferDeEntrada.readUTF().trim();

                            if (asignatura.isEmpty()) {
                                enviar("Error: el nombre del calculadora no puede estar vacío.");
                                break;
                            }
                            if (asignatura.contains(":")) {
                                enviar("Error: el nombre del calculadora no puede contener ':'.");
                                break;
                            }

                            enviar("Introduce la nota (0 a 10):");
                            // Se acepta tanto punto como coma decimal (ej. 8.5 u 8,5)
                            String notaTexto = bufferDeEntrada.readUTF().trim().replace(',', '.');

                            try {
                                double nota = Double.parseDouble(notaTexto);
                                if (calculadora.anadirNota(asignatura, nota)) {
                                    enviar("Nota guardada correctamente en '" + "notas_calculadora.txt" + "'.");
                                } else {
                                    enviar("Error: no se pudo guardar la nota (revisa que esté entre 0 y 10).");
                                }
                            } catch (NumberFormatException e) {
                                enviar("Error: debes introducir un número válido para la nota (por ejemplo, 7.5).");
                            }
                            break;

                        case 3:
                            double mediaGeneral = calculadora.calcularMedia();
                            String mediaString = "Media general del calculadora:\t" + mediaGeneral;
                            enviar(mediaString);
                            break;

                        case 4:
                            salir = true;
                            System.out.println("Saliendo del gestor de notas. ¡Hasta pronto!");
                            break;

                        default:
                            System.out.println("Opción no válida. Elige una opción entre 1 y 4.");
                            cerrarConexion();
                            break;
                    }
                    enviar(calculadora.mostrarMenu());

                }

            } while (!st.equals(COMANDO_TERMINACION));
        } catch (IOException e) {
            cerrarConexion();
        }

    }

    public void enviar(String s) {
        try {
            bufferDeSalida.writeUTF(s);
            bufferDeSalida.flush();
        } catch (IOException e) {
            mostrarTexto("Error en enviar(): " + e.getMessage());
        }
    }

    public static void mostrarTexto(String s) {
        System.out.print(s);
    }

    public void escribirDatos() {
        while (true) {
            System.out.print("[Usted] => ");
            enviar(escaner.nextLine());
        }
    }

    public void cerrarConexion() {
        try {
            bufferDeEntrada.close();
            bufferDeSalida.close();
            socket.close();
        } catch (IOException e) {
            mostrarTexto("Excepción en cerrarConexion(): " + e.getMessage());
        } finally {
            mostrarTexto("Conversación finalizada....");
            System.exit(0);

        }
    }

    public void ejecutarConexion(int puerto) {
        Thread hilo = new Thread(new Runnable() {
            @Override
            public void run() {
                while (true) {
                    try {
                        levantarConexion(puerto);
                        flujos();
                        recibirDatos();
                    } finally {
                        cerrarConexion();
                    }
                }
            }
        });
        hilo.start();
    }

    public static void main(String[] args) throws IOException {

        Servidor s = new Servidor();
        Scanner sc = new Scanner(System.in);

        mostrarTexto("Ingresa el puerto [5050 por defecto]: ");
        String puerto = sc.nextLine();
        if (puerto.length() <= 0) {
            puerto = "5050";
        }
        s.ejecutarConexion(Integer.parseInt(puerto));
        s.escribirDatos();
        s.enviar(Calculadora.mostrarMenu());
    }
}
