package com.blockid.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * BlockID Application class.
 * Annotated with @HiltAndroidApp to trigger Hilt's code generation
 * and establish the application-level dependency container.
 */
@HiltAndroidApp
class BlockIDApplication : Application()
