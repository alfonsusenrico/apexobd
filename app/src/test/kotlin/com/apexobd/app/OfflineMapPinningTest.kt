package com.apexobd.app

import com.apexobd.app.platform.OfflineMapManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.DeflaterOutputStream
import java.util.zip.GZIPOutputStream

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

    @Test
    fun `decompressResourceBytes handles MapLibre ZLIB blobs, GZIP blobs, and uncompressed JSON`() {
        val sampleStyle = """{"version":8,"sources":{"openmaptiles":{"type":"vector","url":"https://tiles.openfreemap.org/backup_planet"}},"layers":[]}"""
        val rawBytes = sampleStyle.toByteArray(Charsets.UTF_8)

        // MapLibre mbgl::util::compress writes ZLIB (0x78 0x9C)
        val zlibBytes = ByteArrayOutputStream().use { out ->
            DeflaterOutputStream(out).use { it.write(rawBytes) }
            out.toByteArray()
        }
        assertEquals(0x78.toByte(), zlibBytes[0])
        val fromZlib = OfflineMapManager.decompressResourceBytes(zlibBytes, compressed = true).toString(Charsets.UTF_8)
        assertEquals(sampleStyle, fromZlib)
        val pinnedFromZlib = OfflineMapManager.pinOpenFreeMapStyleJson(
            fromZlib,
            "https://tiles.openfreemap.org/planet/20261115_080022_pt/{z}/{x}/{y}.pbf"
        )
        assertTrue(pinnedFromZlib!!.contains("20261115_080022_pt"))

        // GZIP (0x1F 0x8B)
        val gzipBytes = ByteArrayOutputStream().use { out ->
            GZIPOutputStream(out).use { it.write(rawBytes) }
            out.toByteArray()
        }
        assertEquals(sampleStyle, OfflineMapManager.decompressResourceBytes(gzipBytes, compressed = true).toString(Charsets.UTF_8))

        // Uncompressed passthrough
        assertEquals(sampleStyle, OfflineMapManager.decompressResourceBytes(rawBytes, compressed = false).toString(Charsets.UTF_8))
    }
}
