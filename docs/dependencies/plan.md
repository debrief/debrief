# Debrief / Debrief-Lite dependencies: baseline, then security patches

## Context
Debrief and Debrief-Lite are in the same repo (`debrief/debrief`; Lite is `org.mwc.debrief.lite`, built with Ant). The platform itself is up to date (Java 25, Tycho 5.0.4, Eclipse 2026-12). The libraries are not: 1,184 jars are committed to the repo, Maven doesn't manage them, and several have known CVE families. Nothing scans them. CodeQL is on `@v1`, there is no SBOM, and no test compares output against golden files.

**Status (21 November 2026): every phase is done.** The owner accepted D2, the last one, after a manual walkthrough on Windows, Linux and macOS.

The owner chose **baseline + security first**. The later work is gated: Gate A → Phase B (move jars to Maven) → Phase C (automated update PRs) → Gate D → Phase D1 (GeoTools) and D2 (Lite UI libraries). D3 (Jackson 1 and the old Postgres drivers) can start after Gate A, and E (test tooling) after Phase B. Each phase gets its own spec and PRs.

The work goes in `debrief/debrief` (branch from `develop`, PRs to `develop`).

## Findings that shape the plan
- Lite takes **every** jar in `cmap.legacy`, `cmap.legacy/libs`, `debrief.legacy`, `debrief.legacy/libs`, `cmap.jfreechart` and `cmap.geotools` (`org.mwc.debrief.legacy/build.xml:65-70`, `org.mwc.debrief.lite/build.xml:69-77,120-129,~212`). So it ships two versions of POI (3.14 and 4.1.2), xmlbeans (2.6 and 3.1) and jackson-core (2.9.9 and 2.11.2). The RCP build uses only the MANIFEST copies.
- **Lite's runtime classpath was a hand-written list** (`org.mwc.debrief.lite/conf/manifest.txt`), not the jars it ships. Found in PR 2: Lite actually ran POI 3.14 and xmlbeans 2.6, couldn't load Jackson 2 databind or commons-compress, and listed 20 jars that didn't exist. PR 2 generates the `Class-Path` from the shipped jars.
- **Not referenced by the RCP build:** `debrief.legacy/libs/poi-*-3.14*`, `xmlbeans-2.6.0` (`.classpath` only), and `asset.comms/libs/RestLet/lib/*xstream*` (that module isn't an OSGi bundle).
- **No source imports:** `commons-text-1.6`, `hsqldb-2.2.8` and `jackson-core-2.9.9`, all in `cmap.geotools`. GeoTools 21.2 probably needs them at runtime; `hsqldb` almost certainly, for `gt-epsg-hsql`.
- **Where each library is used, and whether a test covers it:**

  | Library | Used in | Tested? |
  |---|---|---|
  | XStream | `cmap.xyplot/.../XYPlotView.java:1112,1256` | No |
  | POI | `cmap.legacy/.../Word/NarrativeWriter.java` (untested); `debrief.legacy/.../Word/Import*` | Word import tested |
  | Jackson 2 | `debrief.legacy/.../GeoPDF/*` | Yes |
  | jsoup | `debrief.legacy/.../powerPoint/*` | Yes |
  | commons-compress | `debrief.legacy/.../csv_gz/Import_CSV_GZ.java` | Yes |
  | sqlite-jdbc | `pepys/.../SqliteDatabaseConnection.java` | Pepys tests, skipped on macOS |
  | postgresql 42.2.11 | `pepys/.../PostgresDatabaseConnection.java` | No |
  | postgresql 8.3 | `asset.legacy`, `gnd.demonstrator` | No |
  | Jackson 1.9.4 (codehaus) | imports in `cmap.legacy` and `asset.legacy` (GNDManager's went with the module) | — |

- **Changing a jar in a bundle means editing 4–5 places** in step: the jar itself, `MANIFEST.MF` `Bundle-ClassPath`, `Export-Package` where packages are listed (`cmap.legacy` exports 163 POI packages; `cmap.core` exports 16 XStream ones), `build.properties`, and `.classpath`. Lite picks jars up by folder glob, and since PR 2 its `Class-Path` is generated from the same set, so it follows automatically.

## PR 1 — Baseline (one library change: XStream)

The new XY-plot test showed that XStream 1.4.12 can't create an `XStream` on Java 21, so saving and restoring XY plots was already broken. The owner chose to move the XStream bump (PR 3 item 1) into PR 1. See [the baseline](baseline-2026-11.md) for this and the scan's other findings.

1. **Scan workflow** `.github/workflows/dependency-scan.yml`, on PRs to `develop`, weekly, and on manual dispatch.
   - Syft builds a CycloneDX SBOM from the committed jars (it reads `META-INF/maven` inside each jar), excluding `org.mwc.debrief.ui_test/rcptt-runner/**` and `contribs/**`. Those are reported separately.
   - Grype scans the SBOM. The SBOM and report are uploaded as artefacts.
   - **Report-only at first.** Severity gating is turned on in PR 3+.
2. **Pin the scanner** with a scanner config file in `.github/` (Grype's ignore list, with reasons). An exception has to be justified in writing.
3. **Golden-file tests** for the paths the upgrades will touch, in the existing tests where possible.
   - **Lite headless:** extend `org.mwc.debrief.lite/src/test/java/org/mwc/debrief/lite/headless/FileRoundTripTest.java` to compare the saved DPF from `sample.dpf` and `boat1.rep` with committed golden files. Volatile fields such as timestamps are masked; `HeadlessFixture.SAMPLE_DATA` is reused.
   - **RCP side**, in `org.mwc.debrief.test2` / nested `testMe` classes:
     - GeoJSON output from `GenerateGeoJSON` (sample.dpf) against a golden file, as canonical JSON.
     - `NarrativeWriter.TestMe` already writes a .docx and reads it back with POI, but it wasn't in `AllTests`, so it never ran. Register it.
     - A **new** XYPlotView state round-trip that serialises through XStream and back. If the view can't be built headless, extract the XStream call into a testable helper.
     - Word import, already covered by `TestImportWord`.
     - Pepys sqlite queries, already covered.
   - **Golden files** go in `org.mwc.debrief.legacy/test_data/golden/` and are regenerated with a documented system property.
4. **Baseline record:** `docs/dependencies/baseline-2026-11.md` lists every jar with its version, path and the bundles that use it, the CVE counts by severity, the duplicates and the apparently unused jars.
5. **Dependabot** `.github/dependabot.yml`, for `github-actions` only. It also fixes `codeql-action@v1`, `checkout@v2` and `GabrielBB/xvfb-action@v1`.
6. **Spec:** `specs/002-dependency-security/spec.md` (Spec Kit, per repo convention), covering PRs 1–5 and their acceptance criteria.

## PR 2 — Remove duplicates and unused jars
- Delete `debrief.legacy/libs/poi-*-3.14*` and `xmlbeans-2.6.0`, and update `.classpath`. Lite then uses POI 4.1.2 and xmlbeans 3.1.0, the same versions as the RCP build.
- Delete `asset.comms/libs/RestLet/lib/{com.thoughtworks.xstream,org.restlet.ext.xstream}.jar` and update `.classpath`.
- ~~Remove `commons-text-1.6` and `jackson-core-2.9.9` from `cmap.geotools`~~ **Kept.** They are real runtime dependencies of GeoTools 21.2: `gt-main`'s `StaticGeometry` filter functions use commons-text, and `JsonPointerFunction` uses jackson-core. GeoTools loads both as plugins, and every main `gt-*` jar names them in its own `Class-Path`. They get bumped in PR 3+ instead.
- **Generate Lite's `Class-Path`** from the jars it ships (`lite.runtime.libraries` in `org.mwc.debrief.lite/build.xml`), replacing the hand-written list. Lite then also loads the jars it shipped but never loaded (Jackson 2, commons-compress, the rest of GeoTools and others). Lite left out `jackson-core-2.9.9` until the Jackson alignment: the GeoTools jars' own `Class-Path` put it ahead of 2.11.2, which broke `jackson-databind` 2.11.2 (`NoSuchMethodError`).
- Fix the GNDManager `.classpath`/MANIFEST mismatch.

## PR 3+ — Security bumps, one library per PR, ordered by exposure
Versions are set at implementation time from Maven Central (latest stable); the ones below are expected targets.

| Order | Library | Expected target | Notes |
|---|---|---|---|
| 1 | XStream (`cmap.core`) | 1.4.21 | **Done in PR 1.** The package list is unchanged; the allow-list is in `XYPlotStateXml`. |
| 2 | postgresql (`pepys`) | — | **Removed instead** (owner's decision): Debrief no longer connects to Postgres. Pepys reads SQLite only; the ASSET record-to-database observer and the GND demonstrator are gone, with all four Postgres/PostGIS drivers. |
| 3 | sqlite-jdbc (`pepys`) | — | **Removed with the Pepys plugin** (owner's decision: the Pepys database is retired). That takes sqlite-jdbc, c3p0, mchange-commons and the Windows SpatiaLite DLLs (SQLite 3.31.1, zlib 1.2.8) with it. |
| 4 | Jackson 2 (`debrief.legacy`, `geotools`) | 2.22.4 (annotations 2.22) | **Done.** One version in both bundles. 2.23.0 was 4 days old, so the latest 2.22 patch was used. `cmap.geotools` exports `core.exc` as well. Lite's jackson-core exclusion is gone. |
| 5 | jsoup (`debrief.legacy`) | 1.23.2 | **Done.** 1.24.1 was 10 days old. The PowerPoint golden test caught a change: jsoup now lower-cases attribute names set on detached elements (`nodeType` became `nodetype`), so `PlotTracks` sets attributes with `attributes().put`, which keeps case. |
| 6 | commons-compress (`cmap.legacy`) | 1.28.0 | **Done.** POI 4.1.2 needs it at runtime (Debrief itself only uses `GzipUtils` in tests). 1.28.0 needs commons-io and commons-lang3, so one copy of each now sits beside it in `cmap.legacy`, which every bundle that used them already requires: commons-io 2.22.0 replaces 2.6 (`debrief.legacy`, `geotools`), 2.1 (`media`) and a missing 2.3 entry (`cmap.core`); commons-lang3 3.21.0 replaces 3.8.1 (`geotools`). 3.22.0 was 5 days old. commons-codec, an optional import of commons-compress, is not added. |
| 7 | POI + xmlbeans (`cmap.legacy`) | 5.5.1 / 5.3.0 | **Done.** The owner chose the last 5.x over POI 6.0.0. `poi-ooxml-schemas` became `poi-ooxml-lite`. Its other dependencies are at the versions POI declares: commons-math3 3.6.1, commons-collections4 4.5.0, and new jars commons-codec 1.20.0, log4j-api 2.26.1 (2.24.3, which POI declares, has GHSA-qv9r-c865-cp47), SparseBitSet 1.3 and curvesapi 1.08. commons-io and commons-compress stay at the newer 2.22.0 and 1.28.0. No log4j implementation is shipped: `cmap.legacy/src/log4j2.component.properties` selects the API's simple provider, so POI's errors go to stderr without a "could not find a logging provider" warning. |
| 8 | commons-text, hsqldb (`geotools`) | 1.15.0 / 2.7.4 | **Done.** Both were kept for GeoTools 21.2. Every commons-text and hsqldb class and method that its jars call exists in the new versions. GeoTools ships the EPSG database prebuilt and read-only in HSQLDB 2.2.8 format: 2.7.4 reads it as is, and `CRS.decode` gives the same results for WGS84, British National Grid, UTM 30N and NAD27. commons-text 1.15 takes commons-lang3 from `cmap.legacy` (3.21.0). |
| 9 | h2 (`geotools`) | — | **Removed instead.** Nothing used it: `h2-1.4.200`, `gt-jdbc-h2` and `gt-jdbc` (also Critical) went from `cmap.geotools`, and the unused `gt-jdbc-spatialite-20.5` from Pepys. |
| 10 | logback (`cmap.media`) | — | **Removed.** It was only Xuggler's SLF4J binding. It was first replaced by slf4j 1.7.36, then removed with Xuggler and video playback (#5251, CR-020). |
| 11 | Pepys native SQLite and zlib DLLs; c3p0, mchange-commons | — | **Removed with the Pepys plugin** (see item 3). |
| 12 | zip4j, guava | — / 33.7.2-jre | **Done.** zip4j was only used to zip the PowerPoint export, so `PackPresentation` now uses `java.util.zip` (writing `[Content_Types].xml` first) and the jar is gone. guava 27.0 → 33.7.2-jre and failureaccess 1.0 → 1.0.3 in `cmap.geotools` (33.8.0 was 11 days old); every guava class and method GeoTools 21.2 calls exists in 33.7.2. The unbuilt `org.mwc.debrief.GNDManager` module, with guava 14-rc1, is deleted (owner's decision). commons-io was done with item 6. |
| — | Jackson 1.9.4 (codehaus) | — | **Removed** (Phase D3, done early): the code moved to Jackson 2. |

**Each PR:** update the jar, MANIFEST, `Export-Package`, `build.properties` and `.classpath`; then rescan, and the CVE count for that library must fall to zero (or each remaining CVE is excepted with a reason). The scan gate (fail on new High/Critical) is switched on once the first bump lands.

**Native libraries.** ~~`debrief.legacy/src/native/windows` is a bundled GDAL and MapServer toolchain~~ **Done:** GeoPDF export now writes the PDF in Java (PDFBox, `GeoPdfWriter`) and reprojects background charts with GeoTools, so the 95 MB GDAL/MapServer bundle (with OpenSSL 1.1, libcurl, libpq, libxml2 and zlib) is removed, from Lite too. Charts on NAD27-style datums may sit up to the EPSG transformation's stated accuracy (about 10 m) from where GDAL's grid-based shift put them.

**Tidy after the November rescan.** The rescan after item 8 left 1 Critical, 6 High, 5 Medium and 1 Low (from 15 / 120 / 79 / 15). This tidy removes everything except Jackson 1 and build or test tooling:
- `org.mwc.asset.comms` deleted (owner's decision). It was in no pom, had no manifest, and carried jettison 1.2 (4 High, 1 Medium), RestLet, Smack and a committed `bin/`.
- `asset.NetCore/libs/kryonet-1.04` deleted: an unused copy of the kryonet distribution, shipped in the bundle through `bin.includes`. The bundle's own kryo, minlog, asm and reflectasm jars stay.
- `asset.legacy/libs/xercesImpl-2.7.1.jar` (no imports) and the stale `debrief.lite/1.5/lib/debrief-lite.jar` deleted.
- junit 4.12 → 4.13.2 and hamcrest-core 1.2 → 1.3 in `cmap.legacy/libs` (Lite ships that folder); xmlunit-core 2.6.0 → 2.14.0.
- `actions/download-artifact` pinned to v4.3.0: the floating `v4` tag read as older than the 4.1.3 fix.
- Kept: jsch (the old release Ant scripts use it for `scp`).

**Medium clean-up (owner's decisions).** The last four findings were all unshipped tooling, now removed: `debrief.build/cleanup.xml` and its checkstyle 5.6 setup (CodeFactor lints PRs); the help FTP upload to debrief.info (`docbook_to_internet`, `upload_help.sh`) with both commons-net jars, and Lite's unused commons-net 1.4.1 Ant dependency; and the Eclipse-only `org.mwc.debrief.test` project with its junit 4.11 (`debrief.test2` is the suite). The scan now reports no vulnerabilities in the scanned tree.

## Verification for every PR
1. `mvn clean verify -U -B -fae` under xvfb with JDK 21. If the container can't reach `download.eclipse.org`, CI is the verifier, and that is stated in the PR.
2. The `lite-ui-tests` job passes (`-DliteUiTests=true`).
3. The golden-file tests pass unchanged. Any regeneration has to be explained in the PR.
4. The scan artefact shows the target CVEs gone and no new High/Critical findings.
5. Smoke test from the CI artefacts: start the product on Linux under xvfb with a screenshot. Open `sample.dpf` and export a narrative to Word. On Windows, a manual check by the owner, listed in the PR. macOS is checked only as a developer convenience (no Debrief user runs it); problems found there are fixed as they arise.
6. Lite: run `dist/debrief-lite-<version>.zip`, open a REP file, step time.

## Gate A: before any restructuring
**Passed** (owner, 18 November 2026). It was waived earlier to start Phase B; the owner has since run the manual smoke test on Windows on a `develop` build and declared the gate passed. The smoke test found three problems, fixed in debrief/debrief#5335: the Time Controller's time display lost its black background, Debrief could open with the plot inactive (leaving the Time Controller, Track Tote and Outline blank), and the Gate A wording still asked for macOS (the owner dropped it, November 2026: no Debrief user runs it).

All of the following hold:
- PRs 1–3+ are merged.
- No High or Critical CVE is open without a written exception.
- Golden-file and Lite UI tests pass on `develop` for 2 consecutive weeks of scheduled runs.
- The owner has done the manual smoke test on Windows on a `develop` build. macOS is not part of the gate: no Debrief user runs it, and the owner fixes anything found there downstream.

## Phase B: move jars to Maven (done)
**Done** for the four planned plugins (debrief/debrief#5302–#5304). The owner waived Gate A and chose a different mechanism from the one first planned. The full detail is in [maven-jars.md](maven-jars.md).

- **How.** A build-only module, `org.mwc.debrief.thirdparty`, is first in the reactor.
  - Its `pom.xml` lists each jar as a Maven dependency, with transitive dependencies excluded.
  - `maven-dependency-plugin:copy` puts each jar in its plugin folder under a fixed, version-free name such as `pdfbox.jar`. The copied jars are git-ignored.
  - `Bundle-ClassPath`, `build.properties`, `.classpath`, the Ant compiles and Lite's folder globs all work unchanged. A version bump edits only that pom.
- **Why not the original plan.** The original plan used a `<location type="Maven">` in the target platform, with `Import-Package`. That would have needed a second mechanism for the Ant-built inner jars and for Lite's classpath.
- **Trade-off.** After a fresh clone, or before building one plugin on its own, run `mvn -pl org.mwc.debrief.thirdparty generate-resources`. `CLAUDE.md` says so.
- **Moved.** 34 jars across four plugins:

  | Plugin | Jars moved |
  |---|---|
  | `debrief.legacy` | 9 |
  | `cmap.legacy` | 21 |
  | `cmap.core` | 2 |
  | `cmap.jfreechart` | 2 |

  Each committed copy was byte-identical to Maven Central's, with three exceptions:
  - `January.jar` had the same classes as Eclipse January 2.0.2.
  - JFreeChart 1.0.19 was Central's build plus three unused demo classes.
  - The mismatched slf4j pair became a matched 1.7.36 pair.
- **Kept in the repo.** Jars with no matching artifact on Central stay committed. [maven-jars.md](maven-jars.md) lists each one with its reason: nanoxml, openmap, vrml97, flanagan, javalite-common, JAI, imageio-ext, WMFWriter, the Nebula formattedtext widget, and JFreeChart's swt and experimental jars.
- **Not moved.** `cmap.geotools` waits for the GeoTools upgrade (Phase D1).
- **Checks, run on every PR.**
  - The full build with tests passed.
  - Each RCP bundle holds every jar on its `Bundle-ClassPath`.
  - The sorted class list of the Lite dist zip was compared before and after. It differed only by the version changes listed above.
- **Scan coverage.** The jars are no longer committed, but Syft reads their versions from the module's `pom.xml`, so the dependency scan still covers them.

## Phase C: automated updates (after Phase B)
**Done** (owner's decision: Dependabot). `.github/dependabot.yml` watches `org.mwc.debrief.thirdparty/pom.xml` monthly (weekly until Dec 2026; the monthly batch policy is in [SECURITY.md](../../SECURITY.md)). Minor and patch bumps come grouped in one PR; each major bump gets its own PR. No PR is merged automatically. The weekly scan raises an issue for each new finding, and a weekly workflow opens a PR when a new Eclipse release goes GA.

- **Target platform. Done.** The target has no Maven locations, only one pinned simultaneous-release build, so `tycho-version-bump-plugin:update-target` has nothing to bump. Instead `.github/workflows/eclipse-target-bump.yml` runs weekly: `.github/scripts/eclipse_target.py` reads EPP's `release.xml` for the newest GA release and that release's newest build, and if it differs, the workflow opens a PR to `develop` that updates `eclipse-latest.target`, `.tpd` and `CLAUDE.md`, then starts CI on the branch. It needs "Allow GitHub Actions to create and approve pull requests" in the repository settings.
- **Dependabot**, not Renovate (owner's decision). It watches the GitHub Actions and `org.mwc.debrief.thirdparty/pom.xml`.
- **Every bot PR** runs the full CI: build, Lite UI tests, golden files and scan. The target-platform PR gets the build only, which the bump workflow starts itself; the scan does not cover the target platform.
- **No auto-merge.** We revisit this at Gate D.
- **New CVEs. Done.** The weekly (and manual) run of `dependency-scan.yml` opens one issue per vulnerability and package in the shipped products, labelled `dependency-vulnerability` (`.github/scripts/scan_issues.py`). A finding with an open issue is not raised again; at most 20 new issues per run. Pull request runs only report. To accept a finding instead of fixing it, add an ignore rule to `.github/grype.yaml` naming the issue, then close it. A Critical finding also gets the `critical` label, for the owner's decision (see [SECURITY.md](../../SECURITY.md)).

## Gate D: before the major migrations (passed)
- Phase B is complete.
- Golden-file coverage now includes **screenshot diffs of map rendering**. It renders a fixed set of plots and a shapefile at fixed sizes, headless, and compares against references with a per-pixel tolerance. **Done:** `MapRenderingTest` in Lite's headless tests (see `org.mwc.debrief.legacy/test_data/golden/README.md`).
- At least 4 bot update PRs have merged cleanly. **Met:** the GitHub Actions groups #5287, #5330 and #5334, and the third-party jars group #5318.

## Phase D1: GeoTools 21.2 → 35.2 (done)
- **Replace `gt-swt-23-SNAPSHOT`. Done** (PR A). Debrief used one method of it, `Utils.createStyle`; `ShapeFileStyles` in `cmap.geotools` replaces it.
- **Fetch with Maven. Done** (PR B). `org.mwc.cmap.geotools.libs` fetches GeoTools 35.2 and its dependencies from repo.osgeo.org; the 92 committed jars are gone. The manifest is generated (see [maven-jars.md](maven-jars.md)). Dependabot watches the module.
- **API change. Done** (PR B). `org.opengis` → `org.geotools.api` and JAI → Eclipse ImageN, by class name; `DirectPosition2D` → `Position2D`; `Envelope2D`, which GeoTools removed, → `ReferencedEnvelope` or `Rectangle2D`.
- ~~**Align** `gt-jdbc-spatialite`~~: removed earlier with Pepys.
- **Drop the GeoTools pins. Done.** commons-text and hsqldb now come at the versions GeoTools 35.2 asks for.
- **Found on the way:** Debrief's GPX and DIS code used JAXB 2, which only the GeoTools 21 jars supplied. **Moved. Done:** `org.mwc.debrief.thirdparty` fetches the API (jaxb-api 2.3.1) into `org.mwc.debrief.core`; its GPX code uses EclipseLink MOXy as the provider, so the reference implementation (jaxb-impl) is not shipped, which exports `javax.xml.bind` for the DIS plugin and takes `javax.activation` from the target platform (`jakarta.activation-api` 1.2.x, which still exports that package). Lite and the GeoTools bundle no longer carry it.
- **Acceptance:** the screenshot diffs (Lite's `MapRenderingTest` and Debrief NG's `MapScreenshotTest`) are within tolerance; coordinates are within 1 m when projected and transformed back on the sample plots; and the full verification list passes. The coordinate check is ready: `ProjectionAccuracyTest` in Lite's headless tests (round trip within 1 m, agreement with an independent EPSG:3395 formula within 1 m, and a screen round trip within one pixel, for every fix in `sample.dpf`, `boat1.rep` and `uk_track.rep`).

## Phase D2: Lite UI libraries (done)
- **Radiance** 3.0.0 → 9.0.0. **Done** (PR 2). `org.mwc.debrief.thirdparty` fetches the five modules (`radiance.version`) and `ephemeral-chroma-java` from Central into Lite; the committed 3.0.0 jars are gone. flamingo → component, substance → theming, trident → animation, neon → common: packages renamed by class name, plus these API changes:
  - icons: `ResizableIcon` → `RadianceIcon`, which now recolours icons through `setColorFilter`. `ScaledImageIcon` implements it, and the icon factory gives each button state its own icon copy, which Radiance 9 resizes and recolours separately.
  - disabled icons: Radiance 9 greys them much darker than Radiance 3 did, so that disabled buttons looked enabled. `MenuUtils.buttonPresentation()` and `ICON_FILTERS` make them follow the disabled text colour (light grey), as before.
  - the Save button: Radiance 9 runs a button's action when its text is clicked; Radiance 3 opened its popup. Save keeps the popup (`TextClick.POPUP`).
  - smaller moves: `AbstractCommandButton` → `JCommandButton`; tooltips, text and icons set on the `Command`; `addTaskbarCommand` takes a projection; popup panels take a `MenuPopupPanelLayoutSpec`; the unused `PopupPanelCallback` parameter is gone.
- **swingx** 1.6.6-SNAPSHOT: **removed** (owner's choice). Lite used five classes, all in its collapsible side panels: `JXPanel` is now `JPanel`, `VerticalLayout`/`HorizontalLayout` a small `StackLayout`, `GraphicsUtilities` a JDK translucent image, and `JXLabel`'s rotated text a new `RotatedLabel`. The `@JavaBean` annotation (and its annotation processor) went with them.
- **Acceptance: passed** (owner, 21 November 2026). Lite UI tests pass and screenshot diffs of the Lite main window are within tolerance. The owner did the manual walkthrough on all three operating systems, following [debrief-lite-smoke-checklist.md](../testing/debrief-lite-smoke-checklist.md). It found one regression, fixed in debrief/debrief#5345: under Radiance 9 the Outline's rows and toolbar were grey, unlike the empty space below them. The window screenshots are ready: `TestMainWindowScreenshots` in the Lite UI tests (startup, each ribbon tab, and a loaded plot).

## Phase D3: Jackson 1 and the old Postgres drivers (after Gate A; can run in parallel with B)
- **Jackson 1 → Jackson 2. Done.** The GND JSON code (`cmap.legacy`: `GDataset`, `GPackage`, `GNDDocHandler`, `GNDStore`) and the ASSET cloud observers now use Jackson 2, with no deprecated calls. The Jackson 2 jars (2.22.4) moved down from `debrief.legacy` to `cmap.legacy`, which exports them to every layer; `cmap.geotools` drops its duplicate jackson-core. Golden tests in `GNDDocHandler.TestJSON` pin the track and narrative JSON to the exact strings Jackson 1 wrote, and two new tests cover the reader (`GNDDocument`, `GDataset`), which had none. All four 1.9.4 jars are deleted.
- **Postgres 8.3.** Done early, with the Pepys driver: all PostgreSQL support was removed (see PR 3+ item 2).

## Phase E: test tooling (after Phase B)
**Decided** (owner, November 2026; options and stages in [phase-e-options.md](phase-e-options.md)): retire the RCPTT runner, keep its scripts as a manual checklist, and add a new small RCP UI suite before Phase D1 (done: seven SWTBot scenarios in `org.mwc.debrief.ui.test`, see [rcp-ui-suite-plan.md](../testing/rcp-ui-suite-plan.md); its map screenshot is a D1 acceptance check); migrate fully to JUnit 6 (done, in one PR: tests moved out of production code into each plugin's `test/` folder, converted to Jupiter, run by Surefire and Lite's `<junitlauncher>`; JUnit 4 and hamcrest removed everywhere); delete jmock and mockito-all (done). The two lines below are the original plan, kept for history.

- **JUnit 4.12 → JUnit 5** with the vintage engine. Tycho Surefire supports it, and the existing tests run unchanged.
- **RCPTT runner 2.5.0** (about 600 committed jars): replace it with the current RCPTT Maven plugin, or retire it in favour of the screenshot and headless tests. **The owner decides at Gate D.**
