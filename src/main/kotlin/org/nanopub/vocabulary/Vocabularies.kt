package org.nanopub.vocabulary

import org.apache.jena.rdf.model.Property
import org.apache.jena.rdf.model.Resource
import org.apache.jena.rdf.model.ResourceFactory

/**
 * Nanopub (NP) vocabulary.
 */
object NP {
    const val NAMESPACE = "http://www.nanopub.org/nschema#"
    const val PREFIX = "np"

    val Nanopublication: Resource = ResourceFactory.createResource("${NAMESPACE}Nanopublication")
    val hasAssertion: Property = ResourceFactory.createProperty("${NAMESPACE}hasAssertion")
    val hasProvenance: Property = ResourceFactory.createProperty("${NAMESPACE}hasProvenance")
    val hasPublicationInfo: Property = ResourceFactory.createProperty("${NAMESPACE}hasPublicationInfo")
}

/**
 * NPX vocabulary (Nanopub Extended).
 */
object NPX {
    const val NAMESPACE = "http://purl.org/nanopub/x/"
    const val PREFIX = "npx"

    val ExampleNanopub: Resource = ResourceFactory.createResource("${NAMESPACE}ExampleNanopub")
    val introduces: Property = ResourceFactory.createProperty("${NAMESPACE}introduces")
    val includesElement: Property = ResourceFactory.createProperty("${NAMESPACE}includesElement")
}

/**
 * PAV (Provenance, Authoring and Versioning) vocabulary.
 */
object PAV {
    const val NAMESPACE = "http://purl.org/pav/"
    const val PREFIX = "pav"

    val createdBy: Property = ResourceFactory.createProperty("${NAMESPACE}createdBy")
    val authoredBy: Property = ResourceFactory.createProperty("${NAMESPACE}authoredBy")
    val createdAt: Property = ResourceFactory.createProperty("${NAMESPACE}createdAt")
    val version: Property = ResourceFactory.createProperty("${NAMESPACE}version")
    val previousVersion: Property = ResourceFactory.createProperty("${NAMESPACE}previousVersion")
}

/**
 * RDFG (RDF Graph) vocabulary.
 */
object RDFG {
    const val NAMESPACE = "http://www.w3.org/2004/03/trix/rdfg-1/"
    const val PREFIX = "rdfg"

    val Graph: Resource = ResourceFactory.createResource("${NAMESPACE}Graph")
    val subGraphOf: Property = ResourceFactory.createProperty("${NAMESPACE}subGraphOf")
}

/**
 * Schema.org vocabulary (subset).
 */
object SCHEMA {
    const val NAMESPACE = "https://schema.org/"
    const val PREFIX = "schema"

    val Person: Resource = ResourceFactory.createResource("${NAMESPACE}Person")
    val Organization: Resource = ResourceFactory.createResource("${NAMESPACE}Organization")
    val name: Property = ResourceFactory.createProperty("${NAMESPACE}name")
}

/**
 * FDO (FAIR Digital Object) Core vocabulary.
 */
object FDOC {
    const val NAMESPACE = "https://w3id.org/fdof/fdoc#"
    const val PREFIX = "fdoc"

    val FDO: Resource = ResourceFactory.createResource("${NAMESPACE}FDO")
}

/**
 * FDO Foundation vocabulary.
 */
object FDOF {
    const val NAMESPACE = "https://w3id.org/fdof/fdof#"
    const val PREFIX = "fdof"
}

/**
 * FIP (FAIR Implementation Profile) vocabulary.
 */
object FIP {
    const val NAMESPACE = "https://w3id.org/fair/fip/"
    const val PREFIX = "fip"
}

/**
 * HDL (Handle) vocabulary.
 */
object HDL {
    const val NAMESPACE = "https://hdl.handle.net/"
    const val PREFIX = "hdl"
}

/**
 * NPA (Nanopub Application) vocabulary.
 */
object NPA {
    const val NAMESPACE = "http://purl.org/nanopub/admin/"
    const val PREFIX = "npa"
}

/**
 * NTemplate vocabulary.
 */
object NTEMPLATE {
    const val NAMESPACE = "https://w3id.org/np/o/ntemplate/"
    const val PREFIX = "nt"
}
