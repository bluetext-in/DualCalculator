package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.core.image.ImageMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageMathTest {

    @Test
    fun inSampleSizeWithinLimitIsOne() {
        assertEquals(1, ImageMath.calculateInSampleSize(3000, 2000, 4096))
        assertEquals(1, ImageMath.calculateInSampleSize(4096, 1000, 4096))
    }

    @Test
    fun inSampleSizeScalesDownPowerOfTwo() {
        assertEquals(2, ImageMath.calculateInSampleSize(6000, 4000, 4096))
        assertEquals(4, ImageMath.calculateInSampleSize(12000, 8000, 4096))
    }

    @Test
    fun clampDimensionRespectsBounds() {
        assertEquals(1, ImageMath.clampDimension(0))
        assertEquals(1, ImageMath.clampDimension(-50))
        assertEquals(500, ImageMath.clampDimension(500))
        assertEquals(8192, ImageMath.clampDimension(99999))
    }

    @Test
    fun resizeByPercentHalvesBothSides() {
        val out = ImageMath.resizeByPercent(3000, 2000, 50)
        assertEquals(1500, out.width)
        assertEquals(1000, out.height)
    }

    @Test
    fun resizeForWidthKeepsAspectRatio() {
        val out = ImageMath.resizeForWidth(3000, 2000, 1500, 2000, keepAspect = true)
        assertEquals(1500, out.width)
        assertEquals(1000, out.height)
    }

    @Test
    fun resizeForHeightIgnoresAspectWhenDisabled() {
        val out = ImageMath.resizeForHeight(3000, 2000, 1200, 800, keepAspect = false)
        assertEquals(1200, out.width)
        assertEquals(800, out.height)
    }

    @Test
    fun orientationToTransformHandlesAllExifCases() {
        assertTrue(ImageMath.orientationToTransform(ImageMath.EXIF_NORMAL).isIdentity)
        assertTrue(ImageMath.orientationToTransform(0).isIdentity)
        assertTrue(ImageMath.orientationToTransform(99).isIdentity)

        assertEquals(ImageMath.OrientationTransform(90f), ImageMath.orientationToTransform(ImageMath.EXIF_ROTATE_90))
        assertEquals(ImageMath.OrientationTransform(180f), ImageMath.orientationToTransform(ImageMath.EXIF_ROTATE_180))
        assertEquals(ImageMath.OrientationTransform(270f), ImageMath.orientationToTransform(ImageMath.EXIF_ROTATE_270))

        val flipH = ImageMath.orientationToTransform(ImageMath.EXIF_FLIP_HORIZONTAL)
        assertEquals(0f, flipH.degrees, 0f)
        assertTrue(flipH.flipHorizontal)
        assertFalse(flipH.flipVertical)

        val flipV = ImageMath.orientationToTransform(ImageMath.EXIF_FLIP_VERTICAL)
        assertEquals(0f, flipV.degrees, 0f)
        assertFalse(flipV.flipHorizontal)
        assertTrue(flipV.flipVertical)

        val transpose = ImageMath.orientationToTransform(ImageMath.EXIF_TRANSPOSE)
        assertEquals(90f, transpose.degrees, 0f)
        assertTrue(transpose.flipHorizontal)

        val transverse = ImageMath.orientationToTransform(ImageMath.EXIF_TRANSVERSE)
        assertEquals(270f, transverse.degrees, 0f)
        assertTrue(transverse.flipHorizontal)
    }

    @Test
    fun clampOutputPixelsRespectsMaxLimitAndAspect() {
        val out = ImageMath.clampOutputPixels(8000, 8000)
        assertTrue("Expected <= ${ImageMath.MAX_OUTPUT_PIXELS}", out.width.toLong() * out.height.toLong() <= ImageMath.MAX_OUTPUT_PIXELS)
        assertEquals(out.width, out.height)
    }

    @Test
    fun exifSpecTopLeftCornerForAllEightOrientations() {
        val w = 10
        val h = 6
        fun corner(o: Int) = ImageMath.transformPoint(0, 0, w, h, ImageMath.orientationToTransform(o))
        // Expected destination of top-left (0,0) per EXIF 2.3 spec:
        assertEquals(0 to 0, corner(ImageMath.EXIF_NORMAL))           // 1: top-left
        assertEquals((w - 1) to 0, corner(ImageMath.EXIF_FLIP_HORIZONTAL)) // 2: top-right
        assertEquals((w - 1) to (h - 1), corner(ImageMath.EXIF_ROTATE_180)) // 3: bottom-right
        assertEquals(0 to (h - 1), corner(ImageMath.EXIF_FLIP_VERTICAL)) // 4: bottom-left
        assertEquals(0 to 0, corner(ImageMath.EXIF_TRANSPOSE))        // 5: rot90+flipH -> top-left
        assertEquals((h - 1) to 0, corner(ImageMath.EXIF_ROTATE_90))  // 6: top-right of HxW
        assertEquals((h - 1) to (w - 1), corner(ImageMath.EXIF_TRANSVERSE)) // 7: rot270+flipH -> bottom-right of HxW
        assertEquals(0 to (w - 1), corner(ImageMath.EXIF_ROTATE_270)) // 8: bottom-left of HxW

        // Second corner: top-right (w-1, 0) per EXIF 2.3 spec:
        fun topRight(o: Int) = ImageMath.transformPoint(w - 1, 0, w, h, ImageMath.orientationToTransform(o))
        assertEquals((w - 1) to 0, topRight(ImageMath.EXIF_NORMAL))
        assertEquals(0 to 0, topRight(ImageMath.EXIF_FLIP_HORIZONTAL))
        assertEquals(0 to (h - 1), topRight(ImageMath.EXIF_ROTATE_180))
        assertEquals((w - 1) to (h - 1), topRight(ImageMath.EXIF_FLIP_VERTICAL))
        assertEquals(0 to (w - 1), topRight(ImageMath.EXIF_TRANSPOSE))
        assertEquals((h - 1) to (w - 1), topRight(ImageMath.EXIF_ROTATE_90))
        assertEquals((h - 1) to 0, topRight(ImageMath.EXIF_TRANSVERSE))
        assertEquals(0 to 0, topRight(ImageMath.EXIF_ROTATE_270))
    }

    @Test
    fun resizeForWidthWithoutAspectClampsMaxOutputPixels() {
        val out = ImageMath.resizeForWidth(3000, 2000, 8192, 8192, keepAspect = false)
        assertTrue("Expected <= ${ImageMath.MAX_OUTPUT_PIXELS}", out.width.toLong() * out.height.toLong() <= ImageMath.MAX_OUTPUT_PIXELS)
        assertEquals(out.width, out.height)
    }
}
