package com.example.valhalla.world

object WorldIdentityService {

    fun ensureIds(
        world: GeneratedWorld
    ) {
        val usedEntityIds =
            mutableSetOf<String>()

        world.entities.forEachIndexed { index, entity ->

            var id = entity.runtimeId

            if (
                id.isBlank() ||
                id in usedEntityIds
            ) {
                id = buildString {
                    append("world:")
                    append(world.id)
                    append(":entity:")
                    append(entity.definitionId)
                    append(":")
                    append(entity.position.x)
                    append(":")
                    append(entity.position.y)
                    append(":")
                    append(index)
                }

                entity.runtimeId = id
            }

            usedEntityIds += id
        }

        val usedBlockIds =
            mutableSetOf<String>()

        world.specialBlocks.forEachIndexed { index, block ->

            var id = block.runtimeId

            if (
                id.isBlank() ||
                id in usedBlockIds
            ) {
                id = buildString {
                    append("world:")
                    append(world.id)
                    append(":special:")
                    append(block.type.name)
                    append(":")
                    append(block.position.x)
                    append(":")
                    append(block.position.y)
                    append(":")
                    append(index)
                }

                block.runtimeId = id
            }

            usedBlockIds += id
        }
    }
}
