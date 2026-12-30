package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.core.tools.registry.RouteTarget
import `in`.bluetext.dualcalculator.core.tools.registry.ToolRegistry
import `in`.bluetext.dualcalculator.core.tools.registry.ToolRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolRoutesTest {

    @Test
    fun allRegistryRouteIdsAreHandled() {
        val unmatched = ToolRegistry.allTools
            .filter { it.routeId != null && ToolRoutes.targetFor(it.routeId) == null }
            .map { "${it.id} -> ${it.routeId}" }
        assertTrue("Unmatched ToolRegistry routeIds: $unmatched", unmatched.isEmpty())
    }

    @Test
    fun mediaQuickAndFilesBrowserResolveToMedia() {
        listOf("gallery", "video", "music", "browser").forEach { id ->
            assertEquals("Expected $id to route to MEDIA", RouteTarget.MEDIA, ToolRoutes.targetFor(id))
        }
    }

    @Test
    fun unknownIdResolvesToNull() {
        assertNull(ToolRoutes.targetFor("unknown.id"))
    }

    @Test
    fun noRouteIdAppearsInMoreThanOneSet() {
        val sets = mapOf(
            "MEDIA" to ToolRoutes.MEDIA,
            "DEVICE" to ToolRoutes.DEVICE,
            "ARCHIVE" to ToolRoutes.ARCHIVE,
            "EXTRA" to ToolRoutes.EXTRA,
            "PDF" to ToolRoutes.PDF,
            "IMAGE" to ToolRoutes.IMAGE,
            "QUICK" to ToolRoutes.QUICK,
            "CALC" to ToolRoutes.CALC
        )
        val seen = mutableMapOf<String, String>()
        val duplicates = mutableListOf<String>()
        for ((name, set) in sets) {
            for (id in set) {
                val prev = seen.put(id, name)
                if (prev != null) {
                    duplicates.add("$id in both $prev and $name")
                }
            }
        }
        assertTrue("Duplicate routeIds across sets: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun printRegistryRouteStats() {
        val all = ToolRegistry.allTools
        val withRoute = all.filter { it.routeId != null }
        val distinctRoutes = withRoute.mapNotNull { it.routeId }.distinct()
        val shared = withRoute.groupBy { it.routeId!! }.filterValues { it.size > 1 }

        println("Total ToolSpec count: ${all.size}")
        println("Count with routeId: ${withRoute.size}")
        println("Count of distinct routeIds: ${distinctRoutes.size}")
        if (shared.isEmpty()) {
            println("Shared routeIds: none")
        } else {
            shared.forEach { (route, specs) ->
                println("Shared routeId '$route': ${specs.map { it.id }}")
            }
        }
    }
}
