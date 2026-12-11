package com.example.valhalla.data

class FloorSnapshotState {
    var schemaVersion: Int = 2

    var location: String = ""
    var floor: Int = 0
    var mapSeed: Long = 0L
    var worldId: String = ""

    var portalOpen: Boolean = false

    var entities:
        MutableList<EntitySnapshotState> =
        mutableListOf()

    var specialBlocks:
        MutableList<SpecialBlockSnapshotState> =
        mutableListOf()
}

class EntitySnapshotState {
    var runtimeId: String = ""
    var definitionId: String = ""
    var aiProfile: String = ""

    var x: Int = 0
    var y: Int = 0
    var inheritedScalePercent: Int = 100
    var facing: String = "UP"

    var active: Boolean = true

    var health: Int = -1
    var stamina: Int = -1
    var tier: String = "NORMAL"
    var summonedByRuntimeId: String = ""
}

class SpecialBlockSnapshotState {
    var runtimeId: String = ""

    var type: String = ""
    var contentId: String = ""

    var x: Int = 0
    var y: Int = 0

    var active: Boolean = true
}
