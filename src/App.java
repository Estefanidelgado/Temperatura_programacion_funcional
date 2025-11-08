import java.awt.Font;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLightLaf;

public class App {
    public static void main(String[] args) {
        // Aplica el tema visual moderno
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("Inter", Font.PLAIN, 14));
        System.out.println("Look & Feel actual: " + UIManager.getLookAndFeel().getName());

        // Lanza la GUI en el hilo de Swing
        SwingUtilities.invokeLater(() -> {
            new TemperatureGUI("Conversor de Temperatura").setVisible(true);
        });
    }
}