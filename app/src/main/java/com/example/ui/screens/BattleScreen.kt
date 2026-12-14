package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.BattleOutcome
import com.example.game.BattleUiState
import com.example.game.CampaignProgress
import com.example.game.EscortShip
import com.example.game.EscortStance
import com.example.game.MissionCatalog
import com.example.game.MountedWeapon
import com.example.game.WeaponType
import com.example.ui.components.DsHingeDivider
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroFrame
import com.example.ui.components.SegmentedPixelBar
import com.example.ui.components.WeaponPreviewIcon
import com.example.ui.components.buildMaterialCostText
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelMid
import com.example.ui.theme.PhosphorWhite
import com.example.ui.theme.SilverBright
import com.example.ui.theme.SpaceCharcoal
import com.example.ui.theme.SteelDim
import com.example.ui.theme.SteelMid
import com.example.ui.theme.VoidBlack
import kotlin.math.roundToInt

@Composable
fun BattleScreen(
    state: BattleUiState,
    campaign: CampaignProgress,
    onSelectSlot: (Int?) -> Unit,
    onSetSquadronStance: (EscortStance) -> Unit,
    onAssignStationaryAnchor: (Float, Float) -> Unit,
    onMountWeapon: (WeaponType) -> Unit,
    onRepairWeapon: () -> Unit,
    onCyclePriority: () -> Unit,
    onSalvageWeapon: () -> Unit,
    onStartAssault: () -> Unit,
    onTriggerBarrage: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleSpeed: () -> Unit,
    onToggleMute: () -> Unit,
    onRestartMission: () -> Unit,
    onNextMission: (Int) -> Unit,
    onOpenWorkshop: () -> Unit,
    onExitToHub: () -> Unit
) {
    BackHandler {
        if (state.outcome == BattleOutcome.ONGOING) {
            onTogglePause()
        } else {
            onExitToHub()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideLayout = maxWidth > maxHeight

            if (isWideLayout) {
                Column(modifier = Modifier.fillMaxSize()) {
                    BattleHudBar(
                        state = state,
                        isMuted = campaign.isMuted,
                        onToggleSpeed = onToggleSpeed,
                        onToggleMute = onToggleMute,
                        onTogglePause = onTogglePause
                    )
                    BattleAlertBanner(state = state)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BattleGridCanvas(
                            state = state,
                            onSelectSlot = onSelectSlot,
                            onAssignStationaryAnchor = onAssignStationaryAnchor,
                            modifier = Modifier
                                .weight(1.58f)
                                .fillMaxHeight()
                        )
                        CommandConsolePanel(
                            state = state,
                            campaign = campaign,
                            onSelectSlot = onSelectSlot,
                            onSetSquadronStance = onSetSquadronStance,
                            onMountWeapon = onMountWeapon,
                            onRepairWeapon = onRepairWeapon,
                            onCyclePriority = onCyclePriority,
                            onSalvageWeapon = onSalvageWeapon,
                            onStartAssault = onStartAssault,
                            onTriggerBarrage = onTriggerBarrage,
                            modifier = Modifier
                                .weight(1.04f)
                                .fillMaxHeight()
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    BattleHudBar(
                        state = state,
                        isMuted = campaign.isMuted,
                        onToggleSpeed = onToggleSpeed,
                        onToggleMute = onToggleMute,
                        onTogglePause = onTogglePause
                    )
                    BattleAlertBanner(state = state)
                    BattleGridCanvas(
                        state = state,
                        onSelectSlot = onSelectSlot,
                        onAssignStationaryAnchor = onAssignStationaryAnchor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.02f)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    DsHingeDivider(
                        label = "${state.galaxy.code} ${state.mission.code} [${state.galaxy.modifier.code}] // ${state.mothership.title}",
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    CommandConsolePanel(
                        state = state,
                        campaign = campaign,
                        onSelectSlot = onSelectSlot,
                        onSetSquadronStance = onSetSquadronStance,
                        onMountWeapon = onMountWeapon,
                        onRepairWeapon = onRepairWeapon,
                        onCyclePriority = onCyclePriority,
                        onSalvageWeapon = onSalvageWeapon,
                        onStartAssault = onStartAssault,
                        onTriggerBarrage = onTriggerBarrage,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Pause Modal
        if (state.isPaused && state.outcome == BattleOutcome.ONGOING) {
            val earnedLine = buildMaterialCostText(
                prefix = "EARNED SO FAR: ",
                metalAmount = state.earnedMetal,
                elecAmount = state.earnedElectronics,
                alienAmount = state.earnedAlienTech,
                separator = ", ",
                showPlusSign = true
            )
            val totalLine = buildMaterialCostText(
                prefix = "CURRENT INVENTORY: ",
                metalAmount = state.deployMetal,
                elecAmount = state.deployElectronics,
                alienAmount = state.bankedAlienTechAtStart + state.earnedAlienTech,
                separator = ", "
            )
            val pauseSubtitle = buildAnnotatedString {
                append("${state.galaxy.name} — ${state.mission.code} (${state.galaxy.modifier.name})\n")
                append("HULL: ${state.hullHp}/${state.maxHullHp} HP  |  GUNS: ${state.weapons.size}  |  CLEARED ${state.clearedHostiles}/${state.totalHostiles}\n")
                append(earnedLine)
                append("\n")
                append(totalLine)
            }
            RetroModalOverlay(
                title = "SYSTEM PAUSED",
                subtitle = pauseSubtitle,
                primaryButtonText = stringResource(R.string.action_resume),
                onPrimaryClick = onTogglePause,
                secondaryButtonText = stringResource(R.string.action_restart),
                onSecondaryClick = onRestartMission,
                tertiaryButtonText = "ABORT TO HUB",
                onTertiaryClick = onExitToHub
            )
        }

        // Victory / Defeat Debrief Modal
        if (state.outcome != BattleOutcome.ONGOING) {
            val isVictory = state.outcome == BattleOutcome.VICTORY
            val hasNext = state.mission.id < MissionCatalog.missions.size
            val clearedGalaxy = isVictory && state.mission.sectorIndex == state.mission.sectorsInGalaxy
            val nextMission = if (hasNext) MissionCatalog.byId(state.mission.id + 1) else null
            val nextGalaxy = nextMission?.let { MissionCatalog.galaxyById(it.galaxyId) }
            val savedMetal = if (isVictory) state.earnedMetal else (state.earnedMetal * 0.7f).roundToInt()
            val savedElec = if (isVictory) state.earnedElectronics else (state.earnedElectronics * 0.7f).roundToInt()
            val lootPart = buildMaterialCostText(
                prefix = if (isVictory) "EARNED THIS MISSION: " else "RECOVERED (70%): ",
                metalAmount = savedMetal,
                elecAmount = savedElec,
                alienAmount = state.earnedAlienTech,
                separator = ", ",
                showPlusSign = true
            )
            val newTotalPart = buildMaterialCostText(
                prefix = "INVENTORY BALANCE: ",
                metalAmount = state.deployMetal,
                elecAmount = state.deployElectronics,
                alienAmount = state.bankedAlienTechAtStart + state.earnedAlienTech,
                separator = ", "
            )
            val ngTag = if (state.ngPlusLevel > 0) " [NG+${state.ngPlusLevel}]" else ""
            val beatCampaign = isVictory && state.mission.id == MissionCatalog.missions.last().id
            val haulLine = buildAnnotatedString {
                append("${state.galaxy.name}  //  ${state.mission.code} ${state.mission.name}$ngTag\n")
                if (beatCampaign) {
                    append("CAMPAIGN CLEARED! NEW GAME+ UNLOCKED IN GALAXY MAP!\n")
                } else if (clearedGalaxy && nextGalaxy != null && nextGalaxy.id != state.galaxy.id) {
                    append("NEW GALAXY UNLOCKED: ${nextGalaxy.name} [${nextGalaxy.modifier.name}]\n")
                }
                if (isVictory) {
                    if (state.starsEarned == 3) {
                        append("RATING: FLAWLESS CLEAR (0 HULL DMG, 0 GUNS LOST)\n")
                    } else {
                        append("3★ REQUIRES FLAWLESS CLEAR (HULL DMG: ${state.hullDamageTaken} | GUNS LOST: ${state.weaponsLost})\n")
                    }
                }
                append(lootPart)
                append("\n")
                append(newTotalPart)
                append(
                    if (isVictory) {
                        "\nCARRIED FORWARD: HULL ${state.hullHp}/${state.maxHullHp} HP  |  ${state.weapons.size} GUNS  |  SCORE ${state.score}"
                    } else {
                        "\nBREACHED AT ${state.clearedHostiles}/${state.totalHostiles} CLEARED (${(state.threatProgress * 100f).roundToInt()}%) — HULL EMERGENCY-REBUILT (${state.weapons.size} GUNS KEPT)"
                    }
                )
            }

            RetroModalOverlay(
                title = when {
                    beatCampaign -> "CAMPAIGN CLEARED"
                    clearedGalaxy -> "GALAXY SECURED"
                    isVictory -> "SECTOR SECURED"
                    else -> "MOTHERSHIP LOST"
                },
                subtitle = haulLine,
                stars = if (isVictory) state.starsEarned else 0,
                showStars = isVictory,
                primaryButtonText = "STATION HUB (UPGRADE)",
                onPrimaryClick = onOpenWorkshop,
                secondaryButtonText = if (isVictory && hasNext) {
                    if (clearedGalaxy) "ENTER NEXT GALAXY" else stringResource(R.string.action_next_sector)
                } else {
                    stringResource(R.string.action_restart)
                },
                onSecondaryClick = {
                    if (isVictory && hasNext) onNextMission(state.mission.id + 1)
                    else onRestartMission()
                },
                tertiaryButtonText = "CAMPAIGN HUB",
                onTertiaryClick = onExitToHub
            )
        }
    }
}

@Composable
private fun BattleAlertBanner(state: BattleUiState) {
    when {
        state.placingStationaryForEscortId != null -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PhosphorWhite)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "TAP DEEP SPACE ON GRID TO SET FIGHTER PATROL ZONE",
                    style = MaterialTheme.typography.labelSmall,
                    color = VoidBlack
                )
            }
        }
        state.swarmAlertTimerSec > 0f -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PhosphorWhite)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "[SWARM ENCOUNTER] MASS DRONE SWARM INCOMING! BRACE ALL TURRETS!",
                    style = MaterialTheme.typography.labelMedium,
                    color = VoidBlack,
                    textAlign = TextAlign.Center
                )
            }
        }
        !state.hasAssaultStarted -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelElevated)
                    .border(1.dp, SilverBright)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PRE-BATTLE PREP — LOADOUT & HP CARRIED OVER. MOUNT/REPAIR/SWAP FREELY, THEN PRESS START WAVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = PhosphorWhite,
                    textAlign = TextAlign.Center
                )
                if (state.galaxy.modifier.code != "STD") {
                    Text(
                        text = "${state.galaxy.name} [${state.galaxy.modifier.name}]: ${state.galaxy.modifier.summary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverBright,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        state.alienAlertTimerSec > 0f -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PhosphorWhite)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "[XENO SIGNAL DETECTED] INTERCEPT FOR ALIEN TECH!",
                    style = MaterialTheme.typography.labelSmall,
                    color = VoidBlack
                )
            }
        }
    }
}

@Composable
private fun BattleHudBar(
    state: BattleUiState,
    isMuted: Boolean,
    onToggleSpeed: () -> Unit,
    onToggleMute: () -> Unit,
    onTogglePause: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PanelDark)
            .border(1.dp, SteelDim)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                val ngPrefix = if (state.ngPlusLevel > 0) "NG+${state.ngPlusLevel} " else ""
                val fundsLine = buildMaterialCostText(
                    prefix = "$ngPrefix${state.mission.code}[${state.galaxy.modifier.code}]  FUNDS: ",
                    metalAmount = state.deployMetal,
                    elecAmount = state.deployElectronics,
                    metalLabel = "Metal",
                    elecLabel = "Elec",
                    separator = "  "
                )
                Text(
                    text = fundsLine,
                    style = MaterialTheme.typography.labelLarge,
                    color = PhosphorWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val hudEarned = buildMaterialCostText(
                    prefix = "EARNED: ",
                    metalAmount = state.earnedMetal,
                    elecAmount = state.earnedElectronics,
                    alienAmount = state.earnedAlienTech,
                    metalLabel = "M",
                    elecLabel = "E",
                    alienLabel = "A",
                    separator = " ",
                    showPlusSign = true
                )
                val hudTotal = buildMaterialCostText(
                    prefix = "  |  INV: ",
                    metalAmount = state.deployMetal,
                    elecAmount = state.deployElectronics,
                    alienAmount = state.bankedAlienTechAtStart + state.earnedAlienTech,
                    metalLabel = "M",
                    elecLabel = "E",
                    alienLabel = "A",
                    separator = " "
                )
                Text(
                    text = buildAnnotatedString {
                        append(hudEarned)
                        append(hudTotal)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(modifier = Modifier.width(82.dp)) {
                Text(
                    text = "HULL ${state.hullHp}/${state.maxHullHp}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.hullHp <= 4) PhosphorWhite else SteelMid
                )
                Spacer(modifier = Modifier.height(2.dp))
                val hullSegMax = state.maxHullHp.coerceAtMost(14).coerceAtLeast(1)
                val hullSegVal = if (state.hullHp <= 0) {
                    0
                } else {
                    ((state.hullHp.toFloat() / state.maxHullHp.coerceAtLeast(1)) * hullSegMax)
                        .roundToInt()
                        .coerceIn(1, hullSegMax)
                }
                SegmentedPixelBar(
                    value = hullSegVal,
                    maxValue = hullSegMax,
                    segmentHeight = 6.dp,
                    filledColor = PhosphorWhite,
                    emptyColor = PanelElevated
                )
            }
            Column(modifier = Modifier.width(88.dp)) {
                Text(
                    text = "CLEAR ${state.clearedHostiles}/${state.totalHostiles}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                SegmentedPixelBar(
                    value = (state.threatProgress * 10f).roundToInt(),
                    maxValue = 10,
                    segmentHeight = 6.dp,
                    filledColor = SilverBright,
                    emptyColor = PanelElevated
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .background(if (state.gameSpeed == 2) PhosphorWhite else PanelMid)
                    .border(1.dp, SilverBright)
                    .clickable(onClick = onToggleSpeed)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .testTag("speed_toggle_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${state.gameSpeed}X",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (state.gameSpeed == 2) VoidBlack else PhosphorWhite
                )
            }
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .border(1.dp, SteelMid)
                    .background(PanelMid)
                    .testTag("battle_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute audio" else "Mute audio",
                    tint = PhosphorWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onTogglePause,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .border(1.dp, SilverBright)
                    .background(PanelMid)
                    .testTag("pause_button")
            ) {
                Icon(
                    imageVector = if (state.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (state.isPaused) "Resume game" else "Pause game",
                    tint = PhosphorWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CommandConsolePanel(
    state: BattleUiState,
    campaign: CampaignProgress,
    onSelectSlot: (Int?) -> Unit,
    onSetSquadronStance: (EscortStance) -> Unit,
    onMountWeapon: (WeaponType) -> Unit,
    onRepairWeapon: () -> Unit,
    onCyclePriority: () -> Unit,
    onSalvageWeapon: () -> Unit,
    onStartAssault: () -> Unit,
    onTriggerBarrage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedSlot = state.selectedSlotIndex
    val selectedWeapon = if (selectedSlot != null) {
        state.weapons.firstOrNull { it.slotIndex == selectedSlot }
    } else null

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Pre-battle Start Wave trigger OR live Radar Status + Ion Barrage
        if (!state.hasAssaultStarted) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(PanelDark)
                        .border(1.dp, SilverBright)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "READY TO ENGAGE",
                        style = MaterialTheme.typography.labelLarge,
                        color = PhosphorWhite
                    )
                    Text(
                        text = "GUNS: ${state.weapons.size}/${state.mothership.hardpoints.size}  |  UNLIMITED AMMO",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                RetroButton(
                    text = "START WAVE",
                    onClick = onStartAssault,
                    primary = true,
                    modifier = Modifier
                        .width(134.dp)
                        .testTag("start_assault_button"),
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = VoidBlack,
                            modifier = Modifier
                                .size(18.dp)
                                .padding(end = 2.dp)
                        )
                    }
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(PanelDark)
                        .border(1.dp, SteelMid)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (state.isScannerLull) "SCANNER LULL" else "HOSTILES: ${state.enemies.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.isScannerLull) SilverBright else PhosphorWhite
                    )
                    Text(
                        text = "${state.mothership.title}  |  GUNS:${state.weapons.size}/${state.mothership.hardpoints.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelMid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val barrageReady = state.barrageCharge >= 100
                RetroButton(
                    text = if (barrageReady) "BARRAGE!" else "ION ${state.barrageCharge}%",
                    onClick = onTriggerBarrage,
                    primary = barrageReady,
                    enabled = barrageReady,
                    modifier = Modifier
                        .width(114.dp)
                        .testTag("ion_barrage_button"),
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = if (barrageReady) VoidBlack else SteelDim,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(end = 2.dp)
                        )
                    }
                )
            }
        }

        // Fighter Hangar Bay Squadron Stance Console
        FighterBayControlStrip(
            fighters = state.escorts,
            squadronStance = state.squadronStance,
            onSetStance = onSetSquadronStance
        )

        // Contextual Hardpoint Mount Bay / Weapon Inspector
        if (selectedSlot == null) {
            RetroFrame(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = PanelDark,
                borderColor = SteelMid,
                contentPadding = 10.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "NO HARDPOINT SELECTED",
                        style = MaterialTheme.typography.titleMedium,
                        color = PhosphorWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap any hull hardpoint on your Mothership to mount weapons.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverBright,
                        textAlign = TextAlign.Center
                    )
                    val firstOpen = state.mothership.hardpoints.indices.firstOrNull { idx ->
                        state.weapons.none { it.slotIndex == idx }
                    }
                    if (firstOpen != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        RetroButton(
                            text = "SELECT OPEN HARDPOINT",
                            onClick = { onSelectSlot(firstOpen) },
                            primary = false,
                            modifier = Modifier.testTag("select_open_slot_button")
                        )
                    }
                }
            }
        } else if (selectedWeapon == null) {
            RetroFrame(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = SpaceCharcoal,
                borderColor = SteelMid,
                contentPadding = 8.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val fundsText = buildMaterialCostText(
                            prefix = "MOUNT FUNDS: ",
                            metalAmount = state.deployMetal,
                            elecAmount = state.deployElectronics,
                            metalLabel = "M",
                            elecLabel = "E",
                            separator = " / "
                        )
                        Text(
                            text = fundsText,
                            style = MaterialTheme.typography.labelLarge,
                            color = PhosphorWhite
                        )
                        Text(
                            text = "MAX 95% BASE LOOT",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverBright
                        )
                    }
                    val allWeapons = WeaponType.entries
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WeaponMountCard(allWeapons[0], state.deployMetal, state.deployElectronics, campaign, { onMountWeapon(allWeapons[0]) }, Modifier.weight(1f))
                        WeaponMountCard(allWeapons[1], state.deployMetal, state.deployElectronics, campaign, { onMountWeapon(allWeapons[1]) }, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WeaponMountCard(allWeapons[2], state.deployMetal, state.deployElectronics, campaign, { onMountWeapon(allWeapons[2]) }, Modifier.weight(1f))
                        WeaponMountCard(allWeapons[3], state.deployMetal, state.deployElectronics, campaign, { onMountWeapon(allWeapons[3]) }, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WeaponMountCard(allWeapons[4], state.deployMetal, state.deployElectronics, campaign, { onMountWeapon(allWeapons[4]) }, Modifier.weight(1f))
                        WeaponMountCard(allWeapons[5], state.deployMetal, state.deployElectronics, campaign, { onMountWeapon(allWeapons[5]) }, Modifier.weight(1f))
                    }
                }
            }
        } else {
            WeaponInspectorPanel(
                weapon = selectedWeapon,
                campaign = campaign,
                deployMetal = state.deployMetal,
                hasAssaultStarted = state.hasAssaultStarted,
                onRepair = onRepairWeapon,
                onCyclePriority = onCyclePriority,
                onSalvage = onSalvageWeapon
            )
        }
    }
}

@Composable
private fun FighterBayControlStrip(
    fighters: List<EscortShip>,
    squadronStance: EscortStance,
    onSetStance: (EscortStance) -> Unit
) {
    if (fighters.isEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PanelDark)
                .border(1.dp, SteelDim)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FIGHTER BAY: UNBUILT",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMid
            )
            Text(
                text = "BUILD HANGAR IN STATION HUB",
                style = MaterialTheme.typography.labelSmall,
                color = SilverBright
            )
        }
        return
    }

    val aliveCount = fighters.count { it.isAlive }
    RetroFrame(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = PanelDark,
        borderColor = SteelMid,
        contentPadding = 6.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FIGHTER BAY: $aliveCount/${fighters.size} AIRBORNE",
                    style = MaterialTheme.typography.labelMedium,
                    color = PhosphorWhite
                )
                RetroBadge(text = "ORDER: ${squadronStance.label}", inverted = false)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EscortStance.entries.forEach { st ->
                    val active = squadronStance == st
                    RetroButton(
                        text = st.code,
                        onClick = { onSetStance(st) },
                        primary = active,
                        contentPaddingHorizontal = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("escort_stance_${st.code.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun WeaponMountCard(
    type: WeaponType,
    deployMetal: Int,
    deployElectronics: Int,
    campaign: CampaignProgress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val affordable = deployMetal >= type.metalCost && deployElectronics >= type.electronicsCost
    val dmg = campaign.effectiveBaseDamage(type)
    val salvagePct = (campaign.effectiveSalvageMultiplier(type) * 100f).roundToInt()
    val cycleLabel = if (type.isContinuousHeat) {
        "Heat:${"%.1f".format(campaign.effectiveContinuousFireSec(type))}s"
    } else {
        "CD:${"%.1f".format(campaign.effectiveCooldownSec(type))}s"
    }

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .background(if (affordable) PanelMid else PanelDark)
            .border(1.5.dp, if (affordable) SilverBright else SteelDim)
            .clickable(enabled = affordable, onClick = onClick)
            .padding(6.dp)
            .testTag("mount_weapon_${type.code.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(VoidBlack)
                    .border(1.dp, if (affordable) SteelMid else SteelDim),
                contentAlignment = Alignment.Center
            ) {
                WeaponPreviewIcon(type = type, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = type.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (affordable) PhosphorWhite else SteelDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val costAnnotated = buildMaterialCostText(
                    metalAmount = type.metalCost,
                    elecAmount = type.electronicsCost,
                    metalLabel = "M",
                    elecLabel = "E",
                    separator = " "
                )
                Text(
                    text = costAnnotated,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (affordable) SilverBright else SteelDim,
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "Dmg:$dmg $cycleLabel ${salvagePct}%Loot",
            style = MaterialTheme.typography.labelSmall,
            color = if (affordable) SilverBright else SteelDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WeaponInspectorPanel(
    weapon: MountedWeapon,
    campaign: CampaignProgress,
    deployMetal: Int,
    hasAssaultStarted: Boolean,
    onRepair: () -> Unit,
    onCyclePriority: () -> Unit,
    onSalvage: () -> Unit
) {
    val repairCost = weapon.repairMetalCost
    val canRepair = repairCost != null && deployMetal >= repairCost
    val dmg = weapon.effectiveDamage(campaign)
    val salvagePct = (campaign.effectiveSalvageMultiplier(weapon.type) * 100f).roundToInt()
    val refundM = if (!hasAssaultStarted) weapon.prepRefundMetal else weapon.salvageMetalRefund
    val isFullPrepRefund = !hasAssaultStarted && weapon.hp >= weapon.maxHp

    val statusText = when {
        weapon.isOverheated -> "OVERHEAT ${"%.1f".format(weapon.cooldownTimerSec)}S"
        weapon.cooldownTimerSec > 0f -> "COOLDOWN ${"%.1f".format(weapon.cooldownTimerSec)}S"
        weapon.type.isContinuousHeat && weapon.maxHeatSec > 0f -> "HEAT ${(weapon.heatSec / weapon.maxHeatSec * 100f).roundToInt()}%"
        else -> "READY (INF AMMO)"
    }

    RetroFrame(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = PanelDark,
        borderColor = SilverBright,
        contentPadding = 10.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(VoidBlack)
                            .border(1.dp, SteelMid),
                        contentAlignment = Alignment.Center
                    ) {
                        WeaponPreviewIcon(type = weapon.type, modifier = Modifier.size(36.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = weapon.type.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = PhosphorWhite
                        )
                        Text(
                            text = "Armor:${weapon.hp}/${weapon.maxHp}  Dmg:$dmg  $statusText",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                RetroBadge(
                    text = if (isFullPrepRefund) "100% REFUND" else "${salvagePct}% LOOT",
                    inverted = isFullPrepRefund
                )
            }

            // Explicit clarification of what the Targeting Mode ("AIM") means!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VoidBlack)
                    .border(1.dp, SteelDim)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "TARGET MODE (${weapon.priority.label}): ${weapon.priority.explanation}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverBright
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RetroButton(
                    text = if (repairCost != null) "REPAIR (${repairCost}M)" else "ARMOR OK",
                    onClick = onRepair,
                    primary = canRepair,
                    enabled = canRepair,
                    contentPaddingHorizontal = 6.dp,
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("repair_weapon_button")
                )
                RetroButton(
                    text = "TARGET: ${weapon.priority.label}",
                    onClick = onCyclePriority,
                    primary = false,
                    contentPaddingHorizontal = 6.dp,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("cycle_priority_button")
                )
                RetroButton(
                    text = if (isFullPrepRefund) "REFUND 100%" else "SCRAP +${refundM}M",
                    onClick = onSalvage,
                    primary = false,
                    contentPaddingHorizontal = 6.dp,
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("salvage_weapon_button")
                )
            }
        }
    }
}

@Composable
private fun RetroModalOverlay(
    title: String,
    subtitle: androidx.compose.ui.text.AnnotatedString,
    stars: Int = 0,
    showStars: Boolean = false,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    secondaryButtonText: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    tertiaryButtonText: String? = null,
    onTertiaryClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.85f))
            .clickable(enabled = false, onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        RetroFrame(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(16.dp),
            backgroundColor = PanelDark,
            borderColor = PhosphorWhite,
            contentPadding = 18.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PhosphorWhite,
                    textAlign = TextAlign.Center
                )
                if (showStars) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = if (s <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = if (s <= stars) PhosphorWhite else SteelDim,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverBright,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                RetroButton(
                    text = primaryButtonText,
                    onClick = onPrimaryClick,
                    primary = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("modal_primary_button")
                )
                if (secondaryButtonText != null && onSecondaryClick != null) {
                    RetroButton(
                        text = secondaryButtonText,
                        onClick = onSecondaryClick,
                        primary = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("modal_secondary_button")
                    )
                }
                if (tertiaryButtonText != null && onTertiaryClick != null) {
                    RetroButton(
                        text = tertiaryButtonText,
                        onClick = onTertiaryClick,
                        primary = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("modal_tertiary_button")
                    )
                }
            }
        }
    }
}
