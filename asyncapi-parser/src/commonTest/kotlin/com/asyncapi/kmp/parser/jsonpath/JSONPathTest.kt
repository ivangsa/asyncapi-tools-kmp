package com.asyncapi.kmp.parser.jsonpath

import com.asyncapi.kmp.parser.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Upstream: zenwave dsl-kotlin io/zenwave360/language/utils/JSONPathTest.kt (MIT, ZenWave's Authors and Contributors).
 * The upstream 120 KB `complete.json` is replaced by a small fixture of the same shape; counts differ accordingly.
 */
class JSONPathTest {

    private val jsonMap = parseJson(
        """
        {
          "javadoc": "ZenWave Online Food Delivery - Orders Module.",
          "imports": ["com.example:artifact:RELEASE"],
          "config": {"basePackage": "io.zenwave360.example.orders", "persistence": "mongodb"},
          "apis": {
            "default": {"type": "asyncapi", "role": "provider", "config": {"uri": "orders/src/main/resources/apis/asyncapi.yml"}},
            "RestaurantsAsyncAPI": {"type": "asyncapi", "role": "client"},
            "Third": {"type": "openapi", "role": "client"}
          },
          "enums": {"OrderStatus": {"hasValue": false}, "EnumWithValue": {"hasValue": true}},
          "entities": {
            "CustomerOrder": {
              "javadoc": null,
              "options": {"aggregate": true},
              "fields": {
                "orderTime": {"name": "orderTime", "type": "Instant", "isEnum": false, "initialValue": "Instant.now()",
                              "javadoc": "orderTime javadoc", "validations": {"required": {"name": "required"}}},
                "status": {"name": "status", "type": "String"},
                "total": {"name": "total", "type": "Long"}
              }
            },
            "Customer": {"fields": {"name": {"name": "name", "type": "String"}, "email": {"name": "email", "type": "String"}}}
          },
          "relationships": {
            "OneToOne": {
              "OneToOne_Customer{address}_Address{customer}": {"type": "OneToOne", "name": "r1", "from": "Customer", "to": "Address", "toOptions": {"Id": true}}
            },
            "OneToMany": {"OneToMany_A_B": {"type": "OneToMany", "name": "r2", "from": "A", "to": "B"}}
          },
          "services": {
            "OrdersService": {
              "aggregates": ["CustomerOrder"],
              "methods": {
                "cancelOrder": {"options": {"a": 1, "b": 2}, "optionsList": [1, 2]},
                "searchOrders": {"options": {"post": {"path": "/search", "params": {"param1": "String"}}}}
              }
            },
            "OrdersService2": {"aggregates": ["CustomerOrder", "Aggregate2"]}
          },
          "locations": {"entities.Customer.body": [2967, 3283, 85, 45, 98, 4]},
          "problems": []
        }
        """.trimIndent(),
    ) as Map<String, Any?>

    @Test
    fun testValidatorExpressions() {
        val relationships = JSONPath.get(jsonMap, "$.relationships[*][*]", listOf<Map<String, Any?>>())
        assertEquals(2, relationships.size)
        assertEquals(5, JSONPath.get(jsonMap, "$..fields[*]", listOf<Map<String, Any?>>()).size)
        val first = relationships.first()
        listOf("type", "name", "from", "to").forEach { assertTrue(JSONPath.get<Any>(first, "$.$it") != null) }
        assertEquals(2, JSONPath.get(jsonMap, "$.services.OrdersService.methods[*]", listOf<Map<String, Any?>>()).size)
        assertTrue(JSONPath.get<List<Any?>>(jsonMap, "$.locations.['entities.Customer.body']") != null)
    }

    @Test
    fun testBasicPropertyAccess() {
        assertEquals("ZenWave Online Food Delivery - Orders Module.", JSONPath.get(jsonMap, "$.javadoc"))
        assertEquals("io.zenwave360.example.orders", JSONPath.get(jsonMap, "$.config.basePackage"))
        assertEquals("mongodb", JSONPath.get(jsonMap, "$.config.persistence"))
    }

    @Test
    fun testArrayAccess() {
        assertEquals("com.example:artifact:RELEASE", JSONPath.get(jsonMap, "$.imports[0]"))
        assertEquals(listOf("com.example:artifact:RELEASE"), JSONPath.get(jsonMap, "$.imports"))
    }

    @Test
    fun testNestedMapAccess() {
        assertEquals("asyncapi", JSONPath.get(jsonMap, "$.apis.default.type"))
        assertEquals("provider", JSONPath.get(jsonMap, "$.apis.default.role"))
        assertEquals("orders/src/main/resources/apis/asyncapi.yml", JSONPath.get(jsonMap, "$.apis.default.config.uri"))
        assertEquals("client", JSONPath.get(jsonMap, "$.apis.RestaurantsAsyncAPI.role"))
    }

    @Test
    fun testMapSizeAccess() {
        assertEquals(3, JSONPath.get<Map<*, *>>(jsonMap, "$.apis")?.size ?: 0)
        assertEquals(2, JSONPath.get<Map<*, *>>(jsonMap, "$.entities")?.size ?: 0)
        assertEquals(3, JSONPath.get<Map<*, *>>(jsonMap, "$.entities.CustomerOrder.fields")?.size ?: 0)
    }

    @Test
    fun testBooleanValues() {
        assertFalse(JSONPath.get(jsonMap, "$.enums.OrderStatus.hasValue", false))
        assertTrue(JSONPath.get(jsonMap, "$.enums.EnumWithValue.hasValue", false))
        assertTrue(JSONPath.get(jsonMap, "$.entities.CustomerOrder.options.aggregate", false))
        assertFalse(JSONPath.get(jsonMap, "$.entities.CustomerOrder.fields.orderTime.isEnum", true))
    }

    @Test
    fun testDefaultValues() {
        assertEquals("default", JSONPath.get(jsonMap, "$.nonexistent", "default"))
        assertEquals(emptyList<String>(), JSONPath.get(jsonMap, "$.nonexistent", emptyList<String>()))
        assertEquals(emptyMap<String, Any>(), JSONPath.get(jsonMap, "$.nonexistent", emptyMap<String, Any>()))
    }

    @Test
    fun testNullValues() {
        assertNull(JSONPath.get<Any>(jsonMap, "$.entities.CustomerOrder.javadoc"))
        assertNull(JSONPath.get<Any>(jsonMap, "$.nonexistent.path"))
    }

    @Test
    fun testComplexNestedAccess() {
        val base = "$.entities.CustomerOrder.fields.orderTime"
        assertEquals("Instant", JSONPath.get(jsonMap, "$base.type"))
        assertEquals("Instant.now()", JSONPath.get(jsonMap, "$base.initialValue"))
        assertTrue(JSONPath.get<Any>(jsonMap, "$base.validations.required") != null)
        assertEquals("orderTime javadoc", JSONPath.get(jsonMap, "$base.javadoc"))
    }

    @Test
    fun testServiceMethods() {
        assertEquals(listOf("CustomerOrder"), JSONPath.get(jsonMap, "$.services.OrdersService.aggregates"))
        assertEquals(listOf("CustomerOrder", "Aggregate2"), JSONPath.get(jsonMap, "$.services.OrdersService2.aggregates"))
        assertEquals(2, JSONPath.get<Map<*, *>>(jsonMap, "$.services.OrdersService.methods.cancelOrder.options")?.size)
        assertEquals(2, JSONPath.get<List<*>>(jsonMap, "$.services.OrdersService.methods.cancelOrder.optionsList")?.size)
        assertEquals("/search", JSONPath.get(jsonMap, "$.services.OrdersService.methods.searchOrders.options.post.path"))
        assertEquals("String", JSONPath.get(jsonMap, "$.services.OrdersService.methods.searchOrders.options.post.params.param1"))
    }

    @Test
    fun testRelationships() {
        val key = "$.relationships.OneToOne.OneToOne_Customer{address}_Address{customer}"
        assertEquals("Customer", JSONPath.get(jsonMap, "$key.from"))
        assertEquals(true, JSONPath.get(jsonMap, "$key.toOptions.Id"))
    }

    @Test
    fun testProblemsArray() {
        assertEquals(0, JSONPath.get(jsonMap, "$.problems", listOf<Any>()).size)
    }

    @Test
    fun testLocationsWithSpecialKeys() {
        assertEquals(
            listOf<Any?>(2967L, 3283L, 85L, 45L, 98L, 4L),
            JSONPath.get<List<Any?>>(jsonMap, "$.locations.['entities.Customer.body']"),
        )
    }

    @Test
    fun testWildcardAccess() {
        assertEquals(3, JSONPath.get<List<*>>(jsonMap, "$.apis[*]")?.size)
        assertEquals(2, JSONPath.get<List<*>>(jsonMap, "$.services[*]")?.size)
    }

    @Test
    fun testDeepWildcardPatterns() {
        assertEquals(2, JSONPath.get(jsonMap, "relationships[*][*]", listOf<Map<*, *>>()).size)
        assertEquals(5, JSONPath.get(jsonMap, "entities[*].fields[*]", listOf<Map<*, *>>()).size)
    }

    @Test
    fun testEdgeCases() {
        assertEquals(jsonMap, JSONPath.get(jsonMap, "$"))
        assertEquals(jsonMap, JSONPath.get(jsonMap, ""))
        assertNull(JSONPath.get<Any>(null, "$.any.path"))
        assertEquals("default", JSONPath.get(null, "$.any.path", "default"))
        assertNull(JSONPath.get<Any>(jsonMap, "$.invalid[999]"))
        assertNull(JSONPath.get<Any>(jsonMap, "$.invalid.deeply.nested.path"))
    }

    @Test
    fun testTypeCoercion() {
        val stringValue: String? = JSONPath.get(jsonMap, "$.javadoc")
        assertEquals("ZenWave Online Food Delivery - Orders Module.", stringValue)
        val listValue: List<String>? = JSONPath.get(jsonMap, "$.imports")
        assertEquals(listOf("com.example:artifact:RELEASE"), listValue)
        val mapValue: Map<String, Any>? = JSONPath.get(jsonMap, "$.config")
        assertEquals("io.zenwave360.example.orders", mapValue?.get("basePackage"))
    }

    @Test
    fun testRecursiveDescentPatterns() {
        assertEquals(5, JSONPath.get(jsonMap, "$..fields[*]", listOf<Map<String, Any?>>()).size)
        assertTrue(JSONPath.get(jsonMap, "$..name", listOf<String>()).size > 5)
        assertEquals(5, JSONPath.get(jsonMap, "$..fields[*].type", listOf<String>()).size)
    }

    @Test
    fun `typed accessors and getAll`() {
        assertEquals("mongodb", JSONPath.getString(jsonMap, "$.config.persistence"))
        assertEquals("x", JSONPath.getString(jsonMap, "$.config.missing", "x"))
        assertNull(JSONPath.getString(jsonMap, "$.problems"))
        assertEquals(true, JSONPath.getBoolean(jsonMap, "$.enums.EnumWithValue.hasValue"))
        assertEquals(1L, JSONPath.getNumber(jsonMap, "$.services.OrdersService.methods.cancelOrder.options.a"))
        assertEquals(3, JSONPath.getMap(jsonMap, "$.apis")?.size)
        assertEquals(1, JSONPath.getList(jsonMap, "$.imports")?.size)
        assertEquals(listOf<Any?>("asyncapi"), JSONPath.getAll(jsonMap, "$.apis.default.type"))
        assertEquals(emptyList(), JSONPath.getAll(jsonMap, "$.nope"))
    }

    @Test
    fun `filters`() {
        val apis = "$.apis[?(@.role == 'client')]"
        assertEquals(listOf("asyncapi", "openapi"), JSONPath.get<List<String>>(jsonMap, "$apis.type"))
        assertEquals(1, JSONPath.get<List<*>>(jsonMap, "$.apis[?(@.role == 'client' && @.type == 'openapi')]")?.size)
        assertEquals(3, JSONPath.get<List<*>>(jsonMap, "$.apis[?(@.role == 'provider' || @.role != 'provider')]")?.size)
        assertEquals(1, JSONPath.get<List<*>>(jsonMap, "$.apis[?(@.config)]")?.size)
        assertEquals(listOf("A"), JSONPath.get<List<String>>(jsonMap, "$.relationships.OneToMany[?(@.name <= 'r2')].from"))
        assertEquals(listOf<Any?>(2L), JSONPath.get<List<Any?>>(jsonMap, "$.services.OrdersService.methods.cancelOrder.optionsList[?(@ > 1)]"))
        assertNull(JSONPath.get<Any>(jsonMap, "$.apis[?(broken)]"))
        assertEquals(emptyList(), JSONPath.get(jsonMap, "$.apis[?(@.role == 'none')]", emptyList<Any?>()))
    }

    @Test
    fun `set on maps and lists`() {
        val doc = parseJson("""{"a": {"b": 1, "l": [1, 2]}, "items": [{"k": 1}, {"k": 2}]}""")
        assertTrue(JSONPath.set(doc, "$.a.b", "x"))
        assertEquals("x", JSONPath.get(doc, "$.a.b"))
        assertTrue(JSONPath.set(doc, "$.a.l[0]", 9L))
        assertTrue(JSONPath.set(doc, "$.a.l[2]", 3L))
        assertEquals(listOf<Any?>(9L, 2L, 3L), JSONPath.get<List<Any?>>(doc, "$.a.l"))
        assertTrue(JSONPath.set(doc, "$.items[*].k", 0L))
        assertEquals(listOf<Any?>(0L, 0L), JSONPath.get<List<Any?>>(doc, "$.items[*].k"))
        assertTrue(JSONPath.set(doc, "$.items[?(@.k == 0)].flag", true))
        assertEquals(listOf<Any?>(true, true), JSONPath.get<List<Any?>>(doc, "$.items[*].flag"))
        assertFalse(JSONPath.set(doc, "$.missing.x", 1))
        assertFalse(JSONPath.set(doc, "$..k", 1))
        assertFalse(JSONPath.set(doc, "$", 1))
    }
}
