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
public class LightingController {

    private final DmxStageModel model;
    private final LightingGuiView view;
    private final UsbDmxOutput usbDmxOutput;

    public LightingController(DmxStageModel model, LightingGuiView view, UsbDmxOutput usbDmxOutput) {
        this.model = model;
        this.view = view;
        this.usbDmxOutput = usbDmxOutput;
    }

    public void init() {
        if (view != null) {
            view.refreshUsbPorts();
            view.setUsbConnected(false, null);
            view.refreshPaletteBar();
            view.refreshScenesBar();
            view.refreshStageAndMonitor();
        }
        pushUniverseToUsb();
    }

    public void onRefreshPorts() {
        if (view != null) {
            view.refreshUsbPorts();
        }
    }

    public void onConnectUsbPort(String portName) {
        if (portName == null || portName.isBlank()) {
            if (view != null) {
                view.showError("Seleziona una porta USB/seriale.");
            }
            return;
        }

        if (usbDmxOutput == null) {
            if (view != null) {
                view.showError("Uscita USB DMX non inizializzata.");
            }
            return;
        }

        boolean ok = usbDmxOutput.connect(portName);
        if (ok) {
            pushUniverseToUsb();
            if (view != null) {
                view.setUsbConnected(true, portName);
                view.refreshStageAndMonitor();
                view.showInfo("Connesso a " + portName + " (250000 baud).");
            }
        } else {
            if (view != null) {
                view.setUsbConnected(false, null);
                view.showError("Impossibile aprire la porta " + portName + ". Verifica che non sia già in uso.");
            }
        }
    }

    public void onDisconnectUsbPort() {
        if (model != null) {
            model.saveUserData();
        }
        if (usbDmxOutput != null) {
            usbDmxOutput.disconnect();
        }
        if (view != null) {
            view.setUsbConnected(false, null);
            view.refreshStageAndMonitor();
            view.showInfo("Porta USB disconnessa.");
        }
    }

    public void onFixtureControlsChanged(int dimmer, int red, int green, int blue, int strobe) {
        if (model != null) {
            model.applyControlsToSelectedFixtures(dimmer, red, green, blue, strobe);
            pushUniverseToUsb();
        }
        if (view != null) {
            view.refreshStageAndMonitor();
        }
    }

    public void onMasterChanged(int masterValue) {
        if (model != null) {
            model.setMasterValue(masterValue);
            pushUniverseToUsb();
        }
        if (view != null) {
            view.refreshStageAndMonitor();
        }
    }

    public void onBlackout() {
        if (model != null) {
            model.blackout();
            pushUniverseToUsb();
        }
        if (view != null) {
            view.refreshStageAndMonitor();
        }
    }

    public void onSceneSelected(String sceneName) {
        if (model != null && model.applySceneByName(sceneName)) {
            pushUniverseToUsb();
        }
        if (view != null) {
            view.refreshStageAndMonitor();
        }
    }

    public void onSaveScene(String sceneName) {
        if (model == null) {
            return;
        }
        DmxStageModel.ScenePreset saved = model.saveCurrentAsScene(sceneName);
        if (saved == null) {
            if (view != null) {
                view.showError("Inserisci un nome valido per la scena.");
            }
            return;
        }
        if (view != null) {
            view.refreshScenesBar();
            view.showInfo("Scena \"" + saved.getName() + "\" salvata.");
        }
    }

    public void onRemoveScene(String sceneName) {
        if (model == null) {
            return;
        }
        if (model.removeSceneByName(sceneName)) {
            if (view != null) {
                view.refreshScenesBar();
                view.showInfo("Scena \"" + sceneName + "\" rimossa.");
            }
        } else if (view != null) {
            view.showError("Impossibile rimuovere la scena selezionata.");
        }
    }

    public void onSavePaletteColor(String label, Color color) {
        if (model == null || color == null) {
            return;
        }
        model.addCustomColor(label, color);
        if (view != null) {
            view.refreshPaletteBar();
        }
    }

    public void onRemovePaletteColor(int index) {
        if (model == null) {
            return;
        }
        if (model.removePaletteColor(index) && view != null) {
            view.refreshPaletteBar();
        }
    }

    public void onFixtureSelectedFromCanvas(LightingFixture fixture) {
        if (model != null && fixture != null) {
            model.setSelectedFixtureById(fixture.getId());
        }
        if (view != null) {
            view.refreshStageAndMonitor();
        }
    }

    public void onFixtureCheckboxChanged(int index, boolean selected) {
        if (model != null) {
            model.setFixtureSelected(index, selected);
            pushUniverseToUsb();
        }
        if (view != null) {
            view.refreshStageAndMonitor();
        }
    }

    private void pushUniverseToUsb() {
        if (model != null && usbDmxOutput != null && usbDmxOutput.isConnected()) {
            usbDmxOutput.updateUniverse(model.getDmxUniverseCopy());
        }
    }
}