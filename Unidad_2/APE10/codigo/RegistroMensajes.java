import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Registro de todos los mensajes intercambiados y de los eventos de la simulacion.
 */
public class RegistroMensajes {

    private static class Entrada {
        final long tiempo;
        final int orden;
        final String texto;

        Entrada(long tiempo, int orden, String texto) {
            this.tiempo = tiempo;
            this.orden = orden;
            this.texto = texto;
        }
    }

    private final List<Entrada> entradas = new ArrayList<>();
    private int election = 0, ok = 0, coordinator = 0;

    public void registrar(long tiempo, Proceso origen, Proceso destino, String tipo, boolean entregado) {
        switch (tipo) {
            case "ELECTION":    election++;    break;
            case "OK":          ok++;          break;
            case "COORDINATOR": coordinator++; break;
        }
        String texto = String.format("%-11s %s -> %s", tipo, origen.nombre(), destino.nombre());
        if (!entregado) {
            texto += "   (sin respuesta: " + destino.nombre() + " inactivo)";
        }
        entradas.add(new Entrada(tiempo, entradas.size(), texto));
    }

    public void evento(long tiempo, String texto) {
        entradas.add(new Entrada(tiempo, entradas.size(), "* " + texto));
    }

    public void imprimir() {
        entradas.sort(Comparator.comparingLong((Entrada e) -> e.tiempo).thenComparingInt(e -> e.orden));
        for (Entrada e : entradas) {
            System.out.printf("  [t=%4d ms] %s%n", e.tiempo, e.texto);
        }
    }

    public int getElection() { return election; }
    public int getOk() { return ok; }
    public int getCoordinator() { return coordinator; }
    public int getTotal() { return election + ok + coordinator; }
}
