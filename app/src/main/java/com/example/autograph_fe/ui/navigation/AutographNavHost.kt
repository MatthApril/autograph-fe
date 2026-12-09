package com.example.autograph_fe.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.autograph_fe.ui.screens.auth.LoginRoute
import com.example.autograph_fe.ui.screens.editor.NoteEditorRoute
import com.example.autograph_fe.ui.screens.auth.RegisterRoute
import com.example.autograph_fe.ui.screens.home.HomeRoute
import com.example.autograph_fe.ui.screens.library.FolderDetailRoute
import com.example.autograph_fe.ui.screens.onboarding.OnboardingRoute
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
    startDestination: Destination = Destination.Welcome,
    navController: NavHostController = rememberNavController(),
) {
    // After login, register or guest: onboarding the first time, Home after that
    val enterApp: () -> Unit = {
        val next = if (hasSeenOnboarding) Destination.Home else Destination.Onboarding
        navController.navigate(next) {
            popUpTo(Destination.Welcome) { inclusive = true }   // remove Welcome/Login/Register from history
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {

        composable<Destination.Welcome> {
            WelcomeScreen(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onCreateAccount = { navController.navigate(Destination.Register) },
                onLogIn = { navController.navigate(Destination.Login) },
                onContinueAsGuest = enterApp,
            )
        }

        composable<Destination.Login> {
            LoginRoute(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onLoggedIn = enterApp,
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
            )
        }

        composable<Destination.VerifyEmail> {
            VerifyEmailRoute(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onVerified = { user ->
                    navController.navigate(Destination.Verified(name = user.name)) {
                        // Signed up and logged in: Welcome, Register and Verify are finished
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
                        popUpTo(Destination.Verified) { inclusive = true }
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
                onLogOut = {
                    onLogOut {
                        navController.navigate(Destination.Welcome) {
                            popUpTo(0) { inclusive = true }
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
    }
}
