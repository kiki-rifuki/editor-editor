# Zed Android

**You're on dev branch**

## Guide

This boilerplate provides a working Android project with:
- **Sora Editor** integrated (v0.24.5)
- **TextMate grammar** support for syntax highlighting
- **LSP foundation** (editor-lsp library ready)
- **Basic file I/O** (open/save/new)
- **Dark theme** optimized for coding

## Prerequisites

- Android Studio 2022.3+
- Kotlin 1.9+
- Android SDK 26+ (minSdk)
- Gradle 8.1+
- Java 17

## Project Structure

```
zed-android/
├── app/
│   ├── src/main/
│   │   ├── java/com/zed/editor/
│   │   │   └── MainActivity.kt          # Main activity, editor init
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   └── activity_main.xml    # UI layout (toolbar + editor)
│   │   │   └── values/
│   │   │       ├── colors.xml
│   │   │       ├── strings.xml
│   │   │       └── themes.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── build.gradle.kts                      # Root build config
├── settings.gradle.kts                   # Project configuration
├── gradle.properties                     # Build properties
└── .gitignore
```

## Dependencies

- **Sora Editor** (`com.github.Rosemoe:sora-editor`)
  - Core editor widget
  - Rendering, input handling, undo/redo

- **Sora LSP** (`io.github.Rosemoe.sora-editor:editor-lsp`)
  - Language Server Protocol client
  - Completions, diagnostics, hover

- **TextMate** (`io.github.Rosemoe.sora-editor:language-textmate`)
  - Grammar-based syntax highlighting
  - Supports 50+ languages

## What's Next

### Basic Features
- [ ] Proper file picker (FilePicker library)
- [ ] Multiple file tabs
- [ ] File type detection & auto-language selection
- [ ] Recent files list
- [ ] Settings screen

### LSP Integration
- [ ] Wire up LSP client for Python/Java
- [ ] Autocomplete popup
- [ ] Diagnostics display
- [ ] Hover tooltips

### Advanced
- [ ] Vim keybindings
- [ ] Project sidebar
- [ ] Terminal integration (optional)
- [ ] Plugin system (maybe)

## Contributing

1. Create a branch: `git checkout -b feature/xyz`
2. Make changes
3. Test on device
4. Commit: `git commit -m "feat: description"`
5. Push: `git push origin feature/xyz`

## License

GPL3 (as per architecture doc)

## Contact

Issues/PRs welcome. Check GitHub discussions.

---

> ##### Note:
>
> Smile :)
