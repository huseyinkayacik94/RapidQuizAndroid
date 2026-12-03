package com.huseyink.rapidquiz.data

import com.huseyink.rapidquiz.Network
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Real Retrofit + OkHttp against MockWebServer: request shape (paths, headers, bodies)
 * and conversion of error responses into [ApiError].
 */
class QuizRepositoryHttpTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: QuizRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        // Same shape as production: base URL with a path and no trailing slash.
        val baseUrl = server.url("/api/v1").toString()
        val api = Network.createApiService(baseUrl = baseUrl, clientVersion = "1.0.0")
        repository = QuizRepository(api, Network.json)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun enqueue(code: Int, body: String, contentType: String = "application/json") {
        server.enqueue(
            MockResponse.Builder()
                .code(code)
                .setHeader("Content-Type", contentType)
                .body(body)
                .build(),
        )
    }

    private fun resource(name: String): String =
        requireNotNull(javaClass.classLoader?.getResource(name)).readText()

    // ---- Requests ----

    @Test
    fun sendsClientHeaders_andUsesPathUnderBaseUrl() = runTest {
        enqueue(200, resource("categories.json"))

        val result = repository.categories()

        assertEquals(5, result.getOrThrow().size)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/v1/categories/", request.url.encodedPath)
        assertEquals("android", request.headers["X-Client-Type"])
        assertEquals("1.0.0", request.headers["X-Client-Version"])
        assertEquals("application/json", request.headers["Accept"])
    }

    @Test
    fun createSession_postsCategory() = runTest {
        enqueue(201, resource("session_created.json"))

        val dto = repository.createSession("yapay-zeka").getOrThrow()

        assertEquals("yapay-zeka", dto.category.slug)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/sessions/", request.url.encodedPath)
        assertEquals("""{"category":"yapay-zeka"}""", request.body?.utf8())
        assertTrue(request.headers["Content-Type"]!!.startsWith("application/json"))
    }

    @Test
    fun submitAnswer_timeout_sendsChoiceIdNull() = runTest {
        enqueue(200, resource("answer_final.json"))

        assertTrue(repository.submitAnswer("abc", questionId = 412, choiceId = null).isSuccess)

        val request = server.takeRequest()
        assertEquals("/api/v1/sessions/abc/answers/", request.url.encodedPath)
        assertEquals("""{"question_id":412,"choice_id":null}""", request.body?.utf8())
    }

    @Test
    fun current_usesSessionPath() = runTest {
        enqueue(200, resource("current.json"))

        assertTrue(repository.current("abc").isSuccess)

        assertEquals("/api/v1/sessions/abc/current/", server.takeRequest().url.encodedPath)
    }

    @Test
    fun finish_postsPlayerName() = runTest {
        enqueue(200, resource("finish.json"))

        val dto = repository.finish("abc", "Ayşe").getOrThrow()

        assertEquals(4, dto.rank)
        val request = server.takeRequest()
        assertEquals("/api/v1/sessions/abc/finish/", request.url.encodedPath)
        assertEquals("""{"player_name":"Ayşe"}""", request.body?.utf8())
    }

    @Test
    fun leaderboard_allTab_sendsCategoryAll() = runTest {
        enqueue(200, resource("leaderboard_all.json"))

        assertTrue(repository.leaderboard(null).isSuccess)

        val url = server.takeRequest().url
        assertEquals("/api/v1/leaderboard/", url.encodedPath)
        assertEquals("all", url.queryParameter("category"))
        assertEquals("all", url.queryParameter("period"))
        assertEquals("10", url.queryParameter("limit"))
    }

    @Test
    fun leaderboard_categoryTab_sendsSlug() = runTest {
        enqueue(200, resource("leaderboard_empty.json"))

        assertTrue(repository.leaderboard("fizik").isSuccess)

        assertEquals("fizik", server.takeRequest().url.queryParameter("category"))
    }

    // ---- Errors ----

    @Test
    fun sessionExpired_410() = runTest {
        enqueue(410, """{ "error": { "code": "session_expired", "message": "Oturumun süresi doldu." } }""")

        val error = repository.current("abc").apiError!!

        assertEquals(ApiError.SESSION_EXPIRED, error.code)
        assertEquals("Oturumun süresi doldu.", error.message)
        assertEquals(410, error.status)
    }

    @Test
    fun notFound_404_liveBody() = runTest {
        enqueue(404, """{"error":{"code":"not_found","message":"Quiz oturumu bulunamadı."}}""")

        val error = repository.current("00000000-0000-0000-0000-000000000000").apiError!!

        assertEquals(ApiError.NOT_FOUND, error.code)
        assertEquals("Quiz oturumu bulunamadı.", error.message)
    }

    @Test
    fun validationError_400_withFields() = runTest {
        enqueue(
            400,
            """{ "error": { "code": "validation_error", "message": "Bu isim kullanılamaz.",
                 "fields": { "player_name": ["Bu isim kullanılamaz."] } } }""",
        )

        val error = repository.finish("abc", "x").apiError!!

        assertEquals(ApiError.VALIDATION_ERROR, error.code)
        assertEquals(mapOf("player_name" to listOf("Bu isim kullanılamaz.")), error.fields)
    }

    @Test
    fun wrongQuestion_409() = runTest {
        enqueue(409, """{ "error": { "code": "wrong_question", "message": "Bu soru şu anki soru değil." } }""")

        val error = repository.submitAnswer("abc", 1, 2).apiError!!

        assertEquals(ApiError.WRONG_QUESTION, error.code)
        assertEquals(409, error.status)
        assertEquals(1, server.requestCount) // not retried: only network errors are
    }

    @Test
    fun rateLimited_429_readsRetryAfter() = runTest {
        enqueue(429, """{ "error": { "code": "rate_limited", "message": "Çok fazla istek.", "retry_after": 42 } }""")

        val error = repository.createSession("fizik").apiError!!

        assertEquals(ApiError.RATE_LIMITED, error.code)
        assertEquals(42, error.retryAfter)
    }

    @Test
    fun serverError_500_htmlBody_becomesGenericError() = runTest {
        enqueue(500, "<html><body>Internal Server Error</body></html>", contentType = "text/html")

        val error = repository.categories().apiError!!

        assertEquals(ApiError.ERROR, error.code)
        assertEquals(500, error.status)
        assertEquals("", error.message)
    }

    @Test
    fun ok_withHtmlBody_becomesGenericError() = runTest {
        // What the web site (not the API) returns for /api/v1/categories/.
        enqueue(200, "<!doctype html><html><head></head><body><div id=\"app\"></div></body></html>", "text/html")

        val error = repository.categories().apiError!!

        assertEquals(ApiError.ERROR, error.code)
        assertNull(error.status)
    }

    @Test
    fun noConnection_becomesNetworkError() = runTest {
        server.close()

        val error = repository.categories().apiError!!

        assertEquals(ApiError.NETWORK_ERROR, error.code)
        assertNull(error.status)
    }
}
