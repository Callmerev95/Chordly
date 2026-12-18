package com.chordly.data.sources

import android.security.NetworkSecurityPolicy
import com.chordly.BuildConfig
import com.chordly.data.sources.module.ModuleSandboxPolicy
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.Inet4Address
import java.net.Inet6Address

/**
 * Whether Chordly will send plain HTTP to [url]'s host, for the addresses a
 * person types in themselves: addons, WebDAV, a Resonance server.
 *
 * The manifest allows cleartext, because Android's network-security config
 * can name hosts but not address ranges, and an addon on a home server at
 * 192.168.x.x is the case that matters. So the line is drawn here instead:
 *
 *  - dev builds: any host, as before;
 *  - prod builds: only this phone (localhost, 127.0.0.1) and private-network
 *    addresses (192.168/16, 10/8, 172.16/12, 100.64/10 as Tailscale uses, IPv6
 *    unique-local), and `.local` names. Never link-local, and never a public
 *    host, where plain HTTP would put the traffic, and any addon token with
 *    it, on the open internet.
 *
 * The platform's own answer is still asked too, so a stricter policy set later
 * in the manifest is honoured.
 */
internal fun cleartextPermitted(url: String): Boolean {
    val host = url.trim().toHttpUrlOrNull()?.host ?: return true
    val platform = runCatching { NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(host) }
        .getOrDefault(true)
    if (!platform) return false
    return cleartextAllowedFor(host, BuildConfig.FLAVOR)
}

internal fun cleartextAllowedFor(host: String, flavor: String): Boolean =
    flavor == "dev" || isLocalNetworkHost(host)

/**
 * This phone, an address on the local network, or a `.local` (mDNS) name such
 * as `nas.local`, which only ever resolves on the local network. Never a
 * public host, and never link-local.
 */
internal fun isLocalNetworkHost(host: String): Boolean {
    val h = host.lowercase().trimEnd('.')
    if (h.isEmpty()) return false
    if (h == "localhost" || h.endsWith(".localhost")) return true
    if (h.endsWith(".local") && ModuleSandboxPolicy.ipLiteral(h) == null) return true

    val address = ModuleSandboxPolicy.ipLiteral(h) ?: return false
    if (address.isLinkLocalAddress) return false
    if (address.isLoopbackAddress) return true
    val bytes = address.address
    return when (address) {
        is Inet4Address -> {
            val first = bytes[0].toInt() and 0xff
            val second = bytes[1].toInt() and 0xff
            first == 10 ||
                (first == 172 && second in 16..31) ||
                (first == 192 && second == 168) ||
                (first == 100 && second in 64..127)
        }
        is Inet6Address -> (bytes[0].toInt() and 0xfe) == 0xfc
        else -> false
    }
}
