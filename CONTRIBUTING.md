# Contributing

Read [PORTING-PLAN.md](PORTING-PLAN.md) and [DESIGN.md](DESIGN.md) first. DESIGN.md is the upstream design, which the
backport aims for. It describes behavior that is not ported yet.

- The base is upstream commit `e76eeb9` (Cubism 0.5.2, Minecraft 26.3).
- Keep the upstream package and file layout, so that later upstream fixes are easy to copy over.
- A file is compiled only when `gradle/ported.txt` lists it. Add it there when you port it, and update its row in
  [PORTING.md](PORTING.md).
- Never leave the build broken. A phase is done when its checks in the plan pass.
- Add tests for the cube math and for behavior across seams.
