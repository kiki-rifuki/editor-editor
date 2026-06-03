# Zela (Sora Editor) — Android

**Status:** Pre-alpha / Architecture Planning  
**License:** GPL3  
**Platform:** Android 26+ (API 26, API 28 recommended)  
**Stack:** Kotlin + Jetpack Compose (UI) | Rust (text engine, LSP) | JNI FFI bridge

---

## Project Overview

Zela for Android is a fast, Rust-backed code editor built on top of Sora Editor. It combines:
- **Sora Editor** rendering/input layer
- **Rust text engine** (rope-based buffer, undo/redo, LSP client)
- **Jetpack Compose** UI (editor canvas, toolbar, panels)
- **LSP support** for language intelligence (autocomplete, diagnostics, go-to-def)

**Goal:** Lightweight, offline-capable, vim-friendly code editor for Android.

---

## Architecture

```
    Jetpack Compose UI Layer
     (MainActivity, EditorScreen, CommandBar, FileTree)

      ┌────────────┴────────────┐

     Sora Editor            Text Engine FFI
     Canvas View             (JNI Bridge)
     (Rendering)

      └────────────┬────────────┘

            Rust Modules (JNI)
            • text_engine
            • lsp_client
            • syntax_highlighter
            • file_operations

```

---

## Feature Roadmap

### v.1
- [x] File open/read/write
- [ ] Text input (insert, delete, undo/redo)
- [ ] Basic syntax highlighting (TextMate grammar)
- [ ] Single LSP language (Java, Rust, or Python)
- [ ] Autocomplete popup
- [ ] Diagnostics display

### v.2
- [ ] Multi-language LSP support
- [ ] Go-to-definition
- [ ] Find & replace
- [ ] Theming system

### v.3
- [ ] Vim keybindings (hjkl, modal editing, etc)
- [ ] Code folding
- [ ] Multi-file tabs
- [ ] Project structure sidebar
- [ ] Plugin system (maybe)

---

## Key Design Decisions

1. **Rust backend over pure Kotlin**
   - Performance-critical text operations
   - LSP client complexity better handled in Rust
   - Potential to share code with desktop Zela (future)

2. **Jetpack Compose for UI**
   - Modern, reactive, fewer bugs
   - Easier to iterate on UI changes
   - Good integration with Android ecosystem

3. **TextMate grammars first, tree-sitter later**
   - TextMate grammars are JSON, easier to integrate
   - Tree-sitter requires binary .so compilation (can add later)

4. **JNI over Kotlin multiplatform**
   - More control, simpler debugging
   - Industry standard for Rust-Android integration

---

## Contributing / Future Notes

- Keep Rust crates independent (text_engine can be used standalone)
- Document JNI calls heavily (bridging is error-prone)
- Test on actual devices early (emulator can hide issues)
- Keep UI layer thin (heavy logic belongs in Rust)

---

## References

- [Sora Editor GitHub](https://github.com/Rosemoe/sora-editor)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Rust FFI](https://doc.rust-lang.org/nomicon/ffi.html)
- [LSP Specification](https://microsoft.github.io/language-server-protocol/)
- [TextMate Grammar](https://macromates.com/manual/en/language_grammars)

---

> **Note:** 
>
> This project is currently under development. There's a chance it will receive regular updates, and there's an equally realistic chance that I'll get distracted by another idea and leave it unfinished.
>
> Until then feel free to explore the code and use it as you see fit.
