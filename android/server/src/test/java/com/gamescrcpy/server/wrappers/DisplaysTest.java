package com.gamescrcpy.server.wrappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class DisplaysTest {
    private static final int TYPE_VIRTUAL = 5;

    @Test
    void onlyGameScrcpyOwnedVirtualDisplaysAreExcluded() {
        assertTrue(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, "GameScrcpy"));
        assertTrue(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, "gamescrcpy"));
        assertFalse(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, "RedmiKPad-Extended"));
        assertFalse(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, "other app"));
        assertFalse(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, "GameScrcpy Touch"));
    }

    @Test
    void externalDisplayUsesTheMatchingDynamicExtendedId() {
        final List<Displays.DisplayChoice> choices = List.of(
                new Displays.DisplayChoice(2, 2, "VX2758-2K-PRO", 2560, 1440),
                new Displays.DisplayChoice(30, TYPE_VIRTUAL, "RedmiKPad-Extended", 2560, 1440));
        assertEquals(30, Displays.preferredDisplayId(0xFFFF, choices));
        assertEquals(30, Displays.preferredDisplayId(2, choices));
        assertEquals(30, Displays.preferredDisplayId(30, choices));
        assertEquals(30, Displays.preferredDisplayId(99, choices));
    }

    @Test
    void mainAndVirtualRemainSelectableAndUnmatchedExternalFallsBack() {
        final List<Displays.DisplayChoice> choices = List.of(
                new Displays.DisplayChoice(0, 1, "Built-in", 1200, 2608),
                new Displays.DisplayChoice(2, 2, "VX2758-2K-PRO", 2560, 1440),
                new Displays.DisplayChoice(31, TYPE_VIRTUAL, "Other", 2560, 1440));
        assertEquals(0, Displays.preferredDisplayId(0xFFFF, choices));
        assertEquals(0, Displays.preferredDisplayId(0, choices));
        assertEquals(0, Displays.preferredDisplayId(2, choices));
        assertEquals(31, Displays.preferredDisplayId(31, choices));
        assertEquals(0, Displays.preferredDisplayId(2, List.of(choices.get(0))));
        assertFalse(Displays.selectable(2, 2000, 2000, "VX2758-2K-PRO"));
        assertFalse(Displays.selectable(3, 2000, 2000, "Wi-Fi display"));
        assertTrue(Displays.selectable(1, 2000, 2000, "Built-in"));
        assertTrue(Displays.selectable(TYPE_VIRTUAL, 2000, 2000, "RedmiKPad-Extended"));
    }

    @Test
    void physicalAndOtherOwnersAreNotExcluded() {
        assertFalse(Displays.ownVirtualDisplay(0, 2000, 2000, "GameScrcpy"));
        assertFalse(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2001, 2000, "GameScrcpy"));
        assertFalse(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, null));
    }
}
