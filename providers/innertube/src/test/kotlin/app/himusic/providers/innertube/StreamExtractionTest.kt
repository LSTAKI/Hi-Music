package app.himusic.providers.innertube

import app.himusic.providers.innertube.models.bodies.PlayerBody
import app.himusic.providers.innertube.requests.player
import app.himusic.providers.innertube.utils.NewPipeExtractorHelper
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class StreamExtractionTest {
    private val testVideoId = "dQw4w9WgXcQ"

    @Test
    fun `innertube player or newpipe extracts playable audio stream`() = runBlocking {
        val playerResponse = Innertube.player(PlayerBody(videoId = testVideoId))?.getOrNull()
        val directUrl = playerResponse?.streamingData?.highestQualityFormat?.url
        println("Innertube client=${playerResponse?.context?.client?.clientName}, directUrl=${directUrl != null}")

        val extracted = NewPipeExtractorHelper.extractAudioStream(testVideoId)
        println("NewPipeExtractor itag=${extracted?.itag}, mime=${extracted?.mimeType}, url=${extracted?.url != null}")

        val resolvedUrl = directUrl ?: extracted?.url
        assertNotNull(resolvedUrl, "Expected either Innertube or NewPipeExtractor to return an audio URL")
        assertTrue(resolvedUrl.startsWith("https://"), "Expected HTTPS stream URL")
    }
}
