import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Nodo de consenso que acompana a un microservicio del LMS.
 *
 *  - Eleccion de coordinador con el Algoritmo Bully (ELECTION / OK / COORDINATOR).
 *  - Votacion de la transaccion "Aprobar inscripcion" (SI / NO).
 *  - Si BIZANTINO=true, envia SI a algunos nodos y NO a otros.
 *  - El nodo que gana Bully actua como coordinador (ver Coordinador.java).
 *
 * Configuracion por variables de entorno:
 *   NODO_ID, SERVICIO, PUERTO, PEERS ("1=http://host:9101,2=http://host:9102,..."),
 *   BIZANTINO (true/false), VALIDACION (api/simulada), USUARIOS_URL, CURSOS_URL,
 *   SERVICIO_HEALTH_URL (health del microservicio que acompana), RESULTADOS (carpeta).
 */
public class NodoBFT {

    static final long TIMEOUT_MENSAJE = 800;     // ms que se espera una respuesta
    static final long TIMEOUT_COORDINATOR = 4000; // ms que se espera el anuncio COORDINATOR
    static final long PERIODO_LATIDO = 3000;      // ms entre comprobaciones del coordinador
    static final long TIMEOUT_VOTOS = 3000;       // ms que se esperan los votos de una ronda

    final int id;
    final String servicio;
    final int puerto;
    final Map<Integer, String> peers;   // id -> url (sin el propio nodo)
    final String healthUrl;
    final Bitacora log;
    final Validador validador;
    final Coordinador coordinador;

    volatile boolean activo = true;
    volatile boolean bizantino;
    volatile int coordinadorId = -1;
    final AtomicInteger epocaCoordinador = new AtomicInteger();
    final AtomicBoolean enEleccion = new AtomicBoolean(false);
    final AtomicInteger mensajesBully = new AtomicInteger();

    final ExecutorService hilos = Executors.newCachedThreadPool();
    final ScheduledExecutorService reloj = Executors.newSingleThreadScheduledExecutor();
    final Random rnd = new Random();

    /** Votos recibidos por ronda: ronda -> (emisor -> voto). */
    final Map<Integer, Map<Integer, String>> votos = new ConcurrentHashMap<>();

    public static void main(String[] args) throws IOException {
        System.setProperty("java.awt.headless", "true"); // las graficas se generan como PNG
        new NodoBFT().iniciar();
    }

    NodoBFT() {
        id = Integer.parseInt(env("NODO_ID", "1"));
        servicio = env("SERVICIO", "nodo-" + id);
        puerto = Integer.parseInt(env("PUERTO", String.valueOf(9100 + id)));
        bizantino = Boolean.parseBoolean(env("BIZANTINO", "false"));
        healthUrl = env("SERVICIO_HEALTH_URL", "");
        peers = new TreeMap<>();
        for (String par : env("PEERS", "").split(",")) {
            String[] kv = par.trim().split("=", 2);
            if (kv.length == 2 && !kv[0].isBlank()) {
                int pid = Integer.parseInt(kv[0].trim());
                if (pid != id) peers.put(pid, kv[1].trim().replaceAll("/+$", ""));
            }
        }
        log = new Bitacora("P" + id + " " + servicio + " |");
        validador = new Validador(env("VALIDACION", "simulada"),
                env("USUARIOS_URL", "http://ms-usuarios:3004"),
                env("CURSOS_URL", "http://ms-cursos:8081"), log);
        coordinador = new Coordinador(this, env("RESULTADOS", "resultados"));
    }

    static String env(String k, String porDefecto) {
        String v = System.getenv(k);
        return v == null || v.isBlank() ? porDefecto : v;
    }

    String nombre() { return "P" + id; }

    void iniciar() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(puerto), 0);
        server.setExecutor(Executors.newFixedThreadPool(32));

        // ----- Bully -----
        ruta(server, "/bully/election", this::recibirElection);
        ruta(server, "/bully/coordinator", this::recibirCoordinator);
        ruta(server, "/ping", ex -> Http.texto(ex, 200, "PONG"));
        // ----- Votacion -----
        ruta(server, "/bft/iniciar", this::recibirInicioRonda);
        ruta(server, "/bft/voto", this::recibirVoto);
        // ----- Estado y administracion -----
        ruta(server, "/estado", ex -> Http.texto(ex, 200, estadoTexto()));
        ruta(server, "/log", ex -> Http.texto(ex, 200, String.join("\n", log.filtrar(Http.params(ex).get("tipo")))));
        ruta(server, "/admin/bizantino", this::cambiarBizantino);
        server.createContext("/admin/apagar", ex -> {
            activo = false;
            log.log("ESTADO", nombre() + " queda INACTIVO (falla simulada)");
            Http.texto(ex, 200, "INACTIVO");
        });
        server.createContext("/admin/encender", ex -> {
            boolean estabaApagado = !activo;
            activo = true;
            Http.texto(ex, 200, "ACTIVO");
            if (estabaApagado) {
                log.log("ESTADO", nombre() + " se recupera (ACTIVO)");
                iniciarEleccion("se recupero de una falla");
            }
        });
        // ----- Coordinador, panel y experimentos -----
        coordinador.registrarRutas(server);

        server.start();
        log.log("INICIO", nombre() + " (" + servicio + ") escuchando en el puerto " + puerto
                + " | peers=" + peers.keySet() + " | bizantino=" + bizantino
                + " | validacion=" + validador.getModo());

        // Al arrancar, el nodo inicia una eleccion (un proceso que se une o se recupera lo hace).
        reloj.schedule(() -> {
            if (coordinadorId == -1) iniciarEleccion("arranque del nodo");
        }, 1500 + 150L * id, TimeUnit.MILLISECONDS);
        reloj.scheduleAtFixedRate(this::latido, 6000, PERIODO_LATIDO, TimeUnit.MILLISECONDS);
    }

    /** Envuelve un handler: si el nodo esta INACTIVO (falla simulada) responde 503. */
    void ruta(HttpServer server, String ruta, HttpHandler h) {
        server.createContext(ruta, ex -> {
            try {
                if (!activo) {
                    Http.texto(ex, 503, "INACTIVO");
                    return;
                }
                h.handle(ex);
            } catch (Exception e) {
                Http.texto(ex, 500, "error: " + e.getMessage());
            } finally {
                ex.close();
            }
        });
    }

    String estadoTexto() {
        return "id=" + id + ";servicio=" + servicio + ";activo=" + activo + ";coordinador=" + coordinadorId
                + ";bizantino=" + bizantino + ";validacion=" + validador.getModo()
                + ";microservicio=" + estadoMicroservicio();
    }

    /** Health del microservicio del LMS que acompana este nodo (solo informativo). */
    String estadoMicroservicio() {
        if (healthUrl.isBlank()) return "sin-configurar";
        Http.Respuesta r = Http.get(healthUrl, 1000);
        return r.ok() ? "UP" : (r.codigo() == -1 ? "sin-respuesta" : "HTTP-" + r.codigo());
    }

    // =====================================================================
    // ALGORITMO BULLY
    // =====================================================================

    void latido() {
        if (!activo || enEleccion.get()) return;
        int c = coordinadorId;
        if (c == id) return;
        if (c == -1) {
            iniciarEleccion("no hay coordinador conocido");
            return;
        }
        String url = peers.get(c);
        Http.Respuesta r = url == null ? new Http.Respuesta(-1, "") : Http.get(url + "/ping", TIMEOUT_MENSAJE);
        if (!r.ok()) {
            log.log("FALLA", nombre() + " no recibe respuesta del coordinador P" + c
                    + " en " + TIMEOUT_MENSAJE + " ms -> DETECTA LA FALLA");
            iniciarEleccion("falla del coordinador P" + c);
        }
    }

    void iniciarEleccion(String motivo) {
        if (!activo || !enEleccion.compareAndSet(false, true)) return;
        hilos.submit(() -> {
            try {
                for (int intento = 1; intento <= 3 && activo; intento++) {
                    if (eleccion(motivo)) return;
                }
            } finally {
                enEleccion.set(false);
            }
        });
    }

    /** @return true cuando termina con un coordinador conocido. */
    boolean eleccion(String motivo) {
        log.log("ELECCION", nombre() + " inicia ELECCION (" + motivo + ")");
        int epoca = epocaCoordinador.get();
        List<Integer> superiores = new ArrayList<>();
        for (int pid : peers.keySet()) if (pid > id) superiores.add(pid);

        List<java.util.concurrent.Future<Boolean>> respuestas = new ArrayList<>();
        for (int pid : superiores) {
            respuestas.add(hilos.submit(() -> {
                log.log("ELECTION", nombre() + " -> P" + pid);
                mensajesBully.incrementAndGet();
                Http.Respuesta r = Http.post(peers.get(pid) + "/bully/election?desde=" + id, TIMEOUT_MENSAJE);
                if (r.ok()) {
                    mensajesBully.incrementAndGet();
                    log.log("OK", "P" + pid + " -> " + nombre());
                    return true;
                }
                log.log("ELECTION", nombre() + " -> P" + pid + "   (sin respuesta: P" + pid + " inactivo)");
                return false;
            }));
        }
        boolean recibioOk = false;
        for (var f : respuestas) {
            try { recibioOk |= f.get(); } catch (Exception ignored) { }
        }

        if (!recibioOk) {
            coordinadorId = id;
            epocaCoordinador.incrementAndGet();
            log.log("GANA", nombre() + " no recibe OK -> GANA la eleccion y es el nuevo COORDINADOR");
            for (int pid : peers.keySet()) {
                hilos.submit(() -> {
                    Http.Respuesta r = Http.post(peers.get(pid) + "/bully/coordinator?id=" + id, TIMEOUT_MENSAJE);
                    mensajesBully.incrementAndGet();
                    log.log("COORDINATOR", nombre() + " -> P" + pid + (r.ok() ? "" : "   (sin respuesta: P" + pid + " inactivo)"));
                });
            }
            return true;
        }

        log.log("ELECCION", nombre() + " recibe OK -> se retira y espera COORDINATOR");
        long limite = System.currentTimeMillis() + TIMEOUT_COORDINATOR;
        while (System.currentTimeMillis() < limite) {
            if (epocaCoordinador.get() != epoca && coordinadorId > id) return true;
            try { Thread.sleep(100); } catch (InterruptedException e) { return true; }
        }
        log.log("ELECCION", nombre() + " no recibe COORDINATOR en " + TIMEOUT_COORDINATOR + " ms -> repite la eleccion");
        return false;
    }

    void recibirElection(HttpExchange ex) throws IOException {
        int desde = Integer.parseInt(Http.params(ex).getOrDefault("desde", "0"));
        log.log("ELECTION", "recibido de P" + desde + " -> responde OK");
        Http.texto(ex, 200, "OK");
        iniciarEleccion("recibio ELECTION de P" + desde);
    }

    void recibirCoordinator(HttpExchange ex) throws IOException {
        int nuevo = Integer.parseInt(Http.params(ex).getOrDefault("id", "-1"));
        if (nuevo < id && activo) {
            // Un proceso con ID menor no puede ser coordinador si este esta activo: se le "abusa" (bully).
            Http.texto(ex, 200, "RECHAZADO");
            iniciarEleccion("P" + nuevo + " se anuncio coordinador pero " + nombre() + " tiene ID mayor");
            return;
        }
        coordinadorId = nuevo;
        epocaCoordinador.incrementAndGet();
        log.log("COORDINATOR", "recibido de P" + nuevo + " -> reconoce a P" + nuevo + " como COORDINADOR");
        Http.texto(ex, 200, "OK");
    }

    // =====================================================================
    // VOTACION (consenso tolerante a fallas bizantinas)
    // =====================================================================

    void cambiarBizantino(HttpExchange ex) throws IOException {
        bizantino = Boolean.parseBoolean(Http.params(ex).getOrDefault("activo", "false"));
        log.log("ESTADO", nombre() + " bizantino=" + bizantino);
        Http.texto(ex, 200, "bizantino=" + bizantino);
    }

    /** El coordinador anuncia una ronda; el nodo valida la transaccion y envia su voto a todos. */
    void recibirInicioRonda(HttpExchange ex) throws IOException {
        Map<String, String> p = Http.params(ex);
        int ronda = Integer.parseInt(p.get("ronda"));
        String tx = p.get("tx");
        List<Integer> participantes = new ArrayList<>();
        for (String s : p.get("participantes").split(",")) participantes.add(Integer.parseInt(s.trim()));
        int coord = Integer.parseInt(p.get("coordinador"));
        Http.texto(ex, 200, "ACK");
        hilos.submit(() -> participarEnRonda(ronda, tx, participantes, coord));
    }

    void participarEnRonda(int ronda, String tx, List<Integer> participantes, int coord) {
        String votoHonesto = validador.validar(tx);
        Map<Integer, String> recibidos = votos.computeIfAbsent(ronda, r -> new ConcurrentHashMap<>());
        recibidos.put(id, votoHonesto); // su propio voto

        List<Integer> otros = new ArrayList<>(participantes);
        otros.remove(Integer.valueOf(id));

        // Plan de votos: el honesto envia lo mismo a todos; el bizantino, SI a unos y NO a otros.
        Map<Integer, String> plan = new TreeMap<>();
        for (int d : otros) plan.put(d, bizantino ? (rnd.nextBoolean() ? "SI" : "NO") : votoHonesto);
        if (bizantino && otros.size() >= 2 && (!plan.containsValue("SI") || !plan.containsValue("NO"))) {
            int d = otros.get(rnd.nextInt(otros.size()));
            plan.put(d, plan.get(d).equals("SI") ? "NO" : "SI");
        }

        for (int d : otros) {
            String v = plan.get(d);
            hilos.submit(() -> {
                String url = d == id ? null : (peers.get(d));
                Http.Respuesta r = url == null ? new Http.Respuesta(-1, "")
                        : Http.post(url + "/bft/voto?ronda=" + ronda + "&desde=" + id + "&voto=" + v, TIMEOUT_MENSAJE);
                log.log("VOTO", "R" + ronda + " " + nombre() + (bizantino ? "[BIZANTINO]" : "") + " -> P" + d + " : " + v
                        + (r.ok() ? "" : "   (no entregado)"));
            });
        }

        // Espera los votos de los demas participantes
        long limite = System.currentTimeMillis() + TIMEOUT_VOTOS;
        while (recibidos.size() < participantes.size() && System.currentTimeMillis() < limite) {
            try { Thread.sleep(20); } catch (InterruptedException e) { break; }
        }

        int n = participantes.size();
        int f = (n - 1) / 3;
        int quorum = 2 * f + 1;
        int si = 0, no = 0;
        StringBuilder vector = new StringBuilder();
        for (int pid : participantes) {
            String v = recibidos.getOrDefault(pid, "-");
            if (v.equals("SI")) si++;
            if (v.equals("NO")) no++;
            if (vector.length() > 0) vector.append(",");
            vector.append(pid).append(":").append(v);
        }
        String decision = si >= quorum ? "SI" : no >= quorum ? "NO" : "INDECISO";
        if (bizantino) decision = rnd.nextBoolean() ? "SI" : "NO"; // puede reportar cualquier cosa
        log.log("DECISION", "R" + ronda + " " + nombre() + " recibio [" + vector + "] -> SI=" + si + " NO=" + no
                + " (quorum " + quorum + ") -> decide " + decision);

        String urlCoord = coord == id ? "http://localhost:" + puerto : peers.get(coord);
        Http.post(urlCoord + "/bft/reporte?ronda=" + ronda + "&desde=" + id + "&decision=" + decision
                + "&votos=" + Http.enc(vector.toString()), 2000);
        votos.remove(ronda - 50); // limpia rondas viejas
    }

    void recibirVoto(HttpExchange ex) throws IOException {
        Map<String, String> p = Http.params(ex);
        int ronda = Integer.parseInt(p.get("ronda"));
        int desde = Integer.parseInt(p.get("desde"));
        votos.computeIfAbsent(ronda, r -> new ConcurrentHashMap<>()).put(desde, p.get("voto"));
        Http.texto(ex, 200, "OK");
    }

    /** Lista de ids de todos los nodos (incluido este), ordenada. */
    List<Integer> todos() {
        List<Integer> l = new ArrayList<>(peers.keySet());
        l.add(id);
        Collections.sort(l);
        return l;
    }

    String url(int pid) {
        return pid == id ? "http://localhost:" + puerto : peers.get(pid);
    }
}
