# Changelog

All notable changes to this project are documented here. Format loosely follows
[Keep a Changelog](https://keepachangelog.com/). The short per-release notes
that F-Droid shows live in `fastlane/metadata/android/en-US/changelogs/`.

## [Unreleased]

## [1.11] - 2026-12-24

### Changed
- Record the sound level to a CSV file you choose, one row a second with average and maximum; the sound itself is never stored
- Run on Android 12 and newer instead of only Android 16: nothing in the app needed the newer system
- Release workflow comment from oss-kit: v1 signing buys nothing on Android 9 and later

## [1.10] - 2026-12-24

### Changed
- Run each audio frame through the A-weighting filter once: a recomposition, as during calibration, fed the same frame into the filter again and skewed the reading
- Correct the compass heading when the screen has turned: in landscape it read 90 degrees off, since the sensor answers for the device's top edge
- Bump the github-actions group with 2 updates (#18)
- Bump gradle-wrapper from 9.9.3 to 9.9.4 in the gradle group (#19)

## [1.9] - 2026-12-12

### Changed
- Clamp stored tempo, beats per bar and concert pitch on load: a damaged preference of zero would have reached the audio code, which divides by it
- Bump the gradle group with 2 updates (#17)
- Security scan uploads SARIF only on public repos: code scanning is not available to a private one, which failed tusche's run (from oss-kit)

## [1.8] - 2026-12-02

### Changed
- Bump AGP 9.5.3, Compose BOM 2026.11.01, Gradle 9.9.2 and Kotlin 2.5.0 with the compose plugin; compile against API 37.1 because foundation-layout 1.13 requires it (targetSdk stays 36)
- setup-java 6.3.0 from the oss-kit Android template
- Store screenshot 01 shows the current case with all ten instruments; the old one said 8 in a subtitle the app no longer has
- Add logo, title and badge to the README top and a social preview card
- Shared Android workflows and tools/validate.sh from oss-kit, and a CHANGELOG.md backfilled from the tags
- Fleet base from oss-kit: dependabot generated from the repo's kinds, runtime versions in pin files that CI reads, and what else the fleet now requires here (licence, check script, Info.plist as version source)

## [1.7] - 2026-11-22

### Changed
- Build tooling and dependency updates only

## [1.6] - 2026-11-16

### Changed
- New launcher icon: a vernier scale, the instrument Nonius is named after
- The home screen no longer lists network status, instrument count and licence name; the wordmark opens the licences instead

## [1.5] - 2026-11-11

### Fixed
- Dragging an adjuster stays active and keeps fractional movement instead of dropping it

### Changed
- Built against SDK 37, Compose BOM and lifecycle lifted, Gradle 9.9.1

## [1.4] - 2026-10-12

### Changed
- Build tooling and dependency updates only

## [1.3] - 2026-09-27

### Added
- A sample-accurate metronome
- A G-force meter
- The volume keys count on the Counter

### Fixed
- The metronome's beat label has room above its adjusters

## [1.2] - 2026-09-27

### Added
- A-weighted dB(A) on the sound level meter, toggled against dB(Z)
- Minimum hold next to the peak hold
- True north on the compass, through a declination setting

### Fixed
- The Counter counts every finger, not one per gesture
- Switching weighting starts the holds over

## [1.1] - 2026-09-21

### Added
- The Level turns to landscape

### Fixed
- A busy microphone no longer crashes the recorder

## [1.0] - 2026-09-13

First release. Level, compass, ruler, sound level, tuner, counter, altimeter and light meter.
