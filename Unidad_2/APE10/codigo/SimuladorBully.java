import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Simulacion del Algoritmo Bully con tiempo simulado.
 * LATENCIA: tiempo que tarda un mensaje en llegar.
 * TIMEOUT : tiempo que un proceso espera una respuesta antes de asumir una falla.
 */
public class SimuladorBully {

    public static final int LATENCIA = 10; // ms
    public static final int TIMEOUT = 50;  // ms

    private final List<Proceso> procesos = new ArrayList<>();
    private final RegistroMensajes registro = new RegistroMensajes();
    private int nuevoCoordinador = -1;
    private long tiempoConvergencia = 0;

    /** Crea los procesos P1..Pn y define a Pn como coordinador inicial. */
    public SimuladorBully(int n) {
        for (int i = 1; i <= n; i++) {
            procesos.add(new Proceso(i));
        }
        for (Proceso p : procesos) {
            p.setCoordinador(n);
        }
    }

    public Proceso get(int id) { return procesos.get(id - 1); }
    public List<Proceso> getProcesos() { return procesos; }
    public RegistroMensajes getRegistro() { return registro; }
    public int getNuevoCoordinador() { return nuevoCoordinador; }
    public long getTiempoConvergencia() { return tiempoConvergencia; }

    public void fallar(int id, long t) {
        get(id).setActivo(false);
        registro.evento(t, "P" + id + " falla (queda INACTIVO)");
    }

    /** El detector intenta comunicarse con el coordinador; al no responder, detecta la falla. */
    public long detectarFalla(int detectorId, long t) {
        Proceso detector = get(detectorId);
        Proceso coord = get(detector.getCoordinador());
        registro.evento(t, detector.nombre() + " consulta al coordinador " + coord.nombre() + "...");
        long tDeteccion = t + TIMEOUT;
        registro.evento(tDeteccion, detector.nombre() + " no recibe respuesta en " + TIMEOUT
                + " ms -> DETECTA LA FALLA de " + coord.nombre());
        return tDeteccion;
    }

    /**
     * Ejecuta la eleccion iniciada por 'iniciadorId' en el instante tInicio.
     * Cada proceso que responde OK inicia a su vez su propia eleccion (una sola vez).
     * @return ID del nuevo coordinador.
     */
    public int eleccion(int iniciadorId, long tInicio) {
        PriorityQueue<long[]> cola = new PriorityQueue<>(
                (a, b) -> a[0] != b[0] ? Long.compare(a[0], b[0]) : Long.compare(a[1], b[1]));
        Set<Integer> yaIniciaron = new HashSet<>();
        cola.add(new long[]{tInicio, iniciadorId});

        while (!cola.isEmpty()) {
            long[] sig = cola.poll();
            long t = sig[0];
            Proceso p = get((int) sig[1]);
            if (!p.isActivo() || !yaIniciaron.add(p.getId())) {
                continue;
            }
            registro.evento(t, p.nombre() + " inicia ELECCION");

            boolean recibioOk = false;
            for (Proceso superior : procesos) {
                if (superior.getId() <= p.getId()) continue;
                if (p.enviarMensaje(superior, "ELECTION", registro, t)) {
                    superior.enviarMensaje(p, "OK", registro, t + LATENCIA);
                    recibioOk = true;
                    cola.add(new long[]{t + LATENCIA, superior.getId()});
                }
            }

            if (recibioOk) {
                registro.evento(t + 2L * LATENCIA, p.nombre() + " recibe OK -> se retira y espera COORDINATOR");
            } else {
                // Nadie con ID mayor respondio: este proceso gana la eleccion
                boolean tieneSuperiores = p.getId() < procesos.size();
                long tGana = tieneSuperiores ? t + TIMEOUT : t;
                if (tieneSuperiores) {
                    registro.evento(tGana, p.nombre() + " no recibe OK en " + TIMEOUT + " ms -> GANA la eleccion");
                } else {
                    registro.evento(tGana, p.nombre() + " no tiene procesos con ID mayor -> GANA la eleccion");
                }
                p.setCoordinador(p.getId());
                for (Proceso inferior : procesos) {
                    if (inferior.getId() >= p.getId()) continue;
                    if (p.enviarMensaje(inferior, "COORDINATOR", registro, tGana)) {
                        inferior.setCoordinador(p.getId());
                    }
                }
                nuevoCoordinador = p.getId();
                tiempoConvergencia = tGana + LATENCIA;
                registro.evento(tiempoConvergencia, "Todos los procesos activos reconocen a "
                        + p.nombre() + " como COORDINADOR");
            }
        }
        return nuevoCoordinador;
    }

    public void imprimirProcesos() {
        for (Proceso p : procesos) {
            System.out.println("  " + p);
        }
    }
}
