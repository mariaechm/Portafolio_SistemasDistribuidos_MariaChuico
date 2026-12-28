/**
 * Cliente de consola para ejecutar cada parte de la Practica 11 sobre los nodos en ejecucion.
 *
 * Uso: java -cp bin Experimento <url de un nodo> <comando>
 *   parte1            estado de los nodos y registro de la eleccion Bully
 *   parte2            consenso simple: 0 bizantinos, 2 rondas con detalle
 *   parte3            fallas bizantinas: 2 bizantinos, 5 rondas con detalle
 *   parte4            0, 1, ..., f+1 bizantinos (20 rondas cada uno) y tabla N >= 3f+1
 *   ronda             una ronda con el estado actual
 *   resumen           tabla de resultados acumulados
 *   apagar <id>       simula la caida del nodo <id>
 *   encender <id>     recupera el nodo <id>
 *   reiniciar         borra los resultados acumulados
 *
 * Ejemplo: java -cp bin Experimento http://localhost:9107 parte3
 */
public class Experimento {

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("Uso: java -cp bin Experimento <url-nodo> <parte1|parte2|parte3|parte4|ronda|resumen|apagar ID|encender ID|reiniciar>");
            return;
        }
        String url = args[0].replaceAll("/+$", "");
        String cmd = args[1].toLowerCase();
        long largo = 600_000;

        switch (cmd) {
            case "parte1" -> {
                System.out.println("=== PARTE 1: Recuperacion del escenario (coordinador elegido con Bully) ===");
                System.out.println(get(url + "/sistema/estado"));
                System.out.println("Registro de la eleccion en este nodo:");
                for (String l : get(url + "/log").split("\n")) {
                    if (l.matches(".*\\] (ELECCION|ELECTION|OK|GANA|COORDINATOR|FALLA|ESTADO)\\s.*")) System.out.println("  " + l);
                }
            }
            case "parte2" -> {
                System.out.println("=== PARTE 2: Consenso simple (todos los nodos honestos) ===");
                System.out.println(post(url + "/experimento/escenario?bizantinos=0&rondas=2&detalle=true", largo));
            }
            case "parte3" -> {
                System.out.println("=== PARTE 3: Introduccion de fallas bizantinas (2 nodos) ===");
                System.out.println(post(url + "/experimento/escenario?bizantinos=2&rondas=5&detalle=true", largo));
            }
            case "parte4" -> {
                String estado = get(url + "/sistema/estado");
                int n = 0;
                for (String l : estado.split("\n")) if (l.contains(" ACTIVO ")) n++;
                int f = (n - 1) / 3;
                System.out.println("=== PARTE 4: Evaluacion de tolerancia a fallos | N=" + n + " nodos activos, f tolerable=" + f + " ===");
                for (int k = 0; k <= f + 1; k++) {
                    System.out.print(post(url + "/experimento/escenario?bizantinos=" + k + "&rondas=20", largo));
                }
                System.out.println();
                System.out.println(get(url + "/resumen"));
                System.out.println("Graficas: " + url + "/grafica/consenso.png y " + url + "/grafica/inconsistencias.png");
                System.out.println("Panel:    " + url + "/panel");
            }
            case "ronda" -> System.out.println(post(url + "/bft/ronda?detalle=true", largo));
            case "resumen" -> System.out.println(get(url + "/resumen"));
            case "reiniciar" -> System.out.println(post(url + "/experimento/reiniciar", 10_000));
            case "apagar", "encender" -> {
                if (args.length < 3) { System.out.println("Falta el id del nodo, ejemplo: apagar 7"); return; }
                System.out.println(post(url + "/sistema/accion?nodo=" + args[2] + "&accion=" + cmd, 10_000));
            }
            default -> System.out.println("Comando no reconocido: " + cmd);
        }
    }

    static String get(String url) {
        Http.Respuesta r = Http.get(url, 30_000);
        return r.codigo() == -1 ? "(sin respuesta de " + url + ")" : r.cuerpo();
    }

    static String post(String url, long timeout) {
        Http.Respuesta r = Http.post(url, timeout);
        return r.codigo() == -1 ? "(sin respuesta de " + url + ")" : r.cuerpo();
    }
}
