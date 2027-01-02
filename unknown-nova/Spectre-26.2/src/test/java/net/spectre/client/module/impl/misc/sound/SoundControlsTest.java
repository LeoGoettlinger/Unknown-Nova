package net.spectre.client.module.impl.misc.sound;

import java.util.LinkedHashMap;
import java.util.Map;
import net.spectre.client.module.StableId;
import net.spectre.client.module.setting.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Actual control registration/binding, not only the separate settings data model. */
class SoundControlsTest {
    private static SoundControls create(SoundDetectorSettings state, Map<String, Setting> registered) {
        return new SoundControls(state, (id, setting) -> {
            assertEquals(id, StableId.validate(id));
            assertNull(registered.putIfAbsent(id, setting), "Duplicate control: " + id);
            setting.bindId(id);
        });
    }

    @Test void all_controls_bind_valid_unique_ids_without_weakening_validator() {
        assertThrows(IllegalArgumentException.class, () -> StableId.validate("detection-selfWindowSeconds"));
        Map<String, Setting> settings = new LinkedHashMap<>();
        var controls = create(new SoundDetectorSettings(), settings);
        assertTrue(settings.size() > 80);
        for (String id : new String[]{"detection-self-window-seconds", "detection-history-limit",
                "presentation-world-markers", "presentation-border-color", "presentation-repeat-count",
                "presentation-title-template", "range", "hide-names", "category-containers"}) {
            assertTrue(settings.containsKey(id), id);
            assertEquals(id, settings.get(id).id());
        }
        controls.action("test-action", "Test Action", "Evidence", () -> {});
        assertTrue(settings.containsKey("test-action"));
    }

    @Test void canonical_ids_retain_labels_visibility_and_bidirectional_binding() {
        var state = new SoundDetectorSettings();
        Map<String, Setting> settings = new LinkedHashMap<>();
        var controls = create(state, settings);
        var window = (NumberSetting) settings.get("detection-self-window-seconds");
        assertEquals("self Window Seconds", window.name());
        window.set(2); assertEquals(2, state.selfWindowSeconds);
        state.selfWindowSeconds = 1; controls.pull(); assertEquals(1, window.get());
        var markers = (BooleanSetting) settings.get("presentation-world-markers");
        assertFalse(markers.isVisible()); controls.section.set("Presentation"); assertTrue(markers.isVisible());
        markers.set(!markers.get()); assertEquals(markers.get(), state.worldMarkers);
        controls.push();
    }
}
