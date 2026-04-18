package com.example.day19

import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonWriter

/**
 * 无反射的 User TypeAdapter，手动读写 JSON 流。
 * 处理 tags 为 null、空数组、以及未知字段的情况。
 */
class UserTypeAdapter : TypeAdapter<User>() {

    override fun write(out: JsonWriter, value: User) {
        out.beginObject()
        out.name("id").value(value.id)
        out.name("name").value(value.name)
        out.name("tags")
        out.beginArray()
        value.tags?.forEach { out.value(it) }
        out.endArray()
        out.endObject()
    }

    override fun read(reader: JsonReader): User {
        var id = 0
        var name = ""
        var tags: List<String>? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextInt()
                "name" -> name = reader.nextString()
                "tags" -> {
                    val list = mutableListOf<String>()
                    reader.beginArray()
                    while (reader.hasNext()) {
                        list.add(reader.nextString())
                    }
                    reader.endArray()
                    tags = list
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return User(id, name, tags ?: emptyList())
    }
}

data class User(val id: Int, val name: String, val tags: List<String>?)
