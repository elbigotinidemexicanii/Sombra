package com.example.ui.components

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.GraphicsQuality
import com.example.core.SceneRenderState
import com.example.engine3d.SombraGLRenderer
import com.example.game.StoryScript

@SuppressLint("ClickableViewAccessibility")
@Composable
fun SombraGameSurface(
    scene: SceneRenderState,
    graphicsQuality: GraphicsQuality,
    allowLookDrag: Boolean,
    onCameraDrag: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val renderer = remember(scene) { SombraGLRenderer(scene, StoryScript.frames) }

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(glView) {
        onDispose {
            glView.onPause()
            glView.queueEvent { renderer.release() }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = {
            var lastX = 0f
            var lastY = 0f
            glView.setOnTouchListener { _, event ->
                if (!allowLookDrag) return@setOnTouchListener false
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        lastX = event.x
                        lastY = event.y
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.x - lastX
                        val dy = event.y - lastY
                        lastX = event.x
                        lastY = event.y
                        onCameraDrag(dx, dy)
                        true
                    }
                    else -> false
                }
            }
            glView
        },
        update = { view ->
            val scale = graphicsQuality.resolutionScale
            val w = view.width
            val h = view.height
            if (w > 0 && h > 0 && scale < 0.99f) {
                val targetW = (w * scale).toInt().coerceAtLeast(480)
                val targetH = (h * scale).toInt().coerceAtLeast(270)
                val tag = targetW * 10000 + targetH
                if (view.tag != tag) {
                    view.tag = tag
                    view.holder.setFixedSize(targetW, targetH)
                }
            } else if (w > 0 && h > 0 && view.tag != -1) {
                view.tag = -1
                view.holder.setSizeFromLayout()
            }
        },
    )
}
