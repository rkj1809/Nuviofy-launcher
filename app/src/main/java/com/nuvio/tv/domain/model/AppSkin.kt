package com.nuvio.tv.domain.model

/** A theme to pick: a built-in one ([AppSkin]), or one someone made (`MyTheme`). */
interface ThemeChoice {
    /** What it is saved as. */
    val key: String
}

/** A theme: how menus, buttons and panels are drawn. The colour theme ([AppTheme]) is picked separately. */
enum class AppSkin : ThemeChoice {
    CLASSIC,
    GLASS,
    MATERIAL,
    NEWFLIX;

    override val key get() = name

    companion object {
        /** Only Material and Newflix are exposed in Settings; legacy Classic/Glass values default to Newflix. */
        fun of(name: String?): AppSkin = when (name) {
            MATERIAL.name -> MATERIAL
            NEWFLIX.name -> NEWFLIX
            else -> NEWFLIX
        }
    }
}
