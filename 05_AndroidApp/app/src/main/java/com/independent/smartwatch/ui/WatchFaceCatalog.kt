package com.independent.smartwatch.ui

import com.independent.smartwatch.R

data class WatchFaceItem(
    val label: String,
    val resId: Int
)

object WatchFaceCatalog {
    val items: List<WatchFaceItem> = listOf(
        WatchFaceItem("Kid Krishna", R.drawable.watchface_krishna),
        WatchFaceItem("Bunny Chibi", R.drawable.watchface_anime),
        WatchFaceItem("Animated Me", R.drawable.watchface_avatar),
        WatchFaceItem("Bal Ganesha", R.drawable.watchface_ganesha),
        WatchFaceItem("Cyber Me", R.drawable.watchface_cyberme),
        WatchFaceItem("Sakura Kitty", R.drawable.watchface_sakura),
        WatchFaceItem("Shiba Cloud", R.drawable.watchface_shiba),
        WatchFaceItem("Bamboo Panda", R.drawable.watchface_panda),
        WatchFaceItem("Astro Cat", R.drawable.watchface_astrocat),
        WatchFaceItem("Ramen Frog", R.drawable.watchface_ramen),
        WatchFaceItem("Runner Chibi", R.drawable.watchface_runner),
        WatchFaceItem("Fit Buddy", R.drawable.watchface_fitbuddy),
        WatchFaceItem("Coach Chibi", R.drawable.watchface_coach),
        WatchFaceItem("Workout Pal", R.drawable.watchface_workout)
    )
}
