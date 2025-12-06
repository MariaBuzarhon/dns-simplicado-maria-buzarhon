import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClienteDNS {

    private static final String HOST = "localhost";
    private static final int PUERTO = 8888;

    public static void main(String[] args) {

        try (Socket socket = new Socket(HOST, PUERTO)) {

            System.out.println("Conectado al servidor DNS.");

            BufferedReader teclado = new BufferedReader(new InputStreamReader(System.in));
            BufferedReader entradaServidor = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter salidaServidor = new PrintWriter(socket.getOutputStream(), true);

            String linea;

            while (true) {

                System.out.print("-> ");
                linea = teclado.readLine();

                if (linea == null) break;

                salidaServidor.println(linea);

                if (linea.equalsIgnoreCase("EXIT"))
                    break;

                if (linea.equalsIgnoreCase("LIST")) {
                    String resp;
                    while ((resp = entradaServidor.readLine()) != null) {
                        System.out.println(resp);
                        if (resp.startsWith("226")) {
                            break;
                        }
                    }
                    continue;
                }

                if (linea.toUpperCase().startsWith("LOOKUP")) {
                    String resp;
                    while ((resp = entradaServidor.readLine()) != null) {
                        if (resp.startsWith("200")) {
                            System.out.println(resp);
                        } else {
                            System.out.println(resp);
                            break;
                        }
                    }
                    continue;
                }

                String respuesta = entradaServidor.readLine();
                if (respuesta == null) break;
                System.out.println(respuesta);
            }

            System.out.println("Cliente desconectado. Hasta pronto");

        } catch (IOException e) {
            System.out.println("Se ha producido un error en el cliente: " + e.getMessage());
        }
    }
}