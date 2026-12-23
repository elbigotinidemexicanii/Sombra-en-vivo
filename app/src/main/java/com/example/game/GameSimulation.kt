package com.example.game

import com.example.data.GameSaveEntity
import com.example.engine.HouseLayout
import com.example.model.ActiveShadow
import com.example.model.HudSnapshot
import com.example.model.InteractableType
import com.example.model.LiveChatMessage
import com.example.model.NightResultState
import com.example.model.PlayerInput
import com.example.model.PlayerState
import com.example.model.ShadowPhase
import com.example.model.TutorialStep
import com.example.model.Vec3
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Decoupled fixed-step game simulation running cleanly on every frame tick.
 * Manages clock (11:45 PM -> 6:00 AM), post-midnight horror escalation,
 * live streaming donations & chat, wall shadow AI, Hija calm AI,
 * 2-player local co-op, and the 5-step interactive tutorial.
 */
class GameSimulation(
    private val onSoundEvent: (SoundEvent) -> Unit,
    private val onAutoSaveRequest: () -> Unit,
    private val onNightEnded: (NightResultState) -> Unit
) {
    sealed class SoundEvent {
        data object MidnightChime : SoundEvent()
        data object Footstep : SoundEvent()
        data object FlashlightClick : SoundEvent()
        data object ShadowSpawn : SoundEvent()
        data object ShadowBanished : SoundEvent()
        data object Donation : SoundEvent()
        data object PowerOut : SoundEvent()
        data object PowerRestore : SoundEvent()
        data object DoorToggle : SoundEvent()
        data object HijaCalm : SoundEvent()
        data object HijaCry : SoundEvent()
        data object GameOver : SoundEvent()
        data object DawnWin : SoundEvent()
    }

    val player1 = PlayerState(1, HouseLayout.P1_SPAWN.x, HouseLayout.PLAYER_EYE_Y, HouseLayout.P1_SPAWN.z, HouseLayout.P1_SPAWN_YAW)
    val player2 = PlayerState(2, HouseLayout.P2_SPAWN.x, HouseLayout.PLAYER_EYE_Y, HouseLayout.P2_SPAWN.z, HouseLayout.P2_SPAWN_YAW)

    val input1 = PlayerInput()
    val input2 = PlayerInput()

    val shadows = mutableListOf<ActiveShadow>(ActiveShadow(), ActiveShadow(), ActiveShadow())

    // Core progression state
    var nightNumber = 1
    var totalBankMoney = 0
    var ringLightLevel = 0
    var nightlightLevel = 0
    var micLevel = 0
    var doorLatchLevel = 0

    // Active run state
    var isRunning = false
    var isPaused = false
    var coopMode = false
    var isTutorialMode = false
    var tutorialStep = TutorialStep.NONE

    // Night clock: 0 = 11:45 PM, 15 = 12:00 AM, 375 = 6:00 AM
    var clockMinutes = 0f
    var pastMidnightTriggered = false
    var midnightBannerAlpha = 0f

    var nightMoney = 0
    var nightGoal = 120
    var viewerCount = 24
    var isStreaming = false
    var hypeBoostTimer = 0f
    var viralEventTimer = 0f

    var hijaCalm = 100f
    var powerOn = true
    var hallLightOn = true
    var doorOpen = true
    var doorAngleRatio = 1f
    var shadowsBanished = 0

    var horrorIntensity = 0f
    var eventAlertEs = ""
    var eventAlertEn = ""
    var eventAlertAlpha = 0f
    var autoSavePulse = 0f
    var shiningOnShadowP1 = false
    var shiningOnShadowP2 = false

    private val chatMessages = ArrayList<LiveChatMessage>(8)
    private var nextChatId = 1L
    private var moneyAccum = 0f
    private var chatTimer = 2.0f
    private var shadowSpawnTimer = 9f
    private var eventTimer = 18f
    private var autoSaveTimer = 14f
    private var stepTimer = 0f
    private var hudBroadcastAccum = 0f
    private var lastCryCooldown = 0f
    private val rng = Random(System.currentTimeMillis())

    fun applySave(save: GameSaveEntity) {
        nightNumber = save.currentNight.coerceAtLeast(1)
        totalBankMoney = save.totalMoney.coerceAtLeast(0)
        ringLightLevel = save.ringLightLevel
        nightlightLevel = save.nightlightLevel
        micLevel = save.microphoneLevel
        doorLatchLevel = save.doorLatchLevel
    }

    fun startNewNight(
        night: Int,
        coop: Boolean,
        tutorial: Boolean,
        resumeSave: GameSaveEntity? = null
    ) {
        nightNumber = night.coerceAtLeast(1)
        coopMode = coop
        isTutorialMode = tutorial
        tutorialStep = if (tutorial) TutorialStep.MOVE_TO_DESK else TutorialStep.NONE

        nightGoal = 110 + (nightNumber - 1) * 55
        clockMinutes = resumeSave?.savedClockMinutes ?: 0f
        pastMidnightTriggered = clockMinutes >= 15f
        midnightBannerAlpha = 0f
        nightMoney = resumeSave?.savedNightMoney ?: 0
        hijaCalm = (resumeSave?.savedHijaCalm ?: 100f).coerceIn(20f, 100f)
        powerOn = resumeSave?.savedPowerOn ?: true
        hallLightOn = true
        doorOpen = true
        doorAngleRatio = 1f
        isStreaming = false
        viewerCount = 22 + nightNumber * 8
        hypeBoostTimer = 0f
        viralEventTimer = 0f
        shadowsBanished = 0
        moneyAccum = 0f
        chatTimer = 1.6f
        shadowSpawnTimer = if (pastMidnightTriggered) 7f else 9f
        eventTimer = 20f
        autoSaveTimer = 15f
        horrorIntensity = if (pastMidnightTriggered) 0.45f else 0.08f
        eventAlertAlpha = 0f

        resetPlayers()
        shadows.forEachIndexed { idx, _ -> shadows[idx] = ActiveShadow() }

        chatMessages.clear()
        pushChat(
            author = "luna_98",
            es = "¡Buenas noches Teru! ¿Hoy te quedas después de las 12?",
            en = "Evening Teru! Staying live past midnight?"
        )
        pushChat(
            author = "marcos_tv",
            es = "Saludos desde acá, ojalá Hija duerma bien.",
            en = "Hi from here, hope Hija sleeps well."
        )

        isRunning = true
        isPaused = false
    }

    private fun resetPlayers() {
        player1.apply {
            x = HouseLayout.P1_SPAWN.x
            y = HouseLayout.PLAYER_EYE_Y
            z = HouseLayout.P1_SPAWN.z
            yaw = HouseLayout.P1_SPAWN_YAW
            pitch = -0.04f
            flashlightOn = true
            flashlightBattery = 100f
            isStreamingAtDesk = false
            bobTime = 0f
        }
        player2.apply {
            x = HouseLayout.P2_SPAWN.x
            y = HouseLayout.PLAYER_EYE_Y
            z = HouseLayout.P2_SPAWN.z
            yaw = HouseLayout.P2_SPAWN_YAW
            pitch = -0.02f
            flashlightOn = true
            flashlightBattery = 100f
            isStreamingAtDesk = false
            bobTime = 0f
        }
        clearInputs()
    }

    fun clearInputs() {
        input1.apply { moveX = 0f; moveY = 0f; lookDeltaX = 0f; lookDeltaY = 0f; sprint = false; interactHeld = false; flashlightToggleQueued = false; interactPressedQueued = false }
        input2.apply { moveX = 0f; moveY = 0f; lookDeltaX = 0f; lookDeltaY = 0f; sprint = false; interactHeld = false; flashlightToggleQueued = false; interactPressedQueued = false }
    }

    fun step(dt: Float, lookSensitivity: Float, invertY: Boolean, onHudUpdate: (() -> Unit)? = null) {
        if (!isRunning || isPaused) return

        // Update door smooth swing
        val targetDoor = if (doorOpen) 1f else 0f
        doorAngleRatio += (targetDoor - doorAngleRatio) * (dt * 6f).coerceAtMost(1f)

        // Update fade banners
        if (midnightBannerAlpha > 0f) midnightBannerAlpha = (midnightBannerAlpha - dt * 0.28f).coerceAtLeast(0f)
        if (eventAlertAlpha > 0f) eventAlertAlpha = (eventAlertAlpha - dt * 0.26f).coerceAtLeast(0f)
        if (autoSavePulse > 0f) autoSavePulse = (autoSavePulse - dt * 0.7f).coerceAtLeast(0f)
        if (hypeBoostTimer > 0f) hypeBoostTimer = (hypeBoostTimer - dt).coerceAtLeast(0f)
        if (viralEventTimer > 0f) viralEventTimer = (viralEventTimer - dt).coerceAtLeast(0f)
        if (lastCryCooldown > 0f) lastCryCooldown = (lastCryCooldown - dt).coerceAtLeast(0f)

        // Advance players
        updatePlayer(player1, input1, dt, lookSensitivity, invertY)
        if (coopMode) {
            updatePlayer(player2, input2, dt, lookSensitivity, invertY)
        } else {
            player2.interactTarget = InteractableType.NONE
        }

        // Tutorial vs Normal night progression
        if (isTutorialMode) {
            updateTutorial(dt)
        } else {
            updateNightClockAndEvents(dt)
        }

        // Update live stream revenue & chat
        updateLivestream(dt)

        // Update Shadows on walls + flashlight banishing
        updateShadows(dt)

        // Update Hija's calm/safety meter
        updateHijaCalm(dt)

        // Periodic local auto-save every 15s (only in normal play)
        if (!isTutorialMode) {
            autoSaveTimer -= dt
            if (autoSaveTimer <= 0f) {
                autoSaveTimer = 15f
                autoSavePulse = 1f
                onAutoSaveRequest()
            }
        }

        // Smooth horror intensity value for shaders & audio
        val activeShadows = shadows.count { it.phase != ShadowPhase.INACTIVE }
        val targetHorror = when {
            isTutorialMode -> if (activeShadows > 0) 0.42f else 0.1f
            !pastMidnightTriggered -> 0.12f
            !powerOn -> 0.92f
            else -> (0.35f + activeShadows * 0.22f + (1f - hijaCalm / 100f) * 0.4f).coerceIn(0f, 1f)
        }
        horrorIntensity += (targetHorror - horrorIntensity) * (dt * 2.5f).coerceAtMost(1f)

        // Check fail states (outside tutorial)
        if (!isTutorialMode) {
            if (hijaCalm <= 0f) {
                finishNight(survived = false, failReasonKey = "hija")
                return
            }
            val lethalShadow = shadows.firstOrNull { it.phase == ShadowPhase.MANIFESTING && it.intensity >= 0.995f && !powerOn }
            if (lethalShadow != null) {
                finishNight(survived = false, failReasonKey = "shadow")
                return
            }
        }

        hudBroadcastAccum += dt
        if (hudBroadcastAccum >= 0.08f) {
            hudBroadcastAccum = 0f
            onHudUpdate?.invoke()
        }
    }

    private fun updatePlayer(
        p: PlayerState,
        inp: PlayerInput,
        dt: Float,
        lookSensitivity: Float,
        invertY: Boolean
    ) {
        // Consume camera look deltas
        val inv = if (invertY) -1f else 1f
        p.yaw += inp.lookDeltaX * 0.0046f * lookSensitivity
        p.pitch = (p.pitch - inp.lookDeltaY * 0.0038f * lookSensitivity * inv).coerceIn(-0.92f, 0.92f)
        inp.lookDeltaX = 0f
        inp.lookDeltaY = 0f

        // Toggle flashlight
        if (inp.flashlightToggleQueued) {
            inp.flashlightToggleQueued = false
            p.flashlightOn = !p.flashlightOn
            onSoundEvent(SoundEvent.FlashlightClick)
        }

        // Recharge flashlight slightly when off
        if (p.flashlightOn) {
            val drain = if (isTutorialMode) 0.1f else (0.55f - ringLightLevel * 0.08f).coerceAtLeast(0.22f)
            p.flashlightBattery = (p.flashlightBattery - drain * dt).coerceAtLeast(0f)
            if (p.flashlightBattery <= 0f) p.flashlightOn = false
        } else {
            p.flashlightBattery = (p.flashlightBattery + 6.5f * dt).coerceAtMost(100f)
        }

        // Movement relative to yaw
        val mag = sqrt(inp.moveX * inp.moveX + inp.moveY * inp.moveY).coerceAtMost(1f)
        val moveSpeed = if (inp.sprint && mag > 0.15f) 3.45f else 2.25f
        p.isSprinting = inp.sprint && mag > 0.15f

        if (mag > 0.06f) {
            val nx = inp.moveX / mag.coerceAtLeast(1f)
            val ny = inp.moveY / mag.coerceAtLeast(1f)
            val fx = sin(p.yaw)
            val fz = -cos(p.yaw)
            val rx = cos(p.yaw)
            val rz = sin(p.yaw)
            val vx = (fx * -ny + rx * nx) * moveSpeed * dt
            val vz = (fz * -ny + rz * nx) * moveSpeed * dt

            // Slide separately on X and Z axes against walls/furniture
            if (HouseLayout.canWalkTo(p.x + vx, p.z, doorOpen)) p.x += vx
            if (HouseLayout.canWalkTo(p.x, p.z + vz, doorOpen)) p.z += vz

            p.bobTime += dt * (if (p.isSprinting) 12.5f else 8.2f)
            if (p.id == 1) {
                stepTimer += dt * (if (p.isSprinting) 1.55f else 1.0f)
                if (stepTimer >= 0.48f) {
                    stepTimer = 0f
                    onSoundEvent(SoundEvent.Footstep)
                }
            }
        } else {
            p.bobTime = 0f
        }

        // Detect closest context interactable
        p.interactTarget = findInteractable(p)
        p.isStreamingAtDesk = isNear(p, HouseLayout.PC_DESK_POS, 1.95f) && isStreaming

        if (inp.interactPressedQueued) {
            inp.interactPressedQueued = false
            performInteract(p)
        }
    }

    private fun findInteractable(p: PlayerState): InteractableType {
        if (isNear(p, HouseLayout.PC_DESK_POS, 1.9f)) return InteractableType.PC_DESK
        if (isNear(p, HouseLayout.HIJA_BED_POS, 1.85f)) return InteractableType.HIJA_BED
        if (isNear(p, HouseLayout.BREAKER_POS, 1.45f) && (!powerOn || tutorialStep == TutorialStep.RESET_BREAKER)) return InteractableType.BREAKER_BOX
        if (isNear(p, HouseLayout.HIJA_DOOR_POS, 1.45f)) return InteractableType.HIJA_DOOR
        if (isNear(p, HouseLayout.HALL_SWITCH_POS, 1.35f) && powerOn) return InteractableType.HALL_SWITCH
        return InteractableType.NONE
    }

    private fun performInteract(p: PlayerState) {
        when (p.interactTarget) {
            InteractableType.PC_DESK -> {
                if (!powerOn) {
                    showAlert("¡Sin luz! Revisa el cuadro eléctrico.", "No power! Check the breaker box.")
                    return
                }
                if (!isStreaming) {
                    isStreaming = true
                    pushChat("sofia_m", "¡Empezó el en vivo de Teru!", "Teru's live just started!")
                    onSoundEvent(SoundEvent.Donation)
                    if (tutorialStep == TutorialStep.START_STREAM) {
                        tutorialStep = TutorialStep.BANISH_SHADOW
                        spawnShadowAt(2) // Hallway west south — visible right out the doorway!
                        showAlert("¡Sombra en la pared del pasillo!", "Shadow on the hallway wall!")
                    }
                } else {
                    // Greet chat / hype boost!
                    hypeBoostTimer = 5.5f
                    val tip = 6 + micLevel * 3 + if (viralEventTimer > 0f) 10 else 0
                    nightMoney += tip
                    viewerCount += rng.nextInt(3, 9)
                    onSoundEvent(SoundEvent.Donation)
                    pushChat(randomAuthor(), "¡Toma \$$tip Teru!", "Sent \$$tip Teru!", donation = tip)
                }
            }

            InteractableType.HIJA_BED -> {
                hijaCalm = (hijaCalm + 42f).coerceAtMost(100f)
                onSoundEvent(SoundEvent.HijaCalm)
                showAlert("Hija se siente a salvo.", "Hija feels safe again.")
                if (tutorialStep == TutorialStep.COMFORT_HIJA) {
                    tutorialStep = TutorialStep.RESET_BREAKER
                    powerOn = false
                    onSoundEvent(SoundEvent.PowerOut)
                    showAlert("¡Apagón! Ve al cuadro eléctrico.", "Blackout! Check the breaker box.")
                }
            }

            InteractableType.BREAKER_BOX -> {
                if (!powerOn) {
                    powerOn = true
                    onSoundEvent(SoundEvent.PowerRestore)
                    showAlert("Energía restaurada.", "Power restored.")
                    autoSavePulse = 1f
                    onAutoSaveRequest()
                    if (tutorialStep == TutorialStep.RESET_BREAKER) {
                        tutorialStep = TutorialStep.COMPLETED
                    }
                }
            }

            InteractableType.HIJA_DOOR -> {
                doorOpen = !doorOpen
                onSoundEvent(SoundEvent.DoorToggle)
            }

            InteractableType.HALL_SWITCH -> {
                hallLightOn = !hallLightOn
                onSoundEvent(SoundEvent.FlashlightClick)
            }

            InteractableType.NONE -> {}
        }
    }

    private fun updateTutorial(dt: Float) {
        when (tutorialStep) {
            TutorialStep.MOVE_TO_DESK -> {
                if (isNear(player1, HouseLayout.PC_DESK_POS, 2.0f)) {
                    tutorialStep = TutorialStep.START_STREAM
                }
            }
            TutorialStep.BANISH_SHADOW -> {
                // Advances automatically inside updateShadows when player banishes the practice shadow
            }
            else -> {}
        }
    }

    private fun updateNightClockAndEvents(dt: Float) {
        // 165 real seconds = 375 in-game minutes (11:45 PM -> 6:00 AM)
        val minutesPerSec = 375f / 165f
        clockMinutes += dt * minutesPerSec

        // Midnight trigger!
        if (!pastMidnightTriggered && clockMinutes >= 15f) {
            pastMidnightTriggered = true
            midnightBannerAlpha = 1f
            onSoundEvent(SoundEvent.MidnightChime)
            pushChat("nocturno_x", "Ya pasaron las 12 AM... ¿escucharon eso?", "It's past 12 AM... did you hear that?", warning = true)
            spawnRandomShadow()
            autoSavePulse = 1f
            onAutoSaveRequest()
        }

        // Dawn victory at 6:00 AM!
        if (clockMinutes >= 375f) {
            finishNight(survived = true)
            return
        }

        if (!pastMidnightTriggered) return

        // Escalating shadow spawns after 12:00 AM
        shadowSpawnTimer -= dt
        if (shadowSpawnTimer <= 0f) {
            val baseInterval = (16f - nightNumber * 2.0f).coerceAtLeast(6.5f)
            shadowSpawnTimer = baseInterval + rng.nextFloat() * 4f
            spawnRandomShadow()
        }

        // Random supernatural house events
        eventTimer -= dt
        if (eventTimer <= 0f) {
            eventTimer = (22f - nightNumber * 1.8f).coerceAtLeast(12f) + rng.nextFloat() * 6f
            triggerRandomEvent()
        }
    }

    private fun triggerRandomEvent() {
        when (rng.nextInt(4)) {
            0 -> if (powerOn) {
                powerOn = false
                onSoundEvent(SoundEvent.PowerOut)
                showAlert("¡APAGÓN! Ve al cuadro eléctrico.", "BLACKOUT! Reset the breaker box.")
                pushChat("diego_k", "¿Se fue la luz en el directo?", "Did the lights go out on stream?", warning = true)
            }
            1 -> {
                if (!doorOpen) {
                    doorOpen = true
                    onSoundEvent(SoundEvent.DoorToggle)
                    showAlert("La puerta de Hija se abrió sola...", "Hija's door creaked open...")
                } else {
                    spawnRandomShadow(preferHijaRoom = true)
                }
            }
            2 -> {
                viralEventTimer = 11f
                viewerCount += rng.nextInt(18, 42)
                showAlert("¡MOMENTO VIRAL! Vuelve a la PC.", "VIRAL MOMENT! Rush to the PC!")
                pushChat("valen_live", "¡¡VI ALGO EN LA PARED!! +\$15", "I SAW SOMETHING ON THE WALL!! +\$15", donation = 15)
                nightMoney += 15
                onSoundEvent(SoundEvent.Donation)
            }
            3 -> {
                spawnRandomShadow(preferHijaRoom = true)
                showAlert("¡Algo acecha el cuarto de Hija!", "Something lurks near Hija's room!")
            }
        }
    }

    private fun updateLivestream(dt: Float) {
        if (!isStreaming || !powerOn) {
            if (!powerOn) isStreaming = false
            if (viewerCount > 8) viewerCount = (viewerCount - (if (rng.nextFloat() < dt * 0.6f) 1 else 0))
            return
        }

        val micBonus = 1f + micLevel * 0.28f
        val viralBonus = if (viralEventTimer > 0f) 2.0f else 1f
        val hypeBonus = if (hypeBoostTimer > 0f) 1.55f else 1f
        val deskBonus = if (player1.isStreamingAtDesk) 1.45f else 0.72f
        val nightBonus = 1f + (nightNumber - 1) * 0.14f

        val perSec = 2.6f * micBonus * viralBonus * hypeBonus * deskBonus * nightBonus
        moneyAccum += perSec * dt
        if (moneyAccum >= 1f) {
            val earned = moneyAccum.toInt()
            moneyAccum -= earned
            nightMoney += earned
            if (earned >= 3 && rng.nextFloat() < 0.25f) {
                onSoundEvent(SoundEvent.Donation)
            }
        }

        if (rng.nextFloat() < dt * 0.85f) {
            val delta = if (player1.isStreamingAtDesk || pastMidnightTriggered) rng.nextInt(1, 5) else -rng.nextInt(0, 2)
            viewerCount = (viewerCount + delta).coerceIn(10, 490)
        }

        chatTimer -= dt
        if (chatTimer <= 0f) {
            chatTimer = if (viralEventTimer > 0f) 1.8f else (3.6f + rng.nextFloat() * 2.4f)
            emitContextualChat()
        }
    }

    private fun updateShadows(dt: Float) {
        shiningOnShadowP1 = false
        shiningOnShadowP2 = false

        val doorSlow = if (!doorOpen) (0.72f - doorLatchLevel * 0.1f).coerceAtLeast(0.4f) else 1f
        val powerBoost = if (!powerOn) 1.55f else 1f
        val banishSpeed = (0.72f + ringLightLevel * 0.24f)

        for (i in shadows.indices) {
            val s = shadows[i]
            if (s.phase == ShadowPhase.INACTIVE || s.spotIndex !in HouseLayout.SHADOW_SPOTS.indices) continue
            val spot = HouseLayout.SHADOW_SPOTS[s.spotIndex]

            val hit1 = isPlayerShiningAt(player1, spot.x, 1.15f, spot.z)
            val hit2 = coopMode && isPlayerShiningAt(player2, spot.x, 1.15f, spot.z)
            if (hit1) shiningOnShadowP1 = true
            if (hit2) shiningOnShadowP2 = true

            val lightFactor = (if (hit1) 1f else 0f) + (if (hit2) 1f else 0f)
            var nextIntensity = s.intensity
            var nextBanish = s.banishProgress
            var nextPhase = s.phase

            if (lightFactor > 0f) {
                nextPhase = ShadowPhase.BANISHING
                nextBanish += banishSpeed * lightFactor * dt
                if (nextBanish >= 1f) {
                    shadows[i] = ActiveShadow()
                    shadowsBanished++
                    onSoundEvent(SoundEvent.ShadowBanished)
                    if (isTutorialMode && tutorialStep == TutorialStep.BANISH_SHADOW) {
                        tutorialStep = TutorialStep.COMFORT_HIJA
                        showAlert("¡Bien! Ahora ve al cuarto de Hija.", "Nice! Now go check on Hija.")
                    }
                    continue
                }
            } else {
                val roomFactor = if (spot.isInHijaRoom) doorSlow else 1f
                val growRate = (0.045f + nightNumber * 0.008f) * roomFactor * powerBoost
                nextIntensity = (s.intensity + growRate * dt).coerceAtMost(1f)
                nextBanish = (s.banishProgress - dt * 0.25f).coerceAtLeast(0f)
                nextPhase = if (nextIntensity > 0.45f) ShadowPhase.MANIFESTING else ShadowPhase.LURKING
            }

            shadows[i] = s.copy(
                phase = nextPhase,
                intensity = nextIntensity,
                banishProgress = nextBanish,
                lifeSeconds = s.lifeSeconds + dt
            )
        }
    }

    private fun updateHijaCalm(dt: Float) {
        if (isTutorialMode) {
            if (tutorialStep == TutorialStep.COMFORT_HIJA) {
                hijaCalm = 52f
            }
            return
        }

        val nightlightResist = (1f - nightlightLevel * 0.16f).coerceAtLeast(0.45f)
        var drain = 0f
        if (pastMidnightTriggered) drain += 0.65f
        if (!powerOn) drain += 2.2f
        if (!hallLightOn) drain += 0.55f

        var shadowNearHija = false
        for (s in shadows) {
            if (s.phase == ShadowPhase.INACTIVE || s.spotIndex !in HouseLayout.SHADOW_SPOTS.indices) continue
            val spot = HouseLayout.SHADOW_SPOTS[s.spotIndex]
            if (spot.isInHijaRoom) {
                shadowNearHija = true
                drain += 2.9f * s.intensity
            } else {
                drain += 0.65f * s.intensity
            }
        }
        if (shadowNearHija && !doorOpen) drain *= 0.65f

        // Slowly comfort when player stands near her bed
        val calmPresence = isNear(player1, HouseLayout.HIJA_BED_POS, 2.0f) ||
            (coopMode && isNear(player2, HouseLayout.HIJA_BED_POS, 2.0f))

        if (calmPresence && !shadowNearHija) {
            hijaCalm = (hijaCalm + 8f * dt).coerceAtMost(100f)
        } else {
            hijaCalm = (hijaCalm - drain * nightlightResist * dt).coerceIn(0f, 100f)
        }

        if (hijaCalm < 42f && lastCryCooldown <= 0f) {
            lastCryCooldown = 12f
            onSoundEvent(SoundEvent.HijaCry)
            showAlert("¡Hija tiene miedo en su cuarto!", "Hija is scared in her room!")
        }
    }

    private fun spawnRandomShadow(preferHijaRoom: Boolean = false) {
        val freeIdx = shadows.indexOfFirst { it.phase == ShadowPhase.INACTIVE }
        if (freeIdx == -1) return
        val used = shadows.map { it.spotIndex }.toSet()
        val candidates = HouseLayout.SHADOW_SPOTS.indices.filter { idx ->
            idx !in used && (!preferHijaRoom || HouseLayout.SHADOW_SPOTS[idx].isInHijaRoom)
        }.ifEmpty { HouseLayout.SHADOW_SPOTS.indices.filter { it !in used } }
        if (candidates.isEmpty()) return

        spawnShadowAt(candidates[rng.nextInt(candidates.size)], freeIdx)
    }

    private fun spawnShadowAt(spotIndex: Int, slot: Int = 0) {
        shadows[slot] = ActiveShadow(
            spotIndex = spotIndex,
            phase = ShadowPhase.LURKING,
            intensity = 0.25f,
            banishProgress = 0f,
            lifeSeconds = 0f,
            swayPhase = rng.nextFloat() * 6.28f
        )
        onSoundEvent(SoundEvent.ShadowSpawn)
    }

    private fun isPlayerShiningAt(p: PlayerState, tx: Float, ty: Float, tz: Float): Boolean {
        if (!p.flashlightOn || p.flashlightBattery <= 0.5f) return false
        val dx = tx - p.x
        val dy = ty - p.y
        val dz = tz - p.z
        val dist = sqrt(dx * dx + dy * dy + dz * dz)
        if (dist > 8.6f || dist < 0.05f) return false
        val cp = cos(p.pitch)
        val fx = sin(p.yaw) * cp
        val fy = sin(p.pitch)
        val fz = -cos(p.yaw) * cp
        val dot = (dx * fx + dy * fy + dz * fz) / dist
        return dot >= 0.87f
    }

    private fun isNear(p: PlayerState, target: Vec3, radius: Float): Boolean {
        val dx = p.x - target.x
        val dz = p.z - target.z
        return dx * dx + dz * dz <= radius * radius
    }

    private fun finishNight(survived: Boolean, failReasonKey: String = "") {
        isRunning = false
        val goalBonus = if (survived && nightMoney >= nightGoal) 50 + nightNumber * 20 else 0
        val totalEarned = nightMoney + goalBonus
        if (survived) {
            totalBankMoney += totalEarned
            onSoundEvent(SoundEvent.DawnWin)
        } else {
            totalBankMoney += (nightMoney * 0.4f).toInt()
            onSoundEvent(SoundEvent.GameOver)
        }
        onNightEnded(
            NightResultState(
                survived = survived,
                nightNumber = nightNumber,
                earnedMoney = nightMoney,
                goalMoney = nightGoal,
                goalMetBonus = goalBonus,
                shadowsBanished = shadowsBanished,
                failReasonKey = failReasonKey
            )
        )
    }

    private fun showAlert(es: String, en: String) {
        eventAlertEs = es
        eventAlertEn = en
        eventAlertAlpha = 1f
    }

    private fun emitContextualChat() {
        val hasShadow = shadows.any { it.phase != ShadowPhase.INACTIVE }
        when {
            hasShadow && rng.nextFloat() < 0.65f -> pushChat(
                randomAuthor(),
                "¡¡TERU MIRA LA PARED!!",
                "TERU LOOK AT THE WALL!!",
                warning = true
            )
            hijaCalm < 50f -> pushChat(
                randomAuthor(),
                "¿Escuché a Hija llorar? Ve a verla...",
                "Did Hija cry? Go check on her...",
                warning = true
            )
            rng.nextFloat() < 0.35f -> {
                val tip = 4 + micLevel * 2
                nightMoney += tip
                pushChat(randomAuthor(), "¡Apoyo para ti e Hija! +\$$tip", "Support for you & Hija! +\$$tip", donation = tip)
            }
            else -> pushChat(
                randomAuthor(),
                "Qué buena vibra retro tiene tu setup.",
                "Love the retro vibe of your desk setup."
            )
        }
    }

    private fun pushChat(author: String, es: String, en: String, donation: Int = 0, warning: Boolean = false) {
        if (chatMessages.size >= 4) chatMessages.removeAt(0)
        chatMessages.add(
            LiveChatMessage(
                id = nextChatId++,
                author = author,
                textEs = es,
                textEn = en,
                isDonation = donation > 0,
                donationAmount = donation,
                isWarning = warning
            )
        )
    }

    private fun randomAuthor(): String {
        val names = arrayOf("vale_02", "diego_n", "michi_k", "rodrigo", "karen_l", "nocturno", "santi_v", "fer_mx")
        return names[rng.nextInt(names.size)]
    }

    fun formatClock(): String {
        val total = (23 * 60 + 45 + clockMinutes.toInt()) % (24 * 60)
        val hour24 = total / 60
        val min = total % 60
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return "%02d:%02d %s".format(hour12, min, amPm)
    }

    /** Relative angle (-PI..PI) from player 1's facing direction toward the nearest active wall shadow. */
    private fun shadowWarningDirectionP1(): Float {
        var bestDist = Float.MAX_VALUE
        var bestAngle = 0f
        for (s in shadows) {
            if (s.phase == ShadowPhase.INACTIVE || s.spotIndex !in HouseLayout.SHADOW_SPOTS.indices) continue
            val spot = HouseLayout.SHADOW_SPOTS[s.spotIndex]
            val dx = spot.x - player1.x
            val dz = spot.z - player1.z
            val d = dx * dx + dz * dz
            if (d < bestDist) {
                bestDist = d
                val targetYaw = atan2(dx.toDouble(), (-dz).toDouble()).toFloat()
                var diff = targetYaw - player1.yaw
                while (diff > PI) diff -= (2 * PI).toFloat()
                while (diff < -PI) diff += (2 * PI).toFloat()
                bestAngle = diff
            }
        }
        return if (bestDist == Float.MAX_VALUE) 0f else bestAngle
    }

    fun buildHudSnapshot(fps: Int, gamepadsConnected: Int): HudSnapshot {
        val activeShadows = shadows.filter { it.phase != ShadowPhase.INACTIVE && it.spotIndex in HouseLayout.SHADOW_SPOTS.indices }
        val nearHija = activeShadows.any { HouseLayout.SHADOW_SPOTS[it.spotIndex].isInHijaRoom }
        return HudSnapshot(
            nightNumber = nightNumber,
            clockDisplay = if (isTutorialMode) "11:55 PM" else formatClock(),
            isPastMidnight = pastMidnightTriggered,
            midnightBannerAlpha = midnightBannerAlpha,
            moneyEarned = nightMoney,
            moneyGoal = nightGoal,
            totalBankMoney = totalBankMoney,
            viewers = viewerCount,
            isStreaming = isStreaming,
            hypeBoostActive = hypeBoostTimer > 0f,
            viralEventActive = viralEventTimer > 0f,
            hijaCalm = hijaCalm,
            powerOn = powerOn,
            hallLightOn = hallLightOn,
            doorOpen = doorOpen,
            shadowsActiveCount = activeShadows.size,
            shadowsBanished = shadowsBanished,
            shadowWarningDirP1 = shadowWarningDirectionP1(),
            shadowNearHija = nearHija,
            flashlightOnP1 = player1.flashlightOn,
            flashlightOnP2 = player2.flashlightOn,
            flashlightBatteryP1 = player1.flashlightBattery,
            flashlightBatteryP2 = player2.flashlightBattery,
            shiningOnShadowP1 = shiningOnShadowP1,
            shiningOnShadowP2 = shiningOnShadowP2,
            interactTargetP1 = player1.interactTarget,
            interactTargetP2 = player2.interactTarget,
            coopMode = coopMode,
            tutorialStep = tutorialStep,
            chatMessages = chatMessages.toList(),
            eventAlertEs = eventAlertEs,
            eventAlertEn = eventAlertEn,
            eventAlertAlpha = eventAlertAlpha,
            fps = fps,
            gamepadsConnected = gamepadsConnected,
            autoSavePulse = autoSavePulse,
            horrorIntensity = horrorIntensity
        )
    }
}
