package com.example.model

enum class AppScreen {
    MENU,
    PLAYING,
    PAUSED,
    UPGRADES,
    SETTINGS,
    NIGHT_RESULT
}

enum class InteractableType {
    NONE,
    PC_DESK,
    HIJA_BED,
    BREAKER_BOX,
    HIJA_DOOR,
    HALL_SWITCH
}

enum class ShadowPhase {
    INACTIVE,
    LURKING,
    MANIFESTING,
    BANISHING
}

enum class UpgradeType(val maxLevel: Int, val baseCost: Int) {
    RING_LIGHT(3, 60),
    NIGHTLIGHT(3, 55),
    DUAL_MIC(3, 70),
    DOOR_LATCH(3, 50);

    fun costForNextLevel(currentLevel: Int): Int = baseCost + currentLevel * 55
}

enum class TutorialStep {
    NONE,
    MOVE_TO_DESK,
    START_STREAM,
    BANISH_SHADOW,
    COMFORT_HIJA,
    RESET_BREAKER,
    COMPLETED
}

data class Vec3(val x: Float, val y: Float, val z: Float)

data class Aabb(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float
)

data class WallShadowSpot(
    val id: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val normalX: Float,
    val normalZ: Float,
    val isInHijaRoom: Boolean
)

data class ActiveShadow(
    val spotIndex: Int = -1,
    val phase: ShadowPhase = ShadowPhase.INACTIVE,
    val intensity: Float = 0f,
    val banishProgress: Float = 0f,
    val lifeSeconds: Float = 0f,
    val swayPhase: Float = 0f
)

data class PlayerState(
    val id: Int,
    var x: Float,
    var y: Float = 1.52f,
    var z: Float,
    var yaw: Float,
    var pitch: Float = -0.05f,
    var bobTime: Float = 0f,
    var flashlightOn: Boolean = true,
    var flashlightBattery: Float = 100f,
    var isSprinting: Boolean = false,
    var interactTarget: InteractableType = InteractableType.NONE,
    var interactProgress: Float = 0f,
    var isStreamingAtDesk: Boolean = false,
    var hitFlash: Float = 0f
)

data class PlayerInput(
    var moveX: Float = 0f,
    var moveY: Float = 0f,
    var lookDeltaX: Float = 0f,
    var lookDeltaY: Float = 0f,
    var sprint: Boolean = false,
    var flashlightToggleQueued: Boolean = false,
    var interactHeld: Boolean = false,
    var interactPressedQueued: Boolean = false
)

data class LiveChatMessage(
    val id: Long,
    val author: String,
    val textEs: String,
    val textEn: String,
    val isDonation: Boolean = false,
    val donationAmount: Int = 0,
    val isWarning: Boolean = false
)

data class HudSnapshot(
    val nightNumber: Int = 1,
    val clockDisplay: String = "11:45 PM",
    val isPastMidnight: Boolean = false,
    val midnightBannerAlpha: Float = 0f,
    val moneyEarned: Int = 0,
    val moneyGoal: Int = 120,
    val totalBankMoney: Int = 0,
    val viewers: Int = 24,
    val isStreaming: Boolean = false,
    val hypeBoostActive: Boolean = false,
    val viralEventActive: Boolean = false,
    val hijaCalm: Float = 100f,
    val powerOn: Boolean = true,
    val hallLightOn: Boolean = true,
    val doorOpen: Boolean = false,
    val shadowsActiveCount: Int = 0,
    val shadowsBanished: Int = 0,
    val shadowWarningDirP1: Float = 0f,
    val shadowNearHija: Boolean = false,
    val flashlightOnP1: Boolean = true,
    val flashlightOnP2: Boolean = true,
    val flashlightBatteryP1: Float = 100f,
    val flashlightBatteryP2: Float = 100f,
    val shiningOnShadowP1: Boolean = false,
    val shiningOnShadowP2: Boolean = false,
    val interactTargetP1: InteractableType = InteractableType.NONE,
    val interactTargetP2: InteractableType = InteractableType.NONE,
    val coopMode: Boolean = false,
    val tutorialStep: TutorialStep = TutorialStep.NONE,
    val chatMessages: List<LiveChatMessage> = emptyList(),
    val eventAlertEs: String = "",
    val eventAlertEn: String = "",
    val eventAlertAlpha: Float = 0f,
    val fps: Int = 60,
    val gamepadsConnected: Int = 0,
    val autoSavePulse: Float = 0f,
    val horrorIntensity: Float = 0f
)

data class NightResultState(
    val survived: Boolean = true,
    val nightNumber: Int = 1,
    val earnedMoney: Int = 0,
    val goalMoney: Int = 120,
    val goalMetBonus: Int = 0,
    val shadowsBanished: Int = 0,
    val failReasonKey: String = ""
)
