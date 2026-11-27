package com.apexobd.app

import com.apexobd.app.platform.OfflineMapManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineMapPinningTest {

    @Test
    fun `pinOpenFreeMapStyleJson rewrites backup_planet source to downloaded tile template`() {
        val rawStyle = """
            {"version":8,"name":"Dark","sources":{"ne2_shaded":{"type":"raster","tiles":["https://tiles.openfreemap.org/natural_earth/ne2sr/{z}/{x}/{y}.png"],"maxzoom":6},"openmaptiles":{"type":"vector","url":"https://tiles.openfreemap.org/backup_planet"}},"layers":[{"id":"bg","type":"background"}]}
        """.trimIndent()
        val downloadedTpl = "https://tiles.openfreemap.org/planet/20261115_080022_pt/{z}/{x}/{y}.pbf"

        val pinned = OfflineMapManager.pinOpenFreeMapStyleJson(rawStyle, downloadedTpl)!!
        assertTrue(pinned.contains("\"tiles\":[\"$downloadedTpl\"]"))
        assertTrue(pinned.contains("\"maxzoom\":14"))
        assertFalse(pinned.contains("backup_planet"))
        assertTrue(pinned.contains("\"ne2_shaded\""))
        assertTrue(pinned.contains("\"layers\":[{\"id\":\"bg\",\"type\":\"background\"}]"))
    }

    @Test
    fun `pinOpenFreeMapStyleJson returns null when openmaptiles source is absent`() {
        val customStyle = """{"version":8,"sources":{"other":{"type":"vector","url":"https://example.com"}},"layers":[]}"""
        assertNull(OfflineMapManager.pinOpenFreeMapStyleJson(customStyle, "https://tiles.openfreemap.org/planet/test/{z}/{x}/{y}.pbf"))
    }

    @Test
    fun `buildRoadsMaskStyleJson uses pinned offline template when provided and planet url otherwise`() {
        val downloadedTpl = "https://tiles.openfreemap.org/planet/20261115_080022_pt/{z}/{x}/{y}.pbf"
        val pinnedMask = OfflineMapManager.buildRoadsMaskStyleJson(
            pmtilesFilePath = null,
            mainRoadsOnly = true,
            pinnedTileTemplate = downloadedTpl
        )
        assertTrue(pinnedMask.contains("\"tiles\": [\"$downloadedTpl\"]"))
        assertFalse(pinnedMask.contains("\"url\": \"https://tiles.openfreemap.org/planet\""))

        val defaultMask = OfflineMapManager.buildRoadsMaskStyleJson(pmtilesFilePath = null, mainRoadsOnly = true)
        assertTrue(defaultMask.contains("\"url\": \"https://tiles.openfreemap.org/planet\""))
    }
}
