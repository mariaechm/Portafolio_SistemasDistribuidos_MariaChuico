/**
 * Partes 2 y 3: Implementacion basica y simulacion de falla del coordinador.
 */
public class Bully {

    public static void main(String[] args) {
        System.out.println("=== PARTE 2: Implementacion basica ===");
        SimuladorBully sim = new SimuladorBully(5);
        System.out.println("Procesos creados (ID unico, estado y funcion enviarMensaje):");
        sim.imprimirProcesos();
        System.out.println("Coordinador inicial: P5 (mayor ID)");
        System.out.println();

        System.out.println("=== PARTE 3: Simulacion de falla del coordinador ===");
        sim.fallar(5, 0);
        long tDeteccion = sim.detectarFalla(2, 0);
        int nuevo = sim.eleccion(2, tDeteccion);

        System.out.println("Registro de mensajes intercambiados:");
        sim.getRegistro().imprimir();
        System.out.println();
        System.out.println("Estado final de los procesos:");
        sim.imprimirProcesos();
        System.out.println();

        RegistroMensajes r = sim.getRegistro();
        System.out.println("Resumen:");
        System.out.println("  Mensajes ELECTION   : " + r.getElection());
        System.out.println("  Mensajes OK         : " + r.getOk());
        System.out.println("  Mensajes COORDINATOR: " + r.getCoordinator());
        System.out.println("  TOTAL de mensajes   : " + r.getTotal());
        System.out.println("  Nuevo coordinador   : P" + nuevo);
        System.out.println("  Tiempo de convergencia: " + sim.getTiempoConvergencia()
                + " ms desde la falla (" + (sim.getTiempoConvergencia() - tDeteccion)
                + " ms desde la deteccion)");
        System.out.println("  (latencia por mensaje = " + SimuladorBully.LATENCIA
                + " ms, timeout = " + SimuladorBully.TIMEOUT + " ms)");
    }
}
