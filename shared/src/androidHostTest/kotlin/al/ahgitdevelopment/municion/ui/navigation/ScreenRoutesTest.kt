package al.ahgitdevelopment.municion.ui.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** JVM-only guard: `sealedSubclasses` needs reflection, which common code does not have. */
class ScreenRoutesTest {
    @Test
    fun `barra-sync-y-navegacion AC15 every route is a known screen, so it gets its bars and buttons`() {
        val routes = Route::class.sealedSubclasses
        assertTrue(routes.isNotEmpty())
        assertEquals(emptyList(), routes.filterNot { it in screenRoutes }.map { it.simpleName })
    }
}
