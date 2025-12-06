import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;

public class ServidorDNS {

    private static final int PUERTO = 8888;

    private HashMap<String, List<Registro>> registrosDNS = new HashMap<>();

    public static void main(String[] args) {
        ServidorDNS server = new ServidorDNS();
        server.iniciar();
    }

    public void iniciar() {
        cargarArchivo("src/Registros.txt");

        try (ServerSocket serverSocket = new ServerSocket(PUERTO)) {
            System.out.println("Esperando conexión...");

            Socket socket = serverSocket.accept();
            System.out.println("Se ha conectado un cliente.");

            BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter salida = new PrintWriter(socket.getOutputStream(), true);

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

            socket.close();

        } catch (IOException e) {
            System.out.println("Error en el servidor: " + e.getMessage());
        }
    }

    private void cargarArchivo(String nombreArchivo) {

        try (BufferedReader br = new BufferedReader(new FileReader(nombreArchivo))) {
            String linea;

            //MX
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

                //A, CNAME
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
        for (Registro r : registrosDNS.get(dominio)) {
            if (r.getTipo().equalsIgnoreCase(tipo)) {
                encontrados.add(r);
            }
        }

        if (encontrados.isEmpty()) {
            salida.println("404 Not Found");
            return;
        }

        if (tipo.equalsIgnoreCase("MX")) {
            encontrados.sort(Comparator.comparingInt(Registro::getPrioridad));
            for (Registro r : encontrados) {
                salida.println("200 " + r.getPrioridad() + " " + r.getValor());
            }
        } else {
            for (Registro r : encontrados) {
                salida.println("200 " + r.getValor());
            }
        }
    }

    private void comandoList(PrintWriter salida) {

        salida.println("150 Inicio listado");

        for (String dominio : registrosDNS.keySet()) {
            for (Registro r : registrosDNS.get(dominio)) {
                if (r.getTipo().equalsIgnoreCase("MX")) {
                    salida.println(dominio + " MX " + r.getPrioridad() + " " + r.getValor());
                } else {
                    salida.println(dominio + " " + r.getTipo() + " " + r.getValor());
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

    private void guardarNuevoRegistroEnArchivo(Registro r){
        try(FileWriter fw = new FileWriter("src/Registros.txt", true)){
            if(r.getTipo().equalsIgnoreCase("MX")){
                fw.write(r.getDominio()+" "+r.getTipo()+" "+r.getPrioridad()+" "+r.getValor()+"\n");
            } else {
                fw.write(r.getDominio()+" "+r.getTipo()+" "+r.getValor()+"\n");
            }}catch(IOException e){
            e.printStackTrace();
        }
    }
}

