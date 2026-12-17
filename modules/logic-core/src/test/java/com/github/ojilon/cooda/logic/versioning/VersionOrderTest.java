package com.github.ojilon.cooda.logic.versioning;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VersionOrderTest {

    @Test
    public void numericCoreIsComparedNumerically() {
        assertTrue(VersionOrder.INSTANCE.compare("1.10.0", "1.9.0") > 0);
        assertTrue(VersionOrder.INSTANCE.compare("1.2", "1.2.0") == 0);
        assertEquals(0, VersionOrder.INSTANCE.compare("1.2.3-STABLE", "1.2.3"));
    }

    @Test
    public void labelsUseStageOrder() {
        assertTrue(VersionOrder.INSTANCE.compare("2.0.0-alpha", "2.0.0-beta") < 0);
        assertTrue(VersionOrder.INSTANCE.compare("2.0.0-beta", "2.0.0-rc1") < 0);
        assertTrue(VersionOrder.INSTANCE.compare("2.0.0-rc1", "2.0.0-pr") < 0);
        assertTrue(VersionOrder.INSTANCE.compare("2.0.0-pr", "2.0.0") < 0);
    }

    @Test
    public void unknownLabelFallsBackToStable() {
        assertEquals(VersionOrder.ReleaseStage.STABLE, VersionOrder.ReleaseStage.fromLabel("weird"));
        assertEquals(VersionOrder.ReleaseStage.ALPHA, VersionOrder.ReleaseStage.fromName(""));
        assertEquals(VersionOrder.ReleaseStage.BETA, VersionOrder.ReleaseStage.fromLabel("beta2"));
    }
}
