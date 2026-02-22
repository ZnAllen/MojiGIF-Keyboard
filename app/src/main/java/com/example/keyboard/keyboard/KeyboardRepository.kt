package com.example.keyboard.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object KeyboardRepository {
    private const val DATA_VERSION = 1
    private const val PREF_NAME = "keyboard_data"
    private const val KEY_DATA = "data"
    private const val KEY_VERSION = "version"
    private lateinit var context: Context

    private val emojiMap = mutableMapOf<String, MutableList<String>>()
    private val gifMap = mutableMapOf<String, MutableList<String>>()

    fun init(ctx: Context) {
        context = ctx.applicationContext
        load()
    }

    /* ================= 新增 ================= */

    fun addEmoji(emoji: String, category: String) {
        emojiMap.getOrPut(category) { mutableListOf() }.add(emoji)
        save()
    }

    fun addGif(path: String, category: String) {
        gifMap.getOrPut(category) { mutableListOf() }.add(path)
        save()
    }

    /* ================= 讀取 ================= */

    fun getCategories(type: ItemType): List<String> =
        when (type) {
            ItemType.EMOJI -> emojiMap.keys.toList().ifEmpty { listOf("常用") }
            ItemType.GIF -> gifMap.keys.toList().ifEmpty { listOf("未分類") }
        }

    fun getItems(type: ItemType, category: String): List<KeyboardItem> =
        when (type) {
            ItemType.EMOJI ->
                emojiMap[category].orEmpty().map {
                    KeyboardItem(ItemType.EMOJI, it, category)
                }
            ItemType.GIF ->
                gifMap[category].orEmpty().map {
                    KeyboardItem(ItemType.GIF, it, category)
                }
        }

    /* ================= 儲存 ================= */

    private fun save() {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val root = JSONObject()

        root.put("emoji", mapToJson(emojiMap))
        root.put("gif", mapToJson(gifMap))

        sp.edit()
            .putString(KEY_DATA, root.toString())
            .apply()
    }


    private fun load() {

        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        // 🔥 先清空記憶體（避免重複呼叫 init() 時資料疊加）
        emojiMap.clear()
        gifMap.clear()

        // 🔥 1️⃣ 先載入舊資料（如果有）
        val json = sp.getString(KEY_DATA, null)

        if (json != null) {
            try {
                val root = JSONObject(json)

                if (root.has("emoji")) {
                    jsonToMap(root.getJSONObject("emoji"), emojiMap)
                }

                if (root.has("gif")) {
                    jsonToMap(root.getJSONObject("gif"), gifMap)
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 🔥 2️⃣ 再檢查版本
        val savedVersion = sp.getInt(KEY_VERSION, 0)

        if (savedVersion < DATA_VERSION) {

            // ✅ 只補缺少資料，不清空
            initializeDefaultData()
            initializeDefaultGifsIfNeeded()

            sp.edit()
                .putInt(KEY_VERSION, DATA_VERSION)
                .apply()
        }

        // 🔥 3️⃣ 如果完全沒資料（第一次安裝）
        if (emojiMap.isEmpty() && gifMap.isEmpty()) {

            initializeDefaultData()
            initializeDefaultGifsIfNeeded()

            sp.edit()
                .putInt(KEY_VERSION, DATA_VERSION)
                .apply()
        }
    }


    private fun mapToJson(map: Map<String, List<String>>): JSONObject {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            obj.put(k, JSONArray(v))
        }
        return obj
    }

    private fun jsonToMap(obj: JSONObject, map: MutableMap<String, MutableList<String>>) {
        map.clear()
        obj.keys().forEach { key ->
            val arr = obj.getJSONArray(key)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                list.add(arr.getString(i))
            }
            map[key] = list
        }
    }
    fun getAllItems(): List<KeyboardItem> {
        val list = mutableListOf<KeyboardItem>()
        emojiMap.forEach { (category, emojis) ->
            emojis.forEach { list.add(KeyboardItem(ItemType.EMOJI, it, category)) }
        }
        gifMap.forEach { (category, gifs) ->
            gifs.forEach { list.add(KeyboardItem(ItemType.GIF, it, category)) }
        }
        return list
    }
    fun deleteItem(item: KeyboardItem) {
        when (item.type) {
            ItemType.EMOJI -> {
                emojiMap[item.category]?.remove(item.content)
                if (emojiMap[item.category]?.isEmpty() == true) {
                    emojiMap.remove(item.category)
                }
            }
            ItemType.GIF -> {
                gifMap[item.category]?.remove(item.content)
                if (gifMap[item.category]?.isEmpty() == true) {
                    gifMap.remove(item.category)
                }
            }
        }
        save()
    }
    private fun initializeDefaultData() {

        addDefaultEmojis("精選", listOf(
            "( ´ ▽ ` )ﾉ",
            "(≧▽≦)",
            "(๑•̀ㅂ•́)و✧",
            "(つ´ω`)つ",
            "(・∀・)",
            "(๑˃ᴗ˂)ﻭ",
            "(´▽｀)",
            "(｡･ω･｡)",
            "( ˘ω˘ )",
            "(￣▽￣)",
            "(⁄ ⁄•⁄ω⁄•⁄ ⁄)",
            "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧"
        ))


        addDefaultEmojis("開心", listOf(
            "(*´▽｀*)",
            "(≧∀≦)",
            "ヽ(✿ﾟ▽ﾟ)ノ",
            "٩(๑>◡<๑)۶",
            "(๑˘︶˘๑)",
            "(ﾉ´ヮ`)ﾉ*: ･ﾟ",
            "(￣▽￣)",
            "(๑˃ᴗ˂)ﻭ",
            "(☆▽☆)",
            "♪(´▽｀)",
            "(≧∇≦)b",
            "(๑´ڡ`๑)"
        ))


        addDefaultEmojis("難過", listOf(
            "(´；ω；｀)",
            "(╥﹏╥)",
            "(ಥ﹏ಥ)",
            "(っ˘̩╭╮˘̩)っ",
            "(இ﹏இ`｡)",
            "(ノ_<。)",
            "(｡•́︿•̀｡)",
            "( T_T)",
            "(；∀；)",
            "(._.)",
            "(´；д；`)",
            "(；ω；)"
        ))


        addDefaultEmojis("生氣", listOf(
            "(╬ಠ益ಠ)",
            "(＃`Д´)",
            "(ง •̀_•́)ง",
            "(ಠ_ಠ)",
            "(눈_눈)",
            "(｀Д´)",
            "(；¬д¬)",
            "(╯°□°）╯︵ ┻━┻",
            "(￣へ ￣ 凸)",
            "(¬_¬\")",
            "(ಠ益ಠ)",
            "(ง🔥Д🔥)ง"
        ))


        addDefaultEmojis("撒嬌", listOf(
            "(｡･ω･｡)",
            "(⁄ ⁄•⁄ω⁄•⁄ ⁄)",
            "(๑•́ ₃ •̀๑)",
            "(つ≧▽≦)つ",
            "(๑´•.̫ • `๑)",
            "( ˘ ³˘)♥",
            "(´｡• ᵕ •｡`)",
            "(๑>﹏<๑)",
            "(｡•̀ᴗ-)✧",
            "(๑´ڡ`๑)",
            "(๑´ㅂ`๑)",
            "(๑˘︶˘๑)"
        ))


        addDefaultEmojis("帥氣", listOf(
            "( ͡° ͜ʖ ͡°)",
            "(￣ー￣)",
            "(ಠ‿ಠ)",
            "(ಡωಡ)",
            "(๑•̀ㅂ•́)و✧",
            "(｀・ω・´)",
            "(☞ﾟヮﾟ)☞",
            "( ͡~ ͜ʖ ͡°)",
            "(¬‿¬)",
            "(ง🔥Д🔥)ง",
            "(⌐■_■)",
            "(ง°ل͜°)ง"
        ))


        addDefaultEmojis("日常", listOf(
            "( ˘ω˘ )",
            "(´-ω-`)",
            "(￣▽￣;)",
            "(´・ω・｀)",
            "(눈‸눈)",
            "( ˙-˙ )",
            "(._.)",
            "(￣□￣」)",
            "(－‸ლ)",
            "(；´∀｀)",
            "(´･_･`)",
            "(￣ー￣；)"
        ))


        addDefaultEmojis("特殊", listOf(
            "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧",
            "(≧∇≦)b",
            "ヽ(＾Д＾)ﾉ",
            "(ﾉ´ヮ`)ﾉ*: ･ﾟ",
            "✧(｡•̀ᴗ-)✧",
            "(ง°ل͜°)ง",
            "(☞ﾟ∀ﾟ)☞",
            "♪(´▽｀)",
            "(￣▽￣)ノ",
            "(☆▽☆)",
            "(๑•̀ㅂ•́)و✧",
            "(づ｡◕‿‿◕｡)づ"
        ))


        save()
    }
    private fun addDefaultEmojis(category: String, defaults: List<String>) {

        val list = emojiMap.getOrPut(category) { mutableListOf() }

        defaults.forEach { emoji ->
            if (!list.contains(emoji)) {
                list.add(emoji)
            }
        }
    }
    private fun initializeDefaultGifsIfNeeded() {

        addDefaultGifs("流螢", listOf(
            "default_gifs/firefly1.gif",
            "default_gifs/firefly2.gif",
            "default_gifs/firefly3.gif",
            "default_gifs/firefly4.gif",
            "default_gifs/firefly5.gif",
            "default_gifs/firefly6.gif",
            "default_gifs/firefly7.gif"
        ))
        addDefaultGifs("遐蝶", listOf(
            "default_gifs/castorice1.gif",
            "default_gifs/castorice2.gif",
            "default_gifs/castorice3.gif",
            "default_gifs/castorice4.gif",
            "default_gifs/castorice5.gif",
        ))


        save()
    }
    private fun addDefaultGifs(category: String, assetPaths: List<String>) {

        val list = gifMap.getOrPut(category) { mutableListOf() }

        assetPaths.forEach { assetPath ->

            val copiedPath = copyAssetToInternalStorage(assetPath)

            if (!list.contains(copiedPath)) {
                list.add(copiedPath)
            }
        }
    }
    private fun copyAssetToInternalStorage(assetPath: String): String {

        val fileName = assetPath.substringAfterLast("/")
        val outFile = File(context.filesDir, fileName)

        if (!outFile.exists()) {
            context.assets.open(assetPath).use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }

        return outFile.absolutePath
    }

}
