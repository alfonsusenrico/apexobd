package com.apexobd.app

import com.apexobd.app.ui.HudViewModel
import com.apexobd.core.elm.ElmHandshakeInfo
import com.apexobd.core.scheduler.ConnectionState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingObdGateTest {

    private val connectedState = ConnectionState.Connected(
        handshake = ElmHandshakeInfo(
            adapterVersion = "ELM327 v1.5",
            protocolName = "ISO 15765-4 (CAN 11/500)",
            protocolCode = "A6",
            isCanProtocol = true
        ),
        supportedPidCount = 24
    )

    @Test
    fun `canRecordWithObdState allows recording only when OBD adapter is Connected`() {
        assertFalse(HudViewModel.canRecordWithObdState(ConnectionState.Disconnected))
        assertFalse(HudViewModel.canRecordWithObdState(ConnectionState.Connecting))
        assertFalse(HudViewModel.canRecordWithObdState(ConnectionState.Reconnecting(1, "Waiting")))
        assertTrue(HudViewModel.canRecordWithObdState(connectedState))
    }

    @Test
    fun `shouldPauseRecordingLoop blocks logging whenever user paused or OBD disconnected`() {
        assertFalse(HudViewModel.shouldPauseRecordingLoop(userPaused = false, connectionState = connectedState))
        assertTrue(HudViewModel.shouldPauseRecordingLoop(userPaused = true, connectionState = connectedState))
        assertTrue(HudViewModel.shouldPauseRecordingLoop(userPaused = false, connectionState = ConnectionState.Disconnected))
        assertTrue(HudViewModel.shouldPauseRecordingLoop(userPaused = false, connectionState = ConnectionState.Connecting))
        assertTrue(HudViewModel.shouldPauseRecordingLoop(userPaused = false, connectionState = ConnectionState.Reconnecting(2, "ECU silent")))
    }
}
