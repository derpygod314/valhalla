package com.example.valhalla.assets

object AssetPaths {

    object Audio {
        object Bgm {
            const val BOSS = "audio/bgm/boss.mp3"
            const val TITLE = "audio/bgm/title.mp3"
            const val PROLOGUE = "audio/bgm/prologue.mp3"
            const val HALL = "audio/bgm/hall.mp3"
            const val DUNGEON = "audio/bgm/dungeon.mp3"
            const val BATTLE = "audio/bgm/battle.mp3"
        }

        object Sfx {
            const val WEAPON_HIT =
                "audio/sfx/weapon_hit.ogg"
            const val BUTTON_PRESS =
                "audio/sfx/button_press.ogg"

            const val PLAYER_STEP =
                "audio/sfx/player_step.ogg"

            const val CHEST_OPEN =
                "audio/sfx/chest_open.ogg"

            const val PORTAL_OPEN =
                "audio/sfx/portal_open.ogg"

            const val SAVE =
                "audio/sfx/save.ogg"
        }
    }

    object Ui {
        const val TITLE_BACKGROUND =
            "textures/ui/title_background.png"

        const val PANEL =
            "textures/ui/panel.9.png"

        const val DIALOG =
            "textures/ui/dialog.9.png"

        const val BUTTON_NORMAL =
            "textures/ui/button_normal.9.png"

        const val BUTTON_PRESSED =
            "textures/ui/button_pressed.9.png"

        const val BUTTON_DISABLED =
            "textures/ui/button_disabled.9.png"

        const val SLIDER_TRACK =
            "textures/ui/slider_track.9.png"

        const val SLIDER_KNOB =
            "textures/ui/slider_knob.png"

        const val ICON_PAUSE =
            "textures/ui/icon_pause.png"

        const val ICON_QUEST =
            "textures/ui/icon_quest.png"

        const val ICON_INVENTORY =
            "textures/ui/icon_inventory.png"

        const val ICON_SKILL_TREE =
            "textures/ui/icon_skill_tree.png"

        const val ICON_INTERACT =
            "textures/ui/icon_interact.png"

        const val ICON_MOVE_UP =
            "textures/ui/icon_move_up.png"

        const val ICON_MOVE_DOWN =
            "textures/ui/icon_move_down.png"

        const val ICON_MOVE_LEFT =
            "textures/ui/icon_move_left.png"

        const val ICON_MOVE_RIGHT =
            "textures/ui/icon_move_right.png"
        const val ICON_ACTIVE_QUEST =
            "textures/ui/icon_active_quest.png"
        const val ICON_COMPLETED_QUEST =
            "textures/ui/icon_completed_quest.png"
    }

    object Terrain {

        const val FLOOR_PROLOGUE =
            "textures/terrain/floor_prologue.png"

        const val WALL_PROLOGUE =
            "textures/terrain/wall_prologue.png"

        const val FLOOR_HALL =
            "textures/terrain/floor_hall.png"

        const val WALL_HALL =
            "textures/terrain/wall_hall.png"

        const val FLOOR_ENDING =
            "textures/terrain/floor_ending.png"

        const val WALL_ENDING =
            "textures/terrain/wall_ending.png"

        const val FLOOR_DEFAULT =
            "textures/terrain/floor_default.png"

        const val WALL_DEFAULT =
            "textures/terrain/wall_default.png"

        const val FLOOR_RAINY =
            "textures/terrain/floor_rainy.png"

        const val WALL_RAINY =
            "textures/terrain/wall_rainy.png"

        const val FLOOR_HOT =
            "textures/terrain/floor_hot.png"

        const val WALL_HOT =
            "textures/terrain/wall_hot.png"

        const val PUDDLE =
            "textures/terrain/puddle.png"

        const val SCORCHED_GROUND =
            "textures/terrain/scorched_ground.png"

        const val SPAWN_MARKER =
            "textures/terrain/spawn_marker.png"

        const val PORTAL_CLOSED =
            "textures/terrain/portal_closed.png"

        const val PORTAL_OPEN =
            "textures/terrain/portal_open.png"

        fun textureFor(
            terrainId: String
        ): String {
            return when (terrainId.lowercase()) {
                "floor_prologue" ->
                    FLOOR_PROLOGUE

                "wall_prologue" ->
                    WALL_PROLOGUE

                "floor_hall" ->
                    FLOOR_HALL

                "wall_hall" ->
                    WALL_HALL

                "floor_ending" ->
                    FLOOR_ENDING

                "wall_ending" ->
                    WALL_ENDING

                "floor_rainy" ->
                    FLOOR_RAINY

                "wall_rainy" ->
                    WALL_RAINY

                "floor_hot" ->
                    FLOOR_HOT

                "wall_hot" ->
                    WALL_HOT

                "puddle" ->
                    PUDDLE

                "scorched_ground" ->
                    SCORCHED_GROUND

                "wall_default" ->
                    WALL_DEFAULT

                else ->
                    FLOOR_DEFAULT
            }
        }
    }

    object Special {

        const val NORMAL_CHEST =
            "textures/items/chest_normal.png"

        const val GREAT_CHEST =
            "textures/items/chest_great.png"

        const val ODIN =
            "textures/entities/odin.png"

        const val DWARF =
            "textures/entities/dwarf.png"

        const val MERCHANT =
            "textures/entities/merchant.png"
        const val TYR =
            "textures/entities/tyr.png"

        const val ULLR =
            "textures/entities/ullr.png"

        const val NJOROR =
            "textures/entities/njoror.png"
        const val PIXIE =
            "textures/entities/pixie.png"

        const val WEAPON_DESTROYER_9000 =
            "textures/entities/weapon_destroyer_9000.png"
        const val MAGNI =
            "textures/entities/magni.png"

        const val MODI =
            "textures/entities/modi.png"
        const val PIXIE_2 =
            PIXIE

        const val SAEHRIMNIR =
            "textures/entities/saehrimnir.png"
    }

    object Facing {
        const val PLAYER =
            "textures/entities/player_facing.png"

        const val ENEMY =
            "textures/entities/enemy_facing.png"
    }

    object Player {
        const val IDLE =
            "textures/entities/player_idle.png"

        const val MOVE =
            "textures/entities/player_move.png"

        fun idle(weapon: String) =
            "textures/entities/player_${weapon.lowercase()}_idle.png"

        fun move(weapon: String) =
            "textures/entities/player_${weapon.lowercase()}_move.png"

        fun attack(weapon: String) =
            "textures/entities/player_${weapon.lowercase()}_attack.png"
    }

    object Enemy {
        fun idle(enemyId: String) =
            "textures/entities/${enemyId}_idle.png"

        fun move(enemyId: String) =
            "textures/entities/${enemyId}_move.png"

        fun attack(enemyId: String) =
            "textures/entities/${enemyId}_attack.png"
    }

    object Particle {
        const val ARROW =
            "textures/particles/arrow.png"

        const val STAFF_NORMAL_ATTACK =
            "textures/particles/staff_normal_attack.png"

        const val FIRESTORM =
            "textures/particles/staff_firestorm.png"

        const val TELEPORT =
            "textures/particles/staff_teleport.png"

        const val CHARGED_THUNDER =
            "textures/particles/staff_charged_thunder.png"
    }

    object EffectIcon {
        const val STRENGTHEN =
            "textures/status_bar/strengthen.png"

        const val ARMORED =
            "textures/status_bar/armored.png"

        const val FRAGILE =
            "textures/status_bar/fragile.png"

        const val WEAKNESS =
            "textures/status_bar/weakness.png"

        const val FLAME =
            "textures/status_bar/flame.png"

        const val STUN =
            "textures/status_bar/stun.png"
    }

    object Data {
        const val CONTENT_MANIFEST =
            "data/content_manifest.json"
        const val MAPS =
            "data/maps/map_structures.json"

        const val FIXED_MAPS =
            "data/maps/fixed_maps.json"

        const val ROOM_D = "data/rooms/room_structures_default.json"
        const val ROOM_H = "data/rooms/room_structures_hot.json"
        const val ROOM_R = "data/rooms/room_structures_rainy.json"
        const val ENTITIES =
            "data/entities/entities.json"

        const val ITEMS =
            "data/items/items.json"

        const val WEAPONS =
            "data/items/weapons.json"

        const val EFFECTS =
            "data/items/effects.json"

        const val REWARDS =
            "data/items/rewards.json"

        const val QUESTS =
            "data/quests/quests.json"

        const val SKILLS =
            "data/skills/skills.json"

        const val DIALOG_CATALOG =
            "data/dialogs/dialog_catalog.json"
    }

    object InventoryIcon {

        fun weapon(type: String): String {
            return when (type.lowercase()) {
                "sword" ->
                    "textures/items/sword.png"

                "lance" ->
                    "textures/items/lance.png"

                "bow" ->
                    "textures/items/bow.png"

                "staff" ->
                    "textures/items/staff.png"

                else ->
                    "textures/items/sword.png"
            }
        }

        fun item(itemId: String): String? {
            return when (itemId.lowercase()) {
                "health_potion" ->
                    "textures/items/health_potion.png"

                "stamina_potion" ->
                    "textures/items/stamina_potion.png"

                "accelerate_potion" ->
                    "textures/items/accelerate_potion.png"

                "strength_potion" ->
                    "textures/items/strength_potion.png"

                "armor_potion" ->
                    "textures/items/armor_potion.png"

                "fragile_potion" ->
                    "textures/items/fragile_potion.png"

                "weakness_potion" ->
                    "textures/items/weakness_potion.png"

                "flame_potion" ->
                    "textures/items/flame_potion.png"

                "stun_potion" ->
                    "textures/items/stun_potion.png"

                "mimirs_tear" ->
                    "textures/items/mimirs_tear.png"

                "dwarves_steel" ->
                    "textures/items/dwarves_steel.png"

                "magni's_axe" ->
                    QuestItemIcon.MAGNIS_AXE

                "modi's_hammer" ->
                    QuestItemIcon.MODIS_HAMMER

                "gullfaxi" ->
                    QuestItemIcon.GULLFAXI

                else -> null
            }
        }
    }

    object Battle {

        const val NO_ABILITY =
            "textures/battle/no_ability.png"

        fun ability(
            weaponType: String,
            abilityNumber: Int
        ): String {
            val normalizedType = when (
                weaponType.lowercase()
            ) {
                "sword",
                "lance",
                "bow",
                "staff" -> weaponType.lowercase()

                else -> return NO_ABILITY
            }

            val normalizedNumber =
                abilityNumber.coerceIn(1, 4)

            return "textures/battle/" +
                "${normalizedType}_ability_" +
                "$normalizedNumber.png"
        }
    }

    object RuneIcon {

        const val MADNESS =
            "textures/runes/rune_madness.png"

        const val PURITY =
            "textures/runes/rune_purity.png"

        const val RUTHLESSNESS =
            "textures/runes/rune_ruthlessness.png"

        const val SLOTH =
            "textures/runes/rune_sloth.png"

        const val THORNS =
            "textures/runes/rune_thorns.png"

        fun forId(
            runeId: String
        ): String? {
            return when (runeId.lowercase()) {
                "rune_madness" ->
                    MADNESS

                "rune_purity" ->
                    PURITY

                "rune_ruthlessness" ->
                    RUTHLESSNESS

                "rune_sloth" ->
                    SLOTH

                "rune_thorns" ->
                    THORNS

                else -> null
            }
        }
    }

    object QuestItemIcon {

        const val MAGNIS_AXE =
            "textures/quest_items/magnis_axe.png"

        const val MODIS_HAMMER =
            "textures/quest_items/modis_hammer.png"

        const val GULLFAXI =
            "textures/quest_items/gullfaxi.png"

        fun forId(
            itemId: String
        ): String? {
            return when (itemId.lowercase()) {
                "magnis_axe" ->
                    MAGNIS_AXE

                "modis_hammer" ->
                    MODIS_HAMMER

                "gullfaxi" ->
                    GULLFAXI

                else -> null
            }
        }
    }

    object PerkIcon {

        const val TYR_BLESSING =
            "textures/perks/tyr_blessing.png"

        const val ULLR_BLESSING =
            "textures/perks/ullr_blessing.png"

        const val NJOROR_BLESSING =
            "textures/perks/njoror_blessing.png"

        const val MAGNI_MODI_BLESSING =
            "textures/perks/magni_modi_blessing.png"

        const val TERRAIN_NEGATION_RING =
            "textures/perks/terrain_negation_ring.png"

        const val ODINS_FINAL_BLESSING =
            "textures/perks/odins_final_blessing.png"

        fun forId(
            perkId: String
        ): String? {
            return when (perkId.lowercase()) {
                "tyr_blessing" ->
                    TYR_BLESSING

                "ullr_blessing" ->
                    ULLR_BLESSING

                "njoror_blessing" ->
                    NJOROR_BLESSING

                "magni_modi_blessing" ->
                    MAGNI_MODI_BLESSING

                "terrain_negation_ring" ->
                    TERRAIN_NEGATION_RING

                "odins_final_blessing" ->
                    ODINS_FINAL_BLESSING

                else -> null
            }
        }
    }
}
