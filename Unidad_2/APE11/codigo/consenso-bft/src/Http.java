import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Utilidades HTTP sin librerias externas (solo el JDK).
 * Los nodos se comunican con peticiones POST/GET y parametros en la URL.
 */
public final class Http {

    private static final HttpClient CLIENTE = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(800))
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    private Http() {}

    /** Respuesta simplificada: codigo y cuerpo. Codigo -1 = sin respuesta (nodo caido). */
    public record Respuesta(int codigo, String cuerpo) {
        public boolean ok() { return codigo == 200; }
    }

    public static Respuesta post(String url, long timeoutMs) {
        return enviar(HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMillis(timeoutMs))
                .POST(HttpRequest.BodyPublishers.noBody()).build());
    }

    public static Respuesta get(String url, long timeoutMs) {
        return enviar(HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMillis(timeoutMs)).GET().build());
    }

    /** GET que devuelve bytes (para reenviar imagenes). null si falla. */
    public static byte[] getBytes(String url, long timeoutMs) {
        try {
            HttpResponse<byte[]> r = CLIENTE.send(HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofMillis(timeoutMs)).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
            return r.statusCode() == 200 ? r.body() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** GET con cabeceras (para consultar las APIs del LMS). */
    public static Respuesta get(String url, long timeoutMs, Map<String, String> cabeceras) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMillis(timeoutMs)).GET();
        cabeceras.forEach(b::header);
        return enviar(b.build());
    }

    private static Respuesta enviar(HttpRequest req) {
        try {
            HttpResponse<String> r = CLIENTE.send(req, HttpResponse.BodyHandlers.ofString());
            return new Respuesta(r.statusCode(), r.body());
        } catch (IOException e) {
            return new Respuesta(-1, "");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Respuesta(-1, "");
        } catch (IllegalArgumentException e) {
            return new Respuesta(-1, "");
        }
    }

    public static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }

    public static Map<String, String> params(HttpExchange ex) {
        Map<String, String> m = new LinkedHashMap<>();
        String q = ex.getRequestURI().getRawQuery();
        if (q == null || q.isEmpty()) return m;
        for (String par : q.split("&")) {
            int i = par.indexOf('=');
            String k = i < 0 ? par : par.substring(0, i);
            String v = i < 0 ? "" : par.substring(i + 1);
            m.put(URLDecoder.decode(k, StandardCharsets.UTF_8), URLDecoder.decode(v, StandardCharsets.UTF_8));
        }
        return m;
    }

    /** Lee parametros de un formulario HTML (application/x-www-form-urlencoded) y de la URL. */
    public static Map<String, String> paramsConFormulario(HttpExchange ex) throws IOException {
        Map<String, String> m = params(ex);
        String cuerpo = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (!cuerpo.isBlank()) {
            for (String par : cuerpo.split("&")) {
                int i = par.indexOf('=');
                if (i > 0) {
                    m.put(URLDecoder.decode(par.substring(0, i), StandardCharsets.UTF_8),
                          URLDecoder.decode(par.substring(i + 1), StandardCharsets.UTF_8));
                }
            }
        }
        return m;
    }

    public static void responder(HttpExchange ex, int codigo, String cuerpo, String tipo) throws IOException {
        byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", tipo + "; charset=utf-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(codigo, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    public static void texto(HttpExchange ex, int codigo, String cuerpo) throws IOException {
        responder(ex, codigo, cuerpo, "text/plain");
    }

    public static void bytes(HttpExchange ex, byte[] datos, String tipo) throws IOException {
        ex.getResponseHeaders().set("Content-Type", tipo);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(200, datos.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(datos);
        }
    }

    public static void redirigir(HttpExchange ex, String destino) throws IOException {
        ex.getResponseHeaders().set("Location", destino);
        ex.sendResponseHeaders(303, -1);
        ex.close();
    }

    /** Convierte "a=1;b=2" en un mapa (formato de /estado). */
    public static Map<String, String> kv(String s) {
        Map<String, String> m = new LinkedHashMap<>();
        if (s == null) return m;
        for (String par : s.trim().split(";")) {
            int i = par.indexOf('=');
            if (i > 0) m.put(par.substring(0, i).trim(), par.substring(i + 1).trim());
        }
        return m;
    }
}
