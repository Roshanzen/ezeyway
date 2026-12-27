package com.ezeyway.shared.platform

import com.ezeyway.shared.model.VendorStore

actual object LocalVendorStoreSync {
    actual fun saveVendorStore(store: VendorStore) {}
    actual fun loadVendorStore(): VendorStore? = null
}
