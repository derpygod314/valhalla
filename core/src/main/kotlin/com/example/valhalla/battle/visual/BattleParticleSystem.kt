package com.example.valhalla.battle.visual

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Animation
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.example.valhalla.assets.AssetPaths
import com.example.valhalla.assets.GameAssets
import com.example.valhalla.graphics.StripAnimationLoader
import com.example.valhalla.world.GridPoint
import com.example.valhalla.world.WorldRenderer
import kotlin.math.atan2

class BattleParticleSystem(
    private val assets: GameAssets
) {

    private class ActiveParticle(
        val animation: Animation<TextureRegion>,
        val startX: Float,
        val startY: Float,
        val endX: Float,
        val endY: Float,
        val width: Float,
        val height: Float,
        val duration: Float,
        val delay: Float,
        val rotationDegrees: Float,
        val travel: Boolean,
        val tint: Color = Color.WHITE.cpy()
    ) {
        var age: Float = 0f

        val localTime: Float
            get() = (
                age - delay
                ).coerceAtLeast(0f)

        val hasStarted: Boolean
            get() = age >= delay

        val isComplete: Boolean
            get() {
                return age >=
                    delay + duration
            }
    }

    private val particles =
        mutableListOf<ActiveParticle>()

    private val arrowTexture =
        assets.texture(
            AssetPaths.Particle.ARROW
        )

    private val arrowAnimation =
        Animation(
            1f,
            TextureRegion(arrowTexture)
        ).apply {
            playMode = Animation.PlayMode.NORMAL
        }

    private val staffNormalAnimation =
        StripAnimationLoader.fromSquareHorizontalStrip(
            texture = assets.texture(
                AssetPaths.Particle.STAFF_NORMAL_ATTACK
            ),
            frameDuration = 0.065f,
            playMode = Animation.PlayMode.NORMAL
        )

    private val firestormAnimation =
        StripAnimationLoader.fromSquareHorizontalStrip(
            texture = assets.texture(
                AssetPaths.Particle.FIRESTORM
            ),
            frameDuration = 0.075f,
            playMode = Animation.PlayMode.NORMAL
        )

    private val teleportAnimation =
        StripAnimationLoader.fromSquareHorizontalStrip(
            texture = assets.texture(
                AssetPaths.Particle.TELEPORT
            ),
            frameDuration = 0.065f,
            playMode = Animation.PlayMode.NORMAL
        )

    private val thunderAnimation =
        StripAnimationLoader.fromSquareHorizontalStrip(
            texture = assets.texture(
                AssetPaths.Particle.CHARGED_THUNDER
            ),
            frameDuration = 0.07f,
            playMode = Animation.PlayMode.NORMAL
        )

    fun update(delta: Float) {
        val safeDelta = when {
            !delta.isFinite() -> 0f
            delta < 0f -> 0f
            else -> delta.coerceAtMost(0.25f)
        }

        particles.forEach { particle ->
            particle.age += safeDelta
        }

        particles.removeAll { particle ->
            particle.isComplete ||
                particle.age >= MAX_PARTICLE_LIFETIME
        }
    }

    fun render(batch: SpriteBatch) {
        particles.forEach { particle ->
            if (!particle.hasStarted) {
                return@forEach
            }

            val duration =
                particle.duration.coerceAtLeast(0.001f)

            val progress = (
                particle.localTime / duration
                ).coerceIn(0f, 1f)

            val x = if (particle.travel) {
                MathUtils.lerp(
                    particle.startX,
                    particle.endX,
                    progress
                )
            } else {
                particle.startX
            }

            val y = if (particle.travel) {
                MathUtils.lerp(
                    particle.startY,
                    particle.endY,
                    progress
                )
            } else {
                particle.startY
            }

            val frame =
                particle.animation.getKeyFrame(
                    particle.localTime,
                    false
                )

            val oldColor = batch.color.cpy()

            batch.color = particle.tint

            batch.draw(
                frame,
                x - particle.width / 2f,
                y - particle.height / 2f,
                particle.width / 2f,
                particle.height / 2f,
                particle.width,
                particle.height,
                1f,
                1f,
                particle.rotationDegrees
            )

            batch.color = oldColor
        }
    }

    fun spawnBowArrow(
        origin: GridPoint,
        target: GridPoint,
        delay: Float = 0f,
        duration: Float = 0.24f
    ) {
        val safeDelay =
            if (delay.isFinite()) {
                delay.coerceIn(0f, 1.5f)
            } else {
                0f
            }

        val safeDuration =
            if (duration.isFinite()) {
                duration.coerceIn(0.08f, 1.0f)
            } else {
                0.24f
            }
        val start = tileCenter(origin)
        val end = tileCenter(target)
        val samePosition =
            origin == target

        val rotation = if (samePosition) {
            0f
        } else {
            angleDegrees(
                start.first,
                start.second,
                end.first,
                end.second
            )
        }

        val width = 54f

        val aspect =
            if (arrowTexture.width <= 0) {
                0.4f
            } else {
                arrowTexture.height.toFloat() /
                    arrowTexture.width.toFloat()
            }

        val height =
            (width * aspect).coerceIn(
                12f,
                42f
            )

        particles += ActiveParticle(
            animation = arrowAnimation,
            startX = start.first,
            startY = start.second,
            endX = end.first,
            endY = end.second,
            width = width,
            height = height,
            duration = safeDuration,
            delay = safeDelay,
            rotationDegrees = rotation,
            travel = true
        )
    }

    fun spawnArrowRain(
        origin: GridPoint,
        target: GridPoint
    ) {
        repeat(5) { index ->

            val offsetX =
                when (index) {
                    0 -> -1
                    1 -> 1
                    2 -> 0
                    3 -> -1
                    else -> 1
                }

            val offsetY =
                if (index % 2 == 0) {
                    1
                } else {
                    0
                }

            val visualOrigin = GridPoint(
                origin.x + offsetX,
                origin.y + offsetY
            )

            spawnBowArrow(
                origin = visualOrigin,
                target = target,
                delay = index * 0.10f,
                duration = 0.25f
            )
        }
    }

    fun spawnStaffNormalAttack(
        origin: GridPoint,
        target: GridPoint
    ) {
        val start = tileCenter(origin)
        val end = tileCenter(target)

        particles += ActiveParticle(
            animation = staffNormalAnimation,
            startX = start.first,
            startY = start.second,
            endX = end.first,
            endY = end.second,
            width = 52f,
            height = 52f,
            duration = maxOf(
                staffNormalAnimation.animationDuration,
                0.25f
            ),
            delay = 0f,
            rotationDegrees = 0f,
            travel = true
        )
    }

    fun spawnFirestorm(
        center: GridPoint
    ) {
        val position = tileCenter(center)
        particles += ActiveParticle(
            animation = firestormAnimation,
            startX = position.first,
            startY = position.second,
            endX = position.first,
            endY = position.second,
            width =
                WorldRenderer.TILE_SIZE * 2.4f,
            height =
                WorldRenderer.TILE_SIZE * 2.4f,
            duration =
                firestormAnimation.animationDuration
                    .coerceIn(0.25f, 1.20f),
            delay = 0f,
            rotationDegrees = 0f,
            travel = false
        )
    }

    fun spawnTeleport(
        origin: GridPoint,
        destination: GridPoint
    ) {
        val start = tileCenter(origin)
        val end = tileCenter(destination)

        val duration =
            teleportAnimation.animationDuration
                .coerceIn(0.20f, 1.20f)

        particles += ActiveParticle(
            animation = teleportAnimation,
            startX = start.first,
            startY = start.second,
            endX = start.first,
            endY = start.second,
            width =
                WorldRenderer.TILE_SIZE * 1.4f,
            height =
                WorldRenderer.TILE_SIZE * 1.4f,
            duration = duration,
            delay = 0f,
            rotationDegrees = 0f,
            travel = false
        )

        particles += ActiveParticle(
            animation = teleportAnimation,
            startX = end.first,
            startY = end.second,
            endX = end.first,
            endY = end.second,
            width =
                WorldRenderer.TILE_SIZE * 1.4f,
            height =
                WorldRenderer.TILE_SIZE * 1.4f,
            duration = duration,
            delay = duration * 0.25f,
            rotationDegrees = 0f,
            travel = false
        )
    }

    fun spawnChargedThunder(
        target: GridPoint
    ) {
        val position = tileCenter(target)

        particles += ActiveParticle(
            animation = thunderAnimation,
            startX = position.first,
            startY = position.second,
            endX = position.first,
            endY = position.second,
            width =
                WorldRenderer.TILE_SIZE * 2.5f,
            height =
                WorldRenderer.TILE_SIZE * 2.5f,
            duration =
                thunderAnimation.animationDuration
                    .coerceIn(0.25f, 1.20f),
            delay = 0f,
            rotationDegrees = 0f,
            travel = false
        )
    }

    fun clear() {
        particles.clear()
    }

    private fun tileCenter(
        point: GridPoint
    ): Pair<Float, Float> {
        return Pair(
            (
                point.x + 0.5f
                ) * WorldRenderer.TILE_SIZE,

            (
                point.y + 0.5f
                ) * WorldRenderer.TILE_SIZE
        )
    }

    private fun angleDegrees(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float
    ): Float {
        return atan2(
            endY - startY,
            endX - startX
        ) * MathUtils.radiansToDegrees
    }

    companion object {
        private const val MAX_PARTICLE_LIFETIME = 3f
    }
}
