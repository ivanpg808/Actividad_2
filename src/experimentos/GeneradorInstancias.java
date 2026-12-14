package experimentos;

import common.Geometria;
import common.Geometria.Poligono;
import common.Geometria.Punto;
import common.Instancia;
import common.Instancia.ZonaSensible;
import common.ModeloCostes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class GeneradorInstancias {
    private GeneradorInstancias() {}

    public static Instancia generar(int N, long semilla) {
        Random rnd = new Random(semilla);
        Instancia ins = new Instancia();
        ins.nombre = "n" + N;
        Punto hub = new Punto(5, 5);

        int numPol = 3 + (N >= 15 ? 1 : 0) + (N >= 25 ? 1 : 0);
        List<double[]> circulos = new ArrayList<>();
        int intentos = 0;
        while (ins.noFly.size() < numPol && intentos++ < 10000) {
            double R = 0.7 + 0.6 * rnd.nextDouble();
            double cx = 1.5 + 7 * rnd.nextDouble(), cy = 1.5 + 7 * rnd.nextDouble();
            if (Math.hypot(cx - hub.x(), cy - hub.y()) < R + 0.6) continue;
            boolean choca = false;
            for (double[] c : circulos) if (Math.hypot(cx - c[0], cy - c[1]) < R + c[2] + 0.5) choca = true;
            if (choca) continue;
            List<Punto> pts = new ArrayList<>();
            for (int k = 0; k < 9; k++) {
                double ang = 2 * Math.PI * rnd.nextDouble(), rad = R * (0.6 + 0.4 * rnd.nextDouble());
                pts.add(new Punto(cx + rad * Math.cos(ang), cy + rad * Math.sin(ang)));
            }
            List<Punto> conv = new ArrayList<>();
            for (int idx : Geometria.envolventeConvexa(pts)) conv.add(pts.get(idx));
            if (conv.size() < 3) continue;
            ins.noFly.add(new Poligono(conv));
            circulos.add(new double[]{cx, cy, R});
        }

        ins.nodos.add(hub);
        ins.ids.add("H");
        while (ins.nodos.size() < N + 1) {
            Punto p = new Punto(0.3 + 9.4 * rnd.nextDouble(), 0.3 + 9.4 * rnd.nextDouble());
            if (valido(p, ins, 0.45)) { ins.nodos.add(p); ins.ids.add("D" + (ins.nodos.size() - 1)); }
        }
        ins.numDestinos = N;

        int numEst = 2 + N / 10;
        int s = 0;
        intentos = 0;
        while (s < numEst && intentos++ < 100000) {
            Punto p = new Punto(1 + 8 * rnd.nextDouble(), 1 + 8 * rnd.nextDouble());
            if (!valido(p, ins, 0.45)) continue;
            boolean lejos = p.dist(hub) > 2.2;
            for (int k = N + 1; k < ins.nodos.size(); k++) if (p.dist(ins.nodos.get(k)) < 3.0) lejos = false;
            if (!lejos && intentos < 50000) continue;
            ins.nodos.add(p);
            ins.ids.add("S" + (++s));
        }
        ins.numEstaciones = s;

        int numZ = 5 + N / 5;
        for (int k = 0; k < numZ; k++)
            ins.zonasSensibles.add(new ZonaSensible(new Punto(1 + 8 * rnd.nextDouble(), 1 + 8 * rnd.nextDouble()),
                    0.6 + 0.9 * rnd.nextDouble(), 0.5 + 2.5 * rnd.nextDouble()));
        double ang = 2 * Math.PI * rnd.nextDouble(), fuerza = 0.10 + 0.15 * rnd.nextDouble();
        ins.vientoX = fuerza * Math.cos(ang);
        ins.vientoY = fuerza * Math.sin(ang);

        ins.capacidadBateria = 1e9;
        ModeloCostes m = new ModeloCostes(ins);
        double req = 0;
        for (int a = 0; a <= N; a++) {
            int sa = a;
            if (a != 0) {
                sa = m.cargadores[0];
                for (int c : m.cargadores) if (m.c[a][c] < m.c[a][sa]) sa = c;
            }
            for (int b = 0; b <= N; b++) {
                if (b == sa) continue;
                double resB = (b == 0) ? 0 : m.reserva[b];
                req = Math.max(req, m.c[sa][b] + resB);
            }
        }
        ins.capacidadBateria = Math.ceil(req * 1.02 * 2) / 2.0;
        ins.validar();
        return ins;
    }

    private static boolean valido(Punto p, Instancia ins, double sep) {
        for (Poligono pol : ins.noFly) if (Geometria.puntoEnPoligono(p, pol.inflado(0.25))) return false;
        for (Punto q : ins.nodos) if (p.dist(q) < sep) return false;
        return true;
    }

    public static void generarTodas(Path dir) throws IOException {
        Files.createDirectories(dir);
        int[] tams = {10, 15, 20, 25};
        for (int N : tams) {
            Instancia ins = generar(N, 1000 + N);
            Path f = dir.resolve("n" + N + ".json");
            Files.writeString(f, ins.aJson(), StandardCharsets.UTF_8);
            System.out.printf("  Generada %s: %d destinos, %d estaciones, %d zonas no-fly, bateria=%.1f%n",
                    f, N, ins.numEstaciones, ins.noFly.size(), ins.capacidadBateria);
        }
    }
}
