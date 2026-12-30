package `in`.bluetext.dualcalculator.core.tools.registry

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.ShortText
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChromeReaderMode
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicVideo
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.ViewComfy
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ToolCategory(
    val title: String,
    val shortTitle: String,
    val mainColor: Color,
    val lightContainer: Color,
    val darkContainer: Color
) {
    IMAGE("Image Tools", "Image", Color(0xFF7C4DFF), Color(0xFFEADDFF), Color(0xFF4F378B)),
    PDF("PDF Tools", "PDF", Color(0xFFE5484D), Color(0xFFFFDAD6), Color(0xFF8C1D18)),
    CONVERT("Convert & Files", "Convert", Color(0xFF14B8A6), Color(0xFFC9F2EC), Color(0xFF0B5D55)),
    TEXT("Text Tools", "Text", Color(0xFF3B82F6), Color(0xFFD8E2FF), Color(0xFF1E3A8A)),
    CALC("Calculators & Converters", "Calculators", Color(0xFFF59E0B), Color(0xFFFFE5B4), Color(0xFF7A4B00)),
    GENERATORS("Random & Generators", "Generators", Color(0xFFEC4899), Color(0xFFFFD8EA), Color(0xFF86164F)),
    DEVICE("Device & Sensors", "Device", Color(0xFF22C55E), Color(0xFFC8F5D5), Color(0xFF14532D)),
    WIRELESS("Wireless", "Wireless", Color(0xFF6366F1), Color(0xFFE0E0FF), Color(0xFF312E81))
}

data class ToolSpec(
    val id: String,
    val name: String,
    val shortDesc: String,
    val category: ToolCategory,
    val icon: ImageVector,
    val batch: Boolean = false,
    val hardware: ToolHardware = ToolHardware.NONE,
    val keywords: String = "",
    val routeId: String? = null
) {
    val isImplemented: Boolean get() = routeId != null
}

object ToolRegistry {
    val defaultPinnedIds = listOf(
        "img.compress",
        "pdf.fromimg",
        "pdf.scan",
        "gen.qr",
        "calc.unit"
    )

    val allTools: List<ToolSpec> = listOf(
        // Image Tools (20)
        ToolSpec("img.compress", "Compress Image", "Shrink image file size", ToolCategory.IMAGE, Icons.Rounded.Compress, batch = true, keywords = "shrink reduce size jpg png webp", routeId = "img_compress"),
        ToolSpec("img.resize", "Resize Image", "Change image dimensions", ToolCategory.IMAGE, Icons.Rounded.PhotoSizeSelectLarge, batch = true, keywords = "scale width height pixels", routeId = "img_compress"),
        ToolSpec("img.crop", "Crop Image", "Trim image frame", ToolCategory.IMAGE, Icons.Rounded.Crop, keywords = "cut aspect ratio", routeId = "img_crop"),
        ToolSpec("img.rotate", "Rotate & Flip", "Turn or mirror images", ToolCategory.IMAGE, Icons.Rounded.Rotate90DegreesCw, batch = true, keywords = "turn mirror flip 90", routeId = "img_compress"),
        ToolSpec("img.convert", "Format Convert", "Convert JPEG, PNG, WEBP", ToolCategory.IMAGE, Icons.Rounded.SwapHoriz, batch = true, keywords = "jpg png webp convert", routeId = "img_compress"),
        ToolSpec("img.filters", "Filters & Adjustments", "B&W and color adjustments", ToolCategory.IMAGE, Icons.Rounded.FilterVintage, batch = true, keywords = "grayscale bw filter tone", routeId = "img_compress"),
        ToolSpec("img.bgremove", "Remove Background", "Erase photo background", ToolCategory.IMAGE, Icons.Rounded.AutoFixHigh, batch = true, keywords = "transparent cutout ai"),
        ToolSpec("img.draw", "Draw & Markup", "Sketch and annotate images", ToolCategory.IMAGE, Icons.Rounded.Draw, keywords = "annotate paint brush", routeId = "img_draw"),
        ToolSpec("img.watermark", "Watermark", "Stamp text or logo", ToolCategory.IMAGE, Icons.Rounded.BrandingWatermark, batch = true, keywords = "brand stamp text", routeId = "img_watermark"),
        ToolSpec("img.exif", "EXIF Viewer & Editor", "Inspect or strip metadata", ToolCategory.IMAGE, Icons.Rounded.Info, batch = true, keywords = "metadata gps camera", routeId = "img_exif"),
        ToolSpec("img.ocr", "Text from Image (OCR)", "Extract text from photos", ToolCategory.IMAGE, Icons.Rounded.TextFields, batch = true, keywords = "scan text copy"),
        ToolSpec("img.color", "Color Picker", "Sample hex/RGB colors", ToolCategory.IMAGE, Icons.Rounded.Colorize, keywords = "eyedropper hex rgb", routeId = "img_color"),
        ToolSpec("img.palette", "Palette & Theme", "Extract color palettes", ToolCategory.IMAGE, Icons.Rounded.Palette, keywords = "colors swatch theme", routeId = "img_palette"),
        ToolSpec("img.gif2img", "GIF to Frames", "Split GIF into images", ToolCategory.IMAGE, Icons.Rounded.GifBox, keywords = "extract frames"),
        ToolSpec("img.video2gif", "Video to GIF", "Convert clip to GIF", ToolCategory.IMAGE, Icons.Rounded.Movie, keywords = "clip animate"),
        ToolSpec("img.base64", "Image ↔ Base64", "Encode or decode Base64", ToolCategory.IMAGE, Icons.Rounded.DataObject, keywords = "encode decode string", routeId = "img_base64"),
        ToolSpec("img.stitch", "Collage & Stitch", "Combine multiple photos", ToolCategory.IMAGE, Icons.Rounded.Dashboard, keywords = "join grid merge", routeId = "img_stitch"),
        ToolSpec("img.split", "Split Image", "Slice image into grid", ToolCategory.IMAGE, Icons.Rounded.GridOn, keywords = "tiles carousel slice", routeId = "img_split"),
        ToolSpec("img.compare", "Compare Images", "Side-by-side comparison", ToolCategory.IMAGE, Icons.Rounded.Compare, keywords = "diff before after", routeId = "img_compare"),
        ToolSpec("img.upscale", "AI Enhance / Upscale", "Enlarge and sharpen", ToolCategory.IMAGE, Icons.Rounded.Hd, batch = true, keywords = "hd sharpen ai"),

        // PDF Tools (23)
        ToolSpec("pdf.merge", "Merge PDF", "Join PDFs together", ToolCategory.PDF, Icons.AutoMirrored.Rounded.MergeType, batch = true, keywords = "join combine", routeId = "pdf_merge"),
        ToolSpec("pdf.mix", "Alternate & Mix", "Interleave PDF pages", ToolCategory.PDF, Icons.Rounded.Shuffle, keywords = "alternate interleave"),
        ToolSpec("pdf.split", "Split PDF", "Separate into files", ToolCategory.PDF, Icons.AutoMirrored.Rounded.CallSplit, keywords = "extract pages", routeId = "pdf_split"),
        ToolSpec("pdf.splittext", "Split by Text", "Break on keyword match", ToolCategory.PDF, Icons.Rounded.ManageSearch, keywords = "keyword break"),
        ToolSpec("pdf.splitbm", "Split by Bookmarks", "Split at outline chapters", ToolCategory.PDF, Icons.Rounded.Bookmarks, keywords = "outline chapter"),
        ToolSpec("pdf.splithalf", "Split in Half", "Cut double-page scans", ToolCategory.PDF, Icons.Rounded.VerticalSplit, keywords = "book scan left right"),
        ToolSpec("pdf.splitsize", "Split by Size", "Keep files under MB cap", ToolCategory.PDF, Icons.Rounded.DataUsage, keywords = "limit mb size"),
        ToolSpec("pdf.zip", "PDF to ZIP Images", "Export pages as ZIP", ToolCategory.PDF, Icons.Rounded.FolderZip, keywords = "export archive"),
        ToolSpec("pdf.rotate", "Rotate PDF", "Turn PDF pages", ToolCategory.PDF, Icons.AutoMirrored.Rounded.RotateRight, batch = true, keywords = "orientation 90", routeId = "pdf_rotate"),
        ToolSpec("pdf.flip", "Flip PDF Pages", "Mirror PDF pages", ToolCategory.PDF, Icons.Rounded.Flip, keywords = "mirror horizontal", routeId = "pdf_flip"),
        ToolSpec("pdf.nup", "Pages per Sheet", "Print multiple per page", ToolCategory.PDF, Icons.Rounded.ViewComfy, keywords = "grid layout print"),
        ToolSpec("pdf.crop", "Crop & Resize Pages", "Trim PDF margins", ToolCategory.PDF, Icons.Rounded.CropFree, keywords = "margins size"),
        ToolSpec("pdf.sign", "Sign PDF", "Place saved signature", ToolCategory.PDF, Icons.Rounded.Draw, keywords = "signature autograph", routeId = "pdf_sign"),
        ToolSpec("pdf.watermark", "Watermark PDF", "Stamp text across pages", ToolCategory.PDF, Icons.Rounded.BrandingWatermark, batch = true, keywords = "draft confidential", routeId = "pdf_watermark"),
        ToolSpec("pdf.pagenum", "Page Numbers", "Add headers or footers", ToolCategory.PDF, Icons.Rounded.FormatListNumbered, keywords = "footer header index", routeId = "pdf_pagenum"),
        ToolSpec("pdf.protect", "Protect / Unlock PDF", "Set or remove password", ToolCategory.PDF, Icons.Rounded.Lock, keywords = "encrypt decrypt"),
        ToolSpec("pdf.compress", "Compress PDF", "Shrink PDF size", ToolCategory.PDF, Icons.Rounded.Compress, batch = true, keywords = "shrink reduce size"),
        ToolSpec("pdf.fromimg", "Images to PDF", "Merge photos into PDF", ToolCategory.PDF, Icons.Rounded.PictureAsPdf, batch = true, keywords = "jpg png pdf convert", routeId = "img_to_pdf"),
        ToolSpec("pdf.toimg", "PDF to Images", "Render pages as PNG/JPG", ToolCategory.PDF, Icons.Rounded.Image, keywords = "export render", routeId = "pdf_toimg"),
        ToolSpec("pdf.text", "Extract Text", "Read text from PDF", ToolCategory.PDF, Icons.AutoMirrored.Rounded.Article, batch = true, keywords = "copy content"),
        ToolSpec("pdf.organize", "Organize Pages", "Reorder or delete pages", ToolCategory.PDF, Icons.Rounded.ViewModule, keywords = "reorder remove"),
        ToolSpec("pdf.scan", "Document Scanner", "Scan paper with camera", ToolCategory.PDF, Icons.Rounded.DocumentScanner, batch = true, hardware = ToolHardware.CAMERA, keywords = "camera receipt"),
        ToolSpec("pdf.view", "PDF Viewer", "Read PDF documents", ToolCategory.PDF, Icons.Rounded.ChromeReaderMode, keywords = "open read", routeId = "pdf_view"),

        // Convert & Files (9)
        ToolSpec("file.docconvert", "Document Convert", "Convert text & docs", ToolCategory.CONVERT, Icons.Rounded.Description, batch = true, keywords = "txt md html", routeId = "file_docconvert"),
        ToolSpec("file.sheet", "Spreadsheet Convert", "Convert CSV & sheets", ToolCategory.CONVERT, Icons.Rounded.TableChart, batch = true, keywords = "csv xlsx json", routeId = "file_sheet"),
        ToolSpec("audio.convert", "Audio Convert", "Convert audio formats", ToolCategory.CONVERT, Icons.Rounded.AudioFile, batch = true, keywords = "mp3 wav m4a"),
        ToolSpec("audio.trim", "Audio Trim", "Cut start/end of audio", ToolCategory.CONVERT, Icons.Rounded.ContentCut, keywords = "cut ringtone"),
        ToolSpec("audio.fromvideo", "Video to Audio", "Extract audio track", ToolCategory.CONVERT, Icons.Rounded.MusicVideo, batch = true, keywords = "mp4 mp3 extract"),
        ToolSpec("arc.zip", "Create ZIP", "Compress files to ZIP", ToolCategory.CONVERT, Icons.Rounded.FolderZip, batch = true, keywords = "archive compress", routeId = "arc_zip"),
        ToolSpec("arc.targz", "Create TAR.GZ", "Bundle as TAR.GZ", ToolCategory.CONVERT, Icons.Rounded.Inventory2, batch = true, keywords = "tar gzip", routeId = "arc_targz"),
        ToolSpec("arc.extract", "Extract Archive", "Unzip archive contents", ToolCategory.CONVERT, Icons.Rounded.Unarchive, keywords = "unzip open", routeId = "arc_extract"),
        ToolSpec("file.hash", "Checksum", "MD5 / SHA-256 hash", ToolCategory.CONVERT, Icons.Rounded.Fingerprint, keywords = "verify digest sha256", routeId = "file_hash"),

        // Text Tools (9)
        ToolSpec("txt.count", "Word & Char Counter", "Count words and lines", ToolCategory.TEXT, Icons.Rounded.Notes, keywords = "length characters", routeId = "text_tools"),
        ToolSpec("txt.case", "Case Converter", "UPPER, lower, Title", ToolCategory.TEXT, Icons.Rounded.TextFields, keywords = "uppercase lowercase", routeId = "text_tools"),
        ToolSpec("txt.dedupe", "Remove Duplicate Lines", "Deduplicate lines", ToolCategory.TEXT, Icons.Rounded.PlaylistRemove, keywords = "unique clean", routeId = "text_tools"),
        ToolSpec("txt.reverse", "Reverse Text", "Flip text backwards", ToolCategory.TEXT, Icons.Rounded.SwapVert, keywords = "mirror flip", routeId = "text_tools"),
        ToolSpec("txt.replace", "Find & Replace", "Batch text replacement", ToolCategory.TEXT, Icons.Rounded.FindReplace, keywords = "regex substitute", routeId = "txt_replace"),
        ToolSpec("txt.sort", "Sort Lines", "Sort lines A–Z", ToolCategory.TEXT, Icons.Rounded.SortByAlpha, keywords = "alphabetical order", routeId = "txt_sort"),
        ToolSpec("txt.lorem", "Lorem Ipsum", "Placeholder text", ToolCategory.TEXT, Icons.AutoMirrored.Rounded.ShortText, keywords = "dummy filler", routeId = "txt_lorem"),
        ToolSpec("txt.encode", "Encode / Decode", "Base64 encoder/decoder", ToolCategory.TEXT, Icons.Rounded.Code, keywords = "base64 url", routeId = "text_tools"),
        ToolSpec("txt.json", "JSON Formatter", "Pretty-print JSON", ToolCategory.TEXT, Icons.Rounded.DataObject, keywords = "validate minify", routeId = "txt_json"),

        // Calculators & Converters (8)
        ToolSpec("calc.unit", "Unit Converter", "Length, weight, temp", ToolCategory.CALC, Icons.Rounded.Straighten, keywords = "convert metric imperial", routeId = "units"),
        ToolSpec("calc.currency", "Currency Converter", "Exchange rates", ToolCategory.CALC, Icons.Rounded.CurrencyExchange, keywords = "money fx", routeId = "currency"),
        ToolSpec("calc.percent", "Percentage", "Percent & delta calc", ToolCategory.CALC, Icons.Rounded.Percent, keywords = "ratio change", routeId = "calc_percent"),
        ToolSpec("calc.discount", "Discount, Tax & Tip", "Shopping price math", ToolCategory.CALC, Icons.Rounded.Sell, keywords = "sale off tip", routeId = "discount"),
        ToolSpec("calc.date", "Date Calculator", "Age & date difference", ToolCategory.CALC, Icons.Rounded.CalendarMonth, keywords = "days age", routeId = "date"),
        ToolSpec("calc.bmi", "BMI Calculator", "Body mass index", ToolCategory.CALC, Icons.Rounded.MonitorWeight, keywords = "health weight height", routeId = "calc_bmi"),
        ToolSpec("calc.loan", "Loan / EMI", "Monthly payment calc", ToolCategory.CALC, Icons.Rounded.AccountBalance, keywords = "mortgage interest", routeId = "emi"),
        ToolSpec("calc.gst", "GST Calculator", "Add or strip GST", ToolCategory.CALC, Icons.Rounded.ReceiptLong, keywords = "tax invoice", routeId = "gst"),

        // Random & Generators (6)
        ToolSpec("gen.dice", "Dice Roller", "Roll virtual dice", ToolCategory.GENERATORS, Icons.Rounded.Casino, keywords = "random d6", routeId = "random_gen"),
        ToolSpec("gen.coin", "Coin Flip", "Heads or tails", ToolCategory.GENERATORS, Icons.Rounded.Toll, keywords = "random toss", routeId = "random_gen"),
        ToolSpec("gen.number", "Random Number", "Pick within range", ToolCategory.GENERATORS, Icons.Rounded.Pin, keywords = "rng lottery", routeId = "random_gen"),
        ToolSpec("gen.password", "Password Generator", "Strong passwords", ToolCategory.GENERATORS, Icons.Rounded.Password, keywords = "secure random", routeId = "pass_gen"),
        ToolSpec("gen.qr", "QR & Barcode", "Scan or create codes", ToolCategory.GENERATORS, Icons.Rounded.QrCodeScanner, hardware = ToolHardware.CAMERA, keywords = "barcode scan generate"),
        ToolSpec("gen.uuid", "UUID Generator", "Generate UUID v4", ToolCategory.GENERATORS, Icons.Rounded.Tag, keywords = "guid unique id", routeId = "pass_gen"),

        // Device & Sensors (7)
        ToolSpec("dev.compass", "Compass", "Magnetic heading", ToolCategory.DEVICE, Icons.Rounded.Explore, hardware = ToolHardware.MAGNETOMETER, keywords = "north direction", routeId = "dev_compass"),
        ToolSpec("dev.level", "Bubble Level", "Surface tilt gauge", ToolCategory.DEVICE, Icons.Rounded.Architecture, hardware = ToolHardware.ACCELEROMETER, keywords = "spirit tilt", routeId = "dev_level"),
        ToolSpec("dev.ruler", "Ruler", "On-screen cm/inch", ToolCategory.DEVICE, Icons.Rounded.SquareFoot, keywords = "measure scale", routeId = "dev_ruler"),
        ToolSpec("dev.sensors", "Sensor Dashboard", "Live sensor values", ToolCategory.DEVICE, Icons.Rounded.Sensors, keywords = "gyro light prox", routeId = "dev_sensors"),
        ToolSpec("dev.stopwatch", "Stopwatch", "Lap timer", ToolCategory.DEVICE, Icons.Rounded.AvTimer, keywords = "laps chrono", routeId = "stopwatch"),
        ToolSpec("dev.timer", "Timer", "Countdown alarm", ToolCategory.DEVICE, Icons.Rounded.Timer, keywords = "countdown clock", routeId = "dev_timer"),
        ToolSpec("dev.flash", "Flashlight", "Torch & SOS", ToolCategory.DEVICE, Icons.Rounded.FlashlightOn, hardware = ToolHardware.FLASH, keywords = "torch strobe", routeId = "dev_flash"),

        // Wireless (3)
        ToolSpec("wl.ir", "Infrared Remote", "IR blaster remote", ToolCategory.WIRELESS, Icons.Rounded.SettingsRemote, hardware = ToolHardware.IR, keywords = "tv ac remote"),
        ToolSpec("wl.ble", "Bluetooth Scanner", "Scan nearby BLE", ToolCategory.WIRELESS, Icons.Rounded.BluetoothSearching, hardware = ToolHardware.BLE, keywords = "devices ble"),
        ToolSpec("wl.nfc", "NFC Reader", "Read NDEF tags", ToolCategory.WIRELESS, Icons.Rounded.Nfc, hardware = ToolHardware.NFC, keywords = "tag rfid")
    )

    fun byId(id: String): ToolSpec? = allTools.firstOrNull { it.id == id }
}
