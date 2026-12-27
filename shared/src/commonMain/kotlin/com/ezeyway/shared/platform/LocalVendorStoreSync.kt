package com.ezeyway.shared.platform

import com.ezeyway.shared.model.VendorStore

expect object LocalVendorStoreSync {
    fun saveVendorStore(store: VendorStore)
    fun loadVendorStore(): VendorStore?
}
