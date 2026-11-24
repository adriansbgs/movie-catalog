package com.moviecatalog.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

class TmdbApiTest {
    private lateinit var server: MockWebServer

    @Before fun setUp() { server = MockWebServer().also { it.start() } }
    @After fun tearDown() { server.shutdown() }

    private fun api() = createTmdbApi(server.url("/3/").toString(), "tok")

    @Test fun discoverMovies_sendsBearerAndParsesPage() = runTest {
        server.enqueue(MockResponse().setBody("""{"page":2,"total_pages":10,"results":[{"id":1,"title":"A","poster_path":null,"extra":"x"}]}"""))
        val res = api().discoverMovies(page = 2)
        val req = server.takeRequest()
        assertEquals("Bearer tok", req.getHeader("Authorization"))
        assertTrue(req.path!!.startsWith("/3/discover/movie?page=2"))
        assertEquals(2, res.page); assertEquals(10, res.totalPages); assertNull(res.results[0].posterPath)
        assertFalse(req.path!!.contains("primary_release_date"))
    }

    @Test fun discoverMovies_withReleaseFilter_sendsDateAndVoteParams() = runTest {
        server.enqueue(MockResponse().setBody("""{"page":1,"results":[]}"""))
        api().discoverMovies(1, releasedFrom = "2026-09-27", releasedTo = "2026-11-26", minVoteCount = 20)
        val url = server.takeRequest().requestUrl!!
        assertEquals("2026-09-27", url.queryParameter("primary_release_date.gte"))
        assertEquals("2026-11-26", url.queryParameter("primary_release_date.lte"))
        assertEquals("20", url.queryParameter("vote_count.gte"))
    }

    @Test fun movieDetail_parsesAppendedVideosAndReviews() = runTest {
        server.enqueue(MockResponse().setBody("""{"id":5,"title":"T","overview":"o","vote_count":3,
            "videos":{"results":[{"key":"abc","site":"YouTube","type":"Trailer","official":true}]},
            "reviews":{"results":[{"id":"r1","author":"x","content":"c","created_at":"2024-01-01T00:00:00Z","author_details":{"avatar_path":null,"rating":null}}]}}"""))
        val d = api().movieDetail(5)
        val req = server.takeRequest()
        assertTrue(req.path!!.contains("append_to_response=videos%2Creviews") || req.path!!.contains("append_to_response=videos,reviews"))
        assertEquals("abc", d.videos.results[0].key)
        assertEquals(1, d.reviews.results.size)
    }

    @Test fun movieDetail_missingOptionalBlocks_defaultsToEmpty() = runTest {
        server.enqueue(MockResponse().setBody("""{"id":5,"title":"T"}"""))
        val d = api().movieDetail(5)
        assertEquals("", d.overview)
        assertTrue(d.genres.isEmpty()); assertTrue(d.videos.results.isEmpty()); assertTrue(d.reviews.results.isEmpty())
        assertNull(d.runtime)
    }

    @Test fun http401_throwsHttpException() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))
        assertThrows(HttpException::class.java) { kotlinx.coroutines.runBlocking { api().movieDetail(1) } }
    }
}
