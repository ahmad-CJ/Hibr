package com.hibr.design.data

import android.content.Context
import kotlinx.coroutines.launch

/** نقطة وصول بسيطة للخدمات المشتركة في التطبيق. */
object Services {
    lateinit var fonts: FontStore
        private set
    lateinit var images: ImageCache
        private set
    lateinit var projects: ProjectStore
        private set
    lateinit var music: MusicStore
        private set

    private var ready = false

    fun init(context: Context) {
        if (ready) return
        val app = context.applicationContext
        fonts = FontStore(app)
        images = ImageCache(app)
        projects = ProjectStore(app)
        music = MusicStore(app)
        BillingManager.init(app)
        Entitlements.init(app)
        ready = true
        Thread { com.hibr.design.engine.IconStore.load(app) }.start()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch { fonts.refreshCatalog() }
    }
}
