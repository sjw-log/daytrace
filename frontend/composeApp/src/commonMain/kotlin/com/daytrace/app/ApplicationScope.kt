package com.daytrace.app

import kotlinx.coroutines.CoroutineScope

/**
 * Lives as long as the app process. For work that must finish after a screen closes,
 * such as the note editor's last autosave.
 */
class ApplicationScope(scope: CoroutineScope) : CoroutineScope by scope
