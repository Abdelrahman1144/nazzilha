package com.abdo.tanzeel;

import java.net.InetAddress;
import java.util.Locale;

/**
 * Android's own name resolution, from the Java side.
 *
 * The extractor runs inside the app's embedded runtime; on a cold start (a link shared into the app, or
 * the phone still bringing the radio up) its first lookup can fail with "No address associated with
 * hostname" before Android has a usable network. Resolving the host here first, and waiting a moment for
 * it, both settles the radio and fills Android's DNS cache, so the extractor's own lookup succeeds.
 */
final class Net {

    private Net() { }

    static String host(String url) {
        if (url == null) return null;
        try {
            String h = java.net.URI.create(url).getHost();
            return h == null || h.isEmpty() ? null : h;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Waits up to ms for the host to resolve. True when it did. */
    static boolean await(String url, long ms) {
        String h = host(url);
        if (h == null) return true;
        long end = System.currentTimeMillis() + ms;
        while (true) {
            try {
                if (InetAddress.getAllByName(h).length > 0) return true;
            } catch (Throwable ignored) { }
            if (System.currentTimeMillis() >= end) return false;
            try { Thread.sleep(300); } catch (InterruptedException e) { return false; }
        }
    }

    /** True for the failures that a short wait and one more try can actually cure. */
    static boolean transientError(Throwable t) {
        String m = String.valueOf(t == null ? "" : t.getMessage()).toLowerCase(Locale.ROOT);
        return m.contains("errno 7") || m.contains("errno -2") || m.contains("no address associated")
                || m.contains("name resolution") || m.contains("unable to resolve host")
                || m.contains("network is unreachable") || m.contains("temporary failure")
                || m.contains("connection reset") || m.contains("timed out");
    }
}
