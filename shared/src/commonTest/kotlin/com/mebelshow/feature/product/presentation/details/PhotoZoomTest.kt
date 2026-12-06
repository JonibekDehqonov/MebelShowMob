package com.mebelshow.feature.product.presentation.details

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PhotoZoomTest {
    private fun zoom() = PhotoZoom().apply { bounds = Size(400f, 800f) }

    @Test
    fun pointUnderTheFingersStaysUnderThem() {
        val zoom = zoom()

        zoom.transform(zoomChange = 2f, pan = Offset.Zero, centroid = Offset(100f, 50f))

        // Без сдвига точка (100, 50) от центра уехала бы в (200, 100).
        assertEquals(2f, zoom.scale)
        assertEquals(Offset(-100f, -50f), zoom.offset)
    }

    @Test
    fun zoomStaysWithinLimits() {
        val zoom = zoom()

        zoom.transform(zoomChange = 10f, pan = Offset.Zero, centroid = Offset.Zero)
        assertEquals(MAX_ZOOM, zoom.scale)

        zoom.transform(zoomChange = 0.01f, pan = Offset.Zero, centroid = Offset.Zero)
        assertEquals(1f, zoom.scale)
        assertFalse(zoom.isZoomed)
    }

    @Test
    fun photoCannotBeDraggedOffTheScreen() {
        val zoom = zoom()

        zoom.transform(zoomChange = 2f, pan = Offset(5000f, -5000f), centroid = Offset.Zero)

        // Вдвое увеличенное фото выходит за экран на половину его размера с каждой стороны — не дальше.
        assertEquals(Offset(200f, -400f), zoom.offset)
        assertTrue(zoom.isZoomed)
    }

    @Test
    fun liftingTheLastFingerKeepsZoomedPhotoInPlace() {
        val zoom = zoom()
        zoom.transform(zoomChange = 2f, pan = Offset.Zero, centroid = Offset(100f, 50f))

        // В событии, где все пальцы уже подняты, середины между пальцами нет.
        zoom.transform(zoomChange = 1f, pan = Offset.Zero, centroid = Offset.Unspecified)

        assertEquals(2f, zoom.scale)
        assertEquals(Offset(-100f, -50f), zoom.offset)
    }

    @Test
    fun unzoomedPhotoDoesNotMove() {
        val zoom = zoom()

        zoom.transform(zoomChange = 1f, pan = Offset(50f, 50f), centroid = Offset.Zero)

        assertEquals(Offset.Zero, zoom.offset)
    }
}
