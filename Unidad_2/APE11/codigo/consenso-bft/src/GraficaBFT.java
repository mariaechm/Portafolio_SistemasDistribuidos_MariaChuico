import java.awt.Color;
import java.io.File;
import java.io.IOException;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;

/**
 * Graficas de la Parte 4 con JFreeChart (se guardan como PNG y se muestran en el panel).
 *  - % de rondas con consenso correcto segun el numero de nodos bizantinos.
 *  - % de rondas en que los nodos honestos tomaron decisiones distintas.
 */
public class GraficaBFT {

    private final DefaultCategoryDataset consenso = new DefaultCategoryDataset();
    private final DefaultCategoryDataset inconsistencias = new DefaultCategoryDataset();

    public void agregar(int n, int bizantinos, double pctConsenso, double pctInconsistencia) {
        String serie = "N = " + n + " nodos";
        String categoria = bizantinos + " bizantino" + (bizantinos == 1 ? "" : "s");
        consenso.addValue(pctConsenso, serie, categoria);
        inconsistencias.addValue(pctInconsistencia, serie, categoria);
    }

    private JFreeChart crear(String titulo, DefaultCategoryDataset datos) {
        JFreeChart chart = ChartFactory.createBarChart(titulo, "Nodos bizantinos", "% de rondas",
                datos, PlotOrientation.VERTICAL, true, true, false);
        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setRangeGridlinePaint(new Color(200, 200, 200));
        NumberAxis eje = (NumberAxis) plot.getRangeAxis();
        eje.setRange(0, 110);
        BarRenderer barras = (BarRenderer) plot.getRenderer();
        barras.setBarPainter(new StandardBarPainter());
        barras.setShadowVisible(false);
        barras.setSeriesPaint(0, new Color(31, 119, 180));
        barras.setSeriesPaint(1, new Color(255, 127, 14));
        barras.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator("{2}%", new java.text.DecimalFormat("0")));
        barras.setDefaultItemLabelsVisible(true);
        return chart;
    }

    public void guardar(File carpeta) throws IOException {
        carpeta.mkdirs();
        ChartUtils.saveChartAsPNG(new File(carpeta, "grafica_consenso.png"),
                crear("Rondas con consenso correcto", consenso), 800, 480);
        ChartUtils.saveChartAsPNG(new File(carpeta, "grafica_inconsistencias.png"),
                crear("Rondas con decisiones inconsistentes entre nodos honestos", inconsistencias), 800, 480);
    }
}
