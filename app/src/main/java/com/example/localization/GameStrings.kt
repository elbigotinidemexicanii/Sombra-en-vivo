package com.example.localization

import com.example.data.AppLanguage
import com.example.model.InteractableType
import com.example.model.TutorialStep
import com.example.model.UpgradeType

data class LocalizedStrings(
    val appTitle: String,
    val appSubtitle: String,
    val offlineBadge: String,
    val continueGame: String,
    val newGame: String,
    val coopLocal: String,
    val tutorial: String,
    val upgrades: String,
    val settings: String,
    val back: String,
    val resume: String,
    val restartNight: String,
    val mainMenu: String,
    val pauseTitle: String,
    val liveTag: String,
    val offAirTag: String,
    val nightLabel: String,
    val hijaLabel: String,
    val powerOutLabel: String,
    val autoSaved: String,
    val midnightTitle: String,
    val midnightSub: String,
    val flashlightBtn: String,
    val interactBtn: String,
    val sprintBtn: String,
    val hypeBtn: String,
    val player1Label: String,
    val player2Label: String,
    val settingsTitle: String,
    val languageLabel: String,
    val perfModeLabel: String,
    val perfModeDesc: String,
    val jitterLabel: String,
    val scanlinesLabel: String,
    val musicVolLabel: String,
    val sfxVolLabel: String,
    val sensLabel: String,
    val invertYLabel: String,
    val gamepadLabel: String,
    val gamepadConnected: String,
    val gamepadNone: String,
    val clearSaveBtn: String,
    val clearSaveConfirm: String,
    val clearSaveCancel: String,
    val upgradesTitle: String,
    val bankLabel: String,
    val buyLabel: String,
    val maxedLabel: String,
    val levelLabel: String,
    val resultSurvivedTitle: String,
    val resultFailedTitle: String,
    val resultEarned: String,
    val resultGoal: String,
    val resultBonus: String,
    val resultShadows: String,
    val failHija: String,
    val failShadow: String,
    val nextNightBtn: String,
    val retryBtn: String,
    val finishTutorialBtn: String,
    val interactLabel: (InteractableType, Boolean, Boolean) -> String,
    val tutorialTitle: (TutorialStep) -> String,
    val tutorialBody: (TutorialStep) -> String,
    val upgradeName: (UpgradeType) -> String,
    val upgradeDesc: (UpgradeType) -> String
)

object GameStrings {
    private val spanish = LocalizedStrings(
        appTitle = "SOMBRA EN VIVO",
        appSubtitle = "TERU & HIJA · 12:00 AM",
        offlineBadge = "SIN CONEXIÓN · SIN ANUNCIOS",
        continueGame = "CONTINUAR",
        newGame = "NUEVA PARTIDA (1J)",
        coopLocal = "COOP LOCAL (2J)",
        tutorial = "TUTORIAL",
        upgrades = "MEJORAS",
        settings = "AJUSTES",
        back = "VOLVER",
        resume = "REANUDAR",
        restartNight = "REINICIAR NOCHE",
        mainMenu = "MENÚ PRINCIPAL",
        pauseTitle = "PAUSA",
        liveTag = "EN VIVO",
        offAirTag = "SIN SEÑAL",
        nightLabel = "NOCHE",
        hijaLabel = "HIJA",
        powerOutLabel = "APAGÓN",
        autoSaved = "GUARDADO",
        midnightTitle = "12:00 AM",
        midnightSub = "LA SOMBRA DESPIERTA",
        flashlightBtn = "LUZ",
        interactBtn = "USAR",
        sprintBtn = "CORRER",
        hypeBtn = "SALUDAR",
        player1Label = "J1 · TERU",
        player2Label = "J2 · AYUDANTE",
        settingsTitle = "AJUSTES",
        languageLabel = "IDIOMA",
        perfModeLabel = "MODO RENDIMIENTO 60 FPS",
        perfModeDesc = "Resolución retro optimizada para fluidez estable",
        jitterLabel = "TEMBLOR DE VÉRTICES PS1",
        scanlinesLabel = "LÍNEAS CRT / VHS",
        musicVolLabel = "MÚSICA / AMBIENTE",
        sfxVolLabel = "EFECTOS DE SONIDO",
        sensLabel = "SENSIBILIDAD CÁMARA",
        invertYLabel = "INVERTIR EJE Y",
        gamepadLabel = "MANDOS DETECTADOS",
        gamepadConnected = "Conectado(s)",
        gamepadNone = "Ninguno (táctil activo)",
        clearSaveBtn = "BORRAR GUARDADO LOCAL",
        clearSaveConfirm = "¿Borrar progreso?",
        clearSaveCancel = "CANCELAR",
        upgradesTitle = "MEJORAS DEL ESTUDIO",
        bankLabel = "DISPONIBLE",
        buyLabel = "COMPRAR",
        maxedLabel = "MÁXIMO",
        levelLabel = "NV",
        resultSurvivedTitle = "06:00 AM · AMANECIÓ",
        resultFailedTitle = "SEÑAL PERDIDA",
        resultEarned = "GANADO",
        resultGoal = "META",
        resultBonus = "BONO META",
        resultShadows = "SOMBRAS AHUYENTADAS",
        failHija = "Hija tuvo demasiado miedo en su cuarto.",
        failShadow = "La Sombra apagó la luz y alcanzó a Teru.",
        nextNightBtn = "SIGUIENTE NOCHE",
        retryBtn = "REINTENTAR",
        finishTutorialBtn = "JUGAR NOCHE 1",
        interactLabel = { type, isStreaming, doorOpen ->
            when (type) {
                InteractableType.PC_DESK -> if (isStreaming) "SALUDAR CHAT (+$)" else "TRANSMITIR EN VIVO"
                InteractableType.HIJA_BED -> "CALMAR A HIJA"
                InteractableType.BREAKER_BOX -> "RESTAURAR LUZ"
                InteractableType.HIJA_DOOR -> if (doorOpen) "CERRAR PUERTA" else "ABRIR PUERTA"
                InteractableType.HALL_SWITCH -> "INTERRUPTOR PASILLO"
                InteractableType.NONE -> ""
            }
        },
        tutorialTitle = { step ->
            when (step) {
                TutorialStep.MOVE_TO_DESK -> "1/5 · MOVERSE"
                TutorialStep.START_STREAM -> "2/5 · INICIAR EN VIVO"
                TutorialStep.BANISH_SHADOW -> "3/5 · LA SOMBRA"
                TutorialStep.COMFORT_HIJA -> "4/5 · CUIDAR A HIJA"
                TutorialStep.RESET_BREAKER -> "5/5 · CUADRO ELÉCTRICO"
                TutorialStep.COMPLETED -> "¡LISTA!"
                TutorialStep.NONE -> ""
            }
        },
        tutorialBody = { step ->
            when (step) {
                TutorialStep.MOVE_TO_DESK -> "Usa el joystick izquierdo para caminar y arrastra a la derecha para mirar. Acércate al escritorio de Teru."
                TutorialStep.START_STREAM -> "Pulsa USAR frente al monitor CRT para empezar el directo y ganar dinero."
                TutorialStep.BANISH_SHADOW -> "¡Una sombra apareció en la pared del pasillo! Apúntale con la LINTERNA hasta desvanecerla."
                TutorialStep.COMFORT_HIJA -> "Cruza el pasillo hasta el cuarto de Hija y pulsa USAR junto a su cama para calmarla."
                TutorialStep.RESET_BREAKER -> "Si hay apagón, activa el cuadro eléctrico en la pared del pasillo. ¡Ve y pruébalo!"
                TutorialStep.COMPLETED -> "Ya sabes sobrevivir después de las 12:00 AM. ¡Suerte, Teru!"
                TutorialStep.NONE -> ""
            }
        },
        upgradeName = { type ->
            when (type) {
                UpgradeType.RING_LIGHT -> "Aro de Luz Potente"
                UpgradeType.NIGHTLIGHT -> "Lámpara de Hija"
                UpgradeType.DUAL_MIC -> "Micrófono de Estudio"
                UpgradeType.DOOR_LATCH -> "Cerrojo Silencioso"
            }
        },
        upgradeDesc = { type ->
            when (type) {
                UpgradeType.RING_LIGHT -> "Tu linterna ahuyenta sombras en las paredes más rápido."
                UpgradeType.NIGHTLIGHT -> "Reduce el miedo de Hija cuando se acerca la oscuridad."
                UpgradeType.DUAL_MIC -> "Más donaciones por segundo durante el en vivo."
                UpgradeType.DOOR_LATCH -> "Frena las sombras si la puerta de Hija está cerrada."
            }
        }
    )

    private val english = LocalizedStrings(
        appTitle = "SHADOW LIVE",
        appSubtitle = "TERU & HIJA · 12:00 AM",
        offlineBadge = "OFFLINE · NO ADS",
        continueGame = "CONTINUE",
        newGame = "NEW GAME (1P)",
        coopLocal = "LOCAL CO-OP (2P)",
        tutorial = "TUTORIAL",
        upgrades = "UPGRADES",
        settings = "SETTINGS",
        back = "BACK",
        resume = "RESUME",
        restartNight = "RESTART NIGHT",
        mainMenu = "MAIN MENU",
        pauseTitle = "PAUSED",
        liveTag = "LIVE",
        offAirTag = "OFF AIR",
        nightLabel = "NIGHT",
        hijaLabel = "HIJA",
        powerOutLabel = "BLACKOUT",
        autoSaved = "SAVED",
        midnightTitle = "12:00 AM",
        midnightSub = "THE SHADOW AWAKENS",
        flashlightBtn = "LIGHT",
        interactBtn = "USE",
        sprintBtn = "RUN",
        hypeBtn = "WAVE",
        player1Label = "P1 · TERU",
        player2Label = "P2 · HELPER",
        settingsTitle = "SETTINGS",
        languageLabel = "LANGUAGE",
        perfModeLabel = "PERFORMANCE MODE 60 FPS",
        perfModeDesc = "Tuned retro render resolution for locked 60 FPS",
        jitterLabel = "PS1 VERTEX WOBBLE",
        scanlinesLabel = "CRT / VHS SCANLINES",
        musicVolLabel = "MUSIC / DRONE",
        sfxVolLabel = "SOUND EFFECTS",
        sensLabel = "LOOK SENSITIVITY",
        invertYLabel = "INVERT Y AXIS",
        gamepadLabel = "CONTROLLERS",
        gamepadConnected = "Connected",
        gamepadNone = "None (touch active)",
        clearSaveBtn = "CLEAR LOCAL SAVE",
        clearSaveConfirm = "Reset progress?",
        clearSaveCancel = "CANCEL",
        upgradesTitle = "STUDIO UPGRADES",
        bankLabel = "AVAILABLE",
        buyLabel = "BUY",
        maxedLabel = "MAXED",
        levelLabel = "LV",
        resultSurvivedTitle = "06:00 AM · DAWN",
        resultFailedTitle = "SIGNAL LOST",
        resultEarned = "EARNED",
        resultGoal = "GOAL",
        resultBonus = "GOAL BONUS",
        resultShadows = "SHADOWS BANISHED",
        failHija = "Hija became too frightened in her room.",
        failShadow = "The Shadow broke through during the blackout.",
        nextNightBtn = "NEXT NIGHT",
        retryBtn = "RETRY",
        finishTutorialBtn = "START NIGHT 1",
        interactLabel = { type, isStreaming, doorOpen ->
            when (type) {
                InteractableType.PC_DESK -> if (isStreaming) "BOOST STREAM (+$)" else "GO LIVE"
                InteractableType.HIJA_BED -> "COMFORT HIJA"
                InteractableType.BREAKER_BOX -> "RESTORE POWER"
                InteractableType.HIJA_DOOR -> if (doorOpen) "CLOSE DOOR" else "OPEN DOOR"
                InteractableType.HALL_SWITCH -> "HALL LIGHT"
                InteractableType.NONE -> ""
            }
        },
        tutorialTitle = { step ->
            when (step) {
                TutorialStep.MOVE_TO_DESK -> "1/5 · MOVE"
                TutorialStep.START_STREAM -> "2/5 · GO LIVE"
                TutorialStep.BANISH_SHADOW -> "3/5 · THE SHADOW"
                TutorialStep.COMFORT_HIJA -> "4/5 · CHECK HIJA"
                TutorialStep.RESET_BREAKER -> "5/5 · BREAKER BOX"
                TutorialStep.COMPLETED -> "READY!"
                TutorialStep.NONE -> ""
            }
        },
        tutorialBody = { step ->
            when (step) {
                TutorialStep.MOVE_TO_DESK -> "Use the left stick to walk and drag right side to look. Approach Teru's desktop PC."
                TutorialStep.START_STREAM -> "Tap USE in front of the CRT monitor to go live and earn money."
                TutorialStep.BANISH_SHADOW -> "A shadow crept onto the hallway wall! Shine your FLASHLIGHT directly on it to banish it."
                TutorialStep.COMFORT_HIJA -> "Walk down the hall into Hija's room and tap USE near her bed to calm her."
                TutorialStep.RESET_BREAKER -> "When the power drops, flip the breaker box on the hallway wall. Try it now!"
                TutorialStep.COMPLETED -> "You're ready to survive past 12:00 AM. Stay safe, Teru!"
                TutorialStep.NONE -> ""
            }
        },
        upgradeName = { type ->
            when (type) {
                UpgradeType.RING_LIGHT -> "Stronger Ring Light"
                UpgradeType.NIGHTLIGHT -> "Hija's Nightlight"
                UpgradeType.DUAL_MIC -> "Studio Microphone"
                UpgradeType.DOOR_LATCH -> "Quiet Door Latch"
            }
        },
        upgradeDesc = { type ->
            when (type) {
                UpgradeType.RING_LIGHT -> "Flashlight banishes wall shadows much faster."
                UpgradeType.NIGHTLIGHT -> "Slows Hija's fear drain when shadows lurk."
                UpgradeType.DUAL_MIC -> "Higher viewer donations per second on stream."
                UpgradeType.DOOR_LATCH -> "Slows shadows while Hija's door is closed."
            }
        }
    )

    fun of(language: AppLanguage): LocalizedStrings =
        if (language == AppLanguage.EN) english else spanish
}
