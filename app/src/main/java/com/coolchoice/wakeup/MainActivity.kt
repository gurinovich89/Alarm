package com.coolchoice.wakeup

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.coolchoice.wakeup.data.AlarmEntity
import com.coolchoice.wakeup.ui.AlarmViewModel
import com.coolchoice.wakeup.ui.theme.WakeUpTheme

private data object RouteA

private data class RouteB(val id: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WakeUpTheme {
                val backStack = remember { mutableStateListOf<Any>(RouteA) }
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeLastOrNull() },
                    entryProvider = { key ->
                        when (key) {
                            is RouteA -> NavEntry(key) {
                                AlarmListCompose(onEditAlarmClick = {
                                    backStack.add(RouteB("123"))
                                })
                            }

                            is RouteB -> NavEntry(key) {
                                //TODO
                                Log.i("west__", "is RouteB -> NavEntry(key)")
                                EditAlarmScreen(alarmId = null, backStack)
                            }

                            else -> {
                                error("Unknown route: $key")
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun AlarmListCompose(
    modifier: Modifier = Modifier,
    onEditAlarmClick: (AlarmEntity?) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val vm: AlarmViewModel = if (activity != null) {
        viewModel(viewModelStoreOwner = activity)
    } else {
        // Fallback (may not work in Preview for AndroidViewModel); list will be empty
        viewModel()
    }
    val alarmsState = vm.alarms.collectAsState()

    Box(modifier = modifier.fillMaxSize()
        .padding(WindowInsets.statusBars.asPaddingValues())
        .padding(WindowInsets.navigationBars.asPaddingValues())
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(
                items = alarmsState.value,
                key = { it.id }
            ) { alarm ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onEditAlarmClick(alarm) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(
                        checked = alarm.enabled,
                        onCheckedChange = { enabled -> vm.toggleEnabled(alarm, enabled) }
                    )
                    Spacer(modifier = Modifier.padding(start = 16.dp))
                    Text(text = formatAlarmTime(alarm.hour, alarm.minute))
                }
            }
        }

        FloatingActionButton(
            onClick = { onEditAlarmClick(null) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Text("+")
        }
    }
}

@Composable
fun EditAlarmScreen(alarmId: Long?, backStack: SnapshotStateList<Any>) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val vm: AlarmViewModel = if (activity != null) {
        viewModel(viewModelStoreOwner = activity)
    } else {
        viewModel()
    }

    var hourText by rememberSaveable { mutableStateOf("8") }
    var minuteText by rememberSaveable { mutableStateOf("00") }
    var enabled by rememberSaveable { mutableStateOf(true) }

    val selected = vm.selectedAlarm.collectAsState()

    LaunchedEffect(alarmId) {
        if (alarmId != null) vm.loadAlarm(alarmId) else vm.clearSelected()
    }
    LaunchedEffect(selected.value?.id) {
        selected.value?.let { alarm ->
            hourText = alarm.hour.toString()
            minuteText = alarm.minute.toString().padStart(2, '0')
            enabled = alarm.enabled
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(WindowInsets.statusBars.asPaddingValues())
            .padding(WindowInsets.navigationBars.asPaddingValues())
            .padding(16.dp)
    ) {
        Text(text = if (alarmId == null) "Add Alarm" else "Edit Alarm")

        Spacer(Modifier.padding(top = 8.dp))

        Text(text = "Hour (0-23)")
        TextField(
            value = hourText,
            onValueChange = { value -> if (value.length <= 2 && value.all { it.isDigit() }) hourText = value },
            singleLine = true
        )

        Spacer(Modifier.padding(top = 8.dp))

        Text(text = "Minute (0-59)")
        TextField(
            value = minuteText,
            onValueChange = { value -> if (value.length <= 2 && value.all { it.isDigit() }) minuteText = value },
            singleLine = true
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 12.dp)
        ) {
            Switch(checked = enabled, onCheckedChange = { enabled = it })
            Spacer(Modifier.padding(start = 8.dp))
            Text(text = "Enabled")
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                val h = hourText.toIntOrNull()
                val m = minuteText.toIntOrNull()
                if (h == null || m == null || h !in 0..23 || m !in 0..59) {
                    return@Button
                }
                vm.saveAlarm(
                    alarmId = alarmId,
                    hour = h,
                    minute = m,
                    enabled = enabled
                ) {
                    backStack.removeLastOrNull()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save")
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
        val navController = rememberNavController()
        AlarmListCompose(
            onEditAlarmClick = { }
        )
    }
}

