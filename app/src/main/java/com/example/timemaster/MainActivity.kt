package com.example.timemaster

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel()
        setContent {
            MaterialTheme {
                // Request Permission for Android 13+
                var hasNotificationPermission by remember {
                    mutableStateOf(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        } else true
                    )
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted -> hasNotificationPermission = isGranted }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TimeMasterApp()
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Alarm Channel"
            val descriptionText = "Channel for Countdown Alarm"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel("ALARM_ID", name, importance).apply {
                description = descriptionText
                enableVibration(true)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
}

@Composable
fun TimeMasterApp() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Time Master Pro",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(32.dp))
        DigitalClock()
        HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp))
        Stopwatch()
        HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp))
        CountdownTimer()
    }
}

@Composable
fun DigitalClock() {
    var currentTime by remember { mutableStateOf(Calendar.getInstance().time) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Calendar.getInstance().time
            delay(1000)
        }
    }

    val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("CURRENT TIME", style = MaterialTheme.typography.labelLarge, color = Color.Gray)
        Text(
            text = formatter.format(currentTime),
            fontSize = 54.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun Stopwatch() {
    var timeInNanos by remember { mutableLongStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        if (isRunning) {
            val sessionStartTime = System.nanoTime() - timeInNanos
            while (isRunning) {
                timeInNanos = System.nanoTime() - sessionStartTime
                delay(10) // Update UI frequently
            }
        }
    }

    val totalSeconds = timeInNanos / 1_000_000_000L
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val micros = (timeInNanos / 1000) % 1_000_000

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("STOPWATCH", style = MaterialTheme.typography.labelLarge, color = Color.Gray)
        Text(
            text = "%02d:%02d:%02d".format(hours, minutes, seconds),
            fontSize = 32.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = ".%06d μs".format(micros),
            fontSize = 18.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.secondary
        )

        Row(Modifier.padding(top = 16.dp)) {
            Button(onClick = { isRunning = !isRunning }) {
                Text(if (isRunning) "Pause" else "Start")
            }
            Spacer(modifier = Modifier.width(12.dp))
            OutlinedButton(onClick = {
                isRunning = false
                timeInNanos = 0L
            }) {
                Text("Reset")
            }
        }
    }
}

@Composable
fun CountdownTimer() {
    val context = LocalContext.current
    var inputMinutes by remember { mutableStateOf("1") }
    var timeLeft by remember { mutableLongStateOf(60L) }
    var isTimerActive by remember { mutableStateOf(false) }

    LaunchedEffect(isTimerActive) {
        if (isTimerActive) {
            while (isTimerActive && timeLeft > 0) {
                delay(1000)
                timeLeft--
            }
            if (timeLeft <= 0L && isTimerActive) {
                isTimerActive = false
                triggerAlarm(context)
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("COUNTDOWN", style = MaterialTheme.typography.labelLarge, color = Color.Gray)

        if (!isTimerActive) {
            OutlinedTextField(
                value = inputMinutes,
                onValueChange = { if (it.isEmpty() || it.all { char -> char.isDigit() }) inputMinutes = it },
                label = { Text("Set Minutes") },
                modifier = Modifier.width(150.dp),
                singleLine = true
            )
        }

        Text(
            text = "%02d:%02d".format(timeLeft / 60, timeLeft % 60),
            fontSize = 48.sp,
            fontFamily = FontFamily.Monospace,
            color = if (timeLeft < 10 && isTimerActive) Color.Red else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Button(
            onClick = {
                if (!isTimerActive) {
                    val mins = inputMinutes.toLongOrNull() ?: 0L
                    timeLeft = mins * 60
                }
                isTimerActive = !isTimerActive
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isTimerActive) Color.Red else MaterialTheme.colorScheme.primary
            )
        ) {
            Text(if (isTimerActive) "STOP" else "START TIMER")
        }
    }
}

fun triggerAlarm(context: Context) {
    val notificationUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

    val builder = NotificationCompat.Builder(context, "ALARM_ID")
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle("Time's Up!")
        .setContentText("Your countdown has finished.")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setSound(notificationUri)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setAutoCancel(true)

    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || 
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
        notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
    }
}
