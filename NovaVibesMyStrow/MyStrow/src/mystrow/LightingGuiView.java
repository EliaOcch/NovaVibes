/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package mystrow;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.border.TitledBorder;

/**
 *
 * @author allsupport
 */
public class LightingGuiView extends JFrame {

    private static final Color BG_MAIN = new Color(22, 25, 32);
    private static final Color BG_PANEL = new Color(31, 35, 45);
    private static final Color FG_TEXT = new Color(232, 236, 244);

    private final DmxStageModel model;
    private LightingController controller;

    private final JComboBox<String> portCombo = new JComboBox<>();
    private final JButton refreshPortsBtn = new JButton("Aggiorna Porte");
    private final JButton connectBtn = new JButton("Connetti");
    private final JButton disconnectBtn = new JButton("Disconnetti");
    private final JLabel statusLabel = new JLabel("Stato: Disconnesso");

    private final StageCanvasPanel stageCanvasPanel = new StageCanvasPanel();
    private final List<JCheckBox> fixtureCheckBoxes = new ArrayList<>();

    private final JSlider dimmerSlider = createChannelSlider(200);
    private final JSlider redSlider = createChannelSlider(255);
    private final JSlider greenSlider = createChannelSlider(180);
    private final JSlider blueSlider = createChannelSlider(120);
    private final JSlider strobeSlider = createChannelSlider(0);
    private final JSlider masterSlider = createChannelSlider(255);
    private final JToggleButton blackoutBtn = new JToggleButton("BLACKOUT");

    private final JPanel paletteButtonsPanel = new JPanel(new GridLayout(0, 3, 6, 6));
    private final JButton saveCustomColorBtn = new JButton("+ Salva Colore");
    private final JButton removeColorBtn = new JButton("Rimuovi Colore");

    private final JPanel sceneButtonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
    private final JButton saveSceneBtn = new JButton("+ Salva Scena");
    private final JButton removeSceneBtn = new JButton("Rimuovi Scena");

    private final JTextArea dmxMonitorArea = new JTextArea(5, 40);
    private boolean updatingControls = false;

    public LightingGuiView(DmxStageModel model) {
        super("MyStrow - DMX512 Lighting Controller");
        this.model = model;

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1160, 760);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        add(buildTopUsbBar(), BorderLayout.NORTH);
        add(buildCenterStageArea(), BorderLayout.CENTER);
        add(buildRightControlsPanel(), BorderLayout.EAST);
        add(buildBottomMonitorAndScenesPanel(), BorderLayout.SOUTH);

        wireEvents();
        applyDarkTheme();
        refreshPaletteBar();
        refreshScenesBar();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (controller != null) {
                    controller.onDisconnectUsbPort();
                } else if (model != null) {
                    model.saveUserData();
                }
                dispose();
                System.exit(0);
            }
        });
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1160, 760);
        setLocationRelativeTo(null);
        applyCustomWindowIcon();
    }

    public void setController(LightingController controller) {
        this.controller = controller;
    }

    public void refreshUsbPorts() {
        String[] ports = UsbDmxOutput.listAvailablePorts();
        portCombo.removeAllItems();
        for (String p : ports) {
            portCombo.addItem(p);
        }
    }

    public void setUsbConnected(boolean connected, String portName) {
        connectBtn.setEnabled(!connected);
        disconnectBtn.setEnabled(connected);
        portCombo.setEnabled(!connected);
        refreshPortsBtn.setEnabled(!connected);

        if (connected) {
            statusLabel.setText("Stato: Connesso su " + portName + " @ 250000 baud");
            statusLabel.setForeground(new Color(65, 215, 115));
        } else {
            statusLabel.setText("Stato: Disconnesso");
            statusLabel.setForeground(new Color(235, 85, 85));
        }
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Errore MyStrow", JOptionPane.ERROR_MESSAGE);
    }

    public void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "MyStrow", JOptionPane.INFORMATION_MESSAGE);
    }

    public void refreshPaletteBar() {
        paletteButtonsPanel.removeAll();
        if (model != null) {
            List<DmxStageModel.PaletteEntry> entries = model.getPaletteColors();
            for (DmxStageModel.PaletteEntry entry : entries) {
                Color c = entry.getColor();
                JButton btn = new JButton(entry.getLabel());
                btn.setOpaque(true);
                btn.setBackground(c);

                double luminance = 0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue();
                btn.setForeground(luminance > 145 ? Color.BLACK : Color.WHITE);
                btn.setFont(new Font("SansSerif", Font.BOLD, 10));
                btn.setFocusPainted(false);
                btn.setToolTipText(String.format("R:%d G:%d B:%d", c.getRed(), c.getGreen(), c.getBlue()));

                btn.addActionListener(e -> applyPaletteColor(c));
                paletteButtonsPanel.add(btn);
            }
        }
        paletteButtonsPanel.revalidate();
        paletteButtonsPanel.repaint();
    }

    public void refreshScenesBar() {
        sceneButtonsPanel.removeAll();
        sceneButtonsPanel.add(saveSceneBtn);
        sceneButtonsPanel.add(removeSceneBtn);

        if (model != null) {
            for (DmxStageModel.ScenePreset scene : model.getScenes()) {
                JButton sceneBtn = new JButton(scene.getName());
                sceneBtn.setFocusPainted(false);
                sceneBtn.addActionListener(e -> {
                    if (controller != null) {
                        controller.onSceneSelected(scene.getName());
                    }
                });
                sceneButtonsPanel.add(sceneBtn);
            }
        }

        styleComponentsRecursively(sceneButtonsPanel, BG_PANEL, FG_TEXT);
        sceneButtonsPanel.revalidate();
        sceneButtonsPanel.repaint();
    }

    public void refreshStageAndMonitor() {
        if (model == null) {
            return;
        }
        List<LightingFixture> fixtures = model.getFixtures();
        boolean isBlackout = model.isBlackoutActive();

        updatingControls = true;
        try {
            blackoutBtn.setSelected(isBlackout);
            masterSlider.setValue(model.getMasterValue());

            for (int i = 0; i < fixtureCheckBoxes.size() && i < fixtures.size(); i++) {
                fixtureCheckBoxes.get(i).setSelected(fixtures.get(i).isSelected());
            }

            LightingFixture active = fixtures.stream()
                    .filter(LightingFixture::isSelected)
                    .findFirst()
                    .orElse(fixtures.isEmpty() ? null : fixtures.get(0));

            if (active != null) {
                stageCanvasPanel.setSelectedFixtureId(active.getId());
                dimmerSlider.setValue(active.getRawDimmer());
                redSlider.setValue(active.getRawRed());
                greenSlider.setValue(active.getRawGreen());
                blueSlider.setValue(active.getRawBlue());
                strobeSlider.setValue(active.getRawStrobe());
            }
        } finally {
            updatingControls = false;
        }

        stageCanvasPanel.renderState(fixtures, isBlackout, false);
        updateDmxMonitor(model.getDmxUniverseCopy());
    }

    private JPanel buildTopUsbBar() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Interfaccia USB DMX (jSerialComm)"));

        panel.add(new JLabel("Porta:"));
        portCombo.setPreferredSize(new Dimension(140, 26));
        panel.add(portCombo);
        panel.add(refreshPortsBtn);
        panel.add(connectBtn);
        panel.add(disconnectBtn);
        panel.add(Box.createHorizontalStrut(12));
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        panel.add(statusLabel);

        return panel;
    }

    private JPanel buildCenterStageArea() {
        JPanel wrapper = new JPanel(new BorderLayout(6, 6));
        wrapper.add(stageCanvasPanel, BorderLayout.CENTER);

        JPanel fixtureSelectionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        fixtureSelectionPanel.setBorder(BorderFactory.createTitledBorder("Fari selezionati per i controlli"));

        if (model != null) {
            for (int i = 0; i < model.getFixtures().size(); i++) {
                LightingFixture f = model.getFixtures().get(i);
                final int idx = i;
                JCheckBox cb = new JCheckBox(f.getId() + " - " + f.getName() + " (CH " + f.getStartAddress() + ")", f.isSelected());
                cb.addActionListener(e -> {
                    if (!updatingControls && controller != null) {
                        controller.onFixtureCheckboxChanged(idx, cb.isSelected());
                    }
                });
                fixtureCheckBoxes.add(cb);
                fixtureSelectionPanel.add(cb);
            }
        }

        wrapper.add(fixtureSelectionPanel, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel buildRightControlsPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setPreferredSize(new Dimension(340, 0));
        panel.setBorder(BorderFactory.createTitledBorder("Controlli Canali & Master"));

        panel.add(createSliderRow("Dimmer", dimmerSlider));
        panel.add(createSliderRow("Rosso (R)", redSlider));
        panel.add(createSliderRow("Verde (G)", greenSlider));
        panel.add(createSliderRow("Blu (B)", blueSlider));
        panel.add(createSliderRow("Strobo", strobeSlider));
        panel.add(Box.createVerticalStrut(10));
        panel.add(createSliderRow("Master", masterSlider));
        panel.add(Box.createVerticalStrut(10));

        panel.add(buildPaletteBar());
        panel.add(Box.createVerticalStrut(10));

        blackoutBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        blackoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        panel.add(blackoutBtn);

        return panel;
    }

    private JPanel buildPaletteBar() {
        JPanel wrapper = new JPanel(new BorderLayout(4, 6));
        wrapper.setBorder(BorderFactory.createTitledBorder("Palette colori"));
        wrapper.setOpaque(false);

        paletteButtonsPanel.setOpaque(false);
        wrapper.add(paletteButtonsPanel, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(1, 2, 6, 0));
        actions.setOpaque(false);

        saveCustomColorBtn.setFocusPainted(false);
        saveCustomColorBtn.addActionListener(e -> {
            Color custom = new Color(redSlider.getValue(), greenSlider.getValue(), blueSlider.getValue());
            String hex = String.format("#%02X%02X%02X", custom.getRed(), custom.getGreen(), custom.getBlue());
            if (controller != null) {
                controller.onSavePaletteColor(hex, custom);
            }
        });

        removeColorBtn.setFocusPainted(false);
        removeColorBtn.addActionListener(e -> {
            if (model == null || controller == null) {
                return;
            }
            List<DmxStageModel.PaletteEntry> entries = model.getPaletteColors();
            if (entries.isEmpty()) {
                showError("Nessun colore presente nella palette.");
                return;
            }
            String[] labels = new String[entries.size()];
            for (int i = 0; i < entries.size(); i++) {
                DmxStageModel.PaletteEntry pe = entries.get(i);
                labels[i] = (i + 1) + ". " + pe.getLabel() + " (" + pe.getColor().getRed() + "," + pe.getColor().getGreen() + "," + pe.getColor().getBlue() + ")";
            }
            String chosen = (String) JOptionPane.showInputDialog(
                    this,
                    "Seleziona il colore da rimuovere:",
                    "Rimuovi Colore",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    labels,
                    labels[0]
            );
            if (chosen != null) {
                int dotIdx = chosen.indexOf('.');
                if (dotIdx > 0) {
                    int idx = Integer.parseInt(chosen.substring(0, dotIdx).trim()) - 1;
                    controller.onRemovePaletteColor(idx);
                }
            }
        });

        actions.add(saveCustomColorBtn);
        actions.add(removeColorBtn);
        wrapper.add(actions, BorderLayout.SOUTH);

        return wrapper;
    }

    private void applyPaletteColor(Color c) {
        if (updatingControls) {
            return;
        }
        updatingControls = true;
        try {
            redSlider.setValue(c.getRed());
            greenSlider.setValue(c.getGreen());
            blueSlider.setValue(c.getBlue());
            if (dimmerSlider.getValue() == 0) {
                dimmerSlider.setValue(220);
            }
        } finally {
            updatingControls = false;
        }
        notifyControlsChanged();
    }

    private JPanel buildBottomMonitorAndScenesPanel() {
        JPanel bottom = new JPanel(new BorderLayout(6, 6));

        JPanel scenesContainer = new JPanel(new BorderLayout());
        scenesContainer.setBorder(BorderFactory.createTitledBorder("Scene Preset"));
        scenesContainer.add(sceneButtonsPanel, BorderLayout.CENTER);

        saveSceneBtn.setFocusPainted(false);
        saveSceneBtn.addActionListener(e -> {
            String proposedName = "Scena " + ((model != null ? model.getScenes().size() : 0) + 1);
            String name = JOptionPane.showInputDialog(
                    this,
                    "Nome della nuova scena preset:",
                    proposedName
            );
            if (name != null && controller != null) {
                controller.onSaveScene(name);
            }
        });

        removeSceneBtn.setFocusPainted(false);
        removeSceneBtn.addActionListener(e -> {
            if (model == null || controller == null) {
                return;
            }
            List<DmxStageModel.ScenePreset> scenes = model.getScenes();
            if (scenes.isEmpty()) {
                showError("Nessuna scena preset da rimuovere.");
                return;
            }
            String[] names = new String[scenes.size()];
            for (int i = 0; i < scenes.size(); i++) {
                names[i] = scenes.get(i).getName();
            }
            String chosen = (String) JOptionPane.showInputDialog(
                    this,
                    "Seleziona la scena da rimuovere:",
                    "Rimuovi Scena",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    names,
                    names[0]
            );
            if (chosen != null) {
                controller.onRemoveScene(chosen);
            }
        });

        dmxMonitorArea.setEditable(false);
        dmxMonitorArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane monitorScroll = new JScrollPane(dmxMonitorArea);
        monitorScroll.setBorder(BorderFactory.createTitledBorder("Monitor Universo DMX (Canali 1..32)"));

        bottom.add(scenesContainer, BorderLayout.NORTH);
        bottom.add(monitorScroll, BorderLayout.CENTER);
        return bottom;
    }

    private JPanel createSliderRow(String title, JSlider slider) {
        JPanel row = new JPanel(new BorderLayout(6, 2));
        JLabel lbl = new JLabel(title + " (" + slider.getValue() + ")");
        lbl.setPreferredSize(new Dimension(85, 20));
        slider.addChangeListener(e -> lbl.setText(title + " (" + slider.getValue() + ")"));
        row.add(lbl, BorderLayout.WEST);
        row.add(slider, BorderLayout.CENTER);
        return row;
    }

    private static JSlider createChannelSlider(int initialValue) {
        JSlider slider = new JSlider(0, 255, Math.max(0, Math.min(255, initialValue)));
        slider.setMajorTickSpacing(85);
        slider.setPaintTicks(true);
        return slider;
    }

    private void applyDarkTheme() {
        getContentPane().setBackground(BG_MAIN);
        dmxMonitorArea.setBackground(new Color(14, 17, 22));
        dmxMonitorArea.setForeground(new Color(95, 235, 150));
        dmxMonitorArea.setCaretColor(new Color(95, 235, 150));

        blackoutBtn.setOpaque(true);
        blackoutBtn.setBackground(new Color(185, 38, 38));
        blackoutBtn.setForeground(Color.WHITE);
        blackoutBtn.setFocusPainted(false);

        styleComponentsRecursively(getContentPane(), BG_PANEL, FG_TEXT);
    }

    private void styleComponentsRecursively(Component comp, Color panelBg, Color textColor) {
        if (comp instanceof JPanel) {
            JPanel p = (JPanel) comp;
            p.setBackground(panelBg);
            if (p.getBorder() instanceof TitledBorder) {
                ((TitledBorder) p.getBorder()).setTitleColor(textColor);
            }
        } else if (comp instanceof JLabel && comp != statusLabel) {
            comp.setForeground(textColor);
        } else if (comp instanceof JCheckBox) {
            comp.setForeground(textColor);
            ((JCheckBox) comp).setOpaque(false);
        } else if (comp instanceof JSlider) {
            comp.setForeground(textColor);
            ((JSlider) comp).setOpaque(false);
        }

        if (comp instanceof Container) {
            for (Component child : ((Container) comp).getComponents()) {
                styleComponentsRecursively(child, panelBg, textColor);
            }
        }
    }

    private void wireEvents() {
        refreshPortsBtn.addActionListener(e -> {
            if (controller != null) {
                controller.onRefreshPorts();
            }
        });

        connectBtn.addActionListener(e -> {
            if (controller != null) {
                String selectedPort = (String) portCombo.getSelectedItem();
                controller.onConnectUsbPort(selectedPort);
            }
        });

        disconnectBtn.addActionListener(e -> {
            if (controller != null) {
                controller.onDisconnectUsbPort();
            }
        });

        javax.swing.event.ChangeListener controlChangeListener = e -> {
            if (!updatingControls) {
                notifyControlsChanged();
            }
        };

        dimmerSlider.addChangeListener(controlChangeListener);
        redSlider.addChangeListener(controlChangeListener);
        greenSlider.addChangeListener(controlChangeListener);
        blueSlider.addChangeListener(controlChangeListener);
        strobeSlider.addChangeListener(controlChangeListener);

        masterSlider.addChangeListener(e -> {
            if (!updatingControls && controller != null) {
                controller.onMasterChanged(masterSlider.getValue());
            }
        });

        blackoutBtn.addActionListener(e -> {
            if (!updatingControls && controller != null) {
                controller.onBlackout();
            }
        });

        stageCanvasPanel.setOnFixtureSelected(fixture -> {
            if (controller != null) {
                controller.onFixtureSelectedFromCanvas(fixture);
            }
        });
    }

    private void notifyControlsChanged() {
        if (controller != null) {
            controller.onFixtureControlsChanged(
                    dimmerSlider.getValue(),
                    redSlider.getValue(),
                    greenSlider.getValue(),
                    blueSlider.getValue(),
                    strobeSlider.getValue()
            );
        }
    }

    private void updateDmxMonitor(byte[] universe) {
        if (universe == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(32, universe.length);
        for (int i = 0; i < limit; i++) {
            int val = universe[i] & 0xFF;
            sb.append(String.format("CH%02d:%3d", i + 1, val));
            if (i < limit - 1) {
                sb.append((i + 1) % 8 == 0 ? "\n" : "  |  ");
            }
        }
        dmxMonitorArea.setText(sb.toString());
    }
    private void applyCustomWindowIcon() {
        try {
            // 1) Prova a caricare l'immagine dal classpath (consigliato per JAR/build)
            java.net.URL iconUrl = getClass().getResource("/resources/mystrow-icon.png");
            if (iconUrl != null) {
                setIconImage(new javax.swing.ImageIcon(iconUrl).getImage());
                return;
            }

            // 2) Fallback: prova a caricare da percorso locale nella cartella del progetto
            java.nio.file.Path localPath = java.nio.file.Paths.get("src/resources/mystrow-icon.jpeg");
            if (java.nio.file.Files.exists(localPath)) {
                setIconImage(new javax.swing.ImageIcon(localPath.toAbsolutePath().toString()).getImage());
            }
        } catch (Exception ignored) {
            // Se l'immagine non è trovata, mantiene l'icona predefinita di Java/Swing
        }
    }
}