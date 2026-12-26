package io.github.miaiplus;

/** Explicit APK profiles. Never infer compatibility from a version prefix or class availability. */
public final class HostCompatibility {
    private static volatile boolean modern;
    /** 8.3.50 and later: same model bindings as 8.3.30, but OkHttp/Okio and the HTTP getter were repackaged. */
    private static volatile boolean repacked;
    /** 8.4.30.1022: de-obfuscated OkHttp/Okio, renamed LLM clients and config, renamed config getters. */
    private static volatile boolean latest;
    private HostCompatibility() {}

    static boolean select(String versionName, long versionCode) {
        String profile = profile(versionName, versionCode);
        modern = profile.equals("modern") || profile.equals("repacked") || profile.equals("deobfuscated");
        repacked = profile.equals("repacked") || profile.equals("deobfuscated");
        latest = profile.equals("deobfuscated");
        return !profile.equals("unsupported");
    }

    /** Which pinned binding set an installed XiaoAi matches. Pure, so a diagnostic export can ask too. */
    static String profile(String versionName, long versionCode) {
        if (versionCode == 508002065L && "8.2.65.4714".equals(versionName)) return "legacy";
        // 8.2.66 keeps every 8.2.65 class and member the module uses; host risk checks and call service changed.
        if (versionCode == 508002066L && "8.2.66.8912".equals(versionName)) return "legacy";
        if (versionCode == 508003030L && "8.3.30.4420".equals(versionName)) return "modern";
        // 8.3.50 renamed every OkHttp/Okio package and moved the memory HTTP getter, nothing else in the model path.
        if (versionCode == 508003050L && "8.3.50.9319".equals(versionName)) return "repacked";
        // 8.4.30 ships OkHttp/Okio under their real names, renames the LLM clients and config, renames the
        // config getters and moves the memory summary call to com.aios.osbot.memory.claw...LlmService.
        if (versionCode == 508004030L && "8.4.30.1022".equals(versionName)) return "deobfuscated";
        return "unsupported";
    }

    static boolean modern() { return modern; }
    static boolean latest() { return latest; }
    static String choose(String legacy, String current) { return modern ? current : legacy; }
    /** Bindings that moved once more in 8.3.50 while keeping the 8.3.30 shape. */
    static String choose(String legacy, String current, String latestName) {
        return !modern ? legacy : repacked ? latestName : current;
    }
    static String chatActivity() {
        return choose("com.xiaomi.voiceassistant.TabHostMainActivity",
            "com.xiaomi.voiceassistant.mainui.navigator.MainNavigatorActivity");
    }

    /** Member names that stayed on the same class but were renamed in 8.4.30. */
    static String member(String current, String latestName) { return latest ? latestName : current; }
    /** Model config getters: same 16-argument shape in every build, renamed in 8.4.30. */
    static String getter(String current) {
        if (!latest) return current;
        return switch (current) {
            case "getTemperature" -> "p";
            case "getMaxTokens" -> "h";
            case "getTopP" -> "q";
            case "getSystemPrompt" -> "o";
            case "getSendTopP" -> "m";
            default -> current;
        };
    }
    static String streamMethod() { return latest ? "a" : "streamCompletion"; }
    static String headerMethod() { return latest ? "v" : "e"; }
    static String memoryRequestMethod() { return latest ? "u" : "o"; }
    static String memoryHttpGetter() { return latest ? "f" : "getClient"; }
    static String intentRouterMethod() { return latest ? "a" : "f"; }

    /** Keys are the original 8.2.65 bindings; values were checked against the 8.3.30 APK, then against 8.3.50. */
    public static String name(String legacy) {
        if (!modern) return legacy;
        String current = switch (legacy) {
            case "as.a" -> "rs.a";
            case "bk.a" -> "mk.a";
            case "ck.a" -> "nk.a";
            case "com.xiaomi.voiceassistant.a5" -> "com.xiaomi.voiceassistant.g5";
            case "com.xiaomi.voiceassistant.mainui.c4" -> "com.xiaomi.voiceassistant.mainui.l4";
            case "com.xiaomi.voiceassistant.widget.s1" -> "com.xiaomi.voiceassistant.widget.a2";
            case "dp.a" -> "rp.a";
            case "ep.j" -> "sp.j";
            case "er.a0" -> "ur.e0";
            case "g51.a" -> "y51.a";
            case "gg2.d0$a" -> "mi2.d0$a";
            case "gg2.f" -> "mi2.f";
            case "gg2.f0$a" -> "mi2.f0$a";
            case "gg2.g0" -> "mi2.g0";
            case "gg2.i0" -> "mi2.i0";
            case "gg2.w" -> "mi2.w";
            case "gg2.z" -> "mi2.z";
            case "go.c" -> "uo.c";
            case "gp.e" -> "up.e";
            case "gp1.c" -> "cr1.c";
            case "hj.e" -> "sj.e";
            case "hl1.x" -> "mm1.z";
            case "io1.a" -> "up1.a";
            case "io1.h" -> "up1.h";
            case "kj.g" -> "vj.g";
            case "kj.i$b" -> "vj.i$b";
            case "ll1.f0" -> "rm1.f0";
            case "n02.e" -> "k22.e";
            case "oj.b" -> "zj.b";
            case "p31.g" -> "h41.g";
            case "pe1.q" -> "sf1.r";
            case "qm.b" -> "dn.b";
            case "qm.c" -> "dn.c";
            case "qm.i" -> "dn.i";
            case "qm.j" -> "dn.j";
            case "r32.e" -> "o52.e";
            case "s92.b" -> "pb2.c";
            case "sm.a" -> "fn.a";
            case "sm.b$a" -> "fn.b$a";
            case "sm.b$b" -> "fn.b$b";
            case "sm.b$d" -> "fn.b$d";
            case "sm.b$f" -> "fn.b$f";
            case "sm.f" -> "fn.f";
            case "sr.q0" -> "is.q0";
            case "um.h" -> "hn.k";
            case "uo1.f" -> "qq1.f";
            case "uo1.f$a" -> "qq1.f$a";
            case "xh1.a" -> "bj1.a";
            case "z82.j" -> "wa2.j";
            case "zd1.b0" -> "cf1.f1";
            case "zg2.l" -> "fj2.l";
            case "zg2.l0" -> "fj2.l0";
            case "com.aios.osbot.router.t" -> "com.aios.osbot.router.x";
            case "com.aios.osbot.router.a" -> "com.aios.osbot.router.d";
            case "com.aios.osbot.router.d0" -> "com.aios.osbot.router.j0";
            case "com.aios.osbot.router.n1" -> "com.aios.osbot.router.q1";
            default -> legacy;
        };
        String resolved = repacked ? repack(current) : current;
        return latest ? modernize(resolved) : resolved;
    }

    /** 8.3.50 kept the 8.3.30 class shapes and moved only these packages: OkHttp mi2.->ni2., Okio fj2.->gj2. */
    private static String repack(String current) {
        if (current.startsWith("mi2.")) return "ni2." + current.substring(4);
        if (current.startsWith("fj2.")) return "gj2." + current.substring(4);
        // The floating assistant window manager moved from widget.a2 to widget.b2; same members.
        if ("com.xiaomi.voiceassistant.widget.a2".equals(current)) return "com.xiaomi.voiceassistant.widget.b2";
        // The memory summary HTTP getter moved from ur.e0 to ur.i0; same getClient() signature.
        if ("ur.e0".equals(current)) return "ur.i0";
        return current;
    }

    /**
     * 8.4.30 keeps the 8.3.50 model path shape but ships the third-party HTTP stack under its real names
     * (okhttp3.* / okio.*), renames the model config and its LLM clients, and moves the memory summary
     * request into the claw LlmService. Keys are the 8.3.50 resolved names.
     */
    private static String modernize(String name) {
        return switch (name) {
            // Model config: fn.a -> n9.a, reasoning flags fn.f -> n9.f, billing descriptor mk.a -> o7.a.
            case "fn.a" -> "n9.a";
            case "fn.f" -> "n9.f";
            case "mk.a" -> "o7.a";
            // LLM clients: dispatcher dn.b -> l9.c, OpenAI chat dn.i -> l9.g, Responses dn.j -> l9.h,
            // Anthropic dn.c -> l9.b, Taiyi hn.k -> p9.i. The request header hook moved dn.f -> l9.d.
            case "dn.i" -> "l9.g";
            case "dn.c" -> "l9.b";
            case "dn.j" -> "l9.h";
            case "dn.b" -> "l9.c";
            case "hn.k" -> "p9.i";
            case "dn.f" -> "l9.d";
            // Memory summaries: sp.j -> com.aios.osbot.memory.claw.common.cloudapiservice.LlmService,
            // billing params type rp.a -> mb.a.
            case "sp.j" -> "com.aios.osbot.memory.claw.common.cloudapiservice.LlmService";
            case "rp.a" -> "mb.a";
            // OkHttp/Okio are no longer relocated in 8.4.30.
            case "ni2.d0$a" -> "okhttp3.OkHttpClient$Builder";
            case "ni2.g0" -> "okhttp3.RequestBody";
            case "ni2.i0" -> "okhttp3.ResponseBody";
            case "ni2.w" -> "okhttp3.Interceptor";
            case "ni2.z" -> "okhttp3.MediaType";
            case "gj2.l" -> "okio.Buffer";
            case "gj2.l0" -> "okio.Okio";
            // The memory summary HTTP client now comes from the shared network provider.
            case "ur.i0" -> "com.aios.osbot.network.e0";
            default -> name;
        };
    }
}
