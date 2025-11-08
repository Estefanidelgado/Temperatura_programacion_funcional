import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;


// Import para JCalendar
import com.toedter.calendar.JCalendar;

public class TemperatureGUI extends JFrame {
   private static final Color COLOR_FONDO = new Color(245, 248, 255);   // Fondo general azul muy claro
   private static final Color COLOR_PANEL = new Color(255, 255, 255);   // Paneles blancos
   private static final Color COLOR_BOTON = new Color(100, 149, 237);   // Azul cornflower
   private static final Color COLOR_TEXTO = new Color(40, 40, 40);      // Texto gris oscuro
   private static final Color COLOR_BORDE = new Color(200, 210, 230);   // Bordes suaves


    static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    static final Charset CSV_CHARSET = StandardCharsets.ISO_8859_1;

    BarChartPanel grafica = new BarChartPanel();

    static class TemperatureRecord {
        final String city; final LocalDate date; final double temp;
        TemperatureRecord(String c, LocalDate d, double t) {
            city = c; date = d; temp = t;
        }
        String city() { return city; }
        LocalDate date() { return date; }
        double temp() { return temp; }
    }
       static class BarChartPanel extends JPanel {
      private Map<String, Double> data = new LinkedHashMap<>();

      void setData(Map<String, Double> m) {
         this.data = m.entrySet().stream()
                 .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                 .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
         revalidate();
         repaint();
      }

      @Override
      protected void paintComponent(Graphics g) {
         super.paintComponent(g);
         Graphics2D g2 = (Graphics2D) g;
         g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         Insets ins = getInsets();
         int w = getWidth() - ins.left - ins.right, h = getHeight() - ins.top - ins.bottom;
         int left = ins.left + 80, right = ins.left + 20, top = ins.top + 20, bottom = ins.top + 50;
         int plotW = w - left - right, plotH = h - top - bottom;

         g2.setColor(new Color(250, 250, 255));
         g2.fillRect(left, top, plotW, plotH);
         g2.setColor(new Color(200, 200, 200));
         g2.drawRect(left, top, plotW, plotH);

         if (data == null || data.isEmpty()) {
            g2.setColor(Color.DARK_GRAY);
            g2.drawString("Sin datos para graficar", left + 10, top + 20);
            return;
         }

         double max = data.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
         int n = data.size();
         int barW = Math.max(10, plotW / Math.max(n, 1) - 10);

         g2.setColor(new Color(220, 220, 235));
         for (int i = 0; i <= 10; i++) {
             int y = top + (int) (plotH * i / 10.0);
             g2.drawLine(left, y, left + plotW, y);
         }

         int x = left + 10;
         int labelY = top + plotH + 20;
         g2.setFont(g2.getFont().deriveFont(11f));

         for (Map.Entry<String, Double> e : data.entrySet()) {
             double v = e.getValue();
             int barH = (int) Math.round(v / max * plotH);
             int y = top + plotH - barH;

             // 🌡️ Color pastel según el valor
             Color barColor;
             if (v <= 10) { 
                 barColor = new Color(173, 216, 230);  // Azul claro
             } else if (v <= 20) { 
                 barColor = new Color(187,222,251);
             } else if (v <= 30) { 
                 barColor = new Color(255,204,204);
             } else { 
                 barColor = new Color(255, 160, 160);  // Rojo pastel
             }

             g2.setColor(barColor);
             g2.fillRoundRect(x, y, barW, barH, 10, 10);

             g2.setColor(new Color(100, 100, 100, 70));
             g2.drawRoundRect(x, y, barW, barH, 10, 10);

             g2.setColor(Color.DARK_GRAY);
             String val = String.format(Locale.US, "%.1f", v);
             g2.drawString(val, x + (barW - g2.getFontMetrics().stringWidth(val)) / 2, y - 4);

             String city = e.getKey();
             int sw = g2.getFontMetrics().stringWidth(city);
             int cx = x + (barW - sw) / 2;
             g2.drawString(city, Math.max(left, cx), labelY);

             x += barW + 10;
         }

         g2.setColor(Color.BLACK);
         g2.drawString("Promedio (°C)", left - 75, top - 5);
      }

      @Override
      public Dimension getPreferredSize() {
         return new Dimension(900, 420);
      }
   }

    public TemperatureGUI(String title) {
        super(title);
        this.all = null;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(600, 400);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel panel = new JPanel();
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setBackground(new Color(245, 248, 255)); // azul muy claro
        panel.add(new JLabel("🌤️ Bienvenido al programa de Temperaturas"));
        add(panel, BorderLayout.CENTER);
    }
 
    static List<TemperatureRecord> loadCsv(Path csvPath) throws IOException {
        try (BufferedReader br = Files.newBufferedReader(csvPath, CSV_CHARSET)) {
            return br.lines()
                    .map(String::trim).filter(l -> !l.isEmpty())
                    .map(TemperatureGUI::parseLine).filter(Objects::nonNull)
                    .collect(Collectors.toList());
        }
    }

    static TemperatureRecord parseLine(String line) {
        String raw = line;
        if (raw.length() >= 2 && raw.startsWith("\"") && raw.endsWith("\""))
            raw = raw.substring(1, raw.length() - 1);
        String[] p = raw.split(",", -1);
        if (p.length != 3) return null;
        String city = p[0].trim(), dateS = p[1].trim(), tempS = p[2].trim();
        if (city.equalsIgnoreCase("Ciudad") || dateS.equalsIgnoreCase("Fecha")) return null;
        try {
            LocalDate d = LocalDate.parse(dateS, DF);
            double t = Double.parseDouble(tempS.replace(',', '.'));
            return new TemperatureRecord(city, d, t);
        } catch (Exception e) {
            return null;
        }
    }

    static Map<String, Double> avgByCity(List<TemperatureRecord> all, LocalDate s, LocalDate e) {
        return all.stream()
                .filter(r -> !r.date().isBefore(s) && !r.date().isAfter(e))
                .collect(Collectors.groupingBy(TemperatureRecord::city,
                        Collectors.averagingDouble(TemperatureRecord::temp)));
    }

    static Optional<TemperatureRecord> hottestAt(List<TemperatureRecord> all, LocalDate d) {
        return all.stream().filter(r -> r.date().equals(d))
                .max(Comparator.comparingDouble(TemperatureRecord::temp));
    }

    static Optional<TemperatureRecord> coldestAt(List<TemperatureRecord> all, LocalDate d) {
        return all.stream().filter(r -> r.date().equals(d))
                .min(Comparator.comparingDouble(TemperatureRecord::temp));
    }

   

    // ======= Componentes con JCalendar (¡sin JSpinner!) =======
    private final JCalendar calStart = new JCalendar();
    private final JCalendar calEnd = new JCalendar();
    private final JCalendar calDay = new JCalendar();

    private final JLabel lbRangeInfo = new JLabel(" ");
    private final JLabel lbHot = new JLabel(" ");
    private final JLabel lbCold = new JLabel(" ");
    private final JTable statsTable = new JTable(new DefaultTableModel(new Object[]{"Ciudad", "Promedio (°C)"}, 0));
    private final BarChartPanel chart = new BarChartPanel();

    private final List<TemperatureRecord> all;

    public TemperatureGUI(List<TemperatureRecord> data) {
        super("Temperaturas - Calendario Visual");
        setIconImage(new ImageIcon("img/sun.png").getImage());
        this.all = data;
        UIManager.put("Panel.background", new Color(240, 230, 255));   // Fondo general azul claro
        UIManager.put("OptionPane.background", new Color(240, 230, 255));
        UIManager.put("Button.background", new Color(150, 140, 200));  // Azul cornflower
        UIManager.put("Button.foreground", Color.WHITE);
        UIManager.put("Label.foreground", new Color(40, 40, 40));      // Texto gris oscuro
        UIManager.put("TabbedPane.background", new Color(255, 255, 255));
        UIManager.put("TabbedPane.foreground", new Color(40, 40, 40));
        UIManager.put("ScrollPane.background", new Color(255, 255, 255));
        UIManager.put("Table.background", new Color(255, 255, 255));
        UIManager.put("Table.foreground", new Color(40, 40, 40));
        UIManager.put("Viewport.background", new Color(255, 255, 255));
        UIManager.put("JCalendar.background", new Color(255, 255, 255));

        getContentPane().setBackground(COLOR_FONDO);
        setDefaultCloseOperation(EXIT_ON_CLOSE);





        // Fechas iniciales por defecto
        Calendar cal = Calendar.getInstance();
        cal.set(2024, Calendar.JANUARY, 1);
        calStart.setCalendar(cal);
        cal.set(2024, Calendar.JANUARY, 31);
        calEnd.setCalendar(cal);
        cal.set(2024, Calendar.JANUARY, 15);
        calDay.setCalendar(cal);

        // Panel izquierdo: calendarios visibles
        JPanel calendarPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        calendarPanel.setBorder(new EmptyBorder(10, 10, 10, 20));
        calendarPanel.setBackground(new Color(255, 250, 255)); // Suave tono rosado-lila

        // Fuente personalizada para las etiquetas
        Font labelFont = new Font("Poppins", Font.BOLD, 24);
        Color labelColor = new Color(60, 50, 70); // Gris-violeta elegante

      // Crear las etiquetas con estilo
     JLabel lblStart = new JLabel("Rango: Fecha inicial");
     lblStart.setFont(labelFont);
     lblStart.setForeground(labelColor);

     JLabel lblEnd = new JLabel("Rango: Fecha final");
     lblEnd.setFont(labelFont);
     lblEnd.setForeground(labelColor);

     JLabel lblDay = new JLabel("Fecha para extremos");
     lblDay.setFont(labelFont);
     lblDay.setForeground(labelColor);

     // Agregar al panel
     calendarPanel.add(lblStart);
     calendarPanel.add(calStart);
     calendarPanel.add(lblEnd);
     calendarPanel.add(calEnd);
     calendarPanel.add(lblDay);
     calendarPanel.add(calDay);
        // Botones
       JButton btCalc = new JButton(" Calcular rango ");
btCalc.setIcon(new ImageIcon("imagenes/rainbow.png")); // ruta relativa al proyecto
btCalc.setHorizontalTextPosition(SwingConstants.RIGHT);
btCalc.setIconTextGap(8);


btCalc.addActionListener(this::onCalcRange);
btCalc.setFocusPainted(false);
btCalc.setBackground(new Color(255, 223, 186));  
btCalc.setForeground(new Color(60, 50, 50));
btCalc.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
btCalc.setHorizontalTextPosition(SwingConstants.RIGHT);
btCalc.setIconTextGap(8);
btCalc.setFont(new Font("Poppins", Font.BOLD, 14));
btCalc.setPreferredSize(new Dimension(180, 40)); 

JButton btExt = new JButton(" Buscar extremos ", new ImageIcon("imagenes/cloudy.png"));
btExt.addActionListener(this::onCalcExtremes);
btExt.setFocusPainted(false);
btExt.setBackground(new Color(255, 182, 193)); 
btExt.setForeground(new Color(60, 50, 50));
btExt.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
btExt.setIconTextGap(8); // 
btExt.setPreferredSize(new Dimension(180, 40));
btExt.setFont(new Font("Poppins", Font.BOLD, 14));
btExt.setPreferredSize(new Dimension(190, 40));

//Panel que contiene los botones
JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
buttonPanel.setBackground(new Color(255, 255, 255)); // fondo blanco limpio
buttonPanel.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(new Color(220, 220, 230), 1),
        BorderFactory.createEmptyBorder(10, 20, 10, 20)
));
buttonPanel.add(btCalc);
buttonPanel.add(btExt);
  

        // Pestañas
       JTabbedPane tabs = new JTabbedPane();
       tabs.setBackground(COLOR_PANEL);
       tabs.setOpaque(true); // 🔹 importante para que se vea el color

       JPanel pg = new JPanel(new BorderLayout());
       pg.setBackground(COLOR_PANEL);
       pg.add(new JScrollPane(chart), BorderLayout.CENTER);
       pg.add(lbRangeInfo, BorderLayout.SOUTH);
       tabs.add("Gráfica", pg);

       JPanel ps = new JPanel(new BorderLayout(10, 10));
       ps.setBorder(new EmptyBorder(8, 8, 8, 8));
       ps.setBackground(COLOR_PANEL);
       statsTable.setFillsViewportHeight(true);

       JScrollPane scrollStats = new JScrollPane(statsTable);
       scrollStats.getViewport().setBackground(COLOR_PANEL); // ✅ hace visible el fondo
       ps.add(scrollStats, BorderLayout.CENTER);

       JPanel pInfo = new JPanel(new GridLayout(2, 1));
       pInfo.setBackground(COLOR_PANEL);
       pInfo.add(lbHot);
       pInfo.add(lbCold);
       ps.add(pInfo, BorderLayout.SOUTH);
       tabs.add("Estadísticas", ps);
   

        // Layout completo
        setLayout(new BorderLayout());
        add(calendarPanel, BorderLayout.WEST);
        add(tabs, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        setSize(1100, 700);
        setLocationRelativeTo(null);
    }

    private static LocalDate ldFromCalendar(JCalendar cal) {
        Date date = cal.getDate();
        if (date == null) return LocalDate.now();
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private void onCalcRange(ActionEvent e) {
        LocalDate s = ldFromCalendar(calStart);
        LocalDate d = ldFromCalendar(calEnd);
        if (d.isBefore(s)) {
            LocalDate tmp = s;
            s = d;
            d = tmp;
        }

        Map<String, Double> avg = avgByCity(all, s, d);
        lbRangeInfo.setText("Promedios del " + s.format(DF) + " al " + d.format(DF) + " (ciudades: " + avg.size() + ")");
        chart.setData(avg);

        DefaultTableModel model = (DefaultTableModel) statsTable.getModel();
        model.setRowCount(0);
        avg.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .forEach(entry ->
                        model.addRow(new Object[]{entry.getKey(), String.format(Locale.US, "%.2f", entry.getValue())})
                );
    }

    private void onCalcExtremes(ActionEvent e) {
        LocalDate day = ldFromCalendar(calDay);
        Optional<TemperatureRecord> hot = hottestAt(all, day);
        Optional<TemperatureRecord> cold = coldestAt(all, day);

        if (!hot.isPresent() && !cold.isPresent()) {
            lbHot.setText("No hay datos para esa fecha.");
            lbCold.setText(" ");
        } else {
            lbHot.setText(hot.map(r -> "Más calurosa: " + r.city() + " (" + String.format("%.2f", r.temp()) + " °C)")
                    .orElse("Más calurosa: s/d"));
            lbCold.setText(cold.map(r -> "Más fría: " + r.city() + " (" + String.format("%.2f", r.temp()) + " °C)")
                    .orElse("Más fría: s/d"));
        }
    }

    public static void main(String[] args) {
        Path csv = Path.of(args.length > 0 ? args[0] : "temperatura.csv");
        List<TemperatureRecord> rows;
        try {
            rows = loadCsv(csv);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(null, "No pude leer el CSV:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> new TemperatureGUI(rows).setVisible(true));
    }

}