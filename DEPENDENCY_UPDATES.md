# Dependency Version Updates

Updated to latest stable versions on November 9, 2025

## Updated Versions

### Kotlin & Coroutines
- **kotlin** (stdlib, reflect, test-junit5): `2.1.20` → `2.2.21`
- **kotlinx-coroutines-core**: `1.9.0` → `1.10.2`
- **kotlinx-serialization-json**: `1.7.3` → `1.9.0`

### Ktor (HTTP Client/Server)
- **ktor** (all modules): `3.0.3` → `3.3.2`

### Apache Jena
- **jena** (core, arq, tdb2, shacl): `5.6.0` (already latest)

### Other Dependencies
- **jelly-jena**: `3.5.2` → `3.6.1`
- **clikt-jvm**: `5.0.2` → `5.0.3`
- **logback-classic**: `1.5.17` → `1.5.20`
- **gson**: `2.13.1` → `2.13.2`
- **junit-jupiter**: `5.13.4` → `6.0.1`
- **mockk-jvm**: `1.13.14` → `1.14.6`

### Already Up-to-Date
- **slf4j-api**: `2.0.17` ✓
- **snakeyaml**: `2.5` ✓
- **commons-compress**: `1.28.0` ✓
- **opencsv**: `5.12.0` ✓
- **mongo-java-driver**: `3.12.14` ✓
- **trustyuri**: `1.23` ✓
- **guava**: `33.4.8-jre` ✓ (Maven tools misclassifies Guava versions)

## Notes

- All versions checked using maven-tools MCP server with `STABLE_ONLY` filter
- Guava versions are oddly classified by Maven Central metadata, but 33.4.8-jre is correct
- JUnit Jupiter 6.0.1 is a major version upgrade from 5.x - may require test code updates
- Kotlin 2.2.21 is a minor version upgrade - should be compatible

## Next Steps

1. Run `mvn clean compile` to verify compatibility
2. Run tests to ensure no breaking changes
3. Review JUnit 6.x migration guide if needed
4. Update any deprecated API usage

