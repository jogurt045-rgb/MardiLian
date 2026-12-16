# MardiLian

Visual & HTML5 mobile game creation studio for Android built with Kotlin & Jetpack Compose.

## Download APK

- **[Download MardiLian.apk](./MardiLian.apk)** — Ready-to-install Android debug APK in the repository root.

## Features

- **Klari AI Cloud Assistant ("Облачко Клари")**: Free floating AI coding assistant powered by OpenCode Zen free models (with live model refresh, custom user instructions, and optional personal OpenCode API key). Generates both `.Nexttrobat` 2D visual sprite/block projects and playable HTML5 Canvas games.
- **Visual 2D Block Coding Studio**: Drag sprites directly on the stage, press Flag to run live inside the editor, or open `< >` (Sprite Code) and Brush (Sprite Look Edit) to build interactive games.
- **HTML5 / CSS / JS Game Studio**: Write or customize HTML5 Canvas games from built-in templates, test live inside an isolated mobile WebView stage, and publish to the feed.
- **3D Engine Preview**: Interactive 3D viewport preview with 1-tap clone to 2D.
- **TikTok-Style Community Feed, Posts & Lounge Chat**: Swipe vertically through playable 2D & HTML5 games, share community posts with attached playable games, chat in the creator lounge, and explore TikTok-style creator profiles with Follow, Likes, and Remix.
- **AI Safety Moderation**: Powered by Gemini via Firebase AI Logic to check games, HTML5 code, posts, comments, and chat messages against 18+, profanity, and harassment.
- **Guest Mode & Google Cloud Sync**: Start offline immediately in Guest Mode with local persistence, or sign in with Google to sync projects and publish live to Firestore.
- **Import & Export**: Export and import `.Nexttrobat` project archives and build `.apk` project bundles.

## Build From Source

```bash
./gradlew :app:assembleDebug
```

## License

Released under the [MIT License](./LICENSE).
