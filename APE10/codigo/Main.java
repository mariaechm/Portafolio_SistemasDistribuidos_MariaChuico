import java.util.ArrayList;
import java.util.List;

/**
 * Parte 1: Preparacion del entorno.
 * Programa base que representa procesos distribuidos mediante objetos.
 */
public class Main {

    // Cada objeto de esta clase representa un nodo del sistema distribuido
    static class Nodo {
        int id;
        boolean activo;

        Nodo(int id) {
            this.id = id;
            this.activo = true;
        }

        @Override
        public String toString() {
            return "P" + id + " [" + (activo ? "ACTIVO" : "INACTIVO") + "]";
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Practica_Bully - Verificacion del entorno ===");
        System.out.println("Java version: " + System.getProperty("java.version"));
        System.out.println("Sistema operativo: " + System.getProperty("os.name"));
        System.out.println();

        // Crear 5 procesos distribuidos como objetos
        List<Nodo> sistema = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            sistema.add(new Nodo(i));
        }

        System.out.println("Procesos del sistema distribuido:");
        for (Nodo n : sistema) {
            System.out.println("  " + n);
        }
        System.out.println();
        System.out.println("Entorno listo para la Parte 2 (clase Proceso).");
    }
}