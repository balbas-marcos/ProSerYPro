
import java.net.*;
import java.io.*;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Scanner;

public class Servidor {

    private Socket socket;
    private ServerSocket serverSocket;
    private DataInputStream bufferDeEntrada = null;
    private DataOutputStream bufferDeSalida = null;
    Scanner escaner = new Scanner(System.in);
    final String COMANDO_TERMINACION = "salir()";

    private ArrayList<Socket> usuarios_conectados = new ArrayList<Socket>();

    public void levantarConexion(int puerto) {
        try {
            serverSocket = new ServerSocket(puerto);
            mostrarTexto("Esperando conexión entrante en el puerto " + String.valueOf(puerto) + "...");

            socket = serverSocket.accept();
            usuarios_conectados.add(socket);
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

        for (int i = usuarios_conectados.size() - 1; i >= 0; i--) {

            socket = usuarios_conectados.get(i);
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
                            System.out.println("Entrada no válida. Por favor, introduce un número del 1 al 5.");
                            continue;
                        }

                        switch (opcion) {
                            case 1:
                                enviar("El resutlado es: " + operar(opcion));
                                break;

                            case 2:
                                enviar("El resutlado es: " + operar(opcion));
                                break;

                            case 3:
                                enviar("El resutlado es: " + operar(opcion));
                                break;

                            case 4:
                                enviar("El resutlado es: " + operar(opcion));
                                break;

                            case 5:
                                salir = true;
                                System.out.println("Saliendo del gestor de notas. ¡Hasta pronto!");
                                cerrarConexion();
                                break;

                            default:
                                System.out.println("Opción no válida. Elige una opción entre 1 y 5.");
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

    }

    public double operar(int opcion) throws IOException {
        enviar("Introduce el primer número: ");
        double num1 = Double.parseDouble(bufferDeEntrada.readUTF().trim());

        enviar("Introduce el segundo número: ");
        double num2 = Double.parseDouble(bufferDeEntrada.readUTF().trim());

        return Calculadora.operar(opcion, num1, num2);
    }

    public void enviar(String s) {
        for (Socket u : usuarios_conectados) {

            try {
                bufferDeSalida.writeUTF(s);
                bufferDeSalida.flush();
            } catch (IOException e) {
                mostrarTexto("Error en enviar(): " + e.getMessage());
            }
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
