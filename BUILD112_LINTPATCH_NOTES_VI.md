# BUILD112 lint patch

- The supplied diagnostics show `:app:compileDebugKotlin` completed, but `:app:lintDebug` reported one **Error**: `UnsafeOptInUsageError` at `RoadCameraAssistScreen.kt` when reading `ImageProxy.image`.
- Applied the AndroidX `@ExperimentalGetImage` marker directly to `RoadCameraAssistScreen` and added `androidx.camera.core.ExperimentalGetImage` to the module lint opt-in list.
- The supplied report also shows 63/63 unit tests passing.
- This archive is a source patch only. A clean CI/Android SDK build has not been run in this environment, so the lint fix must be confirmed by rerunning `:app:lintDebug` and `:app:assembleDebug`.
