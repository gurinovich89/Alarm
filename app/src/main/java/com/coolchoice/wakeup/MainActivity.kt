package com.coolchoice.wakeup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.coolchoice.wakeup.ui.theme.WakeUpTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.items
import kotlinx.coroutines.launch


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WakeUpTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AlarmListCompose(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun AlarmListCompose(modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val db = androidx.compose.runtime.remember(context) { com.coolchoice.wakeup.data.AlarmDatabase.getInstance(context) }
    val alarms = db.alarmDao().getAll().collectAsState(initial = emptyList())
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    androidx.compose.foundation.lazy.LazyColumn(modifier = modifier) {
        items(
            items = alarms.value,
            key = { it.id }
        ) { alarm ->
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                androidx.compose.material3.Switch(
                    checked = alarm.enabled,
                    onCheckedChange = { enabled ->
                        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            db.alarmDao().update(alarm.copy(enabled = enabled))
                        }
                    }
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(start = 16.dp))
                androidx.compose.material3.Text(
                    text = formatAlarmTime(alarm.hour, alarm.minute)
                )
            }
        }
    }
}

@Composable
private fun formatAlarmTime(hour: Int, minute: Int): String {
    val ampm = if (hour < 12) "AM" else "PM"
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val mm = minute.toString().padStart(2, '0')
    return "$h12:$mm $ampm"
}

@Preview(showBackground = true)
@Composable
fun AlarmListComposePreview() {
    WakeUpTheme {
        AlarmListCompose()
    }
}