package kekmech.ru.lib_network.di

import kekmech.ru.lib_network.AppEnvironment
import kekmech.ru.lib_network.BackendServiceUrl
import kekmech.ru.lib_network.EndpointUrl
import kekmech.ru.lib_network.ServiceUrlResolver
import kekmech.ru.lib_network.buildApi
import kekmech.ru.lib_network.getServiceUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import kotlin.test.assertEquals
import kotlin.test.assertNotSame

internal class NetworkModuleTest {

    @BeforeEach
    fun setUp() {
        ServiceUrlResolver.setAppEnvironment(AppEnvironment.PROD)
    }

    @AfterEach
    fun tearDown() {
        ServiceUrlResolver.setAppEnvironment(AppEnvironment.PROD)
    }

    @Test
    fun `each Retrofit Builder resolution returns a distinct instance`() {
        val koin = createTestKoin()

        val first = koin.get<Retrofit.Builder>()
        val second = koin.get<Retrofit.Builder>()

        assertNotSame(first, second)
    }

    @Test
    fun `StudyService initialized before ScheduleService preserves each base URL`() = runBlocking {
        val koin = createTestKoin()

        val studyService = koin.get<Retrofit.Builder>().buildApi<FakeStudyService>()
        val scheduleService = koin.get<Retrofit.Builder>().buildApi<FakeScheduleService>()

        assertEquals(
            expected = "https://api.kekmech.com/mpeix/study/v1/curricula",
            actual = studyService.uploadCurriculum().capturedUrl(),
        )
        assertEquals(
            expected = "https://api.kekmech.com/mpeix/schedule/v1/group/A-01-26/schedule/0",
            actual = scheduleService.getSchedule(name = "A-01-26", offset = 0).capturedUrl(),
        )
    }

    @Test
    fun `ScheduleService initialized before StudyService preserves each base URL`() = runBlocking {
        val koin = createTestKoin()

        val scheduleService = koin.get<Retrofit.Builder>().buildApi<FakeScheduleService>()
        val studyService = koin.get<Retrofit.Builder>().buildApi<FakeStudyService>()

        assertEquals(
            expected = "https://api.kekmech.com/mpeix/schedule/v1/group/A-01-26/schedule/1",
            actual = scheduleService.getSchedule(name = "A-01-26", offset = 1).capturedUrl(),
        )
        assertEquals(
            expected = "https://api.kekmech.com/mpeix/study/v1/curricula",
            actual = studyService.uploadCurriculum().capturedUrl(),
        )
    }

    @Test
    fun `interleaved baseUrl mutation on two resolved builders does not cross-contaminate`() = runBlocking {
        val koin = createTestKoin()

        val scheduleBuilder = koin.get<Retrofit.Builder>()
        val studyBuilder = koin.get<Retrofit.Builder>()

        scheduleBuilder.baseUrl(getServiceUrl(FakeScheduleService::class.java))
        studyBuilder.baseUrl(getServiceUrl(FakeStudyService::class.java))

        val scheduleService = scheduleBuilder.build().create(FakeScheduleService::class.java)
        val studyService = studyBuilder.build().create(FakeStudyService::class.java)

        assertEquals(
            expected = "https://api.kekmech.com/mpeix/schedule/v1/group/A-01-26/schedule/2",
            actual = scheduleService.getSchedule(name = "A-01-26", offset = 2).capturedUrl(),
        )
        assertEquals(
            expected = "https://api.kekmech.com/mpeix/study/v1/curricula",
            actual = studyService.uploadCurriculum().capturedUrl(),
        )
    }

    @Test
    fun `concurrent initialization and invocation of StudyService and ScheduleService isolates URLs`() {
        val executor = Executors.newFixedThreadPool(2)
        try {
            repeat(50) { iteration ->
                val koin = createTestKoin()
                val barrier = CyclicBarrier(2)

                val scheduleFuture = executor.submit<String> {
                    barrier.await()
                    val service = koin.get<Retrofit.Builder>().buildApi<FakeScheduleService>()
                    runBlocking {
                        service.getSchedule(name = "A-01-26", offset = iteration).capturedUrl()
                    }
                }
                val studyFuture = executor.submit<String> {
                    barrier.await()
                    val service = koin.get<Retrofit.Builder>().buildApi<FakeStudyService>()
                    runBlocking {
                        service.uploadCurriculum().capturedUrl()
                    }
                }

                assertEquals(
                    expected = "https://api.kekmech.com/mpeix/schedule/v1/group/A-01-26/schedule/$iteration",
                    actual = scheduleFuture.get(),
                )
                assertEquals(
                    expected = "https://api.kekmech.com/mpeix/study/v1/curricula",
                    actual = studyFuture.get(),
                )
            }
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `concurrent requests on already created services preserve each base URL`() = runBlocking {
        val koin = createTestKoin()
        val scheduleService = koin.get<Retrofit.Builder>().buildApi<FakeScheduleService>()
        val studyService = koin.get<Retrofit.Builder>().buildApi<FakeStudyService>()

        val results = (0 until 20).map { offset ->
            async(Dispatchers.Default) {
                val scheduleUrl = scheduleService.getSchedule(name = "A-01-26", offset = offset).capturedUrl()
                val studyUrl = studyService.uploadCurriculum().capturedUrl()
                scheduleUrl to studyUrl
            }
        }.awaitAll()

        results.forEachIndexed { offset, (scheduleUrl, studyUrl) ->
            assertEquals(
                expected = "https://api.kekmech.com/mpeix/schedule/v1/group/A-01-26/schedule/$offset",
                actual = scheduleUrl,
            )
            assertEquals(
                expected = "https://api.kekmech.com/mpeix/study/v1/curricula",
                actual = studyUrl,
            )
        }
    }

    @Test
    fun `provideOkHttpClient configures connect, read, write, and call timeouts`() {
        val client = provideOkHttpClient(emptyList())

        assertEquals(expected = 15_000, actual = client.connectTimeoutMillis)
        assertEquals(expected = 15_000, actual = client.readTimeoutMillis)
        assertEquals(expected = 15_000, actual = client.writeTimeoutMillis)
        assertEquals(expected = 30_000, actual = client.callTimeoutMillis)
    }

    private fun createTestKoin(): Koin {
        val fakeClient = OkHttpClient.Builder()
            .addInterceptor(echoUrlInterceptor)
            .build()
        return koinApplication {
            allowOverride(true)
            modules(
                LibraryNetworkModule,
                module { single<OkHttpClient> { fakeClient } },
            )
        }.koin
    }

    private val echoUrlInterceptor = Interceptor { chain ->
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .header(CapturedUrlHeader, chain.request().url.toString())
            .body("".toResponseBody())
            .build()
    }

    private fun retrofit2.Response<Unit>.capturedUrl(): String =
        checkNotNull(headers()[CapturedUrlHeader]) { "Missing $CapturedUrlHeader header" }

    @EndpointUrl(BackendServiceUrl.SCHEDULE)
    private interface FakeScheduleService {

        @GET("v1/group/{name}/schedule/{offset}")
        suspend fun getSchedule(
            @Path("name") name: String,
            @Path("offset") offset: Int,
        ): retrofit2.Response<Unit>
    }

    @EndpointUrl(BackendServiceUrl.STUDY)
    private interface FakeStudyService {

        @POST("v1/curricula")
        suspend fun uploadCurriculum(): retrofit2.Response<Unit>
    }

    private companion object {

        const val CapturedUrlHeader = "X-Captured-Url"
    }
}
