# Current plan

Updated: November 2, 2026. Read [HANDOFF.md](HANDOFF.md) and verify live Git/PR state before continuing.
This records task-level plans and decisions, not private reasoning or a transcript of the chat.

## November 2 task: Hinglish speech and cleanup (PR #32)

The user's requirement: the retained models are good for English but not Hinglish. Add Oriserve's
Hindi2Hinglish Apex with as little compression as still runs well on a phone, and pair it with a cleanup
model that handles Hindi (Qwen3 1.7B was chosen over LFM2.5 350M).

| Work | Status | Result / next action |
| --- | --- | --- |
| Apex Q8_0 as a pinned download on the Whisper bridge | Done in open PR #32 | Q8 = FP16 text on 12 sample clips, half the time; FP16 not offered |
| Whisper decode tuning | Done in open PR #32 | Hindi token, greedy, flash attention, no temperature fallback; full 30 s window kept |
| arm64 feature-level Whisper builds | Done in open PR #32 | Baseline, dotprod+fp16, +i8mm; best chosen from `/proc/cpuinfo` |
| Qwen3 1.7B INT8 replaces LFM2.5 | Done in open PR #32 | Host JVM test: 9/11 accepted on Hinglish/English vs 0 useful for LFM |
| Remove Hindi cleanup bypass; live cleanup off | Done in open PR #32 | Cleanup once after recording; mechanism kept and tested |
| Merge `main` (PR #31) into PR #32 | Done | Conflicts in SpeechModels.kt and docs resolved |
| Phone test of the PR #32 APK | Pending, user | Apex seconds after stop, Hinglish accuracy, cleanup quality/time, RAM |
| Merge PR #32 | Owner action pending | Hardikk or Chirag merges |
| Backtrack / Wispr-style corrections | Implemented on top of PR #32, not yet pushed to a PR | Deterministic cues (EN + Hinglish), restatements, "scratch that", conjunction guard; [docs/BACKTRACK.md](docs/BACKTRACK.md) |
| Backtrack follow-ups | Not started | Cue after a verb, names, "never mind"/"rehne do", undo cleanup after insertion |

## Previous documentation task (PR #31, merged)

The user's requirement: all agent handoffs, instructions, completed changes, planning and remaining work
must live in this GitHub repository. Documentation must stay synchronized immediately with each change.

| Work | Status | Result / next action |
| --- | --- | --- |
| Audit all tracked Markdown | Complete | 46 files inventoried; current, retired, provenance and preserved upstream roles recorded |
| Correct stale active instructions | Complete | Shared-agent README, cleanup status, Nemotron/Parakeet guides and retired source/provenance reconciled |
| Prepare handoff and operating instructions for PR #31 | Complete | HANDOFF.md, AGENT_INSTRUCTIONS.md and this plan included in the documentation change |
| Document reproducible setup and verification | Complete | docs/DEVELOPMENT.md and existing committed runtime probe/check guides |
| Require documentation with every change | Complete | Mandatory immediate all-Markdown review/affected-file updates in AGENTS.md |
| Validate links, inventory and consistency | Complete | 46-file coverage, first-party links, protected-byte checks and whitespace pass; four preserved upstream exceptions documented |

## Runtime work and acceptance

| Work | Status | Evidence / next action |
| --- | --- | --- |
| Simplify voice choices and UI | Merged in PR #30 | Both Parakeets, Nemotron, Moonshine Medium, Android recognition; LFM cleanup only |
| Checked Moonshine streaming / visible errors | Merged in PR #31 | 53 unit tests and actual Kotlin/JNI host probes passed on October 28 |
| Native Nemotron failure reasons | Merged in PR #31 | Both ABI libraries rebuilt; Automatic/Hindi/English produced host results |
| Merge PR #31 | Done | Merged as `9145b9dfc` |
| Reproduce Moonshine failure on the phone | Pending after installing the matching build | Capture the new visible error, model/language, APK version and exact steps |
| Reproduce Nemotron English-only report | Pending on phone | Host tests do not reproduce it; do not silently force English |
| Validate signed install and device behavior | Blocked locally / pending on phone | Shared signing key absent from this cloud environment |
| Remove Android provider beep | Platform limitation / unverified | No supported per-app mute API; no global-volume workaround is implemented |

## Decisions to retain

- Do not restore the small Whisper/Oriserve Swift models, Moonshine Tiny/Small, Handy, external language
  routing, IndicConformer, IndicXlit or ICU Romanization without a new product decision. Their Hindi was
  not good enough. Oriserve Apex (PR #32) is the new product decision for Hinglish.
- Preserve native script, dictation meaning, private drafts and existing selection. Never discard audio
  to test a different model; use the explicit saved-audio recovery path.
- Keep model rows concise. Only actionable error/progress text belongs in that flow.
- Cleanup stays optional and uses Qwen3 1.7B; short/simple phrases skip inference; Hindi is cleaned too.
- Backtrack is deterministic, not left to Qwen3 1.7B (it turned "Monday, Tuesday" into a list). Relative days
  collapse only with a cue ("kal parso" and "aaj kal" are idioms).
- Apex keeps the full 30 s encoder window: shorter `audio_ctx` windows made it loop on tokens.
- Do not describe host success as a phone fix, phone accuracy score or measured mobile latency.

Before implementation, update this file with scope, intended changes, dependencies and validation.
After each logical change, update status and the related handoff/changelog immediately, in the same commit.

## November 25 — recording wave and on-device ASR
Port the pinned ASCII renderer to the listening pill. Check the published Parakeet Unified and native Hindi model assets, integrate compatible downloads, then run the Android build and voice regressions. Record device measurements separately.

The listening renderer and three streaming choices are implemented. Verified model bytes, both sherpa ABIs, the ARM64 Needle build, compiled host decoding and 64 voice tests. Physical-device performance and interaction checks remain open.

Matched-clip host checks favor Akshar for Hindi speed and the existing 110M CTC model for English speed. Keep legacy choices ahead of Unified when auto-selecting an installed model. See docs/VOICE_MODELS.md for the timings and sample limitations.

## November 25 — yellow listening wave
Use the ALTER yellow accent for recording. Extend the displayed PCM range to quiet sounds, shorten the visual response and check that quiet, conversational and loud inputs occupy distinct heights.
Implemented and verified the four-level response, including a short syllable within a longer buffer. The new sensitivity applies to the visual meter. Speech detection continues using its existing thresholds.

## Gradient for the listening pill
Blend the bottom glyph row from muted grey into ALTER yellow over the visible wave height. Check quiet and loud levels in the compact pill and run the voice tests.

## November 27 — ASCII processing animation
Use the processing pill's existing radial timing to light and move ASCII symbols. Check the animated preview, the static reduced-motion frame and the voice build.

## Keyboard accent redesign

Build on the merged ASCII pill. Restyle the default key palette, shared settings sections and setup controls. Use yellow for compact activity cues. Check the Android build, voice tests, documentation links and inventory. Verify appearance on a phone separately.

[Draft PR #39](https://github.com/hardikk-gupta/alter-keyboard/pull/39). The arm64 debug build passed, all 66 voice tests passed, and apksigner verified the preview APK. The local preview uses a development key. No Android device was connected for visual acceptance.

## December 7 task: Nemotron Roman Hindi and spoken version numbers

Keep the selected speech engine and its native recognition, audio and raw draft. Add a final, offline formatting step for completed downloaded-engine dictation: transliterate only Nemotron's Devanagari text into readable Roman Hindi, then normalize clear spoken dot/point-separated numbers for all downloaded engines. Keep Android device recognition, other engines' scripts, and already completed drafts unchanged. Do not restore retired models or add services, dependencies, native libraries, or downloads.

Validate with JVM fixtures for mixed scripts, name/number forms, ordinary speech, protected literals and model scope; verify the capture/retry handoff and run Gradle checks here if the environment permits. Open a pull request without merging or shipping an APK.

## Experimental speech comparison
Retain Q4, pin Q6 from the same upstream revision and expose explicit Hindi and English ML Kit Basic choices on Android 12+. Reuse keyboard PCM for streaming and draft replay. Validate compilation and voice tests, then compare identical recordings on the phone.

## Keyboard settings and voice refresh
Port the reference settings typography, panel geometry, rows and controls from 3b2329c. Retire six recognizers and their APK runtimes, preserve TDT and old draft recovery, and pin smaller Qwen3 CPU cleanup. Check catalog, migrations, voice suite and ARM64 APK.

## Keyboard settings and voice refresh

The voice picker offers ML Kit Basic (English or Hindi), Android on-device speech, Nemotron Q4, Oriserve Hinglish Apex and Parakeet TDT FP16. Optional Qwen3 0.6B INT4 cleanup uses a 345 MB CPU download. Simple phrases use local rules. Model edits have a two-second coroutine budget with validated fallback and preserved tail text. Native setup or cancellation can extend elapsed time.

Settings use the reference device typography, 24dp smooth panels, inset dividers and rounded navigation glyphs. Removed Q6, Unified, CTC, Akshar, Shruti and Moonshine from selection. The new cleanup editor requires a fresh download and opt-in. Phone measurements remain pending.

The ARM64 debug build passed and 63 voice tests passed. Verified the full Qwen3 INT4 download against the pinned SHA-256 and checked the packaged catalog, native libraries, Markdown inventory and changed links. Physical-device appearance, cleanup quality and latency need phone testing.
