---
name: ci-improvement
description: Diagnose a failed GitHub Actions run of this game or change its workflows, build tiers, caches, toolchain or packaging. Gives the map of the workflows, how to try the plan of a build locally, the measured times and what must stay equal between the games of the engine.
---

# CI of the game

## The map

| File | What it does |
|---|---|
| `.github/workflows/build.yml` | The build: job `plan` chooses the tier, `engine` installs the pinned engine once per system, `desktop`, `android` and `web` build and test, `generators` checks the asset generators when the game has some, `required` is the one check that tells the tier passed |
| `.github/actions/setup-build/action.yml` | JDK, Maven cache (restored only; the `engine` job saves it), engine cache by `scripts/engine.env` and `scripts/install-engine.sh` |
| `scripts/build-tier.py`, `.github/long-build-paths.txt`, `.github/no-build-paths.txt` | The tier of a list of changed paths: `none` (documents only), `short`, `long` |
| `.github/workflows/docs-check.yml` | The check `docs`, on every pull request: `check-docs.py` and the rename test |
| `.github/workflows/merge-agent-pr.yml` | The merge of an agent pull request, by itself once `required` and `docs` pass, or started by an admin; it then starts the build and the docs check of main, the deletion of the merged branch, and the website and the presentation when the pull request changed them |
| `.github/workflows/delete-merged-branches.yml` | After each merge, once a day and by hand (`dry-run` only lists): deletes each branch whose latest commit is the head of a merged pull request of this repository, never a protected one nor one an open pull request uses |
| `.github/workflows/release-all.yml` | By hand: the package of every platform, each started on its system, in one artifact; the Android release signed with the secrets `KEYSTORE_B64`, `KEYSTORE_ALIAS` and `KEYSTORE_PASS` |
| `website.yml`, `benchmark.yml`, `mac-run.yml`, `claude-packet.yml`, `update-agent-branches.yml` | The site, and manual diagnostics |

Tiers: **none** when every changed path is in `no-build-paths.txt`; **short** (Linux, JDK 21: checkstyle, headless
tests, data checks, Android compilation, web page run in Chrome, Sonar) for every other pull request and for main after a merge; **long**
(adds JDK 25 on Linux, Windows, the screen test, Android lint, the emulator check and the packages) for a path of
`long-build-paths.txt`, the label `full-build`, a tag, a start by hand, and once a day when main changed more than
documents. macOS only by hand with the input `macos`.

## A failed run

- [ ] Find the job and the step: `gh api "repos/b3dgs/lionheart-remake/actions/runs/<id>/jobs?per_page=100" --jq '.jobs[] | select(.conclusion=="failure") | .name, (.steps[] | select(.conclusion=="failure") | .name)'`.
- [ ] Its log: `gh api repos/b3dgs/lionheart-remake/actions/jobs/<job id>/logs > <scratchpad>/job.log`, then grep
  `ERROR`, `FAIL`, `##[error]`. Never read the log whole.
- [ ] Not a defect of the code: a 429 of Maven Central or a runner lost in a setup step (run the failed jobs again
  once: `gh api -X POST repos/b3dgs/lionheart-remake/actions/runs/<id>/rerun-failed-jobs`); a macOS job without runner.
- [ ] Reproduce the step locally with the same JDK and the engine of `scripts/engine.env` before changing anything.
  A failure seen only on Windows or with JDK 25 is read from its log; say what could not be run here.

## A change

- [ ] Try the plan without a push: the script of the step `tier` of the job `plan` runs in a shell with
  `GITHUB_EVENT_NAME`, `BASE`, `GITHUB_SHA`, `LABELS='[]'`, `GITHUB_OUTPUT`, `GITHUB_STEP_SUMMARY` and
  `RUNNER_TEMP` set. A list of
  paths: `printf '%s\n' <paths> | python3 -I scripts/build-tier.py`.
- [ ] `python3 -I scripts/test_build_tier.py` and `python3 -I scripts/build-tier.py --check` (a pattern that matches
  no file fails). A path is added to `no-build-paths.txt` only when no build step, test or script reads it: grep the
  tests and the scripts for it first.
- [ ] Parse every workflow: `python3 -c "import yaml,glob; [yaml.safe_load(open(f)) for f in glob.glob('.github/workflows/*.yml')]"`.
  A value with `: ` in a `run:` line needs a block (`run: >-`).
- [ ] Actions are pinned to commits, the same ones as in the engine repository; permissions are read-only unless a
  job writes; `persist-credentials: false` on every checkout that does not push; a secret is given to the one step
  that reads it; every job has `timeout-minutes`.
- [ ] `required` needs every job and names each result: add a new job to its `needs`, its `env` and its checks.
- [ ] A change of `build.yml` or of the POMs makes a new Maven cache key; a change of `engine.env` or of
  `install-engine.sh` installs the engine again in every job that misses its cache (several minutes each).
- [ ] The workflows, the action, the tier script and the shared scripts come from the template; a game adds its own
  (a website, generators) and a shared one may differ there: compare before copying a change, and make it in the
  sibling game and in the template too, or say in the report that it waits there.
- [ ] Report the wall time and the job minutes before and after, from real runs
  (`gh api "repos/b3dgs/lionheart-remake/actions/runs?per_page=30"`), and the jobs that only the CI can prove.

## Measured

| Job | Time | Where it goes |
|---|---|---|
| `desktop (ubuntu-latest, 21)` | 13 minutes | the Maven step: 12 to 13 minutes, nearly all of it the tests of `game` |
| `desktop (ubuntu-latest, 25)` and `(windows-latest, 21)`, in the long build | 14 to 15 minutes each | the same step |
| `engine` | 1 to 2 minutes with its cache | 4 to 6 minutes when `scripts/engine.env` or `install-engine.sh` changed |
| `android` | 1 minute short, 3.5 minutes long | `assembleDebug lintDebug` 80 s, the emulator 90 s |
| The packaging steps of `desktop` and `android`, in the long build | 1.5 to 3 minutes each | `jpackage` from the JAR the job just built and tested, the bundle of the release |

The short build takes 12 to 15 minutes of wall time, the long one 15 to 19: the tests of `game` set both, so a
slow test costs every pull request. Refresh these with `gh api "repos/b3dgs/lionheart-remake/actions/workflows/build.yml/runs?branch=main&status=success&per_page=10"` and the jobs of a run; they are orders of magnitude, on the runners of GitHub.
