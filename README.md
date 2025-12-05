# Copy All with Path (IntelliJ Plugin)

### Plugin for JetBrains IDEs (PhpStorm, WebStorm, IntelliJ IDEA, etc.) designed to streamline the process of sharing code context.

> I built this plugin with Gemini to help me review a large project using an LLM. It lets me select multiple files or whole folders and copy their paths and contents to the clipboard with one click.
### ✨ Implemented Features
<!-- Plugin description -->
- Recursive copy: **Right-click** folders to copy every file content inside it to the clipboard (respecting ignore rules).
- Automatically adds the file path as a comment header like ``// components/sidebar/menu.tsx``
- Added option in setting to wrap code in **Markdown Blocks**.
- Context menu integrated in project sidebar, editor tabs, code editor.
- Performance optimization added, skips binary files (images, zips, executables), 
- Safety limit (10MB) to prevent OS clipboard crashes.
- Prevents UI freezing on massive directories using background processing.
- Settings include: Ignore List, Path Style ( `CONTENT_ROOT`, `SOURCE_ROOT`, `ABSOLUTE`), Prepend Text and Comment Style (default `//`)
<!-- Plugin description end -->

### 🛠 Installation
1. Download the latest release (`.zip`) from the [Releases](https://github.com/ramshid/copyAll-Plugin-IntelliJ-IDEA/releases) page.
2. Open your IDE settings: Settings/Preferences > Plugins.
3. Click the ⚙️ icon > Install Plugin from Disk....
4. Select the .zip file and restart the IDE.

or Clone the repository
git clone https://github.com/ramshid/copyAll.git and `./gradlew buildPlugin`

### 🚀 Usage
1. Select Files: In the Project View, select one or multiple files/folders.
2. Right Click: Select "Copy All with Path" (located right after the standard "Copy" action).
Shortcut: `Shift` + `Alt` + `C`
3. Paste: Paste into your notepad, Slack, or AI Chatbot.

#### Example Output (Markdown)
```
// app/Http/Controllers/UserController.php

```php
namespace App\Http\Controllers;
use App\Models\User;
...

// app/Models/User.php

```php
namespace App\Models;
class User extends Authenticatable {
...
```

### ⚙️ Configuration

Go to **Settings** > **Tools** > **Copy All** to customize:
* **Path Copy Type:** relative to project root is the default (best for AI context).
* **Markdown Wrapper:** Toggle on/off ` ``` ` code blocks.
* **Ignore List:** Comma-separated list of folders or extensions to skip (e.g., `node_modules, .log, .lock`).
* **Prepend Text:** Add a static instructions line at the very top of your copied content.


> tested in Windows 11 PhpStorm, WebStorm and IntelliJ IDEA 2025 version.
### 🤝 Contributing

Pull requests are welcome! For major changes, please open an issue first to discuss what you would like to change.

### 📄 License

[Apache 2.0](LICENSE)