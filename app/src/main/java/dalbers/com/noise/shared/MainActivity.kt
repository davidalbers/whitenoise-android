package dalbers.com.noise.shared

import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import dalbers.com.noise.playerscreen.view.PlayerScreen
import dalbers.com.noise.playerscreen.viewmodel.PlayerScreenViewModel
import dalbers.com.noise.service.AudioPlayerService
import dalbers.com.noise.settings.view.SettingsScreen
import dalbers.com.noise.settings.view.isDarkMode
import dalbers.com.noise.widget.publishWidgetPreviewIfNeeded
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var userPreferences: UserPreferences
    private val versionProvider = VersionProvider(this)

    private val playerViewModel by viewModels<PlayerScreenViewModel>()

    private var service: AudioPlayerService? = null
    private val playerConnection: ServiceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                className: ComponentName,
                binder: IBinder,
            ) {
                val audioPlayerBinder = binder as AudioPlayerService.AudioPlayerBinder
                service = audioPlayerBinder.service
            }

            override fun onServiceDisconnected(className: ComponentName) {
                service = null
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val serviceIntent = Intent(this, AudioPlayerService::class.java)
        startService(serviceIntent)
        bindService(serviceIntent, playerConnection, BIND_AUTO_CREATE)
        userPreferences.migrateLegacyPreferences()
        lifecycleScope.launch { publishWidgetPreviewIfNeeded(applicationContext) }

        setContent {
            val darkState =
                rememberIntPreference(
                    key = PREF_USE_DARK_MODE_KEY,
                    defaultValue = DarkModeSetting.AUTO.key,
                )

            val darkTheme = isDarkMode(darkState.value)
            DisposableEffect(darkTheme) {
                val transparent = Color.TRANSPARENT
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(transparent),
                    navigationBarStyle =
                        if (darkTheme) {
                            SystemBarStyle.dark(transparent)
                        } else {
                            SystemBarStyle.light(transparent, transparent)
                        },
                )
                onDispose {}
            }

            val navController = rememberNavController()
            WhiteNoiseTheme(darkTheme = darkTheme) {
                NavHost(
                    navController = navController,
                    startDestination = NavigationDestination.PLAYER.key,
                    enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left) },
                    exitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left) },
                    popEnterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Right) },
                    popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right) },
                ) {
                    composable(
                        NavigationDestination.PLAYER.key,
                    ) {
                        PlayerScreen(playerViewModel) {
                            navController.navigate(NavigationDestination.SETTINGS.key)
                        }
                    }
                    composable(
                        NavigationDestination.SETTINGS.key,
                    ) {
                        SettingsScreen(
                            version = versionProvider.getVersion(),
                            darkModeSetting = darkState.value,
                            onDarkModeSettingChange = { darkState.value = it },
                            onOpenProjectPage = {
                                startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/davidalbers/whitenoise-android"),
                                    ),
                                )
                            },
                            onBackPressed = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        service?.handoffControl()
    }

    override fun onStart() {
        super.onStart()
        service?.dismissNotification()
    }

    override fun onDestroy() {
        super.onDestroy()
        service = null
        // unbind the service, it will still be running
        unbindService(playerConnection)
    }
}
