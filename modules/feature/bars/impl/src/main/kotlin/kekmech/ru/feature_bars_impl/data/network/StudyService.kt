package kekmech.ru.feature_bars_impl.data.network

import kekmech.ru.feature_bars_impl.data.model.CurriculumReportDto
import kekmech.ru.lib_network.BackendServiceUrl
import kekmech.ru.lib_network.EndpointUrl
import retrofit2.http.Body
import retrofit2.http.POST

@EndpointUrl(BackendServiceUrl.STUDY)
internal interface StudyService {

    /** Any status but 2xx throws [retrofit2.HttpException] */
    @POST("v1/curricula")
    suspend fun uploadCurriculum(@Body report: CurriculumReportDto)
}
