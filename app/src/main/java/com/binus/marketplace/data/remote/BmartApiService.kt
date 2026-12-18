package com.binus.marketplace.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

data class ApiMessageResponse(val message: String? = null)

data class ApiRegisterRequest(
    val username: String,
    val firstName: String,
    val lastName: String,
    val password: String,
    val confirmPassword: String,
    val bod: String,
    val gender: String,
    val phoneNumber: String,
    val address: String,
)

data class ApiLoginRequest(val username: String, val password: String)

data class ApiLoginUser(
    val userId: Int,
    val username: String,
    val firstName: String,
    val lastName: String,
    val profileImage: String?,
)

data class ApiLoginResponse(
    val token: String,
    val user: ApiLoginUser,
)

data class ApiMarketplaceItem(
    val productId: Int,
    val itemName: String,
    val price: Long,
    val isSold: Boolean,
    val createdAt: String,
    val sellerId: Int,
    val sellerUsername: String,
    val thumbnail: String?,
)

data class ApiMarketplacePage(
    val page: Int,
    val pageSize: Int,
    val totalItems: Int,
    val totalPages: Int,
    val items: List<ApiMarketplaceItem>,
)

data class ApiMyListingItem(
    val productId: Int,
    val itemName: String,
    val price: Long,
    val isSold: Boolean,
    val createdAt: String,
    val thumbnail: String?,
)

data class ApiSeller(
    val userId: Int,
    val username: String,
    val firstName: String,
    val lastName: String,
    val phoneNumber: String,
    val address: String,
    val profileImage: String?,
    val lastActive: String,
)

data class ApiProductImage(
    val imageId: Int,
    val imageData: String,
    val sortOrder: Int,
)

data class ApiCommentUser(
    val userId: Int,
    val username: String,
    val profileImage: String?,
)

data class ApiComment(
    val commentId: Int,
    val content: String,
    val createdAt: String,
    val user: ApiCommentUser,
)

data class ApiProductDetail(
    val productId: Int,
    val itemName: String,
    val price: Long,
    val description: String,
    val isSold: Boolean,
    val createdAt: String,
    val seller: ApiSeller,
    val images: List<ApiProductImage>,
    val comments: List<ApiComment>,
)

data class ApiProductUpsertRequest(
    val itemName: String,
    val price: Long,
    val description: String,
    val images: List<String>,
)

data class ApiCreateProductResponse(val message: String, val productId: Int)

data class ApiCreateCommentRequest(val productId: Int, val content: String)

data class ApiCreateCommentResponse(val message: String, val comment: ApiComment)

data class ApiMyProfile(
    val userId: Int,
    val username: String,
    val firstName: String,
    val lastName: String,
    val bod: String,
    val gender: String,
    val phoneNumber: String,
    val address: String,
    val profileImage: String?,
    val lastActive: String,
)

data class ApiUpdateProfileRequest(
    val firstName: String,
    val lastName: String,
    val bod: String,
    val gender: String,
    val phoneNumber: String,
    val address: String,
    val profileImage: String?,
)

data class ApiUpdateProfileResponse(val message: String, val user: ApiLoginUser)

data class ApiChangePasswordRequest(
    val oldPassword: String,
    val newPassword: String,
    val confirmNewPassword: String,
)

data class ApiNotificationItem(
    val notificationId: Int,
    val productId: Int,
    val productName: String,
    val productThumbnail: String?,
    val actorUsername: String,
    val actorProfileImage: String?,
    val message: String,
    val isRead: Boolean,
    val createdAt: String,
)

data class ApiNotificationsResponse(
    val unreadCount: Int,
    val items: List<ApiNotificationItem>,
)

data class ApiMarkNotificationReadResponse(val message: String, val unreadCount: Int)

interface BmartApiService {
    @POST("auth/register")
    suspend fun register(@Body req: ApiRegisterRequest): Response<ApiMessageResponse>

    @POST("auth/login")
    suspend fun login(@Body req: ApiLoginRequest): Response<ApiLoginResponse>

    @GET("products")
    suspend fun getProducts(
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 30,
    ): Response<ApiMarketplacePage>

    @GET("products/my-listings")
    suspend fun getMyListings(): Response<List<ApiMyListingItem>>

    @GET("products/{id}")
    suspend fun getProductDetail(@Path("id") id: Int): Response<ApiProductDetail>

    @POST("products")
    suspend fun createProduct(@Body req: ApiProductUpsertRequest): Response<ApiCreateProductResponse>

    @PUT("products/{id}")
    suspend fun updateProduct(@Path("id") id: Int, @Body req: ApiProductUpsertRequest): Response<ApiMessageResponse>

    @PATCH("products/{id}/sold")
    suspend fun markAsSold(@Path("id") id: Int): Response<ApiMessageResponse>

    @DELETE("products/{id}")
    suspend fun deleteProduct(@Path("id") id: Int): Response<ApiMessageResponse>

    @POST("comments")
    suspend fun createComment(@Body req: ApiCreateCommentRequest): Response<ApiCreateCommentResponse>

    @GET("users/me")
    suspend fun getMyProfile(): Response<ApiMyProfile>

    @PUT("users/profile")
    suspend fun updateProfile(@Body req: ApiUpdateProfileRequest): Response<ApiUpdateProfileResponse>

    @PUT("users/password")
    suspend fun changePassword(@Body req: ApiChangePasswordRequest): Response<ApiMessageResponse>

    @GET("users/notifications")
    suspend fun getNotifications(): Response<ApiNotificationsResponse>

    @PATCH("users/notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<ApiMessageResponse>

    @PATCH("users/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: Int): Response<ApiMarkNotificationReadResponse>
}
