package com.feliapp

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.util.DebugLogger
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FeliApplication: Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader {
        val imageLoader = ImageLoader.Builder(this)
            .crossfade(true)
        if (BuildConfig.DEBUG) {
            imageLoader.logger(DebugLogger())
        }
        return imageLoader.build()

    }
}