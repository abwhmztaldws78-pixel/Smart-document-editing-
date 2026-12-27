package com.example.data.model

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object DocumentSerializer {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listType = Types.newParameterizedType(List::class.java, DocBlock::class.java)
    private val adapter = moshi.adapter<List<DocBlock>>(listType)
    private val pageSetupAdapter = moshi.adapter(PageSetup::class.java)

    fun toJson(blocks: List<DocBlock>): String = adapter.toJson(blocks)

    fun fromJson(json: String?): List<DocBlock> {
        if (json.isNullOrBlank()) return listOf(DocBlock())
        return try {
            val parsed = adapter.fromJson(json)
            if (parsed.isNullOrEmpty()) listOf(DocBlock()) else parsed
        } catch (_: Exception) {
            listOf(DocBlock(text = json))
        }
    }

    fun pageSetupToJson(pageSetup: PageSetup): String = pageSetupAdapter.toJson(pageSetup)

    fun pageSetupFromJson(json: String?): PageSetup {
        if (json.isNullOrBlank()) return PageSetup()
        return try {
            pageSetupAdapter.fromJson(json) ?: PageSetup()
        } catch (_: Exception) {
            PageSetup()
        }
    }
}
