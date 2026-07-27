package com.floatingbrowser

import android.content.Context
import android.util.DisplayMetrics
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

class FloatingViewManager(
    private val context: Context,
    private val floatingView: View,
    private val params: WindowManager.LayoutParams,
    private val windowManager: WindowManager
) {
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    
    private val displayMetrics = DisplayMetrics().apply {
        windowManager.defaultDisplay.getMetrics(this)
    }

    fun handleDrag(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                initialX = params.x
                initialY = params.y
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                params.x = initialX + (event.rawX - initialTouchX).toInt()
                params.y = initialY + (event.rawY - initialTouchY).toInt()
                windowManager.updateViewLayout(floatingView, params)
                return true
            }
            MotionEvent.ACTION_UP -> {
                val screenWidth = displayMetrics.widthPixels
                val middle = screenWidth / 2
                if (params.x < middle) {
                    params.x = 10
                } else {
                    params.x = screenWidth - floatingView.width - 10
                }
                windowManager.updateViewLayout(floatingView, params)
                return true
            }
        }
        return false
    }

    fun handleResize(event: MotionEvent, initialWidth: Int, initialHeight: Int): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - initialTouchX).toInt()
                val dy = (event.rawY - initialTouchY).toInt()
                params.width = maxOf(400, initialWidth + dx)
                params.height = maxOf(500, initialHeight + dy)
                windowManager.updateViewLayout(floatingView, params)
                return true
            }
        }
        return false
    }
}
