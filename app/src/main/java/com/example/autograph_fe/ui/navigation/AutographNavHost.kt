package com.example.autograph_fe.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.autograph_fe.ui.screens.about.AboutRoute
import com.example.autograph_fe.ui.screens.auth.LoginRoute
import com.example.autograph_fe.ui.screens.editor.NoteEditorRoute
import com.example.autograph_fe.ui.screens.auth.RegisterRoute
import com.example.autograph_fe.ui.screens.home.HomeRoute
import com.example.autograph_fe.ui.screens.library.FolderDetailRoute
import com.example.autograph_fe.ui.screens.onboarding.OnboardingRoute
import com.example.autograph_fe.ui.screens.trash.TrashRoute
import com.example.autograph_fe.ui.screens.verify.VerifiedRoute
import com.example.autograph_fe.ui.screens.verify.VerifyEmailRoute
import com.example.autograph_fe.ui.screens.welcome.WelcomeScreen

@Composable
fun AutographNavHost(
    hasSeenOnboarding: Boolean,
    isDarkTheme: Boolean,
    darkThemeMode: Boolean?,
    onToggleTheme: () -> Unit,
    onSelectThemeMode: (Boolean?) -> Unit,
    onLogOut: (onLoggedOut: () -> Unit) -> Unit,
    isLoggingOut: Boolean = false,
    logoutError: String? = null,
    onDismissLogoutError: () -> Unit = {},
    onContinueAsGuest: (onReady: () -> Unit) -> Unit,
    startDestination: Destination = Destination.Welcome,
    navController: NavHostController = rememberNavController(),
) {
    // Authenticated users use onboarding state; guests always go straight to Home.
    val enterApp: () -> Unit = {
        val next = if (hasSeenOnboarding) Destination.Home else Destination.Onboarding
        navController.navigate(next) {
            popUpTo(Destination.Welcome) { inclusive = true }   // remove Welcome/Login/Register from history
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {

        composable<Destination.Welcome> {
            WelcomeScreen(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onCreateAccount = { navController.navigate(Destination.Register) },
                onLogIn = { navController.navigate(Destination.Login) },
                onContinueAsGuest = {
                    onContinueAsGuest {
                        navController.navigate(Destination.Home) {
                            popUpTo(Destination.Welcome) { inclusive = true }
                        }
                    }
                },
            )
        }

        composable<Destination.Login> {
            LoginRoute(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onLoggedIn = enterApp,
                onGoogleSignInSuccess = { isNewUser ->
                    navController.navigate(
                        if (isNewUser) Destination.Onboarding else Destination.Home
                    ) {
                        popUpTo(Destination.Welcome) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
                onCreateAccount = {
                    navController.navigate(Destination.Register) {
                        popUpTo(Destination.Login) { inclusive = true }   // swap, don't stack
                    }
                },
            )
        }

        composable<Destination.Register> {
            RegisterRoute(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onVerificationNeeded = { pending ->
                    // Forward, keeping Register underneath so its fields survive
                    navController.navigate(
                        Destination.VerifyEmail(
                            email = pending.email,
                            expiresInSeconds = pending.expiresInSeconds,
                            resendInSeconds = pending.resendInSeconds,
                            needsNewCode = pending.needsNewCode,
                        )
                    )
                },
                onBack = { navController.popBackStack() },
                onLogIn = {
                    navController.navigate(Destination.Login) {
                        popUpTo(Destination.Register) { inclusive = true }
                    }
                },
                onGoogleSignInSuccess = { isNewUser ->
                    navController.navigate(
                        if (isNewUser) Destination.Onboarding else Destination.Home
                    ) {
                        popUpTo(Destination.Welcome) { inclusive = true }
                    }
                },
            )
        }

        composable<Destination.VerifyEmail> {
            VerifyEmailRoute(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onVerified = { _ ->
                    // Email registration is a new account: continue directly to onboarding.
                    // The profile and tokens have already been saved by VerifyEmailViewModel.
                    navController.navigate(Destination.Onboarding) {
                        // Signed up and logged in: remove Welcome, Register and Verify.
                        popUpTo(Destination.Welcome) { inclusive = true }
                    }
                },
                onBackToRegister = {
                    // Named target, so a fast double tap can't also pop Register
                    navController.popBackStack(Destination.Register, inclusive = false)
                },
            )
        }

        composable<Destination.Verified> {
            VerifiedRoute(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onContinue = {
                    val next = if (hasSeenOnboarding) Destination.Home else Destination.Onboarding
                    navController.navigate(next) {
                        popUpTo<Destination.Verified> { inclusive = true }
                    }
                },
            )
        }

        composable<Destination.Onboarding> {
            OnboardingRoute(
                onFinished = {
                    navController.navigate(Destination.Home) {
                        popUpTo(Destination.Onboarding) { inclusive = true }
                    }
                },
            )
        }

        composable<Destination.Home> {
            HomeRoute(
                darkThemeMode = darkThemeMode,
                onSelectThemeMode = onSelectThemeMode,
                onOpenNote = { id -> navController.navigate(Destination.NoteEditor(id)) },
                onOpenFolder = { id -> navController.navigate(Destination.FolderDetail(id)) },
                onOpenTrash = { navController.navigate(Destination.Trash) },
                onOpenAbout = { navController.navigate(Destination.About) },
                onLogOut = {
                    onLogOut {
                        navController.navigate(Destination.Welcome) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                isLoggingOut = isLoggingOut,
                logoutError = logoutError,
                onDismissLogoutError = onDismissLogoutError,
                onLogin = { navController.navigate(Destination.Login) },
                onRegister = { navController.navigate(Destination.Register) },
                onGoogleSignIn = { isNewUser ->
                    if (isNewUser) {
                        navController.navigate(Destination.Onboarding) {
                            popUpTo(Destination.Home) { inclusive = true }
                        }
                    }
                },
            )
        }

        composable<Destination.FolderDetail> { entry ->
            FolderDetailRoute(
                folderId = entry.toRoute<Destination.FolderDetail>().folderId,
                onBack = { navController.popBackStack() },
                onOpenNote = { id -> navController.navigate(Destination.NoteEditor(id)) },
            )
        }

        composable<Destination.NoteEditor> { entry ->
            NoteEditorRoute(
                noteId = entry.toRoute<Destination.NoteEditor>().noteId,
                onBack = { navController.popBackStack() },
            )
        }

        composable<Destination.About> {
            AboutRoute(
                onBack = { navController.popBackStack() },
            )
        }

        composable<Destination.Trash> {
            TrashRoute(
                onBack = { navController.popBackStack() },
            )
        }
    }
}
