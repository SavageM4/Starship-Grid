package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.AlienModule
import com.example.game.CampaignProgress
import com.example.game.EnemyType
import com.example.game.GalaxyDefinition
import com.example.game.MissionCatalog
import com.example.game.MissionDefinition
import com.example.game.MothershipCatalog
import com.example.game.MothershipTierSpec
import com.example.game.WeaponType
import com.example.ui.components.DsHingeDivider
import com.example.ui.components.EnemyPreviewIcon
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroFrame
import com.example.ui.components.SalvageCurrencyStrip
import com.example.ui.components.ScanlineOverlay
import com.example.ui.components.ShipRenderer
import com.example.ui.components.WeaponPreviewIcon
import com.example.ui.components.buildMaterialCostText
import com.example.ui.theme.AlienTechBlue
import com.example.ui.theme.ElectronicsYellow
import com.example.ui.theme.GridLine
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelMid
import com.example.ui.theme.PhosphorWhite
import com.example.ui.theme.ScrapMetalGray
import com.example.ui.theme.SilverBright
import com.example.ui.theme.SpaceCharcoal
import com.example.ui.theme.SteelDim
import com.example.ui.theme.SteelMid
import com.example.ui.theme.VoidBlack
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TitleScreen(
    campaign: CampaignProgress,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onLaunchMission: () -> Unit,
    onOpenStationHub: () -> Unit,
    onOpenCodex: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "title_anim")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    var bgTimeSec by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val frameDt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    bgTimeSec += frameDt
                }
                lastNs = nowNs
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Post-apocalyptic drifting wreckage & ash starfield (seamless continuous drift)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 12
            val stepX = size.width / cols
            for (i in 0 until 44) {
                val seedX = ((i * 73 + 19) % 100) / 100f
                val seedY = ((i * 41 + 7) % 100) / 100f
                val speed = if (i % 3 == 0) 0.068f else 0.034f
                val yPos = (((seedY + bgTimeSec * speed) % 1f + 1f) % 1f) * size.height
                val xPos = seedX * size.width
                val pxSize = if (i % 5 == 0) 2.5.dp.toPx() else 1.5.dp.toPx()
                val shade = if (i % 4 == 0) SilverBright.copy(alpha = 0.7f) else SteelDim
                drawRect(shade, Offset(xPos, yPos), Size(pxSize, pxSize))
            }
            for (c in 0..cols) {
                val x = c * stepX
                drawLine(GridLine.copy(alpha = 0.4f), Offset(x, 0f), Offset(x, size.height), 1f)
            }
            // Drifting salvage wreckage silhouettes (seamless off-screen wrap)
            val span = 1.24f
            val wx1 = ((((0.18f + 0.12f + bgTimeSec * 0.022f) % span) + span) % span - 0.12f) * size.width
            val wx2 = ((((0.76f + 0.12f - bgTimeSec * 0.016f) % span) + span) % span - 0.12f) * size.width
            with(ShipRenderer) {
                drawWreckageDebris(
                    center = Offset(wx1, size.height * 0.16f),
                    radius = 18.dp.toPx(),
                    large = true,
                    rotationDeg = bgTimeSec * 8f
                )
                drawWreckageDebris(
                    center = Offset(wx2, size.height * 0.74f),
                    radius = 13.dp.toPx(),
                    large = false,
                    rotationDeg = 75f - bgTimeSec * 7f
                )
            }
        }

        ScanlineOverlay(alpha = 0.06f)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            val isLandscape = maxWidth > maxHeight
            val isTablet = maxWidth >= 840.dp && maxHeight >= 520.dp
            val shipCanvasMaxWidth = when {
                isTablet -> 300.dp
                isLandscape -> 184.dp
                else -> 240.dp
            }
            val buttonMinHeight = if (isTablet) 58.dp else 48.dp

            val topStatusBar: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .widthIn(max = 960.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RetroBadge(
                        text = if (campaign.newGamePlusLevel > 0) {
                            "SALVAGE-OS // NG+${campaign.newGamePlusLevel}"
                        } else {
                            "SALVAGE-OS // CRT-BW"
                        }
                    )
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(1.dp, SteelMid)
                            .background(PanelDark)
                            .testTag("mute_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Unmute retro audio" else "Mute retro audio",
                            tint = PhosphorWhite
                        )
                    }
                }
            }

            val heroShowcase: @Composable (Modifier) -> Unit = { mod ->
                RetroFrame(
                    modifier = mod,
                    backgroundColor = SpaceCharcoal,
                    borderColor = SilverBright,
                    contentPadding = if (isTablet) 18.dp else 12.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ARK-01 // ADRIFT",
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelMid
                            )
                            Text(
                                text = "SCAVENGERS NEAR",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhosphorWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(if (isTablet) 10.dp else 6.dp))

                        Canvas(
                            modifier = Modifier
                                .widthIn(max = shipCanvasMaxWidth)
                                .fillMaxWidth(0.84f)
                                .aspectRatio(15f / 10f)
                        ) {
                            val showcaseShip = MothershipCatalog.tier(2)
                            val zoom = 1.45f
                            val cw = (size.width / showcaseShip.cols) * zoom
                            val ch = (size.height / showcaseShip.rows) * zoom
                            val cx = size.width / 2f
                            val cy = size.height / 2f

                            drawCircle(
                                color = GridLine,
                                radius = cw * 3.8f,
                                center = Offset(cx, cy),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 1.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                                )
                            )

                            with(ShipRenderer) {
                                drawMothership(
                                    spec = showcaseShip,
                                    thrusterPulse = pulse,
                                    corePulse = pulse,
                                    focusZoom = zoom
                                )
                                val modR = cw * 0.35f
                                val showcaseWeapons = mapOf(
                                    0 to (WeaponType.GATLING_GUN to -35f),
                                    1 to (WeaponType.MINE_LAUNCHER to -145f),
                                    4 to (WeaponType.PULSE_TURRET to 35f),
                                    5 to (WeaponType.STASIS_TURRET to 145f),
                                    8 to (WeaponType.RAIL_CANNON to 90f)
                                )
                                showcaseShip.hardpoints.forEachIndexed { idx, hp ->
                                    val center = hardpointPixelCenter(hp, showcaseShip, size, focusZoom = zoom)
                                    val wSpec = showcaseWeapons[idx]
                                    if (wSpec != null) {
                                        drawWeaponModule(
                                            type = wSpec.first,
                                            center = center,
                                            radius = modR,
                                            angleDeg = wSpec.second,
                                            isSelected = false,
                                            pulse = pulse,
                                            showStatusBar = false
                                        )
                                    } else {
                                        drawHardpointModule(
                                            center = center,
                                            radius = modR,
                                            isSelected = false,
                                            pulse = pulse
                                        )
                                    }
                                }

                                val orbitAngle = bgTimeSec * 0.42f
                                val sx = cx + cos(orbitAngle) * (cw * 3.8f)
                                val sy = cy + sin(orbitAngle) * (ch * 3.0f)
                                val headingDeg = Math.toDegrees(orbitAngle.toDouble()).toFloat() + 180f
                                val escortFlicker = (0.5f + 0.35f * sin(bgTimeSec * 36f) + 0.15f * sin(bgTimeSec * 61f)).coerceIn(0f, 1f)
                                drawEscortShip(
                                    center = Offset(sx, sy),
                                    radius = cw * 0.36f,
                                    angleDeg = headingDeg,
                                    isSelected = false,
                                    thrusterFlicker = escortFlicker
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isTablet) 12.dp else 8.dp))
                        Text(
                            text = "STARSHIP GRID",
                            style = MaterialTheme.typography.displayLarge,
                            color = PhosphorWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "SCAVENGE WRECKAGE // CRAFT WEAPONS // HOLD THE DARK",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverBright,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            val commandConsolePanel: @Composable (Modifier) -> Unit = { mod ->
                RetroFrame(
                    modifier = mod,
                    backgroundColor = PanelDark,
                    borderColor = SteelMid,
                    contentPadding = if (isTablet) 18.dp else 12.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DsHingeDivider(label = "COMMAND CONSOLE")

                        val homeInventory = buildMaterialCostText(
                            prefix = "INVENTORY: ",
                            metalAmount = campaign.scrapMetal,
                            elecAmount = campaign.scrapElectronics,
                            alienAmount = campaign.alienTech,
                            metalLabel = "Metal",
                            elecLabel = "Elec",
                            alienLabel = "Alien",
                            separator = "  |  "
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(VoidBlack)
                                .border(1.dp, SteelDim)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = homeInventory,
                                style = MaterialTheme.typography.labelSmall,
                                color = SilverBright,
                                textAlign = TextAlign.Center
                            )
                        }

                        RetroButton(
                            text = stringResource(R.string.action_launch),
                            onClick = onLaunchMission,
                            primary = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = buttonMinHeight)
                                .testTag("launch_mission_button"),
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = VoidBlack,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                        )

                        RetroButton(
                            text = stringResource(R.string.action_station_hub),
                            onClick = onOpenStationHub,
                            primary = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = buttonMinHeight)
                                .testTag("title_station_hub_button"),
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Filled.Build,
                                    contentDescription = null,
                                    tint = PhosphorWhite,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(end = 6.dp)
                                )
                            }
                        )

                        RetroButton(
                            text = stringResource(R.string.action_codex),
                            onClick = onOpenCodex,
                            primary = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = buttonMinHeight)
                                .testTag("open_codex_button")
                        )

                        Text(
                            text = "UPGRADE SHIP & WEAPONS IN STATION HUB BEFORE LAUNCH",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelMid,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                topStatusBar()

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLandscape) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 960.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (isTablet) 24.dp else 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            heroShowcase(Modifier.weight(1.18f))
                            commandConsolePanel(
                                Modifier
                                    .weight(0.92f)
                                    .widthIn(max = 400.dp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isTablet) 20.dp else 14.dp)
                        ) {
                            heroShowcase(Modifier.fillMaxWidth())
                            commandConsolePanel(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CampaignHubScreen(
    campaign: CampaignProgress,
    onSelectMission: (Int) -> Unit,
    onOpenWorkshop: () -> Unit,
    onStartNewGamePlus: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val ship = MothershipCatalog.tier(campaign.mothershipTier)
    val initialGalaxyId = MissionCatalog.byId(campaign.highestUnlockedMission).galaxyId
    var selectedGalaxyId by remember(initialGalaxyId) { mutableIntStateOf(initialGalaxyId) }
    val selectedGalaxy = MissionCatalog.galaxyById(selectedGalaxyId)
    val galaxyMissions = MissionCatalog.missionsInGalaxy(selectedGalaxyId)
    val clearedInGalaxy = galaxyMissions.count { (campaign.starsByMission[it.id] ?: 0) > 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PanelDark)
                .border(1.dp, SteelDim)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.dp, SteelMid)
                        .background(PanelMid)
                        .testTag("hub_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to title",
                        tint = PhosphorWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (campaign.newGamePlusLevel > 0) "GALAXY MAP  [NG+${campaign.newGamePlusLevel}]" else "GALAXY MAP",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PhosphorWhite
                    )
                    Text(
                        text = "${ship.title}  |  KILLS: ${campaign.totalKills}  |  STARS: ${campaign.totalStarsEarned}/${campaign.maxPossibleStars} ★",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            RetroBadge(text = "HULL: ${campaign.effectiveCurrentHullHp()}/${campaign.maxMothershipHullHp()}", inverted = true)
        }

        SalvageCurrencyStrip(
            metal = campaign.scrapMetal,
            electronics = campaign.scrapElectronics,
            alienTech = campaign.alienTech,
            title = "YOUR INVENTORY (SPEND IN STATION HUB)"
        )

        // Prominent Station Hub CTA
        Box(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            RetroButton(
                text = "STATION HUB — UPGRADE SHIP, WEAPONS & ESCORTS",
                onClick = onOpenWorkshop,
                primary = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_workshop_button"),
                leadingContent = {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = null,
                        tint = VoidBlack,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(end = 6.dp)
                    )
                }
            )
        }

        // Galaxy Selector Strip (Main Levels)
        LazyRow(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MissionCatalog.galaxies, key = { it.id }) { galaxy ->
                val gMissions = MissionCatalog.missionsInGalaxy(galaxy.id)
                val firstId = gMissions.firstOrNull()?.id ?: Int.MAX_VALUE
                val galaxyUnlocked = firstId <= campaign.highestUnlockedMission
                val starsEarned = gMissions.sumOf { campaign.starsByMission[it.id] ?: 0 }
                val starsMax = gMissions.size * 3
                GalaxyTabCard(
                    galaxy = galaxy,
                    sectorCount = gMissions.size,
                    starsEarned = starsEarned,
                    starsMax = starsMax,
                    unlocked = galaxyUnlocked,
                    selected = galaxy.id == selectedGalaxyId,
                    onClick = { selectedGalaxyId = galaxy.id }
                )
            }
        }

        // Selected Galaxy Intel & Environmental Modifier Banner
        Box(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp, vertical = 5.dp)
        ) {
            RetroFrame(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = SpaceCharcoal,
                borderColor = SilverBright,
                contentPadding = 10.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedGalaxy.code} // ${selectedGalaxy.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = PhosphorWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        RetroBadge(
                            text = "SECTORS $clearedInGalaxy/${galaxyMissions.size}",
                            inverted = clearedInGalaxy == galaxyMissions.size && galaxyMissions.isNotEmpty()
                        )
                    }
                    Text(
                        text = selectedGalaxy.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverBright
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(VoidBlack)
                            .border(1.dp, SteelMid)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "MODIFIER [${selectedGalaxy.modifier.name}]: ${selectedGalaxy.modifier.summary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PhosphorWhite
                        )
                    }
                }
            }
        }

        // Sub-Level Sectors within Selected Galaxy
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (campaign.isNewGamePlusUnlocked) {
                item(key = "ng_plus_banner") {
                    RetroFrame(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = PanelDark,
                        borderColor = PhosphorWhite,
                        contentPadding = 10.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "NEW GAME+ PROTOCOL UNLOCKED",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PhosphorWhite
                                )
                                RetroBadge(
                                    text = "ACTIVE: NG+${campaign.newGamePlusLevel}",
                                    inverted = true
                                )
                            }
                            Text(
                                text = "Keep ALL ship upgrades, weapons, funds, kills & stars and repair your fleet to 100%, then restart from G1-1 against stronger NG+${campaign.newGamePlusLevel + 1} waves to chase 3★ Flawless clears.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverBright
                            )
                            RetroButton(
                                text = "LAUNCH NEW GAME+ (NG+${campaign.newGamePlusLevel + 1})",
                                onClick = {
                                    selectedGalaxyId = 1
                                    onStartNewGamePlus()
                                },
                                primary = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("launch_ng_plus_button")
                            )
                        }
                    }
                }
            }

            items(galaxyMissions, key = { it.id }) { mission ->
                val unlocked = mission.id <= campaign.highestUnlockedMission
                val stars = campaign.starsByMission[mission.id] ?: 0
                val bestScore = campaign.bestScoreByMission[mission.id] ?: 0
                MissionCard(
                    mission = mission,
                    mothership = ship,
                    ngPlusLevel = campaign.newGamePlusLevel,
                    unlocked = unlocked,
                    stars = stars,
                    bestScore = bestScore,
                    onClick = { if (unlocked) onSelectMission(mission.id) }
                )
            }
        }
    }
}

@Composable
private fun GalaxyTabCard(
    galaxy: GalaxyDefinition,
    sectorCount: Int,
    starsEarned: Int,
    starsMax: Int,
    unlocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        selected -> PhosphorWhite
        unlocked -> PanelDark
        else -> SpaceCharcoal
    }
    val border = when {
        selected -> PhosphorWhite
        unlocked -> SilverBright
        else -> SteelDim
    }
    val titleColor = when {
        selected -> VoidBlack
        unlocked -> PhosphorWhite
        else -> SteelMid
    }
    val subColor = when {
        selected -> VoidBlack.copy(alpha = 0.8f)
        unlocked -> SilverBright
        else -> SteelDim
    }

    Column(
        modifier = Modifier
            .width(156.dp)
            .minimumInteractiveComponentSize()
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, border)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("galaxy_tab_${galaxy.id}"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${galaxy.code} [${galaxy.modifier.code}]",
                style = MaterialTheme.typography.labelSmall,
                color = subColor
            )
            if (!unlocked) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked galaxy",
                    tint = subColor,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Text(
            text = galaxy.name,
            style = MaterialTheme.typography.labelLarge,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$sectorCount SECTORS  •  $starsEarned/$starsMax ★",
            style = MaterialTheme.typography.labelSmall,
            color = subColor,
            maxLines = 1
        )
    }
}

@Composable
private fun MissionCard(
    mission: MissionDefinition,
    mothership: MothershipTierSpec,
    ngPlusLevel: Int,
    unlocked: Boolean,
    stars: Int,
    bestScore: Int,
    onClick: () -> Unit
) {
    val hpScale = mission.enemyHpScale(ngPlusLevel)
    RetroFrame(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("mission_card_${mission.id}"),
        backgroundColor = if (unlocked) PanelDark else SpaceCharcoal,
        borderColor = if (unlocked) SilverBright else SteelDim,
        cornerColor = if (unlocked) PhosphorWhite else SteelDim,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live Mothership Hull Tier schematic preview
            Box(
                modifier = Modifier
                    .size(width = 106.dp, height = 76.dp)
                    .background(VoidBlack)
                    .border(1.dp, if (unlocked) SteelMid else GridLine)
                    .padding(6.dp)
            ) {
                MothershipMiniRadar(mothership = mothership, unlocked = unlocked)
                if (!unlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(VoidBlack.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked mission",
                            tint = SteelMid,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${mission.code}  •  SECTOR ${mission.sectorIndex}/${mission.sectorsInGalaxy}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (unlocked) SilverBright else SteelDim
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (mission.swarmChance > 0f) {
                            RetroBadge(
                                text = "SWARM RISK",
                                inverted = unlocked
                            )
                        }
                        RetroBadge(
                            text = if (hpScale > 1.05f) "HP x${"%.1f".format(hpScale)}" else "THREAT: ${mission.dangerLabel}",
                            inverted = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = mission.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (unlocked) PhosphorWhite else SteelMid
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (unlocked) {
                        mission.subtitle
                    } else {
                        val prev = MissionCatalog.byId(mission.id - 1)
                        "SECURE ${prev.code} ${prev.name} TO UNLOCK"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelMid
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = if (s <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = if (s <= stars) PhosphorWhite else SteelDim,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    val bonusText = buildMaterialCostText(
                        prefix = "BONUS: ",
                        metalAmount = mission.effectiveBonusMetal(ngPlusLevel),
                        elecAmount = mission.effectiveBonusElectronics(ngPlusLevel),
                        metalLabel = "M",
                        elecLabel = "E",
                        separator = ", ",
                        showPlusSign = true
                    )
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            append(bonusText)
                            append("  |  BEST: $bestScore")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverBright
                    )
                }
            }
        }
    }
}

@Composable
private fun MothershipMiniRadar(mothership: MothershipTierSpec, unlocked: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        with(ShipRenderer) {
            val zoom = 1.42f
            drawMothership(
                spec = mothership,
                thrusterPulse = if (unlocked) 0.6f else 0f,
                corePulse = if (unlocked) 0.7f else 0f,
                focusZoom = zoom
            )
            val cw = (size.width / mothership.cols) * zoom
            val modR = cw * 0.34f
            for (hp in mothership.hardpoints) {
                drawHardpointModule(
                    center = hardpointPixelCenter(hp, mothership, size, focusZoom = zoom),
                    radius = modR,
                    isSelected = false,
                    pulse = 0f
                )
            }
        }
    }
}

@Composable
fun CodexScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PanelDark)
                .border(1.dp, SteelDim)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .border(1.dp, SteelMid)
                    .background(PanelMid)
                    .testTag("codex_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to title",
                    tint = PhosphorWhite
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "SALVAGE CODEX",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PhosphorWhite
                )
                Text(
                    text = "ARSENAL, HOSTILE PATTERNS & XENO TECH",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMid
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RetroButton(
                text = "WEAPONS (6)",
                onClick = { tab = 0 },
                primary = tab == 0,
                contentPaddingHorizontal = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("codex_tab_weapons")
            )
            RetroButton(
                text = "HOSTILES (5)",
                onClick = { tab = 1 },
                primary = tab == 1,
                contentPaddingHorizontal = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("codex_tab_enemies")
            )
            RetroButton(
                text = "XENO (4)",
                onClick = { tab = 2 },
                primary = tab == 2,
                contentPaddingHorizontal = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("codex_tab_xeno")
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                0 -> {
                    items(WeaponType.entries) { w ->
                        RetroFrame(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = PanelDark,
                            borderColor = SteelMid,
                            contentPadding = 12.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .background(VoidBlack)
                                        .border(1.dp, SteelDim),
                                    contentAlignment = Alignment.Center
                                ) {
                                    WeaponPreviewIcon(type = w, modifier = Modifier.size(48.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = w.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PhosphorWhite
                                        )
                                        RetroBadge(text = w.weaponClass.label, inverted = true)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = w.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SilverBright
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val costPart = buildMaterialCostText(
                                        prefix = "Cost: ",
                                        metalAmount = w.metalCost,
                                        elecAmount = w.electronicsCost,
                                        metalLabel = "Metal",
                                        elecLabel = "Elec",
                                        separator = ", "
                                    )
                                    val cycleStr = if (w.isContinuousHeat) {
                                        "Heat Limit: ${w.maxContinuousFireSec}s / CD ${w.cooldownSec}s"
                                    } else {
                                        "CD: ${w.cooldownSec}s"
                                    }
                                    Text(
                                        text = androidx.compose.ui.text.buildAnnotatedString {
                                            append(costPart)
                                            append(" | Dmg: ${w.baseDamage} | $cycleStr | Loot: ${(w.salvageIntegrity * 100).roundToInt()}%")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelMid
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    items(EnemyType.entries) { enemy ->
                        RetroFrame(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = PanelDark,
                            borderColor = SteelMid,
                            contentPadding = 12.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .background(VoidBlack)
                                        .border(1.dp, SteelDim),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EnemyPreviewIcon(type = enemy, modifier = Modifier.size(48.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = enemy.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PhosphorWhite
                                        )
                                        RetroBadge(text = enemy.attackStyle.label)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = enemy.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SilverBright
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val dropText = buildMaterialCostText(
                                        prefix = "Hull HP: ${enemy.maxHp} | Shield: ${enemy.maxShield} | Drops: ",
                                        metalAmount = enemy.metalDrop,
                                        elecAmount = enemy.electronicsDrop,
                                        alienAmount = if (enemy.alienTechChance >= 1f) 1 else null,
                                        metalLabel = "Metal",
                                        elecLabel = "Elec",
                                        alienLabel = "Alien Tech",
                                        separator = ", "
                                    )
                                    Text(
                                        text = dropText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelMid
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    items(AlienModule.entries) { mod ->
                        RetroFrame(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = PanelDark,
                            borderColor = SteelMid,
                            contentPadding = 12.dp
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${mod.displayName} [${mod.code}]",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PhosphorWhite
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        RetroBadge(
                                            text = "${mod.alienTechCost} ALIEN",
                                            accentColor = AlienTechBlue
                                        )
                                        RetroBadge(
                                            text = "${mod.electronicsCost} ELEC",
                                            accentColor = ElectronicsYellow
                                        )
                                    }
                                }
                                Text(
                                    text = "EFFECT: ${mod.bonusSummary}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverBright
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
