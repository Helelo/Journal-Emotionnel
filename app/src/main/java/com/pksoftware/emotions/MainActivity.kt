package com.pksoftware.emotions

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pksoftware.emotions.ui.AppViewModel
import com.pksoftware.emotions.ui.Screen
import com.pksoftware.emotions.ui.screens.HomeScreen
import com.pksoftware.emotions.ui.screens.ReportScreen
import com.pksoftware.emotions.ui.screens.SetupScreen
import com.pksoftware.emotions.ui.screens.TestScreen
import com.pksoftware.emotions.ui.theme.EvaluationDesEmotionsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EvaluationDesEmotionsTheme {
                App()
            }
        }
    }
}

@Composable
private fun App(vm: AppViewModel = viewModel()) {
    Crossfade(targetState = vm.screen, animationSpec = tween(150), label = "screen") { screen ->
        when (screen) {
            Screen.Home -> HomeScreen(
                history = vm.history,
                onNewTest = vm::openSetup,
                onOpen = vm::openReport,
                onDelete = vm::delete,
            )

            Screen.Setup -> {
                BackHandler(onBack = vm::goHome)
                SetupScreen(
                    patientName = vm.patientName,
                    onPatientNameChange = { vm.patientName = it },
                    therapistName = vm.therapistName,
                    onTherapistNameChange = { vm.therapistName = it },
                    event = vm.event,
                    onEventChange = { vm.event = it },
                    onBack = vm::goHome,
                    onStart = vm::startTest,
                )
            }

            Screen.Test -> TestScreen(
                words = vm.words,
                index = vm.currentIndex,
                event = vm.event,
                undoneAnswer = vm.undoneAnswer,
                onAnswer = vm::answer,
                onUndo = vm::undo,
                onQuit = vm::goHome,
            )

            is Screen.Report -> ReportScreen(record = screen.record, onHome = vm::goHome)
        }
    }
}
