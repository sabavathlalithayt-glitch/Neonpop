package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.signOutUser
import com.example.model.AppScreen
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.AuthScreen
import com.example.ui.GameScreen
import com.example.ui.HomeScreen
import com.example.ui.LevelsScreen
import com.example.ui.MainViewModel
import com.example.ui.RewardAdDialog
import com.example.ui.SettingsAndProfileSheet
import com.example.ui.ShopScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPopTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeonPopTheme {
                NeonPopRoot()
            }
        }
    }
}

@Composable
private fun NeonPopRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedNeonPopApp(currentUserId = uid)
        }
    }
}

@Composable
private fun AuthenticatedNeonPopApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: MainViewModel = viewModel(
        key = currentUserId,
        factory = MainViewModel.factory(context)
    )

    val currentScreen by vm.currentScreen.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val scoresState by vm.levelScoresState.collectAsStateWithLifecycle()
    val ordersState by vm.coinOrdersState.collectAsStateWithLifecycle()
    val showAdDialog by vm.showAdDialog.collectAsStateWithLifecycle()
    val showSettings by vm.showSettingsSheet.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearSnackbar()
        }
    }

    // Back button navigation for secondary screens
    BackHandler(enabled = currentScreen != AppScreen.Home) {
        vm.navigateBack()
    }

    val profile: UserProfile? = (profileState as? UiState.Success)?.data
    val levelScores = (scoresState as? UiState.Success)?.data ?: emptyMap()
    val coinOrders = (ordersState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        containerColor = ObsidianVoid,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
        ) {
            Crossfade(
                targetState = currentScreen,
                animationSpec = tween(260),
                label = "screen_crossfade"
            ) { screen ->
                when (screen) {
                    AppScreen.Home -> {
                        HomeScreen(
                            profile = profile,
                            onPlayClicked = { vm.navigateTo(AppScreen.Levels) },
                            onSettingsClicked = { vm.openSettingsSheet() }
                        )
                    }

                    AppScreen.Levels -> {
                        if (profile != null) {
                            LevelsScreen(
                                profile = profile,
                                levelScores = levelScores,
                                onBack = { vm.navigateTo(AppScreen.Home) },
                                onWatchAds = { vm.openAdDialog() },
                                onOpenShop = { vm.navigateTo(AppScreen.Shop) },
                                onSelectLevel = { level -> vm.navigateTo(AppScreen.Game(level)) }
                            )
                        } else {
                            LoadingOrErrorBox(profileState)
                        }
                    }

                    AppScreen.Shop -> {
                        if (profile != null) {
                            ShopScreen(
                                profile = profile,
                                coinOrders = coinOrders,
                                onBack = { vm.navigateTo(AppScreen.Levels) },
                                onWatchAds = { vm.openAdDialog() },
                                onBuyPowerUp = { vm.buyPowerUp(it) },
                                onBuyOrEquipSkin = { vm.buyOrEquipSkin(it.id, it.name) },
                                onSubmitCoinOrder = { pack, utr, done -> vm.submitCoinOrder(pack, utr, done) },
                                onMessage = { vm.postMessage(it) }
                            )
                        } else {
                            LoadingOrErrorBox(profileState)
                        }
                    }

                    is AppScreen.Game -> {
                        if (profile != null) {
                            GameScreen(
                                levelNumber = screen.levelNumber,
                                profile = profile,
                                audioEngine = vm.audioEngine,
                                onToggleMusic = { vm.toggleMusicMute() },
                                onConsumePowerUp = { vm.consumeOrBuyPowerUp(it) },
                                onWinReward = { lvl, stars, score -> vm.claimLevelWin(lvl, stars, score) },
                                onWatchAds = { vm.openAdDialog() },
                                onNextLevel = { nextLvl -> vm.navigateTo(AppScreen.Game(nextLvl)) },
                                onBackToLevels = { vm.navigateTo(AppScreen.Levels) }
                            )
                        } else {
                            LoadingOrErrorBox(profileState)
                        }
                    }
                }
            }
        }
    }

    if (showAdDialog) {
        RewardAdDialog(
            onClaim = { vm.claimAdReward() },
            onDismiss = { vm.closeAdDialog() }
        )
    }

    if (showSettings && profile != null) {
        SettingsAndProfileSheet(
            profile = profile,
            onSave = { name, phone, musicMuted, sfxMuted ->
                vm.saveSettings(name, phone, musicMuted, sfxMuted)
            },
            onSignOut = {
                vm.closeSettingsSheet()
                vm.audioEngine.stopMusic()
                signOutUser(credentialManager, scope)
            },
            onDismiss = { vm.closeSettingsSheet() }
        )
    }
}

@Composable
private fun LoadingOrErrorBox(state: UiState<UserProfile>) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            is UiState.Error -> Text(
                text = state.message,
                color = Color(0xFFFF4D6D),
                modifier = Modifier.padding(24.dp)
            )
            else -> {
                CircularProgressIndicator(
                    color = NeonCyan,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}
