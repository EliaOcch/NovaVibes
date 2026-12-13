/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package mystrow;

/**
 *
 * @author allsupport
 */
import java.util.HashMap;
import java.util.Map;

public class ScenePreset {
    public static class FixtureState {
        public final int dimmer;
        public final int red;
        public final int green;
        public final int blue;
        public final int strobeSpeed;

        public FixtureState(int dimmer, int red, int green, int blue, int strobeSpeed) {
            this.dimmer = dimmer;
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.strobeSpeed = strobeSpeed;
        }
    }

    private final String name;
    private final Map<String, FixtureState> statesByFixtureId = new HashMap<>();

    public ScenePreset(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void putState(String fixtureId, FixtureState state) {
        statesByFixtureId.put(fixtureId, state);
    }

    public FixtureState getState(String fixtureId) {
        return statesByFixtureId.get(fixtureId);
    }
}
