package com.asyncapi.kmp.generator.html

internal actual fun jsNumberText(value: Double): String = js("String")(value).unsafeCast<String>()
