# LiquidNotes (Android)

A native **Kotlin + Jetpack Compose** note-taking, handwriting, PDF export, and active-recall study app inspired by **Freenotes**, redesigned around a **Liquid Morphism** aesthetic (Light Frost & true AMOLED Dark) and optimized for **ultra-low battery consumption**.

## Features
- **Pure Native Compose Canvas (zero WebView)** — Fountain pen, ballpoint, pencil, highlighter, eraser, shapes (line, rectangle, circle, arrow), and smooth Bezier interpolation.
- **Active Recall Tape Tool** — Cover exam answers with tape bars and tap to reveal/hide during revision.
- **3D Frosted-Glass Folders & Paper Cards** — Translucent layered glass pockets with peeking note sheets and live grid/list preview cards.
- **Adaptive Layouts** — Seamlessly adapts between **Tablets**, **16:9 landscape** (3-pane workspace with slim rail & collapsible folder/tag sidebar), and **9:16 portrait** (compact floating bottom glass pill dock).
- **Multi-page Notebooks & Templates** — Blank, Lined, Grid, Dotted, and Cornell templates with add/switch pages and undo/redo stacks.
- **Voice Memos & Checklists** — Lightweight AAC voice recording (`64 kbps`, `32 kHz`), playback, typed notes, and checklists right inside every page.
- **Native PDF Export & JSON Backup** — Uses Android's built-in `PdfDocument` API and `FileProvider` share sheet (zero heavy third-party PDF bloat).
- **Focus Timer (Pomodoro)** — Event-driven 1-second tick only when running (zero idle wakeups).
- **Ask AI Study Companion** — Works offline with study prompt templates; ready to connect to OpenRouter/Gemini API keys.

## Ultra-Low Battery Optimizations
1. **No WebView overhead** for canvas, strokes, or pages.
2. **Event-driven animations only** — spring open/close transitions and press feedback, zero continuous 60fps background loops.
3. **Static frosted gradients + specular glass rims** instead of expensive continuous real-time GPU blur passes.
4. **Stroke point decimation** (`NoteMath.shouldAcceptPoint`) shrinks memory, JSON size, and GPU path tessellation.
5. **Debounced atomic persistence** (`650ms`) minimizes flash storage writes.
6. **True AMOLED dark mode** (`#070A0D` background) turns off pixels on OLED tablets & phones.
7. **R8 minification & resource shrinking** enabled for release builds.

## Automated Build & APK Download (GitHub Actions)
Every push to `main` runs **Android CI** (`.github/workflows/android-ci.yml`):
1. Runs `./gradlew testDebugUnitTest` (unit tests for serialization, filtering, recall tape, and stroke decimation)
2. Builds `app-debug.apk`
3. Uploads the APK as the **`liquid-freenotes-debug-apk`** workflow artifact for direct download & install on your phone or tablet.
