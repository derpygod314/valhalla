package com.example.valhalla.shop

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Dialog
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.example.valhalla.data.GameState
import com.example.valhalla.inventory.InventoryFormatting
import com.example.valhalla.inventory.WeaponService

class MerchantShopDialog(
    stage: Stage,
    private val skin:
    com.badlogic.gdx.scenes.scene2d.ui.Skin,
    private val state: GameState,
    private val offers: List<MerchantOffer>,
    private val service: MerchantService,
    private val onPurchase: () -> Unit,
    private val onClosed: () -> Unit
) {

    private val dialog =
        object : Dialog(
            "Merchant",
            skin
        ) {
            override fun hide() {
                super.hide()
                onClosed()
            }
        }

    private val content =
        Table()

    init {
        dialog.isModal = true
        dialog.isMovable = false

        dialog.contentTable.add(content)
            .width(760f)
            .height(390f)

        dialog.button("Leave")
        refresh()

        dialog.show(stage)
    }

    private fun refresh() {
        content.clearChildren()
        content.top()
        content.pad(18f)

        content.add(
            Label(
                "Soul Points: ${state.soulPoints}",
                skin
            )
        ).colspan(3)
            .left()
            .padBottom(18f)

        content.row()

        offers.forEach { offer ->
            content.add(
                Label(
                    offerName(offer),
                    skin
                )
            ).width(380f)
                .left()
                .padBottom(12f)

            content.add(
                Label(
                    "Cost: ${offer.cost} SP",
                    skin
                )
            ).width(150f)
                .left()
                .padBottom(12f)

            val buyButton = TextButton(
                if (offer.purchased) {
                    "Purchased"
                } else {
                    "Buy"
                },
                skin
            )

            buyButton.isDisabled =
                offer.purchased

            buyButton.addListener(
                object : ChangeListener() {
                    override fun changed(
                        event: ChangeEvent?,
                        actor: Actor?
                    ) {
                        purchase(offer)
                    }
                }
            )

            content.add(buyButton)
                .width(150f)
                .height(52f)
                .padBottom(12f)

            content.row()
        }
    }

    private fun purchase(
        offer: MerchantOffer
    ) {
        val result =
            service.purchase(
                state,
                offer
            )

        if (
            result ==
            MerchantPurchaseResult.SUCCESS
        ) {
            onPurchase()
            refresh()
            return
        }

        val message = when (result) {
            MerchantPurchaseResult.SUCCESS ->
                "Purchase completed."

            MerchantPurchaseResult
                .ALREADY_PURCHASED ->
                "This offer was already purchased."

            MerchantPurchaseResult
                .INSUFFICIENT_SOUL_POINTS ->
                "Not enough Soul Points."

            MerchantPurchaseResult
                .POTION_CAPACITY_FULL ->
                "Potion capacity is full."

            MerchantPurchaseResult
                .DUPLICATE_RUNE ->
                "Duplicate runes have no effect."

            MerchantPurchaseResult
                .INVALID_OFFER ->
                "The offer could not be completed."
        }

        Dialog(
            "Purchase Failed",
            skin
        ).apply {
            text(message)
            button("Close")
            isModal = true
            show(dialog.stage)
        }
    }

    private fun offerName(
        offer: MerchantOffer
    ): String {
        return when (offer.type) {
            MerchantOfferType.WEAPON -> {
                val levelText =
                    if (
                        offer.level >=
                        WeaponService.MAX_WEAPON_LEVEL
                    ) {
                        "Lv.15 (max lv)"
                    } else {
                        "Lv.${offer.level}"
                    }

                "${InventoryFormatting.itemName(offer.itemId)} " +
                    levelText
            }

            MerchantOfferType.POTION ->
                InventoryFormatting.itemName(
                    offer.itemId
                )

            MerchantOfferType.RUNE ->
                InventoryFormatting.itemName(
                    offer.itemId
                )
        }
    }
}
