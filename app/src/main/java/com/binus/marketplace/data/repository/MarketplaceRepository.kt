package com.binus.marketplace.data.repository

import com.binus.marketplace.data.AppResult
import com.binus.marketplace.data.CommentItem
import com.binus.marketplace.data.NotificationItem
import com.binus.marketplace.data.NotificationsResult
import com.binus.marketplace.data.PasswordUtils
import com.binus.marketplace.data.ProductDetail
import com.binus.marketplace.data.ProductImageItem
import com.binus.marketplace.data.ProductSummary
import com.binus.marketplace.data.SellerInfo
import com.binus.marketplace.data.SessionManager
import com.binus.marketplace.data.UserProfile
import com.binus.marketplace.data.local.AppDatabase
import com.binus.marketplace.data.local.CommentEntity
import com.binus.marketplace.data.local.NotificationEntity
import com.binus.marketplace.data.local.ProductEntity
import com.binus.marketplace.data.local.ProductImageEntity
import com.binus.marketplace.data.local.UserEntity
import com.binus.marketplace.data.remote.ApiChangePasswordRequest
import com.binus.marketplace.data.remote.ApiCreateCommentRequest
import com.binus.marketplace.data.remote.ApiLoginRequest
import com.binus.marketplace.data.remote.ApiProductUpsertRequest
import com.binus.marketplace.data.remote.ApiRegisterRequest
import com.binus.marketplace.data.remote.ApiUpdateProfileRequest
import com.binus.marketplace.data.remote.RetrofitClient
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class MarketplaceRepository(
    private val db: AppDatabase,
    private val session: SessionManager,
) {
    private fun api(overrideBaseUrl: String? = null) = RetrofitClient.create(session, overrideBaseUrl)

    private fun utcNowIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    suspend fun ensureLocalSeed() = withContext(Dispatchers.IO) {
        db.ensureSeeded()
    }

    suspend fun testRemoteConnection(baseUrl: String): AppResult<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api(baseUrl).getProducts(page = 1, pageSize = 5)
            if (res.isSuccessful) {
                AppResult.Success(res.body()?.totalItems ?: 0, "Koneksi ke API berhasil!")
            } else {
                AppResult.Error("Server merespons HTTP ${res.code()}.")
            }
        }.getOrElse {
            AppResult.Error("Gagal terhubung ke API: ${it.localizedMessage ?: "jaringan tidak tersedia"}")
        }
    }

    suspend fun register(
        username: String,
        firstName: String,
        lastName: String,
        password: String,
        confirmPassword: String,
        bod: String,
        gender: String,
        phoneNumber: String,
        address: String,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        val cleanUsername = username.trim()
        if (listOf(cleanUsername, firstName, lastName, password, gender, phoneNumber, address).any { it.isBlank() }) {
            return@withContext AppResult.Error("Semua kolom wajib diisi.")
        }
        if (password != confirmPassword) {
            return@withContext AppResult.Error("Konfirmasi kata sandi tidak cocok.")
        }
        if (!PasswordUtils.isDigitsOnly(phoneNumber)) {
            return@withContext AppResult.Error("Nomor telepon hanya boleh berisi angka.")
        }
        PasswordUtils.validateBirthDate(bod)?.let { return@withContext AppResult.Error(it) }

        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().register(
                    ApiRegisterRequest(
                        username = cleanUsername,
                        firstName = firstName.trim(),
                        lastName = lastName.trim(),
                        password = password,
                        confirmPassword = confirmPassword,
                        bod = bod.take(10),
                        gender = gender.trim(),
                        phoneNumber = phoneNumber.trim(),
                        address = address.trim(),
                    ),
                )
                if (res.isSuccessful) {
                    AppResult.Success(Unit, res.body()?.message ?: "Registrasi berhasil!")
                } else {
                    AppResult.Error(parseError(res, "Registrasi gagal."))
                }
            }
        }

        db.ensureSeeded()
        if (db.userDao().findByUsername(cleanUsername) != null) {
            return@withContext AppResult.Error("Username sudah digunakan, silakan pilih username lain.")
        }

        val now = utcNowIso()
        db.userDao().insert(
            UserEntity(
                username = cleanUsername,
                firstName = firstName.trim(),
                lastName = lastName.trim(),
                passwordHash = PasswordUtils.hashPassword(password),
                bod = "${bod.take(10)}T00:00:00",
                gender = gender.trim(),
                phoneNumber = phoneNumber.trim(),
                address = address.trim(),
                lastActive = now,
                createdAt = now,
            ),
        )
        AppResult.Success(Unit, "Registrasi berhasil!")
    }

    suspend fun login(username: String, password: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        val cleanUsername = username.trim()
        if (cleanUsername.isBlank() || password.isBlank()) {
            return@withContext AppResult.Error("Username dan kata sandi wajib diisi.")
        }

        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().login(ApiLoginRequest(cleanUsername, password))
                val body = res.body()
                if (res.isSuccessful && body != null) {
                    session.saveLogin(
                        token = body.token,
                        userId = body.user.userId,
                        username = body.user.username,
                        firstName = body.user.firstName,
                        lastName = body.user.lastName,
                        profileImage = body.user.profileImage,
                    )
                    AppResult.Success(Unit, "Login berhasil!")
                } else {
                    AppResult.Error(parseError(res, "Username atau password salah"))
                }
            }
        }

        db.ensureSeeded()
        if (PasswordUtils.checkLockedOut(cleanUsername)) {
            return@withContext AppResult.Error("Terlalu banyak percobaan gagal. Coba lagi dalam 5 menit.")
        }

        val user = db.userDao().findByUsername(cleanUsername)
        val valid = user != null && PasswordUtils.verifyPassword(user.passwordHash, password)
        if (!valid || user == null) {
            val lockedNow = PasswordUtils.recordFailedLogin(cleanUsername)
            return@withContext AppResult.Error(
                if (lockedNow) {
                    "Terlalu banyak percobaan gagal. Akun dikunci sementara selama 5 menit."
                } else {
                    "Username atau password salah"
                },
            )
        }

        PasswordUtils.clearFailedLogins(cleanUsername)
        db.userDao().update(user.copy(lastActive = utcNowIso()))
        session.saveLogin(
            token = "local-${UUID.randomUUID()}",
            userId = user.userId,
            username = user.username,
            firstName = user.firstName,
            lastName = user.lastName,
            profileImage = user.profileImage,
        )
        AppResult.Success(Unit, "Login berhasil!")
    }

    suspend fun getMarketplaceProducts(search: String? = null): AppResult<List<ProductSummary>> = withContext(Dispatchers.IO) {
        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().getProducts(search = search?.takeIf { it.isNotBlank() }, page = 1, pageSize = 30)
                val body = res.body()
                if (res.isSuccessful && body != null) {
                    AppResult.Success(
                        body.items.map {
                            ProductSummary(
                                productId = it.productId,
                                itemName = it.itemName,
                                price = it.price,
                                isSold = it.isSold,
                                createdAt = it.createdAt,
                                sellerId = it.sellerId,
                                sellerUsername = it.sellerUsername,
                                thumbnail = it.thumbnail,
                            )
                        },
                    )
                } else {
                    AppResult.Error(parseError(res, "Gagal memuat katalog marketplace."))
                }
            }
        }

        db.ensureSeeded()
        val entities = if (search.isNullOrBlank()) {
            db.productDao().getUnsoldRecent()
        } else {
            db.productDao().searchUnsold(search.trim())
        }
        val items = entities.map { p ->
            val seller = db.userDao().findById(p.sellerId)
            ProductSummary(
                productId = p.productId,
                itemName = p.itemName,
                price = p.price,
                isSold = p.isSold,
                createdAt = p.createdAt,
                sellerId = p.sellerId,
                sellerUsername = seller?.username ?: "Unknown",
                thumbnail = db.productImageDao().getThumbnail(p.productId),
            )
        }
        AppResult.Success(items)
    }

    suspend fun getMyListings(): AppResult<List<ProductSummary>> = withContext(Dispatchers.IO) {
        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().getMyListings()
                val body = res.body()
                if (res.isSuccessful && body != null) {
                    AppResult.Success(
                        body.map {
                            ProductSummary(
                                productId = it.productId,
                                itemName = it.itemName,
                                price = it.price,
                                isSold = it.isSold,
                                createdAt = it.createdAt,
                                sellerId = session.userId,
                                sellerUsername = session.username,
                                thumbnail = it.thumbnail,
                            )
                        },
                    )
                } else {
                    AppResult.Error(parseError(res, "Gagal memuat barang jualan Anda."))
                }
            }
        }

        db.ensureSeeded()
        val entities = db.productDao().getBySeller(session.userId)
        val items = entities.map { p ->
            ProductSummary(
                productId = p.productId,
                itemName = p.itemName,
                price = p.price,
                isSold = p.isSold,
                createdAt = p.createdAt,
                sellerId = p.sellerId,
                sellerUsername = session.username,
                thumbnail = db.productImageDao().getThumbnail(p.productId),
            )
        }
        AppResult.Success(items)
    }

    suspend fun getProductDetail(productId: Int): AppResult<ProductDetail> = withContext(Dispatchers.IO) {
        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().getProductDetail(productId)
                val body = res.body()
                if (res.isSuccessful && body != null) {
                    AppResult.Success(
                        ProductDetail(
                            productId = body.productId,
                            itemName = body.itemName,
                            price = body.price,
                            description = body.description,
                            isSold = body.isSold,
                            createdAt = body.createdAt,
                            seller = SellerInfo(
                                userId = body.seller.userId,
                                username = body.seller.username,
                                firstName = body.seller.firstName,
                                lastName = body.seller.lastName,
                                phoneNumber = body.seller.phoneNumber,
                                address = body.seller.address,
                                profileImage = body.seller.profileImage,
                                lastActive = body.seller.lastActive,
                            ),
                            images = body.images.map { ProductImageItem(it.imageId, it.imageData, it.sortOrder) },
                            comments = body.comments.map {
                                CommentItem(
                                    commentId = it.commentId,
                                    content = it.content,
                                    createdAt = it.createdAt,
                                    userId = it.user.userId,
                                    username = it.user.username,
                                    profileImage = it.user.profileImage,
                                )
                            },
                        ),
                    )
                } else {
                    AppResult.Error(parseError(res, "Produk tidak ditemukan."))
                }
            }
        }

        val product = db.productDao().findById(productId)
            ?: return@withContext AppResult.Error("Produk tidak ditemukan.")
        val seller = db.userDao().findById(product.sellerId)
            ?: return@withContext AppResult.Error("Data penjual tidak ditemukan.")
        val images = db.productImageDao().getByProduct(productId)
            .map { ProductImageItem(it.imageId, it.imageData, it.sortOrder) }
        val comments = db.commentDao().getByProduct(productId).map { c ->
            val u = db.userDao().findById(c.userId)
            CommentItem(
                commentId = c.commentId,
                content = c.content,
                createdAt = c.createdAt,
                userId = c.userId,
                username = u?.username ?: "User",
                profileImage = u?.profileImage,
                fullName = u?.let { "${it.firstName} ${it.lastName}".trim() },
            )
        }
        AppResult.Success(
            ProductDetail(
                productId = product.productId,
                itemName = product.itemName,
                price = product.price,
                description = product.description,
                isSold = product.isSold,
                createdAt = product.createdAt,
                seller = SellerInfo(
                    userId = seller.userId,
                    username = seller.username,
                    firstName = seller.firstName,
                    lastName = seller.lastName,
                    phoneNumber = seller.phoneNumber,
                    address = seller.address,
                    profileImage = seller.profileImage,
                    lastActive = seller.lastActive,
                ),
                images = images,
                comments = comments,
            ),
        )
    }

    suspend fun createProduct(
        itemName: String,
        price: Long,
        description: String,
        images: List<String>,
    ): AppResult<Int> = withContext(Dispatchers.IO) {
        if (itemName.isBlank() || description.isBlank()) {
            return@withContext AppResult.Error("Nama barang dan deskripsi wajib diisi.")
        }
        if (price <= 0) return@withContext AppResult.Error("Harga barang harus lebih dari 0.")
        if (description.length > 2000) return@withContext AppResult.Error("Deskripsi maksimal 2000 karakter.")
        if (images.size !in 1..10) return@withContext AppResult.Error("Unggah minimal 1 foto dan maksimal 10 foto.")

        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().createProduct(ApiProductUpsertRequest(itemName.trim(), price, description.trim(), images))
                val body = res.body()
                if (res.isSuccessful && body != null) {
                    AppResult.Success(body.productId, body.message)
                } else {
                    AppResult.Error(parseError(res, "Gagal menambahkan barang."))
                }
            }
        }

        val id = db.productDao().insert(
            ProductEntity(
                sellerId = session.userId,
                itemName = itemName.trim(),
                price = price,
                description = description.trim(),
                isSold = false,
                createdAt = utcNowIso(),
            ),
        ).toInt()
        db.productImageDao().insertAll(
            images.mapIndexed { index, data ->
                ProductImageEntity(productId = id, imageData = data, sortOrder = index + 1)
            },
        )
        AppResult.Success(id, "Barang berhasil ditambahkan!")
    }

    suspend fun updateProduct(
        productId: Int,
        itemName: String,
        price: Long,
        description: String,
        images: List<String>,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (itemName.isBlank() || description.isBlank()) {
            return@withContext AppResult.Error("Nama barang dan deskripsi wajib diisi.")
        }
        if (price <= 0) return@withContext AppResult.Error("Harga barang harus lebih dari 0.")
        if (description.length > 2000) return@withContext AppResult.Error("Deskripsi maksimal 2000 karakter.")
        if (images.size !in 1..10) return@withContext AppResult.Error("Produk wajib memiliki 1 hingga 10 foto.")

        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().updateProduct(productId, ApiProductUpsertRequest(itemName.trim(), price, description.trim(), images))
                if (res.isSuccessful) {
                    AppResult.Success(Unit, res.body()?.message ?: "Perubahan produk berhasil disimpan!")
                } else {
                    AppResult.Error(parseError(res, "Gagal menyimpan perubahan produk."))
                }
            }
        }

        val product = db.productDao().findById(productId)
            ?: return@withContext AppResult.Error("Produk tidak ditemukan.")
        if (product.sellerId != session.userId) return@withContext AppResult.Error("Anda tidak memiliki izin mengubah produk ini.")

        db.productDao().update(
            product.copy(
                itemName = itemName.trim(),
                price = price,
                description = description.trim(),
            ),
        )
        db.productImageDao().deleteByProduct(productId)
        db.productImageDao().insertAll(
            images.mapIndexed { index, data ->
                ProductImageEntity(productId = productId, imageData = data, sortOrder = index + 1)
            },
        )
        AppResult.Success(Unit, "Perubahan produk berhasil disimpan!")
    }

    suspend fun markAsSold(productId: Int): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().markAsSold(productId)
                if (res.isSuccessful) {
                    AppResult.Success(Unit, res.body()?.message ?: "Produk telah ditandai sebagai SOLD.")
                } else {
                    AppResult.Error(parseError(res, "Gagal menandai produk sebagai SOLD."))
                }
            }
        }

        val product = db.productDao().findById(productId)
            ?: return@withContext AppResult.Error("Produk tidak ditemukan.")
        if (product.sellerId != session.userId) return@withContext AppResult.Error("Akses ditolak.")

        db.productDao().markAsSold(productId)
        AppResult.Success(Unit, "Produk telah ditandai sebagai SOLD.")
    }

    suspend fun deleteProduct(productId: Int): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().deleteProduct(productId)
                if (res.isSuccessful) {
                    AppResult.Success(Unit, res.body()?.message ?: "Produk berhasil dihapus.")
                } else {
                    AppResult.Error(parseError(res, "Gagal menghapus produk."))
                }
            }
        }

        val product = db.productDao().findById(productId)
            ?: return@withContext AppResult.Error("Produk tidak ditemukan.")
        if (product.sellerId != session.userId) return@withContext AppResult.Error("Akses ditolak.")

        db.notificationDao().deleteByProduct(productId)
        db.commentDao().deleteByProduct(productId)
        db.productImageDao().deleteByProduct(productId)
        db.productDao().deleteById(productId)
        AppResult.Success(Unit, "Produk berhasil dihapus.")
    }

    suspend fun createComment(productId: Int, content: String): AppResult<CommentItem> = withContext(Dispatchers.IO) {
        val clean = content.trim()
        if (clean.isBlank()) return@withContext AppResult.Error("Komentar tidak boleh kosong.")
        if (clean.length > 500) return@withContext AppResult.Error("Komentar maksimal 500 karakter.")

        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().createComment(ApiCreateCommentRequest(productId, clean))
                val body = res.body()
                if (res.isSuccessful && body != null) {
                    val c = body.comment
                    AppResult.Success(
                        CommentItem(c.commentId, c.content, c.createdAt, c.user.userId, c.user.username, c.user.profileImage),
                        body.message,
                    )
                } else {
                    AppResult.Error(parseError(res, "Gagal mengirim komentar."))
                }
            }
        }

        val product = db.productDao().findById(productId)
            ?: return@withContext AppResult.Error("Produk tidak ditemukan.")
        val sender = db.userDao().findById(session.userId)
            ?: return@withContext AppResult.Error("Sesi tidak valid.")

        val now = utcNowIso()
        val commentId = db.commentDao().insert(
            CommentEntity(productId = productId, userId = sender.userId, content = clean, createdAt = now),
        ).toInt()

        if (product.sellerId != sender.userId) {
            db.notificationDao().insert(
                NotificationEntity(
                    userId = product.sellerId,
                    actorId = sender.userId,
                    productId = productId,
                    message = PasswordUtils.notificationPreview(clean),
                    isRead = false,
                    createdAt = now,
                ),
            )
        }
        db.userDao().update(sender.copy(lastActive = now))
        AppResult.Success(
            CommentItem(
                commentId = commentId,
                content = clean,
                createdAt = now,
                userId = sender.userId,
                username = sender.username,
                profileImage = sender.profileImage,
                fullName = "${sender.firstName} ${sender.lastName}".trim(),
            ),
            "Komentar berhasil dikirim!",
        )
    }

    suspend fun getMyProfile(): AppResult<UserProfile> = withContext(Dispatchers.IO) {
        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().getMyProfile()
                val u = res.body()
                if (res.isSuccessful && u != null) {
                    AppResult.Success(
                        UserProfile(
                            u.userId, u.username, u.firstName, u.lastName,
                            u.bod, u.gender, u.phoneNumber, u.address, u.profileImage, u.lastActive,
                        ),
                    )
                } else {
                    AppResult.Error(parseError(res, "Gagal memuat profil."))
                }
            }
        }

        val u = db.userDao().findById(session.userId)
            ?: return@withContext AppResult.Error("Pengguna tidak ditemukan.")
        AppResult.Success(
            UserProfile(
                u.userId, u.username, u.firstName, u.lastName,
                u.bod, u.gender, u.phoneNumber, u.address, u.profileImage, u.lastActive,
            ),
        )
    }

    suspend fun updateProfile(
        firstName: String,
        lastName: String,
        bod: String,
        gender: String,
        phoneNumber: String,
        address: String,
        profileImage: String?,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (listOf(firstName, lastName, gender, phoneNumber, address).any { it.isBlank() }) {
            return@withContext AppResult.Error("Semua kolom profil wajib diisi.")
        }
        if (!PasswordUtils.isDigitsOnly(phoneNumber)) {
            return@withContext AppResult.Error("Nomor telepon hanya boleh berisi angka.")
        }
        PasswordUtils.validateBirthDate(bod)?.let { return@withContext AppResult.Error(it) }

        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().updateProfile(
                    ApiUpdateProfileRequest(
                        firstName = firstName.trim(),
                        lastName = lastName.trim(),
                        bod = bod.take(10),
                        gender = gender.trim(),
                        phoneNumber = phoneNumber.trim(),
                        address = address.trim(),
                        profileImage = profileImage,
                    ),
                )
                val body = res.body()
                if (res.isSuccessful && body != null) {
                    session.firstName = body.user.firstName
                    session.lastName = body.user.lastName
                    session.profileImage = body.user.profileImage
                    AppResult.Success(Unit, body.message)
                } else {
                    AppResult.Error(parseError(res, "Gagal memperbarui profil."))
                }
            }
        }

        val user = db.userDao().findById(session.userId)
            ?: return@withContext AppResult.Error("Pengguna tidak ditemukan.")
        val updated = user.copy(
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            bod = "${bod.take(10)}T00:00:00",
            gender = gender.trim(),
            phoneNumber = phoneNumber.trim(),
            address = address.trim(),
            profileImage = profileImage,
            lastActive = utcNowIso(),
        )
        db.userDao().update(updated)
        session.firstName = updated.firstName
        session.lastName = updated.lastName
        session.profileImage = updated.profileImage
        AppResult.Success(Unit, "Profil berhasil diperbarui!")
    }

    suspend fun changePassword(
        oldPassword: String,
        newPassword: String,
        confirmNewPassword: String,
    ): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (oldPassword.isBlank() || newPassword.isBlank() || confirmNewPassword.isBlank()) {
            return@withContext AppResult.Error("Semua kolom kata sandi wajib diisi.")
        }
        if (newPassword != confirmNewPassword) {
            return@withContext AppResult.Error("Konfirmasi kata sandi baru tidak cocok.")
        }

        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().changePassword(ApiChangePasswordRequest(oldPassword, newPassword, confirmNewPassword))
                if (res.isSuccessful) {
                    AppResult.Success(Unit, res.body()?.message ?: "Kata sandi berhasil diperbarui!")
                } else {
                    AppResult.Error(parseError(res, "Gagal mengganti kata sandi."))
                }
            }
        }

        val user = db.userDao().findById(session.userId)
            ?: return@withContext AppResult.Error("Pengguna tidak ditemukan.")
        if (!PasswordUtils.verifyPassword(user.passwordHash, oldPassword)) {
            return@withContext AppResult.Error("Kata sandi lama tidak sesuai.")
        }
        db.userDao().update(user.copy(passwordHash = PasswordUtils.hashPassword(newPassword), lastActive = utcNowIso()))
        AppResult.Success(Unit, "Kata sandi berhasil diperbarui!")
    }

    suspend fun getNotifications(): AppResult<NotificationsResult> = withContext(Dispatchers.IO) {
        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().getNotifications()
                val body = res.body()
                if (res.isSuccessful && body != null) {
                    AppResult.Success(
                        NotificationsResult(
                            unreadCount = body.unreadCount,
                            items = body.items.map {
                                NotificationItem(
                                    notificationId = it.notificationId,
                                    productId = it.productId,
                                    productName = it.productName,
                                    productThumbnail = it.productThumbnail,
                                    actorUsername = it.actorUsername,
                                    actorProfileImage = it.actorProfileImage,
                                    message = it.message,
                                    isRead = it.isRead,
                                    createdAt = it.createdAt,
                                )
                            },
                        ),
                    )
                } else {
                    AppResult.Error(parseError(res, "Gagal memuat notifikasi."))
                }
            }
        }

        val rows = db.notificationDao().getRecentForUser(session.userId)
        val unread = db.notificationDao().countUnread(session.userId)
        val items = rows.map { n ->
            val actor = db.userDao().findById(n.actorId)
            val product = db.productDao().findById(n.productId)
            NotificationItem(
                notificationId = n.notificationId,
                productId = n.productId,
                productName = product?.itemName ?: "",
                productThumbnail = db.productImageDao().getThumbnail(n.productId),
                actorUsername = actor?.firstName ?: "User",
                actorProfileImage = actor?.profileImage,
                message = n.message,
                isRead = n.isRead,
                createdAt = n.createdAt,
            )
        }
        AppResult.Success(NotificationsResult(unread, items))
    }

    suspend fun markNotificationRead(notificationId: Int): AppResult<Int> = withContext(Dispatchers.IO) {
        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().markNotificationRead(notificationId)
                val body = res.body()
                if (res.isSuccessful && body != null) {
                    AppResult.Success(body.unreadCount, body.message)
                } else {
                    AppResult.Error(parseError(res, "Gagal menandai notifikasi."))
                }
            }
        }

        db.notificationDao().markRead(notificationId, session.userId)
        AppResult.Success(db.notificationDao().countUnread(session.userId))
    }

    suspend fun markAllNotificationsRead(): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (session.useRemoteApi) {
            return@withContext safeApiCall {
                val res = api().markAllNotificationsRead()
                if (res.isSuccessful) {
                    AppResult.Success(Unit, res.body()?.message ?: "Semua notifikasi ditandai sudah dibaca.")
                } else {
                    AppResult.Error(parseError(res, "Gagal menandai semua notifikasi."))
                }
            }
        }

        db.notificationDao().markAllRead(session.userId)
        AppResult.Success(Unit, "Semua notifikasi ditandai sudah dibaca.")
    }

    private inline fun <T> safeApiCall(block: () -> AppResult<T>): AppResult<T> =
        try {
            block()
        } catch (e: Exception) {
            AppResult.Error("Gagal menghubungi server API: ${e.localizedMessage ?: "cek koneksi & URL API"}")
        }

    private fun parseError(response: Response<*>, fallback: String): String {
        val raw = response.errorBody()?.string()?.takeIf { it.isNotBlank() } ?: return fallback
        return runCatching {
            val obj = JsonParser.parseString(raw).asJsonObject
            obj.get("message")?.asString?.takeIf { it.isNotBlank() }
                ?: obj.get("title")?.asString?.takeIf { it.isNotBlank() }
                ?: fallback
        }.getOrDefault(fallback)
    }
}
