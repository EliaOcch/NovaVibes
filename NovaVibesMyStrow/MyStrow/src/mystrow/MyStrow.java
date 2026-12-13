/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package mystrow;

import java.awt.Color;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 *
 * @author allsupport
 */
public class MyStrow {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        DmxStageModel model = new DmxStageModel();
        seedStage(model);
        model.loadPersistedData();
        if (!model.getScenes().isEmpty()) {
            model.applyScene(model.getScenes().get(0));
        }

        SwingUtilities.invokeLater(() -> {
            LightingGuiView view = new LightingGuiView(model);
            UsbDmxOutput usbDmxOutput = new UsbDmxOutput();
            LightingController controller = new LightingController(model, view, usbDmxOutput);

            view.setController(controller);
            controller.init();
            view.setVisible(true);
        });
    }

    private static void seedStage(DmxStageModel model) {
        LightingFixture parSx = new LightingFixture("F1", "PAR SX", "PAR LED", 1, 0.20, 0.28, new Color(255, 60, 120), 220);
        LightingFixture parDx = new LightingFixture("F2", "PAR DX", "PAR LED", 6, 0.80, 0.28, new Color(60, 160, 255), 220);
        LightingFixture beamCentro = new LightingFixture("F3", "BEAM TOP", "Moving Head", 11, 0.50, 0.22, new Color(255, 200, 70), 240);
        LightingFixture washFrontSx = new LightingFixture("F4", "WASH SX", "Wash LED", 16, 0.28, 0.72, new Color(120, 255, 160), 180);
        LightingFixture washFrontDx = new LightingFixture("F5", "WASH DX", "Wash LED", 21, 0.72, 0.72, new Color(180, 110, 255), 180);

        model.addFixture(parSx);
        model.addFixture(parDx);
        model.addFixture(beamCentro);
        model.addFixture(washFrontSx);
        model.addFixture(washFrontDx);

        DmxStageModel.ScenePreset warmStage = new DmxStageModel.ScenePreset("Warm Stage");
        warmStage.putState("F1", new DmxStageModel.ScenePreset.FixtureState(210, 255, 140, 40, 0));
        warmStage.putState("F2", new DmxStageModel.ScenePreset.FixtureState(210, 255, 140, 40, 0));
        warmStage.putState("F3", new DmxStageModel.ScenePreset.FixtureState(240, 255, 190, 90, 0));
        warmStage.putState("F4", new DmxStageModel.ScenePreset.FixtureState(160, 255, 120, 30, 0));
        warmStage.putState("F5", new DmxStageModel.ScenePreset.FixtureState(160, 255, 120, 30, 0));

        DmxStageModel.ScenePreset clubNeon = new DmxStageModel.ScenePreset("Club Neon");
        clubNeon.putState("F1", new DmxStageModel.ScenePreset.FixtureState(255, 255, 20, 160, 0));
        clubNeon.putState("F2", new DmxStageModel.ScenePreset.FixtureState(255, 0, 210, 255, 0));
        clubNeon.putState("F3", new DmxStageModel.ScenePreset.FixtureState(255, 140, 40, 255, 90));
        clubNeon.putState("F4", new DmxStageModel.ScenePreset.FixtureState(200, 0, 255, 180, 0));
        clubNeon.putState("F5", new DmxStageModel.ScenePreset.FixtureState(200, 255, 0, 120, 0));

        DmxStageModel.ScenePreset chillBlue = new DmxStageModel.ScenePreset("Chill Blue");
        chillBlue.putState("F1", new DmxStageModel.ScenePreset.FixtureState(150, 20, 90, 255, 0));
        chillBlue.putState("F2", new DmxStageModel.ScenePreset.FixtureState(150, 20, 90, 255, 0));
        chillBlue.putState("F3", new DmxStageModel.ScenePreset.FixtureState(120, 50, 160, 255, 0));
        chillBlue.putState("F4", new DmxStageModel.ScenePreset.FixtureState(140, 10, 60, 220, 0));
        chillBlue.putState("F5", new DmxStageModel.ScenePreset.FixtureState(140, 10, 60, 220, 0));

        model.addScene(warmStage);
        model.addScene(clubNeon);
        model.addScene(chillBlue);
        model.applyScene(warmStage);
    }
}