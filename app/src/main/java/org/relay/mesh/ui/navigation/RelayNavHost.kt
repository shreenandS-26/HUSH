package org.relay.mesh.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import org.relay.mesh.ui.screens.BulletinsScreen
import org.relay.mesh.ui.screens.ComposeScreen
import org.relay.mesh.ui.screens.ConversationScreen
import org.relay.mesh.ui.screens.DeliveryStatusScreen
import org.relay.mesh.ui.screens.EmergencySosScreen
import org.relay.mesh.ui.screens.FirstAidScreen
import org.relay.mesh.ui.screens.GatewayScreen
import org.relay.mesh.ui.screens.HomeScreen
import org.relay.mesh.ui.screens.InboxScreen
import org.relay.mesh.ui.screens.LoginScreen
import org.relay.mesh.ui.screens.MeshStatusScreen
import org.relay.mesh.ui.screens.OnboardingScreen
import org.relay.mesh.ui.screens.PermissionsScreen
import org.relay.mesh.ui.screens.SettingsScreen
import org.relay.mesh.ui.theme.EmergencyRed
import org.relay.mesh.ui.theme.RelayNavyBlue
import org.relay.mesh.ui.viewmodel.MainViewModel

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val isCritical: Boolean = false
)

val BOTTOM_NAV_ITEMS = listOf(
    BottomNavItem(Screen.Home.route, "Home", Icons.Default.Dashboard),
    BottomNavItem(Screen.Inbox.route, "Messages", Icons.Default.MailOutline),
    BottomNavItem(Screen.EmergencySos.route, "SOS", Icons.Default.Emergency, isCritical = true),
    BottomNavItem(Screen.MeshStatus.route, "Mesh", Icons.Default.Sensors),
    BottomNavItem(Screen.Bulletins.route, "Bulletins", Icons.Default.Shield)
)

@Composable
fun RelayNavHost(
    navController: NavHostController,
    viewModel: MainViewModel
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = BOTTOM_NAV_ITEMS.any { it.route == currentRoute }

    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = context.getSharedPreferences("relay_prefs", android.content.Context.MODE_PRIVATE)
    val displayName = prefs.getString("display_name", null)
    val hasCustomUsername = !displayName.isNullOrBlank() && !displayName.startsWith("Relay-")

    val hasPermissions = androidx.compose.runtime.remember {
        org.relay.mesh.core.permissions.PermissionManager.isAllPermissionsGranted(context)
    }

    val initialRoute = when {
        !hasPermissions -> Screen.Permissions.route
        !hasCustomUsername -> Screen.Login.route
        else -> Screen.Home.route
    }

    val activeAlert by viewModel.activeAlert.collectAsState()

    if (activeAlert != null) {
        val alert = activeAlert!!
        AlertDialog(
            onDismissRequest = { viewModel.dismissAlert() },
            containerColor = Color(0xFF0F172A),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
            title = {
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Emergency,
                        contentDescription = null,
                        tint = if (alert.isSos) EmergencyRed else Color(0xFF38BDF8),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = alert.title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = if (alert.isSos) EmergencyRed else Color(0xFF38BDF8)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Sender pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E293B), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Sender: ", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = Color(0xFF94A3B8))
                        Text(text = alert.sender, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    }

                    // Prominent Location Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x33DC2626), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0x66EF4444), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "📍 SENDER'S LOCATION",
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = Color(0xFFFCA5A5),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.padding(vertical = 2.dp))
                            Text(
                                text = alert.senderLocation,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        }
                    }

                    // Message Details Body
                    Text(
                        text = alert.text,
                        fontSize = 13.sp,
                        color = Color(0xFFE2E8F0),
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissAlert()
                        navController.navigate(Screen.Inbox.route)
                    }
                ) {
                    Text("VIEW MESSAGES", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.dismissAlert() }
                ) {
                    Text("MUTE SIREN & DISMISS", color = EmergencyRed, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = Color(0xFF0B111E)
                ) {
                    BOTTOM_NAV_ITEMS.forEach { item ->
                        val isSelected = currentRoute == item.route
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (item.isCritical) EmergencyRed else (if (isSelected) Color(0xFF38BDF8) else Color(0xFF64748B))
                                )
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected || item.isCritical) FontWeight.Bold else FontWeight.Normal,
                                    color = if (item.isCritical) EmergencyRed else (if (isSelected) Color(0xFF38BDF8) else Color(0xFF64748B))
                                )
                            },
                            selected = isSelected,
                            onClick = {
                                if (currentRoute != item.route) {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = if (item.isCritical) Color(0x33DC2626) else Color(0x2238BDF8)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = initialRoute,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onContinue = { navController.navigate(Screen.Permissions.route) }
                )
            }

            composable(Screen.Permissions.route) {
                PermissionsScreen(
                    viewModel = viewModel,
                    onComplete = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Permissions.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Login.route) {
                LoginScreen(
                    viewModel = viewModel,
                    onLoginComplete = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToSos = { navController.navigate(Screen.EmergencySos.route) },
                    onNavigateToMesh = { navController.navigate(Screen.MeshStatus.route) },
                    onNavigateToBulletins = { navController.navigate(Screen.Bulletins.route) },
                    onNavigateToCompose = { navController.navigate(Screen.Compose.route) },
                    onNavigateToFirstAid = { navController.navigate(Screen.FirstAid.route) },
                    onNavigateToGateway = { navController.navigate(Screen.Gateway.route) },
                    onNavigateToMessage = { convId -> navController.navigate(Screen.Conversation.createRoute(convId)) },
                    onNavigateToLogin = { navController.navigate(Screen.Login.route) }
                )
            }

            composable(Screen.Inbox.route) {
                InboxScreen(
                    viewModel = viewModel,
                    onNavigateToCompose = { navController.navigate(Screen.Compose.route) },
                    onNavigateToConversation = { convId -> navController.navigate(Screen.Conversation.createRoute(convId)) }
                )
            }

            composable(Screen.Compose.route) {
                ComposeScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.Conversation.route,
                arguments = listOf(navArgument("convId") { type = NavType.StringType })
            ) { backStackEntry ->
                val convId = backStackEntry.arguments?.getString("convId") ?: "public"
                ConversationScreen(
                    convId = convId,
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.EmergencySos.route) {
                EmergencySosScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.MeshStatus.route) {
                MeshStatusScreen(
                    viewModel = viewModel
                )
            }

            composable(Screen.Bulletins.route) {
                BulletinsScreen(
                    viewModel = viewModel
                )
            }

            composable(Screen.DeliveryStatus.route) {
                DeliveryStatusScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.FirstAid.route) {
                FirstAidScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Gateway.route) {
                GatewayScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToLogin = { navController.navigate(Screen.Login.route) }
                )
            }
        }
    }
}
