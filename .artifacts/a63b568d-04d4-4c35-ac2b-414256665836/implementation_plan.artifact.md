# Implementation Plan - Fix Duplicate Class Error `androidx.test.core.R$style`

The project is failing to build with a `Type androidx.test.core.R$style is defined multiple times` error during the dexing of instrumented tests. This indicates a conflict between different versions of `androidx.test:core` or related libraries.

## Proposed Changes

### 1. Align AndroidX Test Versions in `libs.versions.toml`
I will add explicit versions for all core AndroidX Test components to ensure consistency.

#### [MODIFY] [libs.versions.toml](file:///C:/Users/Hp/Desktop/Project/gradle/libs.versions.toml)
- Add a unified version for AndroidX Test components: `androidTestVersion = "1.7.0"`.
- Add explicit library definitions for `core`, `monitor`, `runner`, and `rules`.

### 2. Update `app/build.gradle.kts`
I will apply a project-wide resolution strategy to force these versions and ensure no transitive dependencies bring in older, conflicting versions.

#### [MODIFY] [app/build.gradle.kts](file:///C:/Users/Hp/Desktop/Project/app/build.gradle.kts)
- Add `configurations.all { resolutionStrategy { ... } }` to force consistent AndroidX Test versions.

### 3. Update `gradle.properties`
I will ensure `android.useAndroidX` and `android.enableJetifier` are explicitly set, which can help resolve issues with legacy dependencies pulling in old support libraries.

#### [MODIFY] [gradle.properties](file:///C:/Users/Hp/Desktop/Project/gradle.properties)
- Add `android.useAndroidX=true` and `android.enableJetifier=true`.

## Verification Plan

### Automated Tests
- I will attempt to run `./gradlew :app:dependencies` to verify that the versions are correctly forced.
- I will attempt to run the build task again if the environment allows.

### Manual Verification
- Ask the user to run:
  ```bash
  ./gradlew clean :app:assembleDebugAndroidTest
  ```
