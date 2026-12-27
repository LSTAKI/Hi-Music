package app.himusic.providers.innertube.utils

import app.himusic.providers.innertube.Innertube
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpMethod
import kotlinx.coroutines.runBlocking
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException

/**
 * Pure-JVM audio stream metadata extracted via NewPipeExtractor.
 */
data class ExtractedAudioStream(
    val url: String,
    val itag: Int,
    val mimeType: String?,
    val bitrate: Long?,
    val contentLength: Long?
)

private object KtorNewPipeDownloader : Downloader() {
    override fun execute(request: Request): Response {
        val response = runBlocking {
            Innertube.baseClient.request(request.url()) {
                method = HttpMethod.parse(request.httpMethod())
                request.headers().forEach { (key, values) ->
                    values.forEach { value -> header(key, value) }
                }
                request.dataToSend()?.let { setBody(it) }
            }
        }

        if (response.status.value == 429) {
            throw ReCaptchaException("reCaptcha Challenge requested", request.url())
        }

        val body = runBlocking { response.bodyAsText() }
        val responseHeaders = response.headers.entries().associate { (k, v) -> k to v }

        return Response(
            response.status.value,
            response.status.description,
            responseHeaders,
            body,
            response.call.request.url.toString()
        )
    }
}

/**
 * Helper for resolving YouTube audio streams using NewPipeExtractor when direct Innertube
 * player responses do not provide a usable stream URL.
 */
object NewPipeExtractorHelper {
    private val initialized by lazy {
        NewPipe.init(KtorNewPipeDownloader)
        true
    }

    @Volatile
    private var warmedUp = false

    /**
     * Pre-initializes NewPipeExtractor, fetches YouTube's player JS, and compiles the
     * Rhino JS solver in the background so the first song playback starts immediately.
     */
    fun warmUp() {
        if (warmedUp) return
        warmedUp = true
        runCatching {
            extractAudioStream("dQw4w9WgXcQ")
        }
    }

    fun extractAudioStream(videoId: String): ExtractedAudioStream? {
        if (!initialized) return null

        val extractor = ServiceList.YouTube.getStreamExtractor(
            "https://www.youtube.com/watch?v=$videoId"
        )
        extractor.fetchPage()

        val audioStreams = extractor.audioStreams
        val bestStream = audioStreams
            .filter { it.isUrl && it.content.isNotBlank() }
            .let { streams ->
                streams.findLast { it.itag == 251 || it.itag == 140 }
                    ?: streams.maxByOrNull { it.averageBitrate }
            }
            ?: return null

        return ExtractedAudioStream(
            url = bestStream.content,
            itag = bestStream.itag,
            mimeType = bestStream.format?.mimeType,
            bitrate = bestStream.averageBitrate.takeIf { it > 0 }?.toLong()?.times(1000),
            contentLength = bestStream.itagItem?.contentLength?.takeIf { it > 0 }
        )
    }
}
