# 🤖 Jarvis – Android Voice Assistant

A fully modular, always-on voice assistant for Android (minSdk 26, targetSdk 34)
built with Kotlin + Jetpack Compose.

---

## Project Structure

```
JarvisAssistant/
├── app/
│   ├── build.gradle.kts                   # Dependencies
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml            # Permissions + service declarations
│       ├── java/com/jarvis/assistant/
│       │   ├── ui/
│       │   │   └── MainActivity.kt        # Compose UI, permissions, settings
│       │   ├── service/
│       │   │   ├── VoiceAssistantService.kt  # Foreground service + speech recognition
│       │   │   ├── AccessibilityAutomator.kt # Accessibility service (UI automation)
│       │   │   └── BootReceiver.kt           # Auto-start after reboot
│       │   ├── engine/
│       │   │   └── VoiceEngine.kt         # Executes parsed commands
│       │   ├── parser/
│       │   │   ├── CommandParser.kt       # Speech text → VoiceCommand
│       │   │   └── VoiceCommand.kt        # Sealed command hierarchy
│       │   ├── client/
│       │   │   └── LLMClient.kt           # Claude + Gemini API integration
│       │   └── utils/
│       │       ├── AppConstants.kt        # Shared constants
│       │       └── Extensions.kt         # Kotlin extension functions
│       └── res/
│           ├── xml/
│           │   └── accessibility_service_config.xml
│           └── values/
│               ├── strings.xml
│               └── themes.xml
├── gradle/libs.versions.toml              # Version catalog
├── build.gradle.kts
└── settings.gradle.kts
```

---

## Quick Start

### 1. Open in Android Studio
```
File → Open → select the JarvisAssistant folder
```

### 2. Sync Gradle
Android Studio will prompt you. Click **Sync Now**.

### 3. Build & Install
```
Run → Run 'app'   (or  ./gradlew installDebug)
```

### 4. Grant Permissions (in-app)
The main screen shows permission cards. Tap each to grant:
- **Microphone** – required for voice recognition
- **Notifications** – required on Android 13+
- **Accessibility Service** – required for UI automation

### 5. Enable the Accessibility Service
```
Settings → Accessibility → Downloaded Apps → Jarvis Assistant → Toggle ON
```
Accept the warning dialog (Jarvis only reads screen content to execute your commands).

### 6. Add your API key (optional – for Q&A)
In the app: tap **Settings** → choose **Claude** or **Gemini** → paste your API key → **Save**.

- Claude key:  https://console.anthropic.com
- Gemini key:  https://aistudio.google.com

### 7. Start Jarvis
Tap the microphone orb on the main screen.

---

## Voice Commands

| Say…                                              | What happens                          |
|---------------------------------------------------|---------------------------------------|
| `Hey Jarvis, open YouTube`                        | Launches YouTube                      |
| `Hey Jarvis, play first video`                    | Taps the 1st video thumbnail          |
| `Hey Jarvis, play second video`                   | Taps the 2nd video thumbnail          |
| `Hey Jarvis, pause video`                         | Sends media pause event               |
| `Hey Jarvis, resume video`                        | Sends media play event                |
| `Hey Jarvis, open Facebook`                       | Launches Facebook                     |
| `Hey Jarvis, post my first gallery photo with caption: Hello world` | Opens gallery, shares first photo to Facebook |
| `Hey Jarvis, go home`                             | Presses HOME                          |
| `Hey Jarvis, go back`                             | Presses BACK                          |
| `Hey Jarvis, take a screenshot`                   | Takes a screenshot                    |
| `Hey Jarvis, what is the capital of France?`      | Queries LLM and reads answer aloud    |
| `Hey Jarvis, write a prompt for Claude`           | LLM generates a prompt                |

Any unrecognised command is forwarded to the configured LLM automatically.

---

## How Wake-Word Detection Works

**Two-phase approach** (no third-party library required):

1. **Standby phase** – Short speech-recognition bursts, only checks if transcript
   contains the wake word ("hey jarvis" by default). Very low battery impact.

2. **Active phase** – Full command recognition for 10 seconds after wake word is heard.
   If no further command, returns to standby automatically.

### Optional: Upgrade to Porcupine (recommended for production)
Porcupine provides true *offline*, *always-on* wake-word detection with far lower
battery usage than the polling approach above.

```kotlin
// build.gradle.kts
implementation("ai.picovoice:porcupine-android:3.0.1")
```

```kotlin
// In VoiceAssistantService.onCreate():
val porcupine = Porcupine.Builder(
    accessKey = "YOUR_PICOVOICE_KEY",   // https://console.picovoice.ai (free tier available)
    keyword    = BuiltInKeyword.JARVIS
).build(this)

// Feed 512-frame audio chunks from AudioRecord; when process() returns index >= 0 → wake word detected
```

---

## Architecture

```
Speech Input
     │
     ▼
VoiceAssistantService   ← Foreground service, always-on
     │  (raw transcript)
     ▼
CommandParser           ← Maps text → VoiceCommand (sealed class)
     │  (VoiceCommand)
     ▼
VoiceEngine             ← Executes commands
     ├── launchApp()    → Intent-based app launch
     ├── automation     → AccessibilityAutomator (tap, swipe, type)
     └── askLlm()       → LLMClient (Claude / Gemini REST API)
```

---

## Configuration

All settings are stored in `SharedPreferences` (never in code):

| Key                  | Description                         |
|----------------------|-------------------------------------|
| `claude_api_key`     | Anthropic Claude API key            |
| `gemini_api_key`     | Google Gemini API key               |
| `llm_provider`       | `"claude"` or `"gemini"`           |
| `wake_word`          | Wake phrase (default: `hey jarvis`) |
| `service_active`     | Whether to auto-start after reboot  |

---

## Adding New Commands

1. Add a new `data class` or `object` in `VoiceCommand.kt`
2. Add a matching pattern in `CommandParser.kt`
3. Add an execution handler in `VoiceEngine.kt`

Example – "dim the screen":
```kotlin
// VoiceCommand.kt
object DimScreen : VoiceCommand()

// CommandParser.kt
text.contains("dim") && text.contains("screen") -> VoiceCommand.DimScreen

// VoiceEngine.kt
is VoiceCommand.DimScreen -> {
    // Lower brightness via Settings.System
    speak("Dimming the screen")
}
```

---

## Known Limitations

- **YouTube video tap**: Works best when the YouTube feed is fully loaded and scrolled to top.
  Different YouTube versions may use different view IDs — update `AccessibilityAutomator.tapByViewId()` if needed.

- **Facebook posting**: The automation navigates the share sheet, which varies by Android version.
  Manual confirmation ("Post" button) is recommended for safety.

- **Speech recognition**: The built-in `SpeechRecognizer` requires an internet connection on most devices.
  For fully offline recognition, integrate [Vosk](https://alphacephei.com/vosk/android).

- **Accessibility service**: Must be manually enabled by the user each time the app is installed —
  this is an Android security requirement that cannot be bypassed.

---

## Permissions Explained

| Permission                    | Why it's needed                                   |
|-------------------------------|---------------------------------------------------|
| `RECORD_AUDIO`                | Microphone access for voice recognition           |
| `FOREGROUND_SERVICE`          | Keep the listener service alive in background     |
| `FOREGROUND_SERVICE_MICROPHONE` | Required on Android 12+ for mic in background   |
| `RECEIVE_BOOT_COMPLETED`      | Auto-start after device reboot                    |
| `INTERNET`                    | LLM API calls (Claude / Gemini)                  |
| `POST_NOTIFICATIONS`          | Show the persistent "Jarvis is listening" notice  |
| `READ_MEDIA_IMAGES`           | Access gallery photos for Facebook posts          |
| `BIND_ACCESSIBILITY_SERVICE`  | Declare the accessibility service                 |
| `QUERY_ALL_PACKAGES`          | Check if target apps (YouTube, etc.) are installed|

---

## License
MIT — free to use and modify.
