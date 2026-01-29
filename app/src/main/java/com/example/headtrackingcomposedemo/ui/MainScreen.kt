package com.example.headtrackingcomposedemo.ui

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.example.headtrackingcomposedemo.viewmodel.MainViewModel
import com.google.ar.core.AugmentedFace
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.Session
import io.github.sceneview.ar.ARScene
import io.github.sceneview.ar.rememberARCameraNode
import io.github.sceneview.rememberEngine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.EnumSet

val RADIUS = 32f

@Composable
fun MainScreen() {

    val viewModel = remember { MainViewModel() }

    val context = LocalContext.current

    VocableARScene(
        { session, frame ->
            viewModel.onSceneUpdate(session.getAllTrackables(AugmentedFace::class.java))
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Green),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Button(
            modifier = Modifier
                .onGloballyPositioned { coordinates ->
                    val rect = Rect(coordinates.positionOnScreen(), coordinates.size.toSize())
                    viewModel.rectMap[rect] =
                        {
                            Log.d("MainScreen", "handleClick(${rect}) called.")
                            viewModel.buttonColor.value = Color.Green
                        }
                }
                .onFocusChanged { focusState ->
                    Log.d(
                        "EIFLE",
                        "focus state is ${focusState.isFocused}"
                    )
                }
                .selectable(true, onClick = { Log.d("EIFLE", "click") }),
            onClick = {},
            colors = ButtonColors(contentColor = Color.Black,  disabledContentColor = Color.LightGray, disabledContainerColor = Color.Gray, containerColor = viewModel.buttonColor.value)
        ) {
            Text("This is my button.\nIt is a nice button")
        }
    }

    Pointer(viewModel)
}

@Composable
fun VocableARScene(function: (Session, Frame) -> Unit) {

    val engine = rememberEngine()
    val cameraNode = rememberARCameraNode(engine)

    ARScene(
        sessionFeatures = EnumSet.of(Session.Feature.FRONT_CAMERA),
        sessionConfiguration = { session, config ->
            config.augmentedFaceMode = Config.AugmentedFaceMode.MESH3D
            session.configure(config)
        },
        onSessionUpdated = { session, frame ->
            function(session, frame)
        },
        cameraNode = cameraNode
    )
}

@Composable
fun Pointer(viewModel: MainViewModel) {
    val vectorPosition by viewModel.adjustedVector.collectAsState()
    val pointerLocation by viewModel.pointerLocation.collectAsState()

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current

    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    LaunchedEffect(Unit) {
        snapshotFlow { vectorPosition }
            .map { v ->
                v?.let {
                    viewModel.onScreenPointAvailable(it)
                    viewModel.convertCoordSystems(it, screenHeightPx, screenWidthPx)
                }
            }
            .map { offset -> offset?.let { viewModel.interset(it).keys.firstOrNull() } }
            .distinctUntilChanged()
            .collect { hoveredRect ->
                if (hoveredRect != null && !hoveredRect.isEmpty) {
                    Log.d("MainScreen", "hovered rect = ($hoveredRect).")
                    viewModel.handleClick(
                        mapOf(
                            hoveredRect to (viewModel.rectMap[hoveredRect] ?: {})
                        )
                    )
                } else {
                    Log.d("MainScreen", "Outside of hovered rect = ($hoveredRect).")
                    viewModel.buttonColor.value = Color.Red
                    viewModel.selectedRect = null
                    viewModel.uiJob?.cancel()
                    if (viewModel.mutex.isLocked)
                        viewModel.mutex.unlock()
                }
            }
    }

    PointerCompose(pointerLocation)
}

@Composable
fun PointerCompose(offset: Offset) {

    Canvas(modifier = Modifier.fillMaxSize()) {

        val centerX = size.width / 2f
        val centerY = size.height / 2f

        val x = (centerX + (-offset.x * centerX)).coerceIn(RADIUS, size.width - RADIUS)
        val y = (centerY + (-offset.y * centerY)).coerceIn(RADIUS, size.height - RADIUS)

        drawCircle(
            color = Color.Red,
            radius = RADIUS,
            center = Offset(x, y)
        )

    }
}


