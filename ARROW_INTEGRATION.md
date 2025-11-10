# Arrow-KT Integration and Code Cleanup

## Changes Made

### 1. Removed All @author Tags
Removed `@author` documentation tags from all Kotlin source files:
- `Vocabularies.kt`
- `NanopubUri.kt`
- `Exceptions.kt`
- `Nanopub.kt`
- `NanopubImpl.kt`
- `NanopubUtils.kt`
- `NanopubCreator.kt`
- `PublishNanopub.kt`
- `Main.kt` (CLI)
- `NanopubCreatorTest.kt`

### 2. Introduced Arrow-KT

#### Dependencies Added to pom.xml:
```xml
<arrow.version>2.2.0</arrow.version>

<dependency>
    <groupId>io.arrow-kt</groupId>
    <artifactId>arrow-core</artifactId>
    <version>${arrow.version}</version>
</dependency>
<dependency>
    <groupId>io.arrow-kt</groupId>
    <artifactId>arrow-fx-coroutines</artifactId>
    <version>${arrow.version}</version>
</dependency>
```

#### Arrow Either<> Usage:

**NanopubImpl.kt** - Using Raise DSL:
- `fromInputStream()` returns `Either<MalformedNanopubException, NanopubImpl>`
- `fromFile()` returns `Either<MalformedNanopubException, NanopubImpl>`
- `fromString()` returns `Either<MalformedNanopubException, NanopubImpl>`
- `fromDataset()` returns `Either<MalformedNanopubException, NanopubImpl>`
- Uses `either { }` builder with `raise()` for error handling
- Uses `.bind()` to chain Either operations

**PublishNanopub.kt** - Using Raise DSL:
- `publish()` returns `Either<PublishError, String>`
- `publishToTestServer()` returns `Either<PublishError, String>`
- Introduced `PublishError` data class for structured errors
- Uses `either { }` builder with `raise()` for error propagation

**Nanopub.kt** - Interface updated:
- `publish()` returns `Either<PublishNanopub.PublishError, String>`
- `publish(serverUrl)` returns `Either<PublishNanopub.PublishError, String>`

**CLI (Main.kt)** - Using Either operations:
- `CheckCommand` uses `.fold()` for error handling
- `SignCommand` uses `.getOrElse()` for default values
- `PublishCommand` uses `.fold()` to handle publish results
- `ConvertCommand` uses `.getOrElse()` for error handling

### 3. RDF4J Dependencies
**Status**: ✅ No RDF4J dependencies found in pom.xml

The project was already migrated to Apache Jena in the previous transformation.

### 4. Arrow Patterns Used

#### Raise DSL (Preferred):
```kotlin
fun fromDataset(dataset: Dataset): Either<MalformedNanopubException, NanopubImpl> = either {
    val nanopubUri = findNanopubUri(defaultModel)
        ?: raise(MalformedNanopubException("No nanopublication found"))
    // ... more code
}
```

#### Either Operations:
- `.bind()` - Unwrap Either within another Either context
- `.fold()` - Handle both success and failure cases
- `.getOrElse()` - Provide default value on failure
- `raise()` - Short-circuit with error value

### 5. Benefits

1. **Type-Safe Error Handling**: No exceptions thrown, all errors are explicit in types
2. **Composable**: Either operations can be chained with `.bind()`
3. **Railway-Oriented Programming**: Clear success/failure paths
4. **No Null Checks**: Arrow's Option<> can replace nullable types (not yet implemented)
5. **Functional Style**: Immutable, pure functions with explicit effects

## Future Enhancements

### Option<> Usage
Could replace nullable types like:
```kotlin
val creationTime: Option<Instant>  // instead of Instant?
val authors: Option<NonEmptySet<Resource>>  // instead of Set<Resource>
```

### Effect<> for Async Operations
Could use for suspending operations:
```kotlin
suspend fun publish(): Effect<PublishError, String>
```

### Validated<> for Accumulating Errors
Could validate nanopubs and accumulate all errors:
```kotlin
fun validate(): Validated<Nel<ValidationError>, Unit>
```

## Testing Notes

All existing tests need to be updated to handle Either returns:
```kotlin
// Before
val nanopub = NanopubImpl.fromFile(file)

// After
val nanopub = NanopubImpl.fromFile(file).getOrElse { 
    fail("Failed to load: ${it.message}")
}
```

## Migration Checklist

- [x] Remove all @author tags
- [x] Add Arrow-KT dependencies
- [x] Update NanopubImpl to use Either with Raise DSL
- [x] Update PublishNanopub to use Either with Raise DSL
- [x] Update Nanopub interface signatures
- [x] Update CLI to handle Either results
- [x] Fix test file imports
- [ ] Update all remaining tests to handle Either
- [ ] Add comprehensive Either-based tests
- [ ] Consider Option<> for nullable values
- [ ] Consider Effect<> for async operations
- [ ] Document Arrow patterns in README

