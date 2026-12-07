package org.relay.mesh.ui.navigation

sealed class Screen(val route: String, val title: String) {
    object Onboarding : Screen("onboarding", "Welcome to Relay")
    object Permissions : Screen("permissions", "Connectivity & Radios")
    object Home : Screen("home", "Relay")
    object Inbox : Screen("inbox", "Messages")
    object Compose : Screen("compose", "Compose Message")
    object Conversation : Screen("conversation/{convId}", "Conversation") {
        fun createRoute(convId: String) = "conversation/$convId"
    }
    object EmergencySos : Screen("emergency_sos", "Emergency SOS")
    object MeshStatus : Screen("mesh_status", "Nearby Mesh")
    object Bulletins : Screen("bulletins", "Official Bulletins")
    object DeliveryStatus : Screen("delivery_status", "Delivery Tracking")
    object FirstAid : Screen("first_aid", "Offline First Aid")
    object Gateway : Screen("gateway", "Remote Gateway Desk")
    object Settings : Screen("settings", "Diagnostics & Settings")
    object Login : Screen("login", "Device Identity & Login")
}
