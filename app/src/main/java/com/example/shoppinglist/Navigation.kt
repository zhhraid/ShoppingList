package com.example.shoppinglist

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.shoppinglist.components.ItemInput
import com.example.shoppinglist.components.SearchInput
import com.example.shoppinglist.components.ShoppingList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.net.URLDecoder
import java.net.URLEncoder

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Profile : Screen("profile", "Profile", Icons.Default.Person)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    object Detail : Screen(
        route = "detail/{itemName}/{itemDetail}",
        title = "Detail",
        icon = Icons.AutoMirrored.Filled.List
    )
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Profile
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavigation() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    var newItemText by rememberSaveable { mutableStateOf("") }
    var newItemDetail by rememberSaveable { mutableStateOf("") }
    val shoppingItems = remember { mutableStateListOf<Pair<String, String>>() }

    var searchQuery by rememberSaveable { mutableStateOf("") }

    val topLevelScreens = listOf(Screen.Home.route, Screen.Profile.route, Screen.Settings.route)
    val isTopLevelScreen = currentRoute in topLevelScreens

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text("Menu", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge)
                HorizontalDivider()
                NavigationDrawerItem(
                    icon = { Icon(Screen.Settings.icon, contentDescription = Screen.Settings.title) },
                    label = { Text(Screen.Settings.title) },
                    selected = currentRoute == Screen.Settings.route,
                    onClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(Screen.Settings.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        val title = when {
                            currentRoute == Screen.Home.route -> "Shopping List"
                            currentRoute == Screen.Profile.route -> "My Profile"
                            currentRoute == Screen.Settings.route -> "Settings"
                            currentRoute?.startsWith("detail/") == true -> "Detail Item"
                            else -> ""
                        }
                        Text(title)
                    },
                    navigationIcon = {
                        if (isTopLevelScreen) {
                            IconButton(onClick = {
                                scope.launch { drawerState.apply { if (isClosed) open() else close() } }
                            }) {
                                Icon(Icons.Default.Menu, contentDescription = "Menu")
                            }
                        } else {
                            IconButton(onClick = { navController.navigateUp() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (isTopLevelScreen) {
                    NavigationBar {
                        val currentDestination = navBackStackEntry?.destination
                        bottomNavItems.forEach { screen ->
                            NavigationBarItem(
                                icon = { Icon(screen.icon, contentDescription = screen.title) },
                                label = { Text(screen.title) },
                                selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                                onClick = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == Screen.Home.route) {
                    FloatingActionButton(
                        onClick = {
                            if (newItemText.isNotBlank()) {
                                // Tambahkan Pair (Nama, Detail) ke list
                                shoppingItems.add(0, newItemText to newItemDetail)
                                scope.launch {
                                    snackbarHostState.showSnackbar("'$newItemText' ditambahkan")
                                }
                                newItemText = ""
                                newItemDetail = ""
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Item")
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { fadeIn(animationSpec = tween(300)) },
                exitTransition = { fadeOut(animationSpec = tween(300)) }
            ) {
                composable(Screen.Home.route) {
                    ShoppingListApp(
                        newItemText = newItemText,
                        onNewItemTextChange = { newItemText = it },

                        newItemDetail = newItemDetail,
                        onNewItemDetailChange = { newItemDetail = it },

                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },

                        shoppingItems = shoppingItems,

                        onItemClick = { item ->
                            // Encode nama dan detail agar aman untuk URL
                            val encodedName = URLEncoder.encode(item.first, "UTF-8")
                            val encodedDetail = URLEncoder.encode(item.second, "UTF-8")
                            navController.navigate("detail/$encodedName/$encodedDetail")
                        }
                    )
                }
                composable(Screen.Profile.route) { ProfileScreen() }
                composable(Screen.Settings.route) { SettingsScreen() }
                composable(
                    route = "detail/{itemName}/{itemDetail}",
                    arguments = listOf(
                        navArgument("itemName") { type = NavType.StringType },
                        navArgument("itemDetail") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val itemName = backStackEntry.arguments?.getString("itemName")?.let {
                        URLDecoder.decode(it, "UTF-8")
                    }
                    val itemDetail = backStackEntry.arguments?.getString("itemDetail")?.let {
                        URLDecoder.decode(it, "UTF-8")
                    }
                    ItemDetailScreen(itemName = itemName, itemDetail = itemDetail)
                }
            }
        }
    }
}

@Composable
fun ShoppingListApp(
    newItemText: String,
    onNewItemTextChange: (String) -> Unit,
    newItemDetail: String,
    onNewItemDetailChange: (String) -> Unit,

    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    shoppingItems: List<Pair<String, String>>,
    onItemClick: (Pair<String, String>) -> Unit
) {

    // --- Tipe data filter berubah ---
    val filteredItems = if (searchQuery.isBlank()) {
        shoppingItems
    } else {
        shoppingItems.filter { it.first.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        ItemInput(
            text = newItemText,
            onTextChange = onNewItemTextChange
        )

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = newItemDetail,
            onValueChange = onNewItemDetailChange,
            label = { Text("Details (optional)") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))
        SearchInput(
            query = searchQuery,
            onQueryChange = onSearchQueryChange
        )
        Spacer(modifier = Modifier.height(16.dp))

        ShoppingList(
            items = filteredItems,
            onItemClick = onItemClick
        )
    }
}