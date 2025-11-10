package org.nanopub

import arrow.core.Either
import arrow.core.raise.Effect
import arrow.core.raise.effect
import arrow.core.raise.either
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import org.apache.jena.riot.Lang
import java.net.URI

/**
 * Object for publishing nanopublications to servers using Ktor.
 */
object NanopubPublisher {
    private val DEFAULT_SERVER_URL = URI("http://purl.org/np/")
    private val TEST_SERVER_URL = URI("http://test-server.nanopub.org/")

    class PublishError(
        message: String,
        val statusCode: Int? = null,
    ) : Error(message)

    /**
     * Publishes a nanopub to the default production server.
     * Returns Either<PublishError, String>
     */
    fun publish(nanopub: Nanopub): Effect<PublishError, String> = publish(nanopub, DEFAULT_SERVER_URL)

    /**
     * Publishes a nanopub to the test server.
     * Returns Either<PublishError, String>
     */
    fun publishToTestServer(nanopub: Nanopub): Effect<PublishError, String> = publish(nanopub, TEST_SERVER_URL)

    /**
     * Publishes a nanopub to a specific server using Arrow's Raise DSL.
     * Returns Either<PublishError, String>
     */
    fun publish(
        nanopub: Nanopub,
        serverUrl: URI,
    ): Effect<PublishError, String> =
        effect {
            val trigContent = nanopub.writeToString(Lang.TRIG)

            val response: HttpResponse =
                NanopubUtils.httpClient.post(serverUrl.toString()) {
                    contentType(ContentType.parse("application/trig"))
                    setBody(trigContent)
                }

            if (response.status.isSuccess()) {
                response.bodyAsText()
            } else {
                raise(
                    PublishError(
                        "Failed to publish nanopub: ${response.status}",
                        response.status.value,
                    ),
                )
            }
        }
}
