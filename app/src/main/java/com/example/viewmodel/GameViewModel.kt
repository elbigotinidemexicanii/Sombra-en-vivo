package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HorrorAudioEngine
import com.example.data.AppDatabase
import com.example.data.AppLanguage
import com.example.data.GameRepository
import com.example.data.GameSaveEntity
import com.example.data.GameSettings
import com.example.data.NightHistoryEntity
import com.example.game.GameSimulation
import com.example.model.AppScreen
import com.example.model.HudSnapshot
import com.example.model.NightResultState
import com.example.model.PlayerInput
import com.example.model.UpgradeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    val repository = GameRepository(application, db.gameSaveDao())
    val audioEngine = HorrorAudioEngine()

    private val _screen = MutableStateFlow(AppScreen.MENU)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _settings = MutableStateFlow(repository.loadSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _nightResult = MutableStateFlow(NightResultState())
    val nightResult: StateFlow<NightResultState> = _nightResult.asStateFlow()

    private val _connectedGamepads = MutableStateFlow(0)
    val connectedGamepads: StateFlow<Int> = _connectedGamepads.asStateFlow()

    val saveFlow: StateFlow<GameSaveEntity?> = repository.saveFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val historyFlow: StateFlow<List<NightHistoryEntity>> = repository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Track distinct gamepad deviceIds for 2P Local Co-op
    private val gamepadIds = ArrayList<Int>()
    private var lastFrameGamepadLook1X = 0f
    private var lastFrameGamepadLook1Y = 0f
    private var lastFrameGamepadLook2X = 0f
    private var lastFrameGamepadLook2Y = 0f

    val simulation = GameSimulation(
        onSoundEvent = { ev ->
            audioEngine.trigger(ev)
            when (ev) {
                GameSimulation.SoundEvent.MidnightChime,
                GameSimulation.SoundEvent.PowerOut,
                GameSimulation.SoundEvent.GameOver -> vibratePulse(120L)
                GameSimulation.SoundEvent.ShadowSpawn -> vibratePulse(60L)
                GameSimulation.SoundEvent.Donation -> vibratePulse(25L)
                else -> {}
            }
        },
        onAutoSaveRequest = { persistCurrentProgress() },
        onNightEnded = { result -> handleNightEnded(result) }
    )

    private var returnScreenFromSettings = AppScreen.MENU
    private var lastFps = 60

    init {
        applyAudioSettings(_settings.value)
        audioEngine.start()
        refreshGamepads()
        viewModelScope.launch(Dispatchers.IO) {
            val saved = repository.getSaveOnce()
            simulation.applySave(saved)
        }
    }

    override fun onCleared() {
        super.onCleared()
        persistCurrentProgress()
        audioEngine.stop()
    }

    fun onHostResume() {
        audioEngine.start()
        refreshGamepads()
        if (_screen.value == AppScreen.PLAYING) {
            simulation.isPaused = false
            audioEngine.inMenu = false
        }
    }

    fun onHostPause() {
        if (simulation.isRunning && !simulation.isTutorialMode) {
            persistCurrentProgress()
        }
        audioEngine.stop()
    }

    fun refreshGamepads() {
        val im = getApplication<Application>().getSystemService(Context.INPUT_SERVICE) as InputManager
        gamepadIds.clear()
        for (id in im.inputDeviceIds) {
            val dev = im.getInputDevice(id) ?: continue
            val src = dev.sources
            val isPad = ((src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) ||
                ((src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK)
            if (isPad && !dev.isVirtual) {
                gamepadIds.add(id)
            }
        }
        _connectedGamepads.value = gamepadIds.size
    }

    fun onGlFrameTick(dt: Float, fps: Int) {
        lastFps = fps
        // Feed continuous right-stick gamepad look deltas
        if (lastFrameGamepadLook1X != 0f || lastFrameGamepadLook1Y != 0f) {
            simulation.input1.lookDeltaX += lastFrameGamepadLook1X * dt * 280f
            simulation.input1.lookDeltaY += lastFrameGamepadLook1Y * dt * 240f
        }
        if (simulation.coopMode && (lastFrameGamepadLook2X != 0f || lastFrameGamepadLook2Y != 0f)) {
            simulation.input2.lookDeltaX += lastFrameGamepadLook2X * dt * 280f
            simulation.input2.lookDeltaY += lastFrameGamepadLook2Y * dt * 240f
        }

        val s = _settings.value
        simulation.step(dt, s.lookSensitivity, s.invertY) {
            _hud.value = simulation.buildHudSnapshot(lastFps, _connectedGamepads.value)
        }
        audioEngine.horrorIntensity = simulation.horrorIntensity
    }

    fun startContinueGame() {
        viewModelScope.launch {
            val save = repository.getSaveOnce()
            simulation.applySave(save)
            val resume = if (save.activeNightProgress) save else null
            simulation.startNewNight(save.currentNight, coop = save.savedCoopMode, tutorial = false, resumeSave = resume)
            audioEngine.inMenu = false
            _hud.value = simulation.buildHudSnapshot(lastFps, _connectedGamepads.value)
            _screen.value = AppScreen.PLAYING
        }
    }

    fun startNewGame(coop: Boolean) {
        viewModelScope.launch {
            val save = repository.getSaveOnce()
            simulation.applySave(save)
            simulation.startNewNight(night = 1, coop = coop, tutorial = false, resumeSave = null)
            audioEngine.inMenu = false
            _hud.value = simulation.buildHudSnapshot(lastFps, _connectedGamepads.value)
            _screen.value = AppScreen.PLAYING
            persistCurrentProgress()
        }
    }

    fun startTutorial() {
        simulation.startNewNight(night = 1, coop = false, tutorial = true, resumeSave = null)
        audioEngine.inMenu = false
        _hud.value = simulation.buildHudSnapshot(lastFps, _connectedGamepads.value)
        _screen.value = AppScreen.PLAYING
    }

    fun startNextNight() {
        val next = (_nightResult.value.nightNumber + if (_nightResult.value.survived) 1 else 0).coerceAtLeast(1)
        simulation.startNewNight(night = next, coop = simulation.coopMode, tutorial = false, resumeSave = null)
        audioEngine.inMenu = false
        _hud.value = simulation.buildHudSnapshot(lastFps, _connectedGamepads.value)
        _screen.value = AppScreen.PLAYING
        persistCurrentProgress()
    }

    fun restartCurrentNight() {
        simulation.startNewNight(
            night = simulation.nightNumber,
            coop = simulation.coopMode,
            tutorial = simulation.isTutorialMode,
            resumeSave = null
        )
        audioEngine.inMenu = false
        _hud.value = simulation.buildHudSnapshot(lastFps, _connectedGamepads.value)
        _screen.value = AppScreen.PLAYING
    }

    fun pauseGame() {
        if (_screen.value == AppScreen.PLAYING) {
            simulation.isPaused = true
            simulation.clearInputs()
            audioEngine.inMenu = true
            _screen.value = AppScreen.PAUSED
            if (!simulation.isTutorialMode) persistCurrentProgress()
        }
    }

    fun resumeGame() {
        if (_screen.value == AppScreen.PAUSED) {
            simulation.isPaused = false
            audioEngine.inMenu = false
            _screen.value = AppScreen.PLAYING
        }
    }

    fun goToMenu() {
        if (simulation.isRunning && !simulation.isTutorialMode) persistCurrentProgress()
        simulation.isRunning = false
        simulation.isPaused = false
        simulation.clearInputs()
        audioEngine.inMenu = true
        _screen.value = AppScreen.MENU
    }

    fun openUpgrades() {
        _screen.value = AppScreen.UPGRADES
    }

    fun openSettings() {
        returnScreenFromSettings = if (_screen.value == AppScreen.PAUSED) AppScreen.PAUSED else AppScreen.MENU
        _screen.value = AppScreen.SETTINGS
    }

    fun closeSettings() {
        _screen.value = returnScreenFromSettings
    }

    fun toggleLanguage() {
        val next = if (_settings.value.language == AppLanguage.ES) AppLanguage.EN else AppLanguage.ES
        updateSettings(_settings.value.copy(language = next))
    }

    fun updateSettings(newSettings: GameSettings) {
        _settings.value = newSettings
        repository.saveSettings(newSettings)
        applyAudioSettings(newSettings)
    }

    private fun applyAudioSettings(s: GameSettings) {
        audioEngine.musicVolume = s.musicVolume
        audioEngine.sfxVolume = s.sfxVolume
    }

    fun buyUpgrade(type: UpgradeType) {
        viewModelScope.launch(Dispatchers.IO) {
            val save = repository.getSaveOnce()
            val curLvl = when (type) {
                UpgradeType.RING_LIGHT -> save.ringLightLevel
                UpgradeType.NIGHTLIGHT -> save.nightlightLevel
                UpgradeType.DUAL_MIC -> save.microphoneLevel
                UpgradeType.DOOR_LATCH -> save.doorLatchLevel
            }
            if (curLvl >= type.maxLevel) return@launch
            val cost = type.costForNextLevel(curLvl)
            if (save.totalMoney < cost) return@launch

            val updated = when (type) {
                UpgradeType.RING_LIGHT -> save.copy(totalMoney = save.totalMoney - cost, ringLightLevel = curLvl + 1)
                UpgradeType.NIGHTLIGHT -> save.copy(totalMoney = save.totalMoney - cost, nightlightLevel = curLvl + 1)
                UpgradeType.DUAL_MIC -> save.copy(totalMoney = save.totalMoney - cost, microphoneLevel = curLvl + 1)
                UpgradeType.DOOR_LATCH -> save.copy(totalMoney = save.totalMoney - cost, doorLatchLevel = curLvl + 1)
            }
            repository.upsertSave(updated)
            simulation.applySave(updated)
            audioEngine.trigger(GameSimulation.SoundEvent.Donation)
        }
    }

    fun clearLocalSave() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetAllProgress()
            simulation.applySave(GameSaveEntity())
            simulation.isRunning = false
        }
    }

    private fun handleNightEnded(result: NightResultState) {
        audioEngine.inMenu = true
        _nightResult.value = result
        _screen.value = AppScreen.NIGHT_RESULT

        viewModelScope.launch(Dispatchers.IO) {
            val save = repository.getSaveOnce()
            val nextNight = if (result.survived) (result.nightNumber + 1) else result.nightNumber
            val updated = save.copy(
                currentNight = nextNight,
                highestNight = maxOf(save.highestNight, nextNight),
                totalMoney = simulation.totalBankMoney,
                lifetimeEarnings = save.lifetimeEarnings + result.earnedMoney + result.goalMetBonus,
                activeNightProgress = false,
                savedClockMinutes = 0f,
                savedNightMoney = 0,
                savedHijaCalm = 100f,
                savedPowerOn = true,
                savedCoopMode = simulation.coopMode
            )
            repository.upsertSave(updated)
            repository.recordHistory(
                nightNumber = result.nightNumber,
                earnedMoney = result.earnedMoney + result.goalMetBonus,
                shadowsBanished = result.shadowsBanished,
                survived = result.survived,
                coopMode = simulation.coopMode
            )
        }
    }

    private fun persistCurrentProgress() {
        if (simulation.isTutorialMode) return
        viewModelScope.launch(Dispatchers.IO) {
            val save = repository.getSaveOnce()
            val updated = save.copy(
                currentNight = simulation.nightNumber,
                highestNight = maxOf(save.highestNight, simulation.nightNumber),
                totalMoney = simulation.totalBankMoney,
                activeNightProgress = simulation.isRunning,
                savedClockMinutes = simulation.clockMinutes,
                savedNightMoney = simulation.nightMoney,
                savedHijaCalm = simulation.hijaCalm,
                savedPowerOn = simulation.powerOn,
                savedCoopMode = simulation.coopMode
            )
            repository.upsertSave(updated)
        }
    }

    // ---- Gamepad Input Routing (supports 1 or 2 controllers!) ----
    fun handleKeyEvent(event: KeyEvent): Boolean {
        val isPad = ((event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) ||
            ((event.source and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD) ||
            ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK)
        if (!isPad) return false

        val isDown = event.action == KeyEvent.ACTION_DOWN
        if (isDown && (event.keyCode == KeyEvent.KEYCODE_BUTTON_START || event.keyCode == KeyEvent.KEYCODE_BUTTON_SELECT)) {
            if (_screen.value == AppScreen.PLAYING) {
                pauseGame(); return true
            } else if (_screen.value == AppScreen.PAUSED) {
                resumeGame(); return true
            }
        }
        if (_screen.value != AppScreen.PLAYING) return false

        val targetInput = resolveGamepadInput(event.deviceId)
        return when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_X -> {
                if (isDown && event.repeatCount == 0) targetInput.interactPressedQueued = true
                targetInput.interactHeld = isDown
                true
            }
            KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_R2 -> {
                if (isDown && event.repeatCount == 0) targetInput.flashlightToggleQueued = true
                true
            }
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_L2 -> {
                targetInput.sprint = isDown
                true
            }
            KeyEvent.KEYCODE_DPAD_UP -> { targetInput.moveY = if (isDown) -1f else 0f; true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { targetInput.moveY = if (isDown) 1f else 0f; true }
            KeyEvent.KEYCODE_DPAD_LEFT -> { targetInput.moveX = if (isDown) -1f else 0f; true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { targetInput.moveX = if (isDown) 1f else 0f; true }
            else -> false
        }
    }

    fun handleMotionEvent(event: MotionEvent): Boolean {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK ||
            event.action != MotionEvent.ACTION_MOVE
        ) return false
        if (_screen.value != AppScreen.PLAYING) return false

        val targetIsP2 = isSecondGamepad(event.deviceId) && simulation.coopMode
        val input = if (targetIsP2) simulation.input2 else simulation.input1

        val lx = deadzone(event.getAxisValue(MotionEvent.AXIS_X))
        val ly = deadzone(event.getAxisValue(MotionEvent.AXIS_Y))
        val rx = deadzone(event.getAxisValue(MotionEvent.AXIS_Z))
        val ry = deadzone(event.getAxisValue(MotionEvent.AXIS_RZ))

        input.moveX = lx
        input.moveY = ly
        if (targetIsP2) {
            lastFrameGamepadLook2X = rx
            lastFrameGamepadLook2Y = ry
        } else {
            lastFrameGamepadLook1X = rx
            lastFrameGamepadLook1Y = ry
        }
        return true
    }

    private fun resolveGamepadInput(deviceId: Int): PlayerInput =
        if (simulation.coopMode && isSecondGamepad(deviceId)) simulation.input2 else simulation.input1

    private fun isSecondGamepad(deviceId: Int): Boolean {
        if (gamepadIds.isEmpty()) refreshGamepads()
        return gamepadIds.size >= 2 && gamepadIds.indexOf(deviceId) >= 1
    }

    private fun deadzone(v: Float): Float = if (kotlin.math.abs(v) < 0.14f) 0f else v

    private fun vibratePulse(ms: Long) {
        try {
            val ctx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Exception) {
        }
    }
}
