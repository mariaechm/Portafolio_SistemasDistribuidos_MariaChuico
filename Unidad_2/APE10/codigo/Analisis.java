/**
 * Parte 4: Analisis de resultados.
 * Cuenta mensajes, identifica al nuevo coordinador, analiza el tiempo de
 * convergencia y compara el comportamiento con distinto numero de procesos.
 */
public class Analisis {

    /** Simula: falla el coordinador Pn, el proceso 'detector' detecta la falla e inicia la eleccion. */
    static SimuladorBully simular(int n, int detector, int... fallidos) {
        SimuladorBully sim = new SimuladorBully(n);
        for (int f : fallidos) {
            sim.fallar(f, 0);
        }
        long tDet = sim.detectarFalla(detector, 0);
        sim.eleccion(detector, tDet);
        return sim;
    }

    static void fila(int n, String caso, int detector, int... fallidos) {
        SimuladorBully sim = simular(n, detector, fallidos);
        RegistroMensajes r = sim.getRegistro();
        System.out.printf("  %3d | %-17s | %8d | %4d | %11d | %5d | P%-6d | %6d ms%n",
                n, caso + " (P" + detector + ")", r.getElection(), r.getOk(), r.getCoordinator(),
                r.getTotal(), sim.getNuevoCoordinador(), sim.getTiempoConvergencia());
    }

    public static void main(String[] args) {
        System.out.println("=== PARTE 4: Analisis de resultados ===");

        SimuladorBully base = simular(5, 2, 5);
        RegistroMensajes r = base.getRegistro();
        System.out.println("1) Total de mensajes (5 procesos, falla P5, detecta P2): " + r.getTotal()
                + "  (ELECTION=" + r.getElection() + ", OK=" + r.getOk()
                + ", COORDINATOR=" + r.getCoordinator() + ")");
        System.out.println("2) Nuevo coordinador: P" + base.getNuevoCoordinador()
                + " (proceso activo con mayor ID)");
        System.out.println("3) Tiempo de convergencia: " + base.getTiempoConvergencia() + " ms"
                + " = deteccion (" + SimuladorBully.TIMEOUT + " ms) + eleccion ("
                + (base.getTiempoConvergencia() - SimuladorBully.TIMEOUT) + " ms)");
        System.out.println();

        System.out.println("4) Comparacion con diferente numero de procesos (falla el coordinador Pn):");
        System.out.println("    N  | Detecta           | ELECTION |   OK | COORDINATOR | TOTAL | Lider   | Tiempo");
        System.out.println("  -----+-------------------+----------+------+-------------+-------+---------+---------");
        int[] tamanos = {5, 10, 20, 50};
        for (int n : tamanos) {
            fila(n, "peor caso", 1, n);
            fila(n, "guia", 2, n);
            fila(n, "mejor caso", n - 1, n);
            System.out.println("  -----+-------------------+----------+------+-------------+-------+---------+---------");
        }
        System.out.println();

        System.out.println("5) Falla simultanea de varios procesos (N=5, fallan P4 y P5, detecta P2):");
        SimuladorBully doble = simular(5, 2, 4, 5);
        doble.getRegistro().imprimir();
        System.out.println("   Total de mensajes: " + doble.getRegistro().getTotal()
                + " | Nuevo coordinador: P" + doble.getNuevoCoordinador()
                + " | Tiempo: " + doble.getTiempoConvergencia() + " ms");
    }
}
