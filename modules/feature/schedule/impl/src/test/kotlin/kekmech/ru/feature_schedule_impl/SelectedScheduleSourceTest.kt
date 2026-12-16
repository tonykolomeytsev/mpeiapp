package kekmech.ru.feature_schedule_impl

import android.content.SharedPreferences
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_schedule_api.domain.model.ScheduleType
import kekmech.ru.feature_schedule_api.domain.model.SelectedSchedule
import kekmech.ru.feature_schedule_impl.data.datasource.SelectedScheduleSource

internal class SelectedScheduleSourceTest : StringSpec({

    "Descriptive room schedule preserves ROOM type across app restart" {
        val prefs = MemoryPreferences()
        val expected = SelectedSchedule(
            name = "Спортивные объекты/спортзал",
            type = ScheduleType.ROOM,
        )

        Holder(prefs).selectedSchedule = expected

        // Fresh holder simulates a new process after app restart (in-memory cache is empty)
        Holder(prefs).selectedSchedule shouldBe expected
    }

    "Ambiguous descriptive rooms that look like person names preserve ROOM type across restart" {
        val descriptiveRooms = listOf(
            "Большой актовый зал",
            "ВВ зал",
            "Кафедра ФиС, каб.5",
            "М-200(лаб)",
            "Зал №1",
        )
        descriptiveRooms.forEach { roomName ->
            val prefs = MemoryPreferences()
            val expected = SelectedSchedule(name = roomName, type = ScheduleType.ROOM)

            Holder(prefs).selectedSchedule = expected
            Holder(prefs).selectedSchedule shouldBe expected
        }
    }

    "All schedule types round-trip across app restart" {
        val schedules = listOf(
            SelectedSchedule(name = "С-12-16", type = ScheduleType.GROUP),
            SelectedSchedule(name = "Иванов Иван Иванович", type = ScheduleType.PERSON),
            SelectedSchedule(name = "Б-405", type = ScheduleType.ROOM),
            SelectedSchedule(name = "Спортивные объекты/спортзал", type = ScheduleType.ROOM),
        )
        schedules.forEach { expected ->
            val prefs = MemoryPreferences()
            Holder(prefs).selectedSchedule = expected
            Holder(prefs).selectedSchedule shouldBe expected
        }
    }

    "Saved type is parsed case-insensitively" {
        val prefs = MemoryPreferences(
            "selected_group" to "Спортивные объекты/спортзал",
            "selected_schedule_type" to "room",
        )

        Holder(prefs).selectedSchedule shouldBe SelectedSchedule(
            name = "Спортивные объекты/спортзал",
            type = ScheduleType.ROOM,
        )
    }

    "Missing persisted type falls back to inferring type from name" {
        val cases = listOf(
            "С-12-16" to ScheduleType.GROUP,
            "Б-405" to ScheduleType.ROOM,
            "Ж-120а" to ScheduleType.ROOM,
            "М 1/2" to ScheduleType.ROOM,
            "Иванов Иван Иванович" to ScheduleType.PERSON,
        )
        cases.forEach { (name, expectedType) ->
            val prefs = MemoryPreferences("selected_group" to name)

            Holder(prefs).selectedSchedule shouldBe SelectedSchedule(name = name, type = expectedType)
        }
    }

    "Unknown persisted type falls back to inferring type from name" {
        val prefs = MemoryPreferences(
            "selected_group" to "С-12-16",
            "selected_schedule_type" to "UNKNOWN_LEGACY_VALUE",
        )

        Holder(prefs).selectedSchedule shouldBe SelectedSchedule(
            name = "С-12-16",
            type = ScheduleType.GROUP,
        )
    }

    "Updating selected schedule replaces both in-memory cache and persisted preferences" {
        val prefs = MemoryPreferences()
        val holder = Holder(prefs)

        holder.selectedSchedule = SelectedSchedule(name = "С-12-16", type = ScheduleType.GROUP)
        holder.selectedSchedule = SelectedSchedule(
            name = "Спортивные объекты/спортзал",
            type = ScheduleType.ROOM,
        )

        val expected = SelectedSchedule(
            name = "Спортивные объекты/спортзал",
            type = ScheduleType.ROOM,
        )
        holder.selectedSchedule shouldBe expected
        Holder(prefs).selectedSchedule shouldBe expected
    }

    "Missing or blank schedule name throws IllegalStateException" {
        listOf(null, "", "   ").forEach { rawName ->
            val prefs = MemoryPreferences().apply {
                if (rawName != null) edit().putString("selected_group", rawName).apply()
            }

            shouldThrow<IllegalStateException> { Holder(prefs).selectedSchedule }
        }
    }
})

private class Holder(prefs: SharedPreferences) {
    var selectedSchedule: SelectedSchedule by SelectedScheduleSource(prefs)
}

private class MemoryPreferences(
    vararg initial: Pair<String, Any?>,
) : SharedPreferences {

    private val values = initial.toMap().toMutableMap()

    override fun getString(key: String?, defValue: String?): String? =
        values[key] as String? ?: defValue

    override fun getAll(): Map<String, *> = values
    override fun getStringSet(key: String?, defValues: Set<String>?): Set<String>? = error("not used")
    override fun getInt(key: String?, defValue: Int): Int = error("not used")
    override fun getLong(key: String?, defValue: Long): Long = error("not used")
    override fun getFloat(key: String?, defValue: Float): Float = error("not used")
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = error("not used")
    override fun contains(key: String?): Boolean = key in values

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) = Unit

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) = Unit

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val changes = mutableMapOf<String, Any?>()

        override fun putString(key: String, value: String?): SharedPreferences.Editor {
            changes[key] = value
            return this
        }

        override fun remove(key: String): SharedPreferences.Editor {
            changes[key] = null
            return this
        }

        override fun apply() {
            values.putAll(changes)
        }

        override fun commit(): Boolean {
            values.putAll(changes)
            return true
        }

        override fun putStringSet(key: String?, values: Set<String>?) = error("not used")
        override fun putInt(key: String?, value: Int) = error("not used")
        override fun putLong(key: String?, value: Long) = error("not used")
        override fun putFloat(key: String?, value: Float) = error("not used")
        override fun putBoolean(key: String?, value: Boolean) = error("not used")
        override fun clear() = error("not used")
    }
}
