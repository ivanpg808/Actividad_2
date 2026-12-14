package common;

import common.Geometria.Poligono;
import common.Geometria.Punto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

public final class GrafoVisibilidad {
    public static final double INFLADO = 0.03;

    public final List<Punto> vertices = new ArrayList<>();
    public final int numProblema;
    private final double[][] peso;
    public int numAristas = 0;

    public GrafoVisibilidad(List<Punto> nodosProblema, List<Poligono> zonas) {
        numProblema = nodosProblema.size();
        vertices.addAll(nodosProblema);
        for (Poligono p : zonas) vertices.addAll(p.inflado(INFLADO).v);

        int v = vertices.size();
        peso = new double[v][v];
        for (double[] fila : peso) Arrays.fill(fila, Double.POSITIVE_INFINITY);
        for (int i = 0; i < v; i++) {
            peso[i][i] = 0;
            for (int j = i + 1; j < v; j++) {
                if (Geometria.visible(vertices.get(i), vertices.get(j), zonas)) {
                    double d = vertices.get(i).dist(vertices.get(j));
                    peso[i][j] = peso[j][i] = d;
                    numAristas++;
                }
            }
        }
    }

    public boolean seVen(int i, int j) { return peso[i][j] < Double.POSITIVE_INFINITY; }

    public int[] dijkstra(int origen) {
        int v = vertices.size();
        double[] dist = new double[v];
        int[] pred = new int[v];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(pred, -1);
        dist[origen] = 0;
        PriorityQueue<double[]> cola = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        cola.add(new double[]{0, origen});
        boolean[] cerrado = new boolean[v];
        while (!cola.isEmpty()) {
            int u = (int) cola.poll()[1];
            if (cerrado[u]) continue;
            cerrado[u] = true;
            for (int w = 0; w < v; w++) {
                if (cerrado[w] || peso[u][w] == Double.POSITIVE_INFINITY) continue;

                double nd = dist[u] + peso[u][w];
                if (nd < dist[w] - 1e-12) {
                    dist[w] = nd;
                    pred[w] = u;
                    cola.add(new double[]{nd, w});
                }
            }
        }
        return pred;
    }

    public List<Punto> camino(int[] pred, int origen, int destino) {
        List<Punto> c = new ArrayList<>();
        for (int x = destino; x != -1; x = pred[x]) {
            c.add(0, vertices.get(x));
            if (x == origen) break;
        }
        if (c.isEmpty() || !c.get(0).equals(vertices.get(origen)))
            throw new IllegalStateException("No hay camino libre de zonas no-fly entre " + origen + " y " + destino);
        return c;
    }
}
