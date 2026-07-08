package com.honneybuu.tool.ui

import com.honneybuu.tool.ui.state.BuuToolSession

fun tr(en: String, de: String): String {
    return if (BuuToolSession.useGerman) de else en
}
