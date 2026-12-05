package com.asyncapi.kmp.modelina.jscompat

internal actual fun jsDoubleToString(value: Double): String = js("String")(value).unsafeCast<String>()
