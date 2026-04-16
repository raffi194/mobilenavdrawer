package com.example.navigationdrawer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.example.navigationdrawer.model.*
import com.example.navigationdrawer.ui.theme.NavigationDrawerTheme
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
            })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NavigationDrawerTheme {
                MainApp(this)
            }
        }
    }

    suspend fun searchImages(limit: Int): List<ImageResultData> = withContext(Dispatchers.IO) {
        client.get("https://api.thecatapi.com/v1/images/search") {
            url {
                parameter("limit", limit)
            }
        }.body()
    }
}

@Composable
fun MainApp(activity: MainActivity) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigationDrawerItems = listOf(
        NavigationDrawer.Home,
        NavigationDrawer.Shopping,
        NavigationDrawer.Favorites,
        NavigationDrawer.Calendar,
        NavigationDrawer.Bin
    )

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(256.dp)) {
                Box(
                    modifier = Modifier.width(256.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        modifier = Modifier.width(120.dp),
                        painter = painterResource(id = R.drawable.ic_launcher_background),
                        contentDescription = "Logo Background"
                    )
                    Image(
                        modifier = Modifier.padding(16.dp),
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "Logo Foreground"
                    )
                }

                navigationDrawerItems.forEach { item ->
                    val isSelected = currentDestination?.hasRoute(item.route::class) == true
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label) },
                        selected = isSelected,
                        onClick = {
                            navController.navigate(item.route) {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                            }
                            coroutineScope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        }
    ) {
        NavigationDrawerHost(activity, coroutineScope, drawerState, navController)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationDrawerHost(
    activity: MainActivity,
    coroutineScope: CoroutineScope,
    drawerState: DrawerState,
    navController: NavHostController
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Navigation Drawer") },
                modifier = Modifier.statusBarsPadding(),
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        coroutineScope.launch { drawerState.open() }
                    }) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menu")
                    }
                }
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding),
            startDestination = Destination.Home
        ) {
            composable<Destination.Home> { 
                var imageUrl by remember { mutableStateOf("") }
                var status by remember { mutableStateOf("Loading...") }
                
                LaunchedEffect(Unit) {
                    try {
                        val results = activity.searchImages(1)
                        if (results.isNotEmpty()) {
                            imageUrl = results[0].imageUrl
                            status = ""
                        } else {
                            status = "No results found"
                        }
                    } catch (e: Exception) {
                        status = "Error: ${e.message}"
                    }
                }
                
                if (imageUrl.isNotEmpty()) {
                    LoadedImage(
                        imageUrl = imageUrl,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(status)
                        }
                    }
                }
            }
            composable<Destination.Shopping> { ContentScreen(Destination.Shopping.label) }
            composable<Destination.Favorites> { ContentScreen(Destination.Favorites.label) }
            composable<Destination.Calendar> { ContentScreen(Destination.Calendar.label) }
            composable<Destination.Bin> { ContentScreen(Destination.Bin.label) }
        }
    }
}

@Composable
fun RawJsonScreen(contents: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopStart
    ) {
        Text(
            text = contents,
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
