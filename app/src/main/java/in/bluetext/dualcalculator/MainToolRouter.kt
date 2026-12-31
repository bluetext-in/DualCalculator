package `in`.bluetext.dualcalculator

import android.app.Activity
import android.content.Intent
import `in`.bluetext.dualcalculator.core.tools.registry.RouteTarget
import `in`.bluetext.dualcalculator.core.tools.registry.ToolRegistry
import `in`.bluetext.dualcalculator.core.tools.registry.ToolRoutes
import `in`.bluetext.dualcalculator.ui.ToolKind

internal fun launchToolRoute(
    activity: Activity,
    toolId: String,
    launchCalculator: (Intent) -> Unit,
    onComingSoon: (String) -> Unit
) {
    when (ToolRoutes.targetFor(toolId)) {
        RouteTarget.MEDIA -> {
            val mode = when (toolId) {
                "video" -> MediaToolsActivity.Mode.VIDEO
                "music" -> MediaToolsActivity.Mode.MUSIC
                "browser" -> MediaToolsActivity.Mode.BROWSER
                "docs" -> MediaToolsActivity.Mode.DOCUMENTS
                "zip" -> MediaToolsActivity.Mode.ARCHIVES
                else -> MediaToolsActivity.Mode.GALLERY
            }
            activity.startActivity(Intent(activity, MediaToolsActivity::class.java).apply {
                putExtra("extra_mode", mode.name)
            })
        }
        RouteTarget.DEVICE -> activity.startActivity(Intent(activity, DeviceToolsActivity::class.java).apply {
            putExtra(DeviceToolsActivity.EXTRA_TOOL_ID, toolId)
        })
        RouteTarget.ARCHIVE -> activity.startActivity(Intent(activity, ArchiveToolsActivity::class.java).apply {
            putExtra(ArchiveToolsActivity.EXTRA_TOOL_ID, toolId)
        })
        RouteTarget.EXTRA -> activity.startActivity(Intent(activity, ExtraToolsActivity::class.java).apply {
            putExtra(ExtraToolsActivity.EXTRA_TOOL_ID, toolId)
        })
        RouteTarget.PDF -> activity.startActivity(Intent(activity, PdfToolsActivity::class.java).apply {
            putExtra(PdfToolsActivity.EXTRA_TOOL_ID, toolId)
        })
        RouteTarget.IMAGE -> activity.startActivity(Intent(activity, ImageToolsActivity::class.java).apply {
            putExtra(ImageToolsActivity.EXTRA_TOOL_ID, toolId)
        })
        RouteTarget.QUICK -> activity.startActivity(Intent(activity, QuickToolsActivity::class.java).apply {
            putExtra(QuickToolsActivity.EXTRA_TOOL_ID, toolId)
        })
        RouteTarget.CALC -> {
            val kind = when (toolId) {
                "emi" -> ToolKind.EMI
                "gst" -> ToolKind.GST
                "mortgage" -> ToolKind.MORTGAGE
                "discount" -> ToolKind.DISCOUNT
                "units" -> ToolKind.UNIT
                "currency" -> ToolKind.CURRENCY
                else -> ToolKind.DATE_AGE
            }
            launchCalculator(Intent(activity, ToolActivity::class.java).apply {
                putExtra(ToolActivity.EXTRA_TOOL_NAME, kind.name)
            })
        }
        null -> onComingSoon(ToolRegistry.byId(toolId)?.name ?: toolId)
    }
}
