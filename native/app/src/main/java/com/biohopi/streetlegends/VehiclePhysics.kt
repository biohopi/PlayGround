package com.biohopi.streetlegends

import com.badlogic.gdx.math.MathUtils
import kotlin.math.cos
import kotlin.math.sin

data class DriveInput(
    val throttle: Boolean = false,
    val brake: Boolean = false,
    val steering: Float = 0f
)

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
        val dt = deltaSeconds.coerceIn(0f, 0.04f)

        when {
            input.throttle && speed < 0f -> speed = (speed + 10f * dt).coerceAtMost(0f)
            input.throttle -> speed += 17f * dt
            input.brake && speed > 0f -> speed = (speed - 26f * dt).coerceAtLeast(0f)
            input.brake -> speed -= 11f * dt
            else -> speed *= (1f - 0.72f * dt)
        }

        speed = MathUtils.clamp(speed, -9f, 36f)
        val grip = (kotlin.math.abs(speed) / 7f).coerceIn(0f, 1f)
        yaw += input.steering.coerceIn(-1f, 1f) * grip *
            if (speed >= 0f) 1.45f * dt else -1.45f * dt

        x += sin(yaw) * speed * dt
        z -= cos(yaw) * speed * dt
    }

    fun reset() {
        x = 0f
        z = 8f
        yaw = 0f
        speed = 0f
    }
}
