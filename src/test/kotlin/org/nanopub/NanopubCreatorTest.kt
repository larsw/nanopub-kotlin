package org.nanopub

import arrow.core.raise.either
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.vocabulary.RDF
import org.nanopub.vocabulary.NPX
import org.nanopub.vocabulary.PAV
import org.nanopub.vocabulary.SCHEMA
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Basic tests for NanopubCreator.
 */
class NanopubCreatorTest {
    @Test
    fun `should create a basic nanopub`() {
        either {
            val model = ModelFactory.createDefaultModel()
            val creator = NanopubCreator(model = model).bind()

            val anne = model.createResource("https://example.com/anne")

            creator.addAssertionStatement(anne, RDF.type, SCHEMA.Person)
            creator.addProvenanceStatement(PAV.authoredBy, anne)
            creator.addPubinfoStatement(RDF.type, NPX.ExampleNanopub)

            val nanopub = creator.finalize(addTimestamp = true).bind()

            assertNotNull(nanopub)
            assertEquals(4, nanopub.head.size) // nanopub type + 3 hasX statements
            assertEquals(1, nanopub.assertion.size)
            assertTrue(nanopub.provenance.size >= 1) // at least the author statement
            assertTrue(nanopub.pubinfo.size >= 2) // type + timestamp
        }
    }

    @Test
    fun `should create nanopub using DSL`() {
        either {
            val model = ModelFactory.createDefaultModel()
            val anne = model.createResource("https://example.com/anne")

            val nanopub =
                nanopub(model = model) {
                    addAssertionStatement(anne, RDF.type, SCHEMA.Person)
                    addProvenanceStatement(PAV.authoredBy, anne)
                    addPubinfoStatement(RDF.type, NPX.ExampleNanopub)
                }.bind()

            assertNotNull(nanopub)
            assertEquals(1, nanopub.assertion.size)
        }
    }

    @Test
    fun `should throw exception when modifying finalized nanopub`() {
        either {
            val creator = NanopubCreator().bind()
            creator.finalize()

            assertFailsWith<NanopubAlreadyFinalizedError> {
                creator.addAssertionStatement(
                    ModelFactory.createDefaultModel().createResource("http://example.com/test"),
                    RDF.type,
                    SCHEMA.Person,
                )
            }
        }
    }

    @Test
    fun `should serialize to string`() {
        either {
            val model = ModelFactory.createDefaultModel()
            val anne = model.createResource("https://example.com/anne")

            val nanopub =
                nanopub(model = model) {
                    addAssertionStatement(anne, RDF.type, SCHEMA.Person)
                    addCreator(anne)
                }.bind()

            val trigString = nanopub.writeToString()

            assertNotNull(trigString)
            assertTrue(trigString.contains("Nanopublication"))
            assertTrue(trigString.contains("https://example.com/anne"))
        }
    }
}
