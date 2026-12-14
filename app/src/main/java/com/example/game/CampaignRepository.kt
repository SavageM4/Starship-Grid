package com.example.game

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.campaignDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "starship_grid_campaign_v2"
)

class CampaignRepository(private val context: Context) {
    private companion object {
        const val DEFAULT_SCRAP_METAL = 100
        const val DEFAULT_ELECTRONICS = 50
        const val DEFAULT_ALIEN_TECH = 0
    }

    private val metalKey = intPreferencesKey("scrap_metal")
    private val electronicsKey = intPreferencesKey("scrap_electronics")
    private val alienTechKey = intPreferencesKey("alien_tech")
    private val mothershipTierKey = intPreferencesKey("mothership_tier")
    private val hullDefenseKey = intPreferencesKey("hull_defense_lvl")
    private val escortCountKey = intPreferencesKey("escort_count")
    private val escortDefenseKey = intPreferencesKey("escort_defense_lvl")
    private val escortAmmoKey = intPreferencesKey("escort_ammo_lvl")
    private val alienModulesKey = stringSetPreferencesKey("alien_modules")
    private val currentHullHpKey = intPreferencesKey("current_hull_hp")
    private val equippedWeaponsKey = stringPreferencesKey("equipped_weapons_v1")
    private val highestMissionKey = intPreferencesKey("highest_unlocked_mission")
    private val mutedKey = booleanPreferencesKey("audio_muted")
    private val totalKillsKey = intPreferencesKey("total_kills")
    private val newGamePlusKey = intPreferencesKey("ng_plus_level")
    private val campaignClearsKey = intPreferencesKey("campaign_clears")

    private fun ammoKey(type: WeaponType) = intPreferencesKey("w_${type.name}_ammo")
    private fun lethalKey(type: WeaponType) = intPreferencesKey("w_${type.name}_lethal")
    private fun salvageKey(type: WeaponType) = intPreferencesKey("w_${type.name}_salvage")
    private fun starsKey(missionId: Int) = intPreferencesKey("m_${missionId}_stars")
    private fun scoreKey(missionId: Int) = intPreferencesKey("m_${missionId}_score")
    private fun killsByTypeKey(type: EnemyType) = intPreferencesKey("kills_${type.name}")

    private fun encodeEquippedWeapons(weapons: List<EquippedWeaponSlot>): String =
        weapons
            .sortedBy { it.slotIndex }
            .joinToString(";") { w ->
                "${w.slotIndex},${w.type.name},${w.hp},${w.priority.name},${w.kills}"
            }

    private fun decodeEquippedWeapons(raw: String?, maxSlots: Int, maxArmorHp: Int): List<EquippedWeaponSlot> {
        if (raw.isNullOrBlank()) return emptyList()
        val seenSlots = mutableSetOf<Int>()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(",")
            if (parts.size < 3) return@mapNotNull null
            runCatching {
                val slot = parts[0].toInt()
                if (slot !in 0 until maxSlots || !seenSlots.add(slot)) return@mapNotNull null
                val type = WeaponType.valueOf(parts[1])
                val hp = parts[2].toInt().coerceIn(1, maxArmorHp)
                val priority = parts.getOrNull(3)?.let {
                    runCatching { TargetPriority.valueOf(it) }.getOrDefault(TargetPriority.FIRST)
                } ?: TargetPriority.FIRST
                val kills = parts.getOrNull(4)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                EquippedWeaponSlot(
                    slotIndex = slot,
                    type = type,
                    hp = hp,
                    priority = priority,
                    kills = kills
                )
            }.getOrNull()
        }.sortedBy { it.slotIndex }
    }

    val progressFlow: Flow<CampaignProgress> = context.campaignDataStore.data.map { prefs ->
        val weaponMap = WeaponType.entries.associateWith { type ->
            WeaponCraftLevels(
                ammoLevel = (prefs[ammoKey(type)] ?: 1).coerceIn(1, 5),
                lethalityLevel = (prefs[lethalKey(type)] ?: 1).coerceIn(1, 5),
                salvageLevel = (prefs[salvageKey(type)] ?: 1).coerceIn(1, 5)
            )
        }
        val unlockedModules = (prefs[alienModulesKey] ?: emptySet()).mapNotNull { name ->
            runCatching { AlienModule.valueOf(name) }.getOrNull()
        }.toSet()
        val stars = MissionCatalog.missions.associate { m -> m.id to (prefs[starsKey(m.id)] ?: 0) }
        val scores = MissionCatalog.missions.associate { m -> m.id to (prefs[scoreKey(m.id)] ?: 0) }

        val tier = (prefs[mothershipTierKey] ?: 1).coerceIn(1, 3)
        val hullDef = (prefs[hullDefenseKey] ?: 1).coerceIn(1, 5)
        val shipSpec = MothershipCatalog.tier(tier)
        val maxHull = shipSpec.baseHullHp + (hullDef - 1) * 3
        val maxArmor = 70 + (hullDef - 1) * 16
        val storedHull = prefs[currentHullHpKey]?.coerceIn(1, maxHull)
        val equipped = decodeEquippedWeapons(
            raw = prefs[equippedWeaponsKey],
            maxSlots = shipSpec.hardpoints.size,
            maxArmorHp = maxArmor
        )

        val killsByType = EnemyType.entries.associateWith { t -> (prefs[killsByTypeKey(t)] ?: 0).coerceAtLeast(0) }
        val totalKills = maxOf(
            (prefs[totalKillsKey] ?: 0).coerceAtLeast(0),
            killsByType.values.sum()
        )

        CampaignProgress(
            scrapMetal = prefs[metalKey] ?: DEFAULT_SCRAP_METAL,
            scrapElectronics = prefs[electronicsKey] ?: DEFAULT_ELECTRONICS,
            alienTech = prefs[alienTechKey] ?: DEFAULT_ALIEN_TECH,
            mothershipTier = tier,
            hullDefenseLevel = hullDef,
            escortCount = (prefs[escortCountKey] ?: 0).coerceIn(0, 3),
            escortDefenseLevel = (prefs[escortDefenseKey] ?: 1).coerceIn(1, 5),
            escortAmmoLevel = (prefs[escortAmmoKey] ?: 1).coerceIn(1, 5),
            weaponLevels = weaponMap,
            unlockedAlienModules = unlockedModules,
            currentHullHp = storedHull,
            equippedWeapons = equipped,
            highestUnlockedMission = (prefs[highestMissionKey] ?: 1).coerceIn(1, MissionCatalog.missions.size),
            starsByMission = stars,
            bestScoreByMission = scores,
            totalKills = totalKills,
            killsByType = killsByType,
            newGamePlusLevel = (prefs[newGamePlusKey] ?: 0).coerceAtLeast(0),
            campaignClears = (prefs[campaignClearsKey] ?: 0).coerceAtLeast(0),
            isMuted = prefs[mutedKey] ?: false
        )
    }

    suspend fun saveShipLoadoutAndFunds(
        finalMetal: Int,
        finalElectronics: Int,
        finalAlienTech: Int,
        currentHullHp: Int,
        equippedWeapons: List<EquippedWeaponSlot>,
        addedKillsByType: Map<EnemyType, Int> = emptyMap()
    ) {
        context.campaignDataStore.edit { prefs ->
            prefs[metalKey] = finalMetal.coerceAtLeast(0)
            prefs[electronicsKey] = finalElectronics.coerceAtLeast(0)
            prefs[alienTechKey] = finalAlienTech.coerceAtLeast(0)
            prefs[currentHullHpKey] = currentHullHp.coerceAtLeast(1)
            prefs[equippedWeaponsKey] = encodeEquippedWeapons(equippedWeapons)
            val totalAdded = addedKillsByType.values.sum()
            if (totalAdded > 0) {
                prefs[totalKillsKey] = (prefs[totalKillsKey] ?: 0) + totalAdded
                addedKillsByType.forEach { (type, count) ->
                    if (count > 0) {
                        prefs[killsByTypeKey(type)] = (prefs[killsByTypeKey(type)] ?: 0) + count
                    }
                }
            }
        }
    }

    suspend fun recordBattleOutcomeAndShipState(
        missionId: Int,
        victory: Boolean,
        starsEarned: Int,
        score: Int,
        finalMetal: Int,
        finalElectronics: Int,
        finalAlienTech: Int,
        finalHullHp: Int,
        survivingWeapons: List<EquippedWeaponSlot>,
        addedKillsByType: Map<EnemyType, Int> = emptyMap()
    ) {
        context.campaignDataStore.edit { prefs ->
            prefs[metalKey] = finalMetal.coerceAtLeast(0)
            prefs[electronicsKey] = finalElectronics.coerceAtLeast(0)
            prefs[alienTechKey] = finalAlienTech.coerceAtLeast(0)
            prefs[currentHullHpKey] = finalHullHp.coerceAtLeast(1)
            prefs[equippedWeaponsKey] = encodeEquippedWeapons(survivingWeapons)

            val totalAdded = addedKillsByType.values.sum()
            if (totalAdded > 0) {
                prefs[totalKillsKey] = (prefs[totalKillsKey] ?: 0) + totalAdded
                addedKillsByType.forEach { (type, count) ->
                    if (count > 0) {
                        prefs[killsByTypeKey(type)] = (prefs[killsByTypeKey(type)] ?: 0) + count
                    }
                }
            }

            if (victory) {
                val curUnlocked = prefs[highestMissionKey] ?: 1
                val nextMission = (missionId + 1).coerceAtMost(MissionCatalog.missions.size)
                if (nextMission > curUnlocked) {
                    prefs[highestMissionKey] = nextMission
                }
                val prevStars = prefs[starsKey(missionId)] ?: 0
                if (starsEarned > prevStars) prefs[starsKey(missionId)] = starsEarned
                val prevScore = prefs[scoreKey(missionId)] ?: 0
                if (score > prevScore) prefs[scoreKey(missionId)] = score
                if (missionId == MissionCatalog.missions.last().id) {
                    prefs[campaignClearsKey] = (prefs[campaignClearsKey] ?: 0) + 1
                }
            }
        }
    }

    suspend fun startNewGamePlus(): Boolean {
        var started = false
        context.campaignDataStore.edit { prefs ->
            val finalMissionId = MissionCatalog.missions.last().id
            val cleared = (prefs[campaignClearsKey] ?: 0) > 0 || (prefs[starsKey(finalMissionId)] ?: 0) > 0
            if (!cleared) return@edit
            val tier = (prefs[mothershipTierKey] ?: 1).coerceIn(1, 3)
            val hullDef = (prefs[hullDefenseKey] ?: 1).coerceIn(1, 5)
            val shipSpec = MothershipCatalog.tier(tier)
            val maxHull = shipSpec.baseHullHp + (hullDef - 1) * 3
            val maxArmor = 70 + (hullDef - 1) * 16
            val weapons = decodeEquippedWeapons(prefs[equippedWeaponsKey], shipSpec.hardpoints.size, maxArmor)

            prefs[newGamePlusKey] = (prefs[newGamePlusKey] ?: 0) + 1
            prefs[highestMissionKey] = 1
            prefs[currentHullHpKey] = maxHull
            prefs[equippedWeaponsKey] = encodeEquippedWeapons(weapons.map { it.copy(hp = maxArmor) })
            started = true
        }
        return started
    }

    suspend fun repairMothershipHull(): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val tier = (prefs[mothershipTierKey] ?: 1).coerceIn(1, 3)
            val hullDef = (prefs[hullDefenseKey] ?: 1).coerceIn(1, 5)
            val maxHull = MothershipCatalog.tier(tier).baseHullHp + (hullDef - 1) * 3
            val curHull = (prefs[currentHullHpKey] ?: maxHull).coerceIn(1, maxHull)
            val missing = maxHull - curHull
            if (missing > 0) {
                val cost = (missing * 4).coerceAtLeast(4)
                val metal = prefs[metalKey] ?: DEFAULT_SCRAP_METAL
                if (metal >= cost) {
                    prefs[metalKey] = metal - cost
                    prefs[currentHullHpKey] = maxHull
                    success = true
                }
            }
        }
        return success
    }

    suspend fun repairEquippedWeapon(slotIndex: Int): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val tier = (prefs[mothershipTierKey] ?: 1).coerceIn(1, 3)
            val hullDef = (prefs[hullDefenseKey] ?: 1).coerceIn(1, 5)
            val shipSpec = MothershipCatalog.tier(tier)
            val maxArmor = 70 + (hullDef - 1) * 16
            val weapons = decodeEquippedWeapons(prefs[equippedWeaponsKey], shipSpec.hardpoints.size, maxArmor)
            val target = weapons.firstOrNull { it.slotIndex == slotIndex } ?: return@edit
            val cost = target.repairMetalCost(maxArmor) ?: return@edit
            val metal = prefs[metalKey] ?: DEFAULT_SCRAP_METAL
            if (metal >= cost) {
                prefs[metalKey] = metal - cost
                val updated = weapons.map { if (it.slotIndex == slotIndex) it.copy(hp = maxArmor) else it }
                prefs[equippedWeaponsKey] = encodeEquippedWeapons(updated)
                success = true
            }
        }
        return success
    }

    suspend fun repairAllShipSystems(): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val tier = (prefs[mothershipTierKey] ?: 1).coerceIn(1, 3)
            val hullDef = (prefs[hullDefenseKey] ?: 1).coerceIn(1, 5)
            val shipSpec = MothershipCatalog.tier(tier)
            val maxHull = shipSpec.baseHullHp + (hullDef - 1) * 3
            val maxArmor = 70 + (hullDef - 1) * 16
            val curHull = (prefs[currentHullHpKey] ?: maxHull).coerceIn(1, maxHull)
            val weapons = decodeEquippedWeapons(prefs[equippedWeaponsKey], shipSpec.hardpoints.size, maxArmor)

            val hullCost = if (curHull < maxHull) ((maxHull - curHull) * 4).coerceAtLeast(4) else 0
            val gunCost = weapons.sumOf { it.repairMetalCost(maxArmor) ?: 0 }
            val totalCost = hullCost + gunCost
            val metal = prefs[metalKey] ?: DEFAULT_SCRAP_METAL

            if (totalCost > 0 && metal >= totalCost) {
                prefs[metalKey] = metal - totalCost
                prefs[currentHullHpKey] = maxHull
                prefs[equippedWeaponsKey] = encodeEquippedWeapons(weapons.map { it.copy(hp = maxArmor) })
                success = true
            }
        }
        return success
    }

    suspend fun cycleEquippedWeaponPriority(slotIndex: Int): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val tier = (prefs[mothershipTierKey] ?: 1).coerceIn(1, 3)
            val hullDef = (prefs[hullDefenseKey] ?: 1).coerceIn(1, 5)
            val shipSpec = MothershipCatalog.tier(tier)
            val maxArmor = 70 + (hullDef - 1) * 16
            val weapons = decodeEquippedWeapons(prefs[equippedWeaponsKey], shipSpec.hardpoints.size, maxArmor)
            if (weapons.any { it.slotIndex == slotIndex }) {
                val vals = TargetPriority.entries
                val updated = weapons.map { w ->
                    if (w.slotIndex == slotIndex) {
                        w.copy(priority = vals[(w.priority.ordinal + 1) % vals.size])
                    } else w
                }
                prefs[equippedWeaponsKey] = encodeEquippedWeapons(updated)
                success = true
            }
        }
        return success
    }

    suspend fun scrapEquippedWeapon(slotIndex: Int): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val tier = (prefs[mothershipTierKey] ?: 1).coerceIn(1, 3)
            val hullDef = (prefs[hullDefenseKey] ?: 1).coerceIn(1, 5)
            val shipSpec = MothershipCatalog.tier(tier)
            val maxArmor = 70 + (hullDef - 1) * 16
            val weapons = decodeEquippedWeapons(prefs[equippedWeaponsKey], shipSpec.hardpoints.size, maxArmor)
            val target = weapons.firstOrNull { it.slotIndex == slotIndex } ?: return@edit
            val refundM = target.stationScrapMetalRefund(maxArmor)
            val refundE = target.stationScrapElecRefund(maxArmor)
            prefs[metalKey] = (prefs[metalKey] ?: DEFAULT_SCRAP_METAL) + refundM
            prefs[electronicsKey] = (prefs[electronicsKey] ?: DEFAULT_ELECTRONICS) + refundE
            prefs[equippedWeaponsKey] = encodeEquippedWeapons(weapons.filterNot { it.slotIndex == slotIndex })
            success = true
        }
        return success
    }

    suspend fun craftHullExpansion(nextTier: Int, metalCost: Int, electronicsCost: Int): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val curTier = prefs[mothershipTierKey] ?: 1
            val hullDef = (prefs[hullDefenseKey] ?: 1).coerceIn(1, 5)
            val metal = prefs[metalKey] ?: DEFAULT_SCRAP_METAL
            val elec = prefs[electronicsKey] ?: DEFAULT_ELECTRONICS
            if (curTier == nextTier - 1 && metal >= metalCost && elec >= electronicsCost) {
                val oldBase = MothershipCatalog.tier(curTier).baseHullHp
                val newBase = MothershipCatalog.tier(nextTier).baseHullHp
                val hpGain = newBase - oldBase
                val newMaxHull = newBase + (hullDef - 1) * 3

                prefs[metalKey] = metal - metalCost
                prefs[electronicsKey] = elec - electronicsCost
                prefs[mothershipTierKey] = nextTier
                prefs[currentHullHpKey]?.let { prevHp ->
                    prefs[currentHullHpKey] = (prevHp + hpGain).coerceIn(1, newMaxHull)
                }
                success = true
            }
        }
        return success
    }

    suspend fun craftHullDefense(metalCost: Int, electronicsCost: Int): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val cur = prefs[hullDefenseKey] ?: 1
            val tier = (prefs[mothershipTierKey] ?: 1).coerceIn(1, 3)
            val metal = prefs[metalKey] ?: DEFAULT_SCRAP_METAL
            val elec = prefs[electronicsKey] ?: DEFAULT_ELECTRONICS
            if (cur < 5 && metal >= metalCost && elec >= electronicsCost) {
                val nextDef = cur + 1
                val shipSpec = MothershipCatalog.tier(tier)
                val newMaxHull = shipSpec.baseHullHp + (nextDef - 1) * 3
                val oldMaxArmor = 70 + (cur - 1) * 16
                val newMaxArmor = 70 + (nextDef - 1) * 16
                val armorGain = newMaxArmor - oldMaxArmor

                prefs[metalKey] = metal - metalCost
                prefs[electronicsKey] = elec - electronicsCost
                prefs[hullDefenseKey] = nextDef
                prefs[currentHullHpKey]?.let { prevHp ->
                    prefs[currentHullHpKey] = (prevHp + 3).coerceIn(1, newMaxHull)
                }
                val weapons = decodeEquippedWeapons(prefs[equippedWeaponsKey], shipSpec.hardpoints.size, oldMaxArmor)
                if (weapons.isNotEmpty()) {
                    val boosted = weapons.map { it.copy(hp = (it.hp + armorGain).coerceIn(1, newMaxArmor)) }
                    prefs[equippedWeaponsKey] = encodeEquippedWeapons(boosted)
                }
                success = true
            }
        }
        return success
    }

    suspend fun craftEscortShip(metalCost: Int, electronicsCost: Int): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val curCount = prefs[escortCountKey] ?: 0
            val tier = prefs[mothershipTierKey] ?: 1
            val maxCap = MothershipCatalog.tier(tier).maxEscortCapacity
            val metal = prefs[metalKey] ?: DEFAULT_SCRAP_METAL
            val elec = prefs[electronicsKey] ?: DEFAULT_ELECTRONICS
            if (curCount < maxCap && metal >= metalCost && elec >= electronicsCost) {
                prefs[metalKey] = metal - metalCost
                prefs[electronicsKey] = elec - electronicsCost
                prefs[escortCountKey] = curCount + 1
                success = true
            }
        }
        return success
    }

    suspend fun craftEscortAttribute(isDefense: Boolean, metalCost: Int, electronicsCost: Int): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val key = if (isDefense) escortDefenseKey else escortAmmoKey
            val cur = prefs[key] ?: 1
            val metal = prefs[metalKey] ?: DEFAULT_SCRAP_METAL
            val elec = prefs[electronicsKey] ?: DEFAULT_ELECTRONICS
            if (cur < 5 && metal >= metalCost && elec >= electronicsCost) {
                prefs[metalKey] = metal - metalCost
                prefs[electronicsKey] = elec - electronicsCost
                prefs[key] = cur + 1
                success = true
            }
        }
        return success
    }

    suspend fun craftWeaponAttribute(
        type: WeaponType,
        attribute: String, // "ammo" | "lethal" | "salvage"
        metalCost: Int,
        electronicsCost: Int
    ): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val key = when (attribute) {
                "ammo" -> ammoKey(type)
                "lethal" -> lethalKey(type)
                else -> salvageKey(type)
            }
            val cur = prefs[key] ?: 1
            val metal = prefs[metalKey] ?: DEFAULT_SCRAP_METAL
            val elec = prefs[electronicsKey] ?: DEFAULT_ELECTRONICS
            if (cur < 5 && metal >= metalCost && elec >= electronicsCost) {
                prefs[metalKey] = metal - metalCost
                prefs[electronicsKey] = elec - electronicsCost
                prefs[key] = cur + 1
                success = true
            }
        }
        return success
    }

    suspend fun craftAlienModule(module: AlienModule): Boolean {
        var success = false
        context.campaignDataStore.edit { prefs ->
            val existing = prefs[alienModulesKey] ?: emptySet()
            val xeno = prefs[alienTechKey] ?: DEFAULT_ALIEN_TECH
            val elec = prefs[electronicsKey] ?: DEFAULT_ELECTRONICS
            if (module.name !in existing && xeno >= module.alienTechCost && elec >= module.electronicsCost) {
                prefs[alienTechKey] = xeno - module.alienTechCost
                prefs[electronicsKey] = elec - module.electronicsCost
                prefs[alienModulesKey] = existing + module.name
                success = true
            }
        }
        return success
    }

    suspend fun setMuted(muted: Boolean) {
        context.campaignDataStore.edit { prefs ->
            prefs[mutedKey] = muted
        }
    }
}
