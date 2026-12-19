package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class HealthResponse(
  val ok: Boolean = false,
  val service: String = "",
  val version: String = "",
  val supabaseConfigured: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class AuthRequest(
  val email: String,
  val password: String,
  val displayName: String? = null,
  val username: String? = null,
)

@JsonClass(generateAdapter = true)
data class RemoteUserDto(
  val id: String = "",
  val email: String = "",
  val username: String = "",
  val displayName: String = "",
  val role: String = "user",
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
  val user: RemoteUserDto? = null,
  val token: String = "",
  val mode: String? = null,
)

@JsonClass(generateAdapter = true)
data class SendMessageRequest(
  val conversationId: String,
  val clientTempId: String,
  val type: String = "text",
  val body: String,
  val replyToId: String? = null,
)

@JsonClass(generateAdapter = true)
data class RemoteMessageDto(
  val id: String = "",
  val clientTempId: String? = null,
  val conversationId: String = "",
  val senderId: String = "",
  val type: String = "text",
  val body: String = "",
  val status: String = "sent",
  val createdAt: String = "",
)

@JsonClass(generateAdapter = true)
data class SendMessageResponse(
  val message: RemoteMessageDto? = null,
  val deduplicated: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class EditMessageRequest(val body: String)

interface ZenithApiService {
  @GET("health")
  suspend fun health(): HealthResponse

  @POST("api/auth/login")
  suspend fun login(@Body body: AuthRequest): AuthResponse

  @POST("api/auth/register")
  suspend fun register(@Body body: AuthRequest): AuthResponse

  @POST("api/messages")
  suspend fun sendMessage(
    @Header("Authorization") bearer: String,
    @Body body: SendMessageRequest,
  ): SendMessageResponse

  @PATCH("api/messages/{id}")
  suspend fun editMessage(
    @Header("Authorization") bearer: String,
    @Path("id") id: String,
    @Body body: EditMessageRequest,
  ): SendMessageResponse
}

object ZenithApiFactory {
  private val moshi: Moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

  fun create(baseUrl: String): ZenithApiService {
    val cleanBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
    val client = OkHttpClient.Builder()
      .connectTimeout(6, TimeUnit.SECONDS)
      .readTimeout(10, TimeUnit.SECONDS)
      .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
      .build()

    return Retrofit.Builder()
      .baseUrl(cleanBase)
      .client(client)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(ZenithApiService::class.java)
  }
}
