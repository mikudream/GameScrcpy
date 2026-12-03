package com.gamescrcpy.server.wrappers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DisplaysTest {
    private static final int TYPE_VIRTUAL = 5;

    @Test
    void onlyGameScrcpyOwnedVirtualDisplaysAreExcluded() {
        assertTrue(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, "GameScrcpy"));
        assertTrue(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, "gamescrcpy"));
        assertFalse(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, "other app"));
        assertFalse(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, "GameScrcpy Touch"));
    }

    @Test
    void physicalAndOtherOwnersAreNotExcluded() {
        assertFalse(Displays.ownVirtualDisplay(0, 2000, 2000, "GameScrcpy"));
        assertFalse(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2001, 2000, "GameScrcpy"));
        assertFalse(Displays.ownVirtualDisplay(TYPE_VIRTUAL, 2000, 2000, null));
    }
}
EOF
$env:ANDROID_HOME='D:\DSH\Tools\toolchains\android-sdk'; $env:JAVA_HOME='C:\Program Files\Java\jdk-17'; & '.\gradlew.bat' ':server:testDebugUnitTest' '--offline' '--console=plain'