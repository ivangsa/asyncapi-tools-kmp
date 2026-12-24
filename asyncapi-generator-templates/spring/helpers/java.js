// Java helpers of ZenWave SDK AsyncAPIHandlebarsHelpers, over the resolved AsyncAPI 3 map.
// Options come from the root context (options.data.root). No regexes (D15-safe, portable).
// Upstream: zenwave-sdk plugins/asyncapi-generator templates/AsyncAPIHandlebarsHelpers.java

/**
 * Value of option [name]; an error when it is not set. The package options are needed only by the side the role
 * generates (producers: `producerApiPackage`, consumers: `consumerApiPackage`), so the manifest cannot require them.
 */
function requiredOption(name, options) {
    var value = options.data.root[name];
    if (value == null || value === "") {
        throw new Error("option '" + name + "' is required: role '" + options.data.root.role + "' generates code in that package");
    }
    return value;
}

/** true when useEnterpriseEnvelope and an operation (or one of its messages) declares an envelope java type. */
function hasEnterpriseEnvelope(operation, options) {
    var root = options.data.root;
    var ext = root.envelopeJavaTypeExtensionName;
    var types = [];
    var operations = _isList(operation) ? _toArray(operation) : [operation];
    for (var i = 0; i < operations.length; i++) {
        var op = operations[i];
        if (op == null) continue;
        var messages = _operationMessages(op);
        for (var j = 0; j < messages.length; j++) {
            if (messages[j][ext] != null) types.push(messages[j][ext]);
        }
        if (op[ext] != null) types.push(op[ext]);
    }
    return root.useEnterpriseEnvelope === true && types.length > 0;
}

/** The only message (by identity) of the operations, else null. Feeds `messageType single=(typeName ...)`. */
function singleMessage(operations, options) {
    var messages = _uniqueMessages(operations);
    return messages.length === 1 ? messages[0] : null;
}

/**
 * Payload type of a functional consumer: the envelope type when useEnterpriseEnvelope and exactly one envelope type
 * is declared (several: `Object`); else the single message's type (hash `single`, built-in `typeName`), else `Object`.
 */
function messageType(operations, options) {
    var root = options.data.root;
    var ext = root.envelopeJavaTypeExtensionName;
    var envelopes = [];
    var messages = _uniqueMessages(operations);
    for (var i = 0; i < messages.length; i++) {
        if (messages[i][ext] != null) envelopes.push(messages[i][ext]);
    }
    var list = _isList(operations) ? _toArray(operations) : [operations];
    for (var j = 0; j < list.length; j++) {
        if (list[j] != null && list[j][ext] != null) envelopes.push(list[j][ext]);
    }
    if (root.useEnterpriseEnvelope === true && envelopes.length > 0) {
        return envelopes.length === 1 ? String(envelopes[0]) : "Object";
    }
    var single = options.hash.single;
    return messages.length === 1 && single != null && single !== "" ? String(single) : "Object";
}

/**
 * Method name suffix avoiding erasure clashes: separator + message type when messages are exposed (or reactive) and
 * the operation has several messages. Adaptation: the message java type comes as hash `type` (built-in `typeName`),
 * since script helpers cannot call built-ins (ZenWave reads `x--javaTypeSimpleName`).
 */
function methodSuffix(message, operation, options) {
    var root = options.data.root;
    var doExposeMessage = String(options.hash.exposeMessage) === "true";
    if (doExposeMessage || root.exposeMessage === true || root.style === "reactive") {
        if (_operationMessages(operation).length > 1) {
            return _text(root.methodAndMessageSeparator) + _text(options.hash.type);
        }
    }
    return null;
}

/** Messages of an operation / list of operations with runtime headers; a message itself otherwise. */
function hasRuntimeHeaders(context, options) {
    var property = options.data.root.runtimeHeadersProperty;
    var messages = _messageValues(context);
    if (messages.length === 0) {
        return context != null && typeof context === "object" && !_isList(context) && _runtimeExpressions(context, property).length > 0;
    }
    for (var i = 0; i < messages.length; i++) {
        if (_runtimeExpressions(messages[i], property).length > 0) return true;
    }
    return false;
}

/** `java.util.Map.entry("name", "expression"), ...` of the message's runtime headers. */
function runtimeHeadersMap(message, options) {
    var expressions = _runtimeExpressions(message, options.data.root.runtimeHeadersProperty);
    var out = [];
    for (var i = 0; i < expressions.length; i++) {
        out.push("java.util.Map.entry(\"" + _escapeJava(expressions[i][0]) + "\", \"" + _escapeJava(expressions[i][1]) + "\")");
    }
    return out.join(", ");
}

/** Kafka binding key present and no header named like the generated `withKafkaKey` setter. */
function canGenerateKafkaKeySetter(message, options) {
    if (_get(message, ["bindings", "kafka", "key"]) == null) return false;
    var headers = _get(message, ["headers", "properties"]);
    if (headers == null) return true;
    var names = Object.keys(headers);
    for (var i = 0; i < names.length; i++) {
        if (_instanceName(names[i]) === "withKafkaKey") return false;
    }
    return true;
}

function hasStringKafkaKeyExpression(message, options) {
    return _kafkaKeyExpression(message, options.data.root.runtimeHeadersProperty) != null
        && _get(message, ["bindings", "kafka", "key", "type"]) === "string";
}

/** Java type of a header property schema. */
function propertyType(property, options) {
    var type = property == null ? null : property.type;
    var format = property == null ? null : property.format;
    if (format === "date") return "LocalDate";
    if (format === "date-time") return "Instant";
    if (type === "integer" && format === "int32") return "Integer";
    if (type === "integer" && format === "int64") return "Long";
    if (type === "number") return "BigDecimal";
    if (type === "boolean") return "Boolean";
    if (type === "string") return "String";
    return "Object";
}

/** Classes to import (`java.time.Instant`, sorted) for the header property types of the messages. */
function headerPropertyTypeImports(messages, options) {
    var values = _isList(messages) ? _toArray(messages) : _values(messages);
    var imports = [];
    for (var i = 0; i < values.length; i++) {
        var headers = _get(values[i], ["headers", "properties"]);
        if (headers == null) continue;
        var names = Object.keys(headers);
        for (var j = 0; j < names.length; j++) {
            var header = headers[names[j]];
            if (header == null) continue;
            if (header.format === "date") _addUnique(imports, "java.time.LocalDate");
            if (header.format === "date-time") _addUnique(imports, "java.time.Instant");
            if (header.type === "number") _addUnique(imports, "java.math.BigDecimal");
        }
    }
    imports.sort();
    return imports;
}

/**
 * Ids of the operations' channels, each once, in first-use order (ZenWave: `x--channel` values through a `HashSet`).
 * The channel id is its key in `channels` (else `components.channels`).
 */
function channelNames(operations, options) {
    var document = options.data.root.asyncapi;
    var names = [];
    var list = _isList(operations) ? _toArray(operations) : [operations];
    for (var i = 0; i < list.length; i++) {
        var channel = list[i] == null ? null : list[i].channel;
        var id = _keyOf(_get(document, ["channels"]), channel);
        if (id == null) id = _keyOf(_get(document, ["components", "channels"]), channel);
        if (id != null) _addUnique(names, id);
    }
    return names;
}

/**
 * Imports of the messages' payload classes: `modelPackage.*` when Modelina generates some of them, then the class of
 * each Avro payload (sorted), generated by the Avro tooling in the namespace of its record.
 */
function modelImports(messages, options) {
    var values = _isList(messages) ? _toArray(messages) : _values(messages);
    var modelina = false;
    var avro = [];
    for (var i = 0; i < values.length; i++) {
        var className = _avroClassName(values[i]);
        if (className == null) modelina = true;
        else _addUnique(avro, className);
    }
    avro.sort();
    return modelina ? [requiredOption("modelPackage", options) + ".*"].concat(avro) : avro;
}

// namespace.Name of the message's Avro payload, null when it is not a named Avro type
function _avroClassName(message) {
    var payload = _get(message, ["payload"]);
    var format = _get(payload, ["schemaFormat"]);
    if (format == null || String(format).indexOf("application/vnd.apache.avro") !== 0) return null;
    var schema = _get(payload, ["x-parser-original-payload"]) || _get(payload, ["schema"]);
    var name = _get(schema, ["name"]);
    if (name == null) return null;
    if (name.indexOf(".") >= 0) return name;
    if (!schema.namespace) {
        throw new Error("Avro type '" + name + "' needs a namespace: Java code cannot import classes of the default package");
    }
    return schema.namespace + "." + name;
}

// key of value (by identity) in map, null when absent
function _keyOf(map, value) {
    if (map == null || value == null) return null;
    var keys = Object.keys(map);
    for (var i = 0; i < keys.length; i++) {
        if (map[keys[i]] === value) return keys[i];
    }
    return null;
}

// header name -> runtime expression (headers in order, then the kafka binding key as kafka_messageKey)
function _runtimeExpressions(message, property) {
    var out = [];
    var headers = _get(message, ["headers", "properties"]);
    if (headers != null) {
        var names = Object.keys(headers);
        for (var i = 0; i < names.length; i++) {
            var schema = headers[names[i]];
            if (schema != null && typeof schema[property] === "string") out.push([names[i], schema[property]]);
        }
    }
    var keyExpression = _kafkaKeyExpression(message, property);
    if (keyExpression != null) {
        var replaced = false;
        for (var j = 0; j < out.length; j++) {
            if (out[j][0] === "kafka_messageKey") {
                out[j][1] = keyExpression;
                replaced = true;
            }
        }
        if (!replaced) out.push(["kafka_messageKey", keyExpression]);
    }
    return out;
}

function _kafkaKeyExpression(message, property) {
    var key = _get(message, ["bindings", "kafka", "key"]);
    return key == null || key[property] == null ? null : key[property];
}

// AbstractAsyncapiGenerator.operationMessageValues: messages of an operation or of a list of operations
function _messageValues(context) {
    if (context == null || typeof context !== "object") return [];
    if (_isList(context)) {
        var out = [];
        var list = _toArray(context);
        for (var i = 0; i < list.length; i++) {
            if (_isOperation(list[i])) out = out.concat(_operationMessages(list[i]));
        }
        return out;
    }
    return _isOperation(context) ? _operationMessages(context) : [];
}

// _messageValues without duplicates (by identity), as ZenWave operationMessageValues
function _uniqueMessages(context) {
    var all = _messageValues(context);
    var out = [];
    for (var i = 0; i < all.length; i++) {
        if (out.indexOf(all[i]) < 0) out.push(all[i]);
    }
    return out;
}

function _isOperation(value) {
    return value != null && typeof value === "object" && value.action != null;
}

// operation.messages when present, else the channel's messages (built-in operationMessages rule)
function _operationMessages(operation) {
    if (operation == null || typeof operation !== "object") return [];
    if (operation.messages != null) return _toArray(operation.messages);
    var channel = operation.channel;
    return channel == null || channel.messages == null ? [] : _values(channel.messages);
}

function _get(value, path) {
    var current = value;
    for (var i = 0; i < path.length; i++) {
        if (current == null || typeof current !== "object") return null;
        current = current[path[i]];
    }
    return current == null ? null : current;
}

function _isList(value) {
    return value != null && typeof value === "object" && typeof value.length === "number";
}

function _toArray(list) {
    var out = [];
    for (var i = 0; i < list.length; i++) out.push(list[i]);
    return out;
}

function _values(map) {
    if (map == null || typeof map !== "object") return [];
    var keys = Object.keys(map);
    var out = [];
    for (var i = 0; i < keys.length; i++) out.push(map[keys[i]]);
    return out;
}

function _addUnique(list, value) {
    if (list.indexOf(value) < 0) list.push(value);
}

// commons-text StringEscapeUtils.escapeJava (as used by ZenWave)
function _escapeJava(text) {
    var s = String(text);
    var out = "";
    for (var i = 0; i < s.length; i++) {
        var c = s.charAt(i);
        var code = s.charCodeAt(i);
        if (c === "\"") out += "\\\"";
        else if (c === "\\") out += "\\\\";
        else if (c === "\b") out += "\\b";
        else if (c === "\n") out += "\\n";
        else if (c === "\t") out += "\\t";
        else if (c === "\f") out += "\\f";
        else if (c === "\r") out += "\\r";
        else if (code < 32 || code > 0x7f) out += "\\u" + ("0000" + code.toString(16).toUpperCase()).slice(-4);
        else out += c;
    }
    return out;
}
