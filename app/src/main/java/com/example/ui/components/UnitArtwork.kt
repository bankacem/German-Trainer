package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R
import com.example.data.CefrLevel

@DrawableRes
fun unitIllustrationRes(
    unitNumber: Int,
    level: CefrLevel = CefrLevel.A1,
    isCareerTrack: Boolean = false
): Int {
    if (unitNumber == 0) return R.drawable.img_unit_greetings
    if (isCareerTrack) {
        return when (unitNumber) {
            1 -> R.drawable.img_theme_transport
            2 -> R.drawable.img_theme_health
            3 -> R.drawable.img_theme_work
            4 -> R.drawable.img_unit_home
            5 -> R.drawable.img_theme_work
            6 -> R.drawable.img_theme_work
            7 -> R.drawable.img_unit_food
            8 -> R.drawable.img_theme_shopping
            else -> R.drawable.img_theme_work
        }
    }
    return when (level) {
        CefrLevel.A1 -> when (unitNumber) {
            1 -> R.drawable.img_unit_home
            2 -> R.drawable.img_unit_greetings
            3 -> R.drawable.img_unit_family
            4 -> R.drawable.img_unit_time
            5 -> R.drawable.img_unit_food
            6 -> R.drawable.img_unit_home
            7 -> R.drawable.img_theme_shopping
            8 -> R.drawable.img_theme_nature
            else -> R.drawable.img_unit_home
        }
        CefrLevel.A2 -> when (unitNumber) {
            1 -> R.drawable.img_theme_transport
            2 -> R.drawable.img_theme_work
            3 -> R.drawable.img_theme_health
            4 -> R.drawable.img_unit_home
            5 -> R.drawable.img_unit_time
            6 -> R.drawable.img_theme_shopping
            7 -> R.drawable.img_theme_work
            8 -> R.drawable.img_unit_greetings
            else -> R.drawable.img_theme_transport
        }
        CefrLevel.B1 -> when (unitNumber) {
            1 -> R.drawable.img_theme_work
            2 -> R.drawable.img_theme_work
            3 -> R.drawable.img_theme_nature
            4 -> R.drawable.img_unit_family
            5 -> R.drawable.img_unit_greetings
            6 -> R.drawable.img_theme_transport
            7 -> R.drawable.img_unit_family
            8 -> R.drawable.img_theme_shopping
            else -> R.drawable.img_theme_nature
        }
        CefrLevel.B1_PLUS -> when (unitNumber) {
            1 -> R.drawable.img_theme_work
            2 -> R.drawable.img_theme_work
            3 -> R.drawable.img_unit_time
            4 -> R.drawable.img_theme_work
            5 -> R.drawable.img_theme_health
            6 -> R.drawable.img_theme_shopping
            7 -> R.drawable.img_unit_family
            8 -> R.drawable.img_unit_greetings
            else -> R.drawable.img_theme_work
        }
        CefrLevel.B2 -> when (unitNumber) {
            1 -> R.drawable.img_theme_health
            2 -> R.drawable.img_theme_nature
            3 -> R.drawable.img_theme_work
            4 -> R.drawable.img_unit_family
            5 -> R.drawable.img_unit_greetings
            6 -> R.drawable.img_unit_time
            7 -> R.drawable.img_theme_shopping
            8 -> R.drawable.img_theme_transport
            else -> R.drawable.img_theme_work
        }
    }
}
