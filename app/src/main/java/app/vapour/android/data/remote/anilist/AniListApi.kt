package app.vapour.android.data.remote.anilist

import app.vapour.android.core.AppError
import app.vapour.android.core.ProviderException
import app.vapour.android.data.remote.EmptyJsonObject
import app.vapour.android.data.remote.apiCall
import app.vapour.android.data.remote.arr
import app.vapour.android.data.remote.int
import app.vapour.android.data.remote.obj
import app.vapour.android.data.remote.objOrNull
import app.vapour.android.data.remote.str
import app.vapour.android.domain.model.Provider
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import javax.inject.Inject
import javax.inject.Singleton

internal interface AniListApi {
    @POST("graphql")
    suspend fun graphql(
        @Body body: JsonObject,
        @Header("Authorization") authorization: String?,
    ): Response<JsonObject>
}

/** Thin GraphQL transport: executes a document, unwraps `data`, and maps GraphQL errors. */
@Singleton
class AniListClient @Inject internal constructor(private val api: AniListApi) {
    suspend fun query(query: String, variables: JsonObject = EmptyJsonObject, accessToken: String? = null): JsonObject {
        val body = buildJsonObject {
            put("query", query)
            put("variables", variables)
        }
        val response = apiCall(Provider.ANILIST) {
            api.graphql(body, accessToken?.takeIf { it.isNotBlank() }?.let { "Bearer $it" })
        }
        val errors = response.arr("errors")
        if (!errors.isNullOrEmpty()) {
            val first = errors.firstOrNull()?.objOrNull()
            val message = first?.str("message") ?: "AniList rejected the request."
            val status = first?.obj("extensions")?.int("status")
            val error = when {
                status == 401 || message.contains("Invalid token", ignoreCase = true) -> AppError.Unauthorized(Provider.ANILIST)
                status == 404 || message.contains("Not Found", ignoreCase = true) -> AppError.NotFound(Provider.ANILIST, message)
                status == 429 -> AppError.RateLimited(Provider.ANILIST)
                else -> AppError.Server(Provider.ANILIST, status, message)
            }
            throw ProviderException(error)
        }
        return response.obj("data")
            ?: throw ProviderException(AppError.Parse(Provider.ANILIST, "AniList response contained no data."))
    }
}