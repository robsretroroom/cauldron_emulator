package com.swordfish.lemuroid.app.flint

/**
 * The keys and accounts of the artwork sources, a part at a time, as Hearth shows them. What is stored stays one text for each source, in the settings,
 * in backups and in what comes from Hearth: "clientId:clientSecret" for IGDB, "devid|devpassword|user|password" for ScreenScraper.
 */
object Keys {
    /** One field. [secret] shows as dots. [name]: how a message calls it. */
    class Part(val source: Scraper, val index: Int, val title: String, val sub: String, val name: String, val secret: Boolean = true)

    /** All eight, in Hearth's order and words. */
    val parts =
        listOf(
            Part(Scrapers.SteamGridDb, 0, "SteamGridDB key", "Free from steamgriddb.com. Saving it gets missing artwork", "the key"),
            Part(Scrapers.TheGamesDb, 0, "TheGamesDB key", "Free from thegamesdb.net. Also used for details", "the key"),
            Part(Scrapers.Igdb, 0, "IGDB client id", "Free Twitch developer application, dev.twitch.tv", "the client id", secret = false),
            Part(Scrapers.Igdb, 1, "IGDB client secret", "From the same Twitch application", "the client secret"),
            Part(Scrapers.ScreenScraper, 0, "ScreenScraper developer id", "ScreenScraper asks apps for developer credentials, see screenscraper.fr", "the developer id", secret = false),
            Part(Scrapers.ScreenScraper, 1, "ScreenScraper developer password", "Goes with the developer id", "the developer password"),
            Part(Scrapers.ScreenScraper, 2, "ScreenScraper user name", "Your free ScreenScraper account. Optional, gives more requests", "the user name", secret = false),
            Part(Scrapers.ScreenScraper, 3, "ScreenScraper password", "Goes with the user name. Optional", "the password"),
        )

    /** The sign between the parts of a source's text, null where it is one key. */
    private fun sign(s: Scraper): Char? =
        when (s) {
            Scrapers.Igdb -> ':'
            Scrapers.ScreenScraper -> '|'
            else -> null
        }

    private fun count(s: Scraper) = parts.count { it.source === s }

    /** The parts of a stored text, always as many as the source has. Too few signs leave the rest empty; of too many the last part takes the rest, so nothing is ever lost. */
    fun split(
        s: Scraper,
        stored: String,
    ): List<String> {
        val by = sign(s) ?: return listOf(stored)
        val n = count(s)
        return stored.split(by, limit = n).let { it + List(n - it.size) { "" } }
    }

    fun get(
        p: Part,
        stored: String,
    ): String = split(p.source, stored)[p.index]

    /** The sign in [typed] that would break the stored text, null when it can be saved. The last part takes the rest, so any sign can stand there. */
    fun breaks(
        p: Part,
        typed: String,
    ): Char? = sign(p.source)?.takeIf { it in typed && p.index < count(p.source) - 1 }

    /** [stored] with this one part changed. An empty part keeps its place; with all of them empty there is no key. */
    fun with(
        p: Part,
        stored: String,
        typed: String,
    ): String {
        val by = sign(p.source) ?: return typed
        val all = split(p.source, stored).toMutableList().also { it[p.index] = typed }
        return if (all.all { it.isBlank() }) "" else all.joinToString(by.toString())
    }

    /** Whether a source has what it needs to be asked: IGDB both parts, ScreenScraper both of the developer's. */
    fun ready(
        s: Scraper,
        stored: String,
    ): Boolean =
        when {
            !s.needsKey() -> true
            s === Scrapers.Igdb || s === Scrapers.ScreenScraper -> split(s, stored).take(2).all { it.isNotBlank() }
            else -> stored.isNotBlank()
        }
}
