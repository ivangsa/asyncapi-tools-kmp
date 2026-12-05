package com.asyncapi.kmp.modelina.metamodel

/**
 * Options for the input processors.
 *
 * Fields come with R.007 / their processors (core-design §4): `jsonSchema` (M1.018), `openapi` (M3.x).
 * Deprecated upstream `interpreter` field dropped (D20). `asyncapi` (parser-js options) not needed: AsyncAPI
 * input arrives pre-parsed (map contract); `typescript` excluded (D3).
 */
public class ProcessorOptions
