// Naming helpers of ZenWave SDK not among the built-ins (docs/template-helpers.md).
// Upstream: zenwave-sdk CustomHandlebarsHelpers (camelCase, capitalize, lower), AsyncAPIHandlebarsHelpers (class names).

/** ZenWave NamingUtils.camelCase: split on whitespace, '-' and '.', all-caps words lowered, each word capitalized. */
function camelCase(text, options) {
    if (text == null) return null;
    var s = String(text);
    var out = "";
    var word = "";
    for (var i = 0; i <= s.length; i++) {
        var c = i < s.length ? s.charAt(i) : " ";
        if (c === " " || c === "\t" || c === "\n" || c === "\r" || c === "\f" || c === "\u000B" || c === "-" || c === ".") {
            out += _capitalize(_isAllUpperCase(word) ? word.toLowerCase() : word);
            word = "";
        } else {
            word += c;
        }
    }
    return out;
}

/** First character upper case (commons-lang StringUtils.capitalize). */
function capitalize(text, options) {
    return text == null ? null : _capitalize(String(text));
}

/** Lower case (handlebars.java StringHelpers.lower). */
function lower(text, options) {
    return text == null ? null : String(text).toLowerCase();
}

/** Dynamic partial name: ZenWave's relative template path ('../partials/prepare-headers') → partial file name. */
function partial(path, options) {
    var s = String(path);
    return s.substring(s.lastIndexOf("/") + 1);
}

function producerInterfaceName(serviceName, operationRoleType, options) {
    return _apiClassName(serviceName, operationRoleType);
}

/**
 * `Default` + interface name; `<interface>Impl` when the interface name already starts with `Default` (untagged
 * operations: service `DefaultService`), where ZenWave gives `DefaultDefaultServiceEventsProducer`.
 */
function producerClassName(serviceName, operationRoleType, options) {
    var name = _apiClassName(serviceName, operationRoleType);
    return name.indexOf("Default") === 0 ? name + "Impl" : "Default" + name;
}

function producerInMemoryName(serviceName, operationRoleType, options) {
    return "InMemory" + _apiClassName(serviceName, operationRoleType);
}

function consumerName(context, options) {
    var root = options.data.root;
    return _text(root.consumerPrefix) + context + _text(root.consumerSuffix);
}

function consumerServiceInterfaceName(context, options) {
    var root = options.data.root;
    return _text(root.consumerServicePrefix) + context + _text(root.consumerServiceSuffix);
}

function consumerServiceName(context, options) {
    return context + _text(options.data.root.consumerServiceSuffix);
}

function testDoubleName(context, options) {
    return context + _text(options.data.root.consumerServiceSuffix) + "TestDouble";
}

// AsyncAPIGenerator.getApiClassName; operationRoleType = OperationRoleType name (EVENT_PRODUCER, ...)
function _apiClassName(serviceName, operationRoleType) {
    var suffixes = {
        EVENT_PRODUCER: "EventsProducer",
        EVENT_CONSUMER: "EventsConsumer",
        COMMAND_PRODUCER: "CommandsProducer",
        COMMAND_CONSUMER: "CommandsConsumer"
    };
    return operationRoleType != null ? serviceName + suffixes[operationRoleType] : serviceName;
}

function _capitalize(s) {
    return s.length === 0 ? s : s.charAt(0).toUpperCase() + s.substring(1);
}

// commons-lang StringUtils.isAllUpperCase: non-empty, every character an upper-case letter
function _isAllUpperCase(s) {
    if (s.length === 0) return false;
    for (var i = 0; i < s.length; i++) {
        var c = s.charAt(i);
        if (c.toUpperCase() !== c || c.toLowerCase() === c) return false;
    }
    return true;
}

function _text(value) {
    return value == null ? "" : String(value);
}

// NamingUtils.asInstanceName (= built-in instanceName), for helpers that compare names
function _instanceName(name) {
    var s = camelCase(name);
    s = s.length === 0 ? s : s.charAt(0).toLowerCase() + s.substring(1);
    return s.split("<").join("").split(">").join("");
}
