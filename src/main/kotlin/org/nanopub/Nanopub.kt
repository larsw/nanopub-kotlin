package org.nanopub

import arrow.core.Either
import arrow.core.Option
import arrow.core.none
import arrow.core.raise.Effect
import arrow.core.raise.catch
import arrow.core.raise.context.bind
import arrow.core.raise.either
import arrow.core.raise.recover
import arrow.core.some
import org.apache.jena.rdf.model.Resource
import org.apache.jena.rdf.model.Statement
import org.apache.jena.riot.Lang
import java.io.OutputStream
import java.net.URI
import java.time.Instant

@JvmInline
value class AssertionStatements(
    val statementSet: Set<Statement>,
) {
    val size: Int get() = statementSet.size

    fun forEach(action: (Statement) -> Unit) = statementSet.forEach(action)
}

@JvmInline
value class ProvenanceStatements(
    val statementSet: Set<Statement>,
) {
    val size: Int get() = statementSet.size

    fun forEach(action: (Statement) -> Unit) = statementSet.forEach(action)

    fun findAuthors(): Authors {
        val authoredByProp = org.nanopub.vocabulary.PAV.authoredBy
        return Authors(
            statementSet
                .filter { it.predicate == authoredByProp }
                .mapNotNull { (it.`object` as? Resource) }
                .toSet(),
        )
    }

    fun findCreators(): Creators {
        val createdByProp = org.nanopub.vocabulary.PAV.createdBy
        return Creators(
            this.statementSet
                .filter { it.predicate == createdByProp }
                .mapNotNull { (it.`object` as? Resource) }
                .toSet(),
        )
    }
}

@JvmInline
value class HeadUri(
    val resourceValue: GraphUri,
)

@JvmInline
value class ProvenanceUri(
    val graphUri: GraphUri,
)

@JvmInline
value class HeadStatements(
    val statementSet: Set<Statement>,
) {
    val size: Int get() = statementSet.size

    fun forEach(action: (Statement) -> Unit) = statementSet.forEach(action)
}

@JvmInline
value class AssertionUri(
    val graphUri: GraphUri,
)

@JvmInline
value class PubinfoUri(
    val graphUri: GraphUri,
)

@JvmInline
value class PubinfoStatements(
    val statementSet: Set<Statement>,
) {
    val size: Int get() = statementSet.size

    fun forEach(action: (Statement) -> Unit) = statementSet.forEach(action)

    fun findCreationTime(): Either<Error, Option<Instant>> =
        either {
            val createdValues =
                this@PubinfoStatements
                    .statementSet
                    .filter { it.predicate == org.nanopub.vocabulary.PAV.createdAt }
                    .mapNotNull { it.`object`.asLiteral()?.string }

            if (createdValues.isEmpty()) {
                none()
            } else {
                catch<Error, Option<Instant>>(
                    { Instant.parse(createdValues.first()).some() },
                    { raise(Error("Invalid creation time: ${createdValues.first()}")) },
                )
            }
        }
}

@JvmInline
value class GraphUri(
    val resourceValue: Resource,
)

@JvmInline
value class GraphUris(
    val resourceSet: Set<GraphUri>,
)

@JvmInline
value class Authors(
    val resourceSet: Set<Resource>,
)

@JvmInline
value class Creators(
    val resourceSet: Set<Resource>,
)

/**
 * Interface representing a nanopublication.
 *
 * A nanopublication consists of:
 * - A head graph containing metadata about the nanopub structure
 * - An assertion graph containing the actual claims
 * - A provenance graph containing information about how the assertion was created
 * - A pubinfo graph containing publication metadata
 */
interface Nanopub {
    /**
     * The URI that identifies this nanopublication.
     */
    val uri: NanopubUri

    /**
     * The URI of the head graph.
     */
    val headUri: HeadUri

    /**
     * The statements in the head graph.
     */
    val head: HeadStatements

    /**
     * The URI of the assertion graph.
     */
    val assertionUri: AssertionUri

    /**
     * The statements in the assertion graph (the actual claims).
     */
    val assertion: AssertionStatements

    /**
     * The URI of the provenance graph.
     */
    val provenanceUri: ProvenanceUri

    /**
     * The statements in the provenance graph.
     */
    val provenance: ProvenanceStatements

    /**
     * The URI of the publication info graph.
     */
    val pubinfoUri: PubinfoUri

    /**
     * The statements in the publication info graph.
     */
    val pubinfo: PubinfoStatements

    /**
     * All graph URIs used in this nanopublication.
     */
    val graphUris: GraphUris

    /**
     * The creation time of this nanopublication, if available.
     */
    val creationTime: Either<Error, Option<Instant>>

    /**
     * The URIs of the authors of this nanopublication.
     */
    val authors: Authors

    /**
     * The URIs of the creators of this nanopublication.
     */
    val creators: Creators

    /**
     * The total number of triples in this nanopublication.
     */
    val tripleCount: Int

    /**
     * The size in bytes when serialized.
     */
    val byteCount: Long

    /**
     * Writes this nanopublication to an output stream in the specified format.
     *
     * @param out the output stream
     * @param lang the RDF language/format
     */
    fun writeToStream(
        out: OutputStream,
        lang: Lang = Lang.TRIG,
    )

    /**
     * Serializes this nanopublication to a string in the specified format.
     *
     * @param lang the RDF language/format
     * @return the serialized nanopublication
     */
    fun writeToString(lang: Lang = Lang.TRIG): String

    /**
     * Publishes this nanopublication to the default server.
     *
     * @return Either<PublishError, String> containing the response or error
     */
    fun publish(): Effect<NanopubPublisher.PublishError, String>

    /**
     * Publishes this nanopublication to the specified server.
     *
     * @param serverUrl the URL of the server
     * @return Either<PublishError, String> containing the response or error
     */
    fun publish(serverUrl: URI): Effect<NanopubPublisher.PublishError, String>
}

/**
 * Gets all statements from a nanopub in sorted order.
 * Order: head, assertion, provenance, pubinfo.
 */
fun Nanopub.getSortedStatements(): List<Statement> =
    buildList {
        addAll(head.statementSet.sorted())
        addAll(assertion.statementSet.sorted())
        addAll(provenance.statementSet.sorted())
        addAll(pubinfo.statementSet.sorted())
    }

@JvmInline
value class NsPrefix private constructor(
    val stringValue: String,
) {
    companion object {
        private val pnCharsBase =
            "[A-Za-z\u00C0-\u00D6\u00D8-\u00F6\u00F8-\u02FF\u0370-" +
                "\u037D\u037F-\u1FFF\u200C-\u200D\u2070-\u218F\u2C00-" +
                "\u2FEF\u3001-\uD7FF\uF900-\uFDCF\uFDF0-\uFFFD]"
        private val pnCharsU = """[$pnCharsBase]"""
        private val pnChars = """[$pnCharsU\-0-9\u00B7\u0300-\u036F\u203F-\u2040]"""
        val VALID_REGEX = """^$pnCharsBase(?:(?:$pnChars|\.)*$pnChars)?$""".toRegex()

        fun fromString(stringValue: String): Either<Error, NsPrefix> =
            either {
                if (stringValue.isEmpty()) {
                    raise(Error("Namespace prefix cannot be empty"))
                }

                if (!stringValue.matches(VALID_REGEX)) {
                    raise(Error("Invalid namespace prefix syntax: $stringValue"))
                }

                NsPrefix(stringValue)
            }
    }
}

@JvmInline
value class NsPrefixes(
    val prefixValues: List<NsPrefix>,
)

/**
 * Extension of Nanopub that includes namespace information.
 */
interface NanopubWithNs : Nanopub {
    /**
     * The namespace prefixes used in this nanopublication.
     */
    val nsPrefixes: NsPrefixes

    /**
     * Gets the namespace URI for a given prefix.
     *
     * @param prefix the namespace prefix
     * @return the namespace URI, or null if not found
     */
    fun getNamespace(prefix: NsPrefix): Option<URI>

    /**
     * All namespaces as a map of prefix to URI.
     */
    val namespaces: Map<NsPrefix, URI>
}
