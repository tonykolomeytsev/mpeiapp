package kekmech.ru.feature_schedule_impl

import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_schedule_api.domain.model.ScheduleType
import kekmech.ru.feature_schedule_impl.data.model.GetSearchResultsResponse
import kekmech.ru.feature_schedule_impl.data.model.ScheduleDto
import kekmech.ru.feature_schedule_impl.data.model.ScheduleTypeDto
import kekmech.ru.feature_schedule_impl.data.model.SearchResultDto
import kekmech.ru.feature_schedule_impl.data.network.ScheduleService
import kekmech.ru.feature_schedule_impl.data.repository.ScheduleSearchRepositoryImpl

class ScheduleSearchRepositoryImplTest : BehaviorSpec({
    Given("ScheduleSearchRepositoryImpl") {
        val fakeService = FakeScheduleService()
        val repository = ScheduleSearchRepositoryImpl(fakeService)

        When("Searching with Latin homoglyphs") {
            val result = repository.getSearchResults(query = "C-12-16", type = ScheduleType.GROUP)
            Then("Normalizes outbound query to Cyrillic") {
                fakeService.lastQuery shouldBe "С-12-16"
                fakeService.lastType shouldBe ScheduleType.GROUP
                result.getOrThrow().map { it.name } shouldBe listOf("С-12-16")
            }
        }
        When("Searching with non-homoglyph English text") {
            repository.getSearchResults(query = "hello", type = ScheduleType.PERSON)
            Then("Passes the original query untouched") {
                fakeService.lastQuery shouldBe "hello"
                fakeService.lastType shouldBe ScheduleType.PERSON
            }
        }
    }
}) {

    private class FakeScheduleService : ScheduleService {
        var lastQuery: String? = null
        var lastType: ScheduleType? = null

        override suspend fun getSchedule(type: String, name: String, weekOffset: Int): ScheduleDto =
            error("Not expected in search test")

        override suspend fun getSearchResults(
            query: String,
            type: ScheduleType?,
        ): GetSearchResultsResponse {
            lastQuery = query
            lastType = type
            return GetSearchResultsResponse(
                items = listOf(
                    SearchResultDto(
                        id = "1",
                        name = "С-12-16",
                        description = "ИЭТЭ",
                        type = ScheduleTypeDto.GROUP,
                    ),
                ),
            )
        }
    }
}
