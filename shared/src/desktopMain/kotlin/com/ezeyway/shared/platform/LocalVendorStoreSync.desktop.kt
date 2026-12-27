package com.ezeyway.shared.platform

import com.ezeyway.shared.model.VendorStore
import java.io.File

actual object LocalVendorStoreSync {
    private val syncFile: File by lazy {
        val dir = File(System.getProperty("user.home"), ".ezeyway")
        if (!dir.exists()) dir.mkdirs()
        File(dir, "vendor_store_sync.txt")
    }

    actual fun saveVendorStore(store: VendorStore) {
        runCatching {
            val lines = listOf(
                "id=${clean(store.id)}",
                "storeName=${clean(store.storeName)}",
                "category=${clean(store.category)}",
                "shortDescription=${clean(store.shortDescription)}",
                "phoneNumber=${clean(store.phoneNumber)}",
                "logoUrl=${clean(store.logoUrl.orEmpty())}",
                "coverImageUrl=${clean(store.coverImageUrl.orEmpty())}",
                "latitude=${store.latitude?.toString().orEmpty()}",
                "longitude=${store.longitude?.toString().orEmpty()}",
                "locality=${clean(store.locality)}",
                "district=${clean(store.district)}",
                "landmark=${clean(store.landmark)}",
                "isOpen=${store.isOpen}",
                "isProfileComplete=${store.isProfileComplete}"
            )
            syncFile.writeText(lines.joinToString("\n"))
        }
    }

    actual fun loadVendorStore(): VendorStore? = runCatching {
        if (!syncFile.exists()) return@runCatching null
        val map = syncFile.readLines()
            .mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx <= 0) null else line.substring(0, idx) to line.substring(idx + 1)
            }
            .toMap()
        val name = map["storeName"]?.takeIf { it.isNotBlank() } ?: return@runCatching null
        VendorStore(
            id = map["id"].orEmpty().ifBlank { "mkt-himalayan" },
            storeName = name,
            category = map["category"].orEmpty().ifBlank { "Food & Bakery" },
            shortDescription = map["shortDescription"].orEmpty(),
            phoneNumber = map["phoneNumber"].orEmpty(),
            logoUrl = map["logoUrl"]?.takeIf { it.isNotBlank() },
            coverImageUrl = map["coverImageUrl"]?.takeIf { it.isNotBlank() },
            latitude = map["latitude"]?.toDoubleOrNull(),
            longitude = map["longitude"]?.toDoubleOrNull(),
            locality = map["locality"].orEmpty(),
            district = map["district"].orEmpty().ifBlank { "Kathmandu" },
            landmark = map["landmark"].orEmpty(),
            isOpen = map["isOpen"]?.toBooleanStrictOrNull() ?: true,
            isProfileComplete = map["isProfileComplete"]?.toBooleanStrictOrNull() ?: false
        )
    }.getOrNull()

    private fun clean(value: String): String =
        value.replace("\r", " ").replace("\n", " ")
}
