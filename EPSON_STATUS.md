# Epson migration
Physical USB verified: 04B8:1188, L3210 Series, CMD ESCPL2,BDC,D4,D4PX,ESCPR1,END4. Port status 18.
Hide legacy IPP controls; reopen selected file within current session; prevent misleading IPP print attempt from main preview. USB driver still missing. Reopen does not preserve all preview settings or survive process restart.

## ARM64 USB test candidate
- Preview prints PDF and photos (JPG, PNG, WebP) directly to the L3210 over USB.
  PDF selections, copies and orientation are applied before encoding. Photos
  use sRGB and are composited over white. Raster output is 360 dpi.
- The app builds on Linux with JDK 17, Gradle 8.9, SDK 35 and NDK r27c
  (`27.2.12479018`). Use `gradle :app:assembleDebug`. First build fetches the
  pinned Epson ESC/P-R source. Installing and printing local files is offline.
- `python3 tools/test-escpr.py` exercises ten two-page jobs across paper sizes and
  color modes. It checks raster command framing and job closure without a printer.
- The native code is built from the GPL Epson ESC/P-R source at
  [e062394](https://github.com/mwprado/epson-inkjet-printer-escpr/tree/e0623949916c3a9a12fe9caa98d19bc9a5ba612a).
  The native modifications and build scripts are in this repository. The
  vendor's separate Linux x86-64 L3210 binary is excluded.
- The previously successful PRN uses ESC/P2 and validates the USB transport.
  The new job stream uses ESC/P-R. First physical acceptance test is one A4/normal
  sheet from a PDF, followed by JPG and PNG and a check of paper sizes and copies.
- The APK is a debug-signed test candidate for Android 9+ on ARM64.
