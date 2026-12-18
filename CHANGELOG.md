# Changelog

All notable changes to termwerk will be documented in this file.

## [v7.3] - 2026-12-18

### Added
- The status line shows your next alarm, like `alarm 06:30`, when there's one within a week. `show_alarm` hides it

### Changed
- The clock in the status line leaves out the year and the seconds, to make room. A `time_format` of your own is used as before

## [v7.2] - 2026-12-18

### Changed
- The status line shows the WiFi's name, or your mobile operator and 4G or 5G, where it used to say "unknown". It needs no phone permission for this, and says "offline" in flight mode
- The device's name and the unlock counter are hidden unless `show_device_name` or `show_unlock_counter` is switched on
- `%op` in `network_info_format` is the mobile operator

### Fixed
- `clear_on_lock` no longer needs the unlock counter to be shown

## [v7.1] - 2026-12-17

### Added
- `weather` works for the whole world: forecasts from SMHI in the Nordic countries and around them, and from Open-Meteo.com elsewhere
- The list of places has the capitals of all other countries, and `weather location` takes any place or country by name
- `%source` in `weather_format` is who the forecast is from

### Fixed
- Says there's no internet when a place can't be looked up without it
- Tries again if the weather service has an error

## [v7.0] - 2026-12-17

The app is called termwerk. It's signed with a new key, so it can't be installed over older versions: see the README.

### Added
- The screen is a real terminal, with colours from the programs you run (ANSI, 256 colours and true colour)
- `theme`: 21 themes, most with a dark and a light version, tried out from a list
- `font`: monospace fonts, or your own
- `theme keyboard`: the same colours and font on the keyboard FlorisBoard
- `fastfetch` greets you with facts about your phone
- `weather`: choose the place from a list, or use where the phone is
- `cursor_style`: blinking or still, block or line
- All settings are in one file, `config.json`

### Changed
- `tui`, `tuiweather` and `tuixt` are now `termwerk`, `weather` and `edit`; the folder `t-ui` and the `tui_` settings are renamed by themselves
- Other apps can't run commands in termwerk any more
- `wifi` and `bluetooth` open Android's own switch, because apps may no longer turn them on and off
- `exit` lets you choose another home app
- `rss -file`, `alias -file` and the like open in the built-in editor
- Needs Android 12 or newer

### Fixed
- `shortcut`, `uninstall`, `brightness`, `calc %`, `regex -rm`, `cntcts -rm`, app groups and more
- `music` controls other players when termwerk's own is off
- The editor's command line is no longer behind the keyboard
- Errors are one line instead of a page

## [v6.16] - 2025-11-14

### Added
- Android 14+ (API 35) full compatibility
- "Battery: " label prefix for battery percentage display
- Improved window insets handling for edge-to-edge display
- `apps -export` command to export all installed apps to text file
- `apps -viewexport` command to view the exported apps list
- `apps -addtogp <group> <package>` command to add apps to groups by package name
- Package visibility queries for Android 11+ app discovery

### Changed
- **Build System**: Upgraded to Gradle 8.10.2, Android Gradle Plugin 8.7.0, Kotlin 2.0.21
- **Target SDK**: Updated from API 28 to API 35 (Android 15)
- **Dependencies**: Migrated all support libraries to AndroidX
- **Storage**: Migrated to app-scoped storage using `Context.getExternalFilesDir()` for Android 14+ compatibility
- **UI Layout**: Rearranged status information display order (Date/Time → WiFi → RAM → Battery)
- **Permissions**: Updated broadcast receiver registration with proper flags for Android 14+
- **App Groups**: `AppsManager.Group` now properly implements `MainManager.Group` interface

### Fixed
- Fixed crash on startup due to `NullPointerException` in NotificationService
- Fixed crash due to missing `RECEIVER_NOT_EXPORTED` flag for broadcast receivers on Android 14+
- Fixed `SecurityException` when accessing telephony network information without proper permissions
- Fixed `FileNotFoundException` for RSS and HTML extract XML configuration files
- Fixed `EROFS` (Read-only file system) errors when initializing XML configuration files
- Fixed status bar overlapping app content by implementing proper window insets handling
- Fixed directory creation issues by using `mkdirs()` instead of `mkdir()`
- Fixed `ClassCastException` in app group management commands
- Fixed package visibility issues preventing app discovery on Android 11+
- Fixed `apps -export` to include all installed apps (visible and hidden)
- Added proper null checks and error handling for battery/telephony operations
- Added null safety to all command argument getters in `ExecutePack`

### Technical Improvements
- Implemented asset file copying mechanism for bundled XML templates
- Added `Utils.initFolder()` context initialization for proper storage access
- Enhanced error logging for asset copying operations
- Improved exception handling with try-catch blocks for security-sensitive operations
- Updated manifest to remove problematic flags and add proper window handling
- Added `fitsSystemWindows="true"` to main layout for proper inset handling
- Implemented `setDecorFitsSystemWindows(false)` for Android 11+ (API 30+)
- Added `<queries>` element to manifest for Android 11+ package visibility
- Enhanced ProGuard rules for command system compatibility

### Migration Notes
- Apps built with this version require Android 7.0 (API 24) or higher
- Users upgrading from older versions should ensure proper storage permissions are granted
- First-time installation will automatically create necessary XML configuration files from bundled templates
- App groups now work correctly with proper interface implementation
