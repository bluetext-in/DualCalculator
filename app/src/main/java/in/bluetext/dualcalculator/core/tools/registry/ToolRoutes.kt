package `in`.bluetext.dualcalculator.core.tools.registry

enum class RouteTarget {
    MEDIA, DEVICE, ARCHIVE, EXTRA, PDF, IMAGE, QUICK, CALC
}

object ToolRoutes {
    val MEDIA: Set<String> = setOf("gallery", "video", "music", "browser", "docs", "zip")
    val DEVICE: Set<String> = setOf("dev_compass", "dev_level", "dev_ruler", "dev_sensors", "dev_timer", "dev_flash")
    val ARCHIVE: Set<String> = setOf("arc_zip", "arc_targz", "arc_extract", "file_hash")
    val EXTRA: Set<String> = setOf("txt_replace", "txt_sort", "txt_lorem", "txt_json", "calc_percent", "calc_bmi", "file_sheet", "file_docconvert")
    val PDF: Set<String> = setOf("pdf_view", "pdf_toimg", "pdf_rotate", "pdf_watermark", "pdf_pagenum", "pdf_merge", "pdf_split", "pdf_flip", "pdf_sign")
    val IMAGE: Set<String> = setOf("img_watermark", "img_exif", "img_color", "img_base64", "img_split", "img_palette", "img_compare", "img_stitch", "img_draw", "img_crop")
    val QUICK: Set<String> = setOf("img_compress", "img_to_pdf", "text_tools", "pass_gen", "random_gen", "stopwatch")
    val CALC: Set<String> = setOf("emi", "gst", "mortgage", "discount", "units", "currency", "date")

    fun targetFor(id: String): RouteTarget? = when (id) {
        in MEDIA -> RouteTarget.MEDIA
        in DEVICE -> RouteTarget.DEVICE
        in ARCHIVE -> RouteTarget.ARCHIVE
        in EXTRA -> RouteTarget.EXTRA
        in PDF -> RouteTarget.PDF
        in IMAGE -> RouteTarget.IMAGE
        in QUICK -> RouteTarget.QUICK
        in CALC -> RouteTarget.CALC
        else -> null
    }
}
