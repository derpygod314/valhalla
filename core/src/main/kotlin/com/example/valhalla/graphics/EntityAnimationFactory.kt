package com.example.valhalla.graphics

import com.example.valhalla.assets.AssetPaths
import com.example.valhalla.assets.GameAssets

enum class WeaponVisualType(
    val assetName: String
) {
    SWORD("sword"),
    LANCE("lance"),
    BOW("bow"),
    STAFF("staff")
}

class EntityAnimationFactory(
    private val assets: GameAssets
) {

    fun createPlayerWithoutWeapon():
        EntityAnimationController {

        val idleTexture = assets.texture(
            AssetPaths.Player.IDLE
        )

        val moveTexture = assets.texture(
            AssetPaths.Player.MOVE
        )

        /*
         * The player cannot attack without a weapon.
         * Idle is used as a harmless fallback.
         */
        return EntityAnimationController(
            idleAnimation = StripAnimationLoader.looping(
                idleTexture,
                0.20f
            ),
            moveAnimation = StripAnimationLoader.looping(
                moveTexture,
                0.10f
            ),
            attackAnimation = StripAnimationLoader.once(
                idleTexture,
                0.20f
            )
        )
    }

    fun createPlayer(
        weaponType: WeaponVisualType
    ): EntityAnimationController {
        val weapon = weaponType.assetName

        return EntityAnimationController(
            idleAnimation = StripAnimationLoader.looping(
                assets.texture(
                    AssetPaths.Player.idle(weapon)
                ),
                0.20f
            ),
            moveAnimation = StripAnimationLoader.looping(
                assets.texture(
                    AssetPaths.Player.move(weapon)
                ),
                0.10f
            ),
            attackAnimation = StripAnimationLoader.once(
                assets.texture(
                    AssetPaths.Player.attack(weapon)
                ),
                0.08f
            )
        )
    }

    fun createEnemy(
        enemyId: String
    ): EntityAnimationController {
        return EntityAnimationController(
            idleAnimation = StripAnimationLoader.looping(
                assets.texture(
                    AssetPaths.Enemy.idle(enemyId)
                ),
                0.20f
            ),
            moveAnimation = StripAnimationLoader.looping(
                assets.texture(
                    AssetPaths.Enemy.move(enemyId)
                ),
                0.10f
            ),
            attackAnimation = StripAnimationLoader.once(
                assets.texture(
                    AssetPaths.Enemy.attack(enemyId)
                ),
                0.08f
            )
        )
    }

    fun createStaticEnemy(
        spritePath: String
    ): EntityAnimationController {
        val texture =
            assets.texture(spritePath)

        val region =
            com.badlogic.gdx.graphics.g2d
                .TextureRegion(texture)

        val animation =
            com.badlogic.gdx.graphics.g2d
                .Animation(
                    1f,
                    region
                ).apply {
                    playMode =
                        com.badlogic.gdx.graphics.g2d
                            .Animation.PlayMode.NORMAL
                }

        return EntityAnimationController(
            idleAnimation = animation,
            moveAnimation = animation,
            attackAnimation = animation
        )
    }
}
