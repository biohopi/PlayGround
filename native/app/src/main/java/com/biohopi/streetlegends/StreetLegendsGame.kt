package com.biohopi.streetlegends

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.graphics.VertexAttributes
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector3
import kotlin.math.cos
import kotlin.math.sin

/** Native Kotlin game loop; libGDX renders through the Android OpenGL ES surface. */
class StreetLegendsGame : ApplicationAdapter() {
    private lateinit var camera: PerspectiveCamera
    private lateinit var modelBatch: ModelBatch
    private lateinit var environment: Environment
    private lateinit var shapeRenderer: ShapeRenderer
    private lateinit var spriteBatch: SpriteBatch
    private lateinit var font: BitmapFont

    private val physics = VehiclePhysics()
    private val staticWorld = mutableListOf<ModelInstance>()
    private val disposableModels = mutableListOf<Model>()
    private lateinit var cubeModel: Model
    private lateinit var wheelModel: Model
    private lateinit var coneModel: Model
    private lateinit var body: ModelInstance
    private lateinit var cabin: ModelInstance
    private lateinit var wheels: List<ModelInstance>

    private var started = false
    private var paused = false
    private val cameraTarget = Vector3()
    private val cameraPosition = Vector3()
    private val palette = listOf(
        Color(0.56f, 0.61f, 0.58f, 1f),
        Color(0.68f, 0.62f, 0.52f, 1f),
        Color(0.48f, 0.56f, 0.59f, 1f),
        Color(0.72f, 0.69f, 0.61f, 1f),
        Color(0.53f, 0.52f, 0.48f, 1f)
    )

    override fun create() {
        modelBatch = ModelBatch()
        shapeRenderer = ShapeRenderer()
        spriteBatch = SpriteBatch()
        font = BitmapFont()
        font.data.setScale(1.05f)

        camera = PerspectiveCamera(
            67f,
            Gdx.graphics.width.toFloat().coerceAtLeast(1f),
            Gdx.graphics.height.toFloat().coerceAtLeast(1f)
        )
        camera.near = 0.1f
        camera.far = 320f

        environment = Environment().apply {
            set(ColorAttribute(ColorAttribute.AmbientLight, 0.72f, 0.76f, 0.73f, 1f))
            add(DirectionalLight().set(0.92f, 0.88f, 0.78f, -0.45f, -1f, -0.35f))
        }

        buildModels()
        buildCity()
        buildCar()
        resizeCamera()
    }

    private fun buildModels() {
        val builder = ModelBuilder()
        val usage = (VertexAttributes.Usage.Position or VertexAttributes.Usage.Normal).toLong()
        cubeModel = builder.createBox(
            1f, 1f, 1f,
            Material(ColorAttribute.createDiffuse(Color.WHITE)),
            usage
        )
        wheelModel = builder.createCylinder(
            1f, 1f, 1f, 12,
            Material(ColorAttribute.createDiffuse(Color(0.07f, 0.08f, 0.08f, 1f))),
            usage
        )
        coneModel = builder.createCone(
            1.8f, 3.8f, 1.8f, 6,
            Material(ColorAttribute.createDiffuse(Color(0.24f, 0.39f, 0.28f, 1f))),
            usage
        )
        disposableModels.add(cubeModel)
        disposableModels.add(wheelModel)
        disposableModels.add(coneModel)
    }

    private fun addBox(
        x: Float, y: Float, z: Float,
        width: Float, height: Float, depth: Float,
        color: Color
    ) {
        val instance = ModelInstance(cubeModel)
        instance.materials[0].set(ColorAttribute.createDiffuse(color))
        instance.transform.setToTranslationAndScaling(x, y, z, width, height, depth)
        staticWorld.add(instance)
    }

    private fun buildCity() {
        addBox(0f, -0.22f, 0f, 230f, 0.35f, 230f, Color(0.31f, 0.40f, 0.29f, 1f))
        val asphalt = Color(0.16f, 0.19f, 0.20f, 1f)
        val lane = Color(0.73f, 0.70f, 0.57f, 1f)

        for (grid in -2..2) {
            val offset = grid * 42f
            addBox(offset, -0.035f, 0f, 10f, 0.08f, 230f, asphalt)
            addBox(0f, -0.03f, offset, 230f, 0.08f, 10f, asphalt)
            addBox(offset, 0.013f, 0f, 0.10f, 0.025f, 220f, lane)
            addBox(0f, 0.014f, offset, 220f, 0.025f, 0.10f, lane)
        }

        for (gx in -2..1) {
            for (gz in -2..1) {
                val cx = gx * 42f + 21f
                val cz = gz * 42f + 21f
                addBuilding(cx - 9f, cz - 9f, 7.5f, 13f, 8f, palette[(gx - gz + 10) % palette.size])
                addBuilding(cx + 9f, cz + 9f, 9f, 18f, 9f, palette[(gx + gz + 12).mod(palette.size)])
                if ((gx + gz) % 2 == 0) {
                    addBuilding(cx + 9f, cz - 10f, 6f, 9f, 7f, palette[(gx * 2 - gz + 20).mod(palette.size)])
                }
            }
        }

        for (i in -2..2) {
            for (side in listOf(-1f, 1f)) {
                val x = i * 42f + side * 8.5f
                for (z in -84..84 step 28) {
                    val trunk = ModelInstance(cubeModel)
                    trunk.materials[0].set(ColorAttribute.createDiffuse(Color(0.29f, 0.22f, 0.15f, 1f)))
                    trunk.transform.setToTranslationAndScaling(x, 1.05f, z.toFloat(), 0.45f, 2.1f, 0.45f)
                    staticWorld.add(trunk)

                    val crown = ModelInstance(coneModel)
                    crown.transform.setToTranslation(x, 3.7f, z.toFloat())
                    staticWorld.add(crown)
                }
            }
        }
    }

    private fun addBuilding(x: Float, z: Float, width: Float, height: Float, depth: Float, color: Color) {
        addBox(x, height / 2f, z, width, height, depth, color)
        addBox(x, height + 0.08f, z, width * 0.9f, 0.16f, depth * 0.9f, Color(0.14f, 0.18f, 0.19f, 1f))
    }

    private fun buildCar() {
        body = ModelInstance(cubeModel).also {
            it.materials[0].set(ColorAttribute.createDiffuse(Color(0.62f, 0.84f, 0.22f, 1f)))
        }
        cabin = ModelInstance(cubeModel).also {
            it.materials[0].set(ColorAttribute.createDiffuse(Color(0.13f, 0.24f, 0.28f, 1f)))
        }
        wheels = List(4) { ModelInstance(wheelModel) }
        updateCarTransforms()
    }

    private fun updateCarTransforms() {
        val x = physics.x
        val z = physics.z
        val yawDegrees = physics.yaw * MathUtils.radiansToDegrees

        body.transform.idt()
            .translate(x, 0.72f, z)
            .rotate(Vector3.Y, yawDegrees)
            .scale(2f, 0.66f, 4.1f)

        cabin.transform.idt()
            .translate(x, 1.28f, z)
            .rotate(Vector3.Y, yawDegrees)
            .translate(0f, 0f, 0.18f)
            .scale(1.48f, 0.68f, 1.72f)

        val localWheels = listOf(
            Pair(-0.92f, -1.32f), Pair(0.92f, -1.32f),
            Pair(-0.92f, 1.32f), Pair(0.92f, 1.32f)
        )
        localWheels.forEachIndexed { index, local ->
            val lx = local.first
            val lz = local.second
            val wx = x + cos(physics.yaw) * lx + sin(physics.yaw) * lz
            val wz = z - sin(physics.yaw) * lx + cos(physics.yaw) * lz
            wheels[index].transform.idt()
                .translate(wx, 0.4f, wz)
                .rotate(Vector3.Y, yawDegrees)
                .rotate(Vector3.Z, 90f)
                .scale(0.42f, 0.24f, 0.42f)
        }
    }

    override fun resize(width: Int, height: Int) {
        resizeCamera()
    }

    private fun resizeCamera() {
        val width = Gdx.graphics.width.toFloat().coerceAtLeast(1f)
        val height = Gdx.graphics.height.toFloat().coerceAtLeast(1f)
        camera.viewportWidth = width
        camera.viewportHeight = height
        camera.fieldOfView = 67f
        camera.update()
    }

    private fun readTouchInput(): DriveInput {
        var steering = 0f
        var throttle = false
        var brake = false

        for (pointer in 0 until 5) {
            if (!Gdx.input.isTouched(pointer)) continue
            val nx = Gdx.input.getX(pointer).toFloat() / Gdx.graphics.width.toFloat().coerceAtLeast(1f)
            val ny = Gdx.input.getY(pointer).toFloat() / Gdx.graphics.height.toFloat().coerceAtLeast(1f)

            if (ny > 0.67f && nx < 0.20f) steering = -1f
            else if (ny > 0.67f && nx < 0.40f) steering = 1f
            else if (ny > 0.67f && nx > 0.79f) throttle = true
            else if (ny > 0.67f && nx > 0.59f) brake = true
        }

        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) throttle = true
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) brake = true
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) steering = -1f
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) steering = 1f

        return DriveInput(throttle, brake, steering)
    }

    private fun handleTap() {
        if (!Gdx.input.justTouched()) return
        val nx = Gdx.input.x.toFloat() / Gdx.graphics.width.toFloat().coerceAtLeast(1f)
        val ny = Gdx.input.y.toFloat() / Gdx.graphics.height.toFloat().coerceAtLeast(1f)

        if (!started) {
            started = true
            return
        }
        if (nx > 0.89f && ny < 0.22f) paused = !paused
    }

    override fun render() {
        val delta = Gdx.graphics.deltaTime.coerceIn(0f, 0.04f)
        handleTap()
        if (started && !paused) physics.update(readTouchInput(), delta)

        updateCarTransforms()
        updateCamera(delta)

        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glClearColor(0.56f, 0.68f, 0.70f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)

        modelBatch.begin(camera)
        staticWorld.forEach { modelBatch.render(it, environment) }
        modelBatch.render(body, environment)
        modelBatch.render(cabin, environment)
        wheels.forEach { modelBatch.render(it, environment) }
        modelBatch.end()

        drawHud()
    }

    private fun updateCamera(delta: Float) {
        val yaw = physics.yaw
        cameraPosition.set(
            physics.x - sin(yaw) * 9.5f,
            4.6f + (kotlin.math.abs(physics.speed) * 0.015f),
            physics.z + cos(yaw) * 9.5f
        )
        cameraTarget.set(
            physics.x + sin(yaw) * 3.8f,
            1.15f,
            physics.z - cos(yaw) * 3.8f
        )
        camera.position.lerp(cameraPosition, (delta * 5.5f).coerceIn(0f, 1f))
        camera.up.set(Vector3.Y)
        camera.lookAt(cameraTarget)
        camera.update()
    }

    private fun drawHud() {
        val width = Gdx.graphics.width.toFloat()
        val height = Gdx.graphics.height.toFloat()
        shapeRenderer.projectionMatrix.setToOrtho2D(0f, 0f, width, height)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        shapeRenderer.color = Color(0.025f, 0.055f, 0.065f, 0.78f)
        shapeRenderer.rect(16f, height - 58f, 206f, 44f)
        shapeRenderer.rect(width - 68f, height - 58f, 52f, 42f)
        shapeRenderer.rect(18f, 20f, width * 0.17f, 70f)
        shapeRenderer.rect(width * 0.21f, 20f, width * 0.17f, 70f)
        shapeRenderer.rect(width - width * 0.19f, 20f, width * 0.17f, 70f)
        shapeRenderer.rect(width - width * 0.38f, 20f, width * 0.17f, 70f)

        if (!started || paused) {
            shapeRenderer.color = Color(0.015f, 0.035f, 0.045f, 0.82f)
            shapeRenderer.rect(width * 0.24f, height * 0.26f, width * 0.52f, height * 0.48f)
        }
        shapeRenderer.end()

        spriteBatch.projectionMatrix.setToOrtho2D(0f, 0f, width, height)
        spriteBatch.begin()
        font.color = Color(0.79f, 0.95f, 0.42f, 1f)
        font.draw(spriteBatch, "STREET LEGENDS", 30f, height - 30f)
        font.color = Color.WHITE
        font.draw(spriteBatch, "FREE DRIVE", 30f, height - 47f)
        font.draw(spriteBatch, "${(kotlin.math.abs(physics.speed) * 3.6f).toInt()} KM/H", 30f, 74f)
        font.draw(spriteBatch, "LEFT", 29f, 59f)
        font.draw(spriteBatch, "RIGHT", width * 0.21f + 12f, 59f)
        font.draw(spriteBatch, "BRAKE", width - width * 0.38f + 9f, 59f)
        font.draw(spriteBatch, "THROTTLE", width - width * 0.19f + 5f, 59f)
        font.draw(spriteBatch, "Ⅱ", width - 50f, height - 29f)

        if (!started) {
            font.color = Color.WHITE
            font.data.setScale(2f)
            font.draw(spriteBatch, "STREET LEGENDS", width * 0.31f, height * 0.61f)
            font.data.setScale(1.05f)
            font.color = Color(0.79f, 0.95f, 0.42f, 1f)
            font.draw(spriteBatch, "TAP ANYWHERE TO START DRIVING", width * 0.31f, height * 0.47f)
            font.color = Color.LIGHT_GRAY
            font.draw(spriteBatch, "NATIVE KOTLIN - 3D CITY - OFFLINE", width * 0.31f, height * 0.36f)
        } else if (paused) {
            font.color = Color.WHITE
            font.data.setScale(2f)
            font.draw(spriteBatch, "PAUSED", width * 0.44f, height * 0.57f)
            font.data.setScale(1.05f)
            font.color = Color(0.79f, 0.95f, 0.42f, 1f)
            font.draw(spriteBatch, "TAP THE TOP-RIGHT BUTTON TO RESUME", width * 0.32f, height * 0.43f)
        }
        spriteBatch.end()
        Gdx.gl.glDisable(GL20.GL_BLEND)
    }

    override fun dispose() {
        modelBatch.dispose()
        shapeRenderer.dispose()
        spriteBatch.dispose()
        font.dispose()
        disposableModels.forEach { it.dispose() }
    }
}
