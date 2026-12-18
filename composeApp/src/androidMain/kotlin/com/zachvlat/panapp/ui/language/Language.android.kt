package com.zachvlat.panapp.ui.language

import android.content.res.Resources
import android.os.LocaleList

internal actual fun applyLanguage(tag: String?) {
    LocaleList.setDefault(
        if (tag == null) Resources.getSystem().configuration.locales else LocaleList.forLanguageTags(tag),
    )
}
