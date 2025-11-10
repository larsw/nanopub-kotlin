# nanopub-kotlin

A **pure Kotlin** library for working with [nanopublications](http://nanopub.net) based on Apache Jena.

This is a modern Kotlin reimplementation of the [nanopub-java](https://github.com/Nanopublication/nanopub-java) library, featuring:

- **100% Kotlin**: No Java source files, pure Kotlin implementation
- **Idiomatic Kotlin**: Value classes, data classes, and extension functions
- **Apache Jena**: Modern RDF processing (replacing RDF4J)
- **Ktor**: Modern HTTP client/server with coroutines support
- **Arrow-KT**: Functional error handling with Either, Option, and Raise DSL
- **Type Safety**: Domain concepts wrapped in value classes to avoid primitive type obsession
- **Suspending Functions**: Async/await patterns for I/O operations

## Installation

### Maven

Add this to your `pom.xml`:

```xml
<dependency>
    <groupId>org.nanopub</groupId>
    <artifactId>nanopub-kotlin</artifactId>
    <version>2.0.0-SNAPSHOT</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("org.nanopub:nanopub-kotlin:2.0.0-SNAPSHOT")
```

## Quick Start

### Creating a Nanopublication

```kotlin
import org.nanopub.*
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.vocabulary.RDF
import org.nanopub.vocabulary.SCHEMA

val model = ModelFactory.createDefaultModel()
val anne = model.createResource("https://example.com/anne")

// Using the DSL builder
val nanopub = nanopub(model = model) {
    addAssertionStatement(anne, RDF.type, SCHEMA.Person)
    addProvenanceStatement(vocabulary.PAV.authoredBy, anne)
    addPubinfoStatement(RDF.type, vocabulary.NPX.ExampleNanopub)
}

// Or using the builder explicitly
val creator = NanopubCreator(model = model)
creator.addAssertionStatement(anne, RDF.type, SCHEMA.Person)
creator.addProvenanceStatement(vocabulary.PAV.authoredBy, anne)
creator.addPubinfoStatement(RDF.type, vocabulary.NPX.ExampleNanopub)
val nanopub2 = creator.finalize()
```

### Loading a Nanopublication

```kotlin
import org.nanopub.NanopubImpl
import java.io.File

// From file - returns Either<MalformedNanopubException, NanopubImpl>
val result = NanopubImpl.fromFile(File("nanopub.trig"))

// Handle with Arrow Either
result.onRight { nanopub ->
    println("Loaded: ${nanopub.uri}")
}.onLeft { error ->
    println("Failed: ${error.message}")
}

// Or extract value
val nanopub = result.getOrNull() ?: return

// From string
val nanopub = NanopubImpl.fromString(trigContent)

// From InputStream
val nanopub = NanopubImpl.fromInputStream(inputStream)
```

### Publishing a Nanopublication

```kotlin
import kotlinx.coroutines.runBlocking
import org.nanopub.PublishNanopub

runBlocking {
    // Publish to production server - returns Either<PublishError, String>
    nanopub.publish().onRight { response ->
        println("Published successfully: $response")
    }.onLeft { error ->
        println("Failed to publish: ${error.message}")
    }
    
    // Or publish to test server
    PublishNanopub.publishToTestServer(nanopub)
    
    // Or publish to custom server
    nanopub.publish("http://my-server.example.com/")
}
```

### Serializing a Nanopublication

```kotlin
import org.apache.jena.riot.Lang

// To TriG (default)
val trig = nanopub.writeToString()

// To N-Quads
val nquads = nanopub.writeToString(Lang.NQUADS)

// To JSON-LD
val jsonld = nanopub.writeToString(Lang.JSONLD)

// To OutputStream
nanopub.writeToStream(outputStream, Lang.TRIG)
```

## Command-Line Usage

### Installation

Download the jar with dependencies or build from source:

```bash
mvn clean package
```

### Commands

```bash
# Check if a file contains a valid nanopublication
java -jar nanopub-kotlin-2.0.0-jar-with-dependencies.jar check nanopub.trig

# Convert between formats
java -jar nanopub-kotlin-2.0.0-jar-with-dependencies.jar convert -f nquads -o output.nq input.trig

# Publish a nanopublication
java -jar nanopub-kotlin-2.0.0-jar-with-dependencies.jar publish --test nanopub.trig
```

## Key Features

### Value Classes for Domain Concepts

```kotlin
@JvmInline
value class NanopubUri(val resource: Resource)
```

This avoids primitive type obsession and provides type safety.

### Immutable Data Classes

```kotlin
data class NanopubImpl(
    override val uri: Resource,
    override val head: Set<Statement>,
    // ... other properties
) : NanopubWithNs
```

Nanopublications are immutable by default, promoting functional programming patterns.

### Suspending Functions

All I/O operations use Kotlin coroutines:

```kotlin
suspend fun publish(): String
```

### Extension Functions

```kotlin
fun Model.writeToString(lang: Lang = Lang.TRIG): String
fun Collection<Statement>.sorted(): List<Statement>
```

## Arrow-KT Functional Error Handling

This library uses [Arrow-KT](https://arrow-kt.io/) for type-safe, functional error handling instead of exceptions.

### Either<Error, Success>

All operations that can fail return `Either<ErrorType, SuccessType>`:

```kotlin
// Loading returns Either<MalformedNanopubException, NanopubImpl>
val result: Either<MalformedNanopubException, NanopubImpl> = NanopubImpl.fromFile(file)

// Handle both cases
result.fold(
    ifLeft = { error -> println("Error: ${error.message}") },
    ifRight = { nanopub -> println("Success: ${nanopub.uri}") }
)

// Or use onLeft/onRight for side effects
result.onRight { nanopub ->
    // Process nanopub
}.onLeft { error ->
    // Handle error
}

// Extract value with default
val nanopub = result.getOrNull() ?: defaultNanopub
```

### Raise DSL

Internally, the library uses Arrow's Raise DSL for elegant error handling:

```kotlin
fun fromDataset(dataset: Dataset): Either<MalformedNanopubException, NanopubImpl> = either {
    val nanopubUri = findNanopubUri(model)
        ?: raise(MalformedNanopubException("No nanopublication found"))
    // ... more logic that can raise errors
}
```

### Benefits

- **Type Safety**: Errors are explicit in function signatures
- **Composability**: Chain operations with `.bind()`
- **No Hidden Exceptions**: All failure modes are visible
- **Railway-Oriented Programming**: Clear success/failure paths

See [ARROW_INTEGRATION.md](ARROW_INTEGRATION.md) for more details.

## Documentation

- [Official Nanopublication Guidelines](http://nanopub.net/guidelines/working_draft/)
- [Apache Jena Documentation](https://jena.apache.org/documentation/)
- [Ktor Documentation](https://ktor.io/docs/)

## Building from Source

```bash
git clone https://github.com/larsw/nanopub-kotlin.git
cd nanopub-kotlin
mvn clean install
```

## Testing

```bash
mvn test
```

## License

MIT License - See [LICENSE.txt](LICENSE.txt)

## Credits

This project is a Kotlin reimplementation of [nanopub-java](https://github.com/Nanopublication/nanopub-java), 
originally created by:

- Tobias Kuhn (2013-2022)
- Knowledge Pixels (2023-2025)  
- acatech - Deutsche Akademie der Technikwissenschaften e.V. (2025)

See [NOTICE](NOTICE) for full attribution.

## Contributing

Contributions are welcome! Please feel free to submit issues or pull requests.

## Author

Lars Wilhelmsen <lars@sral.org>

