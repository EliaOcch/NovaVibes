/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package mystrow;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.border.TitledBorder;

/**
 *
 * @author allsupport
 */
public class StageCanvasPanel extends JPanel {

    private List<LightingFixture> fixtures = Collections.emptyList();
    private String selectedFixtureId;
    private boolean blackout;
    private boolean strobeBlankPhase;
    private Consumer<LightingFixture> onFixtureSelected;

    public StageCanvasPanel() {
        setBackground(new Color(18, 20, 26));
        setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(65, 72, 90)),
                "Pianta del Palco (clicca un proiettore)",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                getFont(),
                Color.LIGHT_GRAY
        ));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                LightingFixture clicked = findFixtureAt(e.getX(), e.getY());
                if (clicked != null) {
                    selectedFixtureId = clicked.getId();
                    repaint();
                    if (onFixtureSelected != null) {
                        onFixtureSelected.accept(clicked);
                    }
                }
            }
        });
    }

    public void setOnFixtureSelected(Consumer<LightingFixture> listener) {
        this.onFixtureSelected = listener;
    }

    public void setSelectedFixtureId(String id) {
        this.selectedFixtureId = id;
        repaint();
    }

    public void renderState(List<LightingFixture> fixtures, boolean blackout, boolean strobeBlankPhase) {
        this.fixtures = (fixtures != null) ? fixtures : Collections.emptyList();
        this.blackout = blackout;
        this.strobeBlankPhase = strobeBlankPhase;
        repaint();
    }

    private LightingFixture findFixtureAt(int x, int y) {
        int pad = 28;
        int w = Math.max(1, getWidth() - pad * 2);
        int h = Math.max(1, getHeight() - pad * 2);

        for (LightingFixture f : fixtures) {
            int cx = pad + (int) Math.round(f.getNormX() * w);
            int cy = pad + (int) Math.round(f.getNormY() * h);
            double dist = Math.hypot(x - cx, y - cy);
            if (dist <= 26) {
                return f;
            }
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int pad = 28;
        int w = Math.max(1, getWidth() - pad * 2);
        int h = Math.max(1, getHeight() - pad * 2);

        g2.setColor(new Color(42, 46, 58));
        g2.drawRect(pad, pad, w, h);
        g2.setColor(new Color(90, 96, 115));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.drawString("FONDO PALCO / TRUSS", pad + 10, pad + 16);
        g2.drawString("PROSCENIO / PUBBLICO", pad + 10, pad + h - 8);

        for (LightingFixture f : fixtures) {
            int cx = pad + (int) Math.round(f.getNormX() * w);
            int cy = pad + (int) Math.round(f.getNormY() * h);

            boolean effectiveBlank = blackout || strobeBlankPhase || f.getDimmer() == 0;
            Color beamColor = f.getEffectiveColor(effectiveBlank);

            if (!effectiveBlank) {
                g2.setColor(new Color(beamColor.getRed(), beamColor.getGreen(), beamColor.getBlue(), 65));
                g2.fillOval(cx - 34, cy - 34, 68, 68);
            }

            g2.setColor(beamColor);
            g2.fillOval(cx - 18, cy - 18, 36, 36);

            if (Objects.equals(f.getId(), selectedFixtureId)) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawOval(cx - 22, cy - 22, 44, 44);
                g2.setStroke(new BasicStroke(1f));
            } else {
                g2.setColor(new Color(130, 138, 158));
                g2.drawOval(cx - 18, cy - 18, 36, 36);
            }

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.drawString(f.getName(), cx - 24, cy + 31);
        }

        g2.dispose();
    }
}