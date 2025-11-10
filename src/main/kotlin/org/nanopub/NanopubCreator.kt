package org.nanopub

import arrow.core.Either
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import org.apache.jena.rdf.model.Model
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.rdf.model.Property
import org.apache.jena.rdf.model.RDFNode
import org.apache.jena.rdf.model.Resource
import org.apache.jena.rdf.model.Statement
import org.apache.jena.vocabulary.RDF
import org.nanopub.vocabulary.NP
import org.nanopub.vocabulary.PAV
import java.net.URI
import java.time.Instant

/**
 * Builder for creating nanopublications in a step-wise fashion.
 * Uses idiomatic Kotlin builder pattern.
 */
class NanopubCreator(
    private var nanopubUri: NanopubUri,
    private val model: Model = ModelFactory.createDefaultModel(),
) {
    private var finalized = false

//    private var nanopubUri: NanopubUri = nanopubUri ?: NanopubUtils.createTempNanopubUri(model)
    private var nanopubUriFixed = nanopubUri != null

    private var headUri: HeadUri
    private var assertionUri: AssertionUri
    private var provenanceUri: ProvenanceUri
    private var pubinfoUri: PubinfoUri

    private var assertionUriFixed = false

    private val assertionStatements = mutableListOf<Statement>()
    private val provenanceStatements = mutableListOf<Statement>()
    private val pubinfoStatements = mutableListOf<Statement>()

    private val nsPrefixes = mutableListOf<NsPrefix>()
    private val namespaces = mutableMapOf<NsPrefix, URI>()

    init {
        val baseUri = this.nanopubUri.resourceValue.uri
        headUri = HeadUri(GraphUri(model.createResource("${baseUri}Head")))
        assertionUri = AssertionUri(GraphUri(model.createResource("${baseUri}assertion")))
        provenanceUri = ProvenanceUri(GraphUri(model.createResource("${baseUri}provenance")))
        pubinfoUri = PubinfoUri(GraphUri(model.createResource("${baseUri}pubinfo")))

        setupDefaultNamespaces()
    }

    companion object {
        operator fun invoke(
            nanoPubUri: NanopubUri? = null,
            model: Model = ModelFactory.createDefaultModel(),
        ): Either<Error, NanopubCreator> =
            either {
                NanopubCreator(nanoPubUri ?: NanopubUtils.createTempNanopubUri(model), model)
            }
    }

    private fun initializeGraphUris() {
        val baseUri = this.nanopubUri.resourceValue.uri
        headUri = HeadUri(GraphUri(model.createResource("${baseUri}Head")))
        assertionUri = AssertionUri(GraphUri(model.createResource("${baseUri}assertion")))
        provenanceUri = ProvenanceUri(GraphUri(model.createResource("${baseUri}provenance")))
        pubinfoUri = PubinfoUri(GraphUri(model.createResource("${baseUri}pubinfo")))
    }

    private fun setupDefaultNamespaces() {
        NanopubUtils.defaultNamespaces.forEach { (prefix, uri) ->
            addNamespace(NsPrefix.fromString(prefix), uri)
        }
    }

    /**
     * Sets the nanopub URI. Can only be called before the URI is fixed.
     */
    fun setNanopubUri(uri: NanopubUri): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            ensure(!nanopubUriFixed) { Error("Cannot change nanopub URI after it has been used") }
            nanopubUri = uri
            initializeGraphUris()
            this@NanopubCreator
        }

    /**
     * Sets the assertion URI. Can only be called before the URI is fixed.
     */
    fun setAssertionUri(uri: AssertionUri): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            ensure(!assertionUriFixed) { Error("Cannot change assertion URI after it has been used") }
            assertionUri = uri
            this@NanopubCreator
        }

    /**
     * Sets the provenance URI.
     */
    fun setProvenanceUri(uri: ProvenanceUri): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            provenanceUri = uri
            this@NanopubCreator
        }

    /**
     * Sets the pubinfo URI.
     */
    fun setPubinfoUri(uri: PubinfoUri): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            pubinfoUri = uri
            this@NanopubCreator
        }

    /**
     * Adds a namespace prefix.
     */
    fun addNamespace(
        prefix: NsPrefix,
        uri: URI,
    ): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            if (!nsPrefixes.contains(prefix)) {
                nsPrefixes.add(prefix)
            }
            namespaces[prefix] = uri
            model.setNsPrefix(prefix.stringValue, uri.toString())
            this@NanopubCreator
        }

    /**
     * Adds a statement to the assertion graph.
     */
    fun addAssertionStatement(
        subject: Resource,
        predicate: Property,
        obj: RDFNode,
    ): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            assertionUriFixed = true
            assertionStatements.add(model.createStatement(subject, predicate, obj))
            this@NanopubCreator
        }

    /**
     * Adds a statement to the assertion graph with string literal object.
     */
    fun addAssertionStatement(
        subject: Resource,
        predicate: Property,
        literal: String,
    ): Either<Error, NanopubCreator> = addAssertionStatement(subject, predicate, model.createLiteral(literal))

    /**
     * Adds multiple statements to the assertion graph.
     */
    fun addAssertionStatements(statements: Collection<Statement>): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            assertionUriFixed = true
            assertionStatements.addAll(statements)
            this@NanopubCreator
        }

    /**
     * Adds a statement to the provenance graph with the nanopub URI as subject.
     */
    fun addProvenanceStatement(
        predicate: Property,
        obj: RDFNode,
    ): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            nanopubUriFixed = true
            provenanceStatements.add(model.createStatement(assertionUri.graphUri.resourceValue, predicate, obj))
            this@NanopubCreator
        }

    /**
     * Adds a statement to the provenance graph.
     */
    fun addProvenanceStatement(
        subject: Resource,
        predicate: Property,
        obj: RDFNode,
    ): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            provenanceStatements.add(model.createStatement(subject, predicate, obj))
            this@NanopubCreator
        }

    /**
     * Adds multiple statements to the provenance graph.
     */
    fun addProvenanceStatements(statements: Collection<Statement>): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            provenanceStatements.addAll(statements)
            this@NanopubCreator
        }

    /**
     * Adds a statement to the pubinfo graph with the nanopub URI as subject.
     */
    fun addPubinfoStatement(
        predicate: Property,
        obj: RDFNode,
    ): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            nanopubUriFixed = true
            pubinfoStatements.add(model.createStatement(nanopubUri.resourceValue, predicate, obj))
            this@NanopubCreator
        }

    /**
     * Adds a statement to the pubinfo graph.
     */
    fun addPubinfoStatement(
        subject: Resource,
        predicate: Property,
        obj: RDFNode,
    ): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            pubinfoStatements.add(model.createStatement(subject, predicate, obj))
            this@NanopubCreator
        }

    /**
     * Adds multiple statements to the pubinfo graph.
     */
    fun addPubinfoStatements(statements: Collection<Statement>): Either<Error, NanopubCreator> =
        either {
            ensureNotFinalized()
            pubinfoStatements.addAll(statements)
            this@NanopubCreator
        }

    /**
     * Adds a creation timestamp to the pubinfo graph.
     */
    fun addCreationTime(instant: Instant = Instant.now()): Either<Error, NanopubCreator> {
        val timestamp = model.createTypedLiteral(instant.toString())
        return addPubinfoStatement(PAV.createdAt, timestamp)
    }

    /**
     * Adds creator information to the provenance graph.
     */
    fun addCreator(creator: Resource): Either<Error, NanopubCreator> = addProvenanceStatement(PAV.createdBy, creator)

    /**
     * Adds author information to the provenance graph.
     */
    fun addAuthor(author: Resource): Either<Error, NanopubCreator> = addProvenanceStatement(PAV.authoredBy, author)

    /**
     * Finalizes and builds the nanopub.
     *
     * @param addTimestamp whether to automatically add a creation timestamp
     * @return the created nanopublication
     */
    fun finalize(addTimestamp: Boolean = true): Either<Error, NanopubWithNs> =
        either {
            ensureNotFinalized()

            if (addTimestamp) {
                addCreationTime()
            }

            // Build the head graph
            val headStatements = buildHeadStatements()

            finalized = true

            NanopubImpl(
                uri = nanopubUri,
                headUri = headUri,
                head = HeadStatements(headStatements.toSet()),
                assertionUri = assertionUri,
                assertion = AssertionStatements(assertionStatements.toSet()),
                provenanceUri = provenanceUri,
                provenance = ProvenanceStatements(provenanceStatements.toSet()),
                pubinfoUri = pubinfoUri,
                pubinfo = PubinfoStatements(pubinfoStatements.toSet()),
                nsPrefixes = nsPrefixes,
                namespaces = namespaces.toMap(),
            )
        }

    private fun buildHeadStatements(): List<Statement> =
        listOf(
            model.createStatement(nanopubUri.resourceValue, RDF.type, NP.Nanopublication),
            model.createStatement(nanopubUri.resourceValue, NP.hasAssertion, assertionUri.graphUri.resourceValue),
            model.createStatement(nanopubUri.resourceValue, NP.hasProvenance, provenanceUri.graphUri.resourceValue),
            model.createStatement(nanopubUri.resourceValue, NP.hasPublicationInfo, pubinfoUri.graphUri.resourceValue),
        )

    private fun Raise<Error>.ensureNotFinalized() {
        ensure(!finalized) {
            raise(NanopubAlreadyFinalizedError())
        }
    }
}

/**
 * DSL builder function for creating nanopubs.
 */
fun nanopub(
    uri: NanopubUri? = null,
    model: Model = ModelFactory.createDefaultModel(),
    block: NanopubCreator.() -> Unit,
): Either<Error, NanopubWithNs> =
    either {
        val creator = NanopubCreator(uri, model).bind()
        creator.block()
        return creator.finalize()
    }
