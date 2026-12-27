package com.appzx.manager.data

import java.util.Locale

object BloatwareDetector {

    private val coreSystemExact = setOf(
        "android",
        "com.android.vending",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.contacts",
        "com.android.dialer",
        "com.android.mms",
        "com.android.launcher",
        "com.android.launcher3",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.google.android.webview",
        "com.google.android.packageinstaller",
        "com.google.android.permissioncontroller",
        "com.google.android.ext.services",
        "com.google.android.ext.shared"
    )

    private val coreSystemPrefixes = listOf(
        "android.",
        "com.android.",
        "com.google.android.overlay.",
        "com.google.android.providers.",
        "com.google.android.networkstack",
        "com.google.android.cellbroadcast",
        "com.google.android.captiveportallogin",
        "com.google.android.modulemetadata",
        "com.google.android.documentsui"
    )

    private val knownBloatwareExact = setOf(
        // Meta / Facebook pre-installed services
        "com.facebook.system",
        "com.facebook.appmanager",
        "com.facebook.services",
        // Amazon & partner activation stubs
        "com.amazon.appmanager",
        "com.amazon.mp3",
        "com.amazon.avod.thirdpartyclient",
        "com.netflix.partner.activation",
        "com.booking",
        "com.linkedin.android",
        "com.spotify.music",
        // Samsung promo / non-essential preloads
        "com.samsung.android.bixby.agent",
        "com.samsung.android.bixby.service",
        "com.samsung.android.bixby.wakeup",
        "com.samsung.android.visionintelligence",
        "com.samsung.android.arzone",
        "com.samsung.android.app.spage",
        "com.samsung.android.game.gamehome",
        "com.samsung.android.app.tips",
        "com.samsung.android.kidsinstaller",
        "com.samsung.android.aremoji",
        "com.samsung.android.scloud",
        // Xiaomi / MIUI / HyperOS analytics & promo
        "com.miui.analytics",
        "com.miui.msa.global",
        "com.miui.daemon",
        "com.xiaomi.mipicks",
        "com.xiaomi.glgm",
        "com.xiaomi.payment",
        "com.mi.globalbrowser",
        "com.miui.yellowpage",
        "com.miui.hybrid",
        "com.miui.bugreport",
        "com.miui.videoplayer",
        "com.miui.player",
        // Motorola / Lenovo promo
        "com.motorola.demo",
        "com.motorola.brapps",
        "com.motorola.ccc.notification",
        "com.motorola.help",
        // Oppo / Realme / OnePlus promo
        "com.heytap.market",
        "com.heytap.browser",
        "com.heytap.music",
        "com.coloros.gamespace",
        "com.oppo.market",
        // Huawei / Vivo promo
        "com.huawei.appmarket",
        "com.huawei.himovie.overseas",
        "com.vivo.appstore",
        "com.vivo.browser",
        // Microsoft bundled stubs on OEM ROMs
        "com.microsoft.skydrive",
        "com.microsoft.office.officehubrow",
        "com.microsoft.office.outlook",
        "com.microsoft.appmanager"
    )

    private val knownBloatwarePrefixes = listOf(
        // Adware / silent app installers / OOBE recommendation engines
        "com.aura.oobe.",
        "com.ironsrc.aura.",
        "com.dti.",
        "com.taboola.",
        "com.glance.",
        "com.digitalturbine.",
        "com.sfr.android.",
        // Telecom / carrier apps (Brazil & global)
        "com.claro.",
        "com.tim.",
        "com.vivo.",
        "com.oi.",
        "com.verizon.",
        "com.att.",
        "com.tmobile.",
        "com.sprint.",
        "com.orange.",
        "com.vodafone.",
        // OEM promotional suites
        "com.samsung.android.bixby.",
        "com.samsung.android.aremoji",
        "com.samsung.android.app.spage",
        "com.miui.msa.",
        "com.miui.analytics",
        "com.xiaomi.joyose",
        "com.motorola.brapps",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.facebook.orca"
    )

    private val preloadedThirdPartyPrefixes = listOf(
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.kwai.",
        "com.shopee.",
        "com.mercadolibre",
        "com.tripadvisor.",
        "com.netflix.mediaclient",
        "com.disney.disneyplus",
        "com.alibaba.",
        "com.temu.",
        "com.king.",
        "com.gameloft.",
        "com.ea.game."
    )

    internal fun matchesRule(packageName: String, rawRule: String): Boolean {
        val pkg = packageName.lowercase(Locale.ROOT)
        val rule = rawRule.trim().lowercase(Locale.ROOT)
        if (rule.isEmpty()) return false
        return when {
            rule.endsWith("*") -> pkg.startsWith(rule.dropLast(1))
            rule.endsWith(".") -> pkg.startsWith(rule)
            else -> pkg == rule || pkg.startsWith("$rule.")
        }
    }

    fun classify(
        packageName: String,
        isSystemApp: Boolean,
        isUpdatedSystemApp: Boolean,
        sourceDir: String?,
        isLaunchable: Boolean,
        options: BloatwareDetectionOptions = BloatwareDetectionOptions()
    ): Pair<AppCategory, String> {
        val pkg = packageName.lowercase(Locale.ROOT)

        // Core OS packages always stay in SYSTEM so users never mistake essentials for bloatware.
        if (pkg in coreSystemExact || coreSystemPrefixes.any { pkg.startsWith(it) }) {
            return AppCategory.SYSTEM to "Componente essencial do sistema Android."
        }

        if (options.ignoredBloatwareRules.any { matchesRule(pkg, it) }) {
            val fallbackCategory = if (isSystemApp || isUpdatedSystemApp) {
                AppCategory.SYSTEM
            } else {
                AppCategory.USER
            }
            return fallbackCategory to "Pacote na lista de exceções das configurações avançadas."
        }

        if (options.customBloatwareRules.any { matchesRule(pkg, it) }) {
            return AppCategory.BLOATWARE to "Marcado por regra personalizada nas configurações avançadas."
        }

        val matchesKnownBloat = pkg in knownBloatwareExact ||
            knownBloatwarePrefixes.any { pkg.startsWith(it) }

        if (matchesKnownBloat) {
            val isMetaStub = pkg.startsWith("com.facebook.system") ||
                pkg.startsWith("com.facebook.appmanager") ||
                pkg.startsWith("com.facebook.services")
            val isCarrier = pkg.startsWith("com.claro.") ||
                pkg.startsWith("com.tim.") ||
                pkg.startsWith("com.vivo.") ||
                pkg.startsWith("com.oi.") ||
                pkg.startsWith("com.verizon.") ||
                pkg.startsWith("com.att.") ||
                pkg.startsWith("com.tmobile.") ||
                pkg.startsWith("com.sprint.") ||
                pkg.startsWith("com.orange.") ||
                pkg.startsWith("com.vodafone.")
            val isSilentInstaller = pkg.startsWith("com.aura.oobe.") ||
                pkg.startsWith("com.ironsrc.aura.") ||
                pkg.startsWith("com.dti.") ||
                pkg.startsWith("com.digitalturbine.") ||
                pkg.startsWith("com.glance.")

            return when {
                isMetaStub -> AppCategory.BLOATWARE to
                    "Serviço pré-instalado da Meta em segundo plano (comum em bloatware de fábrica)."
                isCarrier -> AppCategory.BLOATWARE to
                    "Aplicativo de operadora pré-instalado ou promocional."
                isSilentInstaller -> AppCategory.BLOATWARE to
                    "Serviço de recomendação/instalação automática de apps parceiros."
                isSystemApp || isUpdatedSystemApp -> AppCategory.BLOATWARE to
                    "App de fabricante ou parceiro identificado na lista de bloatware conhecido."
                else -> AppCategory.BLOATWARE to
                    "Pacote identificado como bloatware ou serviço promocional conhecido."
            }
        }

        val isPreloadedPartition = sourceDir?.let { dir ->
            dir.contains("/preload/", ignoreCase = true) ||
                dir.contains("/oem/", ignoreCase = true) ||
                dir.contains("/carrier/", ignoreCase = true) ||
                dir.contains("/product/priv-app/", ignoreCase = true) && !pkg.startsWith("com.google.android.")
        } ?: false

        val isPreloadedThirdParty = options.detectPreloadedThirdParty &&
            (isSystemApp || isUpdatedSystemApp) &&
            preloadedThirdPartyPrefixes.any { pkg.startsWith(it) }

        if (isPreloadedThirdParty) {
            return AppCategory.BLOATWARE to
                "App comercial de terceiros vindo pré-instalado de fábrica."
        }

        if (options.detectPreloadedPartitions && isPreloadedPartition && isLaunchable) {
            return AppCategory.BLOATWARE to
                "Instalado em partição de pré-carregamento (OEM/operadora)."
        }

        if (isSystemApp || isUpdatedSystemApp) {
            val reason = if (isUpdatedSystemApp) {
                "Aplicativo de sistema que recebeu atualizações pela loja."
            } else {
                "Aplicativo pré-instalado no sistema Android."
            }
            return AppCategory.SYSTEM to reason
        }

        return AppCategory.USER to "Aplicativo instalado manualmente pelo usuário."
    }
}
