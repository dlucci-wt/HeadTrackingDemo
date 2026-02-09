package com.example.headtrackingcomposedemo.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.google.ar.core.AugmentedFace
import io.github.sceneview.collision.Vector3
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

class MainViewModel : ViewModel() {

    private var faceTrackingJob: Job? = null

    private var backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var uiScope = CoroutineScope(Dispatchers.Main)

    private var oldVector: Vector3? = null

    private val liveAdjustedVector = MutableStateFlow<Vector3?>(null)
    val adjustedVector : StateFlow<Vector3?> = liveAdjustedVector

    private val livePointerLocation = MutableStateFlow(Offset(0f, 0f))
    val pointerLocation : StateFlow<Offset> = livePointerLocation

    private var actionJob : Job? = null

    var uiJob : Job? = null

    val sensitivity = 0.15f

    private val delayTime = 50L

    @Volatile var selectedRect : Rect? = null

    val rectMap = mutableMapOf<Rect, () -> Unit>()

    @Volatile var mutex = Mutex()

    var buttonColor = mutableStateOf(Color.Red)

    fun onSceneUpdate(augmentedFaces: Collection<AugmentedFace>) {
        if(augmentedFaces.isEmpty())
            return
        augmentedFaces.first().let { augmentedFace ->
            faceTrackingJob = backgroundScope.launch {
                val posi = augmentedFace.getRegionPose(AugmentedFace.RegionType.NOSE_TIP)
                val zAxis = posi.zAxis
                val x = zAxis[0]
                val y = zAxis[1]
                val z = -zAxis[2]

                when (oldVector) {
                    null -> {
                        oldVector = Vector3(x, y, z)
                        liveAdjustedVector.update {  oldVector }
                    }

                    else -> {
                        val adjustedVector = Vector3.lerp(oldVector, Vector3(x, y, z), sensitivity)
                        liveAdjustedVector.update {  adjustedVector }
                        oldVector = adjustedVector
                    }
                }
            }
        }
    }

    fun onScreenPointAvailable(screenPoint : Vector3) {
        livePointerLocation.value = Offset(screenPoint.x , screenPoint.y+0.1f)
    }

    fun convertCoordSystems(vector: Vector3, screenHeightPx: Float, screenWidthPx: Float) : Offset {
        val pixelX = (vector.x + 1.0f) * 0.5f * screenWidthPx
        val pixelY = (1.0f - vector.y) * 0.5f * screenHeightPx
        return Offset(pixelX, pixelY)
    }

    fun interset(offset: Offset) : Map<Rect, () -> Unit> {
        val result = rectMap
            .filter {
                it.key.contains(offset)
            }
        return result
    }

    fun handleClick(rect: Map<Rect, () -> Unit>) {
        if(rect.isNotEmpty() || !mutex.isLocked) {
            selectedRect = rect.keys.first()
            actionJob?.cancel()
            uiJob?.cancel()
            actionJob = backgroundScope.launch {
                if(mutex.tryLock()) {
                    delay(delayTime)
                        if(uiJob?.isActive != true) {
                            uiJob = uiScope.launch {
                                rect[selectedRect]?.invoke()
                                selectedRect = null
                            }
                        }

                }
            }
        } else {
            actionJob?.cancel()
            selectedRect = null
        }
    }
}

/**
 * derived state to check if in bounds
 *
 * split intersect into two methods.  see about adding a mutex lock around coroutine
 */

//derived state to check if in bounds
//split inters
