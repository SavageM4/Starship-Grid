package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.AppScreen
import com.example.game.StarshipViewModel
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.CampaignHubScreen
import com.example.ui.screens.CodexScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.screens.WorkshopScreen
import com.example.ui.theme.StarshipGridTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            StarshipGridTheme {
                val vm: StarshipViewModel = viewModel()
                val screen by vm.screen.collectAsStateWithLifecycle()
                val campaign by vm.campaign.collectAsStateWithLifecycle()
                val battleState by vm.battle.collectAsStateWithLifecycle()

                when (screen) {
                    AppScreen.TITLE -> {
                        TitleScreen(
                            campaign = campaign,
                            isMuted = campaign.isMuted,
                            onToggleMute = vm::toggleMute,
                            onLaunchMission = { vm.navigateTo(AppScreen.CAMPAIGN_HUB) },
                            onOpenStationHub = vm::openStationHub,
                            onOpenCodex = { vm.navigateTo(AppScreen.CODEX) }
                        )
                    }

                    AppScreen.CAMPAIGN_HUB -> {
                        CampaignHubScreen(
                            campaign = campaign,
                            onSelectMission = vm::startMission,
                            onOpenWorkshop = vm::openStationHub,
                            onStartNewGamePlus = vm::startNewGamePlus,
                            onBack = { vm.navigateTo(AppScreen.TITLE) }
                        )
                    }

                    AppScreen.WORKSHOP -> {
                        WorkshopScreen(
                            campaign = campaign,
                            onCraftHullExpansion = vm::craftHullExpansion,
                            onCraftHullDefense = vm::craftHullDefense,
                            onCraftEscortShip = vm::craftEscortShip,
                            onCraftEscortDefense = vm::craftEscortDefense,
                            onCraftEscortAmmo = vm::craftEscortAmmo,
                            onCraftWeaponAttribute = vm::craftWeaponAttribute,
                            onCraftAlienModule = vm::craftAlienModule,
                            onRepairMothership = vm::repairMothershipInStationHub,
                            onRepairWeapon = vm::repairWeaponInStationHub,
                            onRepairAll = vm::repairAllInStationHub,
                            onCycleWeaponPriority = vm::cycleWeaponPriorityInStationHub,
                            onScrapWeapon = vm::scrapWeaponInStationHub,
                            onBack = vm::navigateBackFromStationHub
                        )
                    }

                    AppScreen.CODEX -> {
                        CodexScreen(
                            onBack = { vm.navigateTo(AppScreen.TITLE) }
                        )
                    }

                    AppScreen.BATTLE -> {
                        BattleScreen(
                            state = battleState,
                            campaign = campaign,
                            onSelectSlot = vm::selectSlot,
                            onSetSquadronStance = vm::setSquadronStance,
                            onAssignStationaryAnchor = vm::assignStationaryAnchor,
                            onMountWeapon = vm::mountWeapon,
                            onRepairWeapon = vm::repairSelectedWeapon,
                            onCyclePriority = vm::cycleSelectedWeaponPriority,
                            onSalvageWeapon = vm::salvageSelectedWeapon,
                            onStartAssault = vm::startAssault,
                            onTriggerBarrage = vm::triggerIonBarrage,
                            onTogglePause = vm::togglePause,
                            onToggleSpeed = vm::toggleSpeed,
                            onToggleMute = vm::toggleMute,
                            onRestartMission = { vm.startMission(battleState.mission.id) },
                            onNextMission = vm::startMission,
                            onOpenWorkshop = vm::openStationHub,
                            onExitToHub = { vm.navigateTo(AppScreen.CAMPAIGN_HUB) }
                        )
                    }
                }
            }
        }
    }
}
