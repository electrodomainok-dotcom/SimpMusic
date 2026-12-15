package com.maxrave.simpmusic.expect

import android.content.Context
import org.koin.mp.KoinPlatform.getKoin

actual fun vybraEsGo(): Boolean {
    val context: Context = getKoin().get()
    return context.packageName == "com.vybra.go"
}
