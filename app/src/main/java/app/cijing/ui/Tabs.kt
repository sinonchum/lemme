package app.cijing.ui

import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

/**
 * Bottom tabs are siblings of the start destination.
 *
 * Search used to call navigate("home") with popUpTo(start) + launchSingleTop +
 * restoreState, while Review was a plain push on top of Home. Navigation then
 * treated Home as already current and skipped the pop, so Review stayed on screen.
 * Every tab now pops back to Home first, then opens the target only when it is
 * not Home.
 */
object Tabs {
    const val HOME = "home"
    const val BOOK = "book"
    const val REVIEW = "review"

    sealed interface Step {
        data object PopToStart : Step
        data class Go(val route: String) : Step
    }

    fun steps(current: String?, target: String): List<Step> {
        if (current == target) return emptyList()
        return if (target == HOME) {
            listOf(Step.PopToStart)
        } else {
            listOf(Step.PopToStart, Step.Go(target))
        }
    }

    /** In-memory stand-in for the back stack, used by unit tests. */
    fun reduce(stack: List<String>, target: String): List<String> {
        if (stack.lastOrNull() == target) return stack
        val home = stack.firstOrNull() ?: HOME
        val base = if (stack.isEmpty()) listOf(HOME) else listOf(home)
        return if (target == home || target == HOME) {
            base
        } else {
            base + target
        }
    }
}

fun NavHostController.openTab(route: String) {
    val current = currentDestination?.route
    val steps = Tabs.steps(current, route)
    if (steps.isEmpty()) return
    val startId = graph.findStartDestination().id
    for (step in steps) {
        when (step) {
            Tabs.Step.PopToStart -> popBackStack(startId, inclusive = false)
            is Tabs.Step.Go -> navigate(step.route) { launchSingleTop = true }
        }
    }
}
