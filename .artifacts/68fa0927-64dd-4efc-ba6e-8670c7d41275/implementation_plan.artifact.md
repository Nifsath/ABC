# Implementation Plan - Fix Duplicate Class Error `androidx.test.core.R$style`

The project is failing to build with a `Type androidx.test.core.R$style is defined multiple times` error during the `:app:mergeProjectDexDebugAndroidTest` task. This typically indicates a conflict or duplication in the AndroidX Test dependencies, especially when using recent versions of Espresso and AndroidX Test Ext with the new AGP 9.2.1 and SDK 36.

## User Review Required

> [!IMPORTANT]
> The project is using very new versions of the Android Gradle Plugin (9.2.1) and Android SDK (36). These versions might have internal changes in how test resources and dependencies are handled.

## Proposed Changes

### 1. Align AndroidX Test Versions
I will update `gradle/libs.versions.toml` to include explicit versions for `androidx.test:core` and `androidx.test:monitor`, ensuring they are aligned with `androidx.test.ext:junit:1.3.0` and `androidx.test.espresso:espresso-core:3.7.0`.

#### [MODIFY] [libs.versions.toml](file:///C:/Users/Hp/Desktop/Project/gradle/libs.versions.toml)
- Add `testCore = "1.7.0"` to `[versions]`.
- Add `androidx-test-core = { group = "androidx.test", name = "core", version.ref = "testCore" }` to `[libraries]`.
- Add `androidx-test-monitor = { group = "androidx.test", name = "monitor", version.ref = "testCore" }` to `[libraries]`.

### 2. Enforce Version Consistency
I will update `app/build.gradle.kts` to explicitly include `androidx.test:core` and use a `resolutionStrategy` to force consistent versions of all `androidx.test` libraries.

#### [MODIFY] [app/build.gradle.kts](file:///C:/Users/Hp/Desktop/Project/app/build.gradle.kts)
- Add `androidTestImplementation(libs.androidx.test.core)` to the `dependencies` block.
- Add a `configurations.all` block with a `resolutionStrategy` to force `androidx.test:core` and `androidx.test:monitor` to `1.7.0`.

## Verification Plan

### Automated Tests
- Run `./gradlew :app:mergeProjectDexDebugAndroidTest` to verify that the duplicate class error is resolved.
- Run `./gradlew :app:assembleDebugAndroidTest` to ensure the test APK can be built.

### Manual Verification
- Check the dependency tree again (if possible) to ensure no mismatched versions of `androidx.test` are present.
