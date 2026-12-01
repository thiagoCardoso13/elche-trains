package io.github.thiagocardoso13.elchetrains

import android.content.Context

/** The last route shown and the favourite ones, kept on the phone. */
class RouteStore(context: Context) {
    private val preferences = context.getSharedPreferences("routes", Context.MODE_PRIVATE)

    var current: Route
        get() = preferences.getString(CURRENT, null)?.let(Route::decode) ?: Route.DEFAULT
        set(route) = preferences.edit().putString(CURRENT, route.encode()).apply()

    var favourites: Set<Route>
        get() = preferences.getStringSet(FAVOURITES, null).orEmpty().mapNotNull(Route::decode).toSet()
        set(routes) = preferences.edit().putStringSet(FAVOURITES, routes.map(Route::encode).toSet()).apply()

    private companion object {
        const val CURRENT = "current"
        const val FAVOURITES = "favourites"
    }
}
