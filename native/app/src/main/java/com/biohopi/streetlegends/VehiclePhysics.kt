package com.biohopi.streetlegends

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

data class DriveInput(
    val throttle: Boolean = false,
    val brake: Boolean = false,
    val steering: Float = 0f
)

/**
 * Arcade handling tuned for touch controls:
 * - throttle always moves toward the car's forward direction (+Z at yaw 0)
 * - brake slows the car before engaging reverse
 * - steering is progressive and never snaps at low speed
 * - drag is frame-rate independent
 */
class VehiclePhysics {
    var x = 0f
        private set
    var z = 8f
        private set
    var yaw = 0f
        private set
    var speed = 0f
        private set

    fun update(input: DriveInput, deltaSeconds: Float) {
        val dt = deltaSeconds.coerceIn(0f, 0.033f)

        when {
            input.throttle && speed < 0f ->
                speed = (speed + 18f * dt).coerceAtMost(0f)
            input.throttle ->
                speed = (speed + 12f * dt).coerceAtMost(29f)

            input.brake && speed > 0f ->
                speed = (speed - 24f * dt).coerceAtLeast(0f)
            input.brake ->
                speed = (speed - 10f * dt).coerceAtLeast(-8f)

            else -> speed *= exp(-0.92f * dt)
        }

        if (abs(speed) < 0.025f && !input.throttle && !input.brake) speed = 0f

        val speedRatio = (abs(speed) / 29f).coerceIn(0f, 1f)
        val steeringAuthority = 0.28f + 0.72f * speedRatio
        val reverseSign = if (speed < -0.15f) -1f else 1f
        yaw += input.steering.coerceIn(-1f, 1f) * 1.08f * steeringAuthority * reverseSign * dt

        // The car faces local +Z. At yaw 0, forward is therefore world +Z.
        x += sin(yaw) * speed * dt
        z += cos(yaw) * speed * dt
    }

    fun reset() {
        x = 0f
        z = 8f
        yaw = 0f
        speed = 0f
    }
}
