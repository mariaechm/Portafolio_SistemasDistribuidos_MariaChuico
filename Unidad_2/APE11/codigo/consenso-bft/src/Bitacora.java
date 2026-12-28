import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Registro de mensajes y eventos del nodo. Se imprime en consola (docker logs)
 * y se guarda en memoria para consultarlo con GET /log.
 */
public class Bitacora {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private final String prefijo;
    private final Deque<String> lineas = new ArrayDeque<>();
    private static final int MAX = 2000;

    public Bitacora(String prefijo) {
        this.prefijo = prefijo;
    }

    public synchronized void log(String categoria, String texto) {
        String linea = String.format("[%s] %-11s %s", LocalTime.now().format(HORA), categoria, texto);
        System.out.println(prefijo + " " + linea);
        lineas.addLast(linea);
        if (lineas.size() > MAX) lineas.removeFirst();
    }

    public synchronized List<String> filtrar(String categoria) {
        List<String> r = new ArrayList<>();
        for (String l : lineas) {
            if (categoria == null || categoria.isEmpty() || l.contains(" " + categoria)) r.add(l);
        }
        return r;
    }
}
