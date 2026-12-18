# termwerk

An Android launcher that is a terminal: type to open apps, call, search and run commands, with the themes of
[scrollwerk](https://github.com/ms4ndst/scrollwerk).

It is an unofficial version of **T-UI** by **Francesco Andreuzzi** from Trieste, Italy:
[original source code](https://github.com/fandreuz/TUI-ConsoleLauncher) ·
[original on Google Play](https://play.google.com/store/apps/details?id=ohi.andre.consolelauncher&hl=en).
Please don't send problems with this version there. See [LICENSE](LICENSE) for what you may do with the code.

<p>
  <img src="images/keyboard.png" width="24%" alt="fastfetch in the theme Synthwave '84, with FlorisBoard in the same colours and font">
  <img src="images/themes.png" width="24%" alt="The theme list, with the terminal showing Kanagawa as a preview">
  <img src="images/weather.png" width="24%" alt="The list of places for the weather, in the theme Ayu">
  <img src="images/light.png" width="24%" alt="Commands and their output in the light version of Rosé Pine">
</p>

*The same theme in the terminal and the keyboard · trying out themes · choosing a place for the weather · a light theme*

## Compatibility

✅ **Needs Android 12 (API 31) or newer**
- Built with Gradle 9.9, AGP 9.5, Kotlin 2.4
- Full AndroidX migration
- Scoped storage support
- Modern security and permission handling

## The terminal

- **Output** scrolls back in blocks, one per command, with the colours programs print (ANSI, 256 colours and true colour).
  Tap an old command to run it again, long-press it to edit it, long-press output to copy it.
- **`fastfetch`** greets you with a logo and facts about your phone. `config set show_fastfetch false` turns that off;
  `config set show_hints true` brings back the hints there used to be.
- **The prompt** shows who and where you are. `session_info_format` changes it, `show_session_info` hides it.
- **The cursor** is a blinking block. `config set cursor_style still` stops the blinking, `thin` makes it a line, and
  `thin-still` does both.
- **Completion** is fuzzy: `gmp` finds Google Maps. Tab takes the first suggestion, shown greyed out behind the cursor when
  it continues what you typed. It also knows theme and font names.
- **The status line** has the network (the WiFi's name, or your operator and 4G or 5G), your next alarm, battery and time, and
  above them the other labels you have switched on (`show_ram`, `show_weather`, `show_device_name`, `show_unlock_counter`, ...). Their default texts are shortened to fit; a format of your own is used as you wrote it.
- **Hardware keyboard:** Tab or → completes, ↑ ↓ go through the history, Ctrl+L clears the screen, Ctrl+U the input.

## Themes

Twenty-one themes with their own monospace fonts, most with a dark and a light version, shared with
[scrollwerk](https://github.com/ms4ndst/scrollwerk). Type:

| Command | What it does |
|---|---|
| `theme` | try them out: the terminal shows each theme as you go through the list |
| `theme list`, `theme set gruvbox` | list the themes, use one by name or number |
| `theme mode dark\|light\|system` | the theme's dark or light version |
| `theme set wallpaper` | colours from your wallpaper (Material You) |
| `theme set custom` | your own colours, one by one; those from an older version's `theme.xml` end up here |
| `theme wallpaper now\|on\|off` | a matching wallpaper; `theme lockscreen` does the same for the lock screen |
| `theme keyboard now\|on\|off` | the same colours and font for the keyboard [FlorisBoard](https://florisboard.org) 0.5 or newer. It asks you to import them; the first time, also choose "termwerk day" and "termwerk night" in its theme settings |
| `theme old`, `theme info` | go back one theme; what's in use and any mistakes in your files |
| `font`, `font list`, `font set fira code` | the same for fonts: try them out, list them, use another font; `font set theme` goes back to the theme's own |

In the list, tap a theme or use ↑ ↓ to see it, and tap it again or press OK to keep it. ESC, Back and Home leave things as
they were. With a hardware keyboard: ↑ ↓, Tab for dark or light, Enter, Esc. Changing theme keeps what's on the screen.

`config set input_color #ff00ff` changes one colour on top of the theme; `config reset input_color` undoes it.

Everything is saved in `config.json`, in `Android/data/ohi.andre.consolelauncher/files/termwerk/`. Edits to its theme show up
right away. If it has a mistake, the last good theme stays and the mistake is shown in the terminal.

**Your own themes** go in `palettes/` next to it: Noctalia colour schemes (the files scrollwerk uses), base16 / base24
(`.yaml` or `.json`) or Windows Terminal schemes. **Your own fonts** (`.ttf`, `.otf`) go in `fonts/`.

The bundled fonts are built by `tools/gen_fonts.py`; their licenses are in `app/src/main/assets/licenses/fonts`.

## Settings

| Command | What it does |
|---|---|
| `config ls`, `config ls ui` | all settings with their values, or one group of them |
| `config ls changed` | only the ones you have changed |
| `config info show_ram` | what a setting does, its default and its value now |
| `config set show_ram false`, `config reset show_ram` | change a setting, or go back to its default |
| `config file` | open `config.json` in an editor |
| `config apply <file>` | use a font, or settings or a theme from an older version |

They're in `config.json` too, under `"settings"`, and only those you have changed. How the terminal looks changes right
away; for the rest, `config set` tells you to `restart`.

**Updating from a version with XML files?** `ui.xml`, `theme.xml`, `behavior.xml` and the others are read into
`config.json` the first time it starts, and the originals are kept in `imported/`. Your aliases, notes, feeds,
notification filters and replies stay in the files they were in.

**Updating from before the new names?** The folder `t-ui` becomes `termwerk` and the settings `tui_notification…` become
`termwerk_notification…` by themselves. The commands `tui`, `tuiweather` and `tuixt` are now `termwerk`, `weather` and `edit`, so
change them in your aliases.

## Weather and network

- **Wi-Fi Status Display**: Fixed Wi-Fi detection using NetworkCapabilities API with legacy fallback for older devices. Now correctly shows connected Wi-Fi SSID instead of "no internet connection"

### Weather

`weather` opens a list of places, like the list of themes. The first row is your current location, which it looks up when the
list opens, and the forecast shows up beside each place as you go through them. Pick one and its weather is in the status line.

| Command | What it does |
|---|---|
| `weather` | pick a place from the list |
| `weather location kiruna`, `weather location japan` | any place in the world by name, or a country for its capital; the last five you looked up are kept in the list |
| `weather location 59.33,18.06` | a position: latitude, longitude |
| `weather location current location` | wherever the phone is |
| `weather enable`, `weather disable` | show or hide it |
| `weather update` | update now |
| `weather auto true`, `weather auto false` | update by itself, every `weather_update_time` seconds |

The list has bigger Nordic towns and the capitals of all other countries. Any other place works by name.

In the Nordic countries and around them the forecasts come from [SMHI](https://www.smhi.se/data), the Swedish weather service,
and for the rest of the world from [Open-Meteo.com](https://open-meteo.com/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)).
Neither needs a key. They get the position the weather is for; Open-Meteo gets it rounded to about a kilometre and says it keeps
its logs for 90 days. Android looks up the names of places, or Open-Meteo if Android can't. The capitals are from
[GeoNames](https://www.geonames.org/) (CC BY 4.0).

`config set weather_format` changes the line in the terminal: `%name` is the place, `%main` the sky, `%temp` the temperature in
Celsius and `%source` who the forecast is from. The status line has a short version, `5° Halfclear sky`, unless you set a format of your own.

### Build System
- Updated ProGuard rules for R8 compatibility with explicit constructor patterns

## Build Instructions

### Prerequisites
- **JDK 17** or higher
- **Android SDK** with API 37
- **Gradle 9.9** (included via wrapper)

### Building from Source

**Clone the repository:**
```bash
git clone https://github.com/ms4ndst/termwerk.git
cd termwerk
```

**Build debug APK:**
```bash
./gradlew assembleDebug
```

**Build release APK:**
```bash
./gradlew assembleRelease
```

**Install on connected device:**
```bash
./gradlew installDebug
```

The APK will be generated in:
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`

### Windows Users
Use `gradlew.bat` instead of `./gradlew`:
```powershell
.\gradlew.bat assembleDebug
```

### Release Signing

Builds are signed with your own key if you have `keystore.properties` and the keystore it points to. Neither is in git.
Without them, debug builds use Android's debug key and release builds aren't signed.

Make a key (this asks for a password), then copy `keystore.properties.example` to `keystore.properties` and put the
password there:
```bash
keytool -genkeypair -v -keystore release.keystore -alias termwerk -keyalg RSA -keysize 4096 -validity 10000
```

`tools/change_signing_password.sh` changes the password of a key you have and updates `keystore.properties`. The key stays
the same, so phones keep accepting updates. Keep a copy of both files somewhere safe: without them you can't update the app.
If only `keystore.properties` is lost, `tools/restore_signing_settings.sh` makes it again from the key and its password.

## Official links from the original project by  **[fandreuz](mailto:andreuzzi.francesco@gmail.com)**

**@tui_launcher**&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;-->&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;**[Twitter.com](https://twitter.com/tui_launcher)**<br>
**Official community**&nbsp;&nbsp;-->&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;**[Reddit](https://www.reddit.com/r/tui_launcher/)**<br>
**Official Group**&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;-->&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;**[Telegram](https://t.me/tuilauncher)**<br>
**GitHub**&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;-->&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;**[GitHub.com](https://github.com/fandreuz/TUI-ConsoleLauncher)**<br>
**Wiki**&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;-->&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;**[GitHub.com](https://github.com/fandreuz/TUI-ConsoleLauncher/wiki)**<br>
**FAQ**&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;-->&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;**[GitHub.com](https://github.com/fandreuz/TUI-ConsoleLauncher/wiki/FAQ)**

## Some mentions

- **[XDA](https://www.xda-developers.com/linux-cli-launcher-transforms-your-home-screen-into-a-terminal/)**
- **[Android Authority](http://www.androidauthority.com/linux-cli-launcher-turns-homepage-linux-command-line-interface-767431/)**
- **[Gadget Hacks](https://android.gadgethacks.com/how-to/linux-style-launcher-turns-your-home-screen-into-command-prompt-0177326/)**

## Contributing
**Please obeserve** this is an unofficial version of the origial project<p>
**Pull requests** are welcome. But **before** you decide to make a major change you should contact the original creator (**[e-mail](mailto:andreuzzi.francesco@gmail.com)**) in order to check if they going to include your change in T-UI, so you don't waste your time.


## Open source libraries
* [**CompareString2**](https://github.com/fAndreuzzi/CompareString2)
* [**OkHttp**](https://github.com/square/okhttp)
* [**HTML cleaner**](http://htmlcleaner.sourceforge.net/)
* [**JsonPath**](https://github.com/json-path/JsonPath)
* [**jsoup**](https://github.com/jhy/jsoup/)
