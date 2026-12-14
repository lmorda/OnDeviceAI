# OnDeviceAI

An Android app that takes a photo, describes it with Gemini Nano running on the phone, and logs each
photo and description to a Word document. It's a simple way to show, and keep score of, how well
on-device AI describes real pictures.

Everything runs on the device. Photos are never sent to a server to be described.

## Features

- **Take a photo** with the camera button. The photo fills the top half of the screen.
- **On-device description** from Gemini Nano through the ML Kit GenAI Image Description API.
- **Mark the result** with ✓ (description was correct, logged as Passed) or X (description was wrong,
  logged as Failed).
- **Failures are kept too.** Photos that couldn't be described are saved as "Could not be described",
  with the error message shown on screen and written to the doc.
- **Export to a Word doc** (`On-Device AI Photo Log.docx`) in a folder you choose, such as Google
  Drive. The doc is rewritten after every photo and every verdict.
- **Buttons are disabled while work runs**, so a save or export can't overlap another.

## Requirements

- Android 15 (API 35) or newer
- A phone that supports Gemini Nano through AICore. Tested on a Pixel 10 Pro XL.
- The first launch starts the Gemini Nano download. Until it finishes, the app shows "Gemini Nano is
  still downloading" and doesn't save the photo.

## Using the app

1. Tap **Choose folder** and pick where the doc should go. Any folder in the system picker works,
   for example a Google Drive folder or Downloads. This step is optional.
2. Tap the camera button and take a photo.
3. Read the description, then tap ✓ if it's right or X if it's wrong.

Without a folder, photos are still saved in the app's private storage. When you choose a folder
later, every saved photo is written to the doc at once.

## Where data lives

| Data | Location |
|---|---|
| Photos (downscaled to 1280px, JPEG) | App storage: `files/captures/<timestamp>.jpg` |
| Description | `files/captures/<timestamp>.txt` |
| Error message, for failed descriptions | `files/captures/<timestamp>.error` |
| Verdict (Passed or Failed) | `files/captures/<timestamp>.verdict` |
| Chosen folder | SharedPreferences, with a persisted folder permission |
| Exported doc | `On-Device AI Photo Log.docx` in the chosen folder |

## Architecture

Clean architecture with Hilt for dependency injection: UI → Domain ← Data.

- **UI** (`ui/`): `PhotoDescriptionScreen` (Compose), `PhotoDescriptionViewModel` and
  `PhotoDescriptionUiState`
- **Domain** (`domain/`): models, repository interfaces and use cases (`DescribePhotoUseCase`,
  `SaveCaptureUseCase`, `SetVerdictUseCase`, `SetDriveFolderUseCase`, `ExportCapturesUseCase`,
  `IsDriveFolderSetUseCase`)
- **Data** (`data/`):
  - `MlKitImageDescriptionGenerator` runs Gemini Nano through ML Kit
  - `LocalCaptureRepository` stores captures on the device
  - `ContentPhotoReader` reads the camera photo
  - `DriveDocxExporter` and `DocxBuilder` write the Word doc through the Storage Access Framework
- **DI** (`di/`): `AiModule` and `DataModule` bind the data classes to their domain interfaces

The app needs no CAMERA permission: it uses the system camera through `TakePicture` and a
`FileProvider`.

## Building and testing

```bash
./gradlew assembleDebug
```

```bash
./gradlew testDebugUnitTest
```

```bash
./gradlew lintDebug
```

Unit tests cover the ViewModel (with fakes), `LocalCaptureRepository` (Robolectric) and `DocxBuilder`.

### Tech stack

- Kotlin 2.4.21, AGP 9.1.1, Gradle 9.3.1
- Jetpack Compose (BOM 2026.12.00) with Material 3
- Hilt 2.61 with KSP
- ML Kit GenAI Image Description 1.0.0-beta2
- compileSdk and targetSdk 37, minSdk 35

## License

Apache License 2.0. See [LICENSE](LICENSE).
