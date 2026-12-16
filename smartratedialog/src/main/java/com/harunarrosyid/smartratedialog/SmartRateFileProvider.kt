package com.harunarrosyid.smartratedialog

import androidx.core.content.FileProvider

/**
 * Dedicated [FileProvider] subclass to avoid AndroidManifest merger conflicts
 * with host applications that declare their own `androidx.core.content.FileProvider`.
 */
class SmartRateFileProvider : FileProvider()
