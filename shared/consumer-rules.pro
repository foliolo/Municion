# Consumer keep rules of :shared: R8 applies them when :androidApp builds its release variant.
# Rules that protect :shared code live here, next to it (specs/r8-release, R1). Libraries ship
# their own rules (kotlinx-serialization keeps Companion/INSTANCE and serializer() of routes).

# Navigation routes keep their class name, and only that: the UI chrome (top/bottom bars, FABs,
# banner) recognises the current screen by comparing the route string (its serialName) with
# KClass.qualifiedName, which only match while R8 does not rename the class.
# scripts/r8-guard.sh checks it on every release. Remove both once the chrome matches
# destinations with NavDestination.hasRoute (#71).
-keepnames class * implements al.ahgitdevelopment.municion.ui.navigation.Route
