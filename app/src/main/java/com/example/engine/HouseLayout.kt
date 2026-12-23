package com.example.engine

import com.example.model.Aabb
import com.example.model.Vec3
import com.example.model.WallShadowSpot

/**
 * Spatial blueprint of Teru's house (1 unit = 1m, Y-up, floor at y=0, ceiling at y=2.75).
 *
 * Rooms:
 *  - Estudio de Teru (Streaming Room): x[-3.4, 3.4], z[2.0, 7.0]
 *  - Pasillo (Hallway):                x[-1.15, 1.15], z[-3.2, 2.0]
 *  - Cuarto de Hija (Bedroom):         x[-3.0, 3.0], z[-8.0, -3.2]
 */
object HouseLayout {
    const val CEILING_H = 2.75f
    const val PLAYER_EYE_Y = 1.50f
    const val PLAYER_RADIUS = 0.28f

    // Interactable anchor points
    val PC_DESK_POS = Vec3(-2.35f, 1.0f, 4.30f)
    val HIJA_BED_POS = Vec3(-1.35f, 0.72f, -6.30f)
    val BREAKER_POS = Vec3(-1.05f, 1.32f, 0.10f)
    val HIJA_DOOR_POS = Vec3(0.0f, 1.1f, -3.20f)
    val HALL_SWITCH_POS = Vec3(1.05f, 1.25f, 1.25f)

    // Light positions
    val DESK_LAMP_POS = Vec3(-2.90f, 1.15f, 3.55f)
    val CRT_LIGHT_POS = Vec3(-2.45f, 1.22f, 4.35f)
    val HALL_LIGHT_POS = Vec3(0.0f, 2.52f, -0.60f)
    val HIJA_NIGHTLIGHT_POS = Vec3(-0.35f, 0.85f, -7.15f)

    // Spawns
    val P1_SPAWN = Vec3(-0.35f, PLAYER_EYE_Y, 4.25f)
    const val P1_SPAWN_YAW = -0.82f // Angled toward both CRT desk & dark hallway doorway

    val P2_SPAWN = Vec3(0.45f, PLAYER_EYE_Y, -1.35f)
    const val P2_SPAWN_YAW = 0.0f // Looking north toward Hija's door

    // 8 wall-mounted spawn points where La Sombra materializes flat against walls
    val SHADOW_SPOTS = listOf(
        WallShadowSpot("estudio_door_right", 2.05f, 0.0f, 2.07f, 0f, 1f, false),
        WallShadowSpot("estudio_east", 3.32f, 0.0f, 3.70f, -1f, 0f, false),
        WallShadowSpot("hall_west_south", -1.07f, 0.0f, 0.95f, 1f, 0f, false),
        WallShadowSpot("hall_east_mid", 1.07f, 0.0f, -0.85f, -1f, 0f, false),
        WallShadowSpot("hall_west_north", -1.07f, 0.0f, -2.05f, 1f, 0f, false),
        WallShadowSpot("hija_west", -2.92f, 0.0f, -5.05f, 1f, 0f, true),
        WallShadowSpot("hija_north", 1.45f, 0.0f, -7.92f, 0f, 1f, true),
        WallShadowSpot("hija_east", 2.92f, 0.0f, -6.45f, -1f, 0f, true)
    )

    // Solid furniture & wall colliders (2D XZ footprint)
    val SOLID_BOXES = listOf(
        // Desk in Estudio
        Aabb(-3.4f, 0f, 3.15f, -2.18f, 1.4f, 5.45f),
        // Bookshelf East wall Estudio
        Aabb(2.85f, 0f, 4.35f, 3.4f, 2.2f, 6.25f),
        // Bed in Hija room
        Aabb(-2.95f, 0f, -7.85f, -0.85f, 0.8f, -5.45f),
        // Nightstand in Hija room
        Aabb(-0.75f, 0f, -7.65f, -0.05f, 0.7f, -6.85f),
        // Closet East wall Hija room
        Aabb(2.35f, 0f, -6.20f, 3.0f, 2.3f, -4.45f)
    )

    /**
     * Checks whether a circle (x, z, radius) lies strictly inside the walkable floorplan
     * and does not intersect furniture or a closed door.
     */
    fun canWalkTo(x: Float, z: Float, doorOpen: Boolean, r: Float = PLAYER_RADIUS): Boolean {
        val inEstudio = x >= -3.4f + r && x <= 3.4f - r && z >= 2.0f + r && z <= 7.0f - r
        val inHall = x >= -1.15f + r && x <= 1.15f - r && z >= -3.2f + r && z <= 2.0f - r
        val inSouthDoorway = x >= -0.78f + r && x <= 0.78f - r && z >= 1.72f && z <= 2.32f
        val inHija = x >= -3.0f + r && x <= 3.0f - r && z >= -8.0f + r && z <= -3.2f - r
        val inNorthDoorway = doorOpen && x >= -0.68f + r && x <= 0.68f - r && z >= -3.52f && z <= -2.88f

        if (!inEstudio && !inHall && !inSouthDoorway && !inHija && !inNorthDoorway) {
            return false
        }

        for (box in SOLID_BOXES) {
            if (x + r > box.minX && x - r < box.maxX && z + r > box.minZ && z - r < box.maxZ) {
                return false
            }
        }
        return true
    }
}
