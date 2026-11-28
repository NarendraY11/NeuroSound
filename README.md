# NeuroSound beta 0.1
Static, Android-first Web Audio prototype. Serve directory on HTTPS or localhost. No build dependencies or backend. No clinical claims. Start at low device volume. The prototype deliberately stops synthesized audio when hidden; native background playback and hardware validation remain future work. Local classical file import, not hosted lossless catalogue. Tests are exploratory and manually labeled. No validated outcomes. No user tracking.

## v0.1.1 source recovery
The three largest files were reconstructed from the v0.1 implementation because Vercel source retrieval truncated them. This is not a byte-identical snapshot. The five smaller files were recovered from the deployed source; the service worker cache version is updated. Verify via Android Chrome before production promotion. Run locally: python -m http.server 8000. No dependencies or credentials required.


## v0.2 — UX redesign
See UX-RESEARCH.md. Beginner-first listening and separate advanced workspace. Device testing pending.


## v0.3 Companion release
See COMPETITOR-RESEARCH.md. Optional onboarding, Lumi mascot, local goal preference, favourites, recents, adjustable timer, listening activity, feedback and saved studio mixes. Physical Android tests pending.


## v0.4 Signature sounds
See AUDIO-CREDITS.md. Remote recording playback and validated offline cache, stereo presets, precision tones, noise layers and continuous AudioWorklet. Device tests pending.


## v0.4.1 Custom audio player
See PLAYER-UX.md. Original media transport controls for recordings and local files, no new dependencies.


## v0.5 Ambient scenes
Original sound-matched SVG motion, optional immersion and reduced-motion support. See AMBIENT-SCENES.md.


## v0.6 RC
See RELEASE-GATES.md. Candidate only, production remains v0.5 until verified.
