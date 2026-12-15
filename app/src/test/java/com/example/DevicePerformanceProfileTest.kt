package com.example

import com.example.util.DevicePerformanceProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class DevicePerformanceProfileTest {

    @Test
    fun calculateInSampleSize_downsamplesOversizedBitmaps() {
        assertEquals(8, DevicePerformanceProfile.calculateInSampleSize(1600, 1600, 192))
        assertEquals(4, DevicePerformanceProfile.calculateInSampleSize(4000, 3000, 1024))
        assertEquals(2, DevicePerformanceProfile.calculateInSampleSize(1024, 576, 480))
        assertEquals(1, DevicePerformanceProfile.calculateInSampleSize(280, 280, 280))
        assertEquals(1, DevicePerformanceProfile.calculateInSampleSize(0, 0, 512))
    }

    @Test
    fun decodeSampledBitmapFromFile_handlesMissingFilesSafely() {
        assertNull(DevicePerformanceProfile.decodeSampledBitmapFromFile(null, 480))
        assertNull(
            DevicePerformanceProfile.decodeSampledBitmapFromFile(
                File("/nonexistent/path/missing.jpg"),
                480
            )
        )
    }
}
