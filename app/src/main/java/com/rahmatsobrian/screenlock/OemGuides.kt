package com.rahmatsobrian.screenlock

data class OemGuide(val title: String, val steps: List<String>)

/** Menu names differ slightly between ROM versions; these are the usual paths. */
val OEM_GUIDES: List<OemGuide> = listOf(
    OemGuide(
        "Android 13+ (APK installed outside Play Store)",
        listOf(
            "If the Accessibility toggle is greyed out: open App info (button below).",
            "Tap the ⋮ menu (top right) > \"Allow restricted settings\" and confirm.",
            "Go back to Settings > Accessibility > Mat Screen Lock and turn it on."
        )
    ),
    OemGuide(
        "MIUI / HyperOS (Xiaomi, Redmi, POCO)",
        listOf(
            "Settings > Apps > Manage apps > Mat Screen Lock > turn on Autostart.",
            "Same screen > Battery saver > choose \"No restrictions\".",
            "Open Recents, long-press the Mat Screen Lock card (or tap its menu) and choose Lock.",
            "Settings > Battery > make sure power-saving modes do not restrict the app."
        )
    ),
    OemGuide(
        "ColorOS (OPPO / OnePlus)",
        listOf(
            "Settings > Apps > App management > Mat Screen Lock > Battery usage > Allow background activity.",
            "Same screen > turn on Allow auto launch.",
            "Recents: pull the app card down (or tap the ⋮ menu) and choose Lock."
        )
    ),
    OemGuide(
        "realme UI",
        listOf(
            "Settings > App management > App list > Mat Screen Lock > Battery usage > Allow background activity.",
            "Same screen > turn on Allow auto launch.",
            "Recents: tap the ⋮ menu on the app card and choose Lock."
        )
    ),
    OemGuide(
        "Funtouch OS (vivo / iQOO)",
        listOf(
            "Settings > Apps > Autostart (or i Manager > App manager > Autostart) > enable Mat Screen Lock.",
            "Settings > Battery > Background power consumption management > Mat Screen Lock > Allow.",
            "Recents: pull the app card down to lock it."
        )
    ),
    OemGuide(
        "XOS (Infinix / Tecno / itel)",
        listOf(
            "Phone Master (or Settings) > App management > Auto-start management > enable Mat Screen Lock.",
            "Settings > Battery > App power saving / Background app management > Mat Screen Lock > No limits.",
            "Recents: tap the lock icon on the app card."
        )
    ),
    OemGuide(
        "One UI (Samsung)",
        listOf(
            "Settings > Apps > Mat Screen Lock > Battery > Unrestricted.",
            "Settings > Battery > Background usage limits > remove Mat Screen Lock from Sleeping / Deep sleeping apps and add it to Never auto sleeping apps.",
            "Recents: tap the app icon on its card > Keep open."
        )
    ),
    OemGuide(
        "AOSP / Pixel / near-stock",
        listOf(
            "Settings > Apps > Mat Screen Lock > App battery usage > Unrestricted (or \"Don't optimize\").",
            "No autostart toggle exists on stock Android; the system restarts enabled accessibility services after reboot."
        )
    )
)
