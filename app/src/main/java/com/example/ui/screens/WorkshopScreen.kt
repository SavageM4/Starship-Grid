package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.AlienModule
import com.example.game.CampaignProgress
import com.example.game.EquippedWeaponSlot
import com.example.game.EscortStance
import com.example.game.MothershipCatalog
import com.example.game.UpgradeGate
import com.example.game.WeaponType
import com.example.ui.components.EscortPreviewIcon
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroButton
import com.example.ui.components.RetroFrame
import com.example.ui.components.SalvageCurrencyStrip
import com.example.ui.components.SegmentedPixelBar
import com.example.ui.components.ShipRenderer
import com.example.ui.components.WeaponPreviewIcon
import com.example.ui.components.buildMaterialCostText
import com.example.ui.theme.GridLine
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
fun WorkshopScreen(
    campaign: CampaignProgress,
    onCraftHullExpansion: () -> Unit,
    onCraftHullDefense: () -> Unit,
    onCraftEscortShip: () -> Unit,
    onCraftEscortDefense: () -> Unit,
    onCraftEscortAmmo: () -> Unit,
    onCraftWeaponAttribute: (WeaponType, String) -> Unit,
    onCraftAlienModule: (AlienModule) -> Unit,
    onRepairMothership: () -> Unit,
    onRepairWeapon: (Int) -> Unit,
    onRepairAll: () -> Unit,
    onCycleWeaponPriority: (Int) -> Unit,
    onScrapWeapon: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tierSpec = MothershipCatalog.tier(campaign.mothershipTier)
    val curHull = campaign.effectiveCurrentHullHp()
    val maxHull = campaign.maxMothershipHullHp()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Header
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
                    .testTag("workshop_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to campaign hub",
                    tint = PhosphorWhite
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "STATION HUB",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PhosphorWhite
                )
                Text(
                    text = "ACTIVE SHIP LOADOUT, REPAIRS & PERMANENT UPGRADES",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMid
                )
            }
        }

        SalvageCurrencyStrip(
            metal = campaign.scrapMetal,
            electronics = campaign.scrapElectronics,
            alienTech = campaign.alienTech,
            title = "YOUR INVENTORY (AVAILABLE TO SPEND)"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SpaceCharcoal)
                .border(1.dp, GridLine)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val ngPrefix = if (campaign.newGamePlusLevel > 0) "NG+${campaign.newGamePlusLevel}  |  " else ""
            Text(
                text = "${ngPrefix}HULL: $curHull/$maxHull  |  GUNS: ${campaign.equippedWeapons.size}/${tierSpec.hardpoints.size}  |  KILLS: ${campaign.totalKills}  |  STARS: ${campaign.totalStarsEarned}/${campaign.maxPossibleStars}",
                style = MaterialTheme.typography.labelSmall,
                color = SilverBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 5 Station Hub Tabs (SHIP loadout/health first!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf("SHIP", "HULL", "GUNS", "BAY", "XENO").forEachIndexed { idx, label ->
                RetroButton(
                    text = label,
                    onClick = { selectedTab = idx },
                    primary = selectedTab == idx,
                    contentPaddingHorizontal = 3.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("workshop_tab_${label.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        ActiveShipConditionCard(
                            campaign = campaign,
                            onRepairMothership = onRepairMothership,
                            onRepairAll = onRepairAll
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PanelDark)
                                .border(1.dp, SteelMid)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "EQUIPPED WEAPONS (${campaign.equippedWeapons.size}/${tierSpec.hardpoints.size} BAYS)",
                                style = MaterialTheme.typography.titleMedium,
                                color = PhosphorWhite
                            )
                            val openBays = (tierSpec.hardpoints.size - campaign.equippedWeapons.size).coerceAtLeast(0)
                            RetroBadge(
                                text = if (openBays > 0) "$openBays OPEN" else "FULL",
                                inverted = openBays == 0
                            )
                        }
                    }
                    if (campaign.equippedWeapons.isEmpty()) {
                        item {
                            RetroFrame(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = SpaceCharcoal,
                                borderColor = SteelDim,
                                contentPadding = 14.dp
                            ) {
                                Text(
                                    text = "No weapons mounted yet. Launch any sector to mount weapons on your Mothership hardpoints before starting the wave — all surviving weapons and their health will carry over between sectors and galaxies.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverBright
                                )
                            }
                        }
                    } else {
                        items(campaign.equippedWeapons, key = { it.slotIndex }) { equipped ->
                            EquippedWeaponStatusCard(
                                slot = equipped,
                                campaign = campaign,
                                onRepair = { onRepairWeapon(equipped.slotIndex) },
                                onCyclePriority = { onCycleWeaponPriority(equipped.slotIndex) },
                                onScrap = { onScrapWeapon(equipped.slotIndex) }
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        HullExpansionCard(
                            campaign = campaign,
                            onCraftExpansion = onCraftHullExpansion
                        )
                    }
                    item {
                        HullDefenseCard(
                            campaign = campaign,
                            onCraftDefense = onCraftHullDefense
                        )
                    }
                }

                2 -> {
                    item {
                        WorkshopGuideBanner(
                            text = "Upgrades permanently boost every turret of that type you have equipped and any new ones you mount. Higher Salvage Yield drops more Scrap Metal & Electronics on kill."
                        )
                    }
                    items(WeaponType.entries) { weapon ->
                        WeaponWorkshopCard(
                            weapon = weapon,
                            campaign = campaign,
                            onCraftAttr = { attr -> onCraftWeaponAttribute(weapon, attr) }
                        )
                    }
                }

                3 -> {
                    item {
                        EscortWorkshopCard(
                            campaign = campaign,
                            onCraftShip = onCraftEscortShip,
                            onCraftDefense = onCraftEscortDefense,
                            onCraftAmmo = onCraftEscortAmmo
                        )
                    }
                }

                else -> {
                    item {
                        WorkshopGuideBanner(
                            text = "HOW TO EARN ALIEN TECH: Destroy rare Xeno Phantom probes before they escape (guaranteed drop), or recover occasional drops from heavy Barrier Barges."
                        )
                    }
                    items(AlienModule.entries) { mod ->
                        AlienModuleCard(
                            module = mod,
                            campaign = campaign,
                            onCraft = { onCraftAlienModule(mod) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveShipConditionCard(
    campaign: CampaignProgress,
    onRepairMothership: () -> Unit,
    onRepairAll: () -> Unit
) {
    val shipSpec = MothershipCatalog.tier(campaign.mothershipTier)
    val curHull = campaign.effectiveCurrentHullHp()
    val maxHull = campaign.maxMothershipHullHp()
    val hullPct = ((curHull.toFloat() / maxHull.coerceAtLeast(1)) * 100f).roundToInt()
    val maxArmor = campaign.weaponArmorMaxHp()
    val hullRepairCost = campaign.hullRepairMetalCost()
    val totalRepairCost = campaign.totalRepairAllMetalCost()
    val canRepairHull = hullRepairCost != null && campaign.scrapMetal >= hullRepairCost
    val canRepairAll = totalRepairCost > 0 && campaign.scrapMetal >= totalRepairCost
    val equippedBySlot = campaign.equippedWeapons.associateBy { it.slotIndex }
    val squadSize = campaign.fighterSquadSize()

    RetroFrame(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = PanelDark,
        borderColor = SilverBright,
        contentPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shipSpec.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = PhosphorWhite
                    )
                    Text(
                        text = "LIVE LOADOUT & INTEGRITY (PERSISTS ACROSS GALAXIES)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverBright
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                RetroBadge(
                    text = if (totalRepairCost == 0) "100% READY" else "NEEDS REPAIR",
                    inverted = totalRepairCost == 0
                )
            }

            // Live Mothership schematic with currently mounted weapons & their live health bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 148.dp, height = 104.dp)
                        .background(VoidBlack)
                        .border(1.dp, SteelMid)
                        .padding(6.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        with(ShipRenderer) {
                            val zoom = 1.42f
                            drawMothership(
                                spec = shipSpec,
                                thrusterPulse = 0.6f,
                                corePulse = 0.7f,
                                focusZoom = zoom
                            )
                            val cw = (size.width / shipSpec.cols) * zoom
                            val modR = cw * 0.35f
                            shipSpec.hardpoints.forEachIndexed { idx, hp ->
                                val center = hardpointPixelCenter(hp, shipSpec, size, focusZoom = zoom)
                                val eq = equippedBySlot[idx]
                                if (eq != null) {
                                    drawWeaponModule(
                                        type = eq.type,
                                        center = center,
                                        radius = modR,
                                        angleDeg = 0f,
                                        isSelected = false,
                                        pulse = 0f,
                                        showStatusBar = false,
                                        hpFraction = eq.hp.toFloat() / maxArmor.coerceAtLeast(1)
                                    )
                                } else {
                                    drawHardpointModule(
                                        center = center,
                                        radius = modR,
                                        isSelected = false,
                                        pulse = 0f
                                    )
                                }
                            }
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "MOTHERSHIP HULL: $curHull / $maxHull HP ($hullPct%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = PhosphorWhite
                    )
                    val hullSegMax = maxHull.coerceAtMost(20).coerceAtLeast(1)
                    val hullSegVal = if (curHull <= 0) {
                        0
                    } else {
                        ((curHull.toFloat() / maxHull.coerceAtLeast(1)) * hullSegMax)
                            .roundToInt()
                            .coerceIn(1, hullSegMax)
                    }
                    SegmentedPixelBar(
                        value = hullSegVal,
                        maxValue = hullSegMax,
                        segmentHeight = 7.dp,
                        filledColor = PhosphorWhite,
                        emptyColor = PanelElevated
                    )
                    Text(
                        text = "ARMOR RANK: ${campaign.hullDefenseLevel}/5 (TURRET MAX $maxArmor HP)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverBright
                    )
                    Text(
                        text = if (squadSize > 0) {
                            "FIGHTER BAY: $squadSize SHIPS (${campaign.fighterMaxHp()} HP, ${campaign.fighterDamage()} DMG)"
                        } else {
                            "FIGHTER BAY: UNBUILT (CRAFT IN BAY TAB)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverBright
                    )
                    Text(
                        text = if (campaign.unlockedAlienModules.isNotEmpty()) {
                            "XENO ACTIVE: ${campaign.unlockedAlienModules.joinToString(", ") { it.code }}"
                        } else {
                            "XENO TECH: NONE EQUIPPED"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelMid,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (totalRepairCost > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hullRepairCost != null) {
                        RetroButton(
                            text = "REPAIR HULL (${hullRepairCost}M)",
                            onClick = onRepairMothership,
                            primary = false,
                            enabled = canRepairHull,
                            contentPaddingHorizontal = 6.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("station_repair_hull_button")
                        )
                    }
                    RetroButton(
                        text = "REPAIR ALL (${totalRepairCost}M)",
                        onClick = onRepairAll,
                        primary = canRepairAll,
                        enabled = canRepairAll,
                        contentPaddingHorizontal = 6.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("station_repair_all_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun EquippedWeaponStatusCard(
    slot: EquippedWeaponSlot,
    campaign: CampaignProgress,
    onRepair: () -> Unit,
    onCyclePriority: () -> Unit,
    onScrap: () -> Unit
) {
    val maxArmor = campaign.weaponArmorMaxHp()
    val clampedHp = slot.hp.coerceIn(1, maxArmor)
    val hpPct = ((clampedHp.toFloat() / maxArmor.coerceAtLeast(1)) * 100f).roundToInt()
    val repairCost = slot.repairMetalCost(maxArmor)
    val canRepair = repairCost != null && campaign.scrapMetal >= repairCost
    val refundM = slot.stationScrapMetalRefund(maxArmor)
    val refundE = slot.stationScrapElecRefund(maxArmor)

    val dmg = campaign.effectiveBaseDamage(slot.type)
    val salvagePct = (campaign.effectiveSalvageMultiplier(slot.type) * 100f).roundToInt()
    val cycleStr = if (slot.type.isContinuousHeat) {
        "HEAT ${"%.1f".format(campaign.effectiveContinuousFireSec(slot.type))}S / CD ${"%.1f".format(campaign.effectiveCooldownSec(slot.type))}S"
    } else {
        "CD ${"%.1f".format(campaign.effectiveCooldownSec(slot.type))}S"
    }

    RetroFrame(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("equipped_weapon_card_${slot.slotIndex}"),
        backgroundColor = PanelDark,
        borderColor = if (repairCost != null) PhosphorWhite else SteelMid,
        contentPadding = 10.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(VoidBlack)
                        .border(1.dp, SteelMid),
                    contentAlignment = Alignment.Center
                ) {
                    WeaponPreviewIcon(type = slot.type, modifier = Modifier.size(40.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BAY #${slot.slotIndex + 1} // ${slot.type.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = PhosphorWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        RetroBadge(
                            text = if (repairCost != null) "$hpPct% HP" else "100% HP",
                            inverted = repairCost != null
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "HEALTH: $clampedHp / $maxArmor HP   |   KILLS: ${slot.kills}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverBright
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    SegmentedPixelBar(
                        value = (hpPct / 10).coerceIn(1, 10),
                        maxValue = 10,
                        segmentHeight = 6.dp,
                        filledColor = PhosphorWhite,
                        emptyColor = PanelElevated
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VoidBlack)
                    .border(1.dp, GridLine)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "DMG: $dmg  |  $cycleStr  |  RANGE: ${slot.type.rangeCells}  |  LOOT: ${salvagePct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = PhosphorWhite
                    )
                    Text(
                        text = "TARGET: ${slot.priority.label} — ${slot.priority.explanation}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverBright
                    )
                }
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
                    contentPaddingHorizontal = 5.dp,
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("station_repair_weapon_${slot.slotIndex}")
                )
                RetroButton(
                    text = "AIM: ${slot.priority.label}",
                    onClick = onCyclePriority,
                    primary = false,
                    contentPaddingHorizontal = 5.dp,
                    modifier = Modifier
                        .weight(1.0f)
                        .testTag("station_priority_weapon_${slot.slotIndex}")
                )
                RetroButton(
                    text = "SCRAP +${refundM}M/+${refundE}E",
                    onClick = onScrap,
                    primary = false,
                    contentPaddingHorizontal = 4.dp,
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("station_scrap_weapon_${slot.slotIndex}")
                )
            }
        }
    }
}

@Composable
private fun WorkshopGuideBanner(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(SpaceCharcoal)
            .border(1.dp, SteelDim)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = SilverBright
        )
    }
}

@Composable
private fun MilestoneLockBanner(gate: UpgradeGate) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(VoidBlack)
            .border(1.dp, SteelMid)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Milestone locked",
            tint = PhosphorWhite,
            modifier = Modifier.size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "MILESTONE LOCK: ${gate.requirementText}",
                style = MaterialTheme.typography.labelSmall,
                color = PhosphorWhite
            )
            if (gate.progressText.isNotBlank()) {
                Text(
                    text = gate.progressText,
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMid
                )
            }
        }
    }
}

@Composable
private fun CraftCostRow(
    metalCost: Int = 0,
    elecCost: Int = 0,
    alienCost: Int = 0,
    campaign: CampaignProgress
) {
    val allAffordable = campaign.scrapMetal >= metalCost &&
        campaign.scrapElectronics >= elecCost &&
        campaign.alienTech >= alienCost

    val costAnnotated = buildMaterialCostText(
        prefix = "REQUIRES: ",
        metalAmount = metalCost.takeIf { it > 0 },
        metalOwned = campaign.scrapMetal,
        elecAmount = elecCost.takeIf { it > 0 },
        elecOwned = campaign.scrapElectronics,
        alienAmount = alienCost.takeIf { it > 0 },
        alienOwned = campaign.alienTech
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(VoidBlack)
            .border(1.dp, if (allAffordable) SilverBright else GridLine)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = costAnnotated,
            style = MaterialTheme.typography.labelSmall,
            color = SilverBright,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        RetroBadge(
            text = if (allAffordable) "READY" else "NEED MORE",
            inverted = allAffordable
        )
    }
}

@Composable
private fun HullExpansionCard(
    campaign: CampaignProgress,
    onCraftExpansion: () -> Unit
) {
    val curSpec = MothershipCatalog.tier(campaign.mothershipTier)
    val nextSpec = MothershipCatalog.tiers.firstOrNull { it.tier == campaign.mothershipTier + 1 }

    RetroFrame(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = PanelDark,
        borderColor = SilverBright,
        contentPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = curSpec.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = PhosphorWhite
                    )
                    Text(
                        text = "Expands your permanent Mothership chassis: adds base Hull HP, more turret bays, and extra Escort Hangar capacity.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverBright
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                RetroBadge(text = "TIER ${curSpec.tier}/3", inverted = true)
            }

            // Blueprint deck preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 132.dp, height = 96.dp)
                        .background(VoidBlack)
                        .border(1.dp, SteelMid)
                        .padding(6.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        with(ShipRenderer) {
                            val zoom = 1.42f
                            drawMothership(
                                spec = curSpec,
                                thrusterPulse = 0.5f,
                                corePulse = 0.7f,
                                showFutureOverlaySpec = nextSpec,
                                focusZoom = zoom
                            )
                            val cw = (size.width / curSpec.cols) * zoom
                            val modR = cw * 0.34f
                            for (hp in curSpec.hardpoints) {
                                drawHardpointModule(
                                    center = hardpointPixelCenter(hp, curSpec, size, focusZoom = zoom),
                                    radius = modR,
                                    isSelected = false,
                                    pulse = 0f
                                )
                            }
                            if (nextSpec != null) {
                                nextSpec.hardpoints.drop(curSpec.hardpoints.size).forEach { nhp ->
                                    drawCircle(
                                        color = PhosphorWhite,
                                        radius = modR * 0.65f,
                                        center = hardpointPixelCenter(nhp, nextSpec, size, focusZoom = zoom),
                                        style = Stroke(width = 1.1.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = if (nextSpec != null) {
                            "BASE HULL HP: ${curSpec.baseHullHp} -> ${nextSpec.baseHullHp} (+${nextSpec.baseHullHp - curSpec.baseHullHp} HP)"
                        } else {
                            "BASE HULL HP: ${curSpec.baseHullHp} (MAX)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = PhosphorWhite
                    )
                    Text(
                        text = if (nextSpec != null) {
                            "WEAPON BAYS: ${curSpec.hardpoints.size} -> ${nextSpec.hardpoints.size} (+${nextSpec.hardpoints.size - curSpec.hardpoints.size} Slots)"
                        } else {
                            "WEAPON BAYS: ${curSpec.hardpoints.size} (MAX)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SilverBright
                    )
                    Text(
                        text = if (nextSpec != null) {
                            "ESCORT HANGAR: ${curSpec.maxEscortCapacity} -> ${nextSpec.maxEscortCapacity} (+${nextSpec.maxEscortCapacity - curSpec.maxEscortCapacity} Ship)"
                        } else {
                            "ESCORT HANGAR: ${curSpec.maxEscortCapacity} (MAX)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SilverBright
                    )
                }
            }

            if (nextSpec != null) {
                val gate = campaign.hullExpansionGate(nextSpec.tier)
                val affordable = campaign.scrapMetal >= nextSpec.metalCraftCost &&
                    campaign.scrapElectronics >= nextSpec.electronicsCraftCost
                val canCraft = gate.unlocked && affordable
                if (!gate.unlocked) {
                    MilestoneLockBanner(gate = gate)
                }
                CraftCostRow(
                    metalCost = nextSpec.metalCraftCost,
                    elecCost = nextSpec.electronicsCraftCost,
                    campaign = campaign
                )
                RetroButton(
                    text = if (gate.unlocked) "UPGRADE TO ${nextSpec.title}" else "LOCKED — COMPLETE MILESTONE",
                    onClick = onCraftExpansion,
                    primary = canCraft,
                    enabled = canCraft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("craft_hull_expansion_button")
                )
            } else {
                RetroBadge(text = "MAX HULL EXPANSION CRAFTED", inverted = true)
            }
        }
    }
}

@Composable
private fun HullDefenseCard(
    campaign: CampaignProgress,
    onCraftDefense: () -> Unit
) {
    val lvl = campaign.hullDefenseLevel
    val (metalCost, elecCost) = campaign.hullDefenseCost(lvl)
    val gate = campaign.hullDefenseGate(lvl)
    val canCraft = lvl < 5 && gate.unlocked &&
        campaign.scrapMetal >= metalCost && campaign.scrapElectronics >= elecCost
    val curShipHp = campaign.maxMothershipHullHp()
    val curTurretArmor = campaign.weaponArmorMaxHp()

    RetroFrame(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = PanelDark,
        borderColor = SteelMid,
        contentPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "HULL & TURRET ARMOR",
                    style = MaterialTheme.typography.titleMedium,
                    color = PhosphorWhite
                )
                RetroBadge(text = "RANK $lvl/5", inverted = false)
            }
            Text(
                text = "Reinforces Mothership bulkheads and mounted turret armor so rammers and gunships take longer to break your ship or disable guns.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverBright
            )
            Text(
                text = if (lvl < 5) {
                    "NEXT RANK: Mothership $curShipHp -> ${curShipHp + 3} HP (+3)  |  Turret Armor $curTurretArmor -> ${curTurretArmor + 16} HP (+16)"
                } else {
                    "CURRENT: Mothership $curShipHp HP  |  Turret Armor $curTurretArmor HP (MAXED)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = PhosphorWhite
            )
            SegmentedPixelBar(value = lvl, maxValue = 5, segmentHeight = 7.dp)
            if (lvl < 5) {
                if (!gate.unlocked) {
                    MilestoneLockBanner(gate = gate)
                }
                CraftCostRow(
                    metalCost = metalCost,
                    elecCost = elecCost,
                    campaign = campaign
                )
                RetroButton(
                    text = if (gate.unlocked) "UPGRADE ARMOR TO RANK ${lvl + 1}" else "LOCKED — COMPLETE MILESTONE",
                    onClick = onCraftDefense,
                    primary = canCraft,
                    enabled = canCraft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("craft_hull_defense_button")
                )
            } else {
                RetroBadge(text = "MAX ARMOR PLATING CRAFTED", inverted = true)
            }
        }
    }
}

@Composable
private fun WeaponWorkshopCard(
    weapon: WeaponType,
    campaign: CampaignProgress,
    onCraftAttr: (String) -> Unit
) {
    val stats = campaign.statsFor(weapon)
    val effDmg = campaign.effectiveBaseDamage(weapon)
    val effCooldown = campaign.effectiveCooldownSec(weapon)
    val effContinuous = campaign.effectiveContinuousFireSec(weapon)
    val effSalvagePct = (campaign.effectiveSalvageMultiplier(weapon) * 100f).roundToInt()

    val nextCycleCampaign = campaign.copy(
        weaponLevels = campaign.weaponLevels + (weapon to stats.copy(ammoLevel = (stats.ammoLevel + 1).coerceAtMost(5)))
    )
    val nextCooldown = nextCycleCampaign.effectiveCooldownSec(weapon)
    val nextContinuous = nextCycleCampaign.effectiveContinuousFireSec(weapon)

    val nextDmg = campaign.copy(
        weaponLevels = campaign.weaponLevels + (weapon to stats.copy(lethalityLevel = (stats.lethalityLevel + 1).coerceAtMost(5)))
    ).effectiveBaseDamage(weapon)

    val nextSalvagePct = (campaign.copy(
        weaponLevels = campaign.weaponLevels + (weapon to stats.copy(salvageLevel = (stats.salvageLevel + 1).coerceAtMost(5)))
    ).effectiveSalvageMultiplier(weapon) * 100f).roundToInt()

    RetroFrame(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = PanelDark,
        borderColor = SteelMid,
        contentPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(VoidBlack)
                        .border(1.dp, SteelMid),
                    contentAlignment = Alignment.Center
                ) {
                    WeaponPreviewIcon(type = weapon, modifier = Modifier.size(44.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = weapon.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = PhosphorWhite
                        )
                        val mountCost = buildMaterialCostText(
                            prefix = "MOUNT: ",
                            metalAmount = weapon.metalCost,
                            elecAmount = weapon.electronicsCost,
                            metalLabel = "M",
                            elecLabel = "E",
                            separator = " / "
                        )
                        Text(
                            text = mountCost,
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverBright
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = weapon.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverBright
                    )
                }
            }

            // Three Craftable Attributes: Cooling & Cycle, Lethality, Salvage Yield (<=100%)
            val cycleTransition = if (weapon.isContinuousHeat) {
                if (stats.ammoLevel < 5) {
                    "Continuous Fire: ${"%.1f".format(effContinuous)}s -> ${"%.1f".format(nextContinuous)}s  |  Cooldown: ${"%.1f".format(effCooldown)}s -> ${"%.1f".format(nextCooldown)}s"
                } else {
                    "Continuous Fire: ${"%.1f".format(effContinuous)}s  |  Cooldown: ${"%.1f".format(effCooldown)}s (MAX)"
                }
            } else {
                if (stats.ammoLevel < 5) {
                    "Cooldown: ${"%.1f".format(effCooldown)}s -> ${"%.1f".format(nextCooldown)}s (Unlimited Ammo)"
                } else {
                    "Cooldown: ${"%.1f".format(effCooldown)}s (MAX, Unlimited Ammo)"
                }
            }
            val (ammoMetal, ammoElec) = campaign.weaponAttrCost("ammo", stats.ammoLevel)
            val (lethalMetal, lethalElec) = campaign.weaponAttrCost("lethal", stats.lethalityLevel)
            val (salvageMetal, salvageElec) = campaign.weaponAttrCost("salvage", stats.salvageLevel)
            AttrCraftRow(
                title = "COOLING & CYCLE",
                effectSummary = if (weapon.isContinuousHeat) {
                    "Extends continuous firing time by +15% and cuts overheat cooldown by 9% per rank."
                } else {
                    "Reduces cooldown delay between shots/bursts by 9% per rank (all guns have unlimited ammo)."
                },
                statTransition = cycleTransition,
                level = stats.ammoLevel,
                metalCost = ammoMetal,
                elecCost = ammoElec,
                campaign = campaign,
                gate = campaign.weaponAttrGate(stats.ammoLevel),
                testTag = "craft_${weapon.code.lowercase()}_ammo",
                onCraft = { onCraftAttr("ammo") }
            )
            AttrCraftRow(
                title = "LETHALITY (DAMAGE)",
                effectSummary = "Boosts weapon damage by +18% of base power per rank.",
                statTransition = if (stats.lethalityLevel < 5) {
                    "Damage: $effDmg -> $nextDmg per hit (+${nextDmg - effDmg})"
                } else {
                    "Damage: $effDmg per hit (MAX)"
                },
                level = stats.lethalityLevel,
                metalCost = lethalMetal,
                elecCost = lethalElec,
                campaign = campaign,
                gate = campaign.weaponAttrGate(stats.lethalityLevel),
                testTag = "craft_${weapon.code.lowercase()}_lethal",
                onCraft = { onCraftAttr("lethal") }
            )
            AttrCraftRow(
                title = "SALVAGE YIELD (MAX 100%)",
                effectSummary = "Recovers +4% more Scrap Metal & Electronics from kills (strictly capped at 100%).",
                statTransition = if (effSalvagePct >= 100) {
                    "Loot Yield: 100% on kill (CAP REACHED)"
                } else if (stats.salvageLevel < 5) {
                    "Loot Yield: $effSalvagePct% -> $nextSalvagePct% on kill"
                } else {
                    "Loot Yield: $effSalvagePct% on kill (MAX)"
                },
                level = if (effSalvagePct >= 100) 5 else stats.salvageLevel,
                metalCost = salvageMetal,
                elecCost = salvageElec,
                campaign = campaign,
                gate = campaign.weaponAttrGate(stats.salvageLevel),
                testTag = "craft_${weapon.code.lowercase()}_salvage",
                onCraft = { onCraftAttr("salvage") }
            )
        }
    }
}

@Composable
private fun AttrCraftRow(
    title: String,
    effectSummary: String,
    statTransition: String,
    level: Int,
    metalCost: Int,
    elecCost: Int,
    campaign: CampaignProgress,
    gate: UpgradeGate? = null,
    testTag: String,
    onCraft: () -> Unit
) {
    val unlocked = gate == null || gate.unlocked
    val affordable = campaign.scrapMetal >= metalCost && campaign.scrapElectronics >= elecCost
    val canCraft = level < 5 && unlocked && affordable
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SpaceCharcoal)
            .border(1.dp, GridLine)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$title  (RANK $level/5)",
                style = MaterialTheme.typography.labelMedium,
                color = PhosphorWhite
            )
            SegmentedPixelBar(
                value = level,
                maxValue = 5,
                segmentHeight = 6.dp,
                modifier = Modifier.width(88.dp)
            )
        }
        Text(
            text = statTransition,
            style = MaterialTheme.typography.labelSmall,
            color = PhosphorWhite
        )
        Text(
            text = effectSummary,
            style = MaterialTheme.typography.bodyMedium,
            color = SilverBright
        )
        if (level < 5) {
            if (gate != null && !gate.unlocked) {
                MilestoneLockBanner(gate = gate)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val costText = buildMaterialCostText(
                    prefix = "COST: ",
                    metalAmount = metalCost,
                    metalOwned = campaign.scrapMetal,
                    elecAmount = elecCost,
                    elecOwned = campaign.scrapElectronics
                )
                Text(
                    text = costText,
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverBright,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                RetroButton(
                    text = when {
                        !unlocked -> "LOCKED"
                        canCraft -> "UPGRADE"
                        else -> "NEED MATS"
                    },
                    onClick = onCraft,
                    primary = canCraft,
                    enabled = canCraft,
                    contentPaddingHorizontal = 12.dp,
                    modifier = Modifier.testTag(testTag)
                )
            }
        } else {
            RetroBadge(text = "MAX RANK", inverted = true)
        }
    }
}

@Composable
private fun EscortWorkshopCard(
    campaign: CampaignProgress,
    onCraftShip: () -> Unit,
    onCraftDefense: () -> Unit,
    onCraftAmmo: () -> Unit
) {
    val tierSpec = MothershipCatalog.tier(campaign.mothershipTier)
    val nextIdx = campaign.escortCount + 1
    val (shipMetal, shipElec) = campaign.escortShipCost(nextIdx)
    val shipGate = campaign.escortShipGate(nextIdx)
    val canCraftShip = campaign.escortCount < tierSpec.maxEscortCapacity &&
        shipGate.unlocked &&
        campaign.scrapMetal >= shipMetal && campaign.scrapElectronics >= shipElec

    val (escDefMetal, escDefElec) = campaign.escortAttrCost(isDefense = true, currentLevel = campaign.escortDefenseLevel)
    val (escAmmoMetal, escAmmoElec) = campaign.escortAttrCost(isDefense = false, currentLevel = campaign.escortAmmoLevel)

    val curSquad = campaign.fighterSquadSize()
    val nextSquad = when (nextIdx) {
        1 -> 3
        2 -> 5
        else -> 7
    }
    val curFighterHp = campaign.fighterMaxHp()
    val curFighterDmg = campaign.fighterDamage()

    RetroFrame(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = PanelDark,
        borderColor = SilverBright,
        contentPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(VoidBlack)
                            .border(1.dp, SteelMid),
                        contentAlignment = Alignment.Center
                    ) {
                        EscortPreviewIcon(modifier = Modifier.size(42.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "FIGHTER HANGAR BAY",
                            style = MaterialTheme.typography.titleLarge,
                            color = PhosphorWhite
                        )
                        Text(
                            text = "SQUADRON: $curSquad FIGHTERS (BAY MK-${campaign.escortCount}/${tierSpec.maxEscortCapacity})",
                            style = MaterialTheme.typography.labelMedium,
                            color = SilverBright
                        )
                    }
                }
            }

            Text(
                text = "Hangar bay that launches a squadron of small nimble fighters (3 / 5 / 7 fighters for Mk-I / Mk-II / Mk-III). They run mini-patrols, chase hostiles, deal steady low damage, last well, and re-launch in 6.5s if shot down.",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverBright
            )

            EscortStance.entries.forEach { st ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RetroBadge(text = st.code, inverted = false)
                    Text(
                        text = st.summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelMid
                    )
                }
            }

            if (campaign.escortCount < tierSpec.maxEscortCapacity) {
                if (!shipGate.unlocked) {
                    MilestoneLockBanner(gate = shipGate)
                }
                CraftCostRow(
                    metalCost = shipMetal,
                    elecCost = shipElec,
                    campaign = campaign
                )
                RetroButton(
                    text = if (shipGate.unlocked) "BUILD FIGHTER BAY MK-$nextIdx ($nextSquad FIGHTERS)" else "LOCKED — COMPLETE MILESTONE",
                    onClick = onCraftShip,
                    primary = canCraftShip,
                    enabled = canCraftShip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("craft_escort_ship_button")
                )
            } else {
                RetroBadge(
                    text = if (campaign.mothershipTier < 3) {
                        "BAY FULL — UPGRADE MOTHERSHIP IN HULL TAB FOR MORE FIGHTERS"
                    } else "MAX MK-III FIGHTER BAY (7 FIGHTERS) BUILT",
                    inverted = true
                )
            }

            AttrCraftRow(
                title = "FIGHTER HULL ARMOR",
                effectSummary = "Adds +14 HP to every fighter in your bay so they last longer on patrol.",
                statTransition = if (campaign.escortDefenseLevel < 5) {
                    "Fighter HP: $curFighterHp -> ${curFighterHp + 14} HP (+14)"
                } else {
                    "Fighter HP: $curFighterHp HP (MAX)"
                },
                level = campaign.escortDefenseLevel,
                metalCost = escDefMetal,
                elecCost = escDefElec,
                campaign = campaign,
                gate = campaign.escortAttrGate(campaign.escortDefenseLevel),
                testTag = "craft_escort_defense_button",
                onCraft = onCraftDefense
            )
            AttrCraftRow(
                title = "FIGHTER PULSE GUNS",
                effectSummary = "Adds +2 damage per shot for every fighter (unlimited ammo, 95% salvage).",
                statTransition = if (campaign.escortAmmoLevel < 5) {
                    "Fighter Damage: $curFighterDmg -> ${curFighterDmg + 2} per shot (+2)"
                } else {
                    "Fighter Damage: $curFighterDmg per shot (MAX)"
                },
                level = campaign.escortAmmoLevel,
                metalCost = escAmmoMetal,
                elecCost = escAmmoElec,
                campaign = campaign,
                gate = campaign.escortAttrGate(campaign.escortAmmoLevel),
                testTag = "craft_escort_ammo_button",
                onCraft = onCraftAmmo
            )
        }
    }
}

@Composable
private fun AlienModuleCard(
    module: AlienModule,
    campaign: CampaignProgress,
    onCraft: () -> Unit
) {
    val owned = module in campaign.unlockedAlienModules
    val gate = campaign.alienModuleGate(module)
    val affordable = !owned &&
        gate.unlocked &&
        campaign.alienTech >= module.alienTechCost &&
        campaign.scrapElectronics >= module.electronicsCost

    RetroFrame(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = if (owned) PanelElevated else PanelDark,
        borderColor = if (owned) PhosphorWhite else SteelMid,
        contentPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${module.displayName} [${module.code}]",
                    style = MaterialTheme.typography.titleMedium,
                    color = PhosphorWhite
                )
                RetroBadge(
                    text = if (owned) "ACTIVE" else if (gate.unlocked) "PASSIVE BONUS" else "LOCKED",
                    inverted = owned
                )
            }
            Text(
                text = "EFFECT: ${module.bonusSummary}",
                style = MaterialTheme.typography.bodyMedium,
                color = SilverBright
            )
            if (!owned) {
                if (!gate.unlocked) {
                    MilestoneLockBanner(gate = gate)
                }
                CraftCostRow(
                    elecCost = module.electronicsCost,
                    alienCost = module.alienTechCost,
                    campaign = campaign
                )
                RetroButton(
                    text = if (gate.unlocked) "CRAFT XENO MODULE" else "LOCKED — COMPLETE MILESTONE",
                    onClick = onCraft,
                    primary = affordable,
                    enabled = affordable,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("craft_xeno_${module.code.lowercase()}")
                )
            }
        }
    }
}
