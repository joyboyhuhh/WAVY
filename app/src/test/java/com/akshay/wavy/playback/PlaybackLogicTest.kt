package com.akshay.wavy.playback

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackLogicTest {
    @Test
    fun repeatCyclesOffOneAllAndBackToOff() {
        assertEquals(Player.REPEAT_MODE_ONE, cycleRepeatMode(Player.REPEAT_MODE_OFF))
        assertEquals(Player.REPEAT_MODE_ALL, cycleRepeatMode(Player.REPEAT_MODE_ONE))
        assertEquals(Player.REPEAT_MODE_OFF, cycleRepeatMode(Player.REPEAT_MODE_ALL))
    }
}
