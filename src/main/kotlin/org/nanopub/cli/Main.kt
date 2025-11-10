package org.nanopub.cli

import arrow.core.raise.fold
import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.parse
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.file
import kotlinx.coroutines.runBlocking
import org.apache.jena.riot.Lang
import org.nanopub.NanopubImpl
import org.nanopub.NanopubPublisher
import java.net.URI

/**
 * Main CLI application for nanopub-kotlin.
 */
class NanopubCli : CliktCommand() {
    override fun run() = Unit
}

/**
 * Command to check/validate a nanopub file.
 */
class CheckCommand : CliktCommand() {
    private val file by argument(help = "The nanopub file to check").file(mustExist = true, canBeDir = false)

    override fun run() {
        val result = NanopubImpl.fromFile(file)
        result.fold(
            { error ->
                echo("✗ Invalid nanopublication: ${error.message}", err = true)
                throw error
            },
            { nanopub ->
                echo("✓ Valid nanopublication")
                echo("  URI: ${nanopub.uri}")
                echo("  Triples: ${nanopub.tripleCount}")
                echo("  Assertion: ${nanopub.assertion.size} triples")
                echo("  Provenance: ${nanopub.provenance.size} triples")
                echo("  Pubinfo: ${nanopub.pubinfo.size} triples")
            },
        )
    }
}

/**
 * Command to sign a nanopub.
 */
class SignCommand : CliktCommand() {
    private val input by argument(help = "Input nanopub file").file(mustExist = true)
    private val output by option("-o", "--output", help = "Output file (defaults to stdout)")
        .file(canBeDir = false)

    override fun run() {
        val result = NanopubImpl.fromFile(input)
        result.fold(
            { error -> echo("✗ Invalid nanopublication: ${error.message}", err = true) },
            {
                // TODO: Implement signing when we add the security module
                echo("Signing not yet implemented", err = true)
            },
        )
    }
}

/**
 * Command to publish a nanopub.
 */
class PublishCommand : CliktCommand() {
    private val input by argument(help = "Input nanopub file").file(mustExist = true)
    private val serverUrl by option("-s", "--server", help = "Server URL")
    private val test by option("--test", help = "Publish to test server").flag(default = false)

    override fun run() {
        runBlocking {
            val nanopubResult = NanopubImpl.fromFile(input)
            nanopubResult.fold(
                { error -> echo("✗ Invalid nanopublication: ${error.message}", err = true) },
                { nanopub ->
                    val publishResult =
                        when {
                            test -> NanopubPublisher.publishToTestServer(nanopub)
                            serverUrl != null -> NanopubPublisher.publish(nanopub, URI.create(serverUrl!!))
                            else -> NanopubPublisher.publish(nanopub)
                        }

                    publishResult.fold(
                        { perr -> echo("✗ Failed to publish: ${perr.message}", err = true) },
                        { response ->
                            echo("Published successfully!")
                            echo(response)
                        },
                    )
                },
            )
        }
    }
}

/**
 * Command to convert nanopub format.
 */
class ConvertCommand : CliktCommand() {
    private val input by argument(help = "Input file").file(mustExist = true)
    private val output by option("-o", "--output", help = "Output file").file()
    private val format by option("-f", "--format", help = "Output format (trig, nquads, jsonld)")
        .default("trig")

    override fun run() {
        val result = NanopubImpl.fromFile(input)
        result.fold(
            { error -> echo("✗ Invalid nanopublication: ${error.message}", err = true) },
            { nanopub ->
                val lang =
                    when (format.lowercase()) {
                        "trig" -> Lang.TRIG
                        "nquads", "nq" -> Lang.NQUADS
                        "jsonld", "json" -> Lang.JSONLD
                        "turtle", "ttl" -> Lang.TURTLE
                        else -> Lang.TRIG
                    }

                val content = nanopub.writeToString(lang)

                if (output != null) {
                    output!!.writeText(content)
                    echo("Converted to ${output!!.absolutePath}")
                } else {
                    echo(content)
                }
            },
        )
    }
}

/**
 * Main entry point.
 */
fun main(args: Array<String>) {
    NanopubCli()
        .subcommands(
            CheckCommand(),
            SignCommand(),
            PublishCommand(),
            ConvertCommand(),
        ).parse(args)
}
