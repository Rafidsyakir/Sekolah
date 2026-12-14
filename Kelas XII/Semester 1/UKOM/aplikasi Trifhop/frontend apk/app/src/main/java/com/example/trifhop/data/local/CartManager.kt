package com.example.trifhop.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.trifhop.data.model.Product
import com.example.trifhop.data.network.CartItemRequest
import com.example.trifhop.data.network.CartQuantityRequest
import com.example.trifhop.data.network.RetrofitClient
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Cart Manager untuk menyimpan produk di keranjang
 * Menggunakan SharedPreferences untuk persistensi data
 */
class CartManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("trifhop_cart", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val appContext = context.applicationContext
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    companion object {
        private const val KEY_CART_ITEMS = "cart_items"
        private const val KEY_CART_OWNER = "cart_owner_id"
        private var instance: CartManager? = null
        
        fun getInstance(context: Context): CartManager {
            if (instance == null) {
                instance = CartManager(context.applicationContext)
            }
            return instance!!
        }
    }
    
    /**
     * Data class untuk cart item dengan quantity
     */
    data class CartItem(
        val product: Product,
        var quantity: Int = 1,
        var variant: String? = null
    ) {
        fun getTotalPrice(): Double = product.price * quantity
    }
    
    /**
     * Mengambil semua item di cart
     * 🔧 Validasi: Pastikan semua produk memiliki ID valid
     */
    fun getCartItems(): List<CartItem> {
        val json = prefs.getString(KEY_CART_ITEMS, "[]")
        val type = object : TypeToken<List<CartItem>>() {}.type
        val items = gson.fromJson<List<CartItem>>(json, type) ?: return emptyList()
        
        // 🔧 Filter out items dengan product ID invalid atau product null
        val validItems = items.filter { cartItem ->
            cartItem.product != null && 
            cartItem.product.id > 0 && 
            cartItem.product.price > 0 &&
            cartItem.product.stock >= 0 &&
            cartItem.quantity > 0
        }
        
        // Jika ada item invalid, hapus dan simpan kembali
        if (validItems.size < items.size) {
            android.util.Log.w("CartManager", "Found ${items.size - validItems.size} invalid items in cart, removing...")
            saveCart(validItems)
        }
        
        return validItems
    }
    
    /**
     * Menambahkan produk ke cart
     */
    fun addToCart(product: Product, quantity: Int = 1, variant: String? = null): Boolean {
        val items = getCartItems().toMutableList()
        val existingItem = items.find { it.product.id == product.id }
        
        if (existingItem != null) {
            existingItem.quantity += quantity
            if (!variant.isNullOrBlank()) {
                existingItem.variant = variant
            }
        } else {
            items.add(CartItem(product, quantity, variant?.takeIf { it.isNotBlank() }))
        }
        
        saveCart(items)
        pushAdd(product.id, quantity, variant)
        return true
    }
    
    /**
     * Menghapus produk dari cart
     */
    fun removeFromCart(productId: Int) {
        val items = getCartItems().toMutableList()
        items.removeAll { it.product.id == productId }
        saveCart(items)
        pushRemove(productId)
    }
    
    /**
     * Update quantity produk di cart
     */
    fun updateQuantity(productId: Int, quantity: Int) {
        if (quantity <= 0) {
            removeFromCart(productId)
            return
        }
        
        val items = getCartItems().toMutableList()
        items.find { it.product.id == productId }?.quantity = quantity
        saveCart(items)
        pushUpdate(productId, quantity)
    }
    
    /**
     * Mengosongkan cart
     */
    fun clearCart() {
        prefs.edit().remove(KEY_CART_ITEMS).apply()
        pushClear()
    }

    /**
     * Ambil keranjang dari server (sinkron antar perangkat) lalu simpan lokal.
     */
    suspend fun fetchFromServer(): List<CartItem>? {
        val auth = authHeader() ?: return null
        val currentUserId = UserPreferences(appContext).getUser()?.id
        return runCatching {
            val response = RetrofitClient.apiService.getCart(auth)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val serverItems = body.data.mapNotNull { row ->
                    row.product?.let { CartItem(it, row.quantity, row.variant) }
                }
                val previousOwner = prefs.getInt(KEY_CART_OWNER, -1)
                val merged = if (currentUserId != null &&
                    (previousOwner == -1 || previousOwner == currentUserId)
                ) {
                    // Item lokal yang belum sampai ke server (baru ditambahkan
                    // sebelum login, atau push masih berjalan) tetap dipertahankan.
                    // Sengaja tidak di-push ulang di sini agar jumlahnya tidak dobel
                    // ketika push dari addToCart masih berjalan.
                    val serverIds = serverItems.map { it.product.id }.toSet()
                    val localOnly = getCartItems().filter { it.product.id !in serverIds }
                    serverItems + localOnly
                } else {
                    // Akun berbeda: jangan bawa keranjang akun sebelumnya.
                    serverItems
                }

                saveCart(merged)
                if (currentUserId != null) {
                    prefs.edit().putInt(KEY_CART_OWNER, currentUserId).apply()
                }
                merged
            } else {
                null
            }
        }.getOrNull()
    }

    private fun authHeader(): String? =
        UserPreferences(appContext).getToken()?.let { "Bearer $it" }

    private fun pushAdd(productId: Int, quantity: Int, variant: String? = null) {
        val auth = authHeader() ?: return
        syncScope.launch {
            runCatching { RetrofitClient.apiService.addCartItem(auth, CartItemRequest(productId, quantity, variant)) }
        }
    }

    private fun pushUpdate(productId: Int, quantity: Int) {
        val auth = authHeader() ?: return
        syncScope.launch {
            runCatching { RetrofitClient.apiService.updateCartItem(auth, productId, CartQuantityRequest(quantity)) }
        }
    }

    private fun pushRemove(productId: Int) {
        val auth = authHeader() ?: return
        syncScope.launch {
            runCatching { RetrofitClient.apiService.deleteCartItem(auth, productId) }
        }
    }

    private fun pushClear() {
        val auth = authHeader() ?: return
        syncScope.launch {
            runCatching { RetrofitClient.apiService.clearServerCart(auth) }
        }
    }
    
    /**
     * Mendapatkan total item di cart
     */
    fun getCartCount(): Int {
        return getCartItems().sumOf { it.quantity }
    }
    
    /**
     * Mendapatkan total harga semua item
     */
    fun getTotalPrice(): Double {
        return getCartItems().sumOf { it.getTotalPrice() }
    }
    
    /**
     * Menyimpan cart ke SharedPreferences
     */
    private fun saveCart(items: List<CartItem>) {
        val json = gson.toJson(items)
        prefs.edit().putString(KEY_CART_ITEMS, json).apply()
    }
    
    /**
     * 🔧 Validasi cart sebelum checkout
     * Memastikan semua produk valid dan dapat dipesan
     * Returns: Pair<isValid, errorMessage>
     */
    fun validateCart(): Pair<Boolean, String?> {
        val items = getCartItems()
        
        if (items.isEmpty()) {
            return Pair(false, "Keranjang belanja kosong")
        }
        
        for (item in items) {
            // Check product ID
            if (item.product.id <= 0) {
                return Pair(false, "❌ Produk '${item.product.name}' memiliki ID tidak valid")
            }
            
            // Check stock
            if (item.product.stock <= 0) {
                return Pair(false, "❌ Produk '${item.product.name}' tidak memiliki stok")
            }
            
            // Check quantity vs stock
            if (item.quantity > item.product.stock) {
                return Pair(false, "❌ Produk '${item.product.name}' hanya tersedia ${item.product.stock} item(s), tapi Anda meminta ${item.quantity}")
            }
            
            // Check price
            if (item.product.price <= 0) {
                return Pair(false, "❌ Produk '${item.product.name}' memiliki harga tidak valid")
            }
            
            // Check status
            if (item.product.status != "available") {
                return Pair(false, "❌ Produk '${item.product.name}' tidak tersedia (status: ${item.product.status})")
            }
        }
        
        return Pair(true, null)
    }
    
    /**
     * Remove invalid products from cart and return count removed
     */
    fun cleanupInvalidProducts(): Int {
        val items = getCartItems().toMutableList()
        val validItems = items.filter { cartItem ->
            cartItem.product != null && 
            cartItem.product.id > 0 && 
            cartItem.product.price > 0 &&
            cartItem.product.stock > 0 &&
            cartItem.product.status == "available" &&
            cartItem.quantity > 0 &&
            cartItem.quantity <= cartItem.product.stock
        }
        
        val removedCount = items.size - validItems.size
        if (removedCount > 0) {
            saveCart(validItems)
            android.util.Log.w("CartManager", "Removed $removedCount invalid product(s) from cart")
        }
        
        return removedCount
    }
}
