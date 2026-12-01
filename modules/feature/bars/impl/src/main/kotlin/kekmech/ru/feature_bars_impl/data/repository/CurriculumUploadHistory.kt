package kekmech.ru.feature_bars_impl.data.repository

import android.content.SharedPreferences
import androidx.core.content.edit
import kekmech.ru.feature_bars_impl.data.model.CurriculumReportDto
import kotlinx.serialization.json.Json
import java.security.MessageDigest

/**
 * The last uploaded report of every group semester, kept as a hash. An unchanged skeleton isn't uploaded again,
 * so the backend gets a report when a student first has the semester and when it changes, not every night.
 */
internal class CurriculumUploadHistory(
    private val preferences: SharedPreferences,
) {

    fun isUploaded(report: CurriculumReportDto): Boolean =
        preferences.getString(keyOf(report), null) == hashOf(report)

    fun markUploaded(report: CurriculumReportDto) {
        preferences.edit { putString(keyOf(report), hashOf(report)) }
    }

    private fun keyOf(report: CurriculumReportDto) = "$KeyPrefix${report.group}:${report.semester.siteId}"

    @OptIn(ExperimentalStdlibApi::class)
    private fun hashOf(report: CurriculumReportDto): String =
        MessageDigest.getInstance("SHA-256")
            .digest(Json.encodeToString(CurriculumReportDto.serializer(), report).toByteArray())
            .toHexString()

    private companion object {

        const val KeyPrefix = "bars_curriculum_uploaded:"
    }
}
