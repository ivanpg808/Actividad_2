package common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class ArchivoPareto {
    private final List<Solucion> sols = new ArrayList<>();
    private final int maxTam;

    public ArchivoPareto() { this(Integer.MAX_VALUE); }
    public ArchivoPareto(int maxTam) { this.maxTam = maxTam; }

    public boolean agregar(Solucion x) {
        if (!x.factible) return false;
        double[] fx = x.objetivos();
        for (Solucion s : sols) if (Solucion.dominaDebil(s.objetivos(), fx)) return false;
        sols.removeIf(s -> Solucion.domina(fx, s.objetivos()));
        sols.add(x);
        if (sols.size() > maxTam) eliminarMasPoblada();
        return true;
    }

    public boolean dominaDebilA(double[] f) {
        for (Solucion s : sols) if (Solucion.dominaDebil(s.objetivos(), f)) return true;
        return false;
    }

    public List<Solucion> soluciones() { return sols; }
    public int tam() { return sols.size(); }

    public static double[] crowding(List<Solucion> l) {
        int n = l.size(), k = 3;
        double[] cd = new double[n];
        Integer[] idx = new Integer[n];
        for (int obj = 0; obj < k; obj++) {
            final int o = obj;
            for (int i = 0; i < n; i++) idx[i] = i;
            Arrays.sort(idx, Comparator.comparingDouble(i -> l.get(i).objetivos()[o]));
            double min = l.get(idx[0]).objetivos()[o], max = l.get(idx[n - 1]).objetivos()[o];
            cd[idx[0]] = cd[idx[n - 1]] = Double.POSITIVE_INFINITY;
            if (max - min < 1e-12) continue;
            for (int i = 1; i < n - 1; i++)
                cd[idx[i]] += (l.get(idx[i + 1]).objetivos()[o] - l.get(idx[i - 1]).objetivos()[o]) / (max - min);
        }
        return cd;
    }

    private void eliminarMasPoblada() {
        double[] cd = crowding(sols);
        int peor = 0;
        for (int i = 1; i < cd.length; i++) if (cd[i] < cd[peor]) peor = i;
        sols.remove(peor);
    }
}
