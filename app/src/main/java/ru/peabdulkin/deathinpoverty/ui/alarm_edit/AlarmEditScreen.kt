package ru.peabdulkin.deathinpoverty.ui.alarm_edit

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.peabdulkin.deathinpoverty.data.AppContainer
import ru.peabdulkin.deathinpoverty.domain.model.WeekDay

@Composable
fun AlarmEditScreenRoute(
    appContainer: AppContainer,
    alarmId: Long?,
    onBack: () -> Unit,
) {
    val viewModel: AlarmEditViewModel = viewModel(
        factory = AlarmEditViewModel.factory(appContainer, alarmId),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                AlarmEditEvent.Deleted,
                AlarmEditEvent.Saved -> onBack()
            }
        }
    }

    AlarmEditScreen(
        uiState = uiState,
        onBack = onBack,
        onTimeChanged = viewModel::onTimeChanged,
        onDayClicked = viewModel::onDayClicked,
        onEnabledChanged = viewModel::onEnabledChanged,
        onSaveClicked = viewModel::saveAlarm,
        onDeleteClicked = viewModel::deleteAlarm,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun AlarmEditScreen(
    uiState: AlarmEditUiState,
    onBack: () -> Unit,
    onTimeChanged: (Int, Int) -> Unit,
    onDayClicked: (WeekDay) -> Unit,
    onEnabledChanged: (Boolean) -> Unit,
    onSaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (uiState.isExistingAlarm) "Редактирование" else "Новый будильник")
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Назад")
                    }
                },
                actions = {
                    TextButton(onClick = onSaveClicked) {
                        Text("Сохранить")
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                    ),
                )
                .padding(innerPadding),
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Загрузка...")
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ElevatedCard(
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Время",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "%02d:%02d".format(uiState.hour, uiState.minute),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Button(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute -> onTimeChanged(hour, minute) },
                                        uiState.hour,
                                        uiState.minute,
                                        true,
                                    ).show()
                                },
                            ) {
                                Text("Выбрать время")
                            }
                        }
                    }

                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Дни недели",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Если не выбрать ни одного дня, будильник сработает один раз.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                WeekDay.entries.forEach { day ->
                                    FilterChip(
                                        selected = uiState.selectedDays.contains(day),
                                        onClick = { onDayClicked(day) },
                                        label = { Text(day.shortLabel) },
                                    )
                                }
                            }
                        }
                    }

                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Будильник включён",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (uiState.enabled) {
                                        "Сработает по расписанию."
                                    } else {
                                        "Будильник сохранится, но не будет активен."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.enabled,
                                onCheckedChange = onEnabledChanged,
                            )
                        }
                    }

                    if (uiState.isExistingAlarm) {
                        OutlinedButton(
                            onClick = onDeleteClicked,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Удалить будильник")
                        }
                    }
                }
            }
        }
    }
}
