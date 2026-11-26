package com.sholatapp.data

/**
 * Thread-safe latest-intent gate for optimistic local persistence.
 *
 * UI can publish each tap immediately, while a queued IO write commits only if
 * it still owns the newest token for its key. Tokens are monotonically
 * increasing across [clear], so a stale write from the previous local day can
 * never become current again after rollover.
 */
class LatestMutationGate {
    private val latestTokens = mutableMapOf<String, Long>()
    private var nextToken = 0L

    @Synchronized
    fun issue(key: String): Long {
        val token = ++nextToken
        latestTokens[key] = token
        return token
    }

    @Synchronized
    fun isCurrent(key: String, token: Long): Boolean = latestTokens[key] == token

    /** Invalidates every queued intent without resetting token monotonicity. */
    @Synchronized
    fun clear() {
        latestTokens.clear()
    }
}
