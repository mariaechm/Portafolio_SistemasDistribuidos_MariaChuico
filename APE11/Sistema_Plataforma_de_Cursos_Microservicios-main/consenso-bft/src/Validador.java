import java.util.Map;

/**
 * Valida la transaccion "Aprobar inscripcion" con las APIs reales del LMS.
 *
 * Transaccion = "estudianteId|cursoId".
 *  - ms-usuarios: GET /api/v1/usuarios/me  (cabeceras X-User-Id / X-User-Rol)
 *                 -> el estudiante existe, tiene rol ESTUDIANTE y esta activo.
 *  - ms-cursos:   GET /api/v1/cursos/{cursoId}/validar
 *                 -> el curso existe, es inscribible y tiene cupos.
 * Si las dos validaciones pasan, el voto honesto es SI; si no, NO.
 *
 * Con VALIDACION=simulada (pruebas sin el LMS levantado) el resultado se calcula
 * a partir del texto de la transaccion, igual en todos los nodos (aprox. 70 % SI).
 */
public class Validador {

    private final String modo;
    private final String usuariosUrl;
    private final String cursosUrl;
    private final Bitacora log;

    public Validador(String modo, String usuariosUrl, String cursosUrl, Bitacora log) {
        this.modo = modo;
        this.usuariosUrl = usuariosUrl;
        this.cursosUrl = cursosUrl;
        this.log = log;
    }

    public String getModo() { return modo; }

    public String validar(String transaccion) {
        if (!"api".equalsIgnoreCase(modo)) {
            return Math.floorMod(transaccion.hashCode(), 10) < 7 ? "SI" : "NO";
        }
        String[] partes = transaccion.split("\\|");
        if (partes.length != 2) {
            log.log("VALIDACION", "transaccion mal formada: " + transaccion + " -> NO");
            return "NO";
        }
        String estudiante = partes[0].trim(), curso = partes[1].trim();

        Http.Respuesta u = Http.get(usuariosUrl + "/api/v1/usuarios/me", 2000,
                Map.of("X-User-Id", estudiante, "X-User-Rol", "ESTUDIANTE"));
        boolean estudianteOk = u.ok() && u.cuerpo().replace(" ", "").contains("\"rol\":\"ESTUDIANTE\"")
                && u.cuerpo().replace(" ", "").contains("\"activo\":true");

        Http.Respuesta c = Http.get(cursosUrl + "/api/v1/cursos/" + Http.enc(curso) + "/validar", 2000);
        String cuerpoCurso = c.cuerpo().replace(" ", "");
        boolean cursoOk = c.ok() && cuerpoCurso.contains("\"inscribible\":true")
                && !cuerpoCurso.contains("\"cuposDisponibles\":0");

        String voto = estudianteOk && cursoOk ? "SI" : "NO";
        log.log("VALIDACION", "ms-usuarios=" + (u.codigo() == -1 ? "sin respuesta" : u.codigo())
                + " estudiante " + (estudianteOk ? "valido" : "NO valido")
                + " | ms-cursos=" + (c.codigo() == -1 ? "sin respuesta" : c.codigo())
                + " curso " + (cursoOk ? "inscribible" : "NO inscribible") + " -> voto honesto " + voto);
        return voto;
    }
}
