package com.example.trifhop.data.network

import com.example.trifhop.data.model.*
import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

/**
 * API Service Interface untuk Trifhop Backend Laravel
 */
interface ApiService {
    
    // ========== AUTH ENDPOINTS ==========

    /**
     * GET /api/auth/captcha
     * Slider puzzle captcha sekali pakai untuk register & lupa kata sandi.
     */
    @GET("auth/captcha")
    suspend fun getCaptcha(): Response<CaptchaResponse>

    /**
     * POST /api/register
     * Register new user
     */
    @POST("register")
    suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>

    @POST("register/verify-otp")
    suspend fun verifyRegistrationOtp(@Body request: VerifyOtpRequest): Response<LoginResponse>

    @POST("register/resend-otp")
    suspend fun resendRegistrationOtp(@Body request: ResendOtpRequest): Response<RegisterResponse>

    @POST("forgot-password/request")
    suspend fun requestPasswordReset(@Body request: ForgotPasswordRequest): Response<ApiResponse<RegisterData>>

    @POST("forgot-password/resend")
    suspend fun resendPasswordReset(@Body request: ForgotPasswordRequest): Response<ApiResponse<RegisterData>>

    @POST("forgot-password/reset")
    suspend fun resetPasswordWithOtp(@Body request: ResetPasswordRequest): Response<ApiResponse<Unit>>
    
    /**
     * POST /api/login
     * Login user
     */
    @POST("login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    /**
     * POST /api/auth/google
     * Login atau register via Google Sign-In
     */
    @POST("auth/google")
    suspend fun googleLogin(@Body request: GoogleLoginRequest): LoginResponse

    /**
     * POST /api/logout
     * Logout user
     */
    @POST("logout")
    suspend fun logout(@Header("Authorization") token: String): ApiResponse<Unit>

    @GET("user")
    suspend fun getProfile(@Header("Authorization") token: String): Response<ApiResponse<User>>

    @GET("wallet")
    suspend fun getWallet(@Header("Authorization") token: String): Response<WalletResponse>

    @POST("wallet/withdraw")
    suspend fun withdrawWallet(
        @Header("Authorization") token: String,
        @Body request: WithdrawRequest
    ): Response<WithdrawResponse>
    
    // ========== CATEGORY ENDPOINTS ==========
    
    /**
     * GET /api/categories
     * Mengambil semua kategori dari database
     */
    @GET("categories")
    suspend fun getCategories(): Response<CategoryResponse>
    
    /**
     * GET /api/categories/{id}
     * Mengambil detail kategori beserta produknya
     */
    @GET("categories/{id}")
    suspend fun getCategoryDetail(@Path("id") categoryId: Int): Response<CategoryDetailResponse>

    // ========== WISHLIST ENDPOINTS ==========
    @GET("wishlist")
    suspend fun getWishlist(@Header("Authorization") token: String): Response<WishlistResponse>

    @POST("wishlist")
    suspend fun addWishlist(
        @Header("Authorization") token: String,
        @Body request: WishlistRequest
    ): Response<WishlistActionResponse>

        // ========== COUPON ENDPOINTS ==========
    
        /**
         * POST /api/coupons/validate
         * Validate coupon code
         */
        @POST("coupons/validate")
        suspend fun validateCoupon(
            @Header("Authorization") token: String,
            @Body request: CouponValidationRequest
        ): Response<CouponValidationResponse>

    @POST("wishlist/sync")
    suspend fun syncWishlist(
        @Header("Authorization") token: String,
        @Body request: WishlistSyncRequest
    ): Response<WishlistResponse>

    @DELETE("wishlist/{productId}")
    suspend fun removeWishlist(
        @Header("Authorization") token: String,
        @Path("productId") productId: Int
    ): Response<WishlistActionResponse>
    
    // ========== SHIPPING (ONGKIR) ==========
    @POST("shipping/cost")
    suspend fun getShippingCost(
        @Header("Authorization") token: String,
        @Body request: ShippingCostRequest
    ): Response<ShippingCostResponse>

    // ========== NOTIFICATIONS ==========
    @GET("notifications")
    suspend fun getNotifications(@Header("Authorization") token: String): Response<NotificationListResponse>

    @POST("notifications/{id}/read")
    suspend fun markNotificationRead(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<SimpleActionResponse>

    @POST("notifications/read-all")
    suspend fun markAllNotificationsRead(@Header("Authorization") token: String): Response<SimpleActionResponse>

    // ========== CART (SERVER) ==========
    @GET("cart")
    suspend fun getCart(@Header("Authorization") token: String): Response<ServerCartResponse>

    @POST("cart")
    suspend fun addCartItem(
        @Header("Authorization") token: String,
        @Body request: CartItemRequest
    ): Response<ServerCartResponse>

    @PUT("cart/{productId}")
    suspend fun updateCartItem(
        @Header("Authorization") token: String,
        @Path("productId") productId: Int,
        @Body request: CartQuantityRequest
    ): Response<ServerCartResponse>

    @DELETE("cart/{productId}")
    suspend fun deleteCartItem(
        @Header("Authorization") token: String,
        @Path("productId") productId: Int
    ): Response<SimpleActionResponse>

    @DELETE("cart")
    suspend fun clearServerCart(@Header("Authorization") token: String): Response<SimpleActionResponse>

    // ========== SELLER SHIPPING ==========
    @POST("seller/orders/{id}/packed")
    suspend fun markOrderPacked(
        @Header("Authorization") token: String,
        @Path("id") orderId: Int
    ): Response<SimpleActionResponse>

    @POST("seller/orders/{id}/shipping")
    suspend fun setOrderShipping(
        @Header("Authorization") token: String,
        @Path("id") orderId: Int,
        @Body request: SellerShippingRequest
    ): Response<SimpleActionResponse>

    // ========== CHAT ==========
    @GET("chats")
    suspend fun getChats(@Header("Authorization") token: String): Response<ChatListResponse>

    @POST("chats")
    suspend fun createChat(
        @Header("Authorization") token: String,
        @Body request: CreateChatRequest
    ): Response<ChatRoomResponse>

    @GET("chats/{id}")
    suspend fun getChatRoom(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<ChatRoomResponse>

    @POST("chats/{id}/messages")
    suspend fun sendChatMessage(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: SendChatMessageRequest
    ): Response<ChatMessageResponse>

    @GET("offers/mine")
    suspend fun getMyOffers(@Header("Authorization") token: String): Response<MyOffersResponse>

    @GET("referral")
    suspend fun getReferral(@Header("Authorization") token: String): Response<ReferralResponse>

    @POST("offers/{id}/respond")
    suspend fun respondOffer(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: OfferActionRequest
    ): Response<ChatMessageResponse>

    // ========== ADDRESS ENDPOINTS ==========
    @GET("addresses")
    suspend fun getAddresses(@Header("Authorization") token: String): Response<AddressListResponse>

    @POST("addresses")
    suspend fun createAddress(
        @Header("Authorization") token: String,
        @Body request: AddressRequest
    ): Response<AddressResponse>

    @PUT("addresses/{id}")
    suspend fun updateAddress(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: AddressRequest
    ): Response<AddressResponse>

    @DELETE("addresses/{id}")
    suspend fun deleteAddress(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<AddressResponse>

    @POST("addresses/{id}/default")
    suspend fun setDefaultAddress(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<AddressResponse>

    // ========== SELLER STORE ==========
    /**
     * GET /api/sellers/{sellerId}
     * Profil toko penjual + produk yang sedang tayang
     */
    @GET("sellers/{sellerId}")
    suspend fun getSellerStore(@Path("sellerId") sellerId: Int): Response<SellerStoreResponse>

    // ========== PRODUCT ENDPOINTS ==========
    
    /**
     * GET /api/products
     * Mengambil semua produk, bisa filter berdasarkan kategori
     */
    @GET("products")
    suspend fun getProducts(
        @Query("category_id") categoryId: Int? = null,
        @Query("seller_id") sellerId: Int? = null
    ): Response<ProductResponse>
    
    /**
     * GET /api/products/{id}
     * Mengambil detail produk berdasarkan ID
     */
    @GET("products/{id}")
    suspend fun getProductDetail(
        @Header("Authorization") token: String? = null,
        @Path("id") productId: Int
    ): Response<ProductDetailResponse>

    @GET("my-products")
    suspend fun getMyProducts(@Header("Authorization") token: String): Response<ProductResponse>

    @Multipart
    @POST("products")
    suspend fun submitProduct(
        @Header("Authorization") token: String,
        @Part image: MultipartBody.Part,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>
    ): Response<ProductDetailResponse>

    @Multipart
    @POST("products")
    suspend fun submitProductWithImages(
        @Header("Authorization") token: String,
        @Part image: MultipartBody.Part,
        @Part additionalImages: List<MultipartBody.Part>,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>
    ): Response<ProductDetailResponse>

    @Multipart
    @POST("my-products/{id}/resubmit")
    suspend fun resubmitProduct(
        @Header("Authorization") token: String,
        @Path("id") productId: Int,
        @Part image: MultipartBody.Part?,
        @Part additionalImages: List<MultipartBody.Part>,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>
    ): Response<ProductDetailResponse>

    @GET("products/{id}/reviews")
    suspend fun getProductReviews(@Path("id") productId: Int): Response<ProductReviewsResponse>

    @POST("products/{productId}/reviews")
    suspend fun createProductReview(
        @Header("Authorization") token: String,
        @Path("productId") productId: Int,
        @Body request: ReviewRequest
    ): Response<ReviewResponse>

    @Multipart
    @POST("products/{productId}/reviews")
    suspend fun createProductReviewWithImages(
        @Header("Authorization") token: String,
        @Path("productId") productId: Int,
        @Part("rating") rating: RequestBody,
        @Part("comment") comment: RequestBody?,
        @Part("images[]") images: List<MultipartBody.Part>
    ): Response<ReviewResponse>
    
    // ========== ORDER ENDPOINTS ==========
    
    /**
     * POST /api/orders
     * Create new order (checkout)
     * Requires authentication token
     */
    @POST("orders")
    suspend fun createOrder(
        @Header("Authorization") token: String,
        @Body request: CreateOrderRequest
    ): Response<OrderResponse>

    /**
     * POST /api/checkout
     * Create Xendit invoice for existing order
     */
    @POST("checkout")
    suspend fun createCheckoutInvoice(
        @Header("Authorization") token: String,
        @Body request: CheckoutRequest
    ): Response<CheckoutResponse>
    
    /**
     * GET /api/orders/current
     * Get current orders (pending, packed, sent)
     */
    @GET("orders/current")
    suspend fun getCurrentOrders(
        @Header("Authorization") token: String
    ): Response<OrderListResponse>
    
    /**
     * GET /api/orders/past
     * Get past orders (finished)
     */
    @GET("orders/past")
    suspend fun getPastOrders(
        @Header("Authorization") token: String
    ): Response<OrderListResponse>
    
    /**
     * GET /api/orders/{id}
     * Get order detail by ID
     */
    @GET("orders/{id}")
    suspend fun getOrderById(
        @Header("Authorization") token: String,
        @Path("id") orderId: Int
    ): Response<OrderResponse>

    /**
     * GET /api/orders/{id}/payment-status
     * Check latest payment status by syncing with Xendit
     */
    @GET("orders/{id}/payment-status")
    suspend fun checkPaymentStatus(
        @Header("Authorization") token: String,
        @Path("id") orderId: Int
    ): Response<PaymentStatusResponse>

    @POST("orders/{id}/confirm-received")
    suspend fun confirmOrderReceived(
        @Header("Authorization") token: String,
        @Path("id") orderId: Int
    ): Response<ConfirmReceivedResponse>

    @POST("orders/{id}/cancel")
    suspend fun cancelOrder(
        @Header("Authorization") token: String,
        @Path("id") orderId: Int
    ): Response<OrderResponse>

    // ========== SELLER DASHBOARD ENDPOINTS ==========
    
    /**
     * GET /api/seller/stats
     * Statistik ringkas seller untuk dashboard
     */
    @GET("seller/stats")
    suspend fun getSellerStats(
        @Header("Authorization") token: String
    ): Response<SellerStatsResponse>

    /**
     * GET /api/seller/products
     * Daftar produk seller dengan pagination & filter
     */
    @GET("seller/products")
    suspend fun getSellerProducts(
        @Header("Authorization") token: String,
        @Query("status") status: String? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1
    ): Response<SellerProductsResponse>

    /**
     * GET /api/seller/orders
     * Daftar pesanan masuk untuk produk seller
     */
    @GET("seller/orders")
    suspend fun getSellerOrders(
        @Header("Authorization") token: String,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1
    ): Response<SellerOrdersResponse>

    /**
     * GET /api/seller/earnings
     * Riwayat pendapatan / transaksi wallet
     */
    @GET("seller/earnings")
    suspend fun getSellerEarnings(
        @Header("Authorization") token: String,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1
    ): Response<SellerEarningsResponse>

    // ========== AUCTION / LELANG ENDPOINTS ==========

    @GET("auctions")
    suspend fun getAuctions(
        @Query("status") status: String? = null,
        @Query("category_id") categoryId: Int? = null,
        @Query("seller_id") sellerId: Int? = null,
        @Query("search") search: String? = null,
        @Header("Authorization") token: String? = null
    ): Response<AuctionListResponse>

    @GET("auctions/{id}")
    suspend fun getAuctionDetail(
        @Path("id") auctionId: Int,
        @Header("Authorization") token: String? = null
    ): Response<AuctionDetailResponse>

    @POST("auctions/{id}/bids")
    suspend fun placeBid(
        @Header("Authorization") token: String,
        @Path("id") auctionId: Int,
        @Body request: AuctionBidRequest
    ): Response<AuctionActionResponse>

    @POST("auctions/{id}/buyout")
    suspend fun buyoutAuction(
        @Header("Authorization") token: String,
        @Path("id") auctionId: Int
    ): Response<AuctionActionResponse>

    @POST("auctions/{id}/watch")
    suspend fun toggleAuctionWatch(
        @Header("Authorization") token: String,
        @Path("id") auctionId: Int
    ): Response<AuctionWatchResponse>

    @PATCH("auctions/{id}/shipping-address")
    suspend fun updateAuctionShippingAddress(
        @Header("Authorization") token: String,
        @Path("id") auctionId: Int,
        @Body request: AuctionAddressRequest
    ): Response<AuctionDetailResponse>

    @POST("auctions/{id}/cancel")
    suspend fun cancelAuction(
        @Header("Authorization") token: String,
        @Path("id") auctionId: Int
    ): Response<SimpleActionResponse>

    @GET("my-auctions")
    suspend fun getMyAuctions(
        @Header("Authorization") token: String
    ): Response<AuctionListResponse>

    @GET("my-bids")
    suspend fun getMyAuctionBids(
        @Header("Authorization") token: String
    ): Response<AuctionListResponse>

    @GET("my-watched-auctions")
    suspend fun getMyWatchedAuctions(
        @Header("Authorization") token: String
    ): Response<AuctionListResponse>

    @POST("auctions/{id}/relist")
    suspend fun relistAuction(
        @Header("Authorization") token: String,
        @Path("id") auctionId: Int
    ): Response<AuctionDetailResponse>

    @Multipart
    @POST("auctions/{id}/resubmit")
    suspend fun resubmitAuction(
        @Header("Authorization") token: String,
        @Path("id") auctionId: Int,
        @Part image: MultipartBody.Part?,
        @Part additionalImages: List<MultipartBody.Part>,
        @PartMap fields: Map<String, RequestBody>
    ): Response<AuctionDetailResponse>

    @Multipart
    @POST("auctions")
    suspend fun createAuction(
        @Header("Authorization") token: String,
        @Part image: MultipartBody.Part,
        @Part additionalImages: List<MultipartBody.Part>,
        @PartMap fields: Map<String, RequestBody>
    ): Response<AuctionDetailResponse>
}

// Response Models sesuai dengan API Laravel
data class CategoryResponse(
    val success: Boolean = true,
    val message: String,
    val data: List<Category>
)

data class CategoryDetailResponse(
    val success: Boolean = true,
    val message: String,
    val data: CategoryWithProducts
)

data class WishlistRequest(
    @SerializedName("product_id") val productId: Int
)

data class CouponValidationRequest(
    val code: String,
    val subtotal: Int
)

data class CouponValidationResponse(
    val success: Boolean = true,
    val message: String = "",
    val data: CouponValidationData?
)

data class CouponValidationData(
    val code: String,
    @SerializedName("discount_amount") val discountAmount: Int
)

data class WishlistSyncRequest(
    @SerializedName("product_ids") val productIds: List<Int>
)

data class WishlistResponse(
    val success: Boolean = true,
    val message: String = "",
    val data: List<Product> = emptyList()
)

data class WishlistActionResponse(
    val success: Boolean = true,
    val message: String = "",
    val data: WishlistActionData? = null
)

data class WishlistActionData(
    @SerializedName("product_id") val productId: Int = 0,
    @SerializedName("is_wishlisted") val isWishlisted: Boolean = false
)

data class ShippingCostRequest(
    @SerializedName("address_id") val addressId: Int? = null,
    val province: String? = null,
    val city: String? = null,
    val weight: Int? = null,
    val items: List<CartProductRef>? = null
)

data class CartProductRef(
    @SerializedName("product_id") val productId: Int,
    val quantity: Int,
    val variant: String? = null
)

data class ShippingCostOption(
    val courier: String = "",
    val service: String = "",
    val name: String = "",
    val cost: Int = 0,
    val etd: String = "",
    val weight: Int = 0
)

data class ShippingCostResult(
    val zone: String? = null,
    val weight: Int = 0,
    val options: List<ShippingCostOption> = emptyList()
)

data class ShippingCostResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: ShippingCostResult? = null
)

data class AppNotification(
    val id: Int = 0,
    val type: String = "",
    val title: String = "",
    val body: String? = null,
    @SerializedName("read_at") val readAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class NotificationListResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: List<AppNotification> = emptyList(),
    @SerializedName("unread_count") val unreadCount: Int = 0
)

data class SimpleActionResponse(
    val success: Boolean = false,
    val message: String = ""
)

data class ServerCartItem(
    val id: Int = 0,
    val quantity: Int = 1,
    val variant: String? = null,
    val product: Product? = null
)

data class ServerCartResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: List<ServerCartItem> = emptyList()
)

data class CartItemRequest(
    @SerializedName("product_id") val productId: Int,
    val quantity: Int = 1,
    val variant: String? = null
)

data class CartQuantityRequest(val quantity: Int)

data class SellerShippingRequest(
    val courier: String,
    @SerializedName("courier_service") val courierService: String? = null,
    @SerializedName("tracking_number") val trackingNumber: String
)

data class ChatUser(
    val id: Int = 0,
    val name: String = "",
    val role: String? = null
)

data class ChatProduct(
    val id: Int = 0,
    val name: String = "",
    @SerializedName("image_url") val imageUrl: String? = null,
    val price: Double = 0.0
)

data class ChatOffer(
    val id: Int = 0,
    val amount: Double = 0.0,
    val status: String = "pending",
    @SerializedName("product_id") val productId: Int = 0
)

data class ChatMessage(
    val id: Int = 0,
    @SerializedName("sender_id") val senderId: Int = 0,
    val body: String = "",
    val type: String = "text",
    val offer: ChatOffer? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class ChatConversation(
    val id: Int = 0,
    @SerializedName("buyer_id") val buyerId: Int = 0,
    @SerializedName("seller_id") val sellerId: Int = 0,
    @SerializedName("other_user") val otherUser: ChatUser? = null,
    val product: ChatProduct? = null,
    @SerializedName("last_message") val lastMessage: String? = null,
    @SerializedName("last_message_at") val lastMessageAt: String? = null,
    @SerializedName("unread_count") val unreadCount: Int = 0
)

data class ChatListResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: List<ChatConversation> = emptyList(),
    @SerializedName("unread_total") val unreadTotal: Int = 0
)

data class ChatRoomData(
    val id: Int = 0,
    @SerializedName("buyer_id") val buyerId: Int = 0,
    @SerializedName("seller_id") val sellerId: Int = 0,
    @SerializedName("other_user") val otherUser: ChatUser? = null,
    val product: ChatProduct? = null,
    val messages: List<ChatMessage> = emptyList()
)

data class ChatRoomResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: ChatRoomData? = null
)

data class ChatMessageResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: ChatMessage? = null
)

data class CreateChatRequest(
    @SerializedName("seller_id") val sellerId: Int,
    @SerializedName("product_id") val productId: Int? = null
)

data class SendChatMessageRequest(
    val body: String? = null,
    val type: String = "text",
    val amount: Int? = null
)

data class OfferActionRequest(val status: String)

data class MyOffer(
    val id: Int = 0,
    @SerializedName("product_id") val productId: Int = 0,
    @SerializedName("seller_id") val sellerId: Int = 0,
    val amount: Double = 0.0,
    val status: String = ""
)

data class MyOffersResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: List<MyOffer> = emptyList()
)

data class Address(
    val id: Int = 0,
    val label: String? = null,
    @SerializedName("recipient_name") val recipientName: String = "",
    val phone: String = "",
    val address: String = "",
    val district: String? = null,
    val city: String? = null,
    val province: String? = null,
    @SerializedName("postal_code") val postalCode: String? = null,
    @SerializedName("delivery_note") val deliveryNote: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("is_default") val isDefault: Boolean = false,
    @SerializedName("full_address") val fullAddress: String = ""
)

data class AddressRequest(
    val label: String = "Rumah",
    @SerializedName("recipient_name") val recipientName: String,
    val phone: String,
    val address: String,
    val district: String? = null,
    val city: String? = null,
    val province: String? = null,
    @SerializedName("postal_code") val postalCode: String? = null,
    @SerializedName("delivery_note") val deliveryNote: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("is_default") val isDefault: Boolean = false
)

data class AddressListResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: List<Address> = emptyList()
)

data class AddressResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: Address? = null
)

data class SellerStoreResponse(
    val success: Boolean = true,
    val message: String = "",
    val data: SellerStoreData? = null
)

data class SellerStoreData(
    val seller: StoreSeller? = null,
    val products: List<Product> = emptyList()
)

data class StoreSeller(
    val id: Int = 0,
    val name: String? = null,
    @SerializedName("joined_at") val joinedAt: String? = null,
    @SerializedName("product_count") val productCount: Int = 0,
    @SerializedName("sold_count") val soldCount: Int = 0,
    val rating: Double = 0.0,
    @SerializedName("review_count") val reviewCount: Int = 0
)

data class CategoryWithProducts(
    val id: Int,
    val name: String,
    val imageUrl: String?,
    val products: List<Product>
)

data class ProductResponse(
    val success: Boolean = true,
    val message: String,
    val data: List<Product>
)

data class ProductDetailResponse(
    val success: Boolean = true,
    val message: String,
    val data: Product
)

data class ReviewRequest(
    val rating: Int,
    val comment: String?
)

data class ProductReviewsResponse(
    val success: Boolean = true,
    val message: String = "",
    val data: ProductReviewsData
)

data class ProductReviewsData(
    @SerializedName("average_rating") val averageRating: Double = 0.0,
    @SerializedName("review_count") val reviewCount: Int = 0,
    val reviews: List<ProductReview> = emptyList()
)

data class ProductReview(
    val id: Int,
    val rating: Int,
    val comment: String?,
    val user: ReviewUser?,
    val images: List<ReviewImage> = emptyList()
)

data class ReviewImage(
    val id: Int,
    @SerializedName("image_url")
    val imageUrl: String,
    @SerializedName("absolute_image_url")
    val absoluteImageUrl: String? = null,
    @SerializedName("sort_order")
    val sortOrder: Int = 0
) {
    fun getFullImageUrl(baseUrl: String): String {
        return absoluteImageUrl?.takeIf { it.startsWith("http") } 
            ?: (if (imageUrl.startsWith("http")) imageUrl else "${baseUrl.removeSuffix("/")}/${imageUrl.removePrefix("/")}")
    }
}

data class ReviewUser(
    val id: Int,
    val name: String
)

data class ReviewResponse(
    val success: Boolean = true,
    val message: String = "",
    val data: ProductReview?
)

data class OrderResponse(
    val success: Boolean = true,
    val message: String,
    val data: Order
)

data class OrderListResponse(
    val success: Boolean = true,
    val message: String,
    val data: List<Order>
)

data class CheckoutResponse(
    val success: Boolean = true,
    val message: String,
    val data: CheckoutData?
)

data class CheckoutData(
    @SerializedName("order_id")
    val orderId: Int = 0,
    
    // Midtrans fields (primary)
    @SerializedName("transaction_id")
    val transactionId: String = "",
    @SerializedName("snap_token")
    val snapToken: String = "",
    @SerializedName("redirect_url")
    val redirectUrl: String = "",
    @SerializedName("payment_url")
    val paymentUrl: String = "",
    
    // Legacy Xendit fields (backward compatibility)
    @SerializedName("external_id")
    val externalId: String? = null,
    @SerializedName("invoice_id")
    val invoiceId: String? = null,
    @SerializedName("invoice_url")
    val invoiceUrl: String? = null,
    @SerializedName("invoice_status")
    val invoiceStatus: String? = null
) {
    // Helper property to get payment URL (works for both Xendit and Midtrans)
    val paymentUrlOrInvoiceUrl: String?
        get() {
            return when {
                redirectUrl.isNotEmpty() -> redirectUrl
                paymentUrl.isNotEmpty() -> paymentUrl
                invoiceUrl?.isNotEmpty() == true -> invoiceUrl
                else -> null
            }
        }
}

data class PaymentStatusResponse(
    val success: Boolean = true,
    val message: String,
    val data: PaymentStatusData?
)

data class PaymentStatusData(
    val order: Order,
    @SerializedName("invoice_status")
    val invoiceStatus: String,
    @SerializedName("invoice_url")
    val invoiceUrl: String?,
    @SerializedName("payment_status")
    val paymentStatus: String?
)

// ========== SELLER DASHBOARD RESPONSE MODELS ==========

data class SellerStatsResponse(
    val success: Boolean = true,
    val message: String = "",
    val data: SellerStatsData
)

data class SellerStatsData(
    val products: SellerProductsStats,
    val orders: SellerOrdersStats,
    val earnings: SellerEarningsStats
)

data class SellerProductsStats(
    val total: Int,
    val active: Int,
    val pending_review: Int,
    val rejected: Int
)

data class SellerOrdersStats(
    val total: Int,
    val pending: Int,
    val processing: Int,
    val completed: Int
)

data class SellerEarningsStats(
    @SerializedName("total_earnings") val totalEarnings: Double,
    @SerializedName("pending_earnings") val pendingEarnings: Double,
    @SerializedName("available_balance") val availableBalance: Double
)

data class SellerProductsResponse(
    val success: Boolean = true,
    val message: String = "",
    val data: List<Product>,
    val pagination: PaginationData
)

data class SellerOrdersResponse(
    val success: Boolean = true,
    val message: String = "",
    val data: List<SellerOrder>,
    val pagination: PaginationData
)

data class SellerOrder(
    val id: Int,
    @SerializedName("invoice_code") val invoiceCode: String,
    val status: String,
    @SerializedName("payment_status") val paymentStatus: String?,
    @SerializedName("customer_name") val customerName: String,
    @SerializedName("customer_phone") val customerPhone: String,
    @SerializedName("shipping_address") val shippingAddress: String,
    @SerializedName("total_price") val totalPrice: Double,
    @SerializedName("ordered_at") val orderedAt: String,
    val items: List<SellerOrderItem>,
    @SerializedName("seller_subtotal") val sellerSubtotal: Double,
    val courier: String? = null,
    @SerializedName("courier_service") val courierService: String? = null,
    @SerializedName("tracking_number") val trackingNumber: String? = null,
    @SerializedName("sent_at") val sentAt: String? = null,
    @SerializedName("packed_at") val packedAt: String? = null
)

data class SellerOrderItem(
    @SerializedName("product_name") val productName: String,
    val quantity: Int,
    @SerializedName("price_at_purchase") val priceAtPurchase: Double,
    val subtotal: Double
)

data class SellerEarningsResponse(
    val success: Boolean = true,
    val message: String = "",
    val data: List<WalletTransaction>,
    val pagination: PaginationData,
    val summary: SellerEarningsSummary
)

data class SellerEarningsSummary(
    @SerializedName("total_credited") val totalCredited: Double,
    @SerializedName("available_balance") val availableBalance: Double
)

data class PaginationData(
    @SerializedName("current_page") val currentPage: Int,
    @SerializedName("last_page") val lastPage: Int,
    @SerializedName("per_page") val perPage: Int,
    val total: Int
)

// ========== POIN & REFERRAL ==========

data class ReferralResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: ReferralData? = null
)

data class ReferralData(
    val points: Int = 0,
    @SerializedName("referral_code") val referralCode: String = "",
    @SerializedName("referred_count") val referredCount: Int = 0,
    @SerializedName("total_earned") val totalEarned: Int = 0,
    val rules: ReferralRules? = null,
    val history: List<ReferralHistory> = emptyList()
)

data class ReferralRules(
    @SerializedName("earn_per_order") val earnPerOrder: String = "",
    @SerializedName("referral_bonus") val referralBonus: String = "",
    @SerializedName("redeem_rate") val redeemRate: String = ""
)

data class ReferralHistory(
    val id: Int = 0,
    val points: Int = 0,
    val type: String = "",
    val description: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)