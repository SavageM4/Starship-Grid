package com.example.game

import kotlin.math.roundToInt

enum class WeaponClass(val label: String) {
    TURRET("TURRET"),
    CANNON("CANNON"),
    LAUNCHER("LAUNCHER")
}

enum class WeaponType(
    val code: String,
    val displayName: String,
    val weaponClass: WeaponClass,
    val metalCost: Int,
    val electronicsCost: Int,
    val rangeCells: Float,
    val burstShots: Int,           // >0 for burst/single weapons; 0 for continuous-fire heat weapons
    val fireIntervalSec: Float,    // interval between shots inside a burst or continuous fire
    val maxContinuousFireSec: Float, // continuous-fire heat budget before overheat (for Gatling/lasers)
    val cooldownSec: Float,        // cooldown after burst / shot / overheat
    val baseDamage: Int,
    val salvageIntegrity: Float,   // Capped <= 1.00; baseline 0.95 scales down as damage increases
    val roleLabel: String,
    val description: String
) {
    PULSE_TURRET(
        code = "AUT",
        displayName = "AUTOCANNON",
        weaponClass = WeaponClass.TURRET,
        metalCost = 50,
        electronicsCost = 25,
        rangeCells = 4.0f,
        burstShots = 3,
        fireIntervalSec = 0.33f, // 3 shots/sec
        maxContinuousFireSec = 0f,
        cooldownSec = 2.0f,
        baseDamage = 12, // 3 shots = 36 dmg -> kills 32 HP Rust Drone in 3 shots
        salvageIntegrity = 0.95f,
        roleLabel = "95% LOOT",
        description = "3-round kinetic burst (3 shots/sec, 2s cooldown). Downs Rust Drones in 3 hits; 95% salvage."
    ),
    STASIS_TURRET(
        code = "ARC",
        displayName = "ARC STASIS",
        weaponClass = WeaponClass.TURRET,
        metalCost = 50,
        electronicsCost = 35,
        rangeCells = 4.8f,
        burstShots = 1,
        fireIntervalSec = 0.25f,
        maxContinuousFireSec = 0f,
        cooldownSec = 10.0f,
        baseDamage = 8,
        salvageIntegrity = 0.95f,
        roleLabel = "EMP JAM",
        description = "Lightning bolt that jams enemy weapons for 5.5s (10s cooldown) while ships keep flying; 95% salvage."
    ),
    MINE_LAUNCHER(
        code = "MNE",
        displayName = "MINE LAUNCHER",
        weaponClass = WeaponClass.LAUNCHER,
        metalCost = 75,
        electronicsCost = 40,
        rangeCells = 4.4f,
        burstShots = 5,
        fireIntervalSec = 0.18f,
        maxContinuousFireSec = 0f,
        cooldownSec = 12.0f,
        baseDamage = 38,
        salvageIntegrity = 0.75f,
        roleLabel = "AREA MINES",
        description = "Deploys a wide batch of 5 compact proximity mines on a long 12s cooldown; 75% salvage."
    ),
    FLAK_CANNON(
        code = "FLK",
        displayName = "FLAK CANNON",
        weaponClass = WeaponClass.CANNON,
        metalCost = 100,
        electronicsCost = 50,
        rangeCells = 6.2f,
        burstShots = 1,
        fireIntervalSec = 0.25f,
        maxContinuousFireSec = 0f,
        cooldownSec = 2.6f,
        baseDamage = 48,
        salvageIntegrity = 0.60f,
        roleLabel = "LONG RANGE",
        description = "Heavy long-range artillery cannon. Slower tracking misses fast targets more often, heavy blast; 60% salvage."
    ),
    GATLING_GUN(
        code = "GAT",
        displayName = "GATLING GUN",
        weaponClass = WeaponClass.TURRET,
        metalCost = 125,
        electronicsCost = 50,
        rangeCells = 3.2f,
        burstShots = 0, // Continuous fire until heat limit
        fireIntervalSec = 0.11f,
        maxContinuousFireSec = 3.2f,
        cooldownSec = 2.8f,
        baseDamage = 6, // Scales up to 16 dmg at point-blank range
        salvageIntegrity = 0.85f,
        roleLabel = "CLOSE BURST",
        description = "Close-range rapid rotary gun. Deals up to 2.7x damage point-blank; overheats after 3.2s continuous fire; 85% salvage."
    ),
    RAIL_CANNON(
        code = "RLG",
        displayName = "RAIL CANNON",
        weaponClass = WeaponClass.CANNON,
        metalCost = 150,
        electronicsCost = 75,
        rangeCells = 6.6f,
        burstShots = 1,
        fireIntervalSec = 0.25f,
        maxContinuousFireSec = 0f,
        cooldownSec = 6.5f,
        baseDamage = 155,
        salvageIntegrity = 0.20f,
        roleLabel = "ANTI-HEAVY",
        description = "Near-100% accurate hyper-velocity heavy shot for heavies & bosses. Long 6.5s cooldown; 20% salvage."
    );

    val isContinuousHeat: Boolean get() = burstShots == 0
}

enum class EnemyAttackStyle(val label: String) {
    RAM("KAMIKAZE RAM"),
    RANGED("STANDOFF GUN"),
    SHIELD("AEGIS BUBBLE"),
    SWARM("PACK RUSH"),
    INCURSION("XENO ANOMALY")
}

enum class EnemyType(
    val code: String,
    val displayName: String,
    val attackStyle: EnemyAttackStyle,
    val maxHp: Int,
    val maxShield: Int,
    val speedCellsPerSec: Float,
    val metalDrop: Int,
    val electronicsDrop: Int,
    val alienTechChance: Float,
    val hullDamage: Int,
    val description: String
) {
    SWARM_DRONE(
        code = "DRN-01",
        displayName = "RUST DRONE",
        attackStyle = EnemyAttackStyle.SWARM,
        maxHp = 32,
        maxShield = 0,
        speedCellsPerSec = 1.48f,
        metalDrop = 4,
        electronicsDrop = 2,
        alienTechChance = 0f,
        hullDamage = 1,
        description = "Weakest pawn scout weaving toward weapons or hull. Falls to 3 Autocannon hits early."
    ),
    RAMMER(
        code = "RAM-02",
        displayName = "BREACH RAMMER",
        attackStyle = EnemyAttackStyle.RAM,
        maxHp = 78,
        maxShield = 0,
        speedCellsPerSec = 1.75f,
        metalDrop = 7,
        electronicsDrop = 3,
        alienTechChance = 0.02f,
        hullDamage = 2,
        description = "Kamikaze prow-ship. Flanks and slams fighters, guns, or hull."
    ),
    GUNSHIP(
        code = "GUN-03",
        displayName = "VULTURE GUNSHIP",
        attackStyle = EnemyAttackStyle.RANGED,
        maxHp = 108,
        maxShield = 0,
        speedCellsPerSec = 1.15f,
        metalDrop = 10,
        electronicsDrop = 5,
        alienTechChance = 0.04f,
        hullDamage = 1,
        description = "Strafes at medium range shooting guns & hull. Jam its weapons with Arc Stasis."
    ),
    SHIELD_CARRIER(
        code = "SHD-04",
        displayName = "BARRIER BARGE",
        attackStyle = EnemyAttackStyle.SHIELD,
        maxHp = 245,
        maxShield = 125,
        speedCellsPerSec = 0.66f,
        metalDrop = 18,
        electronicsDrop = 10,
        alienTechChance = 0.14f,
        hullDamage = 3,
        description = "Heavy armored barge projecting a shield bubble. Prime target for Rail Cannons."
    ),
    ALIEN_VISITOR(
        code = "XEN-99",
        displayName = "XENO PHANTOM",
        attackStyle = EnemyAttackStyle.INCURSION,
        maxHp = 150,
        maxShield = 60,
        speedCellsPerSec = 1.70f,
        metalDrop = 14,
        electronicsDrop = 10,
        alienTechChance = 1.0f, // Guaranteed Alien Tech if destroyed before escaping
        hullDamage = 0,
        description = "Rare alien probe darting across the perimeter. Destroy fast for guaranteed Alien Tech."
    )
}

enum class EscortStance(val code: String, val label: String, val summary: String) {
    ATTACK("ATK", "ATTACK", "Fighters break out to chase hostiles & Xeno anomalies across space"),
    DEFEND("DEF", "DEFEND", "Fighters run tight mini-patrols guarding Mothership & guns"),
    STATIONARY("HOLD", "STATIONARY", "Fighters patrol around a tapped sector coordinate"),
    MOBILE("PATROL", "PATROL", "Fighters sweep wide outer loops to intercept & distract enemies")
}

enum class AlienModule(
    val code: String,
    val displayName: String,
    val alienTechCost: Int,
    val electronicsCost: Int,
    val bonusSummary: String
) {
    SHIELD_BREAKER(
        code = "X-SHD",
        displayName = "PHASE BREAKER",
        alienTechCost = 2,
        electronicsCost = 40,
        bonusSummary = "+65% weapon & fighter damage vs Shield Carriers and barriers"
    ),
    INTERCEPTOR_LOCK(
        code = "X-LCK",
        displayName = "GHOST OPTICS",
        alienTechCost = 2,
        electronicsCost = 45,
        bonusSummary = "+45% damage vs Ranged Gunships and Xeno Phantoms"
    ),
    RAMMER_REPULSOR(
        code = "X-RPL",
        displayName = "HULL REPULSOR",
        alienTechCost = 3,
        electronicsCost = 55,
        bonusSummary = "-35% Mothership & turret damage from Kamikaze Rammers"
    ),
    VAPORIZER_RECOVERY(
        code = "X-RCV",
        displayName = "MAG-COLLECTOR",
        alienTechCost = 3,
        electronicsCost = 60,
        bonusSummary = "+20% loot recovery on heavy-damage weapons (up to 100% cap)"
    )
}

data class ShipCoord(val x: Float, val y: Float)

data class MothershipTierSpec(
    val tier: Int,
    val title: String,
    val subtitle: String,
    val cols: Int,
    val rows: Int,
    val baseHullHp: Int,
    val maxEscortCapacity: Int,
    val metalCraftCost: Int,
    val electronicsCraftCost: Int,
    val corePos: ShipCoord,
    val hardpoints: List<ShipCoord>
)

object MothershipCatalog {
    // 15 x 10 zoomed-out space arena; Mothership sits statically in deep space centered at (7.2, 5.0).
    val tiers: List<MothershipTierSpec> = listOf(
        MothershipTierSpec(
            tier = 1,
            title = "MK-I REMNANT HULK",
            subtitle = "Tapered salvage frigate with 6 modular weapon bays",
            cols = 15,
            rows = 10,
            baseHullHp = 12,
            maxEscortCapacity = 1,
            metalCraftCost = 0,
            electronicsCraftCost = 0,
            corePos = ShipCoord(7.2f, 5.0f),
            hardpoints = listOf(
                ShipCoord(5.6f, 3.55f),
                ShipCoord(5.6f, 6.45f),
                ShipCoord(7.1f, 3.85f),
                ShipCoord(7.1f, 6.15f),
                ShipCoord(8.5f, 4.35f),
                ShipCoord(8.5f, 5.65f)
            )
        ),
        MothershipTierSpec(
            tier = 2,
            title = "MK-II BASTION CRUISER",
            subtitle = "Swept wing modules & reinforced bow expand to 9 bays",
            cols = 15,
            rows = 10,
            baseHullHp = 16,
            maxEscortCapacity = 2,
            metalCraftCost = 520,
            electronicsCraftCost = 280,
            corePos = ShipCoord(7.2f, 5.0f),
            hardpoints = listOf(
                ShipCoord(5.4f, 2.95f),
                ShipCoord(5.4f, 7.05f),
                ShipCoord(5.8f, 4.05f),
                ShipCoord(5.8f, 5.95f),
                ShipCoord(7.4f, 3.65f),
                ShipCoord(7.4f, 6.35f),
                ShipCoord(8.8f, 4.25f),
                ShipCoord(8.8f, 5.75f),
                ShipCoord(9.9f, 5.00f)
            )
        ),
        MothershipTierSpec(
            tier = 3,
            title = "MK-III LEVIATHAN ARK",
            subtitle = "Twin-prow heavy battleship with 12 weapon modules",
            cols = 15,
            rows = 10,
            baseHullHp = 22,
            maxEscortCapacity = 3,
            metalCraftCost = 1250,
            electronicsCraftCost = 680,
            corePos = ShipCoord(7.1f, 5.0f),
            hardpoints = listOf(
                ShipCoord(5.1f, 2.75f),
                ShipCoord(5.1f, 7.25f),
                ShipCoord(5.6f, 3.90f),
                ShipCoord(5.6f, 6.10f),
                ShipCoord(7.0f, 3.35f),
                ShipCoord(7.0f, 6.65f),
                ShipCoord(8.3f, 3.85f),
                ShipCoord(8.3f, 6.15f),
                ShipCoord(9.6f, 3.35f),
                ShipCoord(9.6f, 6.65f),
                ShipCoord(9.9f, 4.45f),
                ShipCoord(9.9f, 5.55f)
            )
        )
    )

    fun tier(t: Int): MothershipTierSpec = tiers.firstOrNull { it.tier == t } ?: tiers.first()
}

data class WreckageDecor(
    val xFrac: Float,
    val yFrac: Float,
    val large: Boolean,
    val speedFactor: Float
)

data class SpawnBurst(
    val enemyType: EnemyType,
    val count: Int,
    val intervalSec: Float,
    val startAtSec: Float
)

data class GalaxyModifier(
    val code: String,
    val name: String,
    val summary: String,
    val shipSpeedMult: Float = 1.0f,
    val turnRateMult: Float = 1.0f,
    val weaponRangeMult: Float = 1.0f,
    val weaponCooldownMult: Float = 1.0f,
    val weaponDamageMult: Float = 1.0f,
    val extraAlienChance: Float = 0.25f
)

data class GalaxyDefinition(
    val id: Int,
    val code: String,
    val name: String,
    val subtitle: String,
    val modifier: GalaxyModifier
)

data class MissionDefinition(
    val id: Int,
    val galaxyId: Int,
    val sectorIndex: Int,
    val sectorsInGalaxy: Int,
    val code: String,
    val name: String,
    val subtitle: String,
    val dangerLabel: String,
    val durationSec: Float,
    val minDeployMetal: Int,
    val minDeployElectronics: Int,
    val bonusMetal: Int,
    val bonusElectronics: Int,
    val swarmChance: Float = 0f,
    val swarmDroneCount: Int = 0,
    val wreckage: List<WreckageDecor>,
    val alienIncursionTimesSec: List<Float>,
    val timeline: List<SpawnBurst>
) {
    /**
     * Progressive enemy HP & shield scaling across all 20 sectors + New Game+ cycles.
     * G1-1 stays 1.00x (Autocannon downs Rust Drone in 3 shots), then pressure ramps steadily.
     */
    fun enemyHpScale(ngPlusLevel: Int = 0): Float {
        val base = when (id) {
            1 -> 1.00f
            2 -> 1.14f
            3 -> 1.28f
            4 -> 1.45f
            5 -> 1.60f
            6 -> 1.76f
            7 -> 1.94f
            8 -> 2.12f
            9 -> 2.30f
            10 -> 2.50f
            11 -> 2.72f
            12 -> 2.95f
            13 -> 3.18f
            14 -> 3.42f
            15 -> 3.68f
            16 -> 3.95f
            17 -> 4.22f
            18 -> 4.52f
            19 -> 4.85f
            else -> 5.20f
        }
        val ngMult = 1f + ngPlusLevel.coerceAtLeast(0) * 0.25f
        return base * ngMult
    }

    /** Scales enemy attack damage against turrets and fighters as galaxies escalate. */
    fun enemyDamageScale(ngPlusLevel: Int = 0): Float {
        val base = when (galaxyId) {
            1 -> 1.00f + (sectorIndex - 1) * 0.08f
            2 -> 1.26f + (sectorIndex - 1) * 0.08f
            3 -> 1.54f + (sectorIndex - 1) * 0.09f
            4 -> 1.86f + (sectorIndex - 1) * 0.10f
            else -> 2.22f + (sectorIndex - 1) * 0.10f
        }
        return base * (1f + ngPlusLevel.coerceAtLeast(0) * 0.15f)
    }

    /** Faster Vulture Gunship firing cadence in deeper galaxies. */
    fun gunshipFireCooldownMult(ngPlusLevel: Int = 0): Float {
        val base = when (galaxyId) {
            1 -> 1.00f
            2 -> 0.85f
            3 -> 0.77f
            4 -> 0.70f
            else -> 0.64f
        }
        return (base - ngPlusLevel.coerceAtLeast(0) * 0.04f).coerceAtLeast(0.48f)
    }

    /** Tighter salvage payout multiplier at higher galaxies so endgame builds span the whole campaign. */
    fun sectorDropMult(ngPlusLevel: Int = 0): Float {
        val base = when (galaxyId) {
            1 -> 1.00f
            2 -> 0.90f
            3 -> 0.82f
            4 -> 0.76f
            else -> 0.72f
        }
        return base + ngPlusLevel.coerceAtLeast(0) * 0.08f
    }

    fun effectiveBonusMetal(ngPlusLevel: Int = 0): Int {
        val base = (24 + (id - 1) * 5).coerceAtMost(120)
        return (base * (1f + ngPlusLevel.coerceAtLeast(0) * 0.15f)).roundToInt()
    }

    fun effectiveBonusElectronics(ngPlusLevel: Int = 0): Int {
        val base = (12 + (id - 1) * 3).coerceAtMost(68)
        return (base * (1f + ngPlusLevel.coerceAtLeast(0) * 0.15f)).roundToInt()
    }
}

object MissionCatalog {
    private val defaultWreckage = listOf(
        WreckageDecor(0.08f, 0.14f, true, 0.7f),
        WreckageDecor(0.42f, 0.09f, false, 1.1f),
        WreckageDecor(0.88f, 0.15f, false, 0.9f),
        WreckageDecor(0.16f, 0.87f, false, 1.0f),
        WreckageDecor(0.74f, 0.89f, true, 0.65f),
        WreckageDecor(0.92f, 0.62f, false, 0.85f)
    )

    val galaxies: List<GalaxyDefinition> = listOf(
        GalaxyDefinition(
            id = 1,
            code = "GAL-01",
            name = "ASHEN REACH",
            subtitle = "Shattered outer colony lanes filled with scavenger packs",
            modifier = GalaxyModifier(
                code = "STD",
                name = "STANDARD VACUUM",
                summary = "Clear deep space — calibrated flight momentum and standard weapon cycling."
            )
        ),
        GalaxyDefinition(
            id = 2,
            code = "GAL-02",
            name = "SHROUD NEBULA",
            subtitle = "Choking particulate clouds and ambushing Vulture squadrons",
            modifier = GalaxyModifier(
                code = "ATM",
                name = "THICK ATMOSPHERE",
                summary = "Heavy gas drag — all ships fly 22% slower and carve wider turns.",
                shipSpeedMult = 0.78f,
                turnRateMult = 0.84f,
                extraAlienChance = 0.32f
            )
        ),
        GalaxyDefinition(
            id = 3,
            code = "GAL-03",
            name = "SOLAR FURNACE",
            subtitle = "Scorched stellar drift where heat pushes every weapon to its limit",
            modifier = GalaxyModifier(
                code = "HEAT",
                name = "SOLAR RADIATION",
                summary = "Thermal load — weapon cooldowns run 15% slower; ships fly 10% faster.",
                shipSpeedMult = 1.10f,
                weaponCooldownMult = 1.15f,
                extraAlienChance = 0.38f
            )
        ),
        GalaxyDefinition(
            id = 4,
            code = "GAL-04",
            name = "GRAVITY WELL",
            subtitle = "Collapsed binary starfield accelerating diving strike wings",
            modifier = GalaxyModifier(
                code = "GRAV",
                name = "HEAVY GRAVITY",
                summary = "High pull — ships bank 18% tighter and dive 12% faster; kinetic weapons deal +12% dmg.",
                shipSpeedMult = 1.12f,
                turnRateMult = 1.18f,
                weaponDamageMult = 1.12f,
                extraAlienChance = 0.45f
            )
        ),
        GalaxyDefinition(
            id = 5,
            code = "GAL-05",
            name = "THE VOID RIFT",
            subtitle = "Uncharted anomaly frontier swarming with armada dreadnoughts",
            modifier = GalaxyModifier(
                code = "RIFT",
                name = "RIFT OVERCHARGE",
                summary = "Space-time lensing — +12% weapon range, faster ships (+6%), and frequent Xeno signals.",
                shipSpeedMult = 1.06f,
                weaponRangeMult = 1.12f,
                extraAlienChance = 0.68f
            )
        )
    )

    val missions: List<MissionDefinition> = listOf(
        // ==================== GALAXY 1: ASHEN REACH (3 SUB-LEVELS) ====================
        MissionDefinition(
            id = 1,
            galaxyId = 1,
            sectorIndex = 1,
            sectorsInGalaxy = 3,
            code = "G1-1",
            name = "ASH BELT",
            subtitle = "Scavenger scouts & early rammers probing outer hull",
            dangerLabel = "LOW",
            durationSec = 82f,
            minDeployMetal = 100,
            minDeployElectronics = 50,
            bonusMetal = 35,
            bonusElectronics = 20,
            swarmChance = 0f,
            swarmDroneCount = 0,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(48f),
            timeline = listOf(
                SpawnBurst(EnemyType.SWARM_DRONE, 5, 1.6f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 5, 1.15f, startAtSec = 16.0f),
                SpawnBurst(EnemyType.RAMMER, 2, 2.5f, startAtSec = 20.0f),
                SpawnBurst(EnemyType.RAMMER, 3, 2.0f, startAtSec = 34.0f),
                SpawnBurst(EnemyType.GUNSHIP, 2, 2.6f, startAtSec = 38.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 7, 0.85f, startAtSec = 52.0f),
                SpawnBurst(EnemyType.GUNSHIP, 2, 2.2f, startAtSec = 56.0f),
                SpawnBurst(EnemyType.RAMMER, 3, 1.7f, startAtSec = 65.0f)
            )
        ),
        MissionDefinition(
            id = 2,
            galaxyId = 1,
            sectorIndex = 2,
            sectorsInGalaxy = 3,
            code = "G1-2",
            name = "GRAVEYARD DRIFT",
            subtitle = "Ranged Vulture gunships & first Barrier Barge sighting",
            dangerLabel = "MED",
            durationSec = 94f,
            minDeployMetal = 120,
            minDeployElectronics = 60,
            bonusMetal = 48,
            bonusElectronics = 26,
            swarmChance = 0.45f,
            swarmDroneCount = 18,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(44f),
            timeline = listOf(
                SpawnBurst(EnemyType.SWARM_DRONE, 6, 1.2f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.RAMMER, 3, 1.9f, startAtSec = 7.0f),
                SpawnBurst(EnemyType.GUNSHIP, 2, 2.2f, startAtSec = 19.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 7, 0.85f, startAtSec = 26.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 1, 1.0f, startAtSec = 42.0f),
                SpawnBurst(EnemyType.RAMMER, 4, 1.5f, startAtSec = 46.0f),
                SpawnBurst(EnemyType.GUNSHIP, 3, 1.8f, startAtSec = 62.0f),
                SpawnBurst(EnemyType.RAMMER, 4, 1.4f, startAtSec = 74.0f),
                SpawnBurst(EnemyType.GUNSHIP, 2, 2.0f, startAtSec = 78.0f)
            )
        ),
        MissionDefinition(
            id = 3,
            galaxyId = 1,
            sectorIndex = 3,
            sectorsInGalaxy = 3,
            code = "G1-3",
            name = "RUST CITADEL",
            subtitle = "Ashen Reach stronghold — high risk of mass drone swarm",
            dangerLabel = "HIGH",
            durationSec = 104f,
            minDeployMetal = 140,
            minDeployElectronics = 70,
            bonusMetal = 65,
            bonusElectronics = 36,
            swarmChance = 0.85f,
            swarmDroneCount = 24,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(56f),
            timeline = listOf(
                SpawnBurst(EnemyType.RAMMER, 3, 1.6f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.GUNSHIP, 2, 2.1f, startAtSec = 6.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 8, 0.75f, startAtSec = 18.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 1, 1.0f, startAtSec = 32.0f),
                SpawnBurst(EnemyType.GUNSHIP, 3, 1.8f, startAtSec = 36.0f),
                SpawnBurst(EnemyType.RAMMER, 5, 1.35f, startAtSec = 52.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.8f, startAtSec = 74.0f),
                SpawnBurst(EnemyType.RAMMER, 5, 1.25f, startAtSec = 78.0f),
                SpawnBurst(EnemyType.GUNSHIP, 3, 1.6f, startAtSec = 82.0f)
            )
        ),

        // ==================== GALAXY 2: SHROUD NEBULA (4 SUB-LEVELS — THICK ATMOSPHERE) ====================
        MissionDefinition(
            id = 4,
            galaxyId = 2,
            sectorIndex = 1,
            sectorsInGalaxy = 4,
            code = "G2-1",
            name = "MIST PERIMETER",
            subtitle = "Thick gas slows every hull — watch flanking gunships",
            dangerLabel = "MED",
            durationSec = 94f,
            minDeployMetal = 135,
            minDeployElectronics = 65,
            bonusMetal = 55,
            bonusElectronics = 32,
            swarmChance = 0f,
            swarmDroneCount = 0,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(48f),
            timeline = listOf(
                SpawnBurst(EnemyType.SWARM_DRONE, 7, 1.0f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.GUNSHIP, 2, 2.1f, startAtSec = 8.0f),
                SpawnBurst(EnemyType.RAMMER, 4, 1.6f, startAtSec = 24.0f),
                SpawnBurst(EnemyType.GUNSHIP, 3, 1.9f, startAtSec = 34.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 1, 1.0f, startAtSec = 50.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 9, 0.7f, startAtSec = 55.0f),
                SpawnBurst(EnemyType.RAMMER, 5, 1.4f, startAtSec = 72.0f),
                SpawnBurst(EnemyType.GUNSHIP, 3, 1.7f, startAtSec = 76.0f)
            )
        ),
        MissionDefinition(
            id = 5,
            galaxyId = 2,
            sectorIndex = 2,
            sectorsInGalaxy = 4,
            code = "G2-2",
            name = "SULFUR CURRENT",
            subtitle = "Armored barges escorting heavy standoff formations",
            dangerLabel = "MED+",
            durationSec = 102f,
            minDeployMetal = 150,
            minDeployElectronics = 75,
            bonusMetal = 65,
            bonusElectronics = 38,
            swarmChance = 0f,
            swarmDroneCount = 0,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(42f),
            timeline = listOf(
                SpawnBurst(EnemyType.GUNSHIP, 3, 1.9f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 8, 0.8f, startAtSec = 7.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 1, 1.0f, startAtSec = 22.0f),
                SpawnBurst(EnemyType.RAMMER, 5, 1.4f, startAtSec = 26.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.6f, startAtSec = 46.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.6f, startAtSec = 64.0f),
                SpawnBurst(EnemyType.RAMMER, 6, 1.25f, startAtSec = 70.0f),
                SpawnBurst(EnemyType.GUNSHIP, 3, 1.6f, startAtSec = 82.0f)
            )
        ),
        MissionDefinition(
            id = 6,
            galaxyId = 2,
            sectorIndex = 3,
            sectorsInGalaxy = 4,
            code = "G2-3",
            name = "AMBER VORTEX",
            subtitle = "Dense cloud pockets conceal sudden drone swarms",
            dangerLabel = "HIGH",
            durationSec = 108f,
            minDeployMetal = 165,
            minDeployElectronics = 80,
            bonusMetal = 75,
            bonusElectronics = 44,
            swarmChance = 0.55f,
            swarmDroneCount = 24,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(38f, 80f),
            timeline = listOf(
                SpawnBurst(EnemyType.RAMMER, 4, 1.5f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.GUNSHIP, 3, 1.7f, startAtSec = 6.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.6f, startAtSec = 22.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 10, 0.65f, startAtSec = 27.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.5f, startAtSec = 48.0f),
                SpawnBurst(EnemyType.RAMMER, 6, 1.2f, startAtSec = 64.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.4f, startAtSec = 80.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.4f, startAtSec = 86.0f)
            )
        ),
        MissionDefinition(
            id = 7,
            galaxyId = 2,
            sectorIndex = 4,
            sectorsInGalaxy = 4,
            code = "G2-4",
            name = "NEBULA HEART",
            subtitle = "Shroud Nebula climax — heavy barges & near-certain swarm",
            dangerLabel = "EXTREME",
            durationSec = 114f,
            minDeployMetal = 180,
            minDeployElectronics = 90,
            bonusMetal = 90,
            bonusElectronics = 52,
            swarmChance = 0.88f,
            swarmDroneCount = 28,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(42f, 86f),
            timeline = listOf(
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.2f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.5f, startAtSec = 6.0f),
                SpawnBurst(EnemyType.RAMMER, 6, 1.2f, startAtSec = 24.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 10, 0.6f, startAtSec = 30.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.2f, startAtSec = 52.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.4f, startAtSec = 58.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 3.0f, startAtSec = 82.0f),
                SpawnBurst(EnemyType.RAMMER, 7, 1.1f, startAtSec = 86.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.35f, startAtSec = 92.0f)
            )
        ),

        // ==================== GALAXY 3: SOLAR FURNACE (4 SUB-LEVELS — SOLAR RADIATION) ====================
        MissionDefinition(
            id = 8,
            galaxyId = 3,
            sectorIndex = 1,
            sectorsInGalaxy = 4,
            code = "G3-1",
            name = "CORONA RIM",
            subtitle = "Slower cooling and faster hostiles test weapon timing",
            dangerLabel = "HIGH",
            durationSec = 104f,
            minDeployMetal = 175,
            minDeployElectronics = 85,
            bonusMetal = 80,
            bonusElectronics = 46,
            swarmChance = 0f,
            swarmDroneCount = 0,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(46f),
            timeline = listOf(
                SpawnBurst(EnemyType.SWARM_DRONE, 9, 0.7f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.RAMMER, 5, 1.35f, startAtSec = 9.0f),
                SpawnBurst(EnemyType.GUNSHIP, 3, 1.6f, startAtSec = 24.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.4f, startAtSec = 40.0f),
                SpawnBurst(EnemyType.RAMMER, 6, 1.2f, startAtSec = 46.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.45f, startAtSec = 66.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.2f, startAtSec = 78.0f),
                SpawnBurst(EnemyType.RAMMER, 6, 1.15f, startAtSec = 82.0f)
            )
        ),
        MissionDefinition(
            id = 9,
            galaxyId = 3,
            sectorIndex = 2,
            sectorsInGalaxy = 4,
            code = "G3-2",
            name = "FLARE CORRIDOR",
            subtitle = "Fast kamikaze packs racing through solar interference",
            dangerLabel = "HIGH",
            durationSec = 110f,
            minDeployMetal = 190,
            minDeployElectronics = 92,
            bonusMetal = 90,
            bonusElectronics = 54,
            swarmChance = 0f,
            swarmDroneCount = 0,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(40f, 84f),
            timeline = listOf(
                SpawnBurst(EnemyType.RAMMER, 5, 1.3f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.5f, startAtSec = 7.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.2f, startAtSec = 24.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 12, 0.55f, startAtSec = 29.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.35f, startAtSec = 52.0f),
                SpawnBurst(EnemyType.RAMMER, 7, 1.1f, startAtSec = 58.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 3.0f, startAtSec = 78.0f),
                SpawnBurst(EnemyType.GUNSHIP, 5, 1.3f, startAtSec = 84.0f)
            )
        ),
        MissionDefinition(
            id = 10,
            galaxyId = 3,
            sectorIndex = 3,
            sectorsInGalaxy = 4,
            code = "G3-3",
            name = "CINDER WELL",
            subtitle = "Overheated barrels vs incoming multi-edge drone swarms",
            dangerLabel = "HIGH+",
            durationSec = 114f,
            minDeployMetal = 200,
            minDeployElectronics = 98,
            bonusMetal = 100,
            bonusElectronics = 60,
            swarmChance = 0.58f,
            swarmDroneCount = 28,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(44f, 88f),
            timeline = listOf(
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.45f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.RAMMER, 6, 1.2f, startAtSec = 6.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.0f, startAtSec = 24.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.35f, startAtSec = 44.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 2.9f, startAtSec = 62.0f),
                SpawnBurst(EnemyType.RAMMER, 8, 1.05f, startAtSec = 68.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.8f, startAtSec = 84.0f),
                SpawnBurst(EnemyType.GUNSHIP, 5, 1.25f, startAtSec = 89.0f)
            )
        ),
        MissionDefinition(
            id = 11,
            galaxyId = 3,
            sectorIndex = 4,
            sectorsInGalaxy = 4,
            code = "G3-4",
            name = "IRON ECLIPSE",
            subtitle = "Solar Furnace apex — coordinated barges & scorching swarm",
            dangerLabel = "EXTREME",
            durationSec = 120f,
            minDeployMetal = 215,
            minDeployElectronics = 105,
            bonusMetal = 115,
            bonusElectronics = 68,
            swarmChance = 0.90f,
            swarmDroneCount = 32,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(38f, 86f),
            timeline = listOf(
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 2.8f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.GUNSHIP, 4, 1.35f, startAtSec = 5.0f),
                SpawnBurst(EnemyType.RAMMER, 7, 1.05f, startAtSec = 22.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.8f, startAtSec = 42.0f),
                SpawnBurst(EnemyType.GUNSHIP, 5, 1.25f, startAtSec = 48.0f),
                SpawnBurst(EnemyType.RAMMER, 8, 1.0f, startAtSec = 70.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.7f, startAtSec = 88.0f),
                SpawnBurst(EnemyType.GUNSHIP, 6, 1.15f, startAtSec = 93.0f)
            )
        ),

        // ==================== GALAXY 4: GRAVITY WELL (4 SUB-LEVELS — HEAVY GRAVITY) ====================
        MissionDefinition(
            id = 12,
            galaxyId = 4,
            sectorIndex = 1,
            sectorsInGalaxy = 4,
            code = "G4-1",
            name = "TIDAL SHELF",
            subtitle = "High gravity accelerates diving rammers and boosts shells",
            dangerLabel = "HIGH",
            durationSec = 110f,
            minDeployMetal = 210,
            minDeployElectronics = 102,
            bonusMetal = 105,
            bonusElectronics = 62,
            swarmChance = 0f,
            swarmDroneCount = 0,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(44f, 84f),
            timeline = listOf(
                SpawnBurst(EnemyType.RAMMER, 6, 1.2f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 12, 0.55f, startAtSec = 8.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 3.0f, startAtSec = 26.0f),
                SpawnBurst(EnemyType.GUNSHIP, 5, 1.35f, startAtSec = 31.0f),
                SpawnBurst(EnemyType.RAMMER, 8, 1.0f, startAtSec = 54.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.8f, startAtSec = 76.0f),
                SpawnBurst(EnemyType.GUNSHIP, 5, 1.25f, startAtSec = 82.0f)
            )
        ),
        MissionDefinition(
            id = 13,
            galaxyId = 4,
            sectorIndex = 2,
            sectorsInGalaxy = 4,
            code = "G4-2",
            name = "CRUSH ORBIT",
            subtitle = "Tight-turning Vulture wings & armored barge walls",
            dangerLabel = "HIGH+",
            durationSec = 116f,
            minDeployMetal = 220,
            minDeployElectronics = 108,
            bonusMetal = 115,
            bonusElectronics = 68,
            swarmChance = 0f,
            swarmDroneCount = 0,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(40f, 88f),
            timeline = listOf(
                SpawnBurst(EnemyType.GUNSHIP, 5, 1.35f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 2, 2.8f, startAtSec = 6.0f),
                SpawnBurst(EnemyType.RAMMER, 8, 1.0f, startAtSec = 24.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.8f, startAtSec = 46.0f),
                SpawnBurst(EnemyType.GUNSHIP, 5, 1.25f, startAtSec = 52.0f),
                SpawnBurst(EnemyType.RAMMER, 9, 0.95f, startAtSec = 76.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.6f, startAtSec = 84.0f),
                SpawnBurst(EnemyType.GUNSHIP, 6, 1.15f, startAtSec = 90.0f)
            )
        ),
        MissionDefinition(
            id = 14,
            galaxyId = 4,
            sectorIndex = 3,
            sectorsInGalaxy = 4,
            code = "G4-3",
            name = "SINGULARITY GATE",
            subtitle = "Crushing gravity well with high late-sector swarm danger",
            dangerLabel = "EXTREME",
            durationSec = 120f,
            minDeployMetal = 235,
            minDeployElectronics = 115,
            bonusMetal = 125,
            bonusElectronics = 74,
            swarmChance = 0.62f,
            swarmDroneCount = 32,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(36f, 86f),
            timeline = listOf(
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.8f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.RAMMER, 7, 1.05f, startAtSec = 7.0f),
                SpawnBurst(EnemyType.GUNSHIP, 5, 1.25f, startAtSec = 26.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.7f, startAtSec = 48.0f),
                SpawnBurst(EnemyType.RAMMER, 9, 0.92f, startAtSec = 55.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 4, 2.5f, startAtSec = 84.0f),
                SpawnBurst(EnemyType.GUNSHIP, 6, 1.15f, startAtSec = 90.0f)
            )
        ),
        MissionDefinition(
            id = 15,
            galaxyId = 4,
            sectorIndex = 4,
            sectorsInGalaxy = 4,
            code = "G4-4",
            name = "EVENT HORIZON",
            subtitle = "Gravity Well finale — relentless dives & massive drone rush",
            dangerLabel = "EXTREME",
            durationSec = 126f,
            minDeployMetal = 250,
            minDeployElectronics = 122,
            bonusMetal = 140,
            bonusElectronics = 84,
            swarmChance = 0.92f,
            swarmDroneCount = 36,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(38f, 90f),
            timeline = listOf(
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.6f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.GUNSHIP, 5, 1.25f, startAtSec = 5.0f),
                SpawnBurst(EnemyType.RAMMER, 9, 0.92f, startAtSec = 22.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.6f, startAtSec = 44.0f),
                SpawnBurst(EnemyType.GUNSHIP, 6, 1.15f, startAtSec = 50.0f),
                SpawnBurst(EnemyType.RAMMER, 10, 0.88f, startAtSec = 76.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 4, 2.4f, startAtSec = 92.0f),
                SpawnBurst(EnemyType.GUNSHIP, 6, 1.1f, startAtSec = 97.0f)
            )
        ),

        // ==================== GALAXY 5: THE VOID RIFT (5 SUB-LEVELS — RIFT OVERCHARGE) ====================
        MissionDefinition(
            id = 16,
            galaxyId = 5,
            sectorIndex = 1,
            sectorsInGalaxy = 5,
            code = "G5-1",
            name = "DARK THRESHOLD",
            subtitle = "Extended weapon range against elite Rift vanguard wings",
            dangerLabel = "HIGH+",
            durationSec = 116f,
            minDeployMetal = 245,
            minDeployElectronics = 120,
            bonusMetal = 135,
            bonusElectronics = 80,
            swarmChance = 0f,
            swarmDroneCount = 0,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(34f, 80f),
            timeline = listOf(
                SpawnBurst(EnemyType.GUNSHIP, 5, 1.25f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.RAMMER, 8, 0.98f, startAtSec = 6.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.7f, startAtSec = 25.0f),
                SpawnBurst(EnemyType.SWARM_DRONE, 14, 0.48f, startAtSec = 30.0f),
                SpawnBurst(EnemyType.GUNSHIP, 6, 1.15f, startAtSec = 54.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.6f, startAtSec = 78.0f),
                SpawnBurst(EnemyType.RAMMER, 9, 0.90f, startAtSec = 84.0f)
            )
        ),
        MissionDefinition(
            id = 17,
            galaxyId = 5,
            sectorIndex = 2,
            sectorsInGalaxy = 5,
            code = "G5-2",
            name = "STATIC SEA",
            subtitle = "Double Xeno anomaly spikes amid dreadnought convoys",
            dangerLabel = "EXTREME",
            durationSec = 122f,
            minDeployMetal = 260,
            minDeployElectronics = 128,
            bonusMetal = 148,
            bonusElectronics = 88,
            swarmChance = 0f,
            swarmDroneCount = 0,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(32f, 66f, 96f),
            timeline = listOf(
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.6f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.GUNSHIP, 6, 1.2f, startAtSec = 5.0f),
                SpawnBurst(EnemyType.RAMMER, 9, 0.92f, startAtSec = 24.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 4, 2.5f, startAtSec = 48.0f),
                SpawnBurst(EnemyType.GUNSHIP, 6, 1.12f, startAtSec = 54.0f),
                SpawnBurst(EnemyType.RAMMER, 10, 0.85f, startAtSec = 82.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 4, 2.4f, startAtSec = 88.0f)
            )
        ),
        MissionDefinition(
            id = 18,
            galaxyId = 5,
            sectorIndex = 3,
            sectorsInGalaxy = 5,
            code = "G5-3",
            name = "GHOST MERIDIAN",
            subtitle = "Deep Rift pressure with unpredictable swarm tears",
            dangerLabel = "EXTREME",
            durationSec = 124f,
            minDeployMetal = 275,
            minDeployElectronics = 135,
            bonusMetal = 160,
            bonusElectronics = 95,
            swarmChance = 0.52f,
            swarmDroneCount = 34,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(36f, 88f),
            timeline = listOf(
                SpawnBurst(EnemyType.RAMMER, 8, 0.95f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 3, 2.5f, startAtSec = 6.0f),
                SpawnBurst(EnemyType.GUNSHIP, 6, 1.15f, startAtSec = 24.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 4, 2.5f, startAtSec = 48.0f),
                SpawnBurst(EnemyType.RAMMER, 10, 0.86f, startAtSec = 54.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 4, 2.4f, startAtSec = 88.0f),
                SpawnBurst(EnemyType.GUNSHIP, 7, 1.08f, startAtSec = 94.0f)
            )
        ),
        MissionDefinition(
            id = 19,
            galaxyId = 5,
            sectorIndex = 4,
            sectorsInGalaxy = 5,
            code = "G5-4",
            name = "ABYSSAL TRENCH",
            subtitle = "Near-endgame gauntlet; heavy flak, gatlings & rails advised",
            dangerLabel = "EXTREME",
            durationSec = 128f,
            minDeployMetal = 290,
            minDeployElectronics = 142,
            bonusMetal = 175,
            bonusElectronics = 104,
            swarmChance = 0.72f,
            swarmDroneCount = 38,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(34f, 74f, 102f),
            timeline = listOf(
                SpawnBurst(EnemyType.SHIELD_CARRIER, 4, 2.5f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.GUNSHIP, 6, 1.15f, startAtSec = 6.0f),
                SpawnBurst(EnemyType.RAMMER, 10, 0.86f, startAtSec = 24.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 4, 2.4f, startAtSec = 48.0f),
                SpawnBurst(EnemyType.GUNSHIP, 7, 1.08f, startAtSec = 54.0f),
                SpawnBurst(EnemyType.RAMMER, 11, 0.82f, startAtSec = 82.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 5, 2.3f, startAtSec = 92.0f),
                SpawnBurst(EnemyType.GUNSHIP, 7, 1.05f, startAtSec = 98.0f)
            )
        ),
        MissionDefinition(
            id = 20,
            galaxyId = 5,
            sectorIndex = 5,
            sectorsInGalaxy = 5,
            code = "G5-5",
            name = "SIGNAL ZERO",
            subtitle = "Final Rift apocalypse — massive drone swarm & armada core",
            dangerLabel = "APOCALYPSE",
            durationSec = 134f,
            minDeployMetal = 320,
            minDeployElectronics = 160,
            bonusMetal = 220,
            bonusElectronics = 130,
            swarmChance = 0.95f,
            swarmDroneCount = 44,
            wreckage = defaultWreckage,
            alienIncursionTimesSec = listOf(30f, 68f, 104f),
            timeline = listOf(
                SpawnBurst(EnemyType.SHIELD_CARRIER, 4, 2.4f, startAtSec = 2.0f),
                SpawnBurst(EnemyType.GUNSHIP, 7, 1.1f, startAtSec = 5.0f),
                SpawnBurst(EnemyType.RAMMER, 11, 0.84f, startAtSec = 22.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 5, 2.3f, startAtSec = 44.0f),
                SpawnBurst(EnemyType.GUNSHIP, 7, 1.05f, startAtSec = 50.0f),
                SpawnBurst(EnemyType.RAMMER, 12, 0.80f, startAtSec = 80.0f),
                SpawnBurst(EnemyType.SHIELD_CARRIER, 5, 2.2f, startAtSec = 96.0f),
                SpawnBurst(EnemyType.GUNSHIP, 8, 1.0f, startAtSec = 102.0f)
            )
        )
    )

    fun byId(id: Int): MissionDefinition = missions.firstOrNull { it.id == id } ?: missions.first()

    fun galaxyById(id: Int): GalaxyDefinition = galaxies.firstOrNull { it.id == id } ?: galaxies.first()

    fun galaxyForMission(mission: MissionDefinition): GalaxyDefinition = galaxyById(mission.galaxyId)

    fun missionsInGalaxy(galaxyId: Int): List<MissionDefinition> = missions.filter { it.galaxyId == galaxyId }
}

enum class TargetPriority(val label: String, val explanation: String) {
    FIRST("THREAT", "Shoots enemy closest to the Mothership hull"),
    STRONG("HEAVIEST", "Shoots enemy with highest HP & shield"),
    CLOSE("NEAREST", "Shoots enemy closest to this weapon")
}

data class EquippedWeaponSlot(
    val slotIndex: Int,
    val type: WeaponType,
    val hp: Int,
    val priority: TargetPriority = TargetPriority.FIRST,
    val kills: Int = 0
) {
    fun repairMetalCost(maxArmorHp: Int): Int? {
        val clampedHp = hp.coerceIn(0, maxArmorHp)
        if (clampedHp >= maxArmorHp) return null
        val missingPct = (maxArmorHp - clampedHp).toFloat() / maxArmorHp.coerceAtLeast(1)
        return (8 + missingPct * 14f).roundToInt().coerceIn(8, 22)
    }

    fun stationScrapMetalRefund(maxArmorHp: Int): Int {
        val hpFrac = (hp.toFloat() / maxArmorHp.coerceAtLeast(1)).coerceIn(0.35f, 1f)
        return (type.metalCost * hpFrac).roundToInt().coerceAtLeast(0)
    }

    fun stationScrapElecRefund(maxArmorHp: Int): Int {
        val hpFrac = (hp.toFloat() / maxArmorHp.coerceAtLeast(1)).coerceIn(0.35f, 1f)
        return (type.electronicsCost * hpFrac).roundToInt().coerceAtLeast(0)
    }
}

data class WeaponCraftLevels(
    val ammoLevel: Int = 1,      // Used for Cooling & Cycle speed (reduces cooldown / extends heat limit)
    val lethalityLevel: Int = 1, // Boosts damage
    val salvageLevel: Int = 1    // Boosts salvage recovery up to 100% max
)

data class UpgradeGate(
    val unlocked: Boolean,
    val requirementText: String,
    val progressText: String
)

data class CampaignProgress(
    val scrapMetal: Int = 100,
    val scrapElectronics: Int = 50,
    val alienTech: Int = 0,
    val mothershipTier: Int = 1,
    val hullDefenseLevel: Int = 1,
    val escortCount: Int = 0,          // Fighter Bay level 0..3 (launches 0 / 3 / 5 / 7 fighters)
    val escortDefenseLevel: Int = 1,
    val escortAmmoLevel: Int = 1,      // Fighter Weapons level
    val weaponLevels: Map<WeaponType, WeaponCraftLevels> = WeaponType.entries.associateWith { WeaponCraftLevels() },
    val unlockedAlienModules: Set<AlienModule> = emptySet(),
    val currentHullHp: Int? = null,    // Persists across sectors & galaxies; null = full HP
    val equippedWeapons: List<EquippedWeaponSlot> = emptyList(),
    val highestUnlockedMission: Int = 1,
    val starsByMission: Map<Int, Int> = emptyMap(),
    val bestScoreByMission: Map<Int, Int> = emptyMap(),
    val totalKills: Int = 0,
    val killsByType: Map<EnemyType, Int> = emptyMap(),
    val newGamePlusLevel: Int = 0,
    val campaignClears: Int = 0,
    val isMuted: Boolean = false
) {
    fun statsFor(type: WeaponType): WeaponCraftLevels = weaponLevels[type] ?: WeaponCraftLevels()

    fun killsOf(type: EnemyType): Int = killsByType[type] ?: 0

    fun isSectorCleared(missionId: Int): Boolean =
        campaignClears > 0 || (starsByMission[missionId] ?: 0) > 0

    fun isGalaxyCleared(galaxyId: Int): Boolean {
        if (campaignClears > 0) return true
        val lastMission = MissionCatalog.missionsInGalaxy(galaxyId).lastOrNull() ?: return false
        return (starsByMission[lastMission.id] ?: 0) > 0
    }

    val isNewGamePlusUnlocked: Boolean
        get() = campaignClears > 0 || (starsByMission[MissionCatalog.missions.last().id] ?: 0) > 0

    val totalStarsEarned: Int
        get() = starsByMission.values.sum()

    val maxPossibleStars: Int
        get() = MissionCatalog.missions.size * 3

    // --- EXPONENTIAL UPGRADE COSTS (Low initial rank, steep late-game ranks) ---

    private fun expRankMultiplier(currentLevel: Int): Float = when (currentLevel) {
        1 -> 1.0f
        2 -> 2.4f
        3 -> 5.0f
        else -> 9.2f
    }

    fun hullDefenseCost(currentLevel: Int = hullDefenseLevel): Pair<Int, Int> {
        val m = when (currentLevel) {
            1 -> 35
            2 -> 100
            3 -> 235
            else -> 470
        }
        val e = when (currentLevel) {
            1 -> 18
            2 -> 55
            3 -> 130
            else -> 260
        }
        return m to e
    }

    fun weaponAttrCost(attribute: String, currentLevel: Int): Pair<Int, Int> {
        val (baseM, baseE) = when (attribute) {
            "ammo" -> 26 to 14
            "lethal" -> 30 to 20
            else -> 20 to 28
        }
        val mult = expRankMultiplier(currentLevel)
        return (baseM * mult).roundToInt() to (baseE * mult).roundToInt()
    }

    fun escortShipCost(nextBayLevel: Int = escortCount + 1): Pair<Int, Int> = when (nextBayLevel) {
        1 -> 85 to 55
        2 -> 285 to 175
        else -> 660 to 400
    }

    fun escortAttrCost(isDefense: Boolean, currentLevel: Int): Pair<Int, Int> {
        val (baseM, baseE) = if (isDefense) (30 to 18) else (26 to 24)
        val mult = expRankMultiplier(currentLevel)
        return (baseM * mult).roundToInt() to (baseE * mult).roundToInt()
    }

    // --- PROGRESSION MILESTONE GATES ---

    fun hullExpansionGate(nextTier: Int): UpgradeGate = when (nextTier) {
        2 -> {
            val g2 = isGalaxyCleared(2)
            val gunships = killsOf(EnemyType.GUNSHIP)
            val ok = g2 && gunships >= 25
            UpgradeGate(
                unlocked = ok,
                requirementText = "CLEAR GALAXY 2 + DESTROY 25 GUNSHIPS",
                progressText = "GAL-02: ${if (g2) "DONE" else "LOCKED"}  |  GUNSHIPS: ${gunships.coerceAtMost(25)}/25"
            )
        }
        3 -> {
            val g4 = isGalaxyCleared(4)
            val barges = killsOf(EnemyType.SHIELD_CARRIER)
            val ok = g4 && barges >= 15
            UpgradeGate(
                unlocked = ok,
                requirementText = "CLEAR GALAXY 4 + DESTROY 15 BARRIER BARGES",
                progressText = "GAL-04: ${if (g4) "DONE" else "LOCKED"}  |  BARGES: ${barges.coerceAtMost(15)}/15"
            )
        }
        else -> UpgradeGate(true, "", "")
    }

    fun hullDefenseGate(currentLevel: Int = hullDefenseLevel): UpgradeGate = when (currentLevel) {
        1 -> UpgradeGate(true, "", "")
        2 -> {
            val g1 = isGalaxyCleared(1)
            UpgradeGate(
                unlocked = g1,
                requirementText = "CLEAR GALAXY 1 (G1-3 RUST CITADEL)",
                progressText = "GAL-01: ${if (g1) "DONE" else "IN PROGRESS"}"
            )
        }
        3 -> {
            val g2 = isGalaxyCleared(2)
            val rammers = killsOf(EnemyType.RAMMER)
            UpgradeGate(
                unlocked = g2 && rammers >= 30,
                requirementText = "CLEAR GALAXY 2 + DESTROY 30 RAMMERS",
                progressText = "GAL-02: ${if (g2) "DONE" else "LOCKED"}  |  RAMMERS: ${rammers.coerceAtMost(30)}/30"
            )
        }
        else -> {
            val g3 = isGalaxyCleared(3)
            val barges = killsOf(EnemyType.SHIELD_CARRIER)
            UpgradeGate(
                unlocked = g3 && barges >= 12,
                requirementText = "CLEAR GALAXY 3 + DESTROY 12 BARRIER BARGES",
                progressText = "GAL-03: ${if (g3) "DONE" else "LOCKED"}  |  BARGES: ${barges.coerceAtMost(12)}/12"
            )
        }
    }

    fun weaponAttrGate(currentLevel: Int): UpgradeGate = when (currentLevel) {
        1 -> UpgradeGate(true, "", "")
        2 -> {
            val ok = totalKills >= 65 || isGalaxyCleared(1)
            UpgradeGate(
                unlocked = ok,
                requirementText = "DESTROY 65 HOSTILES OR CLEAR GALAXY 1",
                progressText = "KILLS: ${totalKills.coerceAtMost(65)}/65"
            )
        }
        3 -> {
            val g2 = isGalaxyCleared(2)
            val ok = g2 && totalKills >= 190
            UpgradeGate(
                unlocked = ok,
                requirementText = "CLEAR GALAXY 2 + DESTROY 190 HOSTILES",
                progressText = "GAL-02: ${if (g2) "DONE" else "LOCKED"}  |  KILLS: ${totalKills.coerceAtMost(190)}/190"
            )
        }
        else -> {
            val g4 = isGalaxyCleared(4)
            val ok = g4 && totalKills >= 380
            UpgradeGate(
                unlocked = ok,
                requirementText = "CLEAR GALAXY 4 + DESTROY 380 HOSTILES",
                progressText = "GAL-04: ${if (g4) "DONE" else "LOCKED"}  |  KILLS: ${totalKills.coerceAtMost(380)}/380"
            )
        }
    }

    fun escortShipGate(nextBayLevel: Int = escortCount + 1): UpgradeGate = when (nextBayLevel) {
        1 -> {
            val ok = isSectorCleared(2) || totalKills >= 35
            UpgradeGate(
                unlocked = ok,
                requirementText = "CLEAR G1-2 OR DESTROY 35 HOSTILES",
                progressText = "KILLS: ${totalKills.coerceAtMost(35)}/35"
            )
        }
        2 -> {
            val g2 = isGalaxyCleared(2)
            val rammers = killsOf(EnemyType.RAMMER)
            UpgradeGate(
                unlocked = g2 && rammers >= 25,
                requirementText = "CLEAR GALAXY 2 + DESTROY 25 RAMMERS",
                progressText = "GAL-02: ${if (g2) "DONE" else "LOCKED"}  |  RAMMERS: ${rammers.coerceAtMost(25)}/25"
            )
        }
        else -> {
            val g3 = isGalaxyCleared(3)
            val gunships = killsOf(EnemyType.GUNSHIP)
            UpgradeGate(
                unlocked = g3 && gunships >= 35,
                requirementText = "CLEAR GALAXY 3 + DESTROY 35 GUNSHIPS",
                progressText = "GAL-03: ${if (g3) "DONE" else "LOCKED"}  |  GUNSHIPS: ${gunships.coerceAtMost(35)}/35"
            )
        }
    }

    fun escortAttrGate(currentLevel: Int): UpgradeGate = when (currentLevel) {
        1 -> UpgradeGate(true, "", "")
        2 -> {
            val g1 = isGalaxyCleared(1)
            UpgradeGate(
                unlocked = g1,
                requirementText = "CLEAR GALAXY 1 (G1-3 RUST CITADEL)",
                progressText = "GAL-01: ${if (g1) "DONE" else "IN PROGRESS"}"
            )
        }
        3 -> {
            val g2 = isGalaxyCleared(2)
            UpgradeGate(
                unlocked = g2,
                requirementText = "CLEAR GALAXY 2 (G2-4 NEBULA HEART)",
                progressText = "GAL-02: ${if (g2) "DONE" else "LOCKED"}"
            )
        }
        else -> {
            val g4 = isGalaxyCleared(4)
            UpgradeGate(
                unlocked = g4,
                requirementText = "CLEAR GALAXY 4 (G4-4 EVENT HORIZON)",
                progressText = "GAL-04: ${if (g4) "DONE" else "LOCKED"}"
            )
        }
    }

    fun alienModuleGate(module: AlienModule): UpgradeGate = when (module) {
        AlienModule.SHIELD_BREAKER -> {
            val barges = killsOf(EnemyType.SHIELD_CARRIER)
            UpgradeGate(
                unlocked = barges >= 6,
                requirementText = "DESTROY 6 BARRIER BARGES",
                progressText = "BARGES: ${barges.coerceAtMost(6)}/6"
            )
        }
        AlienModule.INTERCEPTOR_LOCK -> {
            val gunships = killsOf(EnemyType.GUNSHIP)
            val xenos = killsOf(EnemyType.ALIEN_VISITOR)
            UpgradeGate(
                unlocked = gunships >= 20 && xenos >= 2,
                requirementText = "DESTROY 20 GUNSHIPS + 2 XENO PHANTOMS",
                progressText = "GUNSHIPS: ${gunships.coerceAtMost(20)}/20  |  XENO: ${xenos.coerceAtMost(2)}/2"
            )
        }
        AlienModule.RAMMER_REPULSOR -> {
            val rammers = killsOf(EnemyType.RAMMER)
            UpgradeGate(
                unlocked = rammers >= 35,
                requirementText = "DESTROY 35 BREACH RAMMERS",
                progressText = "RAMMERS: ${rammers.coerceAtMost(35)}/35"
            )
        }
        AlienModule.VAPORIZER_RECOVERY -> {
            val g3 = isGalaxyCleared(3)
            val xenos = killsOf(EnemyType.ALIEN_VISITOR)
            UpgradeGate(
                unlocked = g3 && xenos >= 4,
                requirementText = "CLEAR GALAXY 3 + DESTROY 4 XENO PHANTOMS",
                progressText = "GAL-03: ${if (g3) "DONE" else "LOCKED"}  |  XENO: ${xenos.coerceAtMost(4)}/4"
            )
        }
    }

    fun effectiveBaseDamage(type: WeaponType): Int {
        val lvl = statsFor(type).lethalityLevel
        return (type.baseDamage * (1f + 0.18f * (lvl - 1))).toInt().coerceAtLeast(type.baseDamage)
    }

    fun effectiveCooldownSec(type: WeaponType): Float {
        val lvl = statsFor(type).ammoLevel
        return (type.cooldownSec * (1f - 0.09f * (lvl - 1))).coerceAtLeast(0.8f)
    }

    fun effectiveContinuousFireSec(type: WeaponType): Float {
        if (!type.isContinuousHeat) return 0f
        val lvl = statsFor(type).ammoLevel
        return type.maxContinuousFireSec * (1f + 0.15f * (lvl - 1))
    }

    // Strictly capped at 100% (1.0f); lowest-damage baseline weapons start at 95% and higher-damage scale down.
    fun effectiveSalvageMultiplier(type: WeaponType): Float {
        val lvl = statsFor(type).salvageLevel
        val salvageBonus = 0.04f * (lvl - 1)
        val xenoBonus = if (AlienModule.VAPORIZER_RECOVERY in unlockedAlienModules && type.salvageIntegrity < 0.80f) {
            0.20f
        } else 0f
        return (type.salvageIntegrity + salvageBonus + xenoBonus).coerceAtMost(1.00f)
    }

    fun maxMothershipHullHp(): Int {
        val base = MothershipCatalog.tier(mothershipTier).baseHullHp
        return base + (hullDefenseLevel - 1) * 3
    }

    fun effectiveCurrentHullHp(): Int {
        val maxHp = maxMothershipHullHp()
        return (currentHullHp ?: maxHp).coerceIn(1, maxHp)
    }

    fun hullRepairMetalCost(): Int? {
        val missing = maxMothershipHullHp() - effectiveCurrentHullHp()
        if (missing <= 0) return null
        return (missing * 4).coerceAtLeast(4)
    }

    fun weaponArmorMaxHp(): Int {
        return 70 + (hullDefenseLevel - 1) * 16
    }

    fun totalRepairAllMetalCost(): Int {
        val hullCost = hullRepairMetalCost() ?: 0
        val maxArmor = weaponArmorMaxHp()
        val gunCost = equippedWeapons.sumOf { it.repairMetalCost(maxArmor) ?: 0 }
        return hullCost + gunCost
    }

    fun fighterSquadSize(): Int = when (escortCount.coerceAtMost(MothershipCatalog.tier(mothershipTier).maxEscortCapacity)) {
        0 -> 0
        1 -> 3
        2 -> 5
        else -> 7
    }

    fun fighterMaxHp(): Int = 48 + (escortDefenseLevel - 1) * 14

    fun fighterDamage(): Int = 6 + (escortAmmoLevel - 1) * 2
}
