# Status
0.1: Android scaffold and real IPP Get-Printer-Attributes connectivity probe via manual URI. Not a printing app yet. Build and physical printer tests pending.
Next: DNS-SD discovery, parse printer attributes, validate formats and custom F4 media-col, implement direct Print-Job with supported formats, PDF/image rendering and preview. Never claim physical print success based on build alone.

Added DNS-SD discovery for first _ipp._tcp printer, with manual URI fallback. Build and hardware discovery pending. Maintenance target: investigate HP-specific supported cleaning/alignment commands; no unverified commands or dummy controls.

Added IPP attribute parsing and scrollable capability report (formats, named media, media types, color, quality, operations and state). Nested media-col collections are not yet interpreted; custom F4 and Print-Job remain pending. Build and physical tests pending.

Direct Print-Job implemented for native PDF/JPEG with strict attribute fidelity, A4/F4/Legal/4R selection and confirmation. F4 uses custom keyword only; media-col and raster fallback still pending. Printer may reject unsupported formats/media or chunked HTTP. No physical validation yet. Custom launcher icon registered.

F4 now encoded using IPP media-col with 21000 x 33000 hundredths mm. Added optional quality, color, media type and copies. Fixed fidelity attribute name length. Strict fidelity remains; actual device support and build pending. Next: preview, raster fallback, supported-option filtering and maintenance investigation.

Added bounded JPEG preview (Android 9+) and first-page PDF preview with page count. Preview is content-only, not exact print layout; all PDF pages still sent. Build and hardware validation pending.

Added symmetric media-col margins (0/3/5/10 mm) and print-scaling fit/fill/none, default omitted. Backward-compatible method overload avoids transient compile mismatch. Device may reject unsupported settings; preview remains content-only. Build and hardware validation pending.

Added PDF single page or contiguous page range via IPP page-ranges. Requires printer support; bounds against actual PDF page count and preview navigation pending. Build and hardware tests pending.

PDF preview now navigates pages and starts at selected range; actual page count checked before submitting job. Build/device tests pending. Next prioritize real print compatibility and maintenance before editor expansion.

Added fresh printer format preflight before Print-Job; rejects explicitly unsupported MIME types. Raster conversion fallback and HP maintenance commands still pending. No physical verification.

JPEG-to-PDF fallback implemented for printers advertising PDF but not JPEG, with fit/fill and selected paper. Default margin 5 mm; decode sample size 2; original-size fallback not supported. Temporary PDF deleted after send. PDF-to-raster and physical validation pending.

2026-11-26: JPEG fallback now uses adaptive bounded decoding (12 MP / 4200 px), explicit PdfDocument cleanup, and Android 9+ ImageDecoder. IPP job upload uses fixed Content-Length with private disk spool (c209d63). Added advertised PWG raster color types and resolution attributes, printer default/supported resolutions, and decoding of IPP resolution and boolean values (4cc8efc). Previous commit workflow lookup and combined status returned empty; no build or physical test verified. Next: implement bounded PWG raster encoding with supported color/resolution and PDF page rendering, then verify via fixtures and CI; maintenance commands remain unverified.

Implemented experimental PDF-to-PWG Raster fallback for explicitly advertised 300 dpi srgb_8, default margins, fit/default scaling and non-monochrome. Selected pages rendered individually; temporary files removed. Requires independent raster decoder fixture validation, build and physical test before release. Other modes deliberately rejected rather than silently changed.

User reported green build for previous raster stage. Added explicit monochrome sgray_8 encoding and advertised square 300/200/150 dpi selection. New build and independent raster validation pending; physical printing unverified. Next validate raster headers and row encoding with independent fixtures.

User reported green for grayscale/resolution stage. Added repeated-pixel run encoding for PWG rows, preserving literal runs and single pixels. Intended to reduce spool size on blank/text pages. Independent decoder fixtures and new CI build remain pending; no physical test claimed.

Added Java row encoder round-trip fixtures driven by Python and CI gate before APK build. Covers RGB/grayscale, repeated and literal pixels, boundary lengths and deterministic random data. CI result pending; header validation and physical test remain open.

Extracted PWG header generation and extended CI fixtures to verify header signature, dimensions, resolution, color layout and page count across A4/F4/Legal/4R. Tests are structural, not independent standards certification. CI and physical test pending.

Added JPEG 90-degree rotation in preview and actual print payload on Android 9+, bounded decode and JPEG quality 95. Unedited JPEG and PDF paths unchanged. Preview view rotation may clip in constrained layout; next improve fit and add crop. CI and device testing pending.

Added shared bitmap rotation and center crop ratios for preview and actual JPEG payload, with FIT_CENTER preview rather than rotating the view. Crop is centered, not freehand; ratios are not physical print sizes. CI/device testing pending. Next physical photo layout.

Added single passport photo PDF layout (20x30, 30x40, 40x60 mm) top-left, minimum 5 mm inset, forced no scaling. Requires printer native PDF and no-scaling support; raster fallback intentionally rejects none. Preview shows crop only, not full sheet. Physical dimensions and CI pending verification; next sheet preview and repeat layout.

Added repeated same-photo layout 1–20 copies per sheet, configurable gap 0/2/3/5/10 mm, shared physical cell geometry for PDF and sheet preview, overflow rejection and scrollable editor. Invalid layout clears preview and print reports maximum. Native PDF/no scaling still required; CI and physical size verification pending. Multi-image collage not yet implemented.

Added live sheet layout summary and visible overflow error; print confirmation now validates layout before dismissal and retains editor on invalid count. Recycles temporary edited bitmap on invalid layout. CI status not available through PR-only workflow lookup; physical test pending.

Added horizontal and vertical crop anchor sliders (0–100%, centered default) shared by JPEG and passport PDF preview/print. Fixed aspect presets remain; freeform rectangle not implemented. CI and device tests pending.

Corrected compile-time parameter mismatch introduced by crop anchor change: passportCells remains five arguments; passportInput accepts both crop anchors and forwards them to photoInput. Reviewed call sites. Combined CI status returned no checks; build and physical tests remain unverified. Next add regression coverage for layout/crop geometry before further features.

Added CI regression fixtures extracting actual passport layout methods, checking 240 combinations of paper, size, gap and margin, physical dimensions, spacing and overflow rejection. Fixtures not executed in this session; CI and hardware unverified. Crop geometry tests still pending.

Extracted production cropBounds and added 1575 CI fixture combinations covering tiny, portrait, landscape, square images, all ratios and anchors. Bitmap rotation itself not tested by JVM fixtures. Combined status for previous commit checked; no physical test or CI success claimed. Next collage or printer compatibility.

Added experimental actual-size PDF-to-PWG raster conversion using dpi/72 transform, top-left origin and paper dimension guard allowing only PDF point rounding tolerance. Default printer margins required; forwards strict print-scaling=none, so unsupported printers may reject. Prior combined status empty; CI and physical size unverified. Next verify raster and printer capabilities.

Added JPEG-to-PWG raster fallback via bounded photo PDF intermediate, preserving fit/fill with default margin, actual-size raster transform, strict no-scaling submission and temporary file cleanup. Native JPEG/PDF preferred. Explicit margin and JPEG original-size not supported on this fallback. Prior combined status empty; CI and physical printer verification pending. Next capability validation and collage.

Added preflight checks for explicitly advertised color mode, media type, print quality and final print scaling. Missing attributes do not cause rejection; strict IPP fidelity remains. Scaling validated after format conversion so software fit/fill remains possible. Previous combined status empty; new build and physical test unverified. Next capability fixtures and collage.

Added CI capability fixtures using production capability and requireSupported methods: supported options, explicit rejection, exact token matching, missing attributes and diagnostic content. Previous combined status empty; fixtures and APK build not executed in this session. Next multi-image collage.

Implemented separate multi-JPEG collage picker (1–20 images), shared passport dimensions and gap/overflow checks, center crop, bounded 1200px decoding, actual-size PDF generation and IPP submission. One sheet copy, no visual collage preview or per-photo editing yet; next add preview before printing. Previous combined status empty; build and physical tests unverified.

Added scrollable collage dialog with live 900px full-sheet preview, shared physical cell geometry and center crop, bounded thumbnail decoding off UI thread, stale-result guard and disabled print until valid preview. Per-photo editing still pending. Prior combined status empty; build and device tests unverified.

Added per-photo selector, independent 90-degree rotation and horizontal/vertical crop anchors in collage. Preview and print use immutable snapshots of edit arrays; slider refresh on release. Fixed aspect crop only; reordering pending. Prior combined status empty; CI and device tests unverified.

Added adjacent collage reorder controls, swapping URI and associated rotation/crop anchors together. Preview and print workers snapshot URI order and edits to avoid concurrent reorder mismatch. Prior combined status empty; CI and physical tests unverified. Next improve UI and preview performance.

Optimized collage preview with 150ms debounce, single background executor, cancellation of stale tasks, interruption checks between images and executor shutdown on dialog dismissal. Existing generation guard retained. No measured performance or build verification; prior combined status empty. Next UI polish and persistent printer settings.

Main screen UI polish: teal palette, density-aware spacing, grouped connection/settings/print sections, rounded ripple action buttons and discovery moved beside connection test. Visual/device and CI verification pending. Next persist settings.

Persisted six print setting selections locally with bounds checking. User screenshot confirms builds 83–86 green; new build pending. Copies and page range intentionally reset to avoid accidental repeated jobs. Next maintenance capability and update flow.

Added settings reset, read-only live IPP diagnostics with explicit maintenance limitations, release page navigation and installed version label. Release navigation is not an in-app updater; no release or signing continuity verified. Build pending.

Set candidate version 0.2/versionCode 2 and added RELEASE_CHECKLIST.md for build, signing, upgrade, physical printer, layout and offline acceptance. Candidate not released; debug signing continuity and actual maintenance protocol unresolved. No latest CI verification.

Added activity-local print submission guard across document/photo and collage paths, reset on completion, and collage copy count validation 1–99. Does not prevent duplicates across activity recreation or printer-side retries. Build pending.

Added seven IPP hardening items: accepting-jobs and queue count diagnostics, rangeOfInteger decoding, local copies bounds, advertised copies range validation, local page range validation, final native page-range capability check, and advertised per-side margin validation. Missing capability attributes remain permissive. CI status unavailable; physical tests pending.

Hardened IPP address parsing (scheme/host, userinfo, fragment, query, port), HTTP response MIME validation, query response version validation, and accepted-with-warning print status handling to reduce duplicate retries. CI combined status empty; latest build and device tests pending.

Added transport regression fixtures exercising production URI and HTTP response validators: IPv4, IPv6, hostname, invalid scheme/host, credentials/query/fragment, port bounds, HTTP errors and MIME types. Fixtures not executed here; CI combined status empty. Prioritize obtaining verified APK for physical test rather than additional feature churn.

CI now checks candidate APK exists and is nonempty, validates ZIP integrity and publishes SHA256 alongside APK. These checks do not verify signing continuity or runtime functionality. Await latest successful run before physical test; run listing unavailable through current connector.

Extended CI candidate gate with APK signature verification, certificate report, package metadata, package identity check, portable SHA256 manifest and artifact missing-file failure. Latest CI execution unverified; signature verification does not establish continuity with prior installed APK. Await successful build for physical testing.

User physical test build 105 green but printer connection failed: cellular source 10.115.150.233 to Wi-Fi Direct 192.168.223.1 timeout, non-IPP response, invalid discovered URI. Explicit Wi-Fi Network.openConnection with no proxy now used for probe and print; initialized ConnectivityManager in Activity. Endpoint and MIME issue still unresolved; retest required. No claim printing works.

User requests Android system print integration from Gallery/PDF viewers. Add real PrintService with printer discovery, capability mapping and job lifecycle; separate ACTION_SEND/ACTION_VIEW import with URI grants. Do not advertise nonfunctional printer or claim system integration until implemented and device tested. Prioritize Wi-Fi Direct connectivity and expanded photo sizes. Current Activity-only printing does not register a system print service.

LATEST USER SCOPE OVERRIDES earlier feature expansion: simplify to reliable photo and PDF printing. Prioritize Wi-Fi Direct connectivity and Android system PrintService/import. Move ordinary print settings into both photo and PDF preview: paper size (F4 210x330 mm mandatory, actual printer support must be tested), copies, quality, portrait/landscape, color, paper type, page range for PDF, fit/margins as needed. Preview must reflect paper and orientation; apply actual settings to output, not just UI. Remove prominent crop/rotation/complex passport and collage controls from primary flow; retain only optional basic tools if useful. No more feature expansion until real printer works. User requests functional F4, not a label. Physical test failed previously; do not claim success until retested.

Unified photo/PDF preview with common settings (ca27315), added explicit IPP orientation (94e5a59), preserved orientation attribute through fallback and validated advertised orientation, hid duplicate main-screen settings. Raster physical rotation and paper-shaped preview not yet implemented; printer may reject orientation. CI and physical retest pending. Next prioritize endpoint discovery and real Android PrintService.

Implemented ACTION_SEND and ACTION_VIEW import for PDF/JPEG content URIs into common preview. This is Share/Open with integration only, not Android PrintService. Build and physical tests pending.

Device EWS screenshots confirm HP Smart Tank 210-220 firmware LSP1CN2321AR, Wi-Fi Direct at 192.168.223.1, IPP/IPPS/AirPrint enabled. Added IPPS with normal TLS validation, DNS-SD resource path discovery and probe before saving, HTTP diagnostics, direct Wi-Fi route preference. SystemPrintService registered; ambiguous PrintJob imports fixed in efa9d2b. Latest CI and physical printing remain unverified. Freeze feature expansion; test actual IPP response and one-page print next.

2026-11-26 physical user tests: HP Wi-Fi Direct JPEG, PNG, PDF, A4, F4, 4R landscape, near-10R and PDF range 2–3 successful; Gallery Share opens preview. Two copies rejected IPP 040b; Android print service enabled but no printer discovered. Draft text shows defects; Default letter print good. Backup branch backup-wifi-physical-tested created before fixes (source only, APK not archived). ec8e761 sends independent single-copy jobs with partial acceptance reporting; f8106bb adds default URI and retry for system discovery; 2672229 adds paper-aspect preview (not exact raster simulation), Draft guidance and saves successful URI. Existing single-copy raster and default quality unchanged. Existing indeterminate job progress reports submission, not physical completion. CI and physical verification pending. USB/Epson deferred by user. Head cleaning/nozzle/alignment remain unimplemented until verified device protocol available; no fake controls. Next test two copies with Default, Android discovery and preview; compare Draft only if needed.

Final scope: user explicitly excludes maintenance (use official HP app), USB/Epson and Android system discovery. Physical retest: two separate copy jobs yielded only one sheet; Default small defect on numeral 1; system printer absent; landscape physical orientation works but PDF fixed layout remains; preview did not visibly change. 837351c visible paper stage and home thumbnail; afb5950 photo Fit/Fill/rotation; 5fb3bb1 collated repeated PWG pages in one job; 0caef4b physical photo bounding dimensions in mm with 5mm margins and preserved aspect ratio. Default single-copy path unchanged. Physical-size preview approximate, actual dimensions require ruler test; no claim defect fixed. CI and physical tests pending. Avoid new features.

## Final v1.0 — 2026-11-26
User explicitly approved ending development and releasing now. Physical confirmation: selected PDF page 4 landscape printed twice in one action; selected page 3 portrait printed and matched home thumbnail. Latest changes: grayscale preview, 4R top alignment 5 mm, consistent preview paper scale and tap enlargement. Latest 4R placement, physical-size accuracy and preview scale not physically verified. Core Wi-Fi Direct printing tested on HP Smart Tank 210-220. Version 1.0 code 3. Release workflow commit 12bbf12 publishes APK and checksum after successful build; debug signing, not Play Store distribution. Release publication not yet verified. No further features requested. Preserve source and fix only reported bugs.


## Physical USB test
User confirmed physical output from verified PRN ZIP over Android USB OTG. Preserve this transport. Arbitrary PDF/photo printing remains blocked pending an Android-compatible ESC/P-R encoder. Next gate: obtain encoder source, cross-compile arm64-v8a, validate generated data and integrate with raster pipeline. Do not claim ordinary printing works until physical tests pass.

## Android ARM64 ESC/P-R test candidate
Implemented native ESC/P-R spooling for PDF, JPG and PNG, using the physical-test
USB bulk path for transport. Native encoder tests cover 10 jobs and 20 pages.
The verified PRN uses ESC/P2 framing; generated ESC/P-R jobs are awaiting physical
L3210 validation. See EPSON_STATUS.md for the build and test details.

## 2026-12-01 CI recovery
Run 46615584256 on 3eccf4d passed raster fixtures and native ESC/P-R host tests (10 jobs, 20 pages), then failed before Gradle: sdkmanager command not found (127). Commit 7a4748c adds android-actions/setup-android@v3 before installing pinned SDK/NDK. USB and encoder unchanged. Next inspect new final-v1.0 CI run, fix any further errors, verify APK ARM64 library/signature/checksum before physical test. No physical ESC/P-R validation yet.
