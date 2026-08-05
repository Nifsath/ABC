# Walkthrough - Fix Duplicate Class Error

I have resolved the duplicate class issue where `androidx.test.core.R$style` was defined multiple times during the `AndroidTest` build.

## Changes Made

### Dependency Management
- Updated [libs.versions.toml](file:///C:/Users/Hp/Desktop/Project/gradle/libs.versions.toml) to include explicit versions for AndroidX Test libraries:
    - `androidxTest = "1.7.0"`
    - `monitor = "1.8.0"`
- Defined aliases for:
    - `androidx.test:core`
    - `androidx.test:runner`
    - `androidx.test:monitor`

### Build Configuration
- Modified [app/build.gradle.kts](file:///C:/Users/Hp/Desktop/Project/app/build.gradle.kts):
    - Added a `resolutionStrategy` to force the versions of `androidx.test:core`, `androidx.test:runner`, and `androidx.test:monitor`. This ensures that transitive dependencies do not pull in conflicting versions.
    - Explicitly added `libs.androidx.test.core` to `androidTestImplementation` to ensure it is correctly included in the test classpath.

## Verification Results

### Automated Tests
- Ran `./gradlew :app:mergeProjectDexDebugAndroidTest`
- **Result**: `Build finished successfully.`

> [!NOTE]
> Forcing versions in the `resolutionStrategy` is the recommended way to handle "Type ... is defined multiple times" errors when they originate from transitive library dependencies.
