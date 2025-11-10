package org.nanopub

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.apache.jena.rdf.model.Model
import org.apache.jena.rdf.model.Statement
import org.apache.jena.riot.Lang
import org.apache.jena.riot.RDFDataMgr
import org.apache.jena.vocabulary.DCTerms
import org.apache.jena.vocabulary.OWL
import org.apache.jena.vocabulary.RDF
import org.apache.jena.vocabulary.RDFS
import org.apache.jena.vocabulary.XSD
import java.io.OutputStream
import java.io.StringWriter
import kotlin.random.Random

/**
 * Utility object for working with Nanopubs.
 * Provides common operations and constants.
 */
object NanopubUtils {
    /**
     * Default HTTP client for nanopub operations.
     */
    val httpClient: HttpClient by lazy {
        HttpClient(CIO) {
            install(ContentNegotiation) {
                json(
                    Json {
                        prettyPrint = true
                        isLenient = true
                        ignoreUnknownKeys = true
                    },
                )
            }
        }
    }

    /**
     * Default namespace prefixes commonly used in nanopublications.
     * Converted to NsPrefix instances; invalid prefixes are skipped.
     */
    val defaultNamespaces: Map<NsPrefix, String> by lazy {
        listOf(
            "rdf" to RDF.uri,
            "rdfs" to RDFS.uri,
            "xsd" to XSD.NS,
            "owl" to OWL.NS,
            "dct" to DCTerms.NS,
            "prov" to "http://www.w3.org/ns/prov#",
            org.nanopub.vocabulary.NP.PREFIX to org.nanopub.vocabulary.NP.NAMESPACE,
            org.nanopub.vocabulary.NPX.PREFIX to org.nanopub.vocabulary.NPX.NAMESPACE,
            org.nanopub.vocabulary.PAV.PREFIX to org.nanopub.vocabulary.PAV.NAMESPACE,
            org.nanopub.vocabulary.RDFG.PREFIX to org.nanopub.vocabulary.RDFG.NAMESPACE,
        ).mapNotNull { (p, u) ->
            NsPrefix.fromString(p).getOrNull()?.let { it to u }
        }.toMap()
    }

    /**
     * Creates a temporary nanopub URI for use during creation.
     */
    fun createTempNanopubUri(
        model: Model,
        randomProvider: () -> Long = Random::nextLong,
    ): NanopubUri {
        val randomId = randomProvider().toString(36)
        return NanopubUri.fromResource(model.createResource("http://purl.org/nanopub/temp/$randomId"))
    }
}

/**
 * Extension function to sort statements for consistent output.
 */
fun Collection<Statement>.sorted(): List<Statement> =
    this.sortedWith(
        compareBy(
            { it.subject.toString() },
            { it.predicate.toString() },
            { it.`object`.toString() },
        ),
    )

/**
 * Extension function to write an RDF model to a string.
 */
fun Model.writeToString(lang: Lang = Lang.TRIG): String =
    StringWriter().use { writer ->
        RDFDataMgr.write(writer, this, lang)
        writer.toString()
    }

/**
 * Extension function to write an RDF model to an output stream.
 */
fun Model.writeToStream(
    out: OutputStream,
    lang: Lang = Lang.TRIG,
) {
    RDFDataMgr.write(out, this, lang)
}
