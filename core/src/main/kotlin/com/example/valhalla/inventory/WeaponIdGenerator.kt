package com.example.valhalla.inventory

import java.util.UUID

object WeaponIdGenerator {

    fun create(): String {
        return UUID.randomUUID().toString()
    }
}
