/**
 * Parte 2: Implementacion basica.
 * Representa un proceso (nodo) del sistema distribuido.
 */
public class Proceso {

    private final int id;          // ID unico
    private boolean activo;        // Estado: activo o inactivo
    private int coordinador;       // ID del coordinador que conoce este proceso

    public Proceso(int id) {
        this.id = id;
        this.activo = true;
        this.coordinador = -1;
    }

    public int getId() { return id; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public int getCoordinador() { return coordinador; }
    public void setCoordinador(int coordinador) { this.coordinador = coordinador; }

    /**
     * Funcion para enviar mensajes.
     * El mensaje queda registrado y solo se entrega si el destino esta activo.
     * @return true si el destino recibio el mensaje.
     */
    public boolean enviarMensaje(Proceso destino, String tipo, RegistroMensajes registro, long tiempo) {
        boolean entregado = destino.isActivo();
        registro.registrar(tiempo, this, destino, tipo, entregado);
        return entregado;
    }

    public String nombre() { return "P" + id; }

    @Override
    public String toString() {
        String estado = activo ? "ACTIVO" : "INACTIVO";
        String rol = (activo && coordinador == id) ? "  <-- COORDINADOR" : "";
        return nombre() + " [" + estado + "]" + rol;
    }
}
