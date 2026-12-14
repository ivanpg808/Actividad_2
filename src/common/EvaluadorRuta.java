package common;

import java.util.Arrays;

public final class EvaluadorRuta {
    private final ModeloCostes m;
    public long evaluaciones = 0;

    public EvaluadorRuta(ModeloCostes m) { this.m = m; }

    public static final class Estado {
        public int actual = 0;
        public double bat, dist, riesgo, energia;
        public int recargas;

        public Estado(double bat) { this.bat = bat; }
        public Estado copia() {
            Estado e = new Estado(bat);
            e.actual = actual; e.dist = dist; e.riesgo = riesgo; e.energia = energia; e.recargas = recargas;
            return e;
        }
        public void copiarDe(Estado o) {
            actual = o.actual; bat = o.bat; dist = o.dist; riesgo = o.riesgo; energia = o.energia; recargas = o.recargas;
        }
    }

    public static final int DIRECTO = -1, IMPOSIBLE = -2;

    public int paso(Estado e, int sig) {
        int a = e.actual;
        double reservaSig = (sig == 0) ? 0 : m.reserva[sig];
        if (e.bat - m.c[a][sig] >= reservaSig - 1e-9) {
            mover(e, a, sig);
            e.bat -= m.c[a][sig];
            return DIRECTO;
        }
        int mejor = IMPOSIBLE;
        double mejorDesvio = Double.POSITIVE_INFINITY;
        for (int s : m.cargadores) {
            if (s == a || s == sig) continue;
            if (m.c[a][s] > e.bat + 1e-9) continue;
            if (m.B - m.c[s][sig] < reservaSig - 1e-9) continue;
            double desvio = m.d[a][s] + m.d[s][sig];
            if (desvio < mejorDesvio) { mejorDesvio = desvio; mejor = s; }
        }
        if (mejor == IMPOSIBLE) return IMPOSIBLE;
        mover(e, a, mejor);
        mover(e, mejor, sig);
        e.recargas++;
        e.bat = m.B - m.c[mejor][sig];
        return mejor;
    }

    private void mover(Estado e, int a, int b) {
        e.dist += m.d[a][b];
        e.riesgo += m.r[a][b];
        e.energia += m.c[a][b];
        e.actual = b;
    }

    public Solucion evaluar(int[] orden) {
        evaluaciones++;
        Estado e = new Estado(m.B);
        int[] ruta = new int[2 * orden.length + 2];
        int len = 0;
        ruta[len++] = 0;
        boolean factible = true;
        for (int k = 0; k <= orden.length; k++) {
            int sig = (k < orden.length) ? orden[k] : 0;
            int r = paso(e, sig);
            if (r == IMPOSIBLE) { factible = false; break; }
            if (r >= 0) ruta[len++] = r;
            ruta[len++] = sig;
        }
        return new Solucion(orden.clone(), Arrays.copyOf(ruta, len), e.dist, e.riesgo, e.energia, e.recargas, factible);
    }
}
