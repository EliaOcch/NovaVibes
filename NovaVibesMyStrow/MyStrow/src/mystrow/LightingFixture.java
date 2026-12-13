/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package mystrow;

import java.awt.Color;

/**
 *
 * @author allsupport
 */
public class LightingFixture {

    private final String id;
    private final String name;
    private final String type;
    private final int startAddress; // 1..512 (1-based)
    private final int channelCount; // 5 canali: Dimmer, R, G, B, Strobo
    private double stageX;
    private double stageY;
    private Color previewColor;
    private boolean selected;

    private int rawDimmer;
    private int rawRed;
    private int rawGreen;
    private int rawBlue;
    private int rawStrobe;

    public LightingFixture(
            String id,
            String name,
            String type,
            int startAddress,
            double stageX,
            double stageY,
            Color previewColor,
            int initialDimmer
    ) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.startAddress = Math.max(1, Math.min(512, startAddress));
        this.channelCount = 5;
        this.stageX = stageX;
        this.stageY = stageY;
        this.previewColor = previewColor != null ? previewColor : Color.WHITE;
        this.selected = true;

        this.rawDimmer = clampByte(initialDimmer);
        if (previewColor != null) {
            this.rawRed = previewColor.getRed();
            this.rawGreen = previewColor.getGreen();
            this.rawBlue = previewColor.getBlue();
        }
        this.rawStrobe = 0;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public int getStartAddress() {
        return startAddress;
    }

    public int getChannelCount() {
        return channelCount;
    }

    public double getStageX() {
        return stageX;
    }

    public void setStageX(double stageX) {
        this.stageX = stageX;
    }

    public double getStageY() {
        return stageY;
    }

    public void setStageY(double stageY) {
        this.stageY = stageY;
    }

    public double getNormX() {
        return stageX;
    }

    public double getNormY() {
        return stageY;
    }

    public Color getPreviewColor() {
        return previewColor;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public void setRawValues(int dimmer, int red, int green, int blue, int strobe) {
        this.rawDimmer = clampByte(dimmer);
        this.rawRed = clampByte(red);
        this.rawGreen = clampByte(green);
        this.rawBlue = clampByte(blue);
        this.rawStrobe = clampByte(strobe);
        this.previewColor = new Color(this.rawRed, this.rawGreen, this.rawBlue);
    }

    public int getRawDimmer() {
        return rawDimmer;
    }

    public int getDimmer() {
        return rawDimmer;
    }

    public int getRawRed() {
        return rawRed;
    }

    public int getRawGreen() {
        return rawGreen;
    }

    public int getRawBlue() {
        return rawBlue;
    }

    public int getRawStrobe() {
        return rawStrobe;
    }

    public Color getEffectiveColor(boolean blank) {
        if (blank || rawDimmer <= 0) {
            return new Color(35, 38, 46);
        }
        double factor = rawDimmer / 255.0;
        int r = clampByte((int) Math.round(rawRed * factor));
        int g = clampByte((int) Math.round(rawGreen * factor));
        int b = clampByte((int) Math.round(rawBlue * factor));
        return new Color(r, g, b);
    }

    private static int clampByte(int value) {
        return Math.max(0, Math.min(255, value));
    }
}