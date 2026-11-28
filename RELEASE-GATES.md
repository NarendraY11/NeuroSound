# v0.6 release candidate — reliability first
Baseline main cdfab6d835ea5ee26fb55ac21610b608a73a878b; production deployment dpl_88DMyU68Jw4WTKtzWZGJMNx8ZUNS READY; Git integration absent. No production changes until release checks and physical listening verification.
- Recorded and local audio move into a shared Now Playing destination. Common mini player survives navigation and supports media pause/resume/stop. Generated source retains existing foreground-only cutoff; browser Media Session for supported recorded playback is best effort, not guaranteed Android background capability.
- Brown noise continuous filter corner revised from 90 to 12 Hz, fallback updated. Test uses deterministic samples, Hann window FFT, octave-band mean PSD from 125 to 4000 Hz at 44.1 and 48 kHz. Test does not measure acoustic accuracy, stereo crosstalk, or device output.
- Browser smoke uses local generated WAV fixture, not actual external recordings. Physical Android, media session lock screen, interruptions, remote downloads and offline replay remain gates.
- Retain audio source licences; no remote media bytes hosted in this candidate. A later asset pipeline must fetch, verify, pin and store licensed originals.
- Upcoming phases: native Media3 service and verified recording cache; curated layered journeys, cinematic assets, simple mixing; timers, local feedback recommendations, contextual Lumi; native DSP and device acceptance.
References: https://developer.android.com/media/media3/session/background-playback ; https://developer.mozilla.org/en-US/docs/Web/API/MediaSession
