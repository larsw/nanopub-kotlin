package org.nanopub

/**
 * Exception thrown when a nanopublication is malformed.
 */
class MalformedNanopubError(
    message: String,
    cause: Throwable? = null,
) : Error(message, cause)

/**
 * Exception thrown when attempting to modify a finalized nanopublication.
 */
class NanopubAlreadyFinalizedError(
    message: String = "Nanopublication has already been finalized",
) : Error(message)
