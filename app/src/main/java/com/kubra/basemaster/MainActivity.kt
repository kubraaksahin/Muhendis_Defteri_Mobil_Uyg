package com.kubra.basemaster

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kubra.basemaster.ui.screens.BaseMasterScreen
import com.kubra.basemaster.ui.theme.BaseMasterProTheme
import kotlinx.coroutines.delay

private val DarkSplashColor = Color(0xFF110D1D)
private val DarkSplashAndroidColor = AndroidColor.parseColor("#110D1D")

class MainActivity : ComponentActivity() {

    private var openTasksTabFromNotification by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(DarkSplashAndroidColor)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(DarkSplashAndroidColor),
            navigationBarStyle = SystemBarStyle.dark(DarkSplashAndroidColor)
        )

        TaskNotificationHelper.createNotificationChannel(this)
        val launchedFromNotification =
            intent?.getBooleanExtra(TaskNotificationHelper.EXTRA_OPEN_TASKS_TAB, false) == true
        handleNotificationIntent(intent)

        setContent {
            BaseMasterProTheme {
                var showSplash by remember { mutableStateOf(!launchedFromNotification) }

                if (showSplash) {
                    AppSplashOverlay(
                        onFinished = { showSplash = false }
                    )
                } else {
                    BaseMasterScreen(
                        openTasksTabFromNotification = openTasksTabFromNotification,
                        onConsumeTasksTabNotification = {
                            openTasksTabFromNotification = false
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(TaskNotificationHelper.EXTRA_OPEN_TASKS_TAB, false) == true) {
            openTasksTabFromNotification = true
            intent.removeExtra(TaskNotificationHelper.EXTRA_OPEN_TASKS_TAB)
        }
    }
}

@Composable
private fun AppSplashOverlay(
    onFinished: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(1200L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkSplashColor)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.muhendis_defteri_logo),
                contentDescription = "Mühendis Defteri Logosu",
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Text(
                text = "Mühendis Defteri",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}