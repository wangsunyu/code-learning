package com.example.day19

import com.google.protobuf.MessageLite
import com.google.protobuf.Parser
import okhttp3.MediaType
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Converter
import retrofit2.Retrofit
import java.lang.reflect.Type

/**
 * Retrofit Converter.Factory for protobuf (MessageLite).
 * Supports both requestBodyConverter and responseBodyConverter.
 * Can coexist with GsonConverterFactory in the same Retrofit instance.
 */
class ProtoConverterFactory : Converter.Factory() {

    override fun responseBodyConverter(
        type: Type,
        annotations: Array<out Annotation>,
        retrofit: Retrofit
    ): Converter<ResponseBody, *>? {
        val clazz = getMessageLiteClass(type) ?: return null
        val parser = try {
            clazz.getMethod("parser").invoke(null) as Parser<*>
        } catch (e: Exception) {
            throw IllegalStateException("Failed to get parser for $clazz", e)
        }
        return Converter<ResponseBody, MessageLite> { value ->
            parser.parseFrom(value.byteStream()) as MessageLite
        }
    }

    override fun requestBodyConverter(
        type: Type,
        parameterAnnotations: Array<out Annotation>,
        methodAnnotations: Array<out Annotation>,
        retrofit: Retrofit
    ): Converter<*, RequestBody>? {
        val clazz = getMessageLiteClass(type) ?: return null
        return Converter<MessageLite, RequestBody> { value ->
            RequestBody.create(MEDIA_TYPE, value.toByteArray())
        }
    }

    private fun getMessageLiteClass(type: Type): Class<*>? {
        return (type as? Class<*>)?.takeIf { MessageLite::class.java.isAssignableFrom(it) }
    }

    companion object {
        private val MEDIA_TYPE = MediaType.parse("application/x-protobuf")!!
    }
}
