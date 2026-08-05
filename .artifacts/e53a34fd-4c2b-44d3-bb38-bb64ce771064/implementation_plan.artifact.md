# Implementation Plan - Fix Duplicate Class Error in AndroidTest Build

The project is failing to build instrumented tests with the following error:
`Type androidx.test.core.R$style is defined multiple times`.
This indicates a conflict in the `androidx.test:core` library, likely due to transitive dependencies pulling in different versions or redundant inclusions in the test DEX process.

## User Review Required

> [!IMPORTANT]
> I will be explicitly forcing the versions of AndroidX Test libraries to ensure consistency across the project. This might involve updating some versions in `libs.versions.toml`.

## Proposed Changes

### Build Configuration

#### [MODIFY] [libs.versions.toml](file:///C:/Users/Hp/Desktop/Project/gradle/libs.versions.toml)
- Add versions for `androidx-test-core`, `androidx-test-runner`, and `androidx-test-monitor`.
- Add library definitions for these to be used in the build file.

#### [MODIFY] [build.gradle.kts (app)](file:///C:/Users/Hp/Desktop/Project/app/build.gradle.kts)
- Add a `resolutionStrategy` to force the versions of `androidx.test` libraries.
- Explicitly add `androidx.test:core` to `androidTestImplementation`.

## Verification Plan

### Automated Tests
- Execute `./gradlew :app:mergeProjectDexDebugAndroidTest` to ensure the DEX merging issue is resolved.
- Run `./gradlew :app:connectedDebugAndroidTest` (if a device is available) to verify that the tests still run correctly.
