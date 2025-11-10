package org.nanopub.cli

import com.github.ajalt.clikt.core.CliktCommand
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

/**
 * Main CLI application for nanopub-kotlin.
 */
class NanopubCli : CliktCommand() {
    init {
        help("Nanopub command-line tool")
    }

    override fun run() = Unit
}

/**
 * Command to check/validate a nanopub file.
 */
class CheckCommand : CliktCommand() {
    init {
        help("Check if a file contains a valid nanopublication")
    }

    private val file by argument(help = "The nanopub file to check").file(mustExist = true, canBeDir = false)

    override fun run() {
        val result = NanopubImpl.fromFile(file)
        result
            .onLeft { error ->
                echo("✗ Invalid nanopublication: ${error.message}", err = true)
                throw error
            }.onRight { nanopub ->
                echo("✓ Valid nanopublication")
                echo("  URI: ${nanopub.uri}")
                echo("  Triples: ${nanopub.tripleCount}")
                echo("  Assertion: ${nanopub.assertion.size} triples")
                echo("  Provenance: ${nanopub.provenance.size} triples")
                echo("  Pubinfo: ${nanopub.pubinfo.size} triples")
            }
    }
}

/**
 * Command to sign a nanopub.
 */
class SignCommand : CliktCommand() {
    init {
        help("Sign a nanopublication")
    }

    private val input by argument(help = "Input nanopub file").file(mustExist = true)
    private val output by option("-o", "--output", help = "Output file (defaults to stdout)")
        .file(canBeDir = false)

    override fun run() {
        val result = NanopubImpl.fromFile(input)
        result
            .onLeft { error ->
                echo("✗ Invalid nanopublication: ${error.message}", err = true)
            }.onRight { _ ->
                // TODO: Implement signing when we add the security module
                echo("Signing not yet implemented", err = true)
            }
    }
}

/**
 * Command to publish a nanopub.
 */
class PublishCommand : CliktCommand() {
    init {
        help("Publish a nanopublication to a server")
    }

    private val input by argument(help = "Input nanopub file").file(mustExist = true)
    private val serverUrl by option("-s", "--server", help = "Server URL")
    private val test by option("--test", help = "Publish to test server").flag(default = false)

    override fun run() =
        runBlocking {
            val nanopubResult = NanopubImpl.fromFile(input)
            nanopubResult
                .onLeft { error ->
                    echo("✗ Invalid nanopublication: ${error.message}", err = true)
                }.onRight { nanopub ->
                    val publishResult =
                        when {
                            test -> NanopubPublisher.publishToTestServer(nanopub)
                            serverUrl != null -> NanopubPublisher.publish(nanopub, serverUrl!!)
                            else -> NanopubPublisher.publish(nanopub)
                        }

                    publishResult
                        .onLeft { error ->
                            echo("✗ Failed to publish: ${error.message}", err = true)
                        }.onRight { response ->
                            echo("Published successfully!")
                            echo(response)
                        }
                }
        }
}

/**
 * Command to convert nanopub format.
 */
class ConvertCommand : CliktCommand() {
    init {
        help("Convert nanopublication between formats")
    }

    private val input by argument(help = "Input file").file(mustExist = true)
    private val output by option("-o", "--output", help = "Output file").file()
    private val format by option("-f", "--format", help = "Output format (trig, nquads, jsonld)")
        .default("trig")

    override fun run() {
        val result = NanopubImpl.fromFile(input)
        result
            .onLeft { error ->
                echo("✗ Invalid nanopublication: ${error.message}", err = true)
            }.onRight { nanopub ->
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
            }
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
        ).main(args)
}
