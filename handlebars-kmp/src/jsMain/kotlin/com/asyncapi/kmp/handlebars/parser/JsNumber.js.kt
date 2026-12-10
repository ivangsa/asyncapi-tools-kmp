package com.asyncapi.kmp.handlebars.parser

internal actual fun jsDoubleToString(value: Double): String = js("String")(value).unsafeCast<String>()
