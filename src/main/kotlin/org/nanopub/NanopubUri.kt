package org.nanopub

import org.apache.jena.rdf.model.Resource

/**
 * Value class wrapping a nanopublication URI.
 */
@JvmInline
value class NanopubUri private constructor(
    val resourceValue: Resource,
) {
    val uri: String get() = resourceValue.uri

    override fun toString(): String = uri

    companion object {
        fun fromResource(resource: Resource): NanopubUri = NanopubUri(resource)

        fun fromString(
            uri: String,
            model: org.apache.jena.rdf.model.Model,
        ): NanopubUri = NanopubUri(model.createResource(uri))
    }
}
