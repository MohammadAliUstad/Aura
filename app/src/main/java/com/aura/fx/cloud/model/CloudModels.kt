package com.aura.fx.cloud.model

/** A look someone shared to the store. [settingsJson] is a full AuraSettings snapshot. */
data class StoreTheme(
    val id: String,
    val name: String,
    val author: String,
    val settingsJson: String,
    val downloads: Long,
)

/** A look saved to the signed-in account. */
data class Preset(val id: String, val name: String, val settingsJson: String)
