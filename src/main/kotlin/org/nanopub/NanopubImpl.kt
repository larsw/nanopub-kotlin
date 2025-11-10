package org.nanopub

import arrow.core.Either
import arrow.core.Option
import arrow.core.raise.Effect
import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import arrow.core.toOption
import org.apache.jena.rdf.model.Model
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.rdf.model.Property
import org.apache.jena.rdf.model.RDFNode
import org.apache.jena.riot.Lang
import org.apache.jena.riot.RDFDataMgr
import org.apache.jena.vocabulary.RDF
import org.nanopub.vocabulary.NP
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.URI
import java.time.Instant

/**
 * Implementation of the Nanopub interface.
 *
 * This is an immutable data class representing a nanopublication.
 */
data class NanopubImpl(
    override val uri: NanopubUri,
    override val headUri: HeadUri,
    override val head: HeadStatements,
    override val assertionUri: AssertionUri,
    override val assertion: AssertionStatements,
    override val provenanceUri: ProvenanceUri,
    override val provenance: ProvenanceStatements,
    override val pubinfoUri: PubinfoUri,
    override val pubinfo: PubinfoStatements,
    override val nsPrefixes: NsPrefixes = NsPrefixes(emptyList()),
    override val namespaces: Map<NsPrefix, URI> = emptyMap(),
) : NanopubWithNs {
    override val graphUris: GraphUris by lazy {
        GraphUris(
            setOf(
                headUri.resourceValue,
                assertionUri.graphUri,
                provenanceUri.graphUri,
                pubinfoUri.graphUri,
            ),
        )
    }

    override val creationTime: Either<Error, Option<Instant>> by lazy {
        pubinfo.findCreationTime()
    }

    override val authors: Authors by lazy {
        provenance.findAuthors()
    }

    override val creators: Creators by lazy {
        provenance.findCreators()
    }

    override val tripleCount: Int by lazy {
        head.size + assertion.size + provenance.size + pubinfo.size
    }

    override val byteCount: Long by lazy {
        writeToString(Lang.TRIG).toByteArray().size.toLong()
    }

    override fun getNamespace(prefix: NsPrefix): Option<URI> = namespaces[prefix].toOption()

    override fun writeToStream(
        out: OutputStream,
        lang: Lang,
    ) {
        val model = toModel()
        RDFDataMgr.write(out, model.graph, lang)
    }

    override fun writeToString(lang: Lang): String {
        val model = toModel()
        return model.writeToString(lang)
    }

    override fun publish(): Effect<NanopubPublisher.PublishError, String> = NanopubPublisher.publish(this)

    override fun publish(serverUrl: URI): Effect<NanopubPublisher.PublishError, String> = NanopubPublisher.publish(this, serverUrl)

    /**
     * Converts this nanopub to a Jena Model with named graphs.
     */
    private fun toModel(): Model {
        val model = ModelFactory.createDefaultModel()

        // Set namespace prefixes
        namespaces.forEach { (prefix, uri) ->
            model.setNsPrefix(prefix.stringValue, uri.toString())
        }

        // Add all statements
        head.forEach { model.add(it) }
        assertion.forEach { model.add(it) }
        provenance.forEach { model.add(it) }
        pubinfo.forEach { model.add(it) }

        return model
    }

    companion object {
        /**
         * Loads a nanopub from an input stream.
         * Returns Either<MalformedNanopubException, NanopubWithNs>
         */
        fun fromInputStream(
            input: InputStream,
            lang: Lang = Lang.TRIG,
            baseUri: String? = null,
        ): Either<MalformedNanopubError, NanopubWithNs> =
            either {
                val dataset =
                    org.apache.jena.query.DatasetFactory
                        .create()
                RDFDataMgr.read(dataset, input, baseUri, lang)
                fromDataset(dataset).bind()
            }

        /**
         * Loads a nanopub from a file.
         * Returns Either<MalformedNanopubError, NanopubWithNs>
         */
        fun fromFile(file: File): Either<MalformedNanopubError, NanopubWithNs> =
            either {
                val lang =
                    org.apache.jena.riot.RDFLanguages
                        .filenameToLang(file.name) ?: Lang.TRIG
                file.inputStream().use {
                    fromInputStream(it, lang, file.toURI().toString()).bind()
                }
            }

        /**
         * Loads a nanopub from a string.
         * Returns Either<MalformedNanopubException, NanopubImpl>
         */
        fun fromString(
            content: String,
            lang: Lang = Lang.TRIG,
            baseUri: String? = null,
        ): Either<MalformedNanopubError, NanopubWithNs> = fromInputStream(content.byteInputStream(), lang, baseUri)

        /**
         * Creates a NanopubImpl from a Jena Dataset using Arrow's Raise DSL.
         * Returns Either<MalformedNanopubException, NanopubWithNs>
         */
        fun fromDataset(dataset: org.apache.jena.query.Dataset): Either<MalformedNanopubError, NanopubWithNs> =
            either {
                val defaultModel = dataset.defaultModel

                // Find the nanopub URI
                val nanopubUri =
                    findNanopubUri(defaultModel)
                        .mapLeft { MalformedNanopubError("Missing nanopublication URI", it) }
                        .bind()

                // Extract graph URIs
                val assertionUri =
                    findGraphUri(defaultModel, nanopubUri, NP.hasAssertion)
                        .mapLeft { MalformedNanopubError("Missing assertion graph URI", it) }
                        .map { AssertionUri(it) }
                        .bind()
                val provenanceUri =
                    findGraphUri(defaultModel, nanopubUri, NP.hasProvenance)
                        .mapLeft { MalformedNanopubError("Missing provenance graph URI", it) }
                        .map { ProvenanceUri(it) }
                        .bind()
                val pubinfoUri =
                    findGraphUri(defaultModel, nanopubUri, NP.hasPublicationInfo)
                        .mapLeft { MalformedNanopubError("Missing publication info graph URI", it) }
                        .map { PubinfoUri(it) }
                        .bind()

                // The head is the default graph
                val headUri =
                    HeadUri(GraphUri(ModelFactory.createDefaultModel().createResource("${nanopubUri.uri}Head")))

                val head = HeadStatements(defaultModel.listStatements().asSequence().toSet())

                // Extract named graphs
                val assertion =
                    AssertionStatements(
                        dataset
                            .getNamedModel(assertionUri.graphUri.resourceValue)
                            .listStatements()
                            .toSet(),
                    )

                val provenance =
                    ProvenanceStatements(
                        dataset
                            .getNamedModel(provenanceUri.graphUri.resourceValue)
                            .listStatements()
                            .toSet(),
                    )

                val pubinfo =
                    PubinfoStatements(
                        dataset
                            .getNamedModel(pubinfoUri.graphUri.resourceValue)
                            .listStatements()
                            .asSequence()
                            .toSet(),
                    )

                // Extract namespaces
                val nsPrefixResults =
                    defaultModel.nsPrefixMap.entries.map { entry ->
                        NsPrefix.fromString(entry.key).map { it to URI(entry.value) }
                    }

                // Collect errors or successful values
                val errors = nsPrefixResults.mapNotNull { it.leftOrNull() }
                if (errors.isNotEmpty()) {
                    raise(
                        MalformedNanopubError(
                            "Invalid namespace prefix(es): ${errors.joinToString { it.message ?: "unknown" }}",
                        ),
                    )
                }

                val nsPrefixMap = nsPrefixResults.mapNotNull { it.getOrNull() }.toMap()
                val nsPrefixes = NsPrefixes(nsPrefixMap.keys.toList())

                NanopubImpl(
                    uri = nanopubUri,
                    headUri = headUri,
                    head = head,
                    assertionUri = assertionUri,
                    assertion = assertion,
                    provenanceUri = provenanceUri,
                    provenance = provenance,
                    pubinfoUri = pubinfoUri,
                    pubinfo = pubinfo,
                    nsPrefixes = nsPrefixes,
                    namespaces = nsPrefixMap,
                )
            }

        private fun findNanopubUri(model: Model): Either<Error, NanopubUri> =
            either {
                val stmt = model.listStatements(null, RDF.type, NP.Nanopublication).nextStatement()
                ensureNotNull(stmt) { Error("Nanopublication is missing a type declaration") }
                NanopubUri.fromResource(stmt.subject)
            }

        private fun findGraphUri(
            model: Model,
            nanopubUri: NanopubUri,
            property: Property,
        ): Either<Error, GraphUri> =
            either {
                val stmt = model.listStatements(nanopubUri.resourceValue, property, null as RDFNode?).nextStatement()
                ensureNotNull(stmt) { Error("Missing $property triple for $nanopubUri") }
                GraphUri(stmt.`object`.asResource())
            }
    }
}
