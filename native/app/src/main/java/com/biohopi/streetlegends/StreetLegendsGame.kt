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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class WeaponProfile(
    val name: String,
    val damage: Float,
    val interval: Float,
    val magazine: Int,
    val range: Float,
    val reloadSeconds: Float
)

private data class CharacterRig(
    val torso: ModelInstance,
    val vest: ModelInstance,
    val head: ModelInstance,
    val helmet: ModelInstance,
    val backpack: ModelInstance,
    val leftArm: ModelInstance,
    val rightArm: ModelInstance,
    val leftLeg: ModelInstance,
    val rightLeg: ModelInstance,
    val rifleReceiver: ModelInstance,
    val rifleBarrel: ModelInstance,
    val rifleStock: ModelInstance,
    val rifleMagazine: ModelInstance,
    val rifleScope: ModelInstance
) {
    val parts = listOf(
        torso, vest, head, helmet, backpack, leftArm, rightArm, leftLeg, rightLeg,
        rifleReceiver, rifleBarrel, rifleStock, rifleMagazine, rifleScope
    )
}

private data class BotState(
    val visual: CharacterRig,
    val spawnX: Float,
    val spawnZ: Float,
    var x: Float,
    var z: Float,
    var yaw: Float,
    var hp: Float = 100f,
    var alive: Boolean = true,
    var fireCooldown: Float = 0.5f,
    var respawnTimer: Float = 0f,
    var roamTimer: Float = 0f,
    var roamYaw: Float = 0f,
    var walkPhase: Float = 0f,
    val moveSpeed: Float = 2.2f
)

/** One native world with a free-drive mode and an on-foot tactical combat mode. */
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
    private lateinit var sphereModel: Model
    private lateinit var body: ModelInstance
    private lateinit var cabin: ModelInstance
    private lateinit var wheels: List<ModelInstance>
    private lateinit var playerVisual: CharacterRig

    private val bots = mutableListOf<BotState>()
    private val botSpawns = listOf(
        Pair(-4f, -30f), Pair(4f, -54f), Pair(-4f, 34f),
        Pair(4f, 58f), Pair(-4f, 82f), Pair(4f, -82f)
    )

    private val weapons = listOf(
        WeaponProfile("M416", 30f, 0.105f, 30, 78f, 1.7f),
        WeaponProfile("AKM", 38f, 0.135f, 30, 72f, 1.9f),
        WeaponProfile("KAR98K", 86f, 1.05f, 5, 125f, 2.7f),
        WeaponProfile("UMP45", 24f, 0.09f, 30, 55f, 1.5f),
        WeaponProfile("AWM", 115f, 1.35f, 5, 145f, 3.0f)
    )
    private val magazines = intArrayOf(30, 30, 5, 30, 5)
    private val reserveAmmo = intArrayOf(150, 150, 30, 150, 25)
    private var selectedWeapon = 0
    private var reloadTimer = 0f
    private var shotTimer = 0f

    private var started = false
    private var paused = false
    private var onFoot = false
    private var playerX = 0f
    private var playerZ = 8f
    private var playerYaw = 0f
    private var playerHealth = 100f
    private var playerHitCooldown = 0f
    private var kills = 0
    private var statusText = "Find the hostiles and clear the streets."
    private var statusTimer = 4f
    private var walkPhase = 0f

    private val cameraTarget = Vector3()
    private val cameraPosition = Vector3()
    private val cityPalette = listOf(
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
        font.data.setScale(1.0f)

        camera = PerspectiveCamera(
            67f,
            Gdx.graphics.width.toFloat().coerceAtLeast(1f),
            Gdx.graphics.height.toFloat().coerceAtLeast(1f)
        )
        camera.near = 0.1f
        camera.far = 360f

        environment = Environment().apply {
            set(ColorAttribute(ColorAttribute.AmbientLight, 0.72f, 0.76f, 0.73f, 1f))
            add(DirectionalLight().set(0.92f, 0.88f, 0.78f, -0.45f, -1f, -0.35f))
        }

        buildModels()
        buildCity()
        buildCar()
        playerVisual = createCharacterRig(Color(0.34f, 0.43f, 0.29f, 1f))
        spawnBots()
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
        sphereModel = builder.createSphere(
            1f, 1f, 1f, 12, 10,
            Material(ColorAttribute.createDiffuse(Color.WHITE)),
            usage
        )

        disposableModels.add(cubeModel)
        disposableModels.add(wheelModel)
        disposableModels.add(coneModel)
        disposableModels.add(sphereModel)
    }

    private fun addBox(
        x: Float, y: Float, z: Float,
        width: Float, height: Float, depth: Float,
        color: Color
    ) {
        val instance = ModelInstance(cubeModel)
        instance.materials[0].set(ColorAttribute.createDiffuse(Color(color)))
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
                addBuilding(cx - 9f, cz - 9f, 7.5f, 13f, 8f, cityPalette[(gx - gz + 10).mod(cityPalette.size)])
                addBuilding(cx + 9f, cz + 9f, 9f, 18f, 9f, cityPalette[(gx + gz + 12).mod(cityPalette.size)])
                if ((gx + gz) % 2 == 0) {
                    addBuilding(cx + 9f, cz - 10f, 6f, 9f, 7f, cityPalette[(gx * 2 - gz + 20).mod(cityPalette.size)])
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

    private fun createCharacterRig(uniformColor: Color): CharacterRig {
        fun part(model: Model, color: Color): ModelInstance {
            val instance = ModelInstance(model)
            instance.materials.forEach { material ->
                material.set(ColorAttribute.createDiffuse(Color(color)))
            }
            return instance
        }

        val vestColor = Color(0.20f, 0.24f, 0.18f, 1f)
        val darkColor = Color(0.10f, 0.12f, 0.12f, 1f)
        val metalColor = Color(0.16f, 0.19f, 0.20f, 1f)
        val woodColor = Color(0.30f, 0.20f, 0.13f, 1f)

        return CharacterRig(
            torso = part(cubeModel, uniformColor),
            vest = part(cubeModel, vestColor),
            head = part(sphereModel, Color(0.68f, 0.52f, 0.39f, 1f)),
            helmet = part(sphereModel, darkColor),
            backpack = part(cubeModel, vestColor),
            leftArm = part(cubeModel, uniformColor),
            rightArm = part(cubeModel, uniformColor),
            leftLeg = part(cubeModel, darkColor),
            rightLeg = part(cubeModel, darkColor),
            rifleReceiver = part(cubeModel, metalColor),
            rifleBarrel = part(cubeModel, metalColor),
            rifleStock = part(cubeModel, woodColor),
            rifleMagazine = part(cubeModel, darkColor),
            rifleScope = part(cubeModel, darkColor)
        )
    }

    private fun placeCharacterPart(
        instance: ModelInstance,
        baseX: Float,
        baseZ: Float,
        yaw: Float,
        localX: Float,
        y: Float,
        localZ: Float,
        scaleX: Float,
        scaleY: Float,
        scaleZ: Float
    ) {
        val worldX = baseX + cos(yaw) * localX + sin(yaw) * localZ
        val worldZ = baseZ - sin(yaw) * localX + cos(yaw) * localZ
        instance.transform.idt()
            .translate(worldX, y, worldZ)
            .rotate(Vector3.Y, yaw * MathUtils.radiansToDegrees)
            .scale(scaleX, scaleY, scaleZ)
    }

    private fun updateCharacterRig(
        rig: CharacterRig,
        x: Float,
        z: Float,
        yaw: Float,
        phase: Float,
        moving: Boolean
    ) {
        val bob = if (moving) abs(sin(phase)) * 0.035f else 0f
        val swing = if (moving) sin(phase) * 0.09f else 0f
        placeCharacterPart(rig.torso, x, z, yaw, 0f, 1.19f + bob, 0f, 0.52f, 0.72f, 0.33f)
        placeCharacterPart(rig.vest, x, z, yaw, 0f, 1.23f + bob, 0.08f, 0.56f, 0.44f, 0.37f)
        placeCharacterPart(rig.head, x, z, yaw, 0f, 1.77f + bob, 0.015f, 0.33f, 0.34f, 0.32f)
        placeCharacterPart(rig.helmet, x, z, yaw, 0f, 1.91f + bob, 0.01f, 0.39f, 0.20f, 0.37f)
        placeCharacterPart(rig.backpack, x, z, yaw, 0f, 1.20f + bob, -0.25f, 0.39f, 0.54f, 0.23f)
        placeCharacterPart(rig.leftArm, x, z, yaw, -0.36f, 1.34f + bob, 0.13f + swing, 0.17f, 0.48f, 0.18f)
        placeCharacterPart(rig.rightArm, x, z, yaw, 0.36f, 1.34f + bob, 0.25f - swing, 0.17f, 0.48f, 0.18f)
        placeCharacterPart(rig.leftLeg, x, z, yaw, -0.15f, 0.43f + bob, swing, 0.20f, 0.83f, 0.22f)
        placeCharacterPart(rig.rightLeg, x, z, yaw, 0.15f, 0.43f + bob, -swing, 0.20f, 0.83f, 0.22f)
        placeCharacterPart(rig.rifleReceiver, x, z, yaw, 0.26f, 1.32f + bob, 0.34f, 0.13f, 0.12f, 0.62f)
        placeCharacterPart(rig.rifleBarrel, x, z, yaw, 0.26f, 1.34f + bob, 0.78f, 0.055f, 0.055f, 0.48f)
        placeCharacterPart(rig.rifleStock, x, z, yaw, 0.26f, 1.30f + bob, 0.02f, 0.12f, 0.15f, 0.30f)
        placeCharacterPart(rig.rifleMagazine, x, z, yaw, 0.26f, 1.15f + bob, 0.37f, 0.09f, 0.23f, 0.13f)
        placeCharacterPart(rig.rifleScope, x, z, yaw, 0.26f, 1.43f + bob, 0.35f, 0.07f, 0.08f, 0.20f)
    }

    private fun renderCharacter(rig: CharacterRig) {
        rig.parts.forEach { modelBatch.render(it, environment) }
    }

    private fun spawnBots() {
        bots.clear()
        botSpawns.forEachIndexed { index, spawn ->
            val uniform = if (index % 2 == 0) {
                Color(0.48f, 0.28f, 0.20f, 1f)
            } else {
                Color(0.34f, 0.37f, 0.31f, 1f)
            }
            val visual = createCharacterRig(uniform)
            bots.add(
                BotState(
                    visual = visual,
                    spawnX = spawn.first,
                    spawnZ = spawn.second,
                    x = spawn.first,
                    z = spawn.second,
                    yaw = if (index % 2 == 0) MathUtils.PI else 0f,
                    roamYaw = if (index % 2 == 0) MathUtils.PI else 0f,
                    fireCooldown = 0.8f + index * 0.18f,
                    moveSpeed = 2.0f + (index % 3) * 0.25f
                )
            )
        }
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
            val wx = x + cos(physics.yaw) * local.first + sin(physics.yaw) * local.second
            val wz = z - sin(physics.yaw) * local.first + cos(physics.yaw) * local.second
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

    private fun readDriveInput(): DriveInput {
        var steering = 0f
        var throttle = false
        var brake = false

        for (pointer in 0 until 5) {
            if (!Gdx.input.isTouched(pointer)) continue
            val nx = Gdx.input.getX(pointer).toFloat() / Gdx.graphics.width.toFloat().coerceAtLeast(1f)
            val ny = Gdx.input.getY(pointer).toFloat() / Gdx.graphics.height.toFloat().coerceAtLeast(1f)

            if (ny > 0.67f && nx < 0.20f) steering = -1f
            else if (ny > 0.67f && nx < 0.40f) steering = 1f
            else if (ny > 0.67f && nx > 0.82f) throttle = true
            else if (ny > 0.67f && nx > 0.62f) brake = true
        }

        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) throttle = true
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) brake = true
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) steering = -1f
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) steering = 1f

        return DriveInput(throttle, brake, steering)
    }

    private fun readFootInput(delta: Float): Boolean {
        var moveAmount = 0f
        var fireHeld = Gdx.input.isKeyPressed(Input.Keys.SPACE)

        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) moveAmount += 1f
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) moveAmount -= 1f
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) playerYaw -= 2.2f * delta
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) playerYaw += 2.2f * delta

        for (pointer in 0 until 5) {
            if (!Gdx.input.isTouched(pointer)) continue
            val nx = Gdx.input.getX(pointer).toFloat() / Gdx.graphics.width.toFloat().coerceAtLeast(1f)
            val ny = Gdx.input.getY(pointer).toFloat() / Gdx.graphics.height.toFloat().coerceAtLeast(1f)

            if (nx < 0.34f && ny > 0.61f) {
                val axisX = ((nx - 0.15f) / 0.15f).coerceIn(-1f, 1f)
                val axisZ = ((0.84f - ny) / 0.22f).coerceIn(-1f, 1f)
                val magnitude = sqrt(axisX * axisX + axisZ * axisZ).coerceAtMost(1f)
                if (magnitude > 0.14f) {
                    playerYaw = atan2(axisX, axisZ)
                    moveAmount = magnitude
                } else {
                    moveAmount = 0f
                }
            } else if (nx in 0.34f..0.66f && ny > 0.18f && ny < 0.93f) {
                playerYaw -= Gdx.input.getDeltaX(pointer) * 0.0065f
            }

            if (nx > 0.82f && ny > 0.67f) fireHeld = true
        }

        val sprinting = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) ||
            Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)
        val movementSpeed = 6.2f * if (sprinting) 1.45f else 1f
        playerX = (playerX + sin(playerYaw) * moveAmount * movementSpeed * delta).coerceIn(-108f, 108f)
        playerZ = (playerZ + cos(playerYaw) * moveAmount * movementSpeed * delta).coerceIn(-108f, 108f)
        walkPhase += delta * if (abs(moveAmount) > 0.1f) 9f else 2f
        return fireHeld
    }

    private fun cycleWeapon() {
        selectedWeapon = (selectedWeapon + 1) % weapons.size
        reloadTimer = 0f
        shotTimer = 0f
        statusText = "Equipped " + weapons[selectedWeapon].name
        statusTimer = 1.8f
    }

    private fun startReload() {
        val weapon = weapons[selectedWeapon]
        if (reloadTimer > 0f || magazines[selectedWeapon] >= weapon.magazine || reserveAmmo[selectedWeapon] <= 0) return
        reloadTimer = weapon.reloadSeconds
        statusText = "Reloading " + weapon.name
        statusTimer = reloadTimer
    }

    private fun updateCombat(delta: Float, fireHeld: Boolean) {
        if (reloadTimer > 0f) {
            reloadTimer -= delta
            if (reloadTimer <= 0f) {
                val weapon = weapons[selectedWeapon]
                val needed = weapon.magazine - magazines[selectedWeapon]
                val loaded = minOf(needed, reserveAmmo[selectedWeapon])
                magazines[selectedWeapon] += loaded
                reserveAmmo[selectedWeapon] -= loaded
                reloadTimer = 0f
                statusText = weapon.name + " ready"
                statusTimer = 1.2f
            }
        }

        shotTimer = (shotTimer - delta).coerceAtLeast(0f)
        if (!fireHeld || shotTimer > 0f || reloadTimer > 0f || playerHealth <= 0f) return

        val weapon = weapons[selectedWeapon]
        if (magazines[selectedWeapon] <= 0) {
            startReload()
            return
        }

        magazines[selectedWeapon]--
        shotTimer = weapon.interval

        val directionX = sin(playerYaw)
        val directionZ = cos(playerYaw)
        var bestBot: BotState? = null
        var bestDistance = weapon.range

        for (bot in bots) {
            if (!bot.alive) continue
            val dx = bot.x - playerX
            val dz = bot.z - playerZ
            val forward = dx * directionX + dz * directionZ
            val lateral = abs(dx * directionZ - dz * directionX)
            val hitWidth = if (weapon.name == "KAR98K" || weapon.name == "AWM") 0.95f else 1.45f
            if (forward > 1.5f && forward < bestDistance && lateral < hitWidth + forward * 0.012f) {
                bestDistance = forward
                bestBot = bot
            }
        }

        bestBot?.let { target ->
            target.hp -= weapon.damage
            if (target.hp <= 0f) {
                target.hp = 0f
                target.alive = false
                target.respawnTimer = 8f
                kills++
                reserveAmmo[selectedWeapon] = (reserveAmmo[selectedWeapon] + 8).coerceAtMost(240)
                statusText = "Hostile eliminated"
            } else {
                statusText = "Hit confirmed"
            }
            statusTimer = 1.3f
        }
    }

    private fun updateBots(delta: Float) {
        playerHitCooldown = (playerHitCooldown - delta).coerceAtLeast(0f)
        if (statusTimer > 0f) statusTimer -= delta

        bots.forEachIndexed { index, bot ->
            if (!bot.alive) {
                bot.respawnTimer -= delta
                if (bot.respawnTimer <= 0f) {
                    bot.x = bot.spawnX
                    bot.z = bot.spawnZ
                    bot.hp = 100f
                    bot.alive = true
                    bot.fireCooldown = 1.1f + index * 0.12f
                }
                return@forEachIndexed
            }

            bot.fireCooldown = (bot.fireCooldown - delta).coerceAtLeast(0f)
            val dx = playerX - bot.x
            val dz = playerZ - bot.z
            val distance = sqrt(dx * dx + dz * dz)

            if (distance < 48f) {
                bot.yaw = atan2(dx, dz)
                if (distance > 10.5f) {
                    val step = minOf(distance - 10.5f, bot.moveSpeed * delta)
                    bot.x += sin(bot.yaw) * step
                    bot.z += cos(bot.yaw) * step
                    bot.walkPhase += delta * 8f
                }

                if (onFoot && distance < 25f && bot.fireCooldown <= 0f &&
                    playerHitCooldown <= 0f && playerHealth > 0f) {
                    playerHealth = (playerHealth - 5.5f).coerceAtLeast(0f)
                    playerHitCooldown = 0.85f
                    bot.fireCooldown = 1.5f + index * 0.15f
                    statusText = "Incoming fire — find cover"
                    statusTimer = 0.9f
                }
            } else {
                bot.roamTimer -= delta
                if (bot.roamTimer <= 0f) {
                    bot.roamYaw += (Random.nextFloat() - 0.5f) * 1.6f
                    bot.roamTimer = 2.0f + Random.nextFloat() * 2.0f
                }
                bot.yaw = bot.roamYaw
                bot.x += sin(bot.yaw) * bot.moveSpeed * 0.38f * delta
                bot.z += cos(bot.yaw) * bot.moveSpeed * 0.38f * delta
                bot.walkPhase += delta * 3.5f
            }

            bot.x = bot.x.coerceIn(-108f, 108f)
            bot.z = bot.z.coerceIn(-108f, 108f)
        }
    }

    private fun toggleVehicleMode() {
        if (!onFoot) {
            playerX = physics.x + cos(physics.yaw) * 2.6f
            playerZ = physics.z - sin(physics.yaw) * 2.6f
            playerYaw = physics.yaw
            physics.stop()
            onFoot = true
            statusText = "On foot — eliminate the hostiles"
        } else {
            onFoot = false
            playerX = physics.x
            playerZ = physics.z
            playerYaw = physics.yaw
            statusText = "Back in the driver's seat"
        }
        statusTimer = 2.2f
    }

    private fun respawnPlayer() {
        playerHealth = 100f
        playerHitCooldown = 1.2f
        playerX = physics.x + cos(physics.yaw) * 2.6f
        playerZ = physics.z - sin(physics.yaw) * 2.6f
        playerYaw = physics.yaw
        onFoot = true
        statusText = "Respawned — get moving"
        statusTimer = 2f
    }

    private fun handleTap() {
        if (!Gdx.input.justTouched()) return
        val width = Gdx.graphics.width.toFloat().coerceAtLeast(1f)
        val height = Gdx.graphics.height.toFloat().coerceAtLeast(1f)
        val nx = Gdx.input.x.toFloat() / width
        val ny = Gdx.input.y.toFloat() / height

        if (!started) {
            started = true
            return
        }
        if (playerHealth <= 0f) {
            respawnPlayer()
            return
        }
        if (paused) {
            paused = false
            return
        }

        if (nx > 0.89f && ny < 0.22f) {
            paused = true
            return
        }
        if (nx > 0.69f && nx < 0.88f && ny < 0.22f) {
            toggleVehicleMode()
            return
        }
        if (onFoot && nx > 0.45f && nx < 0.67f && ny < 0.22f) {
            cycleWeapon()
            return
        }
        if (onFoot && nx > 0.66f && nx < 0.82f && ny > 0.67f) {
            startReload()
        }
    }

    override fun render() {
        val delta = Gdx.graphics.deltaTime.coerceIn(0f, 0.033f)
        handleTap()

        if (Gdx.input.isKeyJustPressed(Input.Keys.P)) paused = !paused
        if (Gdx.input.isKeyJustPressed(Input.Keys.E) && started && !paused && playerHealth > 0f) {
            toggleVehicleMode()
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.Q) && onFoot && started && !paused) cycleWeapon()
        if (Gdx.input.isKeyJustPressed(Input.Keys.R) && onFoot && started && !paused) startReload()

        if (started && !paused && playerHealth > 0f) {
            if (onFoot) {
                val fireHeld = readFootInput(delta)
                updateCombat(delta, fireHeld)
            } else {
                physics.update(readDriveInput(), delta)
                playerX = physics.x
                playerZ = physics.z
                playerYaw = physics.yaw
            }
            updateBots(delta)
        }

        updateCarTransforms()
        updateCharacterRig(playerVisual, playerX, playerZ, playerYaw, walkPhase, onFoot && started)
        bots.filter { it.alive }.forEach { bot ->
            updateCharacterRig(bot.visual, bot.x, bot.z, bot.yaw, bot.walkPhase, true)
        }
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
        if (onFoot && started) renderCharacter(playerVisual)
        bots.filter { it.alive }.forEach { renderCharacter(it.visual) }
        modelBatch.end()

        drawHud()
    }

    private fun updateCamera(delta: Float) {
        val yaw = if (onFoot) playerYaw else physics.yaw
        val x = if (onFoot) playerX else physics.x
        val z = if (onFoot) playerZ else physics.z
        val distance = if (onFoot) 7.4f else 9.5f
        val height = if (onFoot) 3.5f else 4.6f
        cameraPosition.set(
            x - sin(yaw) * distance,
            height + if (onFoot) 0f else abs(physics.speed) * 0.012f,
            z - cos(yaw) * distance
        )
        cameraTarget.set(
            x + sin(yaw) * if (onFoot) 3.1f else 3.8f,
            if (onFoot) 1.3f else 1.15f,
            z + cos(yaw) * if (onFoot) 3.1f else 3.8f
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
        shapeRenderer.rect(16f, height - 66f, 340f, 54f)
        shapeRenderer.rect(width * 0.69f, height - 58f, width * 0.19f, 43f)
        shapeRenderer.rect(width - 68f, height - 58f, 52f, 42f)

        if (onFoot) {
            shapeRenderer.color = Color(0.04f, 0.08f, 0.09f, 0.72f)
            shapeRenderer.circle(width * 0.15f, 78f, 58f, 32)
            shapeRenderer.color = Color(0.20f, 0.28f, 0.25f, 0.82f)
            shapeRenderer.circle(width * 0.15f, 78f, 24f, 24)
            shapeRenderer.color = Color(0.55f, 0.14f, 0.10f, 0.88f)
            shapeRenderer.circle(width * 0.90f, 76f, 49f, 32)
            shapeRenderer.color = Color(0.04f, 0.08f, 0.09f, 0.84f)
            shapeRenderer.circle(width * 0.74f, 76f, 40f, 28)
            shapeRenderer.color = Color(0.08f, 0.12f, 0.12f, 0.74f)
            shapeRenderer.rect(width * 0.45f, height - 58f, width * 0.21f, 43f)
            shapeRenderer.color = Color(0.13f, 0.16f, 0.16f, 0.95f)
            shapeRenderer.rect(18f, height - 82f, 220f, 7f)
            shapeRenderer.color = Color(0.22f, 0.78f, 0.42f, 0.95f)
            shapeRenderer.rect(18f, height - 82f, 220f * (playerHealth / 100f).coerceIn(0f, 1f), 7f)
        } else {
            shapeRenderer.color = Color(0.025f, 0.055f, 0.065f, 0.80f)
            shapeRenderer.rect(18f, 20f, width * 0.17f, 70f)
            shapeRenderer.rect(width * 0.21f, 20f, width * 0.17f, 70f)
            shapeRenderer.rect(width - width * 0.19f, 20f, width * 0.17f, 70f)
            shapeRenderer.rect(width - width * 0.38f, 20f, width * 0.17f, 70f)
        }

        if (!started || paused || playerHealth <= 0f) {
            shapeRenderer.color = Color(0.015f, 0.035f, 0.045f, 0.84f)
            shapeRenderer.rect(width * 0.22f, height * 0.22f, width * 0.56f, height * 0.56f)
        }
        shapeRenderer.end()

        spriteBatch.projectionMatrix.setToOrtho2D(0f, 0f, width, height)
        spriteBatch.begin()
        font.color = Color(0.79f, 0.95f, 0.42f, 1f)
        font.draw(spriteBatch, "STREET LEGENDS II", 28f, height - 29f)
        font.color = Color.WHITE
        font.draw(spriteBatch, if (onFoot) "ON-FOOT COMBAT" else "FREE DRIVE", 28f, height - 49f)

        if (onFoot) {
            val weapon = weapons[selectedWeapon]
            font.draw(
                spriteBatch,
                "HP " + playerHealth.toInt() + "   KILLS " + kills + "   HOSTILES " + bots.count { it.alive },
                28f, height - 75f
            )
            font.draw(
                spriteBatch,
                weapon.name + "   " + magazines[selectedWeapon] + "/" + reserveAmmo[selectedWeapon],
                width * 0.45f + 10f, height - 29f
            )
            font.draw(spriteBatch, "MOVE", width * 0.15f - 22f, 22f)
            font.draw(spriteBatch, "FIRE", width * 0.90f - 20f, 22f)
            font.draw(spriteBatch, "RELOAD", width * 0.74f - 27f, 22f)
        } else {
            font.draw(spriteBatch, (abs(physics.speed) * 3.6f).toInt().toString() + " KM/H", 28f, height - 75f)
            font.draw(spriteBatch, "LEFT", 29f, 59f)
            font.draw(spriteBatch, "RIGHT", width * 0.21f + 12f, 59f)
            font.draw(spriteBatch, "BRAKE", width - width * 0.38f + 9f, 59f)
            font.draw(spriteBatch, "THROTTLE", width - width * 0.19f + 5f, 59f)
        }

        font.color = Color.WHITE
        font.draw(spriteBatch, if (onFoot) "ENTER CAR" else "EXIT CAR", width * 0.71f, height - 31f)
        font.draw(spriteBatch, "II", width - 50f, height - 29f)

        if (statusTimer > 0f && started && !paused && playerHealth > 0f) {
            font.color = Color(0.95f, 0.88f, 0.58f, 1f)
            font.draw(spriteBatch, statusText, width * 0.40f, height * 0.16f)
        }

        if (!started) {
            font.color = Color.WHITE
            font.data.setScale(1.8f)
            font.draw(spriteBatch, "STREET LEGENDS II", width * 0.34f, height * 0.61f)
            font.data.setScale(1.15f)
            font.color = Color(0.79f, 0.95f, 0.42f, 1f)
            font.draw(spriteBatch, "DRIVE • FIGHT • SWITCH BETWEEN BOTH", width * 0.32f, height * 0.48f)
            font.color = Color.LIGHT_GRAY
            font.draw(spriteBatch, "NATIVE KOTLIN  •  3D CITY  •  OFFLINE BOTS", width * 0.33f, height * 0.38f)
            font.draw(spriteBatch, "TAP ANYWHERE TO START", width * 0.39f, height * 0.29f)
            font.data.setScale(1.0f)
        } else if (paused) {
            font.color = Color.WHITE
            font.data.setScale(2f)
            font.draw(spriteBatch, "PAUSED", width * 0.44f, height * 0.57f)
            font.data.setScale(1.05f)
            font.color = Color(0.79f, 0.95f, 0.42f, 1f)
            font.draw(spriteBatch, "TAP ANYWHERE TO RESUME", width * 0.36f, height * 0.43f)
        } else if (playerHealth <= 0f) {
            font.color = Color(0.98f, 0.55f, 0.42f, 1f)
            font.data.setScale(1.5f)
            font.draw(spriteBatch, "YOU WERE KNOCKED DOWN", width * 0.29f, height * 0.56f)
            font.data.setScale(1.0f)
            font.color = Color.WHITE
            font.draw(spriteBatch, "TAP TO RESPAWN", width * 0.41f, height * 0.43f)
        }
        spriteBatch.end()
        Gdx.gl.glDisable(GL20.GL_BLEND)
    }

    override fun dispose() {
        modelBatch.dispose()
        shapeRenderer.dispose()
        spriteBatch.dispose()
        font.dispose()
        staticWorld.clear()
        disposableModels.forEach { it.dispose() }
    }
}
