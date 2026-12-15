package app.cijing.ui

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.cijing.AppContainer
import app.cijing.FlexaApp
import app.cijing.R
import app.cijing.ui.theme.FlexaMotion
import app.cijing.ui.theme.FlexaSpace
import app.cijing.ui.theme.LocalFlexaColors
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween

@Composable
fun FlexaRoot(app: AppContainer) {
    val colors = LocalFlexaColors.current
    if (!app.ready.value) {
        Box(Modifier.fillMaxSize().background(colors.bg), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (app.error.value == null) {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.height(22.dp))
                    Text(
                        stringResource(R.string.preparing),
                        color = colors.secondary,
                        modifier = Modifier.padding(top = FlexaSpace.s16),
                    )
                } else {
                    Text(stringResource(R.string.prepare_failed), color = colors.ink)
                    Text(app.error.value.orEmpty(), color = colors.secondary, modifier = Modifier.padding(top = FlexaSpace.s8))
                }
            }
        }
        return
    }
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val tabs = route == Tabs.HOME || route == Tabs.BOOK || route == Tabs.REVIEW
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as ComponentActivity).window
            val controller = WindowCompat.getInsetsController(window, view)
            val darkSurface = colors.dark || route == Tabs.BOOK
            controller.isAppearanceLightStatusBars = !darkSurface
            controller.isAppearanceLightNavigationBars = !colors.dark
        }
    }
    Scaffold(
        containerColor = colors.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { if (tabs) FlexaBottomBar(route ?: Tabs.HOME) { nav.openTab(it) } },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).background(colors.bg),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = FlexaSpace.maxWidth).fillMaxHeight()) {
                NavHost(
                    navController = nav,
                    startDestination = "home",
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { ExitTransition.None },
                    predictivePopEnterTransition = { EnterTransition.None },
                    predictivePopExitTransition = { ExitTransition.None },
                ) {
                    composable("home") { HomeRoute(app, nav) }
                    composable("definition/{term}/{pair}/{source}/{head}") { item ->
                        val args = requireNotNull(item.arguments)
                        Definition(app, nav, args.getString("term").orEmpty(), args.getString("pair").orEmpty(),
                            args.getString("source").orEmpty(), args.getString("head").orEmpty())
                    }
                    composable("book") { WordbookRoute(app, nav) }
                    composable("review") { ReviewRoute(app, onSearch = { nav.openTab(Tabs.HOME) }) }
                    composable("conj-lookup") {
                        ConjugateLookupRoute(
                            onBack = { nav.popBackStack() },
                            onOpen = { verb -> openVerb(nav, verb) },
                        )
                    }
                    composable("library") { LibraryRoute(requireNotNull(app.dictionary.value?.library)) { nav.popBackStack() } }
                    composable("settings") { SettingsRoute(app, nav) }
                    composable("licenses") { LicensesRoute(onBack = { nav.popBackStack() }) }
                    composable("ocr") {
                        OcrRoute(
                            app = app,
                            onBack = { nav.popBackStack() },
                            onText = { text ->
                                app.pending.value = text
                                nav.popBackStack()
                            },
                        )
                    }
                    composable("entry/{id}") { entry ->
                        val id = entry.arguments?.getString("id")?.toLongOrNull()
                        if (id == null) nav.popBackStack() else DetailRoute(app, id, nav)
                    }
                    composable(
                        route = "conj/{verb}?form={form}",
                        arguments = listOf(
                            navArgument("verb") { type = NavType.StringType },
                            navArgument("form") { type = NavType.StringType; defaultValue = "" },
                        ),
                    ) { entry ->
                        val verb = entry.arguments?.getString("verb").orEmpty()
                        val form = entry.arguments?.getString("form").orEmpty()
                        ConjugationRoute(verb, form, onBack = { nav.popBackStack() })
                    }
                }
                // Consume only a committed in-app back, never scrub the route with the gesture.
                androidx.activity.compose.BackHandler(enabled = backStack != null && nav.previousBackStackEntry != null) {
                    nav.popBackStack()
                }
            }
        }
    }
}

@Composable
internal fun FlexaBottomBar(selected: String, onSelect: (String) -> Unit) {
    val colors = LocalFlexaColors.current
    val haptic = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().background(colors.bg).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = FlexaSpace.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabItem(stringResource(R.string.tab_search), R.drawable.ic_search, selected == Tabs.HOME) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(Tabs.HOME)
            }
            TabItem(stringResource(R.string.tab_book), R.drawable.ic_book, selected == Tabs.BOOK) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(Tabs.BOOK)
            }
            TabItem(stringResource(R.string.tab_review), R.drawable.ic_cards, selected == Tabs.REVIEW) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(Tabs.REVIEW)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(
    label: String,
    icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalFlexaColors.current
    val pill by animateColorAsState(
        if (selected) colors.sunken else Color.Transparent,
        tween(FlexaMotion.content, easing = FlexaMotion.easing),
        label = "tab",
    )
    val tint = if (selected) colors.accent else colors.secondary
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(FlexaSpace.radius))
            .background(pill)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, color = tint, style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun homeViewModel(app: AppContainer): SearchViewModel {
    val activity = androidx.activity.compose.LocalActivity.current as ComponentActivity
    return viewModel(viewModelStoreOwner = activity, factory = SearchModelFactory(app))
}

fun openEntry(nav: NavHostController, id: Long) = nav.navigate("entry/$id")

fun openVerb(nav: NavHostController, verb: String, form: String = "") {
    nav.navigate("conj/${Uri.encode(verb)}?form=${Uri.encode(form)}")
}

@Composable
fun appContainer(): AppContainer {
    val context = LocalContext.current
    return (context.applicationContext as FlexaApp).container
}

@Composable
fun Hairline(color: Color = LocalFlexaColors.current.hairline) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun ScreenTitle(title: String, onBack: (() -> Unit)? = null) {
    val colors = LocalFlexaColors.current
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = FlexaSpace.s8, vertical = FlexaSpace.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back), tint = colors.ink)
            }
        }
        Text(
            title,
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = colors.ink,
            modifier = Modifier.padding(horizontal = FlexaSpace.s8),
        )
    }
}

@Composable
fun EmptyText(text: String) {
    Text(
        text,
        color = LocalFlexaColors.current.secondary,
        modifier = Modifier.fillMaxWidth().padding(FlexaSpace.s24),
        textAlign = TextAlign.Start,
    )
}
