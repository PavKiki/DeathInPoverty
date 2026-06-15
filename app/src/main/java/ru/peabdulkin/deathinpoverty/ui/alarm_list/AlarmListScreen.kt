package ru.peabdulkin.deathinpoverty.ui.alarm_list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.peabdulkin.deathinpoverty.data.AppContainer
import ru.peabdulkin.deathinpoverty.domain.model.Alarm

@Composable
fun AlarmListScreenRoute(
    appContainer: AppContainer,
    onCreateAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
    onPreviewAlarm: () -> Unit,
) {
    val viewModel: AlarmListViewModel = viewModel(
        factory = AlarmListViewModel.factory(appContainer),
    )
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()

    AlarmListScreen(
        alarms = alarms,
        onCreateAlarm = onCreateAlarm,
        onEditAlarm = onEditAlarm,
        onPreviewAlarm = onPreviewAlarm,
        onAlarmEnabledChanged = viewModel::onAlarmEnabledChanged,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun AlarmListScreen(
    alarms: List<Alarm>,
    onCreateAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
    onPreviewAlarm: () -> Unit,
    onAlarmEnabledChanged: (Long, Boolean) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Будильники")
                },
                actions = {
                    TextButton(onClick = onPreviewAlarm) {
                        Text("Превью")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateAlarm) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ),
                )
                .padding(innerPadding),
        ) {
            if (alarms.isEmpty()) {
                EmptyAlarmState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                ) {
                    items(
                        items = alarms,
                        key = { alarm -> alarm.id },
                    ) { alarm ->
                        AlarmCard(
                            alarm = alarm,
                            onClick = { onEditAlarm(alarm.id) },
                            onEnabledChanged = { isEnabled ->
                                onAlarmEnabledChanged(alarm.id, isEnabled)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAlarmState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Будильников пока нет",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Нажми на плюс и создай первый будильник.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun AlarmCard(
    alarm: Alarm,
    onClick: () -> Unit,
    onEnabledChanged: (Boolean) -> Unit,
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = alarm.formattedTime(),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = alarm.repeatSummary(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = onEnabledChanged,
                )
            }

            Text(
                text = if (alarm.enabled) "Активен" else "Выключен",
                style = MaterialTheme.typography.labelLarge,
                color = if (alarm.enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
