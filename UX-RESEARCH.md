# NeuroSound 0.2 — UX redesign

## Research and design decisions
- Goal-first categories inspired by Endel (https://endel.zendesk.com/hc/en-us/articles/360020684700-Endel-Classics) and Calm (https://support.calm.com/hc/en-us/articles/115002474567-Getting-Started-With-Calm-A-Beginner-s-Guide-to-Meditation-Sleep).
- Progressive disclosure: https://www.nngroup.com/articles/progressive-disclosure/ ; contextual onboarding: https://www.nngroup.com/articles/mobile-app-onboarding/ . No compulsory walkthrough or account. First playback asks for low-volume confirmation; experimental stereo asks each time.
- Android targets: https://developer.android.com/guide/topics/ui/accessibility/apps ; WCAG 2.2 https://www.w3.org/TR/WCAG22/ . 48 CSS px key controls, text labels, focus rings, native dialog, reduced motion support. Not an audited accessibility conformance claim.
- Home → preset → initial safety dialog → now playing; repeat ordinary sessions start directly. Explore filters. Progress is for personal tests. More houses Audio Studio, local classical playback, research and installation. Studio retains existing mixer and monitors (monitor collapsible).
- Palette: muted forest green, warm ivory, lime accents, CSS-generated artwork. No external image dependencies.

## Acceptance checklist (device testing pending)
1. New visitor starts pink noise in two taps, no technical configuration.
2. Stop always accessible in full player and mini player. No audio autoplay.
3. Presets set correct sound and duration; custom studio controls retained.
4. Backgrounding stops generated audio; audio is not advertised as sleep treatment.
5. Navigate, filter, complete memory tests, export/clear history and load local audio.
6. Android Chrome offline reload, TalkBack, 320/360/412 px widths, keyboard focus and landscape.
7. Verify digital signal and external output independently; no medical claims.

No user study has been performed. These are evidence-informed design decisions and acceptance goals, not measured usability improvements.
