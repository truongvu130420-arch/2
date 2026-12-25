package com.vutaride.app

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceCommandRouterUltimateTest {
    @Test fun routesNewVietnameseCommandsWithoutBreakingLegacyCommands() {
        assertEquals(VoiceCommand.OPEN_GARAGE, VoiceCommandRouter.resolve("Mở gara của tôi"))
        assertEquals(VoiceCommand.OPEN_ANALYTICS, VoiceCommandRouter.resolve("Mở phân tích"))
        assertEquals(VoiceCommand.OPEN_EV, VoiceCommandRouter.resolve("Tìm trạm sạc xe điện"))
        assertEquals(VoiceCommand.OPEN_COMMUNITY, VoiceCommandRouter.resolve("Mở cộng đồng"))
        assertEquals(VoiceCommand.OPEN_EMERGENCY, VoiceCommandRouter.resolve("Mở khẩn cấp"))
        assertEquals(VoiceCommand.OPEN_MAP, VoiceCommandRouter.resolve("Mở bản đồ"))
    }
}
