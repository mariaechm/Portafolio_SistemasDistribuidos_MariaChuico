import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;

/**
 * Funciones del coordinador elegido con Bully:
 *  - anuncia cada ronda de votacion y recopila los reportes de los nodos,
 *  - anuncia la decision final, detecta inconsistencias y nodos bizantinos,
 *  - guarda la hoja de registro (CSV), genera las graficas JFreeChart y sirve el panel web.
 * Si un nodo que no es coordinador recibe una de estas peticiones, la reenvia al coordinador.
 */
public class Coordinador {

    /** Resultado de una ronda (una fila de la hoja de registro). */
    static class Ronda {
        int numero, n, f, quorum, mensajes;
        String tx, esperado, decisionFinal;
        List<String> bizantinos = new ArrayList<>();
        Map<Integer, String> servicios = new TreeMap<>();
        Map<Integer, String> vectores = new TreeMap<>();
        Map<Integer, String> decisiones = new TreeMap<>();
        List<String> detectados = new ArrayList<>();
        List<String> inconsistencias = new ArrayList<>();
        boolean correcta, consensoHonesto, inconsistencia;
    }

    /** Resumen de un escenario (N nodos, k bizantinos). */
    static class Resumen {
        int n, k, fMax, rondas, correctas, inconsistentes, sinConsenso, detectadosOk, mensajes;
        boolean cumple() { return n >= 3 * k + 1; }
    }

    private final NodoBFT nodo;
    private final File carpeta;
    private int contadorRondas = 0;
    private final Map<Integer, Map<Integer, String[]>> reportes = new ConcurrentHashMap<>();
    private final List<Ronda> historial = new ArrayList<>();
    private final Map<String, Resumen> resumenes = new TreeMap<>();
    private final List<String> transacciones = new ArrayList<>();

    Coordinador(NodoBFT nodo, String carpeta) {
        this.nodo = nodo;
        this.carpeta = new File(carpeta);
        this.carpeta.mkdirs();
        for (String t : NodoBFT.env("TRANSACCIONES", "").split(";")) {
            if (!t.isBlank()) transacciones.add(t.trim());
        }
    }

    boolean soyCoordinador() { return nodo.coordinadorId == nodo.id; }

    void registrarRutas(HttpServer s) {
        nodo.ruta(s, "/bft/reporte", this::recibirReporte);
        nodo.ruta(s, "/bft/ronda", ex -> {
            if (reenviar(ex)) return;
            Map<String, String> p = Http.params(ex);
            Http.texto(ex, 200, ejecutarRonda(p.get("tx"), !"false".equals(p.get("detalle"))));
        });
        nodo.ruta(s, "/experimento/escenario", ex -> {
            if (reenviar(ex)) return;
            Map<String, String> p = Http.params(ex);
            int k = Integer.parseInt(p.getOrDefault("bizantinos", "0"));
            int r = Integer.parseInt(p.getOrDefault("rondas", "20"));
            Http.texto(ex, 200, escenario(k, r, "true".equals(p.get("detalle"))));
        });
        nodo.ruta(s, "/experimento/reiniciar", ex -> {
            if (reenviar(ex)) return;
            synchronized (this) { historial.clear(); resumenes.clear(); new File(carpeta, "registro_rondas.csv").delete(); }
            Http.texto(ex, 200, "Resultados reiniciados");
        });
        nodo.ruta(s, "/resumen", ex -> {
            if (reenviar(ex)) return;
            Http.texto(ex, 200, tablaResumen());
        });
        nodo.ruta(s, "/sistema/estado", ex -> Http.texto(ex, 200, estadoSistema()));
        nodo.ruta(s, "/sistema/accion", ex -> {
            // Permite apagar/encender cualquier nodo desde cualquier otro (falla simulada)
            Map<String, String> p = Http.params(ex);
            int pid = Integer.parseInt(p.getOrDefault("nodo", "0"));
            String accion = p.getOrDefault("accion", "");
            if (!accion.equals("apagar") && !accion.equals("encender")) { Http.texto(ex, 400, "accion invalida"); return; }
            Http.Respuesta r = Http.post(nodo.url(pid) + "/admin/" + accion, 3000);
            Http.texto(ex, 200, "P" + pid + " -> " + (r.codigo() == -1 ? "sin respuesta" : r.cuerpo()));
        });
        nodo.ruta(s, "/grafica/consenso.png", ex -> enviarArchivo(ex, "grafica_consenso.png"));
        nodo.ruta(s, "/grafica/inconsistencias.png", ex -> enviarArchivo(ex, "grafica_inconsistencias.png"));
        nodo.ruta(s, "/registro.csv", ex -> enviarArchivo(ex, "registro_rondas.csv"));
        nodo.ruta(s, "/panel", this::panel);
        nodo.ruta(s, "/panel/accion", this::accionPanel);
        nodo.ruta(s, "/", ex -> Http.redirigir(ex, "/panel"));
    }

    /** Si este nodo no es el coordinador, reenvia la peticion al coordinador. */
    private boolean reenviar(HttpExchange ex) throws IOException {
        if (soyCoordinador()) return false;
        int c = nodo.coordinadorId;
        String url = c == -1 ? null : nodo.url(c);
        if (url == null) {
            Http.texto(ex, 503, "Todavia no hay coordinador elegido. Intente en unos segundos.");
            return true;
        }
        String q = ex.getRequestURI().getRawQuery();
        Http.Respuesta r = Http.post(url + ex.getRequestURI().getPath() + (q == null ? "" : "?" + q), 600_000);
        Http.texto(ex, r.codigo() == -1 ? 503 : r.codigo(), r.cuerpo());
        return true;
    }

    void recibirReporte(HttpExchange ex) throws IOException {
        Map<String, String> p = Http.params(ex);
        int ronda = Integer.parseInt(p.get("ronda"));
        int desde = Integer.parseInt(p.get("desde"));
        reportes.computeIfAbsent(ronda, r -> new ConcurrentHashMap<>())
                .put(desde, new String[]{p.get("decision"), p.get("votos")});
        nodo.log.log("REPORTE", "R" + ronda + " recibido de P" + desde + ": decision " + p.get("decision")
                + " | votos [" + p.get("votos") + "]");
        Http.texto(ex, 200, "OK");
    }

    /** Nodos activos en este momento (responden al ping), incluido el coordinador. */
    List<Integer> participantesActivos() {
        List<Future<Integer>> fs = new ArrayList<>();
        for (int pid : nodo.todos()) {
            fs.add(nodo.hilos.submit(() -> pid == nodo.id || Http.get(nodo.url(pid) + "/ping", 800).ok() ? pid : -1));
        }
        List<Integer> l = new ArrayList<>();
        for (Future<Integer> f : fs) {
            try { int v = f.get(); if (v != -1) l.add(v); } catch (Exception ignored) { }
        }
        return l;
    }

    private String transaccion(int r) {
        if (!transacciones.isEmpty()) return transacciones.get((r - 1) % transacciones.size());
        return "E-" + (100 + r) + "|C-" + (1 + r % 5);
    }

    // =====================================================================
    // RONDA DE CONSENSO
    // =====================================================================
    synchronized String ejecutarRonda(String tx, boolean detalle) {
        List<Integer> part = participantesActivos();
        return textoRonda(ronda(part, tx), detalle);
    }

    private Ronda ronda(List<Integer> part, String txParam) {
        Ronda r = new Ronda();
        r.numero = ++contadorRondas;
        r.n = part.size();
        r.f = (r.n - 1) / 3;
        r.quorum = 2 * r.f + 1;
        r.tx = txParam == null || txParam.isBlank() ? transaccion(r.numero) : txParam;

        // Estado de cada participante (nombre del microservicio y si es bizantino, para evaluar el experimento)
        Set<Integer> bizIds = new LinkedHashSet<>();
        for (int pid : part) {
            Map<String, String> e = Http.kv(Http.get(nodo.url(pid) + "/estado", 2000).cuerpo());
            r.servicios.put(pid, e.getOrDefault("servicio", "?"));
            if ("true".equals(e.get("bizantino"))) {
                bizIds.add(pid);
                r.bizantinos.add("P" + pid + " " + e.get("servicio"));
            }
        }

        StringBuilder lista = new StringBuilder();
        for (int pid : part) lista.append(lista.length() == 0 ? "" : ",").append(pid);
        nodo.log.log("RONDA", "R" + r.numero + " Aprobar inscripcion [" + r.tx + "] | participantes ["
                + lista + "] | N=" + r.n + " f=" + r.f + " quorum=" + r.quorum);

        Map<Integer, String[]> reps = reportes.computeIfAbsent(r.numero, k -> new ConcurrentHashMap<>());
        for (int pid : part) {
            final int destino = pid;
            nodo.hilos.submit(() -> Http.post(nodo.url(destino) + "/bft/iniciar?ronda=" + r.numero
                    + "&tx=" + Http.enc(r.tx) + "&participantes=" + lista + "&coordinador=" + nodo.id, 2000));
        }
        long limite = System.currentTimeMillis() + 8000;
        while (reps.size() < part.size() && System.currentTimeMillis() < limite) {
            try { Thread.sleep(25); } catch (InterruptedException e) { break; }
        }

        // Voto esperado = el que calculo el propio coordinador (nodo honesto)
        Map<Integer, String> propios = nodo.votos.get(r.numero);
        r.esperado = propios != null && propios.containsKey(nodo.id) ? propios.get(nodo.id) : nodo.validador.validar(r.tx);

        int si = 0, no = 0;
        Set<String> decisionesHonestas = new LinkedHashSet<>();
        Map<Integer, Map<Integer, String>> vistos = new TreeMap<>(); // emisor -> (receptor -> voto)
        for (int pid : part) {
            String[] rep = reps.get(pid);
            String dec = rep == null ? "SIN-REPORTE" : rep[0];
            r.decisiones.put(pid, dec);
            r.vectores.put(pid, rep == null ? "" : rep[1]);
            if (dec.equals("SI")) si++;
            if (dec.equals("NO")) no++;
            if (!bizIds.contains(pid)) decisionesHonestas.add(dec);
            if (rep != null) {
                for (String par : rep[1].split(",")) {
                    String[] ev = par.split(":");
                    if (ev.length == 2 && !ev[1].equals("-")) {
                        int emisor = Integer.parseInt(ev[0]);
                        if (emisor != pid) vistos.computeIfAbsent(emisor, k -> new TreeMap<>()).put(pid, ev[1]);
                    }
                }
            }
        }
        r.decisionFinal = si >= r.quorum ? "APROBADA" : no >= r.quorum ? "RECHAZADA" : "SIN CONSENSO";

        // Deteccion: un emisor que mando votos distintos a distintos nodos es bizantino.
        for (var e : vistos.entrySet()) {
            Set<String> valores = new LinkedHashSet<>(e.getValue().values());
            if (valores.size() > 1) {
                List<String> aSi = new ArrayList<>(), aNo = new ArrayList<>();
                e.getValue().forEach((rec, v) -> (v.equals("SI") ? aSi : aNo).add("P" + rec));
                String etiqueta = "P" + e.getKey() + " " + r.servicios.get(e.getKey());
                r.detectados.add(etiqueta);
                r.inconsistencias.add(etiqueta + " envio SI a " + aSi + " y NO a " + aNo);
            }
        }
        r.consensoHonesto = decisionesHonestas.size() == 1
                && (decisionesHonestas.contains("SI") || decisionesHonestas.contains("NO"));
        r.inconsistencia = decisionesHonestas.size() > 1;
        if (r.inconsistencia) {
            StringBuilder sb = new StringBuilder("Nodos honestos con decisiones distintas:");
            for (int pid : part) if (!bizIds.contains(pid)) sb.append(" P").append(pid).append("=").append(r.decisiones.get(pid));
            r.inconsistencias.add(sb.toString());
        }
        String correctaTxt = r.esperado.equals("SI") ? "APROBADA" : "RECHAZADA";
        r.correcta = r.decisionFinal.equals(correctaTxt);
        r.mensajes = (r.n - 1) + r.n * (r.n - 1) + (r.n - 1); // anuncio + votos + reportes

        nodo.log.log("RESULTADO", "R" + r.numero + " decision final " + r.decisionFinal
                + (r.correcta ? " (correcta)" : " (esperada " + correctaTxt + ")")
                + " | bizantinos detectados " + r.detectados
                + (r.inconsistencia ? " | INCONSISTENCIA entre nodos honestos" : ""));
        reportes.remove(r.numero);
        historial.add(r);
        guardarCsv(r);
        return r;
    }

    private String textoRonda(Ronda r, boolean detalle) {
        StringBuilder sb = new StringBuilder();
        sb.append("--- Ronda ").append(r.numero).append(": Aprobar inscripcion [").append(r.tx)
          .append("] | N=").append(r.n).append(" f=").append(r.f).append(" quorum=").append(r.quorum)
          .append(" | voto honesto: ").append(r.esperado).append(" ---\n");
        if (detalle) {
            sb.append("Nodos bizantinos: ").append(r.bizantinos.isEmpty() ? "ninguno" : r.bizantinos).append("\n");
            sb.append("Votos recibidos y decision local de cada nodo:\n");
            for (int pid : r.vectores.keySet()) {
                sb.append(String.format("  P%-2d %-20s recibio [%s] -> decide %s%n", pid,
                        r.servicios.get(pid), r.vectores.get(pid), r.decisiones.get(pid)));
            }
        }
        sb.append("Decision final del coordinador P").append(nodo.id).append(" (").append(nodo.servicio).append("): ")
          .append(r.decisionFinal).append(r.correcta ? "  (correcta)" : "  (INCORRECTA)").append("\n");
        sb.append("Nodos con votos contradictorios: ").append(r.detectados.isEmpty() ? "ninguno" : r.detectados).append("\n");
        if (r.inconsistencias.isEmpty()) {
            sb.append("Inconsistencias observadas: ninguna\n");
        } else {
            sb.append("Inconsistencias observadas:\n");
            for (String s : r.inconsistencias) sb.append("  ! ").append(s).append("\n");
        }
        sb.append("Mensajes en la ronda: ").append(r.mensajes).append("\n");
        return sb.toString();
    }

    // =====================================================================
    // ESCENARIOS (Parte 4)
    // =====================================================================
    synchronized String escenario(int k, int rondas, boolean detalle) {
        List<Integer> part = participantesActivos();
        int n = part.size();
        // Se eligen los bizantinos en orden P2, P3, P4, ... (nunca el coordinador)
        List<Integer> orden = new ArrayList<>();
        for (int pid : part) if (pid >= 2 && pid != nodo.id) orden.add(pid);
        for (int pid : part) if (pid < 2 && pid != nodo.id) orden.add(pid);
        List<Integer> elegidos = orden.subList(0, Math.min(k, orden.size()));
        for (int pid : part) {
            Http.post(nodo.url(pid) + "/admin/bizantino?activo=" + elegidos.contains(pid), 2000);
        }
        nodo.log.log("ESCENARIO", "N=" + n + " con " + elegidos.size() + " bizantinos " + elegidos + " | " + rondas + " rondas");

        Resumen res = new Resumen();
        res.n = n; res.k = elegidos.size(); res.fMax = (n - 1) / 3; res.rondas = rondas;
        StringBuilder sb = new StringBuilder();
        sb.append("=== Escenario: N=").append(n).append(" nodos, ").append(res.k).append(" bizantinos ");
        for (int pid : elegidos) sb.append("P").append(pid).append(" ");
        sb.append("| f tolerable=").append(res.fMax).append(" | ").append(rondas).append(" rondas ===\n");
        for (int i = 0; i < rondas; i++) {
            Ronda r = ronda(part, null);
            if (r.correcta && r.consensoHonesto) res.correctas++;
            if (r.inconsistencia) res.inconsistentes++;
            if (r.decisionFinal.equals("SIN CONSENSO")) res.sinConsenso++;
            if (r.detectados.size() == res.k) res.detectadosOk++;
            res.mensajes = r.mensajes;
            if (detalle) sb.append(textoRonda(r, true)).append("\n");
        }
        resumenes.put(String.format("%02d-%02d", n, res.k), res);
        sb.append(String.format("Resultado: consenso correcto %d/%d | inconsistencias %d/%d | sin consenso %d/%d | "
                        + "deteccion correcta de bizantinos en %d/%d rondas | N>=3f+1: %s%n",
                res.correctas, rondas, res.inconsistentes, rondas, res.sinConsenso, rondas,
                res.detectadosOk, rondas, res.cumple() ? "SI (" + n + ">=" + (3 * res.k + 1) + ")"
                        : "NO (" + n + "<" + (3 * res.k + 1) + ")"));
        try {
            generarGraficas();
        } catch (Throwable e) {
            sb.append("(No se pudo generar la grafica: ").append(e).append(")\n");
        }
        return sb.toString();
    }

    synchronized String tablaResumen() {
        StringBuilder sb = new StringBuilder();
        sb.append(" N | Bizantinos | f max | N>=3f+1  | Consenso correcto | Inconsistencias | Sin consenso | Detectados | Mensajes/ronda\n");
        sb.append("---+------------+-------+----------+-------------------+-----------------+--------------+------------+---------------\n");
        for (Resumen r : resumenes.values()) {
            sb.append(String.format("%2d | %10d | %5d | %-8s | %3d/%-3d (%5.1f%%) | %3d/%-3d (%5.1f%%) | %5d/%-5d | %4d/%-4d | %d%n",
                    r.n, r.k, r.fMax, (r.cumple() ? "SI " : "NO ") + r.n + (r.cumple() ? ">=" : "<") + (3 * r.k + 1),
                    r.correctas, r.rondas, 100.0 * r.correctas / r.rondas,
                    r.inconsistentes, r.rondas, 100.0 * r.inconsistentes / r.rondas,
                    r.sinConsenso, r.rondas, r.detectadosOk, r.rondas, r.mensajes));
        }
        return sb.toString();
    }

    private void generarGraficas() throws IOException {
        GraficaBFT g = new GraficaBFT();
        for (Resumen r : resumenes.values()) {
            g.agregar(r.n, r.k, 100.0 * r.correctas / r.rondas, 100.0 * r.inconsistentes / r.rondas);
        }
        g.guardar(carpeta);
        nodo.log.log("GRAFICA", "Graficas actualizadas en " + carpeta.getPath());
    }

    // =====================================================================
    // HOJA DE REGISTRO (CSV)
    // =====================================================================
    private void guardarCsv(Ronda r) {
        File f = new File(carpeta, "registro_rondas.csv");
        boolean nuevo = !f.exists();
        try (PrintWriter pw = new PrintWriter(new FileWriter(f, true))) {
            if (nuevo) {
                pw.println("ronda;N;bizantinos;transaccion;voto_honesto;votos_recibidos;decisiones_locales;"
                        + "decision_final;correcta;inconsistencia;bizantinos_detectados;inconsistencias_observadas;mensajes");
            }
            Map<String, String> vec = new LinkedHashMap<>(), dec = new LinkedHashMap<>();
            for (int pid : r.vectores.keySet()) {
                vec.put("P" + pid, "[" + r.vectores.get(pid) + "]");
                dec.put("P" + pid, r.decisiones.get(pid));
            }
            pw.println(r.numero + ";" + r.n + ";" + r.bizantinos + ";" + r.tx + ";" + r.esperado + ";" + vec + ";" + dec
                    + ";" + r.decisionFinal + ";" + (r.correcta ? "si" : "no") + ";" + (r.inconsistencia ? "si" : "no")
                    + ";" + r.detectados + ";" + String.join(" | ", r.inconsistencias) + ";" + r.mensajes);
        } catch (IOException e) {
            nodo.log.log("ERROR", "no se pudo escribir el CSV: " + e.getMessage());
        }
    }

    private void enviarArchivo(HttpExchange ex, String nombre) throws IOException {
        if (!soyCoordinador() && nodo.coordinadorId != -1) {
            // Este nodo no es el coordinador: pide el archivo al coordinador y lo reenvia.
            byte[] datos = Http.getBytes(nodo.url(nodo.coordinadorId) + ex.getRequestURI().getPath(), 5000);
            if (datos == null) { Http.texto(ex, 404, "No disponible"); return; }
            Http.bytes(ex, datos, nombre.endsWith(".png") ? "image/png" : "text/csv; charset=utf-8");
            return;
        }
        File f = new File(carpeta, nombre);
        if (!f.exists()) {
            Http.texto(ex, 404, "Todavia no existe " + nombre + ". Ejecute un escenario primero.");
            return;
        }
        String tipo = nombre.endsWith(".png") ? "image/png" : "text/csv; charset=utf-8";
        Http.bytes(ex, Files.readAllBytes(f.toPath()), tipo);
    }

    // =====================================================================
    // ESTADO DEL SISTEMA Y PANEL WEB (front-end)
    // =====================================================================
    String estadoSistema() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-4s %-20s %-10s %-12s %-10s %-14s%n", "Nodo", "Microservicio", "Estado", "Coordinador", "Bizantino", "Microservicio"));
        for (int pid : nodo.todos()) {
            Map<String, String> e = Http.kv(Http.get(nodo.url(pid) + "/estado", 2000).cuerpo());
            if (e.isEmpty()) {
                sb.append(String.format("P%-3d %-20s %-10s%n", pid, "?", "INACTIVO"));
                continue;
            }
            String c = e.get("coordinador");
            sb.append(String.format("P%-3d %-20s %-10s %-12s %-10s %-14s%n", pid, e.get("servicio"), "ACTIVO",
                    c.equals(String.valueOf(pid)) ? "<-- SI" : "P" + c, e.get("bizantino"), e.get("microservicio")));
        }
        return sb.toString();
    }

    void panel(HttpExchange ex) throws IOException {
        if (!soyCoordinador() && nodo.coordinadorId != -1) {
            // El panel lo genera el coordinador; este nodo solo lo reenvia.
            Http.Respuesta r = Http.get(nodo.url(nodo.coordinadorId) + "/panel", 10000);
            if (r.ok()) { Http.responder(ex, 200, r.cuerpo(), "text/html"); return; }
        }
        StringBuilder h = new StringBuilder();
        h.append("<!DOCTYPE html><html lang='es'><head><meta charset='utf-8'><meta http-equiv='refresh' content='5'>")
         .append("<title>Consenso BFT - Plataforma de Cursos</title><style>")
         .append("body{font-family:Arial,sans-serif;margin:24px;color:#222;background:#f6f7fb}")
         .append("h1{font-size:22px;margin:0 0 4px}h2{font-size:17px;margin:22px 0 8px}")
         .append("table{border-collapse:collapse;background:#fff;font-size:13px}td,th{border:1px solid #ccd;padding:5px 9px;text-align:left}")
         .append("th{background:#e3e8f4}.ok{color:#137333;font-weight:bold}.mal{color:#b3261e;font-weight:bold}")
         .append(".biz{background:#fde7e7}.coord{background:#e6f4ea}button{padding:5px 10px;margin:2px;cursor:pointer}")
         .append("form{display:inline}img{max-width:48%;background:#fff;border:1px solid #ccd;margin-right:1%}.nota{color:#555;font-size:13px}")
         .append("</style></head><body>");
        h.append("<h1>Tolerancia a fallas bizantinas &mdash; Plataforma de Cursos (LMS)</h1>")
         .append("<div class='nota'>Coordinador elegido con Bully: <b>P").append(nodo.id).append(" ").append(nodo.servicio)
         .append("</b> &middot; validacion: ").append(nodo.validador.getModo()).append(" &middot; se actualiza cada 5 s</div>");

        h.append("<h2>Nodos</h2><table><tr><th>Nodo</th><th>Microservicio</th><th>Estado</th><th>Coordinador</th>")
         .append("<th>Bizantino</th><th>Microservicio LMS</th><th>Acciones</th></tr>");
        for (int pid : nodo.todos()) {
            Map<String, String> e = Http.kv(Http.get(nodo.url(pid) + "/estado", 1500).cuerpo());
            boolean act = !e.isEmpty();
            boolean biz = "true".equals(e.get("bizantino"));
            boolean esCoord = act && String.valueOf(pid).equals(e.get("coordinador"));
            h.append("<tr class='").append(biz ? "biz" : esCoord ? "coord" : "").append("'><td>P").append(pid).append("</td><td>")
             .append(act ? e.get("servicio") : "?").append("</td><td>").append(act ? "<span class='ok'>ACTIVO</span>" : "<span class='mal'>INACTIVO</span>")
             .append("</td><td>").append(act ? (esCoord ? "<b>COORDINADOR</b>" : "P" + e.get("coordinador")) : "-")
             .append("</td><td>").append(act ? (biz ? "<span class='mal'>SI</span>" : "no") : "-")
             .append("</td><td>").append(act ? e.get("microservicio") : "-").append("</td><td>");
            if (act && pid != nodo.id) {
                h.append(boton("bizantino", pid, biz ? "false" : "true", biz ? "Volver honesto" : "Hacer bizantino"));
                h.append(boton("apagar", pid, "", "Apagar"));
            } else if (!act) {
                h.append(boton("encender", pid, "", "Encender"));
            }
            h.append("</td></tr>");
        }
        h.append("</table>");

        h.append("<h2>Experimentos</h2>")
         .append("<form method='post' action='/panel/accion'><input type='hidden' name='accion' value='ronda'><button>Ejecutar 1 ronda</button></form>");
        for (int k = 0; k <= 3; k++) {
            h.append("<form method='post' action='/panel/accion'><input type='hidden' name='accion' value='escenario'>")
             .append("<input type='hidden' name='k' value='").append(k).append("'><button>Escenario: ").append(k)
             .append(" bizantino").append(k == 1 ? "" : "s").append(" (20 rondas)</button></form>");
        }
        h.append("<form method='post' action='/panel/accion'><input type='hidden' name='accion' value='reiniciar'><button>Reiniciar resultados</button></form>");

        synchronized (this) {
            h.append("<h2>Resumen por escenario (N &ge; 3f+1)</h2><table><tr><th>N</th><th>Bizantinos</th><th>f tolerable</th>")
             .append("<th>N &ge; 3f+1</th><th>Consenso correcto</th><th>Inconsistencias</th><th>Sin consenso</th><th>Bizantinos detectados</th></tr>");
            for (Resumen r : resumenes.values()) {
                h.append("<tr><td>").append(r.n).append("</td><td>").append(r.k).append("</td><td>").append(r.fMax)
                 .append("</td><td class='").append(r.cumple() ? "ok" : "mal").append("'>").append(r.cumple() ? "SI" : "NO")
                 .append(" (").append(r.n).append(r.cumple() ? " &ge; " : " &lt; ").append(3 * r.k + 1).append(")</td><td>")
                 .append(r.correctas).append("/").append(r.rondas).append("</td><td>").append(r.inconsistentes).append("/").append(r.rondas)
                 .append("</td><td>").append(r.sinConsenso).append("/").append(r.rondas).append("</td><td>")
                 .append(r.detectadosOk).append("/").append(r.rondas).append("</td></tr>");
            }
            h.append("</table>");
            if (!resumenes.isEmpty()) {
                long t = System.currentTimeMillis();
                h.append("<h2>Graficas (JFreeChart)</h2><img src='/grafica/consenso.png?t=").append(t)
                 .append("'><img src='/grafica/inconsistencias.png?t=").append(t).append("'>");
            }
            h.append("<h2>Ultimas rondas</h2><table><tr><th>#</th><th>N</th><th>Transaccion</th><th>Voto honesto</th>")
             .append("<th>Decisiones locales</th><th>Decision final</th><th>Bizantinos detectados</th><th>Inconsistencias</th></tr>");
            for (int i = historial.size() - 1; i >= Math.max(0, historial.size() - 12); i--) {
                Ronda r = historial.get(i);
                h.append("<tr><td>").append(r.numero).append("</td><td>").append(r.n).append("</td><td>").append(esc(r.tx))
                 .append("</td><td>").append(r.esperado).append("</td><td>").append(esc(r.decisiones.toString()))
                 .append("</td><td class='").append(r.correcta ? "ok" : "mal").append("'>").append(r.decisionFinal)
                 .append("</td><td>").append(esc(r.detectados.toString())).append("</td><td>")
                 .append(esc(String.join("; ", r.inconsistencias))).append("</td></tr>");
            }
            h.append("</table>");
        }
        h.append("<p class='nota'><a href='/registro.csv'>Descargar hoja de registro (CSV)</a></p></body></html>");
        Http.responder(ex, 200, h.toString(), "text/html");
    }

    private static String boton(String accion, int pid, String valor, String texto) {
        return "<form method='post' action='/panel/accion'><input type='hidden' name='accion' value='" + accion + "'>"
                + "<input type='hidden' name='nodo' value='" + pid + "'><input type='hidden' name='valor' value='" + valor
                + "'><button>" + texto + "</button></form>";
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    void accionPanel(HttpExchange ex) throws IOException {
        Map<String, String> p = Http.paramsConFormulario(ex);
        if (!soyCoordinador() && nodo.coordinadorId != -1) {
            StringBuilder q = new StringBuilder();
            p.forEach((k, v) -> q.append(q.length() == 0 ? "" : "&").append(Http.enc(k)).append("=").append(Http.enc(v)));
            Http.post(nodo.url(nodo.coordinadorId) + "/panel/accion?" + q, 600_000);
            Http.redirigir(ex, "/panel");
            return;
        }
        String accion = p.getOrDefault("accion", "");
        int pid = Integer.parseInt(p.getOrDefault("nodo", "0"));
        switch (accion) {
            case "ronda" -> ejecutarRonda(null, false);
            case "escenario" -> escenario(Integer.parseInt(p.getOrDefault("k", "0")), 20, false);
            case "reiniciar" -> { synchronized (this) { historial.clear(); resumenes.clear(); new File(carpeta, "registro_rondas.csv").delete(); } }
            case "bizantino" -> Http.post(nodo.url(pid) + "/admin/bizantino?activo=" + p.get("valor"), 2000);
            case "apagar" -> Http.post(nodo.url(pid) + "/admin/apagar", 2000);
            case "encender" -> Http.post(nodo.url(pid) + "/admin/encender", 2000);
            default -> { }
        }
        Http.redirigir(ex, "/panel");
    }
}
