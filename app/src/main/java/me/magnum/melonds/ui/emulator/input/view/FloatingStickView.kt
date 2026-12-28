package me.magnum.melonds.ui.emulator.input.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import me.magnum.melonds.domain.model.Input
import me.magnum.melonds.domain.model.input.FloatingStickConfiguration
import me.magnum.melonds.ui.emulator.input.FloatingStickGesture
import me.magnum.melonds.ui.emulator.input.IInputListener
import me.magnum.melonds.ui.emulator.input.TimedKeyPresser

/**
 * Covers the whole layout, below every other component. It only receives the touches that nothing else wants, i.e. those on empty areas and on the non-touch screen. Dragging
 * moves a stick that is centred where the finger landed, and a quick tap presses A.
 */
@SuppressLint("ViewConstructor")
class FloatingStickView(
    context: Context,
    private val configuration: FloatingStickConfiguration,
    private val inputListener: IInputListener,
    private val isHapticFeedbackEnabled: Boolean,
) : View(context) {

    companion object {
        private const val DEAD_ZONE_DP = 12f
        private const val RADIUS_DP = 52f
        private const val KNOB_RADIUS_DP = 24f
        private const val TAP_TIMEOUT_MS = 300L
        private const val MINIMUM_KEY_HOLD_MS = 70L
        /** Quick flicks, which are normally used to navigate menus, must not press B */
        private const val RUN_DELAY_MS = 200L
    }

    private val density = resources.displayMetrics.density
    private val stickRadius = RADIUS_DP * density
    private val knobRadius = KNOB_RADIUS_DP * density

    private val gesture = FloatingStickGesture(
        deadZone = DEAD_ZONE_DP * density,
        radius = stickRadius,
        tapTimeoutMs = TAP_TIMEOUT_MS,
        allowDiagonals = configuration.allowDiagonals,
    )
    private val scheduler = object : TimedKeyPresser.Scheduler {
        private val handler = Handler(Looper.getMainLooper())

        override fun now() = SystemClock.uptimeMillis()

        override fun schedule(delayMs: Long, action: Runnable) {
            handler.postDelayed(action, delayMs)
        }

        override fun cancel(action: Runnable) {
            handler.removeCallbacks(action)
        }
    }
    private val keyPresser = TimedKeyPresser(
        minimumHoldMs = MINIMUM_KEY_HOLD_MS,
        scheduler = scheduler,
        onPress = inputListener::onKeyPress,
        onRelease = inputListener::onKeyReleased,
    )

    private var pointerId = MotionEvent.INVALID_POINTER_ID
    private var pressedDirections: Set<Input> = emptySet()
    private var wasFullyPushed = false
    private var isRunning = false
    private val startRunning = Runnable {
        isRunning = true
        keyPresser.press(Input.B)
        performHaptic(HapticFeedbackConstants.CLOCK_TICK)
        invalidate()
    }

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(150, 80, 80, 80)
    }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 200, 200, 200)
    }
    private val runningKnobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                requestUnbufferedDispatch(event)
                pointerId = event.getPointerId(0)
                gesture.onDown(event.x, event.y, event.eventTime)
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(pointerId)
                if (index != -1) {
                    gesture.onMove(event.getX(index), event.getY(index))
                    updateDirections()
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (event.getPointerId(event.actionIndex) == pointerId) {
                    finishGesture(event.eventTime)
                }
            }
            MotionEvent.ACTION_UP -> finishGesture(event.eventTime)
            MotionEvent.ACTION_CANCEL -> cancelGesture()
        }
        return true
    }

    private fun finishGesture(time: Long) {
        val isTap = gesture.onUp(time)
        pointerId = MotionEvent.INVALID_POINTER_ID
        updateDirections()

        if (isTap && configuration.isTapToAEnabled) {
            keyPresser.tap(Input.A)
            performHaptic(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    private fun cancelGesture() {
        gesture.onCancel()
        pointerId = MotionEvent.INVALID_POINTER_ID
        pressedDirections = emptySet()
        updateRunning()
        keyPresser.releaseAll()
        invalidate()
    }

    private fun updateDirections() {
        invalidate()
        if (!configuration.isStickEnabled) return

        updateRunning()
        val newDirections = gesture.directions
        if (newDirections == pressedDirections) return

        (pressedDirections - newDirections).forEach { keyPresser.release(it) }
        (newDirections - pressedDirections).forEach { keyPresser.press(it) }
        if (newDirections.isNotEmpty()) {
            performHaptic(HapticFeedbackConstants.CLOCK_TICK)
        }
        pressedDirections = newDirections
    }

    private fun updateRunning() {
        val isFullyPushed = configuration.runWhenFullyPushed && gesture.isFullyPushed
        if (isFullyPushed == wasFullyPushed) return

        wasFullyPushed = isFullyPushed
        if (isFullyPushed) {
            scheduler.schedule(RUN_DELAY_MS, startRunning)
        } else {
            scheduler.cancel(startRunning)
            if (isRunning) {
                isRunning = false
                keyPresser.release(Input.B)
            }
        }
    }

    private fun performHaptic(type: Int) {
        if (isHapticFeedbackEnabled) {
            performHapticFeedback(type)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!configuration.isStickEnabled || !gesture.isDragging) return

        canvas.drawCircle(gesture.centerX, gesture.centerY, stickRadius, basePaint)
        canvas.drawCircle(gesture.pointerX, gesture.pointerY, knobRadius, if (isRunning) runningKnobPaint else knobPaint)
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        // This can be called by the parent class' constructor, before the properties are initialised
        if (visibility != VISIBLE && isAttachedToWindow) {
            cancelGesture()
        }
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) {
            cancelGesture()
        }
    }

    override fun onDetachedFromWindow() {
        cancelGesture()
        super.onDetachedFromWindow()
    }
}
