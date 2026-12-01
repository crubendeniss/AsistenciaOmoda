package pe.omoda.asistencia;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

final class VistaBiometrica extends JPanel {
    private static final Color PANEL = new Color(0x13283D);
    private static final Color GUIA = new Color(0x68E3CA);
    private final JLabel titulo = new JLabel("", SwingConstants.CENTER);
    private final JLabel estado = new JLabel("", SwingConstants.CENTER);
    private String metodo;

    VistaBiometrica() {
        super(new BorderLayout(0, 12));
        setBackground(PANEL);
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        titulo.setForeground(Color.WHITE);
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 16f));
        estado.setForeground(new Color(0xC3D8E8));
        add(titulo, BorderLayout.NORTH);
        add(estado, BorderLayout.SOUTH);
        JPanel dibujo = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D imagen = (Graphics2D) g.create();
                try {
                    imagen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    imagen.translate(getWidth() / 2 - 80, getHeight() / 2 - 68);
                    pintar(imagen);
                } finally {
                    imagen.dispose();
                }
            }
        };
        dibujo.setOpaque(false);
        dibujo.setPreferredSize(new Dimension(205, 166));
        add(dibujo, BorderLayout.CENTER);
    }

    void actualizar(String metodo, String persona) {
        this.metodo = metodo;
        titulo.setText("HUELLA".equals(metodo) ? "Escaneo de huella simulado" : "Escaneo facial simulado");
        estado.setText(persona == null ? "Selecciona un empleado" : "Empleado seleccionado");
        repaint();
    }

    private void pintar(Graphics2D g) {
        g.setColor(new Color(0x21445A));
        g.fillRoundRect(10, 8, 140, 120, 24, 24);
        g.setColor(GUIA);
        g.setStroke(new java.awt.BasicStroke(2f));
        g.drawRoundRect(17, 15, 126, 106, 22, 22);
        if ("HUELLA".equals(metodo)) {
            for (int i = 0; i < 4; i++) {
                int separacion = i * 7;
                g.drawArc(48 + separacion, 36 + separacion, 64 - 2 * separacion,
                        78 - 2 * separacion, 15, 290);
            }
        } else {
            g.drawOval(62, 32, 36, 36);
            g.drawArc(47, 75, 66, 54, 3, 174);
        }
        g.setColor(new Color(0xB7FBEF));
        g.drawLine(26, 76, 134, 76);
    }
}
