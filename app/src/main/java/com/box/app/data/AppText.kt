package com.box.app.data

import androidx.annotation.StringRes
import com.box.app.AppApplication

internal fun appText(@StringRes resId: Int, vararg args: Any): String {
    return AppApplication.appContext.getString(resId, *args)
}
