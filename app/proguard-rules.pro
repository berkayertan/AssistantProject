# Project-specific R8 rules. Hilt, Room, Retrofit, OkHttp, kotlinx.serialization and
# Navigation ship their own consumer rules, so they need nothing here.

# PdfBox-Android (CV import) ---------------------------------------------------------
# JPEG 2000 decoding is an optional add-on that this app doesn't include; CVs are text PDFs.
-dontwarn com.gemalto.jp2.JP2Decoder
# PdfBox loads fonts, CMaps and glyph lists as resources next to its classes, so its
# package names must survive obfuscation. Unused classes are still removed.
-keepnames class com.tom_roush.pdfbox.** { *; }
-keepnames class com.tom_roush.fontbox.** { *; }
-keepnames class com.tom_roush.harmony.** { *; }

# Keep line numbers in crash reports while hiding the original source file name.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ML Kit text recognition (OCR of scanned CVs) -----------------------------------------
# ML Kit wires its internal components together at runtime; under R8 full mode the text
# recognizer's component came back null (NPE in TextRecognition.getClient). Keeping the
# small internal packages intact fixes it; everything else in ML Kit is still shrunk.
-keep class com.google.mlkit.vision.text.internal.** { *; }
-keep class com.google.mlkit.vision.common.internal.** { *; }
-keep class com.google.mlkit.common.sdkinternal.** { *; }
