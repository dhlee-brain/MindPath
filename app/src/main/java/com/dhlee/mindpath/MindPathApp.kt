package com.dhlee.mindpath

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.navArgument
import com.dhlee.mindpath.data.GuideContent
import com.dhlee.mindpath.ui.screens.GuideIntroScreen
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dhlee.mindpath.ui.components.EyeBlinkTransition
import com.dhlee.mindpath.ui.screens.MainScreen
import com.dhlee.mindpath.ui.screens.OnboardingScreen
import com.dhlee.mindpath.ui.screens.RippleScreen
import com.dhlee.mindpath.viewmodel.SettingsViewModel
import com.dhlee.mindpath.viewmodel.TimerViewModel

// 1. 앱의 최상단 루트: 화면 흐름의 큰 줄기(온보딩 최초 노출 여부 vs 메인)만 관리
@Composable
fun MindPathApp() {
    val timerViewModel: TimerViewModel = viewModel() // TimerViewModel을 최상위에서 생성
    val settingsViewModel: SettingsViewModel = viewModel()

    // null: 아직 DataStore를 못 읽음(아무것도 안 그림) / false: 최초 실행(온보딩) / true: 온보딩 완료(기존 앱)
    val isOnboardingCompleted by settingsViewModel.isOnboardingCompleted.collectAsState()

    when (isOnboardingCompleted) {
        null -> {
            // 아직 값을 모르는 동안엔 아무것도 그리지 않아 깜빡임을 막음
        }

        false -> {
            OnboardingScreen(
                onFinish = {
                    // '건너뛰기'/'시작하기' 둘 다 여기로 옴 -> 온보딩 완료 표시
                    settingsViewModel.completeOnboarding()
                }
            )
        }

        true -> {
            MainNavHost(timerViewModel = timerViewModel)
        }
    }
}

// 2. 온보딩 완료 후 보여지는 기존 앱 화면 흐름
@Composable
private fun MainNavHost(timerViewModel: TimerViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "main"
    ) {
        // 도움말 화면 (명상 화면의 도움말 버튼을 통해서만 진입, 바텀바가 없는 전체 화면)
        composable("onboarding") {
            OnboardingScreen(
                onFinish = {
                    navController.popBackStack() // 원래 있던 메인 화면으로 돌아감
                }
            )
        }

        // 메인 화면 덩어리 (내부에 Scaffold와 바텀바를 가짐)
        composable("main") {
            MainScreen(
                onHelpClick = {
                    // 명상 화면 등에서 도움말을 누르면 온보딩 화면(도움말 겸용)으로 이동!
                    navController.navigate("onboarding")
                },
                onStart = {
                    navController.navigate("transition")
                },
                onGuideStart = { day ->
                    // 그날 정해진 시간으로 타이머를 맞춰 두고 안내 화면으로
                    timerViewModel.prepareGuide(day, GuideContent.day(day).minutes)
                    navController.navigate("guide/$day")
                },
                timerViewModel = timerViewModel // MainScreen에 timerViewModel 전달
            )
        }

        // 7일 가이드 안내 화면 (바텀바 없는 전체 화면)
        composable(
            route = "guide/{day}",
            arguments = listOf(navArgument("day") { type = NavType.IntType })
        ) { entry ->
            val day = entry.arguments?.getInt("day") ?: 1
            GuideIntroScreen(
                day = day,
                onFinish = {
                    // 천천히 눈이 감기는 전환 -> 세션. 안내 화면은 백스택에서 빼서
                    // 세션을 마치고 돌아오면 바로 명상 탭으로 가게 함
                    navController.navigate("transition?slow=true") {
                        popUpTo("guide/{day}") { inclusive = true }
                    }
                },
                onClose = {
                    timerViewModel.clearGuide() // 원래 고른 시간으로 되돌림
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "transition?slow={slow}",
            arguments = listOf(navArgument("slow") {
                type = NavType.BoolType
                defaultValue = false // 다이얼 시작은 navigate("transition") 그대로 -> 기존 속도
            })
        ) { entry ->
            val slow = entry.arguments?.getBoolean("slow") ?: false
            EyeBlinkTransition (
                onComplete = {
                    navController.navigate("ripple") {
                        popUpTo("transition?slow={slow}") {
                            inclusive = true // 'transition' 목적지 자체도 제거합니다.
                        }
                    }
                },
                closeDurationMillis = if (slow) 1700 else 800
            )
        }

        composable("ripple") {
            RippleScreen(
                timerViewModel = timerViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
