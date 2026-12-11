package com.example.valhalla.shop

import com.example.valhalla.battle.PotionService
import com.example.valhalla.battle.RuneIds
import com.example.valhalla.data.GameState
import com.example.valhalla.inventory.InventoryOperationResult
import com.example.valhalla.inventory.InventoryService
import com.example.valhalla.inventory.WeaponService
import com.example.valhalla.run.RunStateService
import kotlin.random.Random

enum class MerchantOfferType {
    WEAPON,
    POTION,
    RUNE
}

data class MerchantOffer(
    val type: MerchantOfferType,
    val itemId: String,
    val level: Int,
    val cost: Int,
    var purchased: Boolean = false
)

enum class MerchantPurchaseResult {
    SUCCESS,
    ALREADY_PURCHASED,
    INSUFFICIENT_SOUL_POINTS,
    POTION_CAPACITY_FULL,
    DUPLICATE_RUNE,
    INVALID_OFFER
}

class MerchantService(
    private val random: Random =
        Random.Default
) {

    private val weaponTypes =
        WeaponService.validWeaponTypes
            .toList()

    private val potionIds =
        PotionService.potionIds.toList()

    private val runeIds =
        RuneIds.ALL.toList()

    fun generateOffers(
        state: GameState
    ): List<MerchantOffer> {
        val floor =
            state.currentFloor
                .coerceAtLeast(1)

        return listOf(
            MerchantOffer(
                type =
                    MerchantOfferType.WEAPON,
                itemId =
                    weaponTypes.random(random),
                level =
                    floor.coerceIn(
                        1,
                        WeaponService
                            .MAX_WEAPON_LEVEL
                    ),
                cost = floor
            ),
            MerchantOffer(
                type =
                    MerchantOfferType.POTION,
                itemId =
                    potionIds.random(random),
                level = 0,
                cost = 1
            ),
            MerchantOffer(
                type =
                    MerchantOfferType.RUNE,
                itemId =
                    runeIds.random(random),
                level = 0,
                cost = 3
            )
        )
    }

    fun purchase(
        state: GameState,
        offer: MerchantOffer
    ): MerchantPurchaseResult {
        if (offer.purchased) {
            return MerchantPurchaseResult
                .ALREADY_PURCHASED
        }

        if (state.soulPoints < offer.cost) {
            return MerchantPurchaseResult
                .INSUFFICIENT_SOUL_POINTS
        }

        when (offer.type) {
            MerchantOfferType.WEAPON -> {
                val weapon = WeaponService.addWeapon(
                    state = state,
                    type = offer.itemId,
                    level = offer.level
                ) ?: return MerchantPurchaseResult
                    .INVALID_OFFER
            }

            MerchantOfferType.POTION -> {
                val result =
                    InventoryService.addRunItem(
                        state = state,
                        itemId = offer.itemId,
                        amount = 1
                    )

                if (
                    result ==
                    InventoryOperationResult
                        .POTION_CAPACITY_FULL
                ) {
                    return MerchantPurchaseResult
                        .POTION_CAPACITY_FULL
                }

                if (
                    result !=
                    InventoryOperationResult.SUCCESS
                ) {
                    return MerchantPurchaseResult
                        .INVALID_OFFER
                }
            }

            MerchantOfferType.RUNE -> {
                val added =
                    RunStateService.addRune(
                        state = state,
                        runeId = offer.itemId
                    )

                if (!added) {
                    return MerchantPurchaseResult
                        .DUPLICATE_RUNE
                }
            }
        }

        state.soulPoints -= offer.cost
        offer.purchased = true

        return MerchantPurchaseResult.SUCCESS
    }
}
