package kekmech.ru.feature_schedule_impl.data.datasource

import android.content.SharedPreferences
import kekmech.ru.feature_schedule_api.domain.model.ScheduleType
import kekmech.ru.feature_schedule_api.domain.model.SelectedSchedule
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * Wrapper to support migration of old versions of the app to the new data format
 *
 * In the early stages of its existence, the app could only display group schedules.
 * Therefore, the name of the selected group was stored in [SharedPreferences] in the
 * `selected_group` text field.
 *
 * Currently, this field can hold the name of any schedule, including teacher and classroom
 * names. In connection with the emergence of new types of schedules, it became necessary
 * to store the type of schedules in a separate field. Thus, the complete key of a
 * schedule is not only its name, but also its type.
 */
internal class SelectedScheduleSource(
    private val sharedPreferences: SharedPreferences,
) : ReadWriteProperty<Any, SelectedSchedule> {


    private var selectedSchedule: SelectedSchedule? = null

    override fun getValue(
        thisRef: Any,
        property: KProperty<*>,
    ): SelectedSchedule {
        selectedSchedule?.let { return it }
        // load name from preferences and interrupt process if there is no name. Empty schedule
        // name is initial app state which let us understand we should start onboarding
        val selectedScheduleName = sharedPreferences
            .getString(KeySelectedScheduleName, null)
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("SelectedSchedule is empty")
        // use the persisted type when present; derive from name only as a fallback when absent
        // (for app update v1+ to v2+ or tests that only seed `selected_group`)
        val selectedScheduleType = sharedPreferences
            .getString(KeySelectedScheduleType, null)
            ?.let(::parseScheduleType)
            ?: inferScheduleType(selectedScheduleName)

        return SelectedSchedule(
            name = selectedScheduleName,
            type = selectedScheduleType,
        ).also { selectedSchedule = it }
    }

    override fun setValue(
        thisRef: Any,
        property: KProperty<*>,
        value: SelectedSchedule,
    ) {
        selectedSchedule = value
        sharedPreferences
            .edit()
            .putString(KeySelectedScheduleName, value.name)
            .putString(KeySelectedScheduleType, value.type.name)
            .apply()
    }

    private fun parseScheduleType(rawType: String): ScheduleType? =
        ScheduleType.entries.firstOrNull { it.name.equals(rawType, ignoreCase = true) }

    private fun inferScheduleType(name: String): ScheduleType =
        when {
            name.matches(GroupNumberPattern) -> ScheduleType.GROUP
            name.matches(RoomNamePattern) -> ScheduleType.ROOM
            else -> ScheduleType.PERSON
        }

    companion object {

        private const val KeySelectedScheduleName = "selected_group"
        private const val KeySelectedScheduleType = "selected_schedule_type"

        val GroupNumberPattern = "[а-яА-ЯёЁ]+-[а-яА-ЯёЁ0-9]+-[0-9]+".toRegex()

        /** Legacy short room format fallback (`Б-405`, `Ж-120а`, `М 1/2`) when type wasn't persisted */
        val RoomNamePattern = "[а-яА-ЯёЁ]+(-[0-9]+[а-яА-ЯёЁ]?| [0-9]+/[0-9]+)".toRegex()
    }
}
