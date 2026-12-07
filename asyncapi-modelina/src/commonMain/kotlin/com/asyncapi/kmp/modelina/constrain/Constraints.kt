@file:JvmName("ConstraintHelpers")

package com.asyncapi.kmp.modelina.constrain

import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Port of `helpers/Constraints.ts`. Helper names in Kotlin style (`NO_NUMBER_START_CHAR` -> `noNumberStartChar`, ...).

// QUIRK Q8 (fixed): upstream `!isNaN(+firstChar)` also matches whitespace/line terminators ⇒ `" a"` -> `"number_ a"`.
// Ours: only `[0-9]` counts as a number start.
public fun noNumberStartChar(value: String): String {
    if (value.isNotEmpty() && value[0] in '0'..'9') {
        return "number_$value"
    }
    return value
}

/**
 * Because a lot of the other constrain functions (such as noNumberStartChar, noEmptyValue, etc) they might manipulate the property names by append, prepend, or manipulate it any other way.
 * We then need to make sure that they don't clash with any existing properties, this is what this function handles.
 * If so, prepend `reserved_` to the property name and recheck.
 *
 * @param constrainedObjectModel the current constrained object model, which contains already existing constrained properties
 * @param objectModel the raw object model which is non-constrained to the output language.
 * @param propertyName one of the properties in objectModel which might have been manipulated
 * @param namingFormatter the name formatter which are used to format the property key
 */
public fun noDuplicateProperties(
    constrainedObjectModel: ConstrainedObjectModel,
    objectModel: ObjectModel,
    propertyName: String,
    namingFormatter: (value: String) -> String,
): String {
    // Make sure that the given property name is formatted correctly for further comparisons
    val formattedPropertyName = namingFormatter(propertyName)
    var newPropertyName = propertyName
    val alreadyPartOfMetaModel = objectModel.properties.keys
        .filter { key -> propertyName != key } // Filter out the potential same property name that we can safely ignore for this check.
        .contains(formattedPropertyName)
    val alreadyPartOfConstrainedModel = constrainedObjectModel.properties.keys.contains(formattedPropertyName)
    if (alreadyPartOfMetaModel || alreadyPartOfConstrainedModel) {
        newPropertyName = "reserved_$propertyName"
        newPropertyName = noDuplicateProperties(
            constrainedObjectModel,
            objectModel,
            newPropertyName,
            namingFormatter,
        )
    }
    return newPropertyName
}

/**
 * Because a lot of the other constrain functions (such as noNumberStartChar, noEmptyValue, etc) they might manipulate the enum keys by append, prepend, or manipulate it any other way.
 * We then need to make sure that they don't clash with any existing enum keys, this is what this function handles.
 * If so, prepend `reserved_` to the enum key and recheck.
 *
 * @param constrainedEnumModel the current constrained enum model, which contains already existing constrained enum keys
 * @param enumModel the raw enum model which is non-constrained to the output language.
 * @param enumKey one of the enum keys in enumModel which might have been manipulated.
 * @param namingFormatter the name formatter which are used to format the enum key.
 * @param enumKeyToCheck the enum key to use for checking if it already exist, defaults to enumKey.
 * @param onNameChange callback to change the name of the enum key that needs to be returned.
 * @param onNameChangeToCheck callback to change the enum key which is being checked as part of the existing models.
 * @return the potential new enum key that does not clash with existing enum keys.
 */
@JvmOverloads
public fun noDuplicateEnumKeys(
    constrainedEnumModel: ConstrainedEnumModel,
    enumModel: EnumModel,
    enumKey: String,
    namingFormatter: (value: String) -> String,
    enumKeyToCheck: String = enumKey,
    onNameChange: (currentEnumKey: String) -> String = { currentEnumKey -> "reserved_$currentEnumKey" },
    onNameChangeToCheck: (currentEnumKey: String) -> String = onNameChange,
): String {
    var keyToCheck = enumKeyToCheck
    val formattedEnumKey = namingFormatter(keyToCheck)
    var newEnumKey = enumKey

    val alreadyPartOfMetaModel = enumModel.values
        .map { model -> model.key }
        .filter { key -> keyToCheck != key }
        .contains(formattedEnumKey)
    val alreadyPartOfConstrainedModel = constrainedEnumModel.values
        .map { model -> model.key }
        .contains(formattedEnumKey)

    if (alreadyPartOfMetaModel || alreadyPartOfConstrainedModel) {
        newEnumKey = onNameChange(newEnumKey)
        keyToCheck = onNameChangeToCheck(keyToCheck)
        newEnumKey = noDuplicateEnumKeys(
            constrainedEnumModel,
            enumModel,
            newEnumKey,
            namingFormatter,
            keyToCheck,
            onNameChange,
            onNameChangeToCheck,
        )
    }
    return newEnumKey
}

public fun noEmptyValue(value: String): String {
    if (value == "") {
        return "empty"
    }
    return value
}

public fun noReservedKeywords(
    propertyName: String,
    reservedKeywordCallback: (value: String) -> Boolean,
): String {
    if (reservedKeywordCallback(propertyName)) {
        return "reserved_$propertyName"
    }
    return propertyName
}

@JvmOverloads
public fun checkForReservedKeyword(
    word: String,
    wordList: List<String>,
    forceLowerCase: Boolean = true,
): Boolean {
    var wordListToCheck = wordList.toList()
    var wordToCheck = word
    if (forceLowerCase) {
        wordListToCheck = wordListToCheck.map { value -> value.lowercase() }
        wordToCheck = wordToCheck.lowercase()
    }
    return wordListToCheck.contains(wordToCheck)
}
