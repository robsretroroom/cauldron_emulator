package com.swordfish.lemuroid.app.flint

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONArray
import org.json.JSONObject

/**
 * Collections: the player's own lists of games, Cauldron's alone. Each has an id, a name and its games, kept by their
 * file (the same game stays in a list after a rescan, when its number in the database may change). Saved in Cauldron's
 * settings, so Back up and Restore carry them.
 */
object Collections {
    class Collection(val id: String, val name: String, val files: List<String>)

    private const val KEY = "flint_collections"

    /** Raised on every change, so the library's tabs and counts are read again. */
    val version = mutableIntStateOf(0)

    /** The tab key of a collection, after Recent in the library. */
    fun tabKey(id: String) = "col:$id"

    fun idOfTab(key: String?): String? = key?.takeIf { it.startsWith("col:") }?.removePrefix("col:")

    fun all(ctx: Context): List<Collection> =
        runCatching {
            val arr = JSONArray(FlintPrefs.p(ctx).getString(KEY, "[]"))
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val g = o.optJSONArray("games") ?: JSONArray()
                Collection(o.getString("id"), o.getString("name"), (0 until g.length()).map { g.getString(it) })
            }
        }.getOrDefault(emptyList())

    fun get(
        ctx: Context,
        id: String,
    ): Collection? = all(ctx).firstOrNull { it.id == id }

    private fun save(
        ctx: Context,
        list: List<Collection>,
    ) {
        val arr = JSONArray()
        list.forEach { c -> arr.put(JSONObject().put("id", c.id).put("name", c.name).put("games", JSONArray(c.files))) }
        FlintPrefs.p(ctx).edit().putString(KEY, arr.toString()).apply()
        version.intValue++
    }

    /** A new, empty list; its id. */
    fun create(
        ctx: Context,
        name: String,
    ): String {
        val id = "c" + System.currentTimeMillis().toString(36)
        save(ctx, all(ctx) + Collection(id, name.trim(), emptyList()))
        return id
    }

    fun rename(
        ctx: Context,
        id: String,
        name: String,
    ) = save(ctx, all(ctx).map { if (it.id == id) Collection(it.id, name.trim(), it.files) else it })

    /** Deletes the list only; its games stay in the library. */
    fun delete(
        ctx: Context,
        id: String,
    ) = save(ctx, all(ctx).filter { it.id != id })

    fun contains(
        ctx: Context,
        id: String,
        file: String,
    ) = get(ctx, id)?.files?.contains(file) == true

    /** The lists [file] is in. */
    fun of(
        ctx: Context,
        file: String,
    ): List<String> = all(ctx).filter { file in it.files }.map { it.id }

    /** After a restore: the game is at [file] now. It takes the place of the one with its name that is in no library any more. */
    fun found(
        ctx: Context,
        ids: List<String>,
        file: String,
        library: Set<String>,
    ) {
        val name = HearthLink.nameOf(file)
        val old = all(ctx)
        if (old.none { it.id in ids && file !in it.files }) return
        save(
            ctx,
            old.map { c ->
                if (c.id !in ids || file in c.files) return@map c
                val gone = c.files.firstOrNull { it !in library && HearthLink.nameOf(it) == name }
                Collection(c.id, c.name, if (gone == null) c.files + file else c.files.map { if (it == gone) file else it })
            },
        )
    }

    /** Adds the game to the list, or takes it out when it is in. */
    fun toggle(
        ctx: Context,
        id: String,
        file: String,
    ) = save(
        ctx,
        all(ctx).map { c ->
            if (c.id != id) c else Collection(c.id, c.name, if (file in c.files) c.files - file else c.files + file)
        },
    )
}
