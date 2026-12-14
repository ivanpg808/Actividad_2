package experimentos;

import common.AlgoritmoMultiobjetivo;
import common.ArchivoPareto;
import common.Instancia;
import common.Metricas;
import common.ModeloCostes;
import common.Solucion;
import exact_bb.RamificacionPoda;
import geo_heuristic.HeuristicaGeometrica;
import metaheuristic.RecocidoSimulado;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

public final class Experimentos {
    record Ejecucion(String instancia, int N, String algoritmo, int replica, double ms, double mbPico,
                     double mbAsignada, List<Solucion> frente, String extra) {}

    private final int replicas;
    private final long limiteBbMs;
    private final int iterSa;

    public Experimentos(int replicas, long limiteBbMs, int iterSa) {
        this.replicas = replicas;
        this.limiteBbMs = limiteBbMs;
        this.iterSa = iterSa;
    }

    private List<AlgoritmoMultiobjetivo> algoritmos() {
        return List.of(new RamificacionPoda(limiteBbMs), new HeuristicaGeometrica(), new RecocidoSimulado(iterSa));
    }

    public void ejecutar(Path dirInstancias, Path dirSalida) throws IOException {
        Files.createDirectories(dirSalida.resolve("fronteras"));
        Files.createDirectories(dirSalida.resolve("graficas"));
        List<Path> ficheros;
        try (Stream<Path> s = Files.list(dirInstancias)) {
            ficheros = new ArrayList<>(s.filter(p -> p.toString().endsWith(".json")).toList());
        }
        if (ficheros.isEmpty()) throw new IOException("No hay instancias .json en " + dirInstancias);

        List<Instancia> instancias = new ArrayList<>();
        for (Path f : ficheros) instancias.add(Instancia.cargar(f));
        instancias.sort((a, b) -> Integer.compare(a.numDestinos, b.numDestinos));

        StringBuilder runs = new StringBuilder("instancia,N,algoritmo,replica,tiempo_ms,memoria_pico_MB,memoria_asignada_MB,tam_frente,hv3,hv2,diversidad,extra\n");
        StringBuilder resumen = new StringBuilder("instancia,N,algoritmo,tiempo_medio_ms,tiempo_desv_ms,memoria_pico_MB,memoria_asignada_MB,tam_frente_medio,hv3_medio,hv3_desv,hv2_medio,diversidad_media,min_distancia,min_riesgo,min_recargas,extra\n");
        Map<String, Map<Integer, double[]>> agregados = new LinkedHashMap<>();
        int[] tams = instancias.stream().mapToInt(i -> i.numDestinos).toArray();

        calentarJvm(instancias.get(0));

        for (Instancia ins : instancias) {
            ModeloCostes m = new ModeloCostes(ins);
            System.out.printf("%n=== Instancia %s (N=%d, S=%d, %d zonas no-fly) | grafo de visibilidad: %d vertices, %d aristas, %d ms ===%n",
                    ins.nombre, ins.numDestinos, ins.numEstaciones, ins.noFly.size(),
                    m.grafo.vertices.size(), m.grafo.numAristas, m.msConstruccion);

            List<Ejecucion> ejecuciones = new ArrayList<>();
            for (AlgoritmoMultiobjetivo alg : algoritmos()) {
                for (int rep = 1; rep <= replicas; rep++) {
                    Ejecucion e = medir(alg, m, ins, rep);
                    ejecuciones.add(e);
                    System.out.printf(Locale.US, "  %-14s rep %d: %9.1f ms  pico %6.2f MB  asignada %8.2f MB  |frente|=%3d  %s%n",
                            alg.nombre(), rep, e.ms(), e.mbPico(), e.mbAsignada(), e.frente().size(), e.extra());
                }
            }

            List<double[]> todos = new ArrayList<>();
            for (Ejecucion e : ejecuciones) for (Solucion s : e.frente()) todos.add(s.objetivos());
            double[][] in = Metricas.idealNadir(todos);

            Map<String, List<double[]>> frentesGrafica = new LinkedHashMap<>();
            Solucion mejorDist = null;
            for (AlgoritmoMultiobjetivo alg : algoritmos()) {
                List<Ejecucion> mias = ejecuciones.stream().filter(e -> e.algoritmo().equals(alg.nombre())).toList();
                double[] t = new double[mias.size()], hv = new double[mias.size()], hv2 = new double[mias.size()], div = new double[mias.size()];
                double mem = 0, asig = 0, tam = 0, minD = Double.POSITIVE_INFINITY, minR = Double.POSITIVE_INFINITY, minC = Double.POSITIVE_INFINITY;
                for (int k = 0; k < mias.size(); k++) {
                    Ejecucion e = mias.get(k);
                    List<double[]> norm = Metricas.normalizar(e.frente().stream().map(Solucion::objetivos).toList(), in[0], in[1]);
                    t[k] = e.ms();
                    hv[k] = Metricas.hv3(norm);
                    hv2[k] = Metricas.hv2(frente2d(norm), Metricas.REF, Metricas.REF);
                    div[k] = Metricas.diversidad(norm);
                    mem = Math.max(mem, e.mbPico());
                    asig += e.mbAsignada() / mias.size();
                    tam += e.frente().size();
                    for (Solucion s : e.frente()) {
                        minD = Math.min(minD, s.distancia); minR = Math.min(minR, s.riesgo); minC = Math.min(minC, s.recargas);
                        if (mejorDist == null || s.distancia < mejorDist.distancia) mejorDist = s;
                    }
                    runs.append(String.format(Locale.US, "%s,%d,%s,%d,%.3f,%.3f,%.3f,%d,%.5f,%.5f,%.5f,%s%n", ins.nombre, ins.numDestinos,
                            alg.nombre(), e.replica(), e.ms(), e.mbPico(), e.mbAsignada(), e.frente().size(), hv[k], hv2[k], div[k], e.extra()));
                }
                resumen.append(String.format(Locale.US, "%s,%d,%s,%.3f,%.3f,%.3f,%.3f,%.1f,%.5f,%.5f,%.5f,%.5f,%.3f,%.3f,%.0f,%s%n",
                        ins.nombre, ins.numDestinos, alg.nombre(), media(t), desv(t), mem, asig, tam / mias.size(),
                        media(hv), desv(hv), media(hv2), media(div), minD, minR, minC, mias.get(mias.size() - 1).extra()));
                agregados.computeIfAbsent(alg.nombre(), k -> new LinkedHashMap<>())
                        .put(ins.numDestinos, new double[]{media(t), media(hv), desv(hv), media(div), desv(div)});

                List<Solucion> f1 = mias.get(0).frente();
                frentesGrafica.put(alg.nombre(), f1.stream().map(Solucion::objetivos).toList());
                StringBuilder fc = new StringBuilder("distancia,riesgo,recargas,energia,ruta\n");
                for (Solucion s : ordenarPorDistancia(f1)) {
                    StringBuilder r = new StringBuilder();
                    for (int v : s.ruta) r.append(r.length() > 0 ? "-" : "").append(ins.ids.get(v));
                    fc.append(String.format(Locale.US, "%.4f,%.4f,%d,%.4f,%s%n", s.distancia, s.riesgo, s.recargas, s.energia, r));
                }
                Files.writeString(dirSalida.resolve("fronteras").resolve(ins.nombre + "_" + alg.nombre() + ".csv"), fc.toString(), StandardCharsets.UTF_8);
            }
            GraficasSvg.frontera("Frontera de Pareto - " + ins.nombre + " (réplica 1)", frentesGrafica,
                    dirSalida.resolve("graficas").resolve("pareto_" + ins.nombre + ".svg"));
            GraficasSvg.mapa("Instancia " + ins.nombre + " - ruta de mínima distancia", m, mejorDist == null ? null : mejorDist.ruta,
                    dirSalida.resolve("graficas").resolve("mapa_" + ins.nombre + ".svg"));
        }

        Files.writeString(dirSalida.resolve("ejecuciones.csv"), runs.toString(), StandardCharsets.UTF_8);
        Files.writeString(dirSalida.resolve("resumen.csv"), resumen.toString(), StandardCharsets.UTF_8);

        Map<String, double[]> tiempo = new LinkedHashMap<>(), hv = new LinkedHashMap<>(), hvsd = new LinkedHashMap<>(),
                div = new LinkedHashMap<>(), divsd = new LinkedHashMap<>();
        for (Map.Entry<String, Map<Integer, double[]>> e : agregados.entrySet()) {
            double[] a = new double[tams.length], b = new double[tams.length], c = new double[tams.length], d = new double[tams.length], g = new double[tams.length];
            for (int i = 0; i < tams.length; i++) {
                double[] v = e.getValue().get(tams[i]);
                a[i] = v[0]; b[i] = v[1]; c[i] = v[2]; d[i] = v[3]; g[i] = v[4];
            }
            tiempo.put(e.getKey(), a); hv.put(e.getKey(), b); hvsd.put(e.getKey(), c); div.put(e.getKey(), d); divsd.put(e.getKey(), g);
        }
        Path g = dirSalida.resolve("graficas");
        GraficasSvg.lineasLogY("Tiempo medio de ejecución vs N (escala log)", "Número de destinos N", "Tiempo (ms, log10)", tams, tiempo, g.resolve("tiempo_vs_n.svg"));
        GraficasSvg.barras("Hipervolumen 3D dominado (normalizado, media ± desv.)", "Hipervolumen", tams, hv, hvsd, g.resolve("hipervolumen.svg"));
        GraficasSvg.barras("Diversidad de la frontera (distancia media entre soluciones)", "Distancia media normalizada", tams, div, divsd, g.resolve("diversidad.svg"));
        System.out.println("\nResultados escritos en " + dirSalida.toAbsolutePath());
    }

    @SuppressWarnings("deprecation")
    private Ejecucion medir(AlgoritmoMultiobjetivo alg, ModeloCostes m, Instancia ins, int rep) {
        System.gc();
        try { Thread.sleep(30); } catch (InterruptedException ignored) {}
        List<MemoryPoolMXBean> pools = ManagementFactory.getMemoryPoolMXBeans().stream()
                .filter(p -> p.getType() == MemoryType.HEAP).toList();
        long antes = 0;
        for (MemoryPoolMXBean p : pools) { p.resetPeakUsage(); antes += p.getUsage().getUsed(); }

        com.sun.management.ThreadMXBean hilos = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long id = Thread.currentThread().getId();
        long asignAntes = hilos.getThreadAllocatedBytes(id);

        long t0 = System.nanoTime();
        ArchivoPareto a = alg.resolver(m, 12345L * rep + ins.numDestinos);
        double ms = (System.nanoTime() - t0) / 1e6;

        long asignados = hilos.getThreadAllocatedBytes(id) - asignAntes;
        long pico = 0;
        for (MemoryPoolMXBean p : pools) pico += p.getPeakUsage().getUsed();
        double mb = Math.max(0, pico - antes) / (1024.0 * 1024.0);
        return new Ejecucion(ins.nombre, ins.numDestinos, alg.nombre(), rep, ms, mb, asignados / (1024.0 * 1024.0),
                new ArrayList<>(a.soluciones()), alg.estadisticas());
    }

    private void calentarJvm(Instancia ins) {
        ModeloCostes m = new ModeloCostes(ins);
        new RamificacionPoda(300).resolver(m, 1);
        new HeuristicaGeometrica().resolver(m, 1);
        new RecocidoSimulado(50).resolver(m, 1);
    }

    private static List<double[]> frente2d(List<double[]> norm) {
        List<double[]> r = new ArrayList<>();
        for (double[] p : norm) r.add(new double[]{p[0], p[1]});
        return r;
    }

    private static List<Solucion> ordenarPorDistancia(List<Solucion> l) {
        List<Solucion> r = new ArrayList<>(l);
        r.sort((a, b) -> Double.compare(a.distancia, b.distancia));
        return r;
    }

    static double media(double[] x) { double s = 0; for (double v : x) s += v; return s / x.length; }
    static double desv(double[] x) {
        if (x.length < 2) return 0;
        double mu = media(x), s = 0;
        for (double v : x) s += (v - mu) * (v - mu);
        return Math.sqrt(s / (x.length - 1));
    }
}
