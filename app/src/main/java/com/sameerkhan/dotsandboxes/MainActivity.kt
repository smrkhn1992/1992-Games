package com.sameerkhan.dotsandboxes

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerkhan.dotsandboxes.ui.game.GameScreen
import com.sameerkhan.dotsandboxes.ui.game.SosScreen
import com.sameerkhan.dotsandboxes.ui.game.TicTacToeScreen
import com.sameerkhan.dotsandboxes.ui.home.HomeScreen
import com.sameerkhan.dotsandboxes.ui.result.ResultScreen
import com.sameerkhan.dotsandboxes.ui.result.SosResultScreen
import com.sameerkhan.dotsandboxes.ui.result.TicTacToeResultScreen
import com.sameerkhan.dotsandboxes.ui.theme.DotsTheme
import com.sameerkhan.dotsandboxes.ui.theme.Palette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            DotsTheme {
                DotsApp(viewModel(factory = GameViewModel.factory(application)))
            }
        }
    }
}

@Composable
fun DotsApp(vm: GameViewModel) {
    // Auto-pause when the app goes to the background — but not when the screen merely rotates.
    val activity = LocalActivity.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (activity?.isChangingConfigurations != true) vm.pause()
    }

    AnimatedContent(
        targetState = vm.screen,
        transitionSpec = {
            (fadeIn(tween(380)) + scaleIn(tween(380), initialScale = 0.96f)) togetherWith fadeOut(tween(220))
        },
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Navy950),
        label = "screen",
    ) { screen ->
        when (screen) {
            Screen.HOME -> HomeScreen(vm)
            Screen.GAME -> GameScreen(vm)
            Screen.RESULT -> ResultScreen(vm)
            Screen.TTT -> TicTacToeScreen(vm)
            Screen.TTT_RESULT -> TicTacToeResultScreen(vm)
            Screen.SOS -> SosScreen(vm)
            Screen.SOS_RESULT -> SosResultScreen(vm)
        }
    }
}
