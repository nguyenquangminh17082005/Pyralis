# Spike trap S4 — packaged native verification

Date: 2026-12-04. Branch: `codex/spike-trap-animation`. Tested runtime commit: `16d0918` (S3). S4 adds evidence/harness/documentation only; no gameplay or asset fixes were needed. PR #34 remains outside this integration.

## Results

- Full suite: **184 tests, 0 failures, 0 errors, 0 skipped**. S4 Gradle reused the successful S3 test task because its inputs were unchanged; XML totals were checked again.
- `:lwjgl3:installDist` and `:lwjgl3:distZip`: successful.
- Freshly extracted ZIP: broad integration **INTEGRATION_NATIVE_PASS**, focused spike trap **SPIKE_NATIVE_PASS**; both processes exited successfully.
- Runtime Java 25.0.2; Intel HD Graphics 530; OpenGL 4.6.0 driver 30.0.101.1340. Desktop initially 1280x720, resize tested to 960x540. Actual audio output initialized **21 sounds**, not reloaded when switching rooms. This is output initialization/playback API evidence, not a human listening assessment.

ZIP: `lwjgl3/build/distributions/pyralis-0.1.0.zip`, **19,016,979 bytes**.

SHA256: `64FC42FF7BEE92F0846E037A0E63D35B9EC9CB3FD7840505182BF25564A47868`.

Requires Java 21+ on the receiving machine; no bundled JRE. This ZIP contains the tested S3 runtime/assets; the S4 report and evidence added afterward are in the repository rather than inside that ZIP.

## Native coverage

The broad harness (`tools/native/SpikeIntegrationSmoke.java`) uses the real game/screens and checks menu, fighter/mage basic attacks and skills, WASD, 30-frame pause, c2_r2 warning/active damage, trap close on clear, portal E input, shop UI, actual AI-caused defeat, grayscale failure UI and the Retry button. It loads/renders all 24 class-room combinations and verifies old sessions are disposed, pools empty, hazards closed and sound count stable. Bosses have no active traps.

The focused harness (`tools/native/SpikeNativeSmoke.java`) runs the packaged real c2_r2 TMX for both classes. It checks one-tile/s movement bounds/collision, locks after warning, pauses via Esc for 15 native frames in every phase, and runs three trap activations: walking escape with full hitbox, standing for exactly one accepted hit (fighter 13 / mage 12 HP), and dash iframe with no further hit. It resizes the window and disposes the old class room. No gameplay class is overridden or replaced.

Evidence under `docs/screenshots/spike-s4/`:

- `native-result.txt`, `spike-result.txt`, `graphics.txt`: final successful logs/device.
- `fighter-native.gif`, `mage-native.gif`: actual native captures, 111 frames each at one sample per six simulation ticks. Each covers more than two trap cycles including the entry countdown. GIF timing follows simulation samples and omits pause holds; it is not an FPS benchmark or an audio recording.
- Warning, raised-spike, resized mage and shop screenshots. The raised-spike capture was visually inspected to confirm sprite visibility, footprint and actor layering.

Raw captures/console logs, isolated saves, classes and unpacked ZIP from this run are in:

`build/spike-s4-456f2d8380ff4912a18f0b66471e8d44/`

Broad output: `output/`. Final focused output: `spike-final/`. Final focused save: `spike-final-save/`.

## Fixture and verification limits

Both harnesses use deterministic setup/actor positioning and jump directly to selected rooms. The broad clear fixture directly kills mobs to exercise clear/portal/shop; the separate defeat case uses real AI damage. The focused fixture parks real AI out of aggro range without disabling it, boosting stats or granting healing, so accepted hazard hits and walking can be checked independently. These are not full native campaign wins, difficulty approval or human acceptance.

Initial diagnostic attempts exposed harness issues (deferred screen initialization and reentrant render during resize); these were corrected in the final harness. Sandbox javac also reported AccessDenied while closing packaged JARs; compilation with normal host permissions succeeded. Final focused run used a fresh output/save directory and exited zero. No production fix was inferred from those harness/tool failures.

No controlled baseline/current frame-time comparison was measured. Capture I/O perturbs timing, so GIF throughput is not reported as game performance. Repeated disposal/load checks found no retained active projectiles or hazards; they are not a heap/GPU leak profiler result. A second machine and human audible mix/balance remain unchecked.

## Reproduce

Build with `./gradlew.bat -g ../.gradle-p2-a :core:test :lwjgl3:installDist :lwjgl3:distZip` (omit `-g` to use another machine's default cache). Extract ZIP into a fresh directory. Compile the external harnesses against that bundle's `lib/*` with javac `--release 21`, outputting classes outside the bundle. Stop on any compiler error.

Run each with a fresh output folder and a separate save folder:

```text
java --enable-native-access=ALL-UNNAMED -Dpyralis.assets=<bundle>/assets -Dpyralis.saveDir=<separate-save> -Dreview.output=<output> -cp "<harness-classes>;<bundle>/lib/*" SpikeIntegrationSmoke
java --enable-native-access=ALL-UNNAMED -Dpyralis.assets=<bundle>/assets -Dpyralis.saveDir=<another-save> -Dreview.output=<another-output> -cp "<harness-classes>;<bundle>/lib/*" SpikeNativeSmoke
```

Quote each full `-D` argument when a Windows path contains spaces. GIF encoder: `java -cp <harness-classes> SpikeClip <focused-output>` after compiling `tools/native/SpikeClip.java`. The harnesses use visible game windows and close themselves on completion.

## Human playtest remaining

Use the workspace launcher `../Pyralis-Review-2026-12-04/run-integration-review.bat` to run the current installDist with separate manual saves, or extract the ZIP and run `bin/pyralis-review.bat`. The normal launcher retains the real progression; the trap currently appears only in Chapter 2, Room 2.

Spend 5–10 minutes judging whether the holes/raised tips are readable while fighting, the .9-second warning is sufficient and one-tile/s pursuit feels fair. Listen for activation volume and repetitions. Check pause, movement near walls and Retry. Automated/native verification is complete; acceptance of feel and audible mix is pending this human step.

No push, PR creation or merge performed in S4.
