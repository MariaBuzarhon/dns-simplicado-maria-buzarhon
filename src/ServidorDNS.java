import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ServidorDNS {

    private static final int PUERTO = 8888;

    private int clientesConectados = 0;

    private synchronized void clienteConectado() {
        clientesConectados++;
        System.out.println("Clientes conectados: " + clientesConectados);
    }

    private synchronized void clienteDesconectado() {
        if (clientesConectados > 0) {
            clientesConectados--;
        }
        System.out.println("Clientes conectados: " + clientesConectados);
    }

    //Se podrán conectar como mucho 5 clientes a la vez
    private ExecutorService pool = Executors.newFixedThreadPool(5);

    private HashMap<String, List<Registro>> registrosDNS = new HashMap<>();

    public static void main(String[] args) {
        ServidorDNS server = new ServidorDNS();
        server.iniciar();
    }

    public void iniciar() {
        cargarArchivo("src/Registros.txt");

        try (ServerSocket serverSocket = new ServerSocket(PUERTO)) {
            System.out.println("Servidor DNS listo, esperando conexiones...");

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("Nuevo cliente conectado");

                pool.execute(() -> MenuDelCliente(socket));
            }

        } catch (IOException e) {
            System.out.println("Error en servidor: " + e.getMessage());
        }
    }


    private void MenuDelCliente(Socket socket) {

        try (
                BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter salida = new PrintWriter(socket.getOutputStream(), true)
        ) {

            salida.println("¿Cuál es tu nombre?");
            String nombre = entrada.readLine();

            System.out.println("Nuevo cliente: " + nombre);
            clienteConectado();

            String linea;

            while ((linea = entrada.readLine()) != null) {

                try {
                    if (linea.equalsIgnoreCase("EXIT")) {
                        salida.println("Cerrando conexión...¡Hasta pronto!");
                        break;
                    }

                    if (linea.startsWith("LOOKUP")) {
                        comandoLookUp(linea, salida);
                    }
                    else if (linea.equalsIgnoreCase("LIST")) {
                        comandoList(salida);
                    }
                    else if (linea.toUpperCase().startsWith("REGISTER")) {
                        comandoRegister(linea, salida);
                    }
                    else {
                        salida.println("400 Bad request");
                    }

                } catch (Exception e) {
                    salida.println("500 Server error");
                }
            }

            System.out.println("Cliente " + nombre + " desconectado.");

        } catch (IOException e) {
            System.out.println("Cliente desconectado");
        } catch (Exception e) {
            System.out.println("Error atendiendo cliente: " + e.getMessage());
        } finally {
            clienteDesconectado();
            try { socket.close(); } catch (Exception ignored) {}
        }
    }


    private void cargarArchivo(String nombreArchivo) {

        try (BufferedReader br = new BufferedReader(new FileReader(nombreArchivo))) {
            String linea;

            while ((linea = br.readLine()) != null) {
                String[] partes = linea.split(" ");

                if (partes.length <3)
                    continue;

                String dominio = partes[0];
                String tipo = partes[1];

                Registro registro;

                if(tipo.equalsIgnoreCase("MX")){

                    if(partes.length != 4) continue;
                    int prioridad = Integer.parseInt(partes[2]);
                    String host = partes[3];
                    registro = new Registro(dominio, tipo, host, prioridad);

                } else {
                    String valor = partes[2];
                    registro = new Registro(dominio, tipo, valor);
                }
                registrosDNS.computeIfAbsent(dominio, n -> new ArrayList<>()).add(registro);
            }

            System.out.println("Archivo txt cargado correctamente.");

        } catch (IOException e) {
            System.out.println("Error al leer el archivo txt: " + e.getMessage());
        }
    }

    private void comandoLookUp(String linea, PrintWriter salida) {
        String[] partes = linea.split(" ");
        if (partes.length != 3) {
            salida.println("400 Bad request");
            return;
        }

        String tipo = partes[1];
        String dominio = partes[2];

        if (!registrosDNS.containsKey(dominio)) {
            salida.println("404 Not Found");
            return;
        }

        List<Registro> encontrados = new ArrayList<>();
        for (Registro registro : registrosDNS.get(dominio)) {
            if (registro.getTipo().equalsIgnoreCase(tipo)) {
                encontrados.add(registro);
            }
        }

        if (encontrados.isEmpty()) {
            salida.println("404 Not Found");
            return;
        }

        if (tipo.equalsIgnoreCase("MX")) {
            encontrados.sort(Comparator.comparingInt(Registro::getPrioridad));
            for (Registro registro : encontrados) {
                salida.println("200 " + registro.getPrioridad() + " " + registro.getValor());
            }
        } else {
            for (Registro registro : encontrados) {
                salida.println("200 " + registro.getValor());
            }
        }
    }

    private void comandoList(PrintWriter salida) {

        salida.println("150 Inicio listado");

        for (String dominio : registrosDNS.keySet()) {
            for (Registro registro : registrosDNS.get(dominio)) {
                if (registro.getTipo().equalsIgnoreCase("MX")) {
                    salida.println(dominio + " MX " + registro.getPrioridad() + " " + registro.getValor());
                } else {
                    salida.println(dominio + " " + registro.getTipo() + " " + registro.getValor());
                }
            }
        }
        salida.println("226 Fin listado");
    }

    private void comandoRegister(String linea, PrintWriter salida) {
        String[] partes = linea.split(" ");

        if (partes.length < 4) {
            salida.println("400 Bad request");
            return;
        }

        String dominio = partes[1];
        String tipo = partes[2];

        Registro registro;

        if(tipo.equalsIgnoreCase("MX")){
            if (partes.length!=5){
                salida.println("400 Bad request");
                return;
            }

            int prioridad = Integer.parseInt(partes[3]);
            String host = partes[4];

            registro = new Registro(dominio, tipo, host, prioridad);
        }  else {
            String valor = partes[3];
            registro = new Registro(dominio, tipo, valor);
        }

        registrosDNS.computeIfAbsent(dominio, n -> new ArrayList<>()).add(registro);

        guardarNuevoRegistroEnArchivo(registro);

        salida.println("200 Record added");
    }

    private void guardarNuevoRegistroEnArchivo(Registro registro){
        try(FileWriter fw = new FileWriter("src/Registros.txt", true)){
            if(registro.getTipo().equalsIgnoreCase("MX")){
                fw.write(registro.getDominio()+" "+registro.getTipo()+" "+registro.getPrioridad()+" "+registro.getValor()+"\n");
            } else {
                fw.write(registro.getDominio()+" "+registro.getTipo()+" "+registro.getValor()+"\n");
            }}catch(IOException e){
            e.printStackTrace();
        }
    }
}
