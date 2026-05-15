package com.navigation.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import kotlin.random.Random

import pulsus.navigation.path.*
import pulsus.navigation.transition.*
import pulsus.navigation.ui.*

sealed class Screen {
    data object Home : Screen()
    data class Detail(val id: Int) : Screen() 
    data class DeepPage(val id: Int) : Screen() 
}

enum class AppTab {
    Swipe, Zoom, Stretch
}

val LocalAppNavigator = compositionLocalOf<NavPath<Screen>> {
    error("No AppNavigator provided")
}

val LocalAppTransitionMode = compositionLocalOf<MutableState<NavTransitionType>> {
    error("No TransitionMode provided")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        enableEdgeToEdge()

        setContent {
            MaterialTheme {
                val scope = rememberCoroutineScope()
                
                val path = remember {
                    NavPath<Screen>(scope).apply {
                        push(Screen.Home, NavTransitionType.SwipeRight)
                    }
                }

                val globalTransitionMode = remember {
                    mutableStateOf(NavTransitionType.SwipeRight)
                }
                
                BackHandler(enabled = path.canGoBack) {
                    path.pop()
                }

                CompositionLocalProvider(
                    LocalNavigator provides path,
                    LocalAppNavigator provides path,
                    LocalAppTransitionMode provides globalTransitionMode 
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(), 
                        color = MaterialTheme.colorScheme.background
                    ) {
                        NavDisplay(path = path) { key ->
                            when (key) {
                                is Screen.Home -> {
                                    HomeScreen()
                                }
                                is Screen.Detail -> {
                                    DetailScreen(id = key.id)
                                }
                                is Screen.DeepPage -> {
                                    DeepScreen(id = key.id)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeScreen() {
    var currentTab by remember {
        mutableStateOf(AppTab.Swipe)
    }
    
    var currentMode by LocalAppTransitionMode.current
    val nav = LocalAppNavigator.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF2F2F7))
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp, 
                        end = 16.dp, 
                        top = 24.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "NavigationStack", 
                    fontSize = 28.sp, 
                    fontWeight = FontWeight.Bold, 
                    color = Color.Black
                )
                
                Spacer(
                    modifier = Modifier.height(24.dp)
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(), 
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { 
                            currentTab = AppTab.Swipe
                            currentMode = NavTransitionType.SwipeRight 
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentTab == AppTab.Swipe) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        )
                    ) {
                        Text("Swipe")
                    }
                    
                    Button(
                        onClick = { 
                            currentTab = AppTab.Zoom
                            currentMode = NavTransitionType.Zoom 
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentTab == AppTab.Zoom) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        )
                    ) {
                        Text("Zoom")
                    }
                    
                    Button(
                        onClick = { 
                            currentTab = AppTab.Stretch
                            currentMode = NavTransitionType.StretchUp 
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentTab == AppTab.Stretch) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        )
                    ) {
                        Text("Stretch")
                    }
                }
                
                Spacer(
                    modifier = Modifier.height(24.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (currentTab) {
                    AppTab.Zoom -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(6), 
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp, 
                                end = 16.dp, 
                                bottom = 40.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            )
                        ) {
                            items(
                                count = 60,
                                key = { "grid_item_$it" }
                            ) { index ->
                                HomeGridItem(
                                    index = index,
                                    currentMode = currentMode
                                )
                            }
                        }
                    }
                    AppTab.Swipe -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 16.dp, 
                                    end = 16.dp, 
                                    bottom = 40.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                )
                        ) {
                            SwipeButtonsLayout(nav = nav)
                        }
                    }
                    AppTab.Stretch -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 16.dp, 
                                    end = 16.dp, 
                                    bottom = 40.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                )
                        ) {
                            StretchButtonsLayout(nav = nav)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SwipeButtonsLayout(nav: NavPath<Screen>) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        ActionBox(
            text = "向下滑出", 
            color = Color(0xFF333333), 
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
        ) {
            nav.push(
                item = Screen.Detail(2001),
                type = NavTransitionType.SwipeUp
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 16.dp), 
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ActionBox(
                text = "向右滑出", 
                color = Color(0xFFFF2D55), 
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                nav.push(
                    item = Screen.Detail(2003),
                    type = NavTransitionType.SwipeLeft
                )
            }

            ActionBox(
                text = "向左滑出", 
                color = Color(0xFF34C759), 
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                nav.push(
                    item = Screen.Detail(2004),
                    type = NavTransitionType.SwipeRight
                )
            }
        }

        ActionBox(
            text = "向上滑出", 
            color = Color(0xFF007AFF), 
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
        ) {
            nav.push(
                item = Screen.Detail(2002),
                type = NavTransitionType.SwipeDown
            )
        }
    }
}

@Composable
fun StretchButtonsLayout(nav: NavPath<Screen>) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        NavSharedElement(
            key = "stretch_up_bar", 
            cornerRadius = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                    nav.push(
                        item = Screen.Detail(1001),
                        type = NavTransitionType.StretchUp,
                        sharedKey = "stretch_up_bar"
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF333333)), 
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "向下拉伸",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 16.dp), 
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NavSharedElement(
                key = "stretch_left_bar", 
                cornerRadius = 16.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        nav.push(
                            item = Screen.Detail(1003),
                            type = NavTransitionType.StretchLeft,
                            sharedKey = "stretch_left_bar"
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFF2D55)), 
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "向右拉伸",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            NavSharedElement(
                key = "stretch_right_bar", 
                cornerRadius = 16.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        nav.push(
                            item = Screen.Detail(1004),
                            type = NavTransitionType.StretchRight,
                            sharedKey = "stretch_right_bar"
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF34C759)), 
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "向左拉伸",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        NavSharedElement(
            key = "stretch_down_bar", 
            cornerRadius = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                    nav.push(
                        item = Screen.Detail(1002),
                        type = NavTransitionType.StretchDown,
                        sharedKey = "stretch_down_bar"
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF007AFF)), 
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "向上拉伸",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
fun ActionBox(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun HomeGridItem(index: Int, currentMode: NavTransitionType) {
    val nav = LocalAppNavigator.current
    
    val cornerRadius = remember { 
        if (Random.nextFloat() > 0.3f) {
            27.5.dp
        } else {
            Random.nextInt(4, 16).dp
        }
    }
    
    val bgColor = remember { 
        Color(
            red = Random.nextFloat() * 0.8f + 0.2f,
            green = Random.nextFloat() * 0.8f + 0.2f,
            blue = Random.nextFloat() * 0.8f + 0.2f,
            alpha = 1f
        )
    }

    NavSharedElement(
        key = "hero_to_detail_$index", 
        cornerRadius = cornerRadius,
        modifier = Modifier
            .size(55.dp) 
            .clip(RoundedCornerShape(cornerRadius))
            .clickable { 
                nav.push(
                    item = Screen.Detail(index),
                    type = currentMode,
                    sharedKey = "hero_to_detail_$index"
                ) 
            } 
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$index",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DetailScreen(id: Int) {
    val nav = LocalAppNavigator.current
    val currentMode by LocalAppTransitionMode.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(
                modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars)
            )
            
            Spacer(
                modifier = Modifier.height(60.dp)
            )
            
            val titleText = when (id) {
                1001 -> "向下拉伸"
                1002 -> "向上拉伸"
                1003 -> "向右拉伸"
                1004 -> "向左拉伸"
                2001 -> "向下滑出"
                2002 -> "向上滑出"
                2003 -> "向右滑出"
                2004 -> "向左滑出"
                else -> "参数: $id"
            }
            
            Text(
                text = titleText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(
                modifier = Modifier.height(60.dp)
            )

            NavSharedElement(
                key = "detail_to_deep",
                cornerRadius = 70.dp, 
                modifier = Modifier
                    .size(140.dp)
                    .clip(CircleShape)
                    .clickable { 
                        nav.push(
                            item = Screen.DeepPage(id),
                            type = currentMode,
                            sharedKey = "detail_to_deep"
                        ) 
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF34C759)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "进入第三页",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(
                modifier = Modifier.weight(1f)
            )
            
            val hintText = when (id) {
                1001, 2001 -> "向上滑动返回"
                1002, 2002 -> "向下滑动返回"
                1003, 2003 -> "向左滑动返回"
                1004, 2004 -> "向右滑动返回"
                else -> "侧滑返回"
            }
            
            if (hintText.isNotEmpty()) {
                Text(
                    text = hintText,
                    fontSize = 16.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
            
            OutlinedButton(
                onClick = { 
                    nav.pop() 
                },
                modifier = Modifier.padding(bottom = 40.dp)
            ) {
                Text("返回上一页")
            }
            
            Spacer(
                modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)
            )
        }
    }
}

@Composable
fun DeepScreen(id: Int) {
    val nav = LocalAppNavigator.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "深层页面(第三页)",
                fontSize = 30.sp
            )
            
            Spacer(
                modifier = Modifier.height(40.dp)
            )
            
            OutlinedButton(
                onClick = { 
                    nav.pop() 
                },
                modifier = Modifier.padding(bottom = 40.dp)
            ) {
                Text("返回上一页")
            }
        }
    }
}