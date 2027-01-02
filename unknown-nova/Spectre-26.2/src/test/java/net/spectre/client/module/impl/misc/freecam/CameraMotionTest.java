package net.spectre.client.module.impl.misc.freecam;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CameraMotionTest {
    private static final CameraMotion.Position ZERO=new CameraMotion.Position(0,0,0);
    private CameraMotion.Position motion(double ahead,double side,double rise,boolean sprint,boolean normalize) {
        return CameraMotion.step(ZERO,ahead,side,rise,0,0,1,1,3,sprint,normalize,false);
    }
    private double length(CameraMotion.Position p){return Math.sqrt(p.x()*p.x()+p.y()*p.y()+p.z()*p.z());}
    @Test void normalizedDiagonalHasTheSameSpeedAsSingleAxis() {
        assertEquals(1,length(motion(1,0,0,false,true)),1e-9);
        assertEquals(1,length(motion(1,1,1,false,true)),1e-9);
    }
    @Test void optionalLegacyDiagonalMotionStillPreservesExistingAxisMagnitude() {
        assertEquals(Math.sqrt(3),length(motion(1,1,1,false,false)),1e-9);
    }
    @Test void sprintBoostAppliesOnlyWhileSprintIsPressed() {
        assertEquals(3,length(motion(1,0,0,true,true)),1e-9);
        assertEquals(1,length(motion(1,0,0,false,true)),1e-9);
    }
    @Test void oppositeInputsCanCancelWithoutNanOrMotion() {
        assertEquals(ZERO,motion(0,0,0,true,true));
    }
    @Test void pitchFollowingIsOptionalAndDoesNotChangeThePlayer() {
        var flat=CameraMotion.step(ZERO,1,0,0,0,90,1,1,3,false,true,false);
        var pitched=CameraMotion.step(ZERO,1,0,0,0,90,1,1,3,false,true,true);
        assertEquals(0,flat.y(),1e-9);assertEquals(1,flat.z(),1e-9);
        assertEquals(-1,pitched.y(),1e-9);assertEquals(0,pitched.z(),1e-9);
    }
    @Test void yawRotationPreservesTheSpectreForwardAndLeftAxes() {
        var p=CameraMotion.step(ZERO,1,0,0,90,0,1,1,3,false,true,false);
        assertEquals(-1,p.x(),1e-9);assertEquals(0,p.z(),1e-9);
        assertEquals(1,motion(0,1,0,false,true).x(),1e-9);
    }
    @Test void verticalSettingAndSmoothingInputAreRetained() {
        var p=CameraMotion.step(ZERO,0,0,1,0,0,.5,2,3,false,true,false);
        assertEquals(1,p.y(),1e-9);
    }
    @Test void cameraCoordinatesStayWithinSupportedWorldBounds() {
        var p=CameraMotion.step(new CameraMotion.Position(29_999_983,4095,-29_999_983),1,1,1,180,0,50,5,10,true,false,false);
        assertTrue(Math.abs(p.x())<=29_999_984);assertTrue(Math.abs(p.z())<=29_999_984);assertTrue(p.y()<=4096);
    }
    @Test void malformedControlsAndPositionNeverCreateNonFiniteMatrices() {
        var p=CameraMotion.step(new CameraMotion.Position(Double.NaN,Double.POSITIVE_INFINITY,0),Double.NaN,Double.NEGATIVE_INFINITY,Double.NaN,Double.MAX_VALUE,Double.NaN,Double.NaN,Double.NaN,Double.NaN,true,true,true);
        assertTrue(Double.isFinite(p.x()));assertTrue(Double.isFinite(p.y()));assertTrue(Double.isFinite(p.z()));
    }
    @Test void extremeFiniteBoostIsClampedRatherThanOverflowing() {
        var p=CameraMotion.step(ZERO,1,0,0,0,0,Double.MAX_VALUE,1,Double.MAX_VALUE,true,true,false);
        assertEquals(500,p.z(),1e-9);
    }
}
