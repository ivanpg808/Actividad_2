import common.AlgoritmoMultiobjetivo;
import common.ArchivoPareto;
import common.Instancia;
import common.ModeloCostes;
import common.Solucion;
import exact_bb.RamificacionPoda;
import experimentos.Experimentos;
import experimentos.GeneradorInstancias;
import geo_heuristic.HeuristicaGeometrica;
import metaheuristic.RecocidoSimulado;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Main {
    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);
        String cmd = args.length > 0 ? args[0] : "todo";
        Map<String, String> op = opciones(args);
        switch (cmd) {
            case "generar" -> GeneradorInstancias.generarTodas(Path.of(args.length > 1 && !args[1].startsWith("--") ? args[1] : "instances"));
            case "resolver" -> resolver(args, op);
            case "experimentos" -> experimentos(op);
            case "todo" -> {
                Path dir = Path.of(op.getOrDefault("instancias", "instances"));
                if (!Files.exists(dir.resolve("n10.json"))) {
                    System.out.println("Generando instancias...");
                    GeneradorInstancias.generarTodas(dir);
                }
                experimentos(op);
            }
            default -> {
                System.out.println("Comando desconocido: " + cmd);
                System.out.println("Comandos: todo | generar | resolver <instancia.json> | experimentos");
            }
        }
    }

    private static void experimentos(Map<String, String> op) throws Exception {
        int replicas = Integer.parseInt(op.getOrDefault("replicas", "5"));
        long bb = Long.parseLong(op.getOrDefault("bb-tiempo", "20000"));
        int sa = Integer.parseInt(op.getOrDefault("sa-iter", "2000"));
        System.out.printf("Experimentos: %d replicas, limite B&B = %d ms, SA = %d iter/destino por peso%n", replicas, bb, sa);
        new Experimentos(replicas, bb, sa).ejecutar(Path.of(op.getOrDefault("instancias", "instances")),
                Path.of(op.getOrDefault("salida", "resultados")));
    }

    private static void resolver(String[] args, Map<String, String> op) throws Exception {
        if (args.length < 2) { System.out.println("Falta el fichero de instancia"); return; }
        Instancia ins = Instancia.cargar(Path.of(args[1]));
        ModeloCostes m = new ModeloCostes(ins);
        System.out.printf("Instancia %s: N=%d, S=%d, zonas no-fly=%d, B=%.2f (modelo construido en %d ms)%n",
                ins.nombre, ins.numDestinos, ins.numEstaciones, ins.noFly.size(), ins.capacidadBateria, m.msConstruccion);
        String algo = op.getOrDefault("algo", "todos");
        long semilla = Long.parseLong(op.getOrDefault("semilla", "1"));
        long bb = Long.parseLong(op.getOrDefault("bb-tiempo", "20000"));
        List<AlgoritmoMultiobjetivo> lista = new ArrayList<>();
        if (algo.equals("bb") || algo.equals("todos")) lista.add(new RamificacionPoda(bb));
        if (algo.equals("geo") || algo.equals("todos")) lista.add(new HeuristicaGeometrica());
        if (algo.equals("sa") || algo.equals("todos")) lista.add(new RecocidoSimulado(Integer.parseInt(op.getOrDefault("sa-iter", "2000"))));
        for (AlgoritmoMultiobjetivo a : lista) {
            long t0 = System.nanoTime();
            ArchivoPareto ap = a.resolver(m, semilla);
            System.out.printf("%n--- %s: %.1f ms, %d soluciones no dominadas (%s)%n", a.nombre(), (System.nanoTime() - t0) / 1e6, ap.tam(), a.estadisticas());
            List<Solucion> sols = new ArrayList<>(ap.soluciones());
            sols.sort((x, y) -> Double.compare(x.distancia, y.distancia));
            for (Solucion s : sols) {
                StringBuilder r = new StringBuilder();
                for (int v : s.ruta) r.append(r.length() > 0 ? " -> " : "").append(ins.ids.get(v));
                System.out.printf("  dist=%7.3f  riesgo=%7.3f  recargas=%d  | %s%n", s.distancia, s.riesgo, s.recargas, r);
            }
        }
    }

    private static Map<String, String> opciones(String[] args) {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i < args.length - 1; i++)
            if (args[i].startsWith("--")) m.put(args[i].substring(2), args[i + 1]);
        return m;
    }
}
