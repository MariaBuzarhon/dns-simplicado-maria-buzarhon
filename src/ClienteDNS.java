import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class ClienteDNS {

    public static void main(String[] args) {

        try (Socket socket = new Socket("localhost", 8888)) {

            BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter salida = new PrintWriter(socket.getOutputStream(), true);

            Scanner sc = new Scanner(System.in);

            System.out.println(entrada.readLine());

            String nombre = sc.nextLine();
            salida.println(nombre);

            while (true) {
                System.out.print("-> ");
                String cmd = sc.nextLine();
                salida.println(cmd);

                if (cmd.equalsIgnoreCase("EXIT"))
                    break;

                String respuesta;

                if (cmd.equalsIgnoreCase("LIST")) {
                    while ((respuesta = entrada.readLine()) != null) {
                        System.out.println(respuesta);
                        if (respuesta.startsWith("226")) break; // Fin de listado
                    }
                } else {
                    //Para LOOKUP MX
                    if (cmd.toUpperCase().startsWith("LOOKUP MX")) {
                        while ((respuesta = entrada.readLine()) != null) {
                            if (respuesta.startsWith("200")) {
                                String[] partes = respuesta.split(" ", 3);
                                System.out.println("   -> " + partes[1] + " → " + partes[2]);
                            } else {
                                System.out.println(respuesta);
                            }
                            if (!entrada.ready()) break;
                        }
                    } else {
                        //Para otros comandos
                        while ((respuesta = entrada.readLine()) != null) {
                            System.out.println(respuesta);
                            break;
                        }
                    }
                }
            }

        } catch (Exception e) {
            System.out.println("Error cliente: " + e.getMessage());
        }
    }
}
