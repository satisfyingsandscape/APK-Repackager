package dev.apkrepackager.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

object Routes {
    const val CLONES = "clones"
    const val PICK = "pick"
    const val CONFIGURE = "configure"
    const val DETAIL = "detail"
}

@Composable
fun AppNavHost(vaultModel: VaultViewModel, cloneModel: CloneViewModel) {
    val navController = rememberNavController()
    val vaultState by vaultModel.state.collectAsStateWithLifecycle()
    val openBuild = remember(navController) {
        { navController.navigate(Routes.CONFIGURE) { launchSingleTop = true } }
    }
    val showBuild by remember(cloneModel) {
        cloneModel.state.map { it.showBuild }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    LaunchedEffect(showBuild) {
        if (!showBuild) return@LaunchedEffect
        cloneModel.consumeBuildScreenRequest()
        openBuild()
    }

    LaunchedEffect(vaultState.incomingApk) {
        val uri = vaultState.incomingApk ?: return@LaunchedEffect
        vaultModel.consumeIncomingApk()
        cloneModel.chooseFiles(listOf(uri))
        if (navController.currentBackStackEntry?.destination?.route != Routes.CONFIGURE) {
            navController.navigate(Routes.CONFIGURE)
        }
    }

    NavHost(navController = navController, startDestination = Routes.CLONES) {
        composable(Routes.CLONES) {
            ClonesScreen(
                model = cloneModel,
                onNew = {
                    cloneModel.clearResult()
                    navController.navigate(Routes.PICK)
                },
                onOpen = { id -> navController.navigate("${Routes.DETAIL}/$id") },
                onOpenBuild = openBuild,
            )
        }
        composable(Routes.PICK) {
            SourcePickerScreen(
                model = cloneModel,
                onPicked = {
                    navController.navigate(Routes.CONFIGURE) {
                        popUpTo(Routes.PICK) { inclusive = true }
                    }
                },
                onBack = {
                    cloneModel.clearResult()
                    navController.popBackStack()
                },
            )
        }
        composable(Routes.CONFIGURE) {
            ConfigureCloneScreen(
                model = cloneModel,
                onDone = { navController.popBackStack(Routes.CLONES, inclusive = false) },
            )
        }
        composable("${Routes.DETAIL}/{id}") { entry ->
            CloneDetailScreen(
                model = cloneModel,
                cloneId = entry.arguments?.getString("id").orEmpty(),
                onBack = { navController.popBackStack() },
                onConfigure = { navController.navigate(Routes.CONFIGURE) },
                onPickSource = { navController.navigate(Routes.PICK) },
                onOpenBuild = openBuild,
            )
        }
    }
}
