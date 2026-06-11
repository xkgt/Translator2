package kgg.translator.ocrtrans;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResRegionTest {

    @Test
    void testRecordFields() {
        ResRegion region = new ResRegion(10, 20, 100, 50, "你好", "Hello");

        assertEquals(10, region.x());
        assertEquals(20, region.y());
        assertEquals(100, region.w());
        assertEquals(50, region.h());
        assertEquals("你好", region.dst());
        assertEquals("Hello", region.src());
    }

    @Test
    void testScale() {
        ResRegion region = new ResRegion(10, 20, 100, 50, "你好", "Hello");
        ResRegion scaled = region.scale(2.0);

        assertEquals(20, scaled.x());
        assertEquals(40, scaled.y());
        assertEquals(200, scaled.w());
        assertEquals(100, scaled.h());
        assertEquals("你好", scaled.dst());
        assertEquals("Hello", scaled.src());
    }

    @Test
    void testScaleDown() {
        ResRegion region = new ResRegion(100, 200, 300, 400, "dst", "src");
        ResRegion scaled = region.scale(0.5);

        assertEquals(50, scaled.x());
        assertEquals(100, scaled.y());
        assertEquals(150, scaled.w());
        assertEquals(200, scaled.h());
    }

    @Test
    void testScaleOne() {
        ResRegion region = new ResRegion(10, 20, 30, 40, "dst", "src");
        ResRegion scaled = region.scale(1.0);

        assertEquals(region, scaled);
    }

    @Test
    void testScaleTruncatesToInt() {
        ResRegion region = new ResRegion(10, 20, 30, 40, "dst", "src");
        ResRegion scaled = region.scale(1.5);

        assertEquals(15, scaled.x());
        assertEquals(30, scaled.y());
        assertEquals(45, scaled.w());
        assertEquals(60, scaled.h());
    }

    @Test
    void testScaleWithFractionTruncation() {
        ResRegion region = new ResRegion(11, 21, 31, 41, "dst", "src");
        ResRegion scaled = region.scale(1.5);

        // (int)(11*1.5) = (int)(16.5) = 16
        assertEquals(16, scaled.x());
        assertEquals(31, scaled.y());
        assertEquals(46, scaled.w());
        assertEquals(61, scaled.h());
    }

    @Test
    void testEquality() {
        ResRegion r1 = new ResRegion(1, 2, 3, 4, "a", "b");
        ResRegion r2 = new ResRegion(1, 2, 3, 4, "a", "b");
        assertEquals(r1, r2);
        assertEquals(r1.hashCode(), r2.hashCode());
    }

    @Test
    void testInequality() {
        ResRegion r1 = new ResRegion(1, 2, 3, 4, "a", "b");
        ResRegion r2 = new ResRegion(10, 2, 3, 4, "a", "b");
        assertNotEquals(r1, r2);
    }
}
