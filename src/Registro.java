public class Registro {

    private String dominio;
    private String tipo;
    private String valor;
    private int prioridad; // solo MX

    //Para los registros de tipo A y CNAME
    public Registro(String dominio, String tipo, String valor) {
        this.dominio = dominio;
        this.tipo = tipo;
        this.valor = valor;
        this.prioridad = -1;
    }

    //Para los registros de tipo MX
    public Registro(String dominio, String tipo, String host, int prioridad) {
        this.dominio = dominio;
        this.tipo = tipo;
        this.valor = host;
        this.prioridad = prioridad;
    }

    public String getDominio() { return dominio; }
    public String getTipo() { return tipo; }
    public String getValor() { return valor; }
    public int getPrioridad() { return prioridad; }
}
