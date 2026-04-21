package ru.peabdulkin.deathinpoverty.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.peabdulkin.deathinpoverty.domain.model.Alarm

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val repeatDaysMask: Int,
    val label: String,
)

fun AlarmEntity.toDomain(): Alarm {
    return Alarm(
        id = id,
        hour = hour,
        minute = minute,
        enabled = enabled,
        repeatDaysMask = repeatDaysMask,
        label = label,
    )
}

fun Alarm.toEntity(): AlarmEntity {
    return AlarmEntity(
        id = id,
        hour = hour,
        minute = minute,
        enabled = enabled,
        repeatDaysMask = repeatDaysMask,
        label = label,
    )
}
