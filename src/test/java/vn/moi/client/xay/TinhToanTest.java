package vn.moi.client.xay;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TinhToanTest {
    @Test
    void countsInclusiveCuboidVolumeWithReversedCorners() {
        assertEquals(24, TinhToan.Hop.tu(2, 0, -1, -1, 1, 1).theTich());
    }

    @Test
    void calculatesOnlyMissingMaterialsAndSortsByAmount() {
        var missing = TinhToan.conThieu(
                Map.of("stone", 10, "glass", 10, "wood", 1),
                Map.of("stone", 7, "glass", 8, "wood", 1, "extra", 64));

        assertEquals(2, missing.size());
        assertEquals(new TinhToan.Thieu<>("stone", 3), missing.get(0));
        assertEquals(new TinhToan.Thieu<>("glass", 2), missing.get(1));
    }

    @Test
    void circleBoundaryAndRectangleIntersectionAreConsistent() {
        var circle = new TinhToan.Tron(10, -5, 2);

        assertTrue(circle.chua(12, -4));
        assertFalse(circle.chua(13, -5));
        assertTrue(circle.cham(12, -6, 14, -4));
        assertFalse(circle.cham(13, -5, 15, -3));
    }

    @Test
    void baritoneSelectionSlicesContainExactlyThePermittedCircle() {
        var circle = new TinhToan.Tron(-3, 7, 3);
        Set<String> selected = new HashSet<>();

        for (var box : circle.cacDai(-2, 2)) {
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int y = box.minY(); y <= box.maxY(); y++) {
                    for (int z = box.minZ(); z <= box.maxZ(); z++) {
                        assertTrue(selected.add(x + ":" + y + ":" + z), "selection boxes must not overlap");
                    }
                }
            }
        }

        for (int x = -6; x <= 0; x++) {
            for (int z = 4; z <= 10; z++) {
                for (int y = -2; y <= 2; y++) {
                    assertEquals(circle.chua(x, z), selected.contains(x + ":" + y + ":" + z));
                }
            }
        }
    }

    @Test
    void schematicSelectionHandlesEmptyListsAndInvalidIndexes() {
        assertEquals(0, TinhToan.chonBanDat(1, 0, 1));
        assertEquals(3, TinhToan.chonBanDat(0, 3, -1));
        assertEquals(1, TinhToan.chonBanDat(3, 3, 1));
    }
}
