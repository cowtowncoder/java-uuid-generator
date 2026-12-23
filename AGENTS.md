# AGENTS.md

This file provides guidance to AI coding agents when working with code in this repository.

## Project Overview

Java UUID Generator (JUG) is a library for generating UUIDs according to RFC-9562. It supports UUID versions 1, 3, 4, 5, 6, and 7.

**Key Features:**
- Optimized UUID generation (can generate millions per second)
- Faster `UUID.fromString()` alternative via `UUIDUtil.uuid()`
- Thread-safe generators that can be shared across threads
- CLI tool for command-line UUID generation
- Correct UUID comparison via `UUIDComparator` (fixes JDK's flawed `compareTo()`)

## Build Commands

**Build the project:**
```bash
./mvnw clean package
```

**Run tests:**
```bash
./mvnw test
```

**Run specific test:**
```bash
./mvnw test -Dtest=ClassName
```

**Verify (build + tests):**
```bash
./mvnw verify
```

**Generate code coverage report:**
```bash
./mvnw test
# Report available at: target/site/jacoco/index.html
```

**Run CLI tool** (after `package`):
```bash
java -jar target/java-uuid-generator-*-SNAPSHOT.jar -c 5 r
```

## Architecture

### Package Structure

- **`com.fasterxml.uuid`** - Main public API
  - `Generators` - Factory class for creating all UUID generator instances
  - `UUIDGenerator` - Base class for all generator implementations
  - `NoArgGenerator`, `StringArgGenerator` - Abstract subclasses of `UUIDGenerator` that concrete generators extend
  - `UUIDType` - Enum of UUID versions
  - `UUIDTimer` - Produces timestamps for time-based UUIDs (v1, v6)
  - `UUIDClock` - Abstraction for time source (allows custom clock implementations)
  - `UUIDComparator` - Correct UUID comparator (fixes JDK's broken implementation)
  - `EthernetAddress` - Encapsulates MAC addresses for time-based UUIDs (v1, v6)
  - `EgressInterfaceFinder` - Finds the network interface used for outbound traffic
  - `TimestampSynchronizer` - Interface for cross-JVM timestamp synchronization
  - `Jug` - CLI entry point

- **`com.fasterxml.uuid.impl`** - Generator implementations and utilities (public classes, exported from the module: treat signature changes as API changes)
  - `TimeBasedGenerator` - Version 1 (time + MAC address)
  - `TimeBasedReorderedGenerator` - Version 6 (reordered v1 for DB locality)
  - `TimeBasedEpochGenerator` - Version 7 (Unix epoch + random)
  - `TimeBasedEpochRandomGenerator` - Version 7 with per-call randomness
  - `RandomBasedGenerator` - Version 4 (random)
  - `NameBasedGenerator` - Versions 3 and 5 (hash-based)
  - `UUIDUtil` - Utility methods for UUID construction/conversion, timestamp extraction
  - `LazyRandom` - Lazily constructed shared `SecureRandom`
  - `LoggerFacade` - Logging wrapper that tolerates a missing slf4j (for CLI use)

- **`com.fasterxml.uuid.ext`** - Optional extensions (exported by the OSGi bundle, but not by `module-info`)
  - `FileBasedTimestampSynchronizer` - Cross-JVM synchronization via file locking
  - `LockedFile` - File-based locking support (package-private)

Also under `src/main/java`: `perf/MeasurePerformance` and `test/FileSyncTest`, which are manually run programs, not part of the public API or the test suite.

### Key Design Patterns

**Factory Pattern:** `Generators` is the intended entry point for creating UUID generators; prefer it over calling generator constructors directly.

**Thread Safety:** All generator instances are thread-safe and designed to be shared. Time-based v1/v6 generators share a `UUIDTimer` instance by default.

**Time-based UUID Generation (v1, v6):**
- `UUIDTimer` handles the complexity of generating monotonically increasing timestamps
- Supports up to 10,000 UUIDs per millisecond via internal counter
- Can advance "virtual time" up to 100ms ahead if needed for rapid generation
- Optional `TimestampSynchronizer` enables cross-JVM coordination

**Ethernet Address Resolution:**
- `EthernetAddress.fromInterface()` - Gets MAC from specific interface
- `EthernetAddress.fromPreferredInterface()` - Selects MAC from default route interface
- If no real MAC available, uses a randomly generated multicast address

### Important Implementation Details

**UUID Comparison Bug:** JDK's `UUID.compareTo()` is broken (treats UUIDs as signed values). Always use `UUIDComparator` for correct lexicographic ordering.

**Performance Optimization:** `UUIDUtil.uuid(String)` is significantly faster than JDK's `UUID.fromString()` (see blog post referenced in README).

**Version 7 Variants:**
- `TimeBasedEpochGenerator` - Basic v7: new random bits when the timestamp changes; within the same millisecond the previous random value is incremented by one, so UUIDs stay ordered
- `TimeBasedEpochRandomGenerator` - More random v7, refreshes random bits on each call (no ordering within the same millisecond)

**Timestamp Synchronization:** For multi-JVM environments, `FileBasedTimestampSynchronizer` can be passed to `Generators` to prevent duplicate v1 UUIDs across processes (or to a `UUIDTimer` for v6). It has no effect on v7 generators, which use `UUIDClock` directly.

## Testing

Tests use JUnit 5 (Jupiter); the version comes from `version.junit5` in the parent POM (`com.fasterxml:oss-parent`). Hamcrest is also available for matchers. JUnit 4 is no longer used.

Tests are organized by functionality:
- `UUIDGeneratorTest` - Core generation tests for all UUID versions
- `UUIDTest` - General UUID tests
- `UUIDComparatorTest` - UUID ordering tests
- `impl/UUIDUtilTest` - Conversion and utility function tests
- `impl/TimeBasedEpochGeneratorTest` - Version 7 generation tests
- `UUIDTimerTest` - Timestamp generation tests
- `EthernetAddressTest`, `EgressInterfaceFinderTest` - MAC address and network interface tests
- `ext/LockedFileTest` - File locking tests
- `JugNoArgsTest`, `JugNamedTest` - CLI tests
- `SimpleGenerationTest` - Basic smoke tests

## Code Conventions

- JDK 8 source/target compatibility (configured in pom.xml): do not use newer language features or APIs. CI builds on JDK 8, 11, 17, 21 and 25
- Uses slf4j for logging (implementation provided by consuming application)
- OSGi bundle manifest included via maven-bundle-plugin
- JDK9+ module name: `com.fasterxml.uuid`; `src/moditect/module-info.java` is maintained by hand, so update it if packages or dependencies change (likewise the `maven-bundle-plugin` settings in `pom.xml`)
- All code licensed under Apache License 2.0

## Common Development Workflows

**Adding a new UUID version:** Extend `NoArgGenerator` or `StringArgGenerator` in `com.fasterxml.uuid.impl`, add the version to `UUIDType` if missing, add factory method to `Generators`, ensure thread safety.

**Modifying time-based generation:** For v1/v6, changes likely involve `UUIDTimer` (timestamp logic) and/or the specific generator class; for v7, the generator class itself. Remember that `UUIDTimer` is shared across generator instances.

**CLI changes:** Modify `Jug.java` which is the main class specified in the JAR manifest.

**Branches and release notes:** Development happens on `main` (renamed from `master`); target PRs there. Record user-visible changes in `release-notes/VERSION`, with issue number and contributor credit, following existing entries.
