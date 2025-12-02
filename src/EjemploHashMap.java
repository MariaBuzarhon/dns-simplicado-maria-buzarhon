import java.lang.module.ResolutionException;
import java.util.ArrayList;
import java.util.HashMap;

public class EjemploHashMap {
    HashMap<String, ArrayList<Registro>> registros;
    public EjemploHashMap() {
    registros = new HashMap<String, ArrayList<Registro>>();

    Registro r1 = new Registro("google.com", "A", "123.14.25.21");

    registros.put("google.com", new ArrayList<Registro>());
    //como google.com ya existe como clave en mi diccionario, podemos comprobar si ya existe
    registros.get("google.com").add(r1);

    //dame el registro tipo a de google.com
    ArrayList<Registro> entradas = registros.get("google.com");
        for( int i = 0; i < entradas.size(); i++ ) {
            System.out.println( entradas.get(i));
        }
    }
}
