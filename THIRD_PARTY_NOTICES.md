# Third-Party Notices

`Daily Plan / 今日计划` is licensed under the [Apache License 2.0](LICENSE). The Android
application and its APK distribution include or depend on the components
listed below.

| Component | Use in this project | License | Source |
| --- | --- | --- | --- |
| Vosk Android `0.3.75` | Offline speech-to-text engine | Apache License 2.0 | [alphacep/vosk-api](https://github.com/alphacep/vosk-api) |
| `vosk-model-small-cn-0.22` | Bundled lightweight Chinese recognition model | Apache License 2.0 | [Vosk Models](https://alphacephei.com/vosk/models) |
| Java Native Access (JNA) `5.18.1` | Native access required by Vosk | Apache License 2.0 option | [java-native-access/jna](https://github.com/java-native-access/jna) |
| AndroidX, Jetpack Compose, Navigation, Room | Android UI, navigation and local persistence | Apache License 2.0 | [AndroidX](https://github.com/androidx/androidx) |
| Kotlin | Language and runtime tooling | Apache License 2.0 | [JetBrains/kotlin](https://github.com/JetBrains/kotlin) |
| Gradle | Build tooling | Apache License 2.0 | [Gradle license information](https://docs.gradle.org/current/userguide/licenses.html) |

The Vosk Chinese model is stored at `app/src/main/assets/model-cn/` and is
packaged into the APK for fully local transcription. It remains subject to
its upstream Apache License 2.0 terms and is not claimed as original project
code.

The launcher artwork in this repository was created specifically for this
application and is distributed with the application under this project's
license to the extent permitted by applicable law.

The complete Apache License 2.0 text is included in [LICENSE](LICENSE), and a
copy of these runtime notices is also packaged in the app at
`app/src/main/assets/legal/`.
