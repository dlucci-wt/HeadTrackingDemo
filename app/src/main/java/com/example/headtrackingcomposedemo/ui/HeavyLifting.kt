package com.example.headtrackingcomposedemo.ui

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

class HoverDetectionState {
    private val _composableBounds = mutableStateMapOf<String, Rect>()

    val composableBounds: Map<String, Rect> = _composableBounds

    fun isPointerOver(position: Offset, id: String? = null) =
        if (id != null) {
            _composableBounds[id]?.contains(position) == true
        } else {
            _composableBounds.values.any { it.contains(position) }
        }

    fun getHoveredComposable(position: Offset) =
        _composableBounds.entries.find { (_, bounds) ->
            bounds.contains(position)
        }
}


