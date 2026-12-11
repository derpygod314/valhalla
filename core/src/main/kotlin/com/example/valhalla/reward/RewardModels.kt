package com.example.valhalla.reward

sealed class GrantedReward {

    data class Item(
        val itemId: String,
        val amount: Int
    ) : GrantedReward()

    data class Weapon(
        val type: String,
        val level: Int
    ) : GrantedReward()
}

data class RewardResult(
    val rank: Int,
    val rewards: List<GrantedReward>
) {
    fun displayText(): String {
        if (rewards.isEmpty()) {
            return "No reward."
        }

        return rewards.joinToString(
            separator = "\n"
        ) { reward ->
            when (reward) {
                is GrantedReward.Item ->
                    "${reward.itemId.toDisplayName()} x${reward.amount}"

                is GrantedReward.Weapon ->
                    "${reward.type.toDisplayName()} Lv.${reward.level}"
            }
        }
    }
}

private fun String.toDisplayName(): String {
    return split('_')
        .joinToString(" ") { part ->
            part.replaceFirstChar {
                it.uppercase()
            }
        }
}
