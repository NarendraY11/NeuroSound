# NeuroSound v0.8 excellence release candidate
Baseline: production e02e0d5725622f68b8f8c82ba093849ad5a96ae4. Keep production stable until CI + user preview acceptance.
## Research and design
- Endel offline sound modes https://play.google.com/store/apps/details?id=com.endel.endel ; BetterSleep saved mixes https://apps.apple.com/in/app/bettersleep-relax-and-sleep/id314498713 ; Brain.fm interval timer https://apps.apple.com/in/app/brain-fm-focus-music/id1110684238.
- Progressive disclosure https://www.nngroup.com/articles/progressive-disclosure/ ; WCAG 2.2 https://www.w3.org/TR/WCAG22/ ; reduced motion https://www.w3.org/WAI/WCAG22/Techniques/css/C39.html.
- Android background media https://developer.android.com/media/media3/session/background-playback ; AudioWorklet https://developer.mozilla.org/en-US/docs/Web/API/AudioWorklet ; WHO safe listening https://www.who.int/publications-detail-redirect/9789241515276.
- Cognitive task effects vary by task and individual https://doi.org/10.1177/20592043221134392 ; no healing or guaranteed cognition claims.
## Implemented scope
Three nature+noise journeys, up to two nature recordings mixed on device, credit links in player and library. Pinned upstream Blanket commit; same original OGG assets, no transcoding or external code. Cached files validated before decoding. Mix gain bounded per layer; generated and mixed sessions remain foreground-only. New vector thumbnails are decorative and motion-free. Saved custom builder mix, preference export, feedback-aware recommendations and timer catch-up. Tests: deterministic recommendation, recording gain and timer; mobile browser synthetic recording fixture decode and graph construction. Not actual external audio audition.
## Remaining gates
Native debug APK CI succeeded in separate PR #2 (run 46166845702); no native DSP or physical-device acceptance yet. First-party audio CDN not provisioned. Actual remote CORS, long-session memory and loop seams need device testing. Native lock screen and sleep timer reliability, full WCAG audit, commercial policy/counsel review, analytics privacy, richer licensed instrument library and real cinematic media remain open. No monetization launch.
