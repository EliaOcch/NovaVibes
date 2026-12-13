/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package mystrow;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 *
 * @author allsupport
 */
public class DmxStageModel {

    public static final int DMX_UNIVERSE_SIZE = 512;

    public static class PaletteEntry {
        private final String label;
        private final Color color;
        private final boolean custom;

        public PaletteEntry(String label, Color color, boolean custom) {
            this.label = label;
            this.color = color != null ? color : Color.WHITE;
            this.custom = custom;
        }

        public String getLabel() {
            return label;
        }

        public Color getColor() {
            return color;
        }

        public boolean isCustom() {
            return custom;
        }
    }

    public static class ScenePreset {
        public static class FixtureState {
            private final int dimmer;
            private final int red;
            private final int green;
            private final int blue;
            private final int strobe;

            public FixtureState(int dimmer, int red, int green, int blue, int strobe) {
                this.dimmer = clampByte(dimmer);
                this.red = clampByte(red);
                this.green = clampByte(green);
                this.blue = clampByte(blue);
                this.strobe = clampByte(strobe);
            }

            public int getDimmer() {
                return dimmer;
            }

            public int getRed() {
                return red;
            }

            public int getGreen() {
                return green;
            }

            public int getBlue() {
                return blue;
            }

            public int getStrobe() {
                return strobe;
            }
        }

        private final String name;
        private final Map<String, FixtureState> fixtureStates = new LinkedHashMap<>();

        public ScenePreset(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public void putState(String fixtureId, FixtureState state) {
            if (fixtureId != null && state != null) {
                fixtureStates.put(fixtureId, state);
            }
        }

        public FixtureState getState(String fixtureId) {
            return fixtureStates.get(fixtureId);
        }

        public Map<String, FixtureState> getFixtureStates() {
            return Collections.unmodifiableMap(fixtureStates);
        }
    }

    private final List<LightingFixture> fixtures = new ArrayList<>();
    private final List<ScenePreset> scenes = new ArrayList<>();
    private final List<PaletteEntry> paletteColors = new ArrayList<>();
    private final byte[] dmxUniverse = new byte[DMX_UNIVERSE_SIZE];

    private final Path storageDir = Paths.get("mystrow-data");
    private final Path scenesFile = storageDir.resolve("mystrow-scenes.properties");
    private final Path colorsFile = storageDir.resolve("mystrow-colors.properties");

    private int masterValue = 255; // 0..255
    private boolean blackoutActive = false;

    public DmxStageModel() {
        initDefaultPalette();
        recalculateUniverse();
    }

    private void initDefaultPalette() {
        paletteColors.clear();
        paletteColors.add(new PaletteEntry("Caldo", new Color(255, 160, 60), false));
        paletteColors.add(new PaletteEntry("Rosso", new Color(220, 45, 45), false));
        paletteColors.add(new PaletteEntry("Verde", new Color(40, 200, 95), false));
        paletteColors.add(new PaletteEntry("Blu", new Color(55, 125, 255), false));
        paletteColors.add(new PaletteEntry("Magenta", new Color(220, 55, 185), false));
        paletteColors.add(new PaletteEntry("Bianco", new Color(245, 245, 250), false));
    }

    public List<PaletteEntry> getPaletteColors() {
        return Collections.unmodifiableList(paletteColors);
    }

    public PaletteEntry addCustomColor(String label, Color color) {
        if (color == null) {
            return null;
        }
        String cleanLabel = (label == null || label.isBlank())
                ? String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue())
                : label.trim();
        PaletteEntry entry = new PaletteEntry(cleanLabel, color, true);
        paletteColors.add(entry);
        saveUserData();
        return entry;
    }

    public boolean removePaletteColor(int index) {
        if (index < 0 || index >= paletteColors.size()) {
            return false;
        }
        paletteColors.remove(index);
        saveUserData();
        return true;
    }

    public List<LightingFixture> getFixtures() {
        return Collections.unmodifiableList(fixtures);
    }

    public void addFixture(LightingFixture fixture) {
        if (fixture != null) {
            fixtures.add(fixture);
            recalculateUniverse();
        }
    }

    public List<ScenePreset> getScenes() {
        return Collections.unmodifiableList(scenes);
    }

    public void addScene(ScenePreset scene) {
        if (scene != null) {
            scenes.add(scene);
        }
    }

    public boolean removeSceneByName(String sceneName) {
        if (sceneName == null || sceneName.isBlank()) {
            return false;
        }
        boolean removed = scenes.removeIf(s -> sceneName.trim().equalsIgnoreCase(s.getName()));
        if (removed) {
            saveUserData();
        }
        return removed;
    }

    public ScenePreset saveCurrentAsScene(String sceneName) {
        if (sceneName == null) {
            return null;
        }
        String trimmed = sceneName.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        ScenePreset newPreset = new ScenePreset(trimmed);
        for (LightingFixture f : fixtures) {
            newPreset.putState(
                    f.getId(),
                    new ScenePreset.FixtureState(
                            f.getRawDimmer(),
                            f.getRawRed(),
                            f.getRawGreen(),
                            f.getRawBlue(),
                            f.getRawStrobe()
                    )
            );
        }

        for (int i = 0; i < scenes.size(); i++) {
            if (trimmed.equalsIgnoreCase(scenes.get(i).getName())) {
                scenes.set(i, newPreset);
                saveUserData();
                return newPreset;
            }
        }

        scenes.add(newPreset);
        saveUserData();
        return newPreset;
    }

    public void applyScene(ScenePreset scene) {
        if (scene == null) {
            return;
        }
        for (LightingFixture f : fixtures) {
            ScenePreset.FixtureState state = scene.getState(f.getId());
            if (state != null) {
                f.setRawValues(
                        state.getDimmer(),
                        state.getRed(),
                        state.getGreen(),
                        state.getBlue(),
                        state.getStrobe()
                );
            }
        }
        blackoutActive = false;
        recalculateUniverse();
    }

    public boolean applySceneByName(String sceneName) {
        if (sceneName == null) {
            return false;
        }
        for (ScenePreset preset : scenes) {
            if (sceneName.equalsIgnoreCase(preset.getName())) {
                applyScene(preset);
                return true;
            }
        }
        return false;
    }

    public synchronized void loadPersistedData() {
        try {
            if (Files.exists(colorsFile)) {
                Properties props = new Properties();
                try (BufferedReader reader = Files.newBufferedReader(colorsFile, StandardCharsets.UTF_8)) {
                    props.load(reader);
                }
                int count = parseIntSafe(props.getProperty("count"), 0);
                if (count > 0) {
                    paletteColors.clear();
                    for (int i = 0; i < count; i++) {
                        String lbl = props.getProperty("color." + i + ".label", "#FFFFFF");
                        int r = clampByte(parseIntSafe(props.getProperty("color." + i + ".r"), 255));
                        int g = clampByte(parseIntSafe(props.getProperty("color." + i + ".g"), 255));
                        int b = clampByte(parseIntSafe(props.getProperty("color." + i + ".b"), 255));
                        boolean custom = Boolean.parseBoolean(props.getProperty("color." + i + ".custom", "true"));
                        paletteColors.add(new PaletteEntry(lbl, new Color(r, g, b), custom));
                    }
                }
            }

            if (Files.exists(scenesFile)) {
                Properties props = new Properties();
                try (BufferedReader reader = Files.newBufferedReader(scenesFile, StandardCharsets.UTF_8)) {
                    props.load(reader);
                }
                int sceneCount = parseIntSafe(props.getProperty("scene.count"), 0);
                if (sceneCount > 0) {
                    scenes.clear();
                    for (int i = 0; i < sceneCount; i++) {
                        String name = props.getProperty("scene." + i + ".name");
                        if (name == null || name.isBlank()) {
                            continue;
                        }
                        ScenePreset preset = new ScenePreset(name.trim());
                        for (LightingFixture f : fixtures) {
                            String prefix = "scene." + i + ".fx." + f.getId() + ".";
                            if (props.containsKey(prefix + "dimmer")) {
                                int dim = parseIntSafe(props.getProperty(prefix + "dimmer"), 0);
                                int r = parseIntSafe(props.getProperty(prefix + "r"), 0);
                                int g = parseIntSafe(props.getProperty(prefix + "g"), 0);
                                int b = parseIntSafe(props.getProperty(prefix + "b"), 0);
                                int st = parseIntSafe(props.getProperty(prefix + "strobe"), 0);
                                preset.putState(f.getId(), new ScenePreset.FixtureState(dim, r, g, b, st));
                            }
                        }
                        scenes.add(preset);
                    }
                }
            }
        } catch (IOException ex) {
            // In caso di errore di lettura, mantiene i dati in memoria
        }
    }

    public synchronized void saveUserData() {
        try {
            Files.createDirectories(storageDir);

            Properties colorProps = new Properties();
            colorProps.setProperty("count", String.valueOf(paletteColors.size()));
            for (int i = 0; i < paletteColors.size(); i++) {
                PaletteEntry entry = paletteColors.get(i);
                colorProps.setProperty("color." + i + ".label", entry.getLabel());
                colorProps.setProperty("color." + i + ".r", String.valueOf(entry.getColor().getRed()));
                colorProps.setProperty("color." + i + ".g", String.valueOf(entry.getColor().getGreen()));
                colorProps.setProperty("color." + i + ".b", String.valueOf(entry.getColor().getBlue()));
                colorProps.setProperty("color." + i + ".custom", String.valueOf(entry.isCustom()));
            }
            try (BufferedWriter writer = Files.newBufferedWriter(colorsFile, StandardCharsets.UTF_8)) {
                colorProps.store(writer, "MyStrow Saved Palette Colors");
            }

            Properties sceneProps = new Properties();
            sceneProps.setProperty("scene.count", String.valueOf(scenes.size()));
            for (int i = 0; i < scenes.size(); i++) {
                ScenePreset preset = scenes.get(i);
                sceneProps.setProperty("scene." + i + ".name", preset.getName());
                for (Map.Entry<String, ScenePreset.FixtureState> entry : preset.getFixtureStates().entrySet()) {
                    String prefix = "scene." + i + ".fx." + entry.getKey() + ".";
                    ScenePreset.FixtureState st = entry.getValue();
                    sceneProps.setProperty(prefix + "dimmer", String.valueOf(st.getDimmer()));
                    sceneProps.setProperty(prefix + "r", String.valueOf(st.getRed()));
                    sceneProps.setProperty(prefix + "g", String.valueOf(st.getGreen()));
                    sceneProps.setProperty(prefix + "b", String.valueOf(st.getBlue()));
                    sceneProps.setProperty(prefix + "strobe", String.valueOf(st.getStrobe()));
                }
            }
            try (BufferedWriter writer = Files.newBufferedWriter(scenesFile, StandardCharsets.UTF_8)) {
                sceneProps.store(writer, "MyStrow Saved Scene Presets");
            }
        } catch (IOException ex) {
            // Evita interruzioni sull'EDT in caso di permessi o disco pieno
        }
    }

    public void setFixtureSelected(int index, boolean selected) {
        if (index >= 0 && index < fixtures.size()) {
            fixtures.get(index).setSelected(selected);
        }
    }

    public void setSelectedFixtureById(String fixtureId) {
        if (fixtureId == null || fixtures.isEmpty()) {
            return;
        }
        for (LightingFixture f : fixtures) {
            f.setSelected(fixtureId.equals(f.getId()));
        }
    }

    public void selectAllFixtures(boolean selected) {
        for (LightingFixture f : fixtures) {
            f.setSelected(selected);
        }
    }

    public void applyControlsToSelectedFixtures(int dimmer, int red, int green, int blue, int strobe) {
        boolean anySelected = false;
        for (LightingFixture f : fixtures) {
            if (f.isSelected()) {
                anySelected = true;
                f.setRawValues(dimmer, red, green, blue, strobe);
            }
        }
        if (!anySelected && !fixtures.isEmpty()) {
            fixtures.get(0).setRawValues(dimmer, red, green, blue, strobe);
        }
        recalculateUniverse();
    }

    public void setMasterValue(int masterValue) {
        this.masterValue = clampByte(masterValue);
        recalculateUniverse();
    }

    public int getMasterValue() {
        return masterValue;
    }

    public void blackout() {
        this.blackoutActive = !this.blackoutActive;
        recalculateUniverse();
    }

    public void setBlackout(boolean active) {
        this.blackoutActive = active;
        recalculateUniverse();
    }

    public boolean isBlackoutActive() {
        return blackoutActive;
    }

    public synchronized byte[] getDmxUniverseCopy() {
        return Arrays.copyOf(dmxUniverse, dmxUniverse.length);
    }

    public synchronized void recalculateUniverse() {
        Arrays.fill(dmxUniverse, (byte) 0);

        if (blackoutActive || masterValue == 0) {
            return;
        }

        double masterFactor = masterValue / 255.0;

        for (LightingFixture f : fixtures) {
            int baseIdx = f.getStartAddress() - 1; // 0-based (0..511)
            if (baseIdx < 0 || baseIdx >= DMX_UNIVERSE_SIZE) {
                continue;
            }

            int effectiveDimmer = (int) Math.round(f.getRawDimmer() * masterFactor);
            double dimmerFactor = effectiveDimmer / 255.0;

            int effectiveRed = (int) Math.round(f.getRawRed() * dimmerFactor);
            int effectiveGreen = (int) Math.round(f.getRawGreen() * dimmerFactor);
            int effectiveBlue = (int) Math.round(f.getRawBlue() * dimmerFactor);
            int effectiveStrobe = f.getRawStrobe();

            int[] values = {
                clampByte(effectiveDimmer),
                clampByte(effectiveRed),
                clampByte(effectiveGreen),
                clampByte(effectiveBlue),
                clampByte(effectiveStrobe)
            };

            int count = Math.min(f.getChannelCount(), values.length);
            for (int i = 0; i < count; i++) {
                int targetIndex = baseIdx + i;
                if (targetIndex < DMX_UNIVERSE_SIZE) {
                    dmxUniverse[targetIndex] = (byte) values[i];
                }
            }
        }
    }

    private static int parseIntSafe(String raw, int fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static int clampByte(int value) {
        return Math.max(0, Math.min(255, value));
    }
}