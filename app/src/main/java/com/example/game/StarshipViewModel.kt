package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class AppScreen {
    TITLE,
    CAMPAIGN_HUB,
    WORKSHOP,
    BATTLE,
    CODEX
}

data class MountedWeapon(
    val slotIndex: Int,
    val pos: ShipCoord,
    val type: WeaponType,
    val hp: Int,
    val maxHp: Int,
    val hitFlashSec: Float = 0f,
    val angleDeg: Float = 0f,
    val burstRemaining: Int = 0,
    val shotDelaySec: Float = 0f,
    val cooldownTimerSec: Float = 0f,
    val cooldownMaxSec: Float = type.cooldownSec,
    val heatSec: Float = 0f,
    val maxHeatSec: Float = type.maxContinuousFireSec,
    val isOverheated: Boolean = false,
    val recoilSec: Float = 0f,
    val muzzleFlashSec: Float = 0f,
    val priority: TargetPriority = TargetPriority.FIRST,
    val kills: Int = 0
) {
    val isCoolingDown: Boolean get() = cooldownTimerSec > 0f || isOverheated

    val cycleBarFraction: Float
        get() = when {
            isOverheated -> (1f - (cooldownTimerSec / cooldownMaxSec.coerceAtLeast(0.1f))).coerceIn(0f, 1f)
            type.isContinuousHeat && maxHeatSec > 0f -> (heatSec / maxHeatSec).coerceIn(0f, 1f)
            cooldownTimerSec > 0f -> (1f - (cooldownTimerSec / cooldownMaxSec.coerceAtLeast(0.1f))).coerceIn(0f, 1f)
            else -> 1f
        }

    fun effectiveDamage(campaign: CampaignProgress): Int = campaign.effectiveBaseDamage(type)

    val effectiveRange: Float get() = type.rangeCells

    val repairMetalCost: Int?
        get() = if (hp < maxHp) {
            val missingPct = (maxHp - hp).toFloat() / maxHp.coerceAtLeast(1)
            (8 + missingPct * 14f).roundToInt().coerceIn(8, 22)
        } else null

    val salvageMetalRefund: Int
        get() = (type.metalCost * 0.70f * (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0.35f, 1f)).roundToInt()

    val salvageElecRefund: Int
        get() = (type.electronicsCost * 0.70f * (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0.35f, 1f)).roundToInt()

    val prepRefundMetal: Int
        get() = (type.metalCost * (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0.35f, 1f)).roundToInt()

    val prepRefundElec: Int
        get() = (type.electronicsCost * (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0.35f, 1f)).roundToInt()

    fun toEquippedSlot(): EquippedWeaponSlot = EquippedWeaponSlot(
        slotIndex = slotIndex,
        type = type,
        hp = hp.coerceIn(1, maxHp),
        priority = priority,
        kills = kills
    )
}

data class ActiveMine(
    val id: Int,
    val ownerSlotIndex: Int,
    val x: Float,
    val y: Float,
    val armTimerSec: Float = 0.45f,
    val triggerRadius: Float = 0.48f,
    val blastRadius: Float = 0.95f,
    val damage: Int = 38,
    val pulsePhase: Float = 0f
)

data class EscortShip(
    val id: Int,
    val callsign: String,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val angleDeg: Float,
    val hp: Int,
    val maxHp: Int,
    val cooldownSec: Float = 0f,
    val stance: EscortStance = EscortStance.DEFEND,
    val anchorX: Float,
    val anchorY: Float,
    val orbitAngleRad: Float,
    val patrolRadius: Float = 2.5f,
    val orbitDir: Float = 1f,
    val isPeelingOff: Boolean = false,
    val respawnTimerSec: Float = 0f,
    val hitFlashSec: Float = 0f,
    val muzzleFlashSec: Float = 0f
) {
    val isAlive: Boolean get() = hp > 0 && respawnTimerSec <= 0f
}

data class ActiveEnemy(
    val id: Int,
    val type: EnemyType,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val angleDeg: Float,
    val hp: Int,
    val maxHp: Int,
    val shieldHp: Int,
    val maxShieldHp: Int,
    val targetSlotIndex: Int? = null,
    val orbitDir: Float = 1f,
    val standoffRadius: Float = 2.75f,
    val isPeelingOff: Boolean = false,
    val fireCooldownSec: Float = 1.6f,
    val escapeTargetX: Float = 15.6f,
    val escapeTargetY: Float = 1f,
    val empStunTimerSec: Float = 0f,
    val slowTimerSec: Float = 0f,
    val hitFlashSec: Float = 0f,
    val shieldedByCarrier: Boolean = false,
    val flankSign: Float = 1f,
    val retargetCooldownSec: Float = 2.0f
) {
    val isEmpStunned: Boolean get() = empStunTimerSec > 0f
}

data class ProjectileFx(
    val id: Int,
    val x: Float,
    val y: Float,
    val prevX: Float = x,
    val prevY: Float = y,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val lifeSec: Float = 1.2f,
    val targetX: Float? = null,
    val targetY: Float? = null,
    val targetEnemyId: Int?,
    val sourceWeapon: WeaponType?, // null = Fighter
    val ownerSlotIndex: Int? = null,
    val damage: Int,
    val speed: Float,
    val isFlakShell: Boolean = false,
    val isStraightBolt: Boolean = false,
    val isVisualOnly: Boolean = false,
    val delaySec: Float = 0f
)

data class EnemyBoltFx(
    val id: Int,
    val x: Float,
    val y: Float,
    val prevX: Float = x,
    val prevY: Float = y,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val lifeSec: Float = 1.6f,
    val speed: Float = 6.2f,
    val damage: Int = 1
)

data class BeamFx(
    val id: Int,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val lifeSec: Float,
    val maxLifeSec: Float = 0.22f,
    val isLightning: Boolean = false,
    val isRail: Boolean = false,
    val seed: Int = 0
)

data class PulseRingFx(
    val id: Int,
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    val lifeSec: Float,
    val maxLifeSec: Float = 0.35f,
    val isBarrage: Boolean = false
)

enum class ParticleKind {
    SPARK,
    FIRE,
    SMOKE
}

data class PixelParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val lifeSec: Float,
    val maxLifeSec: Float,
    val sizePx: Float,
    val shade: Int,
    val kind: ParticleKind = ParticleKind.SPARK
)

data class ExplosionFx(
    val id: Int,
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    val lifeSec: Float,
    val maxLifeSec: Float
)

data class SalvageDrop(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val rotationDeg: Float,
    val spinDegPerSec: Float,
    val metal: Int,
    val electronics: Int,
    val alienTech: Int,
    val ageSec: Float = 0f
)

data class CollectorDrone(
    val x: Float = 5.2f,
    val y: Float = 4.0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val angleDeg: Float = 90f,
    val isDocked: Boolean = true,
    val cargoMetal: Int = 0,
    val cargoElectronics: Int = 0,
    val cargoAlienTech: Int = 0,
    val cargoCount: Int = 0,
    val grabFlashSec: Float = 0f
) {
    val hasCargo: Boolean get() = cargoMetal > 0 || cargoElectronics > 0 || cargoAlienTech > 0
}

data class FloatingTextFx(
    val id: Int,
    val x: Float,
    val y: Float,
    val text: String,
    val lifeSec: Float
)

data class PendingSpawn(
    val enemyType: EnemyType,
    val spawnAtSec: Float
)

enum class BattleOutcome {
    ONGOING,
    VICTORY,
    DEFEAT
}

data class BattleUiState(
    val mission: MissionDefinition = MissionCatalog.missions.first(),
    val galaxy: GalaxyDefinition = MissionCatalog.galaxies.first(),
    val mothership: MothershipTierSpec = MothershipCatalog.tier(1),
    val deployMetal: Int = 100,
    val deployElectronics: Int = 50,
    val bankedMetalAtStart: Int = 100,
    val bankedElectronicsAtStart: Int = 50,
    val bankedAlienTechAtStart: Int = 0,
    val earnedMetal: Int = 0,
    val earnedElectronics: Int = 0,
    val earnedAlienTech: Int = 0,
    val hullHp: Int = 12,
    val maxHullHp: Int = 12,
    val score: Int = 0,
    val missionElapsedSec: Float = 0f,
    val missionDurationSec: Float = 92f,
    val totalHostiles: Int = 0,
    val remainingHostiles: Int = 0,
    val hasAssaultStarted: Boolean = false,
    val isScannerLull: Boolean = false,
    val barrageCharge: Int = 30,
    val isPaused: Boolean = false,
    val gameSpeed: Int = 1,
    val selectedSlotIndex: Int? = null,
    val selectedEscortId: Int? = null,
    val squadronStance: EscortStance = EscortStance.DEFEND,
    val placingStationaryForEscortId: Int? = null,
    val alienAlertTimerSec: Float = 0f,
    val swarmAlertTimerSec: Float = 0f,
    val swarmTriggered: Boolean = false,
    val crtStaticTimerSec: Float = 0f,
    val hullShakeTimerSec: Float = 0f,
    val weapons: List<MountedWeapon> = emptyList(),
    val mines: List<ActiveMine> = emptyList(),
    val escorts: List<EscortShip> = emptyList(),
    val enemies: List<ActiveEnemy> = emptyList(),
    val salvageDrops: List<SalvageDrop> = emptyList(),
    val collector: CollectorDrone = CollectorDrone(),
    val projectiles: List<ProjectileFx> = emptyList(),
    val enemyBolts: List<EnemyBoltFx> = emptyList(),
    val beams: List<BeamFx> = emptyList(),
    val rings: List<PulseRingFx> = emptyList(),
    val explosions: List<ExplosionFx> = emptyList(),
    val particles: List<PixelParticle> = emptyList(),
    val floatingTexts: List<FloatingTextFx> = emptyList(),
    val outcome: BattleOutcome = BattleOutcome.ONGOING,
    val starsEarned: Int = 0,
    val hullDamageTaken: Int = 0,
    val weaponsLost: Int = 0,
    val enemiesBreached: Int = 0,
    val killsByTypeThisMission: Map<EnemyType, Int> = emptyMap(),
    val ngPlusLevel: Int = 0
) {
    val clearedHostiles: Int
        get() = (totalHostiles - remainingHostiles).coerceIn(0, totalHostiles)

    val threatProgress: Float
        get() = if (totalHostiles <= 0) 0f else (clearedHostiles.toFloat() / totalHostiles.toFloat()).coerceIn(0f, 1f)
}

class StarshipViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = CampaignRepository(application.applicationContext)
    val audio = RetroAudio()

    private val _screen = MutableStateFlow(AppScreen.TITLE)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _campaign = MutableStateFlow(CampaignProgress())
    val campaign: StateFlow<CampaignProgress> = _campaign.asStateFlow()

    private val _battle = MutableStateFlow(BattleUiState())
    val battle: StateFlow<BattleUiState> = _battle.asStateFlow()

    private var loopJob: Job? = null
    private var spawnQueue = mutableListOf<PendingSpawn>()
    private var pendingSwarmTriggerSec: Float? = null
    private var pendingSwarmCount: Int = 0
    private var nextEntityId = 1
    private var stationHubReturnScreen = AppScreen.CAMPAIGN_HUB

    init {
        viewModelScope.launch {
            repo.progressFlow.collect { prog ->
                _campaign.value = prog
                audio.setMuted(prog.isMuted)
            }
        }
    }

    fun navigateTo(target: AppScreen) {
        audio.playUiClick()
        if (_screen.value == AppScreen.BATTLE && target != AppScreen.BATTLE) {
            persistOngoingBattleStateIfNeeded()
            stopBattleLoop()
        } else if (target != AppScreen.BATTLE) {
            stopBattleLoop()
        }
        _screen.value = target
    }

    fun openStationHub() {
        stationHubReturnScreen = if (_screen.value == AppScreen.TITLE) AppScreen.TITLE else AppScreen.CAMPAIGN_HUB
        navigateTo(AppScreen.WORKSHOP)
    }

    fun navigateBackFromStationHub() {
        navigateTo(stationHubReturnScreen)
    }

    private fun persistOngoingBattleStateIfNeeded() {
        val state = _battle.value
        if (state.outcome != BattleOutcome.ONGOING) return
        val equipped = state.weapons.map { it.toEquippedSlot() }
        val finalMetal = state.deployMetal.coerceAtLeast(0)
        val finalElec = state.deployElectronics.coerceAtLeast(0)
        val finalAlien = (state.bankedAlienTechAtStart + state.earnedAlienTech).coerceAtLeast(0)
        val finalHull = state.hullHp.coerceIn(1, state.maxHullHp)
        val addedKills = state.killsByTypeThisMission
        val addedTotal = addedKills.values.sum()
        if (addedTotal > 0) {
            _battle.update { it.copy(killsByTypeThisMission = emptyMap()) }
        }
        _campaign.update { cur ->
            val mergedKills = if (addedKills.isEmpty()) {
                cur.killsByType
            } else {
                cur.killsByType.toMutableMap().apply {
                    addedKills.forEach { (type, count) ->
                        if (count > 0) put(type, (get(type) ?: 0) + count)
                    }
                }
            }
            cur.copy(
                scrapMetal = finalMetal,
                scrapElectronics = finalElec,
                alienTech = finalAlien,
                currentHullHp = finalHull,
                equippedWeapons = equipped,
                totalKills = cur.totalKills + addedTotal,
                killsByType = mergedKills
            )
        }
        viewModelScope.launch {
            repo.saveShipLoadoutAndFunds(
                finalMetal = finalMetal,
                finalElectronics = finalElec,
                finalAlienTech = finalAlien,
                currentHullHp = finalHull,
                equippedWeapons = equipped,
                addedKillsByType = addedKills
            )
        }
    }

    fun toggleMute() {
        val next = !_campaign.value.isMuted
        audio.setMuted(next)
        if (!next) audio.playUiClick()
        viewModelScope.launch { repo.setMuted(next) }
    }

    // --- CRAFTING ACTIONS (STATION HUB ONLY) ---

    fun craftHullExpansion() {
        val cur = _campaign.value
        val nextTierSpec = MothershipCatalog.tiers.firstOrNull { it.tier == cur.mothershipTier + 1 } ?: return
        if (!cur.hullExpansionGate(nextTierSpec.tier).unlocked) return
        viewModelScope.launch {
            if (repo.craftHullExpansion(nextTierSpec.tier, nextTierSpec.metalCraftCost, nextTierSpec.electronicsCraftCost)) {
                audio.playCraft()
            }
        }
    }

    fun craftHullDefense() {
        val cur = _campaign.value
        val lvl = cur.hullDefenseLevel
        if (lvl >= 5) return
        if (!cur.hullDefenseGate(lvl).unlocked) return
        val (metalCost, elecCost) = cur.hullDefenseCost(lvl)
        viewModelScope.launch {
            if (repo.craftHullDefense(metalCost, elecCost)) audio.playCraft()
        }
    }

    fun craftEscortShip() {
        val cur = _campaign.value
        val cap = MothershipCatalog.tier(cur.mothershipTier).maxEscortCapacity
        if (cur.escortCount >= cap) return
        val idx = cur.escortCount + 1
        if (!cur.escortShipGate(idx).unlocked) return
        val (metalCost, elecCost) = cur.escortShipCost(idx)
        viewModelScope.launch {
            if (repo.craftEscortShip(metalCost, elecCost)) audio.playCraft()
        }
    }

    fun craftEscortDefense() {
        val cur = _campaign.value
        val lvl = cur.escortDefenseLevel
        if (lvl >= 5) return
        if (!cur.escortAttrGate(lvl).unlocked) return
        val (metalCost, elecCost) = cur.escortAttrCost(isDefense = true, currentLevel = lvl)
        viewModelScope.launch {
            if (repo.craftEscortAttribute(true, metalCost, elecCost)) audio.playCraft()
        }
    }

    fun craftEscortAmmo() {
        val cur = _campaign.value
        val lvl = cur.escortAmmoLevel
        if (lvl >= 5) return
        if (!cur.escortAttrGate(lvl).unlocked) return
        val (metalCost, elecCost) = cur.escortAttrCost(isDefense = false, currentLevel = lvl)
        viewModelScope.launch {
            if (repo.craftEscortAttribute(false, metalCost, elecCost)) audio.playCraft()
        }
    }

    fun craftWeaponAttribute(type: WeaponType, attribute: String) {
        val cur = _campaign.value
        val stats = cur.statsFor(type)
        val lvl = when (attribute) {
            "ammo" -> stats.ammoLevel
            "lethal" -> stats.lethalityLevel
            else -> stats.salvageLevel
        }
        if (lvl >= 5) return
        if (!cur.weaponAttrGate(lvl).unlocked) return
        val (metalCost, elecCost) = cur.weaponAttrCost(attribute, lvl)
        viewModelScope.launch {
            if (repo.craftWeaponAttribute(type, attribute, metalCost, elecCost)) audio.playCraft()
        }
    }

    fun craftAlienModule(module: AlienModule) {
        val cur = _campaign.value
        if (!cur.alienModuleGate(module).unlocked) return
        viewModelScope.launch {
            if (repo.craftAlienModule(module)) audio.playCraft()
        }
    }

    fun startNewGamePlus() {
        val cur = _campaign.value
        if (!cur.isNewGamePlusUnlocked) return
        viewModelScope.launch {
            if (repo.startNewGamePlus()) {
                audio.playCraft()
            }
        }
    }

    // --- STATION HUB LOADOUT & REPAIR ACTIONS ---

    fun repairMothershipInStationHub() {
        viewModelScope.launch {
            if (repo.repairMothershipHull()) audio.playUpgrade()
        }
    }

    fun repairWeaponInStationHub(slotIndex: Int) {
        viewModelScope.launch {
            if (repo.repairEquippedWeapon(slotIndex)) audio.playUpgrade()
        }
    }

    fun repairAllInStationHub() {
        viewModelScope.launch {
            if (repo.repairAllShipSystems()) audio.playUpgrade()
        }
    }

    fun cycleWeaponPriorityInStationHub(slotIndex: Int) {
        viewModelScope.launch {
            if (repo.cycleEquippedWeaponPriority(slotIndex)) audio.playUiClick()
        }
    }

    fun scrapWeaponInStationHub(slotIndex: Int) {
        viewModelScope.launch {
            if (repo.scrapEquippedWeapon(slotIndex)) audio.playSalvage()
        }
    }

    // --- BATTLE LIFECYCLE ---

    fun startMission(missionId: Int) {
        audio.playUiClick()
        val prog = _campaign.value
        val mission = MissionCatalog.byId(missionId)
        val galaxy = MissionCatalog.galaxyForMission(mission)
        val mod = galaxy.modifier
        val mothership = MothershipCatalog.tier(prog.mothershipTier)
        val maxHp = prog.maxMothershipHullHp()
        val currentHp = prog.effectiveCurrentHullHp()
        val maxArmor = prog.weaponArmorMaxHp()

        spawnQueue.clear()
        pendingSwarmTriggerSec = null
        pendingSwarmCount = 0
        nextEntityId = 1

        val ngLevel = prog.newGamePlusLevel
        val intervalScale = (1f - (mission.galaxyId - 1) * 0.045f - ngLevel * 0.03f).coerceAtLeast(0.74f)
        for (burst in mission.timeline) {
            for (i in 0 until burst.count) {
                val jitter = (Random.nextFloat() - 0.5f) * 0.65f
                val t = (burst.startAtSec * intervalScale + i * burst.intervalSec * intervalScale + jitter).coerceAtLeast(1.2f)
                spawnQueue.add(PendingSpawn(burst.enemyType, t))
            }
        }
        // Escalated multi-vector reinforcements from Galaxy 2+ and NG+ so waves genuinely pressure defenses
        if (mission.galaxyId >= 2 || ngLevel > 0) {
            val extraDrones = (2 + mission.galaxyId + ngLevel * 2).coerceAtMost(12)
            for (i in 0 until extraDrones) {
                val t = (mission.durationSec * 0.20f + i * 2.1f + Random.nextFloat() * 0.8f)
                    .coerceIn(5f, mission.durationSec - 10f)
                spawnQueue.add(PendingSpawn(EnemyType.SWARM_DRONE, t))
            }
            val extraRammers = (1 + mission.galaxyId / 2 + ngLevel).coerceAtMost(7)
            for (i in 0 until extraRammers) {
                val t = (mission.durationSec * 0.34f + i * 5.2f + Random.nextFloat())
                    .coerceIn(10f, mission.durationSec - 8f)
                spawnQueue.add(PendingSpawn(EnemyType.RAMMER, t))
            }
            val extraGunships = (1 + (mission.galaxyId - 1) / 2 + ngLevel).coerceAtMost(6)
            for (i in 0 until extraGunships) {
                val t = (mission.durationSec * 0.28f + i * 6.5f + Random.nextFloat())
                    .coerceIn(12f, mission.durationSec - 9f)
                spawnQueue.add(PendingSpawn(EnemyType.GUNSHIP, t))
            }
            if (mission.galaxyId >= 3 || (ngLevel > 0 && mission.galaxyId >= 2)) {
                val extraCarriers = if (mission.galaxyId >= 5 || ngLevel >= 2) 2 else 1
                for (i in 0 until extraCarriers) {
                    val t = (mission.durationSec * (0.58f + i * 0.16f)).coerceAtMost(mission.durationSec - 10f)
                    spawnQueue.add(PendingSpawn(EnemyType.SHIELD_CARRIER, t))
                }
            }
        }
        for (incursionT in mission.alienIncursionTimesSec) {
            spawnQueue.add(PendingSpawn(EnemyType.ALIEN_VISITOR, incursionT + (Random.nextFloat() - 0.5f) * 4f))
        }
        if (mission.id >= 2 && Random.nextFloat() < mod.extraAlienChance) {
            spawnQueue.add(PendingSpawn(EnemyType.ALIEN_VISITOR, mission.durationSec * 0.72f))
        }
        // Random SWARM encounter near the end of each galaxy: held until radar alert triggers so count isn't spoiled
        if (mission.swarmChance > 0f && mission.swarmDroneCount > 0 && Random.nextFloat() < mission.swarmChance) {
            val swarmAt = (mission.durationSec * (0.48f + Random.nextFloat() * 0.20f))
                .coerceIn(22f, (mission.durationSec - 16f).coerceAtLeast(24f))
            pendingSwarmTriggerSec = swarmAt
            pendingSwarmCount = mission.swarmDroneCount + ngLevel * 6
        }
        spawnQueue.sortBy { it.spawnAtSec }
        val initialHostileCount = spawnQueue.size

        // Restore persistent equipped weapons with exact remaining HP, targeting priority, and kill count
        val restoredWeapons = prog.equippedWeapons.mapNotNull { eq ->
            val coord = mothership.hardpoints.getOrNull(eq.slotIndex) ?: return@mapNotNull null
            MountedWeapon(
                slotIndex = eq.slotIndex,
                pos = coord,
                type = eq.type,
                hp = eq.hp.coerceIn(1, maxArmor),
                maxHp = maxArmor,
                cooldownMaxSec = prog.effectiveCooldownSec(eq.type) * mod.weaponCooldownMult,
                maxHeatSec = prog.effectiveContinuousFireSec(eq.type),
                priority = eq.priority,
                kills = eq.kills
            )
        }

        val fighters = buildFighterBaySquad(prog, mothership)
        // Use persistent inventory funds; only apply emergency anti-softlock supply if unarmed & broke
        val initialDeployMetal = if (restoredWeapons.isEmpty() && prog.scrapMetal < 50) 50 else prog.scrapMetal
        val initialDeployElec = if (restoredWeapons.isEmpty() && prog.scrapElectronics < 25) 25 else prog.scrapElectronics
        val firstOpenSlot = mothership.hardpoints.indices.firstOrNull { idx ->
            restoredWeapons.none { it.slotIndex == idx }
        } ?: 0

        _battle.value = BattleUiState(
            mission = mission,
            galaxy = galaxy,
            mothership = mothership,
            deployMetal = initialDeployMetal,
            deployElectronics = initialDeployElec,
            bankedMetalAtStart = initialDeployMetal,
            bankedElectronicsAtStart = initialDeployElec,
            bankedAlienTechAtStart = prog.alienTech,
            hullHp = currentHp,
            maxHullHp = maxHp,
            missionElapsedSec = 0f,
            missionDurationSec = mission.durationSec,
            totalHostiles = initialHostileCount,
            remainingHostiles = initialHostileCount,
            hasAssaultStarted = false,
            selectedSlotIndex = firstOpenSlot,
            selectedEscortId = fighters.firstOrNull()?.id,
            squadronStance = EscortStance.DEFEND,
            weapons = restoredWeapons,
            escorts = fighters,
            collector = CollectorDrone(
                x = mothership.corePos.x,
                y = mothership.corePos.y,
                angleDeg = 90f,
                isDocked = true
            ),
            ngPlusLevel = ngLevel
        )
        _screen.value = AppScreen.BATTLE
        startBattleLoop()
    }

    fun startAssault() {
        val state = _battle.value
        if (state.hasAssaultStarted || state.outcome != BattleOutcome.ONGOING) return
        audio.playWaveStart()
        _battle.update {
            it.copy(
                hasAssaultStarted = true,
                missionElapsedSec = 1.0f,
                floatingTexts = it.floatingTexts + FloatingTextFx(
                    id = nextEntityId++,
                    x = it.mothership.corePos.x,
                    y = it.mothership.corePos.y - 1.2f,
                    text = "HOSTILES INBOUND!",
                    lifeSec = 1.1f
                )
            )
        }
    }

    private fun buildFighterBaySquad(prog: CampaignProgress, ship: MothershipTierSpec): List<EscortShip> {
        val squadSize = prog.fighterSquadSize()
        if (squadSize <= 0) return emptyList()
        val maxHp = prog.fighterMaxHp()
        val launchSpeed = 3.2f

        return (0 until squadSize).map { idx ->
            val angle = (idx.toFloat() / squadSize) * (2f * PI.toFloat())
            val radius = 2.15f + (idx % 2) * 0.55f
            val cx = ship.corePos.x + cos(angle) * radius
            val cy = ship.corePos.y + sin(angle) * radius
            val headingDeg = normalizeAngleDeg(Math.toDegrees(angle.toDouble()).toFloat() + 90f)
            val (fx, fy) = headingToUnitVector(headingDeg)
            EscortShip(
                id = idx + 1,
                callsign = "F-${idx + 1}",
                x = ship.corePos.x + cos(angle) * 0.7f,
                y = ship.corePos.y + sin(angle) * 0.7f,
                vx = fx * launchSpeed,
                vy = fy * launchSpeed,
                angleDeg = headingDeg,
                hp = maxHp,
                maxHp = maxHp,
                stance = EscortStance.DEFEND,
                anchorX = cx.coerceIn(1f, ship.cols - 1f),
                anchorY = cy.coerceIn(1f, ship.rows - 1f),
                orbitAngleRad = angle,
                patrolRadius = radius,
                orbitDir = if (idx % 2 == 0) 1f else -1f
            )
        }
    }

    fun selectSlot(slotIndex: Int?) {
        audio.playUiClick()
        _battle.update {
            it.copy(
                selectedSlotIndex = slotIndex,
                placingStationaryForEscortId = null
            )
        }
    }

    fun setSquadronStance(stance: EscortStance) {
        val state = _battle.value
        if (state.escorts.isEmpty()) return
        audio.playStanceChange()
        _battle.update { s ->
            s.copy(
                squadronStance = stance,
                escorts = s.escorts.map { it.copy(stance = stance) },
                placingStationaryForEscortId = if (stance == EscortStance.STATIONARY) {
                    s.escorts.first().id
                } else null
            )
        }
    }

    fun assignStationaryAnchor(colFloat: Float, rowFloat: Float) {
        val state = _battle.value
        if (state.placingStationaryForEscortId == null) return
        audio.playStanceChange()
        val clampedX = colFloat.coerceIn(0.9f, state.mothership.cols - 0.9f)
        val clampedY = rowFloat.coerceIn(0.9f, state.mothership.rows - 0.9f)
        val count = state.escorts.size.coerceAtLeast(1)
        _battle.update { s ->
            s.copy(
                squadronStance = EscortStance.STATIONARY,
                escorts = s.escorts.mapIndexed { idx, esc ->
                    val a = (idx.toFloat() / count) * (2f * PI.toFloat())
                    val ax = (clampedX + cos(a) * 0.85f).coerceIn(0.6f, s.mothership.cols - 0.6f)
                    val ay = (clampedY + sin(a) * 0.85f).coerceIn(0.6f, s.mothership.rows - 0.6f)
                    esc.copy(stance = EscortStance.STATIONARY, anchorX = ax, anchorY = ay)
                },
                placingStationaryForEscortId = null,
                floatingTexts = s.floatingTexts + FloatingTextFx(
                    id = nextEntityId++,
                    x = clampedX,
                    y = clampedY - 0.25f,
                    text = "PATROL ZONE SET",
                    lifeSec = 0.9f
                )
            )
        }
    }

    fun togglePause() {
        audio.playUiClick()
        _battle.update { it.copy(isPaused = !it.isPaused) }
    }

    fun toggleSpeed() {
        audio.playUiClick()
        _battle.update { it.copy(gameSpeed = if (it.gameSpeed == 1) 2 else 1) }
    }

    fun mountWeapon(type: WeaponType) {
        val state = _battle.value
        val slotIdx = state.selectedSlotIndex ?: return
        if (state.outcome != BattleOutcome.ONGOING) return
        if (state.weapons.any { it.slotIndex == slotIdx }) return
        if (state.deployMetal < type.metalCost || state.deployElectronics < type.electronicsCost) return
        val coord = state.mothership.hardpoints.getOrNull(slotIdx) ?: return

        audio.playBuild()
        val prog = _campaign.value
        val maxArmor = prog.weaponArmorMaxHp()
        val mounted = MountedWeapon(
            slotIndex = slotIdx,
            pos = coord,
            type = type,
            hp = maxArmor,
            maxHp = maxArmor,
            cooldownMaxSec = prog.effectiveCooldownSec(type) * state.galaxy.modifier.weaponCooldownMult,
            maxHeatSec = prog.effectiveContinuousFireSec(type)
        )
        _battle.update {
            it.copy(
                deployMetal = it.deployMetal - type.metalCost,
                deployElectronics = it.deployElectronics - type.electronicsCost,
                weapons = it.weapons + mounted,
                floatingTexts = it.floatingTexts + FloatingTextFx(
                    id = nextEntityId++,
                    x = coord.x,
                    y = coord.y - 0.35f,
                    text = "-${type.metalCost}M -${type.electronicsCost}E",
                    lifeSec = 0.75f
                )
            )
        }
        if (!state.hasAssaultStarted) {
            persistOngoingBattleStateIfNeeded()
        }
    }

    fun repairSelectedWeapon() {
        val state = _battle.value
        val slotIdx = state.selectedSlotIndex ?: return
        val weapon = state.weapons.firstOrNull { it.slotIndex == slotIdx } ?: return
        val cost = weapon.repairMetalCost ?: return
        if (state.deployMetal < cost || state.outcome != BattleOutcome.ONGOING) return

        audio.playUpgrade()
        val repaired = weapon.copy(hp = weapon.maxHp, hitFlashSec = 0f)
        _battle.update { s ->
            s.copy(
                deployMetal = s.deployMetal - cost,
                weapons = s.weapons.map { if (it.slotIndex == slotIdx) repaired else it },
                floatingTexts = s.floatingTexts + FloatingTextFx(
                    id = nextEntityId++,
                    x = weapon.pos.x,
                    y = weapon.pos.y - 0.35f,
                    text = "REPAIRED",
                    lifeSec = 0.75f
                )
            )
        }
        if (!state.hasAssaultStarted) {
            persistOngoingBattleStateIfNeeded()
        }
    }

    fun cycleSelectedWeaponPriority() {
        val state = _battle.value
        val slotIdx = state.selectedSlotIndex ?: return
        val weapon = state.weapons.firstOrNull { it.slotIndex == slotIdx } ?: return
        audio.playUiClick()
        val vals = TargetPriority.entries
        val nextP = vals[(weapon.priority.ordinal + 1) % vals.size]
        _battle.update { s ->
            s.copy(
                weapons = s.weapons.map { if (it.slotIndex == slotIdx) it.copy(priority = nextP) else it }
            )
        }
        if (!state.hasAssaultStarted) {
            persistOngoingBattleStateIfNeeded()
        }
    }

    fun salvageSelectedWeapon() {
        val state = _battle.value
        val slotIdx = state.selectedSlotIndex ?: return
        val weapon = state.weapons.firstOrNull { it.slotIndex == slotIdx } ?: return
        if (state.outcome != BattleOutcome.ONGOING) return

        audio.playSalvage()
        val refundM = if (!state.hasAssaultStarted) weapon.prepRefundMetal else weapon.salvageMetalRefund
        val refundE = if (!state.hasAssaultStarted) weapon.prepRefundElec else weapon.salvageElecRefund
        val isFullPrepRefund = !state.hasAssaultStarted && weapon.hp >= weapon.maxHp
        _battle.update { s ->
            s.copy(
                deployMetal = s.deployMetal + refundM,
                deployElectronics = s.deployElectronics + refundE,
                weapons = s.weapons.filterNot { it.slotIndex == slotIdx },
                mines = s.mines.filterNot { it.ownerSlotIndex == slotIdx },
                floatingTexts = s.floatingTexts + FloatingTextFx(
                    id = nextEntityId++,
                    x = weapon.pos.x,
                    y = weapon.pos.y - 0.35f,
                    text = if (isFullPrepRefund) "+${refundM}M +${refundE}E (100%)" else "+${refundM}M +${refundE}E",
                    lifeSec = 0.85f
                )
            )
        }
        if (!state.hasAssaultStarted) {
            persistOngoingBattleStateIfNeeded()
        }
    }

    fun triggerIonBarrage() {
        val state = _battle.value
        if (state.outcome != BattleOutcome.ONGOING || state.barrageCharge < 100) return

        audio.playBarrage()
        val coreX = state.mothership.corePos.x
        val coreY = state.mothership.corePos.y
        val barrageDmg = 95

        val survivors = mutableListOf<ActiveEnemy>()
        val particles = state.particles.toMutableList()
        val explosions = state.explosions.toMutableList()
        val newDrops = state.salvageDrops.toMutableList()
        val updatedKills = state.killsByTypeThisMission.toMutableMap()
        val dropMult = state.mission.sectorDropMult(state.ngPlusLevel)
        var scoreGain = 0

        for (enemy in state.enemies) {
            var remainingDmg = barrageDmg
            var sh = enemy.shieldHp
            if (sh > 0) {
                val absorbed = minOf(sh, remainingDmg)
                sh -= absorbed
                remainingDmg -= absorbed
            }
            val nextHp = enemy.hp - remainingDmg
            if (nextHp <= 0) {
                updatedKills[enemy.type] = (updatedKills[enemy.type] ?: 0) + 1
                val (m, e, x) = computeDrops(enemy.type, 0.75f, dropMult)
                scoreGain += (enemy.type.metalDrop + enemy.type.electronicsDrop) * 12
                val blastScale = when (enemy.type) {
                    EnemyType.SHIELD_CARRIER -> 1.45f
                    EnemyType.GUNSHIP, EnemyType.ALIEN_VISITOR -> 1.15f
                    EnemyType.RAMMER -> 1.0f
                    EnemyType.SWARM_DRONE -> 0.80f
                }
                spawnShipExplosion(enemy.x, enemy.y, blastScale, particles, explosions)
                newDrops.add(createSalvageDrop(enemy.x, enemy.y, m, e, x, state.mothership))
            } else {
                survivors.add(
                    enemy.copy(
                        hp = nextHp,
                        shieldHp = sh,
                        empStunTimerSec = maxOf(enemy.empStunTimerSec, 3.0f),
                        hitFlashSec = 0.22f
                    )
                )
            }
        }

        _battle.update {
            it.copy(
                barrageCharge = 0,
                score = it.score + scoreGain,
                remainingHostiles = spawnQueue.size + survivors.size,
                killsByTypeThisMission = updatedKills,
                enemies = survivors,
                salvageDrops = newDrops,
                explosions = explosions,
                particles = particles,
                crtStaticTimerSec = 0.26f,
                hullShakeTimerSec = 0.25f,
                rings = it.rings + PulseRingFx(
                    id = nextEntityId++,
                    x = coreX,
                    y = coreY,
                    maxRadius = 8.5f,
                    lifeSec = 0.55f,
                    maxLifeSec = 0.55f,
                    isBarrage = true
                )
            )
        }
    }

    private fun startBattleLoop() {
        stopBattleLoop()
        loopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (true) {
                delay(16L)
                val nowNs = System.nanoTime()
                val rawDt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastTimeNs = nowNs

                val cur = _battle.value
                if (!cur.isPaused && cur.outcome == BattleOutcome.ONGOING) {
                    stepSimulation(rawDt * cur.gameSpeed)
                }
            }
        }
    }

    private fun stopBattleLoop() {
        loopJob?.cancel()
        loopJob = null
    }

    private fun stepSimulation(dt: Float) {
        val state = _battle.value
        val ship = state.mothership
        val prog = _campaign.value
        val mod = state.galaxy.modifier
        val coreX = ship.corePos.x
        val coreY = ship.corePos.y
        val elapsedSec = if (state.hasAssaultStarted) state.missionElapsedSec + dt else state.missionElapsedSec

        val weaponMap = state.weapons.associateBy { it.slotIndex }.toMutableMap()

        // 1. Continuous Dynamic Spawns (only after player triggers the first wave)
        val freshSpawns = mutableListOf<ActiveEnemy>()
        var alienAlertSec = (state.alienAlertTimerSec - dt).coerceAtLeast(0f)
        var swarmAlertSec = (state.swarmAlertTimerSec - dt).coerceAtLeast(0f)
        var swarmTriggered = state.swarmTriggered
        var crtStaticSec = (state.crtStaticTimerSec - dt).coerceAtLeast(0f)

        val enemyHpScale = state.mission.enemyHpScale(state.ngPlusLevel)
        val enemyDmgScale = state.mission.enemyDamageScale(state.ngPlusLevel)
        val gunshipCdMult = state.mission.gunshipFireCooldownMult(state.ngPlusLevel)
        val dropMult = state.mission.sectorDropMult(state.ngPlusLevel)

        if (state.hasAssaultStarted) {
            val iter = spawnQueue.iterator()
            while (iter.hasNext()) {
                val p = iter.next()
                if (p.spawnAtSec <= elapsedSec) {
                    iter.remove()
                    val spawned = createEnemySpawn(
                        type = p.enemyType,
                        ship = ship,
                        coreX = coreX,
                        coreY = coreY,
                        activeWeapons = weaponMap.values.toList(),
                        speedMult = mod.shipSpeedMult,
                        hpScale = enemyHpScale
                    )
                    freshSpawns.add(spawned)
                    if (p.enemyType == EnemyType.ALIEN_VISITOR) {
                        alienAlertSec = 3.2f
                        crtStaticSec = 0.35f
                        audio.playAlienAlert()
                    }
                } else {
                    break
                }
            }
        }

        val nextSpawnInSec = spawnQueue.firstOrNull()?.let { it.spawnAtSec - elapsedSec } ?: 99f
        val isScannerLull = !state.hasAssaultStarted || (state.enemies.isEmpty() && freshSpawns.isEmpty() && nextSpawnInSec > 1.8f)

        // 2. Advance particles (with smoke/fire drag), explosions, beams, rings, texts, salvage drops
        val particles = state.particles.mapNotNull { p ->
            val nl = p.lifeSec - dt
            if (nl <= 0f) {
                null
            } else {
                val drag = when (p.kind) {
                    ParticleKind.SMOKE -> (1f - 2.3f * dt).coerceIn(0.65f, 1f)
                    ParticleKind.FIRE -> (1f - 3.1f * dt).coerceIn(0.60f, 1f)
                    ParticleKind.SPARK -> (1f - 1.2f * dt).coerceIn(0.75f, 1f)
                }
                p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vx = p.vx * drag,
                    vy = p.vy * drag,
                    lifeSec = nl
                )
            }
        }.toMutableList()
        val explosions = state.explosions.mapNotNull { ex ->
            val nl = ex.lifeSec - dt
            if (nl <= 0f) null else ex.copy(lifeSec = nl)
        }.toMutableList()
        val beams = state.beams.mapNotNull { b ->
            val nl = b.lifeSec - dt
            if (nl <= 0f) null else b.copy(lifeSec = nl)
        }.toMutableList()
        val rings = state.rings.mapNotNull { r ->
            val nl = r.lifeSec - dt
            if (nl <= 0f) null else r.copy(lifeSec = nl)
        }.toMutableList()
        val texts = state.floatingTexts.mapNotNull { f ->
            val nl = f.lifeSec - dt
            if (nl <= 0f) null else f.copy(y = f.y - 0.5f * dt, lifeSec = nl)
        }.toMutableList()
        val salvageDrops = state.salvageDrops.map { d ->
            val drag = (1f - 2.6f * dt).coerceIn(0.7f, 1f)
            d.copy(
                x = (d.x + d.vx * dt).coerceIn(0.55f, ship.cols - 0.55f),
                y = (d.y + d.vy * dt).coerceIn(0.55f, ship.rows - 0.55f),
                vx = d.vx * drag,
                vy = d.vy * drag,
                rotationDeg = (d.rotationDeg + d.spinDegPerSec * dt) % 360f,
                ageSec = d.ageSec + dt
            )
        }.toMutableList()

        // 3. Shield Carrier aura calculation (EMP-stunned carriers cannot project shield aura!)
        val allEnemiesRaw = state.enemies + freshSpawns
        val activeCarrierPositions = allEnemiesRaw
            .filter { it.type == EnemyType.SHIELD_CARRIER && !it.isEmpStunned }
            .map { it.x to it.y }

        var totalHostiles = state.totalHostiles
        var hullHp = state.hullHp
        var hullDamageTaken = state.hullDamageTaken
        var weaponsLost = state.weaponsLost
        var enemiesBreached = state.enemiesBreached
        val killsByType = state.killsByTypeThisMission.toMutableMap()
        var hullShake = (state.hullShakeTimerSec - dt).coerceAtLeast(0f)
        val shouldTriggerSwarm = state.hasAssaultStarted && pendingSwarmTriggerSec != null &&
            (elapsedSec >= pendingSwarmTriggerSec!! || (spawnQueue.isEmpty() && allEnemiesRaw.isEmpty()))
        if (shouldTriggerSwarm) {
            val swarmBaseT = elapsedSec
            val countToSpawn = pendingSwarmCount
            pendingSwarmTriggerSec = null
            pendingSwarmCount = 0
            if (countToSpawn > 0) {
                for (i in 0 until countToSpawn) {
                    val offset = 1.4f + i * (0.16f + Random.nextFloat() * 0.08f)
                    spawnQueue.add(PendingSpawn(EnemyType.SWARM_DRONE, swarmBaseT + offset))
                }
                spawnQueue.sortBy { it.spawnAtSec }
                totalHostiles += countToSpawn
            }
            swarmAlertSec = 4.2f
            swarmTriggered = true
            crtStaticSec = maxOf(crtStaticSec, 0.38f)
            hullShake = maxOf(hullShake, 0.22f)
            audio.playSwarmAlert()
            texts.add(
                FloatingTextFx(
                    id = nextEntityId++,
                    x = coreX,
                    y = coreY - 1.35f,
                    text = "SWARM INBOUND! +$countToSpawn",
                    lifeSec = 1.55f
                )
            )
        }
        val escortMap = state.escorts.associateBy { it.id }.toMutableMap()
        val enemyBolts = state.enemyBolts.toMutableList()
        val mines = state.mines.map { m ->
            m.copy(
                armTimerSec = (m.armTimerSec - dt).coerceAtLeast(0f),
                pulsePhase = m.pulsePhase + dt * 4.5f
            )
        }.toMutableList()

        fun damageWeaponSlot(slotIdx: Int, dmg: Int) {
            val w = weaponMap[slotIdx] ?: return
            val nextHp = (w.hp - dmg).coerceAtLeast(0)
            if (nextHp == 0) {
                weaponMap.remove(slotIdx)
                weaponsLost++
                hullShake = maxOf(hullShake, 0.24f)
                crtStaticSec = maxOf(crtStaticSec, 0.14f)
                audio.playExplosion()
                spawnShipExplosion(w.pos.x, w.pos.y, 1.15f, particles, explosions)
                texts.add(
                    FloatingTextFx(
                        id = nextEntityId++,
                        x = w.pos.x,
                        y = w.pos.y - 0.25f,
                        text = "GUN LOST!",
                        lifeSec = 0.95f
                    )
                )
            } else {
                weaponMap[slotIdx] = w.copy(hp = nextHp, hitFlashSec = 0.16f)
                spawnExplosionParticles(w.pos.x, w.pos.y, 4, particles)
            }
        }

        // 4. Update Enemy Movement & Attack Styles (Momentum-based, heading-locked flight)
        // NOTE: EMP stun from Arc Stasis does NOT stop ships from flying, ONLY stops them from shooting!
        val activeEnemies = mutableListOf<ActiveEnemy>()
        for (rawEnemy in allEnemiesRaw) {
            val isShielded = rawEnemy.type != EnemyType.SHIELD_CARRIER &&
                activeCarrierPositions.any { (cx, cy) -> hypot(cx - rawEnemy.x, cy - rawEnemy.y) <= 2.15f }

            val slowFactor = if (rawEnemy.slowTimerSec > 0f) 0.72f else 1f
            val empStunned = rawEnemy.empStunTimerSec > 0f
            val prevX = rawEnemy.x
            val prevY = rawEnemy.y
            var ex = rawEnemy.x
            var ey = rawEnemy.y
            var evx = rawEnemy.vx
            var evy = rawEnemy.vy
            var angle = rawEnemy.angleDeg
            var peelingOff = rawEnemy.isPeelingOff
            var fireCd = (rawEnemy.fireCooldownSec - dt).coerceAtLeast(0f)
            var retargetCd = (rawEnemy.retargetCooldownSec - dt).coerceAtLeast(0f)
            var targetSlot = rawEnemy.targetSlotIndex?.takeIf { weaponMap.containsKey(it) }
            var breached = false
            var escaped = false

            if (rawEnemy.type != EnemyType.ALIEN_VISITOR && (targetSlot == null || retargetCd <= 0f)) {
                retargetCd = 2.4f + Random.nextFloat() * 2.2f
                targetSlot = chooseEnemyWeaponTarget(rawEnemy.type, ex, ey, weaponMap.values.toList())
            }

            val targetedWeapon = targetSlot?.let { weaponMap[it] }
            val aimX = targetedWeapon?.pos?.x ?: coreX
            val aimY = targetedWeapon?.pos?.y ?: coreY

            when (rawEnemy.type) {
                EnemyType.ALIEN_VISITOR -> {
                    val dist = hypot(rawEnemy.escapeTargetX - ex, rawEnemy.escapeTargetY - ey)
                    if (dist < 0.55f) {
                        escaped = true
                    } else {
                        val baseBearing = angleDegrees(ex, ey, rawEnemy.escapeTargetX, rawEnemy.escapeTargetY)
                        val curveOffset = if (dist > 3.2f) rawEnemy.flankSign * 14f else 0f
                        val flight = stepShipFlight(
                            x = ex,
                            y = ey,
                            vx = evx,
                            vy = evy,
                            angleDeg = angle,
                            targetAngleDeg = normalizeAngleDeg(baseBearing + curveOffset),
                            desiredSpeed = rawEnemy.type.speedCellsPerSec * slowFactor * mod.shipSpeedMult,
                            turnRateDegPerSec = 105f * mod.turnRateMult,
                            accelRate = 2.4f,
                            dt = dt
                        )
                        ex = flight.x
                        ey = flight.y
                        evx = flight.vx
                        evy = flight.vy
                        angle = flight.angleDeg
                    }
                }

                EnemyType.GUNSHIP -> {
                    val decoyEscort = escortMap.values
                        .filter { it.isAlive && hypot(it.x - ex, it.y - ey) <= 3.7f }
                        .minByOrNull { hypot(it.x - ex, it.y - ey) }

                    val tx = decoyEscort?.x ?: aimX
                    val ty = decoyEscort?.y ?: aimY
                    val distToTarget = hypot(tx - ex, ty - ey).coerceAtLeast(0.01f)
                    val bearingToTarget = angleDegrees(ex, ey, tx, ty)

                    // Smooth attack-run passes: fly nose-first toward target, fire straight ahead,
                    // then peel off cleanly at close range and loop back around.
                    if (!peelingOff && distToTarget < 1.95f) {
                        peelingOff = true
                    } else if (peelingOff && distToTarget >= rawEnemy.standoffRadius + 0.9f) {
                        peelingOff = false
                    }

                    val rawDesiredHeading = if (peelingOff) {
                        val bearingAway = angleDegrees(tx, ty, ex, ey)
                        normalizeAngleDeg(bearingAway + rawEnemy.orbitDir * 44f)
                    } else {
                        val approachCurve = ((distToTarget - 3.6f) / 4.0f).coerceIn(0f, 1f) * rawEnemy.flankSign * 18f
                        normalizeAngleDeg(bearingToTarget + approachCurve)
                    }

                    val desiredHeading = steerAwayFromEdges(
                        x = ex,
                        y = ey,
                        desiredAngleDeg = rawDesiredHeading,
                        cols = ship.cols.toFloat(),
                        rows = ship.rows.toFloat(),
                        margin = 0.85f
                    )

                    val spd = rawEnemy.type.speedCellsPerSec * slowFactor * mod.shipSpeedMult * (if (peelingOff) 1.08f else 0.96f)
                    val flight = stepShipFlight(
                        x = ex,
                        y = ey,
                        vx = evx,
                        vy = evy,
                        angleDeg = angle,
                        targetAngleDeg = desiredHeading,
                        desiredSpeed = spd,
                        turnRateDegPerSec = 112f * mod.turnRateMult,
                        accelRate = 2.6f,
                        dt = dt
                    )
                    ex = flight.x
                    ey = flight.y
                    evx = flight.vx
                    evy = flight.vy
                    angle = flight.angleDeg

                    // Forward-only straight-ahead cannon fire!
                    // Cannot shoot sideways: only fires when nose is roughly aligned (<= 16 deg)
                    // and bolt flies strictly along nose heading (misses if misaligned or target dodges).
                    val postDist = hypot(tx - ex, ty - ey)
                    val postBearing = angleDegrees(ex, ey, tx, ty)
                    val aimErrorDeg = abs(normalizeAngleDeg(postBearing - angle))
                    if (!empStunned && !peelingOff && fireCd <= 0f && postDist <= 3.9f && aimErrorDeg <= 16f) {
                        fireCd = (2.15f + Random.nextFloat() * 0.8f) * gunshipCdMult
                        val boltSpeed = 6.4f
                        val spawnX = ex + flight.fwdX * 0.32f
                        val spawnY = ey + flight.fwdY * 0.32f
                        val boltHullDmg = if (state.mission.galaxyId >= 4 || state.ngPlusLevel > 0) 2 else 1
                        enemyBolts.add(
                            EnemyBoltFx(
                                id = nextEntityId++,
                                x = spawnX,
                                y = spawnY,
                                prevX = spawnX,
                                prevY = spawnY,
                                vx = flight.fwdX * boltSpeed,
                                vy = flight.fwdY * boltSpeed,
                                lifeSec = 1.65f,
                                speed = boltSpeed,
                                damage = boltHullDmg
                            )
                        )
                    }
                }

                EnemyType.RAMMER -> {
                    val decoyEscort = escortMap.values
                        .filter { it.isAlive && hypot(it.x - ex, it.y - ey) <= 3.0f }
                        .minByOrNull { hypot(it.x - ex, it.y - ey) }
                    val tx = decoyEscort?.x ?: aimX
                    val ty = decoyEscort?.y ?: aimY
                    val dist = hypot(tx - ex, ty - ey).coerceAtLeast(0.01f)
                    val bearing = angleDegrees(ex, ey, tx, ty)
                    val flankFade = ((dist - 2.2f) / 3.0f).coerceIn(0f, 1f)
                    val targetHeading = normalizeAngleDeg(bearing + rawEnemy.flankSign * 26f * flankFade)
                    val surgeBoost = if (dist < 3.1f) 1.35f else 1.0f

                    val flight = stepShipFlight(
                        x = ex,
                        y = ey,
                        vx = evx,
                        vy = evy,
                        angleDeg = angle,
                        targetAngleDeg = targetHeading,
                        desiredSpeed = rawEnemy.type.speedCellsPerSec * slowFactor * mod.shipSpeedMult * surgeBoost,
                        turnRateDegPerSec = 135f * mod.turnRateMult,
                        accelRate = 2.8f,
                        dt = dt
                    )
                    ex = flight.x
                    ey = flight.y
                    evx = flight.vx
                    evy = flight.vy
                    angle = flight.angleDeg

                    val impactDist = pointToSegmentDist(tx, ty, prevX, prevY, ex, ey)
                    val hitRadius = if (decoyEscort != null || targetedWeapon != null) 0.38f else 0.50f
                    if (impactDist <= hitRadius) {
                        if (decoyEscort != null) {
                            val escortHitDmg = (22 * enemyDmgScale).roundToInt().coerceAtLeast(22)
                            val newHp = (decoyEscort.hp - escortHitDmg).coerceAtLeast(0)
                            escortMap[decoyEscort.id] = if (newHp == 0) {
                                decoyEscort.copy(hp = 0, respawnTimerSec = 6.5f, hitFlashSec = 0.2f)
                            } else {
                                decoyEscort.copy(hp = newHp, hitFlashSec = 0.2f)
                            }
                            audio.playExplosion()
                            spawnShipExplosion(ex, ey, 0.95f, particles, explosions)
                            breached = true
                        } else if (targetedWeapon != null) {
                            val baseRamDmg = (20 * enemyDmgScale).roundToInt().coerceAtLeast(20)
                            val finalDmg = if (AlienModule.RAMMER_REPULSOR in prog.unlockedAlienModules) {
                                (baseRamDmg * 0.65f).roundToInt()
                            } else baseRamDmg
                            damageWeaponSlot(targetedWeapon.slotIndex, finalDmg)
                            spawnShipExplosion(ex, ey, 0.9f, particles, explosions)
                            breached = true
                        } else {
                            val scaledBase = (rawEnemy.type.hullDamage * (1f + (enemyDmgScale - 1f) * 0.45f))
                                .roundToInt().coerceAtLeast(rawEnemy.type.hullDamage)
                            val reducedDmg = if (AlienModule.RAMMER_REPULSOR in prog.unlockedAlienModules) {
                                (scaledBase * 0.65f).roundToInt().coerceAtLeast(1)
                            } else scaledBase
                            hullHp = (hullHp - reducedDmg).coerceAtLeast(0)
                            hullDamageTaken += reducedDmg
                            enemiesBreached++
                            hullShake = 0.30f
                            crtStaticSec = 0.18f
                            audio.playHullHit()
                            spawnShipExplosion(ex, ey, 1.0f, particles, explosions)
                            breached = true
                        }
                    }
                }

                EnemyType.SWARM_DRONE, EnemyType.SHIELD_CARRIER -> {
                    val dist = hypot(aimX - ex, aimY - ey).coerceAtLeast(0.01f)
                    val bearing = angleDegrees(ex, ey, aimX, aimY)
                    val isCarrier = rawEnemy.type == EnemyType.SHIELD_CARRIER
                    val flankFade = ((dist - 2.4f) / 3.4f).coerceIn(0f, 1f)
                    val flankAngle = if (isCarrier) 10f else 22f
                    val targetHeading = normalizeAngleDeg(bearing + rawEnemy.flankSign * flankAngle * flankFade)

                    val flight = stepShipFlight(
                        x = ex,
                        y = ey,
                        vx = evx,
                        vy = evy,
                        angleDeg = angle,
                        targetAngleDeg = targetHeading,
                        desiredSpeed = rawEnemy.type.speedCellsPerSec * slowFactor * mod.shipSpeedMult,
                        turnRateDegPerSec = (if (isCarrier) 55f else 155f) * mod.turnRateMult,
                        accelRate = if (isCarrier) 1.6f else 3.2f,
                        dt = dt
                    )
                    ex = flight.x
                    ey = flight.y
                    evx = flight.vx
                    evy = flight.vy
                    angle = flight.angleDeg

                    val impactDist = pointToSegmentDist(aimX, aimY, prevX, prevY, ex, ey)
                    val impactRange = if (targetedWeapon != null) 0.36f else 0.50f
                    if (impactDist <= impactRange) {
                        if (targetedWeapon != null) {
                            val gunDmg = ((if (isCarrier) 24 else 8) * enemyDmgScale).roundToInt().coerceAtLeast(8)
                            damageWeaponSlot(targetedWeapon.slotIndex, gunDmg)
                            spawnShipExplosion(ex, ey, if (isCarrier) 1.3f else 0.8f, particles, explosions)
                        } else {
                            val breachDmg = (rawEnemy.type.hullDamage * (1f + (enemyDmgScale - 1f) * 0.40f))
                                .roundToInt().coerceAtLeast(rawEnemy.type.hullDamage)
                            hullHp = (hullHp - breachDmg).coerceAtLeast(0)
                            hullDamageTaken += breachDmg
                            enemiesBreached++
                            hullShake = 0.26f
                            crtStaticSec = 0.14f
                            audio.playHullHit()
                            spawnShipExplosion(ex, ey, if (isCarrier) 1.35f else 0.85f, particles, explosions)
                        }
                        breached = true
                    }
                }
            }

            if (!breached && !escaped) {
                activeEnemies.add(
                    rawEnemy.copy(
                        x = ex,
                        y = ey,
                        vx = evx,
                        vy = evy,
                        angleDeg = angle,
                        isPeelingOff = peelingOff,
                        targetSlotIndex = targetSlot,
                        fireCooldownSec = fireCd,
                        empStunTimerSec = (rawEnemy.empStunTimerSec - dt).coerceAtLeast(0f),
                        slowTimerSec = (rawEnemy.slowTimerSec - dt).coerceAtLeast(0f),
                        hitFlashSec = (rawEnemy.hitFlashSec - dt).coerceAtLeast(0f),
                        shieldedByCarrier = isShielded,
                        retargetCooldownSec = retargetCd
                    )
                )
            }
        }

        // 5. Advance Unguided Straight-Line Enemy Gunship Bolts
        val survivingBolts = mutableListOf<EnemyBoltFx>()
        for (bolt in enemyBolts) {
            val remLife = bolt.lifeSec - dt
            if (remLife <= 0f) continue
            val nx = bolt.x + bolt.vx * dt
            val ny = bolt.y + bolt.vy * dt
            if (nx < -1.0f || nx > ship.cols + 1.0f || ny < -1.0f || ny > ship.rows + 1.0f) continue

            // Check segment collision against Fighters -> Mounted Weapons -> Mothership Hull/Core
            val hitEscort = escortMap.values
                .filter { it.isAlive }
                .minByOrNull { pointToSegmentDist(it.x, it.y, bolt.x, bolt.y, nx, ny) }
                ?.takeIf { pointToSegmentDist(it.x, it.y, bolt.x, bolt.y, nx, ny) <= 0.32f }

            if (hitEscort != null) {
                val boltEscortDmg = (10 * enemyDmgScale).roundToInt().coerceAtLeast(10)
                val nhp = (hitEscort.hp - boltEscortDmg).coerceAtLeast(0)
                escortMap[hitEscort.id] = if (nhp == 0) {
                    spawnShipExplosion(hitEscort.x, hitEscort.y, 0.85f, particles, explosions)
                    audio.playExplosion()
                    hitEscort.copy(hp = 0, respawnTimerSec = 6.5f, hitFlashSec = 0.18f)
                } else {
                    spawnExplosionParticles(hitEscort.x, hitEscort.y, 4, particles)
                    hitEscort.copy(hp = nhp, hitFlashSec = 0.18f)
                }
                continue
            }

            val hitWeapon = weaponMap.values
                .minByOrNull { pointToSegmentDist(it.pos.x, it.pos.y, bolt.x, bolt.y, nx, ny) }
                ?.takeIf { pointToSegmentDist(it.pos.x, it.pos.y, bolt.x, bolt.y, nx, ny) <= 0.38f }

            if (hitWeapon != null) {
                val boltWeaponDmg = (7 * enemyDmgScale).roundToInt().coerceAtLeast(7)
                damageWeaponSlot(hitWeapon.slotIndex, boltWeaponDmg)
                continue
            }

            val coreDist = pointToSegmentDist(coreX, coreY, bolt.x, bolt.y, nx, ny)
            if (coreDist <= 0.78f) {
                hullHp = (hullHp - bolt.damage).coerceAtLeast(0)
                hullDamageTaken += bolt.damage
                hullShake = 0.22f
                audio.playHullHit()
                spawnExplosionParticles(nx, ny, 5, particles)
                continue
            }

            survivingBolts.add(
                bolt.copy(
                    prevX = bolt.x,
                    prevY = bolt.y,
                    x = nx,
                    y = ny,
                    lifeSec = remLife
                )
            )
        }

        // Damage & Salvage Helper (strictly <= 100% loot yield!)
        val enemyMap = activeEnemies.associateBy { it.id }.toMutableMap()
        var metalGain = 0
        var elecGain = 0
        var xenoGain = 0
        var scoreGain = 0
        var barrageGain = 0

        fun applyDamage(
            enemyId: Int,
            rawDmg: Int,
            sourceWeapon: WeaponType?,
            empStunSec: Float = 0f
        ): Boolean {
            val target = enemyMap[enemyId] ?: return false
            var dmg = rawDmg.toFloat()

            if (AlienModule.SHIELD_BREAKER in prog.unlockedAlienModules &&
                (target.type == EnemyType.SHIELD_CARRIER || target.shieldedByCarrier || target.shieldHp > 0)
            ) {
                dmg *= 1.65f
            }
            if (AlienModule.INTERCEPTOR_LOCK in prog.unlockedAlienModules &&
                (target.type == EnemyType.GUNSHIP || target.type == EnemyType.ALIEN_VISITOR)
            ) {
                dmg *= 1.45f
            }
            if (target.shieldedByCarrier &&
                sourceWeapon != WeaponType.RAIL_CANNON &&
                AlienModule.SHIELD_BREAKER !in prog.unlockedAlienModules
            ) {
                dmg *= 0.55f
            }

            var remaining = dmg.roundToInt().coerceAtLeast(1)
            var sh = target.shieldHp
            if (sh > 0) {
                val absorbed = minOf(sh, remaining)
                sh -= absorbed
                remaining -= absorbed
            }
            val nextHp = target.hp - remaining

            return if (nextHp <= 0) {
                enemyMap.remove(enemyId)
                killsByType[target.type] = (killsByType[target.type] ?: 0) + 1
                val salvageMult = if (sourceWeapon != null) {
                    prog.effectiveSalvageMultiplier(sourceWeapon)
                } else 0.95f // Fighter kills grant baseline 95% salvage (never > 100%)

                val (m, e, x) = computeDrops(target.type, salvageMult, dropMult)
                scoreGain += (target.type.metalDrop + target.type.electronicsDrop) * 12
                barrageGain += when (target.type) {
                    EnemyType.SHIELD_CARRIER -> 15
                    EnemyType.ALIEN_VISITOR -> 20
                    else -> 6
                }
                audio.playExplosion()
                val blastScale = when (target.type) {
                    EnemyType.SHIELD_CARRIER -> 1.45f
                    EnemyType.GUNSHIP, EnemyType.ALIEN_VISITOR -> 1.15f
                    EnemyType.RAMMER -> 1.0f
                    EnemyType.SWARM_DRONE -> 0.82f
                }
                spawnShipExplosion(target.x, target.y, blastScale, particles, explosions)
                salvageDrops.add(createSalvageDrop(target.x, target.y, m, e, x, ship))
                true
            } else {
                enemyMap[enemyId] = target.copy(
                    hp = nextHp,
                    shieldHp = sh,
                    empStunTimerSec = maxOf(target.empStunTimerSec, empStunSec),
                    hitFlashSec = 0.13f
                )
                false
            }
        }

        // 5b. Check Proximity Mine Detonations
        val survivingMines = mutableListOf<ActiveMine>()
        for (mine in mines) {
            if (mine.armTimerSec > 0f) {
                survivingMines.add(mine)
                continue
            }
            val triggered = enemyMap.values.any { hypot(it.x - mine.x, it.y - mine.y) <= mine.triggerRadius }
            if (triggered) {
                audio.playMineDetonate()
                rings.add(
                    PulseRingFx(
                        id = nextEntityId++,
                        x = mine.x,
                        y = mine.y,
                        maxRadius = mine.blastRadius,
                        lifeSec = 0.30f,
                        maxLifeSec = 0.30f
                    )
                )
                spawnShipExplosion(mine.x, mine.y, 1.05f, particles, explosions)
                hullShake = maxOf(hullShake, 0.08f)
                val hitIds = enemyMap.values
                    .filter { hypot(it.x - mine.x, it.y - mine.y) <= mine.blastRadius }
                    .map { it.id }
                for (eid in hitIds) {
                    val killed = applyDamage(eid, mine.damage, WeaponType.MINE_LAUNCHER)
                    if (killed) {
                        weaponMap[mine.ownerSlotIndex]?.let { owner ->
                            weaponMap[mine.ownerSlotIndex] = owner.copy(kills = owner.kills + 1)
                        }
                    }
                }
            } else {
                survivingMines.add(mine)
            }
        }

        // 6. Update Mounted Mothership Weapons (Unlimited Ammo + Burst/Cooldown/Continuous Heat)
        val updatedWeapons = mutableListOf<MountedWeapon>()
        val projectiles = state.projectiles.toMutableList()

        for (w in weaponMap.values.sortedBy { it.slotIndex }) {
            val wx = w.pos.x
            val wy = w.pos.y
            val effCooldown = prog.effectiveCooldownSec(w.type) * mod.weaponCooldownMult
            val effMaxHeat = prog.effectiveContinuousFireSec(w.type)
            val effRange = w.effectiveRange * mod.weaponRangeMult
            val effWeaponDmg = (w.effectiveDamage(prog) * mod.weaponDamageMult).roundToInt().coerceAtLeast(1)

            var burstRem = w.burstRemaining
            var shotDelay = (w.shotDelaySec - dt).coerceAtLeast(0f)
            var cdTimer = (w.cooldownTimerSec - dt).coerceAtLeast(0f)
            var heat = w.heatSec
            var overheated = w.isOverheated
            var recoil = (w.recoilSec - dt).coerceAtLeast(0f)
            var muzzleFlash = (w.muzzleFlashSec - dt).coerceAtLeast(0f)
            var nextAngle = w.angleDeg
            var killsAdded = 0

            if (overheated && cdTimer <= 0f) {
                overheated = false
                heat = 0f
            }

            val inRange = enemyMap.values.filter { hypot(it.x - wx, it.y - wy) <= effRange }
            val target = when {
                w.type == WeaponType.STASIS_TURRET -> {
                    // Arc Stasis smartly prefers un-stunned Gunships or Shield Carriers if available
                    val unJammedThreat = inRange
                        .filter { !it.isEmpStunned && (it.type == EnemyType.GUNSHIP || it.type == EnemyType.SHIELD_CARRIER) }
                        .minByOrNull { hypot(it.x - coreX, it.y - coreY) }
                    unJammedThreat ?: pickTargetByPriority(inRange, w.priority, wx, wy, coreX, coreY)
                }
                else -> pickTargetByPriority(inRange, w.priority, wx, wy, coreX, coreY)
            }

            if (target != null && w.type != WeaponType.MINE_LAUNCHER) {
                nextAngle = angleDegrees(wx, wy, target.x, target.y)
            }

            when (w.type) {
                // AUTOCANNON: 3-shot damage burst @ 3 shots/sec (0.33s interval) + 2.0s cooldown.
                // Visually fires a heavier staggered 3-round twin-barrel volley per burst beat (exact same stats!).
                WeaponType.PULSE_TURRET -> {
                    if (burstRem == 0 && cdTimer <= 0f && target != null) {
                        burstRem = w.type.burstShots
                        shotDelay = 0f
                    }
                    if (burstRem > 0 && shotDelay <= 0f) {
                        val burstTarget = target ?: inRange.firstOrNull()
                        if (burstTarget != null) {
                            nextAngle = angleDegrees(wx, wy, burstTarget.x, burstTarget.y)
                            audio.playShoot(w.type)
                            recoil = 0.14f
                            muzzleFlash = 0.13f
                            spawnMuzzleSparks(wx, wy, nextAngle, 5, particles)
                            val (fwdX, fwdY) = headingToUnitVector(nextAngle)
                            val perpX = -fwdY
                            val perpY = fwdX
                            val barrelOffsets = floatArrayOf(-0.14f, 0.14f, -0.14f)
                            val roundDelays = floatArrayOf(0f, 0.055f, 0.115f)
                            for (r in 0 until 3) {
                                val sx = wx + fwdX * 0.24f + perpX * barrelOffsets[r]
                                val sy = wy + fwdY * 0.24f + perpY * barrelOffsets[r]
                                projectiles.add(
                                    ProjectileFx(
                                        id = nextEntityId++,
                                        x = sx,
                                        y = sy,
                                        prevX = sx,
                                        prevY = sy,
                                        targetEnemyId = burstTarget.id,
                                        sourceWeapon = w.type,
                                        ownerSlotIndex = w.slotIndex,
                                        damage = if (r == 0) effWeaponDmg else 0,
                                        speed = 16.5f,
                                        isVisualOnly = r > 0,
                                        delaySec = roundDelays[r]
                                    )
                                )
                            }
                            burstRem--
                            if (burstRem <= 0) {
                                cdTimer = effCooldown
                                shotDelay = 0f
                            } else {
                                shotDelay = w.type.fireIntervalSec
                            }
                        } else {
                            // Target died mid-burst; enter short recovery
                            burstRem = 0
                            cdTimer = effCooldown * 0.55f
                        }
                    }
                }

                // ARC STASIS: Lightning bolt that jams enemy weapons (keeps them flying!) for 5.5s, 10s cooldown
                WeaponType.STASIS_TURRET -> {
                    if (cdTimer <= 0f && target != null) {
                        cdTimer = effCooldown
                        audio.playShoot(w.type)
                        recoil = 0.16f
                        muzzleFlash = 0.18f
                        beams.add(
                            BeamFx(
                                id = nextEntityId++,
                                x1 = wx,
                                y1 = wy,
                                x2 = target.x,
                                y2 = target.y,
                                lifeSec = 0.30f,
                                maxLifeSec = 0.30f,
                                isLightning = true,
                                seed = nextEntityId
                            )
                        )
                        rings.add(
                            PulseRingFx(
                                id = nextEntityId++,
                                x = target.x,
                                y = target.y,
                                maxRadius = 0.95f,
                                lifeSec = 0.28f,
                                maxLifeSec = 0.28f
                            )
                        )
                        spawnExplosionParticles(target.x, target.y, 6, particles)
                        if (applyDamage(target.id, effWeaponDmg, w.type, empStunSec = 5.5f)) {
                            killsAdded++
                        } else {
                            texts.add(
                                FloatingTextFx(
                                    id = nextEntityId++,
                                    x = target.x,
                                    y = target.y - 0.32f,
                                    text = "EMP JAM",
                                    lifeSec = 0.85f
                                )
                            )
                        }
                    }
                }

                // MINE LAUNCHER: Launches a wide spread batch of 5 compact mines on a long cooldown
                WeaponType.MINE_LAUNCHER -> {
                    val maxActiveMines = 10
                    val activeOwned = survivingMines.count { it.ownerSlotIndex == w.slotIndex }
                    if (state.hasAssaultStarted && activeOwned < maxActiveMines) {
                        if (burstRem == 0 && cdTimer <= 0f) {
                            burstRem = minOf(w.type.burstShots, maxActiveMines - activeOwned)
                            shotDelay = 0f
                        }
                        if (burstRem > 0 && shotDelay <= 0f) {
                            // Fan the batch evenly into wide surrounding sectors (1.25 .. effRange cells)
                            val batchSize = w.type.burstShots.coerceAtLeast(1)
                            val sectorIdx = (batchSize - burstRem).coerceIn(0, batchSize - 1)
                            val baseSectorAngle = (sectorIdx.toFloat() / batchSize) * (2f * PI.toFloat()) + (w.slotIndex * 0.7f)
                            val maxSpread = effRange.coerceIn(3.6f, 5.2f)
                            var mx = wx
                            var my = wy
                            for (attempt in 0 until 10) {
                                val sectorJitter = if (attempt < 5) {
                                    (Random.nextFloat() - 0.5f) * (2f * PI.toFloat() / batchSize * 0.75f)
                                } else {
                                    Random.nextFloat() * (2f * PI.toFloat())
                                }
                                val a = baseSectorAngle + sectorJitter
                                val dist = 1.35f + Random.nextFloat() * (maxSpread - 1.35f)
                                val cx = (wx + cos(a) * dist).coerceIn(0.65f, ship.cols - 0.65f)
                                val cy = (wy + sin(a) * dist).coerceIn(0.65f, ship.rows - 0.65f)
                                val clearOfShip = hypot(cx - coreX, cy - coreY) > 1.45f
                                val clearOfMines = survivingMines.none { hypot(it.x - cx, it.y - cy) < 0.85f }
                                mx = cx
                                my = cy
                                if (clearOfShip && clearOfMines) break
                            }
                            nextAngle = angleDegrees(wx, wy, mx, my)
                            audio.playShoot(w.type)
                            recoil = 0.16f
                            muzzleFlash = 0.12f
                            survivingMines.add(
                                ActiveMine(
                                    id = nextEntityId++,
                                    ownerSlotIndex = w.slotIndex,
                                    x = mx,
                                    y = my,
                                    damage = effWeaponDmg,
                                    pulsePhase = Random.nextFloat() * 6.28f
                                )
                            )
                            rings.add(
                                PulseRingFx(
                                    id = nextEntityId++,
                                    x = mx,
                                    y = my,
                                    maxRadius = 0.34f,
                                    lifeSec = 0.20f,
                                    maxLifeSec = 0.20f
                                )
                            )
                            burstRem--
                            if (burstRem <= 0) {
                                cdTimer = effCooldown
                                shotDelay = 0f
                            } else {
                                shotDelay = w.type.fireIntervalSec
                            }
                        }
                    } else if (activeOwned >= maxActiveMines) {
                        burstRem = 0
                    }
                }

                // FLAK CANNON: Long-range heavy artillery shell with tracking inaccuracy (unguided scatter!)
                WeaponType.FLAK_CANNON -> {
                    if (cdTimer <= 0f && target != null) {
                        cdTimer = effCooldown
                        audio.playShoot(w.type)
                        recoil = 0.28f
                        muzzleFlash = 0.18f
                        spawnMuzzleSparks(wx, wy, nextAngle, 8, particles)

                        val dist = hypot(target.x - wx, target.y - wy)
                        // Inaccurate tracking: unguided point shot with distance-scaled scatter
                        val scatterRadius = 0.24f + dist * 0.085f
                        val scatterAngle = Random.nextFloat() * (2f * PI.toFloat())
                        val scatterMag = Random.nextFloat() * scatterRadius
                        val aimPtX = (target.x + cos(scatterAngle) * scatterMag).coerceIn(0.2f, ship.cols - 0.2f)
                        val aimPtY = (target.y + sin(scatterAngle) * scatterMag).coerceIn(0.2f, ship.rows - 0.2f)

                        projectiles.add(
                            ProjectileFx(
                                id = nextEntityId++,
                                x = wx,
                                y = wy,
                                prevX = wx,
                                prevY = wy,
                                targetX = aimPtX,
                                targetY = aimPtY,
                                targetEnemyId = null,
                                sourceWeapon = w.type,
                                ownerSlotIndex = w.slotIndex,
                                damage = effWeaponDmg,
                                speed = 8.4f,
                                isFlakShell = true
                            )
                        )
                    }
                }

                // GATLING GUN: Close-range continuous rapid rotary fire, scales up to 2.7x point-blank, overheats!
                WeaponType.GATLING_GUN -> {
                    if (!overheated && target != null) {
                        heat += dt
                        if (heat >= effMaxHeat) {
                            heat = effMaxHeat
                            overheated = true
                            cdTimer = effCooldown
                            texts.add(
                                FloatingTextFx(
                                    id = nextEntityId++,
                                    x = wx,
                                    y = wy - 0.35f,
                                    text = "OVERHEAT",
                                    lifeSec = 0.8f
                                )
                            )
                        } else if (shotDelay <= 0f) {
                            shotDelay = w.type.fireIntervalSec
                            audio.playShoot(w.type)
                            recoil = 0.08f
                            muzzleFlash = 0.08f
                            spawnMuzzleSparks(wx, wy, nextAngle, 3, particles)

                            val dist = hypot(target.x - wx, target.y - wy)
                            // Point-blank scaling: 1.0x at max range -> 2.7x at <= 1.15 cells
                            val closeness = ((effRange - dist) / (effRange - 1.15f).coerceAtLeast(0.5f)).coerceIn(0f, 1f)
                            val pointBlankMult = 1.0f + closeness * 1.70f
                            val finalDmg = (effWeaponDmg * pointBlankMult).roundToInt().coerceAtLeast(1)

                            // Visually fires a dense 3-round rotary barrel stream per tick (exact same DPS & heat!)
                            val (fwdX, fwdY) = headingToUnitVector(nextAngle)
                            val perpX = -fwdY
                            val perpY = fwdX
                            val rotaryOffsets = floatArrayOf(-0.14f, 0.02f, 0.14f)
                            val rotaryDelays = floatArrayOf(0f, 0.032f, 0.068f)
                            for (r in 0 until 3) {
                                val sx = wx + fwdX * 0.22f + perpX * rotaryOffsets[r]
                                val sy = wy + fwdY * 0.22f + perpY * rotaryOffsets[r]
                                projectiles.add(
                                    ProjectileFx(
                                        id = nextEntityId++,
                                        x = sx,
                                        y = sy,
                                        prevX = sx,
                                        prevY = sy,
                                        targetEnemyId = target.id,
                                        sourceWeapon = w.type,
                                        ownerSlotIndex = w.slotIndex,
                                        damage = if (r == 0) finalDmg else 0,
                                        speed = 18.0f,
                                        isVisualOnly = r > 0,
                                        delaySec = rotaryDelays[r]
                                    )
                                )
                            }
                        }
                    } else if (!overheated) {
                        // Cool down barrel passively when not firing
                        heat = (heat - dt * 0.85f).coerceAtLeast(0f)
                    }
                }

                // RAIL CANNON: Near-100% accurate (96%) hyper-velocity massive shot for heavies/bosses
                WeaponType.RAIL_CANNON -> {
                    if (cdTimer <= 0f && target != null) {
                        cdTimer = effCooldown
                        audio.playShoot(w.type)
                        recoil = 0.34f
                        muzzleFlash = 0.22f
                        hullShake = maxOf(hullShake, 0.10f)
                        spawnMuzzleSparks(wx, wy, nextAngle, 10, particles)

                        val isGrazingMiss = (target.type == EnemyType.SWARM_DRONE || target.type == EnemyType.RAMMER) &&
                            Random.nextFloat() < 0.04f
                        val bx2 = if (isGrazingMiss) target.x + 0.38f else target.x
                        val by2 = if (isGrazingMiss) target.y - 0.32f else target.y

                        beams.add(
                            BeamFx(
                                id = nextEntityId++,
                                x1 = wx,
                                y1 = wy,
                                x2 = bx2,
                                y2 = by2,
                                lifeSec = 0.24f,
                                maxLifeSec = 0.24f,
                                isRail = true
                            )
                        )
                        rings.add(
                            PulseRingFx(
                                id = nextEntityId++,
                                x = wx,
                                y = wy,
                                maxRadius = 0.72f,
                                lifeSec = 0.20f,
                                maxLifeSec = 0.20f
                            )
                        )
                        if (!isGrazingMiss) {
                            rings.add(
                                PulseRingFx(
                                    id = nextEntityId++,
                                    x = target.x,
                                    y = target.y,
                                    maxRadius = 1.05f,
                                    lifeSec = 0.24f,
                                    maxLifeSec = 0.24f
                                )
                            )
                            spawnExplosionParticles(target.x, target.y, 12, particles)
                            if (applyDamage(target.id, effWeaponDmg, w.type)) killsAdded++
                        } else {
                            texts.add(
                                FloatingTextFx(
                                    id = nextEntityId++,
                                    x = target.x,
                                    y = target.y - 0.25f,
                                    text = "GRAZE",
                                    lifeSec = 0.65f
                                )
                            )
                        }
                    }
                }
            }

            updatedWeapons.add(
                w.copy(
                    angleDeg = nextAngle,
                    burstRemaining = burstRem,
                    shotDelaySec = shotDelay,
                    cooldownTimerSec = cdTimer,
                    cooldownMaxSec = effCooldown,
                    heatSec = heat,
                    maxHeatSec = effMaxHeat,
                    isOverheated = overheated,
                    recoilSec = recoil,
                    muzzleFlashSec = muzzleFlash,
                    hitFlashSec = (w.hitFlashSec - dt).coerceAtLeast(0f),
                    kills = w.kills + killsAdded
                )
            )
        }

        // 7. Update Fighter Hangar Bay Squadron (Momentum-locked dogfight passes & forward-only firing)
        val updatedEscorts = mutableListOf<EscortShip>()
        val fighterDmg = prog.fighterDamage()
        for (esc in escortMap.values.sortedBy { it.id }) {
            if (!esc.isAlive) {
                val remRespawn = (esc.respawnTimerSec - dt).coerceAtLeast(0f)
                if (remRespawn <= 0f) {
                    val launchHeading = normalizeAngleDeg(Math.toDegrees(esc.orbitAngleRad.toDouble()).toFloat() + 90f)
                    val (fx, fy) = headingToUnitVector(launchHeading)
                    updatedEscorts.add(
                        esc.copy(
                            x = coreX + fx * 0.45f,
                            y = coreY + fy * 0.45f,
                            vx = fx * 3.2f * mod.shipSpeedMult,
                            vy = fy * 3.2f * mod.shipSpeedMult,
                            angleDeg = launchHeading,
                            isPeelingOff = false,
                            hp = esc.maxHp,
                            respawnTimerSec = 0f,
                            hitFlashSec = 0f,
                            muzzleFlashSec = 0f
                        )
                    )
                } else {
                    updatedEscorts.add(esc.copy(respawnTimerSec = remRespawn, hitFlashSec = 0f, muzzleFlashSec = 0f))
                }
                continue
            }

            var orbitA = esc.orbitAngleRad
            var eCd = (esc.cooldownSec - dt).coerceAtLeast(0f)
            var eFlash = (esc.muzzleFlashSec - dt).coerceAtLeast(0f)
            var peelingOff = esc.isPeelingOff

            val chaseTarget: ActiveEnemy? = when (esc.stance) {
                EscortStance.ATTACK -> {
                    enemyMap.values.firstOrNull { it.type == EnemyType.ALIEN_VISITOR }
                        ?: enemyMap.values.minByOrNull { hypot(it.x - esc.x, it.y - esc.y) }
                }
                EscortStance.DEFEND -> {
                    enemyMap.values
                        .filter { hypot(it.x - coreX, it.y - coreY) <= 4.6f }
                        .minByOrNull { hypot(it.x - esc.x, it.y - esc.y) }
                }
                EscortStance.STATIONARY -> {
                    enemyMap.values
                        .filter { hypot(it.x - esc.anchorX, it.y - esc.anchorY) <= 2.9f }
                        .minByOrNull { hypot(it.x - esc.x, it.y - esc.y) }
                }
                EscortStance.MOBILE -> {
                    enemyMap.values
                        .filter { hypot(it.x - esc.x, it.y - esc.y) <= 3.1f }
                        .minByOrNull { hypot(it.x - esc.x, it.y - esc.y) }
                }
            }

            val rawDesiredHeading: Float
            val desiredSpeed: Float

            if (chaseTarget != null) {
                val distToEnemy = hypot(chaseTarget.x - esc.x, chaseTarget.y - esc.y).coerceAtLeast(0.01f)
                if (!peelingOff && distToEnemy < 1.05f) {
                    peelingOff = true
                } else if (peelingOff && distToEnemy >= 2.25f) {
                    peelingOff = false
                }

                rawDesiredHeading = if (peelingOff) {
                    val awayHeading = angleDegrees(chaseTarget.x, chaseTarget.y, esc.x, esc.y)
                    normalizeAngleDeg(awayHeading + esc.orbitDir * 48f)
                } else {
                    angleDegrees(esc.x, esc.y, chaseTarget.x, chaseTarget.y)
                }
                desiredSpeed = if (peelingOff) 3.45f else 3.25f
            } else {
                peelingOff = false
                val patrolLeadX: Float
                val patrolLeadY: Float
                when (esc.stance) {
                    EscortStance.STATIONARY -> {
                        orbitA += esc.orbitDir * 1.65f * dt
                        val leadA = orbitA + esc.orbitDir * 0.65f
                        patrolLeadX = esc.anchorX + cos(leadA) * 0.85f
                        patrolLeadY = esc.anchorY + sin(leadA) * 0.85f
                    }
                    EscortStance.MOBILE -> {
                        orbitA += esc.orbitDir * 1.05f * dt
                        val leadA = orbitA + esc.orbitDir * 0.45f
                        patrolLeadX = coreX + cos(leadA) * (esc.patrolRadius + 1.85f)
                        patrolLeadY = coreY + sin(leadA * 2f) * 2.55f
                    }
                    else -> {
                        val r = if (esc.stance == EscortStance.ATTACK) esc.patrolRadius + 0.7f else esc.patrolRadius
                        orbitA += esc.orbitDir * 1.15f * dt
                        val leadA = orbitA + esc.orbitDir * 0.55f
                        patrolLeadX = coreX + cos(leadA) * r
                        patrolLeadY = coreY + sin(leadA) * (r * 0.86f)
                    }
                }
                rawDesiredHeading = angleDegrees(esc.x, esc.y, patrolLeadX, patrolLeadY)
                desiredSpeed = 2.85f
            }

            val desiredHeading = steerAwayFromEdges(
                x = esc.x,
                y = esc.y,
                desiredAngleDeg = rawDesiredHeading,
                cols = ship.cols.toFloat(),
                rows = ship.rows.toFloat(),
                margin = 0.75f
            )

            val flight = stepShipFlight(
                x = esc.x,
                y = esc.y,
                vx = esc.vx,
                vy = esc.vy,
                angleDeg = esc.angleDeg,
                targetAngleDeg = desiredHeading,
                desiredSpeed = desiredSpeed * mod.shipSpeedMult,
                turnRateDegPerSec = 205f * mod.turnRateMult,
                accelRate = 4.2f,
                dt = dt
            )

            // Forward-only straight-ahead cannon bursts!
            // Fighter cannot shoot sideways: can only fire when an enemy is within 15 deg of its nose,
            // and the bolt travels strictly straight along the fighter's heading vector.
            val alignedEnemy = enemyMap.values
                .filter { e ->
                    val d = hypot(e.x - flight.x, e.y - flight.y)
                    if (d > 3.65f) return@filter false
                    val bearing = angleDegrees(flight.x, flight.y, e.x, e.y)
                    abs(normalizeAngleDeg(bearing - flight.angleDeg)) <= 15f
                }
                .minByOrNull { hypot(it.x - flight.x, it.y - flight.y) }

            if (alignedEnemy != null && eCd <= 0f) {
                eCd = 0.46f
                eFlash = 0.08f
                audio.playFighterShoot()
                val boltSpeed = 14.5f
                val noseX = flight.x + flight.fwdX * 0.25f
                val noseY = flight.y + flight.fwdY * 0.25f
                projectiles.add(
                    ProjectileFx(
                        id = nextEntityId++,
                        x = noseX,
                        y = noseY,
                        prevX = noseX,
                        prevY = noseY,
                        vx = flight.fwdX * boltSpeed,
                        vy = flight.fwdY * boltSpeed,
                        lifeSec = 0.62f,
                        targetEnemyId = null,
                        sourceWeapon = null,
                        damage = fighterDmg,
                        speed = boltSpeed,
                        isStraightBolt = true
                    )
                )
            }

            updatedEscorts.add(
                esc.copy(
                    x = flight.x,
                    y = flight.y,
                    vx = flight.vx,
                    vy = flight.vy,
                    angleDeg = flight.angleDeg,
                    isPeelingOff = peelingOff,
                    cooldownSec = eCd,
                    orbitAngleRad = orbitA,
                    hitFlashSec = (esc.hitFlashSec - dt).coerceAtLeast(0f),
                    muzzleFlashSec = eFlash
                )
            )
        }

        // 8. Advance Friendly Projectiles (Straight-ahead Fighter bolts, Unguided Flak shells, Guided turret tracers)
        val survivingProjectiles = mutableListOf<ProjectileFx>()
        val projKillsBySlot = mutableMapOf<Int, Int>()
        for (proj in projectiles) {
            if (proj.delaySec > 0f) {
                val remDelay = (proj.delaySec - dt).coerceAtLeast(0f)
                survivingProjectiles.add(proj.copy(delaySec = remDelay))
                continue
            }
            if (proj.isStraightBolt) {
                val remLife = proj.lifeSec - dt
                if (remLife <= 0f) continue
                val nx = proj.x + proj.vx * dt
                val ny = proj.y + proj.vy * dt
                if (nx < -1.0f || nx > ship.cols + 1.0f || ny < -1.0f || ny > ship.rows + 1.0f) continue

                val hitEnemy = enemyMap.values
                    .mapNotNull { e ->
                        val hitR = when (e.type) {
                            EnemyType.SWARM_DRONE -> 0.34f
                            EnemyType.RAMMER -> 0.40f
                            EnemyType.GUNSHIP -> 0.43f
                            EnemyType.ALIEN_VISITOR -> 0.44f
                            EnemyType.SHIELD_CARRIER -> 0.52f
                        }
                        val d = pointToSegmentDist(e.x, e.y, proj.x, proj.y, nx, ny)
                        if (d <= hitR) e to d else null
                    }
                    .minByOrNull { it.second }
                    ?.first

                if (hitEnemy != null) {
                    spawnExplosionParticles(hitEnemy.x, hitEnemy.y, 3, particles)
                    applyDamage(hitEnemy.id, proj.damage, proj.sourceWeapon)
                } else {
                    survivingProjectiles.add(
                        proj.copy(
                            prevX = proj.x,
                            prevY = proj.y,
                            x = nx,
                            y = ny,
                            lifeSec = remLife
                        )
                    )
                }
                continue
            }

            if (proj.isFlakShell && proj.targetX != null && proj.targetY != null) {
                val dx = proj.targetX - proj.x
                val dy = proj.targetY - proj.y
                val dist = hypot(dx, dy)
                val travel = proj.speed * dt
                if (dist <= travel + 0.18f) {
                    // Airburst detonation at targeted point (fast ships may have moved out of blast!)
                    val bx = proj.targetX
                    val by = proj.targetY
                    rings.add(
                        PulseRingFx(
                            id = nextEntityId++,
                            x = bx,
                            y = by,
                            maxRadius = 1.35f,
                            lifeSec = 0.28f,
                            maxLifeSec = 0.28f
                        )
                    )
                    spawnShipExplosion(bx, by, 0.92f, particles, explosions)
                    val splashIds = enemyMap.values
                        .filter { hypot(it.x - bx, it.y - by) <= 1.35f }
                        .map { it.id }
                    for (eid in splashIds) {
                        if (applyDamage(eid, proj.damage, WeaponType.FLAK_CANNON)) {
                            proj.ownerSlotIndex?.let { slot ->
                                projKillsBySlot[slot] = (projKillsBySlot[slot] ?: 0) + 1
                            }
                        }
                    }
                } else {
                    val nx = proj.x + (dx / dist) * travel
                    val ny = proj.y + (dy / dist) * travel
                    if (Random.nextFloat() < 0.55f) {
                        particles.add(
                            PixelParticle(proj.x, proj.y, 0f, 0f, 0.24f, 0.24f, 4.5f, 1, ParticleKind.SMOKE)
                        )
                    }
                    survivingProjectiles.add(proj.copy(prevX = proj.x, prevY = proj.y, x = nx, y = ny))
                }
                continue
            }

            val target = proj.targetEnemyId?.let { enemyMap[it] } ?: enemyMap.values.minByOrNull {
                hypot(it.x - proj.x, it.y - proj.y)
            }
            if (target == null) continue

            val dx = target.x - proj.x
            val dy = target.y - proj.y
            val dist = hypot(dx, dy)
            val travel = proj.speed * dt
            if (dist <= travel + 0.22f) {
                if (proj.isVisualOnly) {
                    spawnExplosionParticles(target.x, target.y, 2, particles)
                } else {
                    spawnExplosionParticles(target.x, target.y, 3, particles)
                    if (applyDamage(target.id, proj.damage, proj.sourceWeapon)) {
                        proj.ownerSlotIndex?.let { slot ->
                            projKillsBySlot[slot] = (projKillsBySlot[slot] ?: 0) + 1
                        }
                    }
                }
            } else {
                val nx = proj.x + (dx / dist) * travel
                val ny = proj.y + (dy / dist) * travel
                survivingProjectiles.add(
                    proj.copy(prevX = proj.x, prevY = proj.y, x = nx, y = ny, targetEnemyId = target.id)
                )
            }
        }
        val finalWeapons = if (projKillsBySlot.isEmpty()) {
            updatedWeapons
        } else {
            updatedWeapons.map { w ->
                val bonusKills = projKillsBySlot[w.slotIndex] ?: 0
                if (bonusKills > 0) w.copy(kills = w.kills + bonusKills) else w
            }
        }

        // 8b. Update Automatic Salvage Collector Ship (Free utility tug that shies away from enemies & bolts!)
        var col = state.collector.copy(grabFlashSec = (state.collector.grabFlashSec - dt).coerceAtLeast(0f))
        val allHostilesCleared = spawnQueue.isEmpty() && pendingSwarmTriggerSec == null && enemyMap.isEmpty()
        val baseCollectorSpeed = (if (allHostilesCleared) 5.6f else 4.35f) * mod.shipSpeedMult.coerceAtLeast(0.85f)

        fun isDropSafe(drop: SalvageDrop, minClearance: Float = 2.15f): Boolean {
            if (allHostilesCleared) return true
            return enemyMap.values.none { e -> hypot(e.x - drop.x, e.y - drop.y) < minClearance }
        }

        if (col.isDocked) {
            val safeDrops = salvageDrops.filter { isDropSafe(it, minClearance = 2.25f) }
            val launchTarget = safeDrops.minByOrNull { hypot(it.x - coreX, it.y - coreY) }
            if (launchTarget != null) {
                val launchHeading = normalizeAngleDeg(angleDegrees(coreX, coreY, launchTarget.x, launchTarget.y))
                val (fx, fy) = headingToUnitVector(launchHeading)
                col = col.copy(
                    x = coreX + fx * 0.35f,
                    y = coreY + fy * 0.35f,
                    vx = fx * 2.8f,
                    vy = fy * 2.8f,
                    angleDeg = launchHeading,
                    isDocked = false
                )
            } else {
                col = col.copy(x = coreX, y = coreY, vx = 0f, vy = 0f)
            }
        } else {
            val prevCx = col.x
            val prevCy = col.y
            val safeDrops = salvageDrops.filter { isDropSafe(it, minClearance = 2.05f) }
            val nearestSafeDrop = safeDrops.minByOrNull { hypot(it.x - col.x, it.y - col.y) }
            val nearestSafeDist = nearestSafeDrop?.let { hypot(it.x - col.x, it.y - col.y) } ?: Float.MAX_VALUE

            // Measure immediate enemy threat around the collector so it shies away & avoids getting shot down
            var avoidX = 0f
            var avoidY = 0f
            var closestEnemyDist = Float.MAX_VALUE
            for (e in enemyMap.values) {
                val dx = col.x - e.x
                val dy = col.y - e.y
                val d = hypot(dx, dy).coerceAtLeast(0.05f)
                if (d < closestEnemyDist) closestEnemyDist = d
                val dangerRadius = when (e.type) {
                    EnemyType.GUNSHIP -> 3.6f
                    EnemyType.RAMMER -> 3.2f
                    EnemyType.SHIELD_CARRIER -> 3.0f
                    else -> 2.75f
                }
                if (d < dangerRadius) {
                    val urgency = ((dangerRadius - d) / dangerRadius)
                    val weight = urgency * urgency * (if (e.type == EnemyType.GUNSHIP) 3.4f else 2.6f)
                    avoidX += (dx / d) * weight
                    avoidY += (dy / d) * weight
                }
            }
            for (bolt in survivingBolts) {
                val dx = col.x - bolt.x
                val dy = col.y - bolt.y
                val d = hypot(dx, dy).coerceAtLeast(0.05f)
                if (d < 1.85f) {
                    val urgency = ((1.85f - d) / 1.85f) * 3.0f
                    avoidX += (dx / d) * urgency
                    avoidY += (dy / d) * urgency
                }
            }

            val isEvading = closestEnemyDist < 1.95f
            val shouldFetchMore = !isEvading && nearestSafeDrop != null && (
                !col.hasCargo ||
                    (col.cargoCount < 3 && nearestSafeDist <= 3.0f) ||
                    (allHostilesCleared && col.cargoCount < 5)
                )

            val destX = if (shouldFetchMore && nearestSafeDrop != null) nearestSafeDrop.x else coreX
            val destY = if (shouldFetchMore && nearestSafeDrop != null) nearestSafeDrop.y else coreY
            val goalDx = destX - col.x
            val goalDy = destY - col.y
            val goalDist = hypot(goalDx, goalDy).coerceAtLeast(0.01f)
            val goalWeight = if (isEvading) 0.55f else 1.0f
            val steerX = (goalDx / goalDist) * goalWeight + avoidX
            val steerY = (goalDy / goalDist) * goalWeight + avoidY

            val rawHeading = if (hypot(steerX, steerY) > 0.05f) {
                angleDegrees(0f, 0f, steerX, steerY)
            } else {
                angleDegrees(col.x, col.y, destX, destY)
            }
            val desiredHeading = steerAwayFromEdges(
                x = col.x,
                y = col.y,
                desiredAngleDeg = rawHeading,
                cols = ship.cols.toFloat(),
                rows = ship.rows.toFloat(),
                margin = 0.55f
            )
            // Throttle down on close approach so turning circle never orbits a drop or the core endlessly
            val headingErrDeg = abs(normalizeAngleDeg(desiredHeading - col.angleDeg))
            val approachScale = if (!isEvading && goalDist < 1.85f) {
                val distFactor = (goalDist / 1.85f).coerceIn(0.32f, 1.0f)
                val alignFactor = if (headingErrDeg > 45f) 0.42f else 1.0f
                minOf(distFactor, alignFactor)
            } else 1.0f
            val collectorSpeed = if (isEvading) {
                baseCollectorSpeed * 1.24f
            } else {
                (baseCollectorSpeed * approachScale).coerceAtLeast(1.35f)
            }
            val collectorTurnRate = (if (isEvading) 340f else 320f) * mod.turnRateMult.coerceAtLeast(0.92f)

            val flight = stepShipFlight(
                x = col.x,
                y = col.y,
                vx = col.vx,
                vy = col.vy,
                angleDeg = col.angleDeg,
                targetAngleDeg = desiredHeading,
                desiredSpeed = collectorSpeed,
                turnRateDegPerSec = collectorTurnRate,
                accelRate = 7.5f,
                dt = dt
            )
            col = col.copy(
                x = flight.x,
                y = flight.y,
                vx = flight.vx,
                vy = flight.vy,
                angleDeg = flight.angleDeg
            )

            // Scoop up any floating salvage drop along flight path
            val dropIter = salvageDrops.iterator()
            while (dropIter.hasNext()) {
                val drop = dropIter.next()
                if (pointToSegmentDist(drop.x, drop.y, prevCx, prevCy, col.x, col.y) <= 0.50f) {
                    dropIter.remove()
                    col = col.copy(
                        cargoMetal = col.cargoMetal + drop.metal,
                        cargoElectronics = col.cargoElectronics + drop.electronics,
                        cargoAlienTech = col.cargoAlienTech + drop.alienTech,
                        cargoCount = col.cargoCount + 1,
                        grabFlashSec = 0.22f
                    )
                    spawnExplosionParticles(drop.x, drop.y, 4, particles)
                }
            }

            // Deliver cargo or shelter in Mothership bay when returning
            if (!shouldFetchMore && pointToSegmentDist(coreX, coreY, prevCx, prevCy, col.x, col.y) <= 0.68f) {
                if (col.hasCargo) {
                    metalGain += col.cargoMetal
                    elecGain += col.cargoElectronics
                    xenoGain += col.cargoAlienTech
                    audio.playCollectScrap()
                    val popup = buildString {
                        if (col.cargoMetal > 0) append("+${col.cargoMetal}M")
                        if (col.cargoElectronics > 0) {
                            if (isNotEmpty()) append(" ")
                            append("+${col.cargoElectronics}E")
                        }
                        if (col.cargoAlienTech > 0) {
                            if (isNotEmpty()) append(" ")
                            append("+${col.cargoAlienTech}X!")
                        }
                    }
                    if (popup.isNotEmpty()) {
                        texts.add(
                            FloatingTextFx(
                                id = nextEntityId++,
                                x = coreX,
                                y = coreY - 0.55f,
                                text = popup,
                                lifeSec = 0.95f
                            )
                        )
                    }
                }
                val anySafeRemaining = salvageDrops.any { isDropSafe(it, minClearance = 2.25f) }
                col = if (!anySafeRemaining) {
                    col.copy(
                        x = coreX,
                        y = coreY,
                        vx = 0f,
                        vy = 0f,
                        isDocked = true,
                        cargoMetal = 0,
                        cargoElectronics = 0,
                        cargoAlienTech = 0,
                        cargoCount = 0
                    )
                } else {
                    col.copy(
                        cargoMetal = 0,
                        cargoElectronics = 0,
                        cargoAlienTech = 0,
                        cargoCount = 0
                    )
                }
            }
        }

        val finalEnemies = enemyMap.values.toList()
        val remainingHostilesCount = spawnQueue.size + finalEnemies.size
        val outcome = when {
            hullHp <= 0 -> BattleOutcome.DEFEAT
            spawnQueue.isEmpty() && pendingSwarmTriggerSec == null && finalEnemies.isEmpty() && elapsedSec >= 5f &&
                salvageDrops.isEmpty() && !col.hasCargo -> BattleOutcome.VICTORY
            else -> BattleOutcome.ONGOING
        }

        // Strict 3-star FLAWLESS requirement: zero hull damage taken, zero guns destroyed, zero breaches.
        val stars = if (outcome == BattleOutcome.VICTORY) {
            val ratio = hullHp.toFloat() / state.maxHullHp.toFloat()
            when {
                hullDamageTaken == 0 && weaponsLost == 0 && enemiesBreached == 0 -> 3
                ratio >= 0.70f && weaponsLost <= 1 -> 2
                else -> 1
            }
        } else 0

        val bonusMetal = state.mission.effectiveBonusMetal(state.ngPlusLevel)
        val bonusElec = state.mission.effectiveBonusElectronics(state.ngPlusLevel)
        val totalMetal = state.earnedMetal + metalGain + if (outcome == BattleOutcome.VICTORY) bonusMetal else 0
        val totalElec = state.earnedElectronics + elecGain + if (outcome == BattleOutcome.VICTORY) bonusElec else 0
        val totalXeno = state.earnedAlienTech + xenoGain
        val totalScore = state.score + scoreGain + if (outcome == BattleOutcome.VICTORY) hullHp * 60 else 0
        var nextDeployMetal = state.deployMetal + metalGain
        var nextDeployElec = state.deployElectronics + elecGain

        if (outcome != BattleOutcome.ONGOING && state.outcome == BattleOutcome.ONGOING) {
            val isVictory = outcome == BattleOutcome.VICTORY
            val survivingEquipped = finalWeapons.map { it.toEquippedSlot() }
            if (isVictory) {
                nextDeployMetal += bonusMetal
                nextDeployElec += bonusElec
            } else {
                val lostMetal = (totalMetal * 0.3f).roundToInt()
                val lostElec = (totalElec * 0.3f).roundToInt()
                nextDeployMetal = (nextDeployMetal - lostMetal).coerceAtLeast(0)
                nextDeployElec = (nextDeployElec - lostElec).coerceAtLeast(0)
                if (survivingEquipped.isEmpty()) {
                    nextDeployMetal = maxOf(nextDeployMetal, 50)
                    nextDeployElec = maxOf(nextDeployElec, 25)
                }
            }
            val finalAlien = (state.bankedAlienTechAtStart + totalXeno).coerceAtLeast(0)
            // On victory, persist exact remaining Mothership HP across sectors & galaxies;
            // on defeat, emergency rebuild restores hull HP so the player can relaunch.
            val persistedHullHp = if (isVictory) hullHp.coerceIn(1, state.maxHullHp) else state.maxHullHp
            val addedTotalKills = killsByType.values.sum()
            val finalMissionId = MissionCatalog.missions.last().id

            // Update in-memory campaign immediately so NEXT SECTOR / STATION HUB sees exact state right away
            _campaign.update { cur ->
                val nextUnlocked = if (isVictory) {
                    maxOf(cur.highestUnlockedMission, (state.mission.id + 1).coerceAtMost(MissionCatalog.missions.size))
                } else cur.highestUnlockedMission
                val nextStars = if (isVictory && stars > (cur.starsByMission[state.mission.id] ?: 0)) {
                    cur.starsByMission + (state.mission.id to stars)
                } else cur.starsByMission
                val nextBest = if (isVictory && totalScore > (cur.bestScoreByMission[state.mission.id] ?: 0)) {
                    cur.bestScoreByMission + (state.mission.id to totalScore)
                } else cur.bestScoreByMission
                val mergedKills = cur.killsByType.toMutableMap().apply {
                    killsByType.forEach { (type, count) ->
                        if (count > 0) put(type, (get(type) ?: 0) + count)
                    }
                }
                val nextClears = if (isVictory && state.mission.id == finalMissionId) cur.campaignClears + 1 else cur.campaignClears
                cur.copy(
                    scrapMetal = nextDeployMetal,
                    scrapElectronics = nextDeployElec,
                    alienTech = finalAlien,
                    currentHullHp = persistedHullHp,
                    equippedWeapons = survivingEquipped,
                    highestUnlockedMission = nextUnlocked,
                    starsByMission = nextStars,
                    bestScoreByMission = nextBest,
                    totalKills = cur.totalKills + addedTotalKills,
                    killsByType = mergedKills,
                    campaignClears = nextClears
                )
            }

            viewModelScope.launch {
                repo.recordBattleOutcomeAndShipState(
                    missionId = state.mission.id,
                    victory = isVictory,
                    starsEarned = stars,
                    score = totalScore,
                    finalMetal = nextDeployMetal,
                    finalElectronics = nextDeployElec,
                    finalAlienTech = finalAlien,
                    finalHullHp = persistedHullHp,
                    survivingWeapons = survivingEquipped,
                    addedKillsByType = killsByType.toMap()
                )
            }
        }

        val cappedParticles = if (particles.size > 240) particles.takeLast(240) else particles

        _battle.update {
            it.copy(
                deployMetal = nextDeployMetal,
                deployElectronics = nextDeployElec,
                earnedMetal = totalMetal,
                earnedElectronics = totalElec,
                earnedAlienTech = totalXeno,
                hullHp = hullHp,
                hullDamageTaken = hullDamageTaken,
                weaponsLost = weaponsLost,
                enemiesBreached = enemiesBreached,
                killsByTypeThisMission = if (outcome != BattleOutcome.ONGOING) emptyMap() else killsByType.toMap(),
                score = totalScore,
                missionElapsedSec = elapsedSec,
                totalHostiles = totalHostiles,
                remainingHostiles = remainingHostilesCount,
                isScannerLull = isScannerLull,
                barrageCharge = (it.barrageCharge + barrageGain).coerceAtMost(100),
                alienAlertTimerSec = alienAlertSec,
                swarmAlertTimerSec = swarmAlertSec,
                swarmTriggered = swarmTriggered,
                crtStaticTimerSec = crtStaticSec,
                hullShakeTimerSec = hullShake,
                weapons = finalWeapons,
                mines = survivingMines,
                escorts = updatedEscorts,
                enemies = finalEnemies,
                salvageDrops = salvageDrops,
                collector = col,
                projectiles = survivingProjectiles,
                enemyBolts = survivingBolts,
                beams = beams,
                rings = rings,
                explosions = explosions,
                particles = cappedParticles,
                floatingTexts = texts,
                outcome = outcome,
                starsEarned = stars
            )
        }
    }

    private fun pickTargetByPriority(
        inRange: List<ActiveEnemy>,
        priority: TargetPriority,
        wx: Float,
        wy: Float,
        coreX: Float,
        coreY: Float
    ): ActiveEnemy? = when (priority) {
        TargetPriority.FIRST -> inRange.minByOrNull { hypot(it.x - coreX, it.y - coreY) }
        TargetPriority.STRONG -> inRange.maxByOrNull { it.hp + it.shieldHp }
        TargetPriority.CLOSE -> inRange.minByOrNull { hypot(it.x - wx, it.y - wy) }
    }

    private fun chooseEnemyWeaponTarget(
        type: EnemyType,
        ex: Float,
        ey: Float,
        weapons: List<MountedWeapon>
    ): Int? {
        if (weapons.isEmpty()) return null
        val gunChance = when (type) {
            EnemyType.GUNSHIP -> 0.55f
            EnemyType.RAMMER -> 0.38f
            EnemyType.SWARM_DRONE -> 0.30f
            EnemyType.SHIELD_CARRIER -> 0.32f
            EnemyType.ALIEN_VISITOR -> 0f
        }
        if (Random.nextFloat() > gunChance) return null
        val nearest = weapons.sortedBy { hypot(it.pos.x - ex, it.pos.y - ey) }.take(2)
        return nearest.random().slotIndex
    }

    private fun computeDrops(
        type: EnemyType,
        salvageMultiplier: Float,
        sectorDropMult: Float = 1.0f
    ): Triple<Int, Int, Int> {
        val cappedMult = salvageMultiplier.coerceIn(0.10f, 1.00f)
        val metal = (type.metalDrop * cappedMult * sectorDropMult).roundToInt().coerceAtLeast(1)
        val elec = (type.electronicsDrop * cappedMult * sectorDropMult).roundToInt().coerceAtLeast(0)
        val xeno = if (type == EnemyType.ALIEN_VISITOR) {
            1
        } else if (Random.nextFloat() < type.alienTechChance) {
            1
        } else 0
        return Triple(metal, elec, xeno)
    }

    private fun createEnemySpawn(
        type: EnemyType,
        ship: MothershipTierSpec,
        coreX: Float,
        coreY: Float,
        activeWeapons: List<MountedWeapon>,
        speedMult: Float = 1.0f,
        hpScale: Float = 1.0f
    ): ActiveEnemy {
        val cols = ship.cols.toFloat()
        val rows = ship.rows.toFloat()
        val spawnSpeed = type.speedCellsPerSec * speedMult
        val scaledHp = (type.maxHp * hpScale).roundToInt().coerceAtLeast(type.maxHp)
        val scaledShield = if (type.maxShield > 0) {
            (type.maxShield * (1f + (hpScale - 1f) * 0.85f)).roundToInt().coerceAtLeast(type.maxShield)
        } else 0

        if (type == EnemyType.ALIEN_VISITOR) {
            val fromLeft = Random.nextBoolean()
            val topLane = Random.nextBoolean()
            val startX = if (fromLeft) -0.4f else cols + 0.4f
            val endX = if (fromLeft) cols + 0.6f else -0.6f
            val startY = if (topLane) 0.9f + Random.nextFloat() * 0.8f else rows - 0.9f - Random.nextFloat() * 0.8f
            val endY = if (topLane) 0.9f + Random.nextFloat() * 1.1f else rows - 0.9f - Random.nextFloat() * 1.1f
            val initialAngle = normalizeAngleDeg(angleDegrees(startX, startY, endX, endY))
            val (fx, fy) = headingToUnitVector(initialAngle)
            return ActiveEnemy(
                id = nextEntityId++,
                type = type,
                x = startX,
                y = startY,
                vx = fx * spawnSpeed,
                vy = fy * spawnSpeed,
                angleDeg = initialAngle,
                hp = scaledHp,
                maxHp = scaledHp,
                shieldHp = scaledShield,
                maxShieldHp = scaledShield,
                escapeTargetX = endX,
                escapeTargetY = endY,
                flankSign = if (Random.nextBoolean()) 1f else -1f
            )
        }

        val edge = Random.nextInt(4)
        val (sx, sy) = when (edge) {
            0 -> (Random.nextFloat() * cols) to -0.4f
            1 -> (Random.nextFloat() * cols) to (rows + 0.4f)
            2 -> -0.4f to (Random.nextFloat() * rows)
            else -> (cols + 0.4f) to (Random.nextFloat() * rows)
        }

        val initialGunTarget = chooseEnemyWeaponTarget(type, sx, sy, activeWeapons)
        val initialAngle = normalizeAngleDeg(angleDegrees(sx, sy, coreX, coreY))
        val (fx, fy) = headingToUnitVector(initialAngle)

        return ActiveEnemy(
            id = nextEntityId++,
            type = type,
            x = sx,
            y = sy,
            vx = fx * spawnSpeed,
            vy = fy * spawnSpeed,
            angleDeg = initialAngle,
            hp = scaledHp,
            maxHp = scaledHp,
            shieldHp = scaledShield,
            maxShieldHp = scaledShield,
            targetSlotIndex = initialGunTarget,
            orbitDir = if (Random.nextBoolean()) 1f else -1f,
            standoffRadius = 2.55f + Random.nextFloat() * 0.40f,
            fireCooldownSec = 1.2f + Random.nextFloat() * 1.1f,
            flankSign = if (Random.nextBoolean()) 1f else -1f,
            retargetCooldownSec = 2.0f + Random.nextFloat() * 2.5f
        )
    }

    private fun spawnMuzzleSparks(
        x: Float,
        y: Float,
        angleDeg: Float,
        count: Int,
        out: MutableList<PixelParticle>
    ) {
        val baseRad = Math.toRadians((angleDeg - 90f).toDouble()).toFloat()
        for (i in 0 until count) {
            val spread = (Random.nextFloat() - 0.5f) * 0.65f
            val a = baseRad + spread
            val spd = 2.2f + Random.nextFloat() * 3.0f
            val life = 0.09f + Random.nextFloat() * 0.11f
            out.add(
                PixelParticle(
                    x = x + cos(baseRad) * 0.25f,
                    y = y + sin(baseRad) * 0.25f,
                    vx = cos(a) * spd,
                    vy = sin(a) * spd,
                    lifeSec = life,
                    maxLifeSec = life,
                    sizePx = (2.5f + Random.nextFloat() * 2.5f),
                    shade = 0
                )
            )
        }
    }

    private fun createSalvageDrop(
        x: Float,
        y: Float,
        metal: Int,
        electronics: Int,
        alienTech: Int,
        ship: MothershipTierSpec
    ): SalvageDrop {
        val driftAngle = Random.nextFloat() * (2f * PI.toFloat())
        val driftSpd = 0.35f + Random.nextFloat() * 0.55f
        return SalvageDrop(
            id = nextEntityId++,
            x = x.coerceIn(0.6f, ship.cols - 0.6f),
            y = y.coerceIn(0.6f, ship.rows - 0.6f),
            vx = cos(driftAngle) * driftSpd,
            vy = sin(driftAngle) * driftSpd,
            rotationDeg = Random.nextFloat() * 360f,
            spinDegPerSec = (if (Random.nextBoolean()) 1f else -1f) * (28f + Random.nextFloat() * 48f),
            metal = metal,
            electronics = electronics,
            alienTech = alienTech
        )
    }

    private fun spawnShipExplosion(
        x: Float,
        y: Float,
        scale: Float,
        particles: MutableList<PixelParticle>,
        explosions: MutableList<ExplosionFx>
    ) {
        val blastLife = 0.34f + 0.08f * scale
        explosions.add(
            ExplosionFx(
                id = nextEntityId++,
                x = x,
                y = y,
                maxRadius = 0.62f * scale,
                lifeSec = blastLife,
                maxLifeSec = blastLife
            )
        )

        // Billowing smoke clouds that expand and linger after the flash
        val smokeCount = (7 * scale).roundToInt().coerceIn(5, 13)
        for (i in 0 until smokeCount) {
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val spd = (0.35f + Random.nextFloat() * 1.15f) * scale
            val life = 0.68f + Random.nextFloat() * 0.58f
            particles.add(
                PixelParticle(
                    x = x + cos(angle) * 0.08f,
                    y = y + sin(angle) * 0.08f,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    lifeSec = life,
                    maxLifeSec = life,
                    sizePx = (7.5f + Random.nextFloat() * 6.5f) * scale,
                    shade = Random.nextInt(2),
                    kind = ParticleKind.SMOKE
                )
            )
        }

        // Warm fireburst embers
        val fireCount = (8 * scale).roundToInt().coerceIn(6, 14)
        for (i in 0 until fireCount) {
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val spd = (0.9f + Random.nextFloat() * 2.2f) * scale
            val life = 0.24f + Random.nextFloat() * 0.24f
            particles.add(
                PixelParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    lifeSec = life,
                    maxLifeSec = life,
                    sizePx = (4.2f + Random.nextFloat() * 3.8f) * scale,
                    shade = Random.nextInt(3),
                    kind = ParticleKind.FIRE
                )
            )
        }

        // Sharp metallic hull sparks
        val sparkCount = (6 * scale).roundToInt().coerceIn(4, 10)
        spawnExplosionParticles(x, y, sparkCount, particles)
    }

    private fun spawnExplosionParticles(
        x: Float,
        y: Float,
        count: Int,
        out: MutableList<PixelParticle>
    ) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val spd = 0.9f + Random.nextFloat() * 2.8f
            val life = 0.20f + Random.nextFloat() * 0.26f
            out.add(
                PixelParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    lifeSec = life,
                    maxLifeSec = life,
                    sizePx = (3 + Random.nextInt(5)).toFloat(),
                    shade = Random.nextInt(3),
                    kind = ParticleKind.SPARK
                )
            )
        }
    }

    private data class FlightStepResult(
        val x: Float,
        val y: Float,
        val vx: Float,
        val vy: Float,
        val angleDeg: Float,
        val fwdX: Float,
        val fwdY: Float
    )

    private fun normalizeAngleDeg(angle: Float): Float {
        var a = angle % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    private fun headingToUnitVector(angleDeg: Float): Pair<Float, Float> {
        val rad = Math.toRadians((angleDeg - 90f).toDouble()).toFloat()
        return cos(rad) to sin(rad)
    }

    private fun steerAwayFromEdges(
        x: Float,
        y: Float,
        desiredAngleDeg: Float,
        cols: Float,
        rows: Float,
        margin: Float = 0.85f
    ): Float {
        var pushX = 0f
        var pushY = 0f
        if (x < margin) pushX += ((margin - x) / margin).coerceIn(0f, 1.5f)
        if (x > cols - margin) pushX -= ((x - (cols - margin)) / margin).coerceIn(0f, 1.5f)
        if (y < margin) pushY += ((margin - y) / margin).coerceIn(0f, 1.5f)
        if (y > rows - margin) pushY -= ((y - (rows - margin)) / margin).coerceIn(0f, 1.5f)
        if (pushX == 0f && pushY == 0f) return desiredAngleDeg
        val (dx, dy) = headingToUnitVector(desiredAngleDeg)
        return normalizeAngleDeg(angleDegrees(0f, 0f, dx + pushX * 2.2f, dy + pushY * 2.2f))
    }

    private fun stepShipFlight(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        angleDeg: Float,
        targetAngleDeg: Float,
        desiredSpeed: Float,
        turnRateDegPerSec: Float,
        accelRate: Float,
        dt: Float
    ): FlightStepResult {
        val deltaAngle = normalizeAngleDeg(targetAngleDeg - angleDeg)
        val maxTurn = turnRateDegPerSec * dt
        val newAngle = normalizeAngleDeg(angleDeg + deltaAngle.coerceIn(-maxTurn, maxTurn))
        val (fwdX, fwdY) = headingToUnitVector(newAngle)

        val curSpeed = hypot(vx, vy)
        val targetSpd = desiredSpeed.coerceAtLeast(0.35f)
        val maxSpeedChange = accelRate * dt
        val newSpeed = if (curSpeed < 0.05f) {
            targetSpd
        } else {
            curSpeed + (targetSpd - curSpeed).coerceIn(-maxSpeedChange, maxSpeedChange)
        }

        val newVx = fwdX * newSpeed
        val newVy = fwdY * newSpeed
        return FlightStepResult(
            x = x + newVx * dt,
            y = y + newVy * dt,
            vx = newVx,
            vy = newVy,
            angleDeg = newAngle,
            fwdX = fwdX,
            fwdY = fwdY
        )
    }

    private fun pointToSegmentDist(
        px: Float,
        py: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-6f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = x1 + t * dx
        val projY = y1 + t * dy
        return hypot(px - projX, py - projY)
    }

    private fun angleDegrees(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val rad = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
        return Math.toDegrees(rad).toFloat() + 90f
    }

    override fun onCleared() {
        super.onCleared()
        stopBattleLoop()
        audio.release()
    }
}
