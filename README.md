# حكاياتي الصوتية — Hikayaty Audio Reader

Arabic audiobook reader for Android, built from source in this repository.

- Voices: pluggable TTS layer. Egyptian male and female (Edge neural voices) ship as the
  default; a Google AI Studio voice can be dropped in behind the same interface without
  touching the reader.
- Pictures: a real photograph for every section, fetched from Wikimedia Commons with its
  licence and author kept, prefetched ahead of the reader so no section opens blank.
- Catalogue: public-domain Arabic books, browsable and searchable.
- Playback: one player, foreground service, keeps playing with the screen off.

## Build

    ./build.sh

The script compiles the resources, sources and dex with the Android build-tools and signs
the result with the project key. No Gradle, no external services.
